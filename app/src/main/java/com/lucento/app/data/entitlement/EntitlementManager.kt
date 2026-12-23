package com.lucento.app.data.entitlement

import com.lucento.app.data.billing.PurchaseChecker
import com.lucento.app.data.billing.PurchaseQuery
import com.lucento.app.data.billing.PurchaseSource
import com.lucento.app.data.billing.PurchaseVerdict
import com.lucento.app.data.billing.PurchaseVerifier
import com.lucento.app.data.billing.VerifyOutcome
import com.lucento.app.domain.entitlement.Access
import com.lucento.app.domain.entitlement.Entitlement
import com.lucento.app.domain.entitlement.EntitlementEvaluator
import com.lucento.app.domain.entitlement.EntitlementMerge
import com.lucento.app.domain.entitlement.EntitlementState
import com.lucento.app.domain.entitlement.LifetimeRelease
import com.lucento.app.domain.entitlement.PlayProducts
import com.lucento.app.domain.entitlement.ProFeature
import com.lucento.app.domain.entitlement.PurchaseInterpreter
import com.lucento.app.domain.entitlement.PurchaseRecord
import com.lucento.app.domain.entitlement.Verifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The server's copy of this person's entitlements (`public.entitlements`, read under their own JWT). Null when signed out
 * or unreachable — which never changes anything (docs/MONETIZATION.md §5.1). The Supabase implementation arrives with the
 * server migration; until then the manager runs on Play and the cache alone.
 */
fun interface EntitlementRemote {
    suspend fun fetch(): List<Entitlement>?
}

/** What a [EntitlementManager.refresh] could reach: Restore purchases words its answer from this (customer copy D-8). */
data class RefreshOutcome(val playReached: Boolean, val serverReached: Boolean)

/**
 * What [EntitlementManager.releaseEndedLifetime] did: [found] is how many ended Lifetimes Google Play still listed, and
 * [released] is how many Play let go.
 */
data class ReleaseOutcome(val found: Int, val released: Int) {
    companion object {
        val NOTHING = ReleaseOutcome(found = 0, released = 0)
    }
}

/**
 * Owns the one observable truth about plans ([state]) and combines its three inputs in a fixed order (docs §5.1):
 * the cached snapshot first (first frame, offline), then Google Play's local reading, then the server's. A source that
 * cannot be reached never removes anything; a source that answers replaces only the rows it owns ([EntitlementMerge]).
 *
 * After every Play reading it also **confirms** what Play reported (docs/MONETIZATION.md §9): a purchase the server
 * hasn't recorded for this account goes to [verifier] (so cloud services and a new phone know about it), then every
 * paid purchase Play hasn't had acknowledged is acknowledged — whatever the server said, since Play itself vouches for
 * it, and Play refunds an unacknowledged purchase after three days. A pending payment is neither (nothing is granted
 * until Play confirms it). A failed acknowledgement is simply tried again at the next refresh.
 *
 * No I/O of its own beyond its collaborators, so every path is a JVM test with fakes.
 */
class EntitlementManager(
    private val cache: EntitlementCache,
    private val purchases: PurchaseSource,
    private val remote: EntitlementRemote? = null,
    /** Release builds with a server; null in debug (the fake store's purchases must never reach the server). */
    private val verifier: PurchaseVerifier? = null,
    /**
     * Security audit F-03: [PurchaseInterpreter.obfuscatedAccountId] of the signed-in Lucento account, or null when signed
     * out. A purchase Play says was made for a different account is never sent for this one.
     */
    private val signedInAccountHash: suspend () -> String? = { null },
    /**
     * The purchase check (docs §5.3 L-6): asks Lucento's server about each purchase Play lists that no account row covers,
     * signed in or not. Null in builds without it (debug: the fake store's purchases must never reach the server). There,
     * Google Play's word is the confirmation, as before.
     */
    private val checker: PurchaseChecker? = null,
    /**
     * The plan this phone last showed, for the one-time "your plan has ended" notice. [signedOut] records the plan it
     * leaves before showing it: an account leaving the phone isn't a plan ending. Null in tests.
     */
    private val planMemory: PlanMemory? = null,
    // Last, so existing callers can keep passing it as a trailing lambda.
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val _state = MutableStateFlow(EntitlementState.FREE)
    val state: StateFlow<EntitlementState> get() = _state

    /**
     * True once a refresh has run in this process (whatever it reached). Until then [state] is the cache at best, so a
     * "your plan has ended" notice must wait for it — a cold start reads Free for a moment before the cache loads.
     */
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> get() = _ready

    /**
     * Set when the server refused to record a purchase on this account (it belongs to another one, or needs support);
     * the Pro page explains it. Play's reading still counts on this phone either way.
     */
    private val _verificationIssue = MutableStateFlow<VerifyOutcome?>(null)
    val verificationIssue: StateFlow<VerifyOutcome?> get() = _verificationIssue

    /**
     * Google Play on this phone lists a live Lucento purchase made while no Lucento account was signed in (it carries no
     * account id). Lucento's server keeps such a purchase with the first account that signs in on this phone, for good
     * (docs/MONETIZATION.md §5.4), so the sign-in screens say so first (owner decision 2026-11-14). Follows each reading
     * of Google Play; false until the first.
     */
    private val _boughtWithoutAccount = MutableStateFlow(false)
    val boughtWithoutAccount: StateFlow<Boolean> get() = _boughtWithoutAccount

    private val lock = Mutex()
    /** Set only once the cached snapshot is in [_state], so whoever sees it true without the lock reads the real plan. */
    @Volatile private var loaded = false
    /** Purchases (by token hash) the server already answered for in this process; not sent again until a restart. */
    private val settled = mutableSetOf<String>()
    /**
     * The server's last confirmation of each purchase whose account rows just left with a sign-out ([signedOut]), kept
     * for Google Play's next reading of the same purchases when Play couldn't be read at the sign-out itself.
     */
    private var carriedConfirmations: Map<String, Long> = emptyMap()

    /**
     * Reads the cached snapshot. Idempotent; a refresh that already ran is never undone by a late load. Once loaded it
     * returns without the lock: a refresh holds that while it waits for Google Play and the server, and saving an account
     * (which asks the plan) must not wait for the network.
     */
    suspend fun loadCached() {
        if (loaded) return
        lock.withLock {
            if (loaded) return@withLock
            cache.read()?.let { _state.value = EntitlementState(it) }
            loaded = true
        }
    }

    /** Asks Play, then the server, and persists whatever changed. Safe to call often; concurrent calls queue. */
    suspend fun refresh(): RefreshOutcome {
        loadCached()
        return lock.withLock {
            val now = clock()
            var rows = _state.value.entitlements
            val play = purchases.queryPurchases()
            when (play) {
                is PurchaseQuery.Success ->
                    rows = carryConfirmations(EntitlementMerge.reconcilePlay(rows, playRows(play.purchases, now), now))
                is PurchaseQuery.Failed -> Unit // Play unreachable: the cached reading stands (L-2; a Lifetime for a month)
            }
            var server = remote?.fetch()?.heardAt(now)
            server?.let { rows = EntitlementMerge.reconcileServer(rows, it, now) }
            if (play is PurchaseQuery.Success && confirm(play.purchases, rows)) {
                remote?.fetch()?.heardAt(now)?.let { fresh -> server = fresh; rows = EntitlementMerge.reconcileServer(rows, fresh, now) }
            }
            if (play is PurchaseQuery.Success) {
                rows = checkWithLucento(play.purchases, rows, now)
                noteBoughtWithoutAccount(play.purchases, rows)
            }
            publish(rows)
            _ready.value = true
            RefreshOutcome(playReached = play is PurchaseQuery.Success, serverReached = server != null)
        }
    }

    /**
     * [boughtWithoutAccount] from Google Play's reading [owned]: a paid purchase of ours with no account id that Lucento
     * hasn't ended ([rows]: a refunded one Play still lists doesn't count).
     */
    private fun noteBoughtWithoutAccount(owned: List<PurchaseRecord>, rows: List<Entitlement>) {
        _boughtWithoutAccount.value = owned.any { purchase ->
            val hash = PurchaseInterpreter.tokenHash(purchase.purchaseToken)
            val known = rows.filter { it.purchaseTokenHash == hash }
            !purchase.pending && purchase.productId in PlayProducts.ALL && purchase.obfuscatedAccountId.isNullOrBlank() &&
                (known.isEmpty() || known.any { it.status !in Entitlement.ENDED })
        }
    }

    /**
     * Sends what the server lacks to [verifier] and acknowledges what Play hasn't had acknowledged. True when the server
     * recorded something new, so its rows are worth reading again.
     */
    private suspend fun confirm(owned: List<PurchaseRecord>, rows: List<Entitlement>): Boolean {
        val recorded = rows.filter { it.verifiedBy == Verifier.SERVER }.mapNotNull { it.purchaseTokenHash }.toSet()
        val verifier = verifier
        var verified = false
        val account = if (verifier != null) runCatching { signedInAccountHash() }.getOrNull() else null
        for (purchase in owned) {
            if (purchase.pending) continue
            val hash = PurchaseInterpreter.tokenHash(purchase.purchaseToken)
            val forAnotherAccount = PurchaseInterpreter.madeForAnotherAccount(purchase, account)
            if (verifier != null && forAnotherAccount && hash !in settled) {
                // Bought by the other Lucento account on this Google Play account: theirs to verify (security audit F-03).
                settled += hash
                _verificationIssue.value = VerifyOutcome.OTHER_ACCOUNT
            }
            if (verifier != null && !forAnotherAccount && hash !in recorded && hash !in settled) {
                val outcome = runCatching { verifier.verify(purchase) }.getOrDefault(VerifyOutcome.UNAVAILABLE)
                if (outcome.settled) settled += hash
                when (outcome) {
                    VerifyOutcome.VERIFIED -> verified = true
                    VerifyOutcome.LINKED_ELSEWHERE, VerifyOutcome.REVIEW_REQUIRED, VerifyOutcome.OTHER_ACCOUNT,
                    VerifyOutcome.TEST_PURCHASE_REFUSED -> _verificationIssue.value = outcome
                    VerifyOutcome.SIGNED_OUT, VerifyOutcome.UNAVAILABLE -> Unit
                }
            }
            if (!purchase.acknowledged) runCatching { purchases.acknowledge(purchase.purchaseToken) }
        }
        return verified
    }

    /**
     * Lets this Google account buy Pro Lifetime again after Lucento ended the one it had (docs/MONETIZATION.md §5.3 L-7).
     * Google Play keeps a refunded purchase unless the refund removed it, and then refuses a new one with "You already own
     * this item". So each Lifetime Play still lists that Lucento's server reported refunded or charged back
     * ([LifetimeRelease]) is consumed, and Play is read again.
     *
     * The Pro page calls this when the person buys Lifetime, never in the background, because releasing can't be undone.
     * For the same reason the phone's earlier word isn't enough. Each purchase is checked with Lucento's server again first
     * ([checker], whatever the last answer was), and only a fresh REVOKED or EXPIRED releases it. Nothing happens while Play
     * can't be read, and nothing is released in builds without the purchase check (debug: the test store never bills).
     */
    suspend fun releaseEndedLifetime(): ReleaseOutcome {
        loadCached()
        return lock.withLock {
            val checker = checker ?: return@withLock ReleaseOutcome.NOTHING
            val owned = (purchases.queryPurchases() as? PurchaseQuery.Success)?.purchases ?: return@withLock ReleaseOutcome.NOTHING
            var found = 0
            var released = 0
            for (purchase in LifetimeRelease.releasable(_state.value.entitlements, owned)) {
                val verdict = runCatching { checker.check(purchase) }.getOrDefault(PurchaseVerdict.Unavailable)
                // The server no longer says it ended: it isn't released, and the page doesn't call it refunded.
                if (verdict is PurchaseVerdict.Known && verdict.status !in Entitlement.ENDED) continue
                found++
                if (verdict is PurchaseVerdict.Known && runCatching { purchases.consume(purchase.purchaseToken) }.getOrDefault(false)) {
                    released++
                }
            }
            if (released > 0) {
                // Play no longer lists them, so the phone's rows for them go. The account's own rows stay ended.
                val now = clock()
                val after = purchases.queryPurchases()
                if (after is PurchaseQuery.Success) {
                    val rows = EntitlementMerge.reconcilePlay(_state.value.entitlements, playRows(after.purchases, now), now)
                    noteBoughtWithoutAccount(after.purchases, rows)
                    publish(rows)
                }
            }
            ReleaseOutcome(found = found, released = released)
        }
    }

    /**
     * Nobody is signed in on this phone now: a sign-out, a session the server ended, or a start with nobody signed in
     * (2026-11-14, KNOWN_ISSUES PB-12). The account's own rows from the server leave the phone. Before this, a grant or a
     * purchase recorded on someone's account kept unlocking Pro on a phone they had only signed in to. What stays:
     * - Google Play's reading, which belongs to the Google account on this phone. A purchase the server covered keeps the
     *   server's last confirmation (L-6 counts the account's own row as one), so the payer's Pro doesn't pause offline.
     * - What the server said has ended (refunded, charged back, expired), so Google Play's late copy of that purchase
     *   still can't bring it back (owner decision 2026-11-12, PB-6).
     * The plan it leaves is recorded for the "your plan has ended" notice first: an account left, nothing ended.
     */
    suspend fun signedOut() {
        loadCached()
        lock.withLock {
            settled.clear()
            _verificationIssue.value = null
            val before = _state.value.entitlements
            val leaving = before.filter { it.verifiedBy == Verifier.SERVER && it.status !in Entitlement.ENDED }
            if (leaving.isEmpty()) return@withLock
            val now = clock()
            carriedConfirmations = carriedConfirmations + leaving
                .filter { it.status.grantsAccess && it.purchaseTokenHash != null }
                .groupBy { it.purchaseTokenHash!! }
                .mapValues { (_, rows) -> rows.maxOf { it.checkedAtMillis } }
            var rows = before - leaving.toSet()
            val play = purchases.queryPurchases()
            if (play is PurchaseQuery.Success) {
                rows = carryConfirmations(EntitlementMerge.reconcilePlay(rows, playRows(play.purchases, now), now))
                noteBoughtWithoutAccount(play.purchases, rows)
            }
            planMemory?.let { memory -> runCatching { memory.remember(EntitlementState(rows).displayPlan(now)) } }
            publish(rows)
        }
    }

    /** [rows] with the confirmations a sign-out left ([carriedConfirmations]) on Google Play's readings; used once. */
    private fun carryConfirmations(rows: List<Entitlement>): List<Entitlement> {
        val carried = carriedConfirmations
        if (carried.isEmpty()) return rows
        carriedConfirmations = emptyMap()
        return EntitlementMerge.keepConfirmations(rows, carried)
    }

    /**
     * A different Lucento account signed in (or the first one): what the server said about each purchase was said about
     * the previous account, so every purchase is offered to the new one at the next refresh, and the old account's
     * "linked elsewhere" note goes.
     */
    suspend fun accountChanged() = lock.withLock {
        settled.clear()
        _verificationIssue.value = null
    }

    /** Applies a change Play pushed (a purchase completing, a renewal) without a full refresh. */
    suspend fun applyPlayUpdate(query: PurchaseQuery) {
        if (query !is PurchaseQuery.Success) return
        loadCached()
        lock.withLock {
            val now = clock()
            var rows = carryConfirmations(EntitlementMerge.reconcilePlay(_state.value.entitlements, playRows(query.purchases, now), now))
            // The plan shows the moment Play confirms it; the server's copy follows (best effort, not waited for twice).
            publish(rows)
            if (confirm(query.purchases, rows)) {
                remote?.fetch()?.heardAt(now)?.let { rows = EntitlementMerge.reconcileServer(rows, it, now) }
                publish(rows)
            }
            rows = checkWithLucento(query.purchases, rows, now)
            noteBoughtWithoutAccount(query.purchases, rows)
            publish(rows)
        }
    }

    /**
     * Play's reading as rows. With the purchase check, Play's word alone isn't Lucento's confirmation (L-6): each row
     * starts unconfirmed, and [EntitlementMerge.reconcilePlay] keeps what this phone already knew about the same purchase.
     */
    private fun playRows(owned: List<PurchaseRecord>, now: Long): List<Entitlement> {
        val rows = PurchaseInterpreter.entitlements(owned, now)
        return if (checker == null) rows else rows.map { it.copy(confirmedAtMillis = null) }
    }

    /**
     * The purchase check (L-6): every purchase Play lists that's still a Play reading here (no account row covers it) is
     * checked with Lucento's server: at once when it has never been answered, then at most every
     * [LUCENTO_CHECK_INTERVAL_MILLIS]. A live answer confirms it; REVOKED or EXPIRED ends it on this phone for good
     * (Play's copy of that purchase can't bring it back); any other answer only counts as asked. No answer changes
     * nothing and is tried again at the next refresh. Pending payments wait until Play confirms them.
     */
    private suspend fun checkWithLucento(owned: List<PurchaseRecord>, rows: List<Entitlement>, now: Long): List<Entitlement> {
        val checker = checker ?: return rows
        var out = rows
        for (purchase in owned) {
            if (purchase.pending) continue
            val hash = PurchaseInterpreter.tokenHash(purchase.purchaseToken)
            val mine = out.filter { it.verifiedBy == Verifier.PLAY_LOCAL && it.purchaseTokenHash == hash }
            // Already ended here: nothing to ask. A Lifetime's services row ends with its year while the Lifetime stays.
            if (mine.isEmpty() || mine.all { it.status in Entitlement.ENDED }) continue
            val asked = mine.mapNotNull { it.lucentoCheckedAtMillis }.maxOrNull()
            if (asked != null && now < Math.addExact(asked, LUCENTO_CHECK_INTERVAL_MILLIS)) continue
            val verdict = runCatching { checker.check(purchase) }.getOrDefault(PurchaseVerdict.Unavailable)
            if (verdict !is PurchaseVerdict.Known) continue
            out = out.map { row ->
                when {
                    row.verifiedBy != Verifier.PLAY_LOCAL || row.purchaseTokenHash != hash -> row
                    verdict.status.grantsAccess -> row.copy(confirmedAtMillis = now, lucentoCheckedAtMillis = now)
                    verdict.status in Entitlement.ENDED -> row.copy(status = verdict.status, lucentoCheckedAtMillis = now)
                    else -> row.copy(lucentoCheckedAtMillis = now)
                }
            }
        }
        return out
    }

    /** The server's rows as this phone heard them [now]: a Lifetime counts for a month from here (docs §5.3 L-2). */
    private fun List<Entitlement>.heardAt(now: Long): List<Entitlement> = map { it.copy(checkedAtMillis = now) }

    /** Keeps [state] current with Play's pushed updates for as long as [scope] lives. */
    fun observePlayUpdates(scope: CoroutineScope) {
        purchases.updates.onEach { applyPlayUpdate(it) }.launchIn(scope)
    }

    /** Live access for a screen: recomputed whenever the plan or the usage changes. */
    fun access(feature: ProFeature, usage: Flow<Int>): Flow<Access> =
        combine(state, usage) { s, used -> EntitlementEvaluator.access(s, feature, used, clock()) }

    /** One-shot access for a repository gate. */
    fun check(feature: ProFeature, used: Int): Access = EntitlementEvaluator.access(_state.value, feature, used, clock())

    private suspend fun publish(rows: List<Entitlement>) {
        val next = EntitlementState(rows)
        if (next != _state.value) {
            _state.value = next
            cache.write(rows)
        }
    }

    companion object {
        /**
         * How long an answer from the purchase check stands before the same purchase is asked about again. A refund then
         * reaches an online phone within hours, while Lucento's shared Play quota sees a few calls a day per buyer.
         */
        const val LUCENTO_CHECK_INTERVAL_MILLIS: Long = 6L * 60 * 60 * 1000
    }
}
