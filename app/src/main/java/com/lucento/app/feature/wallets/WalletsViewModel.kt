package com.lucento.app.feature.wallets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lucento.app.core.containerFactory
import com.lucento.app.core.money.Money
import com.lucento.app.core.money.MoneyParser
import com.lucento.app.data.preferences.UserPreferencesRepository
import com.lucento.app.data.preferences.WalletsViewMode
import com.lucento.app.data.repository.CategoryRepository
import com.lucento.app.data.repository.TransactionRepository
import com.lucento.app.data.repository.WalletRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import com.lucento.app.domain.CategoryKind
import com.lucento.app.domain.DebtMath
import com.lucento.app.domain.DebtRepayment
import com.lucento.app.domain.DebtTerms
import com.lucento.app.domain.NetWorthCalculator
import com.lucento.app.domain.Wallet
import com.lucento.app.domain.WalletType
import com.lucento.app.domain.WalletUsage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class WalletsUiState(
    val loading: Boolean = true,
    val wallets: List<Wallet> = emptyList(),
    val primaryCurrency: String = "USD",
    val summary: NetWorthCalculator.Summary? = null,
    val defaultWalletId: Long? = null,
    /** The hero's net worth over the last months and its month-on-month change, in the hero's currency. */
    val trend: NetWorthTrend? = null,
    val viewMode: WalletsViewMode = WalletsViewMode.ROWS,
    val side: WalletSide = WalletSide.ALL,
    /**
     * Multicurrency: what each wallet in another currency is carried at in the main currency (the average method), and
     * which ones have no rate yet (still outside the main-currency totals).
     */
    val fxBook: com.lucento.app.domain.fx.FxBook? = null,
) {
    /** The hero's total: the main currency, with every valued wallet in another currency converted into it. */
    val heroTotal: Money? get() = summary?.let { it.totalFor(primaryCurrency) ?: it.totals.firstOrNull() }

    /** What the list shows after the side filter. */
    val shown: List<Wallet> get() = WalletsOverview.filter(wallets, side)

    /** The wallets for the editor's early plan check, or null while the list is still loading (the save still checks). */
    val planWallets: List<Wallet>? get() = if (loading) null else wallets

    /** The main currency for that check: null while loading, never the "USD" placeholder. */
    val planMainCurrency: String? get() = if (loading) null else primaryCurrency
}

/** Editable form state for creating or updating a wallet. */
data class WalletDraft(
    val id: Long? = null,
    val name: String = "",
    val type: WalletType = WalletType.CASH,
    val currencyCode: String,
    val amountText: String = "",
    /** "Default wallet": new transactions go here. Kept for cash, bank, e-wallets and credit cards (expenses only). */
    val isDefault: Boolean = false,
    // Debt details, kept only for a card or loan (see DebtTerms).
    /** Yearly interest rate as typed, e.g. "12.5"; optional. */
    val interestText: String = "",
    val repayment: DebtRepayment = DebtRepayment.ONE_TIME,
    val termMonthsText: String = "",
    val installmentText: String = "",
    /** When set, saving opens a prefilled recurring payment starting on this day (loans). */
    val reminderDate: LocalDate? = null,
    // Credit cards only: the limit and the billing days (day of the month, 1–31), as typed.
    val creditLimitText: String = "",
    val statementDayText: String = "",
    val dueDayText: String = "",
    /**
     * A new credit card with billing days (tester round 3): what the latest statement asks to pay, as typed. Empty means
     * the whole balance is due. The rest of the balance is billed next statement ([com.lucento.app.domain.CardSetup]).
     */
    val amountDueText: String = "",
    /** Bank or provider from the bundled registry (display only); never kept for cash. */
    val institutionId: String? = null,
    /** Multicurrency: for a wallet in another currency, 1 unit = this many of the main currency, as typed ("63.69"). */
    val fxRateText: String = "",
    /** v14 (tester round, 2026-11-17): the kind of investment, owned thing or loan; null = not chosen. */
    val kind: com.lucento.app.domain.WalletKind? = null,
    /** v14: the icon for a wallet without a bank logo ([com.lucento.app.domain.WalletIcon] key); null = its kind's or type's. */
    val iconKey: String? = null,
    /** v14: counts as spending money for Safe to spend; null = untouched, the type's default. */
    val spendable: Boolean? = null,
    /** v14: a card's part of its credit counted as spending money, as typed. */
    val spendableCreditText: String = "",
    /**
     * A new loan or receivable (tester round, 2026-11-27): also record the money that moved when it began
     * ([com.lucento.app.domain.LoanRelease]). For a loan, its proceeds into [releaseAccountId], less [chargesText]. For
     * a receivable, the money lent from that account. Either way on [releaseDate].
     */
    val recordRelease: Boolean = false,
    val releaseAccountId: Long? = null,
    /** A loan's charges and deductions, as typed; empty means none (or, with [receivedText], the rest of the amount owed). */
    val chargesText: String = "",
    /**
     * What arrived in the account, as typed (owner, 2026-11-30): when set, the charges are the rest of the amount owed.
     * The person fills in one of the two; typing in either clears the other, so the one with text is the one they know.
     */
    val receivedText: String = "",
    /** The day the money moved; null means today. */
    val releaseDate: LocalDate? = null,
)

sealed interface DraftError {
    data object NameRequired : DraftError
    data object NameTaken : DraftError
    data object AmountInvalid : DraftError
    data class AmountTooPrecise(val digits: Int) : DraftError
    data object AmountTooLarge : DraftError
    /** Ambiguous, or another currency's symbol: [message] says what to type (MoneyParser.clarification). */
    data class AmountUnclear(val message: String) : DraftError
    data class CurrencyLocked(val usage: WalletUsage) : DraftError
    data class TypeLocked(val usage: WalletUsage) : DraftError
    data object NotFound : DraftError
    /** Lucento Pro: the plan doesn't allow this wallet; [message] says the limit and that nothing existing changes. */
    data class PlanLimit(
        val feature: com.lucento.app.domain.entitlement.ProFeature,
        val message: String,
        val used: Int? = null,
        val limit: com.lucento.app.domain.entitlement.Limit? = null,
    ) : DraftError
    data object InterestInvalid : DraftError
    data object TermInvalid : DraftError
    data object InstallmentInvalid : DraftError
    /** The instalment is ambiguous or carries another currency's symbol (MoneyParser.clarification). */
    data class InstallmentUnclear(val message: String) : DraftError
    data object CreditLimitInvalid : DraftError
    /** The credit limit is ambiguous or carries another currency's symbol (MoneyParser.clarification). */
    data class CreditLimitUnclear(val message: String) : DraftError
    /** A billing day outside 1–31, or only one of the statement and due days. */
    data object BillingDaysInvalid : DraftError
    /** Multicurrency: a wallet in another currency needs its rate into the main currency. */
    data object RateRequired : DraftError
    /** The amount due isn't a number this currency accepts. */
    data object AmountDueInvalid : DraftError
    /** The amount due is more than the card's balance. */
    data object AmountDueTooHigh : DraftError
    /** A card counted as spending money needs how much of its credit counts: a number above zero. */
    data object SpendableCreditInvalid : DraftError
    /** More of the card's credit than its limit. */
    data object SpendableCreditTooHigh : DraftError
    /** Recording the money received or lent needs an amount owed above zero. */
    data object ReleaseNeedsAmount : DraftError
    /** Recording the money received or lent needs the account it went into or came from. */
    data object ReleaseAccountRequired : DraftError
    /** That account is gone, or in another currency. */
    data object ReleaseAccountUnavailable : DraftError
    /** The charges aren't a number this currency accepts. */
    data object ChargesInvalid : DraftError
    /** The charges are ambiguous or carry another currency's symbol (MoneyParser.clarification). */
    data class ChargesUnclear(val message: String) : DraftError
    /** The charges are the whole loan or more, so nothing would reach the account. */
    data object ChargesTooHigh : DraftError
    /** The money can't have moved on a day that hasn't come yet. */
    data object ReleaseDateInFuture : DraftError
    /** The repository refused the amounts (a safety net: the checks above come first). */
    data object ReleaseInvalid : DraftError
    /** What arrived isn't an amount above zero in this currency. */
    data object ReceivedInvalid : DraftError
    /** What arrived is ambiguous or carries another currency's symbol (MoneyParser.clarification). */
    data class ReceivedUnclear(val message: String) : DraftError
    /** More arrived than is owed, which would make the charges negative. */
    data object ReceivedTooHigh : DraftError
    /** The database refused the write (constraint, disk full, overflow). Nothing was saved. */
    data object SaveFailed : DraftError

    /** Errors shown in the money received / lent section, cleared when it changes. */
    val isRelease: Boolean
        get() = this == ReleaseAccountRequired || this == ReleaseAccountUnavailable || this == ChargesInvalid ||
            this is ChargesUnclear || this == ChargesTooHigh || this == ReleaseDateInFuture || this == ReleaseInvalid ||
            this == ReceivedInvalid || this is ReceivedUnclear || this == ReceivedTooHigh
}

/** Plain-language explanation of what still uses a wallet, e.g. "3 transactions and 1 recurring payment". */
fun WalletUsage.describe(): String = listOfNotNull(
    transactionCount.takeIf { it > 0 }?.let { "$it ${if (it == 1) "transaction" else "transactions"}" },
    scheduleCount.takeIf { it > 0 }?.let { "$it recurring ${if (it == 1) "payment" else "payments"}" },
).joinToString(" and ")

class WalletsViewModel(
    private val wallets: WalletRepository,
    private val preferences: UserPreferencesRepository,
    private val categories: CategoryRepository? = null,
    /**
     * For the hero's balance history (the app shares one transactions query across screens), and the average a
     * receivable's money is lent at when it comes from an account in another currency.
     */
    private val transactions: TransactionRepository? = null,
) : ViewModel() {

    private val side = MutableStateFlow(WalletSide.ALL)

    /** Balances, net worth and the trend: rebuilt only when wallets, transactions or the main currency change. */
    private val overview = combine(
        wallets.observeWallets(),
        transactions?.observeTransactions() ?: flowOf(emptyList()),
        preferences.preferences.map { it.primaryCurrency }.distinctUntilChanged(),
    ) { list, all, primary ->
        // Multicurrency: totals in the main currency; the list keeps each wallet's own currency (docs/CALCULATIONS.md).
        val ledger = com.lucento.app.domain.fx.FxTranslation.translate(primary, list, all)
        val summary = if (list.isEmpty()) null else NetWorthCalculator.summarize(ledger.wallets, primary)
        val currency = summary?.let { (it.totalFor(primary) ?: it.totals.first()).currencyCode }
        Overview(list, summary, currency?.let { WalletsOverview.trend(ledger.wallets, ledger.withFxResults, it, LocalDate.now()) }, ledger.book)
    }.flowOn(Dispatchers.Default)

    private data class Overview(
        val wallets: List<Wallet>,
        val summary: NetWorthCalculator.Summary?,
        val trend: NetWorthTrend?,
        val book: com.lucento.app.domain.fx.FxBook,
    )

    val uiState: StateFlow<WalletsUiState> =
        combine(overview, preferences.preferences, side) { overview, prefs, side ->
            WalletsUiState(
                loading = false,
                wallets = overview.wallets,
                primaryCurrency = prefs.primaryCurrency,
                summary = overview.summary,
                defaultWalletId = prefs.defaultWalletId,
                trend = overview.trend,
                viewMode = prefs.walletsViewMode,
                side = side,
                fxBook = overview.book,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WalletsUiState())

    fun setSide(value: WalletSide) {
        side.value = value
    }

    /** Remembered on this device (DataStore `wallets_view_mode`), so Wallets opens the way it was left. */
    fun setViewMode(mode: WalletsViewMode) {
        viewModelScope.launch { runCatching { preferences.setWalletsViewMode(mode) } }
    }

    private var saving = false

    /** Tester round (2026-11-17): counts wallet [id] as spending money for Safe to spend, or not. */
    fun setSpendable(id: Long, spendable: Boolean) {
        viewModelScope.launch { runCatching { wallets.setSpendable(id, spendable) } }
    }

    /**
     * Validates and persists [draft]. [onResult] receives the first error (null on success) and the saved wallet's id.
     * Re-entrant taps while a save is in flight are ignored to prevent duplicate wallets. Creating a card or loan also
     * sets up the "Debt interest" expense category its payments' interest is recorded under.
     */
    fun save(draft: WalletDraft, decimalSeparator: Char, onResult: (DraftError?, Long?) -> Unit) {
        if (saving) return
        if (draft.name.isBlank()) return onResult(DraftError.NameRequired, null)

        val amount = when (val parsed = MoneyParser.parse(draft.amountText, draft.currencyCode, decimalSeparator)) {
            is MoneyParser.Result.Success -> parsed.money
            MoneyParser.Result.Empty -> com.lucento.app.core.money.Money.zero(draft.currencyCode)
            MoneyParser.Result.Invalid -> return onResult(DraftError.AmountInvalid, null)
            is MoneyParser.Result.TooManyDecimals -> return onResult(DraftError.AmountTooPrecise(parsed.allowed), null)
            MoneyParser.Result.TooLarge -> return onResult(DraftError.AmountTooLarge, null)
            is MoneyParser.Result.Ambiguous, is MoneyParser.Result.WrongCurrency ->
                return onResult(DraftError.AmountUnclear(MoneyParser.clarification(parsed, decimalSeparator).orEmpty()), null)
        }
        val debt = if (draft.type.hasTerms) {
            when (val terms = debtTerms(draft, decimalSeparator)) {
                is DebtParse.Valid -> terms.terms
                is DebtParse.Error -> return onResult(terms.error, null)
            }
        } else {
            null
        }

        // A new card's amount due (tester round 3): only with billing days, where reminders use it.
        val unbilled = if (draft.id == null && draft.type == WalletType.CREDIT_CARD && debt?.statementDay != null &&
            draft.amountDueText.isNotBlank()
        ) {
            val due = when (val parsed = MoneyParser.parse(draft.amountDueText, draft.currencyCode, decimalSeparator)) {
                is MoneyParser.Result.Success -> parsed.money
                else -> return onResult(DraftError.AmountDueInvalid, null)
            }
            when (val split = com.lucento.app.domain.CardSetup.split(amount, due)) {
                com.lucento.app.domain.CardSetup.Split.AllDue -> null
                is com.lucento.app.domain.CardSetup.Split.PartlyDue -> split.unbilled
                com.lucento.app.domain.CardSetup.Split.TooHigh -> return onResult(DraftError.AmountDueTooHigh, null)
            }
        } else {
            null
        }

        // Tester round (2026-11-17): the spending-money choice, and for a card the credit it counts ([CardSpending]).
        val spending = CardSpending.of(draft.type, draft.spendable, draft.spendableCreditText, debt?.creditLimit, draft.currencyCode, decimalSeparator)
        val (spendable, spendableCredit) = when (spending) {
            CardSpending.Unreadable -> return onResult(DraftError.SpendableCreditInvalid, null)
            CardSpending.AboveLimit -> return onResult(DraftError.SpendableCreditTooHigh, null)
            is CardSpending.Save -> spending.spendable to spending.credit
        }
        val extras = com.lucento.app.data.repository.WalletExtras(
            kind = draft.kind?.takeIf { it.type == draft.type },
            iconKey = draft.iconKey,
            spendable = spendable,
            spendableCredit = spendableCredit,
        )

        saving = true
        viewModelScope.launch {
            // Multicurrency: a wallet in another currency is valued at a rate into the main currency (required).
            val main = preferences.preferences.first().primaryCurrency
            val rate = if (draft.currencyCode == main) null else com.lucento.app.core.money.FxRate.parse(draft.fxRateText)
            if (draft.currencyCode != main && rate == null) {
                saving = false
                return@launch onResult(DraftError.RateRequired, null)
            }
            val result = try {
                // Tester round (2026-11-27): a new loan's proceeds, or a new receivable's money lent, saved with it.
                val release = when (val r = ReleaseDraft.of(draft, amount, wallets.observeWallets().first(), decimalSeparator, LocalDate.now())) {
                    null -> null
                    is ReleaseDraft.Problem -> return@launch onResult(r.error, null)
                    is ReleaseDraft.Ready -> WalletRepository.Release(
                        accountId = r.account.id,
                        moved = r.plan.moved,
                        charges = r.plan.charges,
                        date = r.date,
                        key = java.util.UUID.randomUUID().toString(),
                        fx = com.lucento.app.domain.LoanRelease.values(main, draft.type, rate, r.account, r.plan, releaseBook(main, draft, r.account)),
                    )
                }
                val institution = draft.institutionId.takeIf { draft.type != WalletType.CASH }
                if (draft.id == null) {
                    wallets.create(
                        draft.name, draft.type, amount, debt, institution,
                        fxBasisRate = rate, unbilledAtSetup = unbilled, extras = extras, release = release,
                    )
                } else {
                    wallets.update(draft.id, draft.name, draft.type, amount, debt, institution, extras).also { saved ->
                        if (saved is WalletRepository.SaveResult.Saved && rate != null) wallets.setFxBasis(draft.id, rate)
                    }
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                // The database refused the write: the transaction rolled back, so say nothing was saved rather than crash.
                return@launch onResult(DraftError.SaveFailed, null)
            } finally {
                saving = false
            }
            if (result is WalletRepository.SaveResult.Saved) {
                applyDefault(result.id, draft)
                if (draft.id == null && draft.type.isLiability) {
                    categories?.ensure(DebtMath.INTEREST_CATEGORY, CategoryKind.EXPENSE, DebtMath.INTEREST_ICON)
                }
                // A receivable's interest is income; its collections record it under this category (owner round 10).
                if (draft.id == null && draft.type == WalletType.RECEIVABLE) {
                    categories?.ensure(DebtMath.INTEREST_INCOME_CATEGORY, CategoryKind.INCOME, DebtMath.INTEREST_INCOME_ICON)
                }
            }
            onResult(
                when (result) {
                    is WalletRepository.SaveResult.Saved -> null
                    WalletRepository.SaveResult.BlankName -> DraftError.NameRequired
                    WalletRepository.SaveResult.DuplicateName -> DraftError.NameTaken
                    WalletRepository.SaveResult.NegativeBalance -> DraftError.AmountInvalid
                    is WalletRepository.SaveResult.CurrencyLocked -> DraftError.CurrencyLocked(result.usage)
                    is WalletRepository.SaveResult.TypeLocked -> DraftError.TypeLocked(result.usage)
                    WalletRepository.SaveResult.NotFound, WalletRepository.SaveResult.NotPermitted -> DraftError.NotFound
                    is WalletRepository.SaveResult.LimitReached -> DraftError.PlanLimit(
                        result.feature, com.lucento.app.feature.pro.ProCopy.limitReachedLine(result.feature, result.used, result.limit),
                        used = result.used,
                        limit = result.limit,
                    )
                    is WalletRepository.SaveResult.ProRequired ->
                        DraftError.PlanLimit(result.feature, com.lucento.app.feature.pro.ProCopy.lockedLine(result.feature))
                    WalletRepository.SaveResult.ReleaseAccountMissing -> DraftError.ReleaseAccountUnavailable
                    WalletRepository.SaveResult.ReleaseInvalid -> DraftError.ReleaseInvalid
                },
                (result as? WalletRepository.SaveResult.Saved)?.id,
            )
        }
    }

    /**
     * A receivable lent from an account in another currency: that account's book, so the money leaves it at its average
     * ([com.lucento.app.domain.LoanRelease.values]). Null otherwise, and in tests without transactions.
     */
    private suspend fun releaseBook(main: String, draft: WalletDraft, account: Wallet): com.lucento.app.domain.fx.FxBook? {
        if (draft.type != WalletType.RECEIVABLE || draft.currencyCode == main) return null
        val history = transactions?.observeTransactions()?.first()?.filter { it.walletId == account.id } ?: return null
        return com.lucento.app.domain.fx.FxLedger.build(main, listOf(account), history)
    }

    private sealed interface DebtParse {
        data class Valid(val terms: DebtTerms) : DebtParse
        data class Error(val error: DraftError) : DebtParse
    }

    /**
     * The draft's debt details: an optional rate, and for monthly repayment the term and instalment (both required).
     * A credit card adds an optional limit and optional billing days, which come as a pair.
     */
    private fun debtTerms(draft: WalletDraft, decimalSeparator: Char): DebtParse {
        val base = when (val terms = repaymentTerms(draft, decimalSeparator)) {
            is DebtParse.Valid -> terms.terms
            is DebtParse.Error -> return terms
        }
        if (draft.type != WalletType.CREDIT_CARD) return DebtParse.Valid(base)
        val parsedLimit = MoneyParser.parse(draft.creditLimitText, draft.currencyCode, decimalSeparator)
        MoneyParser.clarification(parsedLimit, decimalSeparator)?.let { return DebtParse.Error(DraftError.CreditLimitUnclear(it)) }
        val limit = when (parsedLimit) {
            MoneyParser.Result.Empty -> null
            is MoneyParser.Result.Success -> parsedLimit.money.takeIf { it.amountMinor > 0 } ?: return DebtParse.Error(DraftError.CreditLimitInvalid)
            else -> return DebtParse.Error(DraftError.CreditLimitInvalid)
        }
        val statement = draft.statementDayText.trim()
        val due = draft.dueDayText.trim()
        val days = when {
            statement.isEmpty() && due.isEmpty() -> null to null
            else -> {
                val s = statement.toIntOrNull()?.takeIf { it in 1..31 }
                val d = due.toIntOrNull()?.takeIf { it in 1..31 }
                if (s == null || d == null) return DebtParse.Error(DraftError.BillingDaysInvalid)
                s to d
            }
        }
        return DebtParse.Valid(base.copy(creditLimit = limit, statementDay = days.first, dueDay = days.second))
    }

    /** The rate and the repayment plan; a card keeps whatever plan it already had (cards no longer choose one). */
    private fun repaymentTerms(draft: WalletDraft, decimalSeparator: Char): DebtParse {
        val rate = when (val r = DebtMath.parseRate(draft.interestText)) {
            DebtMath.RateResult.Empty -> null
            is DebtMath.RateResult.Valid -> r.bps
            DebtMath.RateResult.Invalid -> return DebtParse.Error(DraftError.InterestInvalid)
        }
        if (draft.repayment == DebtRepayment.ONE_TIME) return DebtParse.Valid(DebtTerms(interestRateBps = rate))
        val months = draft.termMonthsText.trim().toIntOrNull()?.takeIf { it in 1..DebtTerms.MAX_TERM_MONTHS }
            ?: return DebtParse.Error(DraftError.TermInvalid)
        val parsedInstallment = MoneyParser.parse(draft.installmentText, draft.currencyCode, decimalSeparator)
        MoneyParser.clarification(parsedInstallment, decimalSeparator)?.let { return DebtParse.Error(DraftError.InstallmentUnclear(it)) }
        val installment = (parsedInstallment as? MoneyParser.Result.Success)
            ?.money?.takeIf { it.amountMinor > 0 }
            ?: return DebtParse.Error(DraftError.InstallmentInvalid)
        return DebtParse.Valid(DebtTerms(interestRateBps = rate, repayment = DebtRepayment.MONTHLY, termMonths = months, installment = installment))
    }

    /**
     * The editor's draft of [wallet] with its real Default switch, once the list (and so the default) has loaded: a tap
     * on Edit while it loads opens the editor a moment later rather than with the switch off, which saving would apply
     * (a default card edited from the budget card stopped being the default; QA 2026-11-19).
     */
    suspend fun draftFor(wallet: Wallet): WalletDraft {
        val loaded = uiState.first { !it.loading }
        return wallet.toDraft(isDefault = wallet.id == loaded.defaultWalletId)
    }

    /** Makes the saved wallet the default, or stops it being one (unticked, or changed to a non-spending type). */
    private suspend fun applyDefault(id: Long, draft: WalletDraft) {
        val current = preferences.preferences.first().defaultWalletId
        when {
            draft.isDefault && draft.type.canBeDefault -> if (current != id) preferences.setDefaultWallet(id)
            current == id -> preferences.setDefaultWallet(null)
        }
    }

    /** Deletes an empty wallet; [onResult] says whether it was deleted or what still uses it. */
    /** Lucento Shared: the Owner labels a wallet Shared, theirs or their Partner's (an organizational label). */
    fun setClassification(id: Long, classification: com.lucento.app.domain.WalletClassification) {
        viewModelScope.launch { wallets.setClassification(id, classification) }
    }

    fun delete(id: Long, onResult: (WalletRepository.DeleteResult) -> Unit) {
        viewModelScope.launch { onResult(wallets.delete(id)) }
    }

    companion object {
        val Factory = containerFactory { WalletsViewModel(it.wallets, it.preferences, it.categories, it.transactions) }
    }
}

/**
 * What the wallet editor saves for spending money (tester round, 2026-11-17). A card counts credit only with a limit:
 * the credit entered must read as an amount ([Unreadable]) no larger than the limit ([AboveLimit]). Without a limit
 * (cleared, or a type changed to card) the choice saves as off rather than being refused — the switch can't be used
 * without one, so refusing would leave no way to save (QA, 2026-11-17). A card's credit turned off is kept as zero, not
 * cleared, so the change syncs. Other types keep their choice and never count credit.
 */
internal sealed interface CardSpending {
    data class Save(val spendable: Boolean?, val credit: Money?) : CardSpending
    data object Unreadable : CardSpending
    data object AboveLimit : CardSpending

    companion object {
        fun of(
            type: WalletType,
            spendable: Boolean?,
            creditText: String,
            limit: Money?,
            currencyCode: String,
            decimalSeparator: Char,
        ): CardSpending {
            if (type != WalletType.CREDIT_CARD) return Save(spendable, null)
            if (spendable == true && limit != null) {
                val credit = (MoneyParser.parse(creditText, currencyCode, decimalSeparator) as? MoneyParser.Result.Success)
                    ?.money?.takeIf { it.amountMinor > 0L } ?: return Unreadable
                return if (credit > limit) AboveLimit else Save(true, credit)
            }
            val choice = if (spendable == true) false else spendable
            val credit = if (creditText.isNotBlank() || spendable == true) Money.zero(currencyCode) else null
            return Save(choice, credit)
        }
    }
}

/**
 * A new loan's or receivable's release as the editor saves it (tester round, 2026-11-27): the draft read into the
 * account, the split ([com.lucento.app.domain.LoanRelease.plan]) and the day, or the first problem in the order the form
 * shows them (amount, account, charges, day). Null when nothing is to be recorded: the switch is off, the wallet isn't
 * new, or its type takes none.
 */
internal sealed interface ReleaseDraft {
    data class Ready(val account: Wallet, val plan: com.lucento.app.domain.LoanRelease.Plan.Ready, val date: LocalDate) : ReleaseDraft
    data class Problem(val error: DraftError) : ReleaseDraft

    companion object {
        fun of(draft: WalletDraft, owed: Money, wallets: List<Wallet>, decimalSeparator: Char, today: LocalDate): ReleaseDraft? {
            if (draft.id != null || !draft.recordRelease || !com.lucento.app.domain.LoanRelease.appliesTo(draft.type)) return null
            // No account in this currency at all: the editor shows the switch off, so nothing is recorded (QA, 2026-11-27).
            if (wallets.none { com.lucento.app.domain.LoanRelease.canUse(it, draft.currencyCode) }) return null
            if (owed.amountMinor <= 0L) return Problem(DraftError.ReleaseNeedsAmount)
            val accountId = draft.releaseAccountId ?: return Problem(DraftError.ReleaseAccountRequired)
            val account = wallets.firstOrNull { it.id == accountId }
                ?.takeIf { com.lucento.app.domain.LoanRelease.canUse(it, draft.currencyCode) }
                ?: return Problem(DraftError.ReleaseAccountUnavailable)
            val plan = when (val split = split(draft, owed, decimalSeparator)) {
                is Split.Plan -> split.plan
                is Split.Error -> return Problem(split.error)
            }
            val date = draft.releaseDate ?: today
            if (date.isAfter(today)) return Problem(DraftError.ReleaseDateInFuture)
            return Ready(account, plan, date)
        }

        private sealed interface Split {
            data class Plan(val plan: com.lucento.app.domain.LoanRelease.Plan.Ready) : Split
            data class Error(val error: DraftError) : Split
        }

        /**
         * The split the fields describe: from what arrived when the person typed it (a loan only), otherwise from the
         * charges (none when empty). A receivable has neither field, so whatever they hold is ignored.
         */
        private fun split(draft: WalletDraft, owed: Money, decimalSeparator: Char): Split {
            val release = com.lucento.app.domain.LoanRelease
            val loan = draft.type == WalletType.LOAN
            val result = if (loan && draft.receivedText.isNotBlank()) {
                val parsed = MoneyParser.parse(draft.receivedText, draft.currencyCode, decimalSeparator)
                MoneyParser.clarification(parsed, decimalSeparator)?.let { return Split.Error(DraftError.ReceivedUnclear(it)) }
                val received = (parsed as? MoneyParser.Result.Success)?.money?.takeIf { !it.isNegative }
                    ?: return Split.Error(DraftError.ReceivedInvalid)
                release.planReceived(owed, received)
            } else {
                val charges = if (!loan) {
                    null
                } else {
                    val parsed = MoneyParser.parse(draft.chargesText, draft.currencyCode, decimalSeparator)
                    MoneyParser.clarification(parsed, decimalSeparator)?.let { return Split.Error(DraftError.ChargesUnclear(it)) }
                    when (parsed) {
                        MoneyParser.Result.Empty -> null
                        is MoneyParser.Result.Success -> parsed.money.takeIf { !it.isNegative } ?: return Split.Error(DraftError.ChargesInvalid)
                        else -> return Split.Error(DraftError.ChargesInvalid)
                    }
                }
                release.plan(draft.type, owed, charges)
            }
            return when (result) {
                is com.lucento.app.domain.LoanRelease.Plan.Ready -> Split.Plan(result)
                com.lucento.app.domain.LoanRelease.Plan.NothingOwed -> Split.Error(DraftError.ReleaseNeedsAmount)
                com.lucento.app.domain.LoanRelease.Plan.ChargesTooHigh -> Split.Error(DraftError.ChargesTooHigh)
                com.lucento.app.domain.LoanRelease.Plan.NothingReceived -> Split.Error(DraftError.ReceivedInvalid)
                com.lucento.app.domain.LoanRelease.Plan.ReceivedTooHigh -> Split.Error(DraftError.ReceivedTooHigh)
            }
        }
    }
}
