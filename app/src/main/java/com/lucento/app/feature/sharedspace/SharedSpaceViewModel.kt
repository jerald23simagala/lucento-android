package com.lucento.app.feature.sharedspace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lucento.app.core.containerFactory
import com.lucento.app.data.sharedspace.CodeCheck
import com.lucento.app.data.sharedspace.JoinCodePreview
import com.lucento.app.data.sharedspace.JoinRequest
import com.lucento.app.data.sharedspace.JoinRequestStatus
import com.lucento.app.data.sharedspace.JoinResult
import com.lucento.app.data.sharedspace.MyJoinRequest
import com.lucento.app.data.sharedspace.NOT_A_CODE
import com.lucento.app.data.sharedspace.ReceivedInvitation
import com.lucento.app.data.sharedspace.SharedSpaceCache
import com.lucento.app.data.sharedspace.SharedSpaceRepository
import com.lucento.app.data.sharedspace.SharedSpaceSnapshot
import com.lucento.app.data.sharedspace.SpaceActionResult
import com.lucento.app.data.sharedspace.sharedSpaceMessage
import com.lucento.app.domain.JoinLink
import com.lucento.app.domain.SpaceRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Where this account stands, for the Lucento Shared screen. */
sealed interface SpaceMode {
    /** This build has no cloud sync, which Lucento Shared needs. */
    data object Unavailable : SpaceMode
    data object NeedsAccount : SpaceMode
    data class Solo(val received: List<ReceivedInvitation>) : SpaceMode
    data class Owner(val snapshot: SharedSpaceSnapshot) : SpaceMode
    data class Partner(val ownerName: String, val ownerEmail: String, val myLabel: String) : SpaceMode

    /**
     * The account is a Partner, but this phone still shows the person's own ledger: it joined on another phone, or
     * ([letIn]) the Owner let in the request this phone made.
     */
    data class Elsewhere(val ownerName: String, val letIn: Boolean = false) : SpaceMode
}

/**
 * Invitations this account can review on this phone. An Owner sees them too: the server closes an Owner's space that
 * nobody is in when they join someone else's ([SharedSpaceSnapshot.closesOnJoin]). None once the account is a Partner.
 */
val SpaceMode.joinableInvitations: List<ReceivedInvitation>
    get() = when (this) {
        is SpaceMode.Solo -> received
        is SpaceMode.Owner -> snapshot.received
        else -> emptyList()
    }

/**
 * An Owner's space with nobody in it and no invitation or code out: joining another one closes it (server rule). With
 * anything out, the server refuses until the person ends it.
 */
val SharedSpaceSnapshot.closesOnJoin: Boolean
    get() = role == SpaceRole.OWNER && members.isEmpty() && pendingInvites.isEmpty() && joinCode == null

enum class JoinStage { NONE, JOINING, JOINED }

/** A code opened or scanned on this phone, on its way to "Ask to join" (docs/shared/JOIN_CODES.md). */
sealed interface CodeReview {
    val code: String

    data class Checking(override val code: String) : CodeReview
    data class Ready(val preview: JoinCodePreview) : CodeReview {
        override val code: String get() = preview.code
    }

    /** The code can't be used ([reason] is a refusal code: expired, own code, …). */
    data class Failed(override val code: String, val reason: String) : CodeReview
}

data class SharedSpaceUiState(
    val mode: SpaceMode = SpaceMode.Solo(emptyList()),
    val loading: Boolean = true,
    val busy: Boolean = false,
    val message: String? = null,
    /** A suggestion for "Your name in the Shared Space". */
    val suggestedName: String = "",
    val myEmail: String? = null,
    /** The invitation being reviewed before joining; null on the main page. */
    val reviewing: ReceivedInvitation? = null,
    val joinStage: JoinStage = JoinStage.NONE,
    /** Changes on this phone not yet synced (lost when the ledger switches). */
    val unsynced: Int = 0,
    /**
     * Whether this account's plan lets it invite a Partner (Lucento Pro's SHARED capability; the server's
     * `max_partners` is 0 without it). Being someone's Partner is always free, so this gates only the Owner's side.
     */
    val invitesIncluded: Boolean = true,
    /** A code opened or scanned here, being checked or ready to ask with; null when there is none. */
    val codeReview: CodeReview? = null,
    /** This account's request still waiting for the Owner to let it in. */
    val waiting: MyJoinRequest? = null,
    /** A request that ended without getting in (turned away, or its code stopped working), until it's been read. */
    val ended: MyJoinRequest? = null,
    /** The person on Owner's page just let someone in: their name, for a moment of confirmation. */
    val letIn: String? = null,
    /** A code was opened on this phone, but the account already shares someone's finances: say so once, then drop it. */
    val codeWhileSharing: Boolean = false,
    /** A code opened or scanned here is waiting for this phone to sign in. */
    val hasPendingCode: Boolean = false,
)

class SharedSpaceViewModel(
    private val space: SharedSpaceRepository,
    signedInEmail: Flow<String?>,
    partnerOf: Flow<String?>,
    displayName: Flow<String?>,
    private val pendingChanges: Flow<Int> = flowOf(0),
    invitesIncluded: Flow<Boolean> = flowOf(true),
) : ViewModel() {

    private val local = MutableStateFlow(SharedSpaceUiState())

    /**
     * The Owner let in the request this phone made, while the person waited on this screen: this phone switches to the
     * space by itself, as "Ask to join" said it would. With changes here that haven't synced, the person decides instead
     * (the page shows Switch this phone with the warning).
     */
    private var autoSwitchHandler: (() -> Unit)? = null

    /** The waiting card was on screen during this visit: being let in now is what the person was waiting for. */
    private var waitedHere = false

    val state: StateFlow<SharedSpaceUiState> = combine(
        local, space.cache, partnerOf, signedInEmail, combine(displayName, pendingChanges, invitesIncluded) { name, pending, included -> Triple(name, pending, included) },
    ) { ui, cache, owner, email, (name, pending, included) ->
        val mode = modeOf(cache, owner, email)
        val snapshot = cache.snapshot.takeIf { owner == null && email != null }
        ui.copy(
            mode = mode,
            suggestedName = name?.takeIf { it.isNotBlank() } ?: email?.substringBefore('@').orEmpty(),
            myEmail = email,
            unsynced = pending,
            invitesIncluded = included,
            waiting = snapshot?.takeIf { it.role != SpaceRole.PARTNER }?.waitingRequest,
            ended = snapshot?.myRequests?.firstOrNull { request ->
                request.status in ENDED && "request:${request.id}" !in cache.dismissedInvitations && request.id == cache.askedHere
            },
            // A code waits for this account only where joining could happen: never on a Partner's phone.
            codeReview = ui.codeReview?.takeIf { mode is SpaceMode.Solo || mode is SpaceMode.Owner },
            codeWhileSharing = cache.pendingJoinCode != null && (mode is SpaceMode.Partner || mode is SpaceMode.Elsewhere),
            hasPendingCode = cache.pendingJoinCode != null,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SharedSpaceUiState())

    private fun modeOf(cache: SharedSpaceCache, partnerOf: String?, email: String?): SpaceMode {
        if (!space.available) return SpaceMode.Unavailable
        if (email == null) return SpaceMode.NeedsAccount
        val snapshot = cache.snapshot
        if (partnerOf != null) {
            val same = snapshot?.takeIf { it.ownerId == partnerOf }
            val me = same?.members?.firstOrNull { it.email.equals(email, ignoreCase = true) }
            return SpaceMode.Partner(
                ownerName = same?.ownerName ?: cache.knownNames[partnerOf] ?: "the Owner",
                ownerEmail = same?.ownerEmail.orEmpty(),
                myLabel = me?.label.orEmpty(),
            )
        }
        if (snapshot?.role == SpaceRole.OWNER) return SpaceMode.Owner(snapshot)
        if (snapshot?.role == SpaceRole.PARTNER) {
            return SpaceMode.Elsewhere(snapshot.ownerName, letIn = SharedSpaceRepository.letInHere(cache))
        }
        return SpaceMode.Solo(snapshot?.received.orEmpty())
    }

    init {
        refresh()
        // A code opened or scanned on this phone: once someone is signed in, find out whose Shared Space it leads to.
        viewModelScope.launch {
            combine(space.pendingJoinCode, signedInEmail) { code, email -> code.takeIf { email != null } }
                .distinctUntilChanged()
                .collectLatest { code -> if (code == null) clearReview() else checkCode(code) }
        }
        // Let in while waiting on this screen: switch this phone, as "Ask to join" said it would.
        viewModelScope.launch { state.collect { switchIfLetIn(it) } }
    }

    fun refresh() {
        viewModelScope.launch {
            local.value = local.value.copy(loading = true)
            val result = space.refresh()
            local.value = local.value.copy(
                loading = false,
                // Offline is fine here: the screen shows what this phone last knew.
                message = (result as? SpaceActionResult.Failed)?.code?.takeUnless { it == "offline" }?.let(::sharedSpaceMessage),
            )
        }
    }

    /**
     * While a code is on the Owner's screen, or a request waits on the asking person's: asks the server again without
     * any spinner or message, so the other phone's step shows up here by itself.
     */
    suspend fun refreshQuietly() {
        space.refresh()
    }

    fun dismissMessage() {
        local.value = local.value.copy(message = null)
    }

    private fun run(onDone: (() -> Unit)? = null, action: suspend () -> SpaceActionResult) {
        if (local.value.busy) return
        local.value = local.value.copy(busy = true, message = null)
        viewModelScope.launch {
            val result = try {
                action()
            } finally {
                local.value = local.value.copy(busy = false)
            }
            when (result) {
                SpaceActionResult.Done -> onDone?.invoke()
                is SpaceActionResult.Failed -> local.value = local.value.copy(message = sharedSpaceMessage(result.code, otherName()))
            }
        }
    }

    private fun otherName(): String? = when (val mode = state.value.mode) {
        is SpaceMode.Partner -> mode.ownerName
        is SpaceMode.Elsewhere -> mode.ownerName
        else -> state.value.reviewing?.inviterName ?: (state.value.codeReview as? CodeReview.Ready)?.preview?.ownerName
    }

    // ---------------------------------------------------------------- the Owner

    fun createSpace(myName: String) = run { space.createSpace(myName.ifBlank { state.value.suggestedName }) }

    /** The code to show as a QR code (or send as a link). It replaces any earlier one. */
    fun showCode() = run { space.createJoinCode() }

    fun withdrawCode() = run { space.withdrawJoinCode() }

    /** Lets [request]'s person in; the page then shows them as the person sharing. */
    fun letIn(request: JoinRequest, onDone: () -> Unit = {}) = run(onDone = {
        local.value = local.value.copy(letIn = request.displayName)
        onDone()
    }) { space.admit(request.id) }

    fun letInShown() {
        local.value = local.value.copy(letIn = null)
    }

    /** "Not them": turned away, and the code is replaced so it stops working. */
    fun turnAway(request: JoinRequest) = run { space.turnAway(request.id) }

    fun revoke(inviteId: String) = run { space.revokeInvite(inviteId) }

    fun removePartner(partnerId: String) = run { space.removePartner(partnerId) }

    fun closeSpace() = run { space.closeSpace() }

    fun setMyName(name: String) = run { space.setMyName(name) }

    // ---------------------------------------------------------------- the person with a code

    /** What the scanner read (null when it was closed): a Lucento Shared code is kept and checked; anything else is said. */
    fun scanned(text: String?) {
        text ?: return
        val code = JoinLink.codeFrom(text)
        if (code == null) {
            local.value = local.value.copy(message = sharedSpaceMessage(NOT_A_CODE))
            return
        }
        viewModelScope.launch { space.offerJoinCode(code) }
    }

    fun scannerUnavailable() {
        local.value = local.value.copy(message = sharedSpaceMessage(com.lucento.app.data.sharedspace.SCANNER_UNAVAILABLE))
    }

    private suspend fun checkCode(code: String) {
        local.value = local.value.copy(codeReview = CodeReview.Checking(code), message = null)
        local.value = local.value.copy(
            codeReview = when (val check = space.checkCode(code)) {
                is CodeCheck.Found -> CodeReview.Ready(check.preview)
                is CodeCheck.Failed -> CodeReview.Failed(code, check.code)
            },
        )
    }

    private fun clearReview() {
        local.value = local.value.copy(codeReview = null)
    }

    /** Check the code again (after being offline). */
    fun retryCode() {
        val code = state.value.codeReview?.code ?: return
        viewModelScope.launch { checkCode(code) }
    }

    /** Asks to join; the page then waits for the Owner to let this account in. */
    fun askToJoin(myName: String) {
        val review = state.value.codeReview as? CodeReview.Ready ?: return
        run { space.askToJoin(review.code, myName.ifBlank { state.value.suggestedName }) }
    }

    /** "Not now" on a code: it's put away (the person can scan or open it again). */
    fun setCodeAside() {
        viewModelScope.launch { space.setJoinCodeAside() }
        clearReview()
    }

    fun cancelRequest(request: MyJoinRequest) = run { space.cancelRequest(request.id) }

    fun acknowledge(request: MyJoinRequest) {
        viewModelScope.launch { space.acknowledgeRequest(request.id) }
    }

    /** The screen is shown ([onJoined] goes to Home after a switch), or has left (null). */
    fun screenShown(onJoined: (() -> Unit)?) {
        autoSwitchHandler = onJoined
        if (onJoined == null) waitedHere = false else switchIfLetIn(state.value)
    }

    private fun switchIfLetIn(s: SharedSpaceUiState) {
        val onJoined = autoSwitchHandler ?: return
        if (s.waiting != null) {
            waitedHere = true
            return
        }
        val mode = s.mode as? SpaceMode.Elsewhere ?: return
        if (!waitedHere || !mode.letIn || s.unsynced > 0 || s.joinStage != JoinStage.NONE) return
        waitedHere = false
        openHere(mode.ownerName, onJoined)
    }

    /** A code opened while this account already shares someone's finances: put away once it's been said. */
    fun dropStrayCode() {
        viewModelScope.launch { space.setJoinCodeAside() }
    }

    // ---------------------------------------------------------------- the invited person / the Partner

    fun review(invitation: ReceivedInvitation) {
        local.value = local.value.copy(reviewing = invitation, message = null)
    }

    fun stopReviewing() {
        if (local.value.joinStage == JoinStage.JOINING) return
        local.value = local.value.copy(reviewing = null, message = null)
    }

    fun decline(invitation: ReceivedInvitation) = run(onDone = { local.value = local.value.copy(reviewing = null) }) {
        space.decline(invitation.id)
    }

    /** Joins: the server first, then this phone switches to the space and downloads it. */
    fun join(invitation: ReceivedInvitation, myName: String, onJoined: () -> Unit) =
        switchPhone(other = invitation.inviterName, onJoined) { space.join(invitation, myName.ifBlank { state.value.suggestedName }) }

    /** Joined on another phone (or let in while away): this phone switches to the space too. */
    fun openHere(ownerName: String, onJoined: () -> Unit) = switchPhone(other = ownerName, onJoined) { space.openMembershipHere() }

    private fun switchPhone(other: String, onJoined: () -> Unit, action: suspend () -> JoinResult) {
        if (local.value.joinStage == JoinStage.JOINING) return
        local.value = local.value.copy(joinStage = JoinStage.JOINING, message = null)
        viewModelScope.launch {
            when (val result = action()) {
                is JoinResult.Joined -> {
                    local.value = local.value.copy(joinStage = JoinStage.JOINED, reviewing = null)
                    onJoined()
                }
                is JoinResult.Failed -> local.value = local.value.copy(
                    joinStage = JoinStage.NONE,
                    message = sharedSpaceMessage(result.code, other),
                )
            }
        }
    }

    /** Leaves: the server first; then this phone goes back to the person's own account (through onboarding). */
    fun leave() = run { space.leave() }

    companion object {
        /** Requests that ended without getting in, which the person is told about once. */
        private val ENDED = setOf(JoinRequestStatus.TURNED_AWAY, JoinRequestStatus.EXPIRED)

        val Factory = containerFactory {
            SharedSpaceViewModel(
                space = it.sharedSpace,
                signedInEmail = it.auth.observeSignedInEmail(),
                partnerOf = it.syncPreferences.sharedSpaceOwner,
                displayName = it.preferences.preferences.map { prefs -> prefs.displayName },
                pendingChanges = it.syncRepository.observePendingChanges(),
                invitesIncluded = it.entitlements.state.map { plan ->
                    plan.has(com.lucento.app.domain.entitlement.Capability.SHARED, System.currentTimeMillis())
                },
            )
        }
    }
}
