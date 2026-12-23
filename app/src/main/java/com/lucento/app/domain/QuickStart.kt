package com.lucento.app.domain

import com.lucento.app.core.money.Money
import com.lucento.app.core.money.MoneyParser
import java.util.Locale

/**
 * The short way in (product audit, December 2026): one page, then the first entry. It asks only for what an entry can't
 * be saved without, an account in the main currency, and leaves the rest (more accounts, budgets, goals, sync) to
 * Home's Getting started card and Settings. The step-by-step setup ([GuidedSetup]) stays one tap away.
 */
object QuickStart {
    /** Where someone usually pays from. Only accounts that can be opened with a type and a balance are offered. */
    enum class PayFrom(val spendType: SpendType, val accountName: String) {
        CASH(SpendType.CASH, "Cash"),
        BANK(SpendType.BANK, "Bank account"),
        E_WALLET(SpendType.E_WALLET, "E-wallet"),
        ;

        val walletType: WalletType get() = spendType.walletType

        companion object {
            /** Works for everyone without a bank's name or a balance to look up. */
            val DEFAULT = CASH

            fun fromKey(key: String?): PayFrom = entries.firstOrNull { it.name == key } ?: DEFAULT
        }
    }

    sealed interface Balance {
        data class Ready(val money: Money) : Balance
        data class Problem(val message: String) : Balance
    }

    /** The optional balance: empty opens the account at zero, and anything unclear is asked about, never guessed. */
    fun balance(
        text: String,
        currencyCode: String,
        decimalSeparator: Char,
        locale: Locale = Locale.getDefault(),
    ): Balance = when (val parsed = MoneyParser.parse(text, currencyCode, decimalSeparator, locale)) {
        MoneyParser.Result.Empty -> Balance.Ready(Money.zero(currencyCode))
        is MoneyParser.Result.Success ->
            if (parsed.money.isNegative) Balance.Problem("Enter zero or more.") else Balance.Ready(parsed.money)
        is MoneyParser.Result.TooManyDecimals ->
            Balance.Problem(if (parsed.allowed == 0) "Use whole amounts for this currency." else "Use up to ${parsed.allowed} decimal places.")
        MoneyParser.Result.TooLarge -> Balance.Problem("That amount is too large.")
        else -> Balance.Problem(MoneyParser.clarification(parsed, decimalSeparator, locale) ?: "Enter a number, or leave it empty.")
    }
}
