package com.lucento.app.domain

import com.lucento.app.core.money.Money
import com.lucento.app.domain.capture.EntryExamples
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class QuickStartTest {
    private fun balance(text: String, code: String = "USD", separator: Char = '.', locale: Locale = Locale.US) =
        QuickStart.balance(text, code, separator, locale)

    @Test fun `an empty balance opens the account at zero`() {
        assertEquals(QuickStart.Balance.Ready(Money.zero("PHP")), balance("  ", "PHP"))
    }

    @Test fun `a balance is read in the main currency's own minor units`() {
        assertEquals(QuickStart.Balance.Ready(Money(125050, "USD")), balance("1,250.50"))
        assertEquals(QuickStart.Balance.Ready(Money(1250, "JPY")), balance("1250", "JPY"))
        assertEquals(QuickStart.Balance.Ready(Money(12500, "BHD")), balance("12.5", "BHD"))
        assertEquals(QuickStart.Balance.Ready(Money(125050, "EUR")), balance("1250,50", "EUR", ','))
    }

    @Test fun `anything unclear is asked about and never becomes an amount`() {
        listOf("abc", "12.345", "99999999999999999999", "-5").forEach { text ->
            val answer = balance(text)
            assertTrue("$text gave $answer", answer is QuickStart.Balance.Problem && answer.message.isNotBlank())
        }
    }

    @Test fun `grouping that could be a decimal is asked about, not guessed`() {
        assertTrue(balance("1.000") is QuickStart.Balance.Problem)
        assertTrue(balance("1.000,50", "EUR", ',', Locale.GERMANY) is QuickStart.Balance.Ready)
    }

    @Test fun `every way to pay opens a money account that can take an entry`() {
        QuickStart.PayFrom.entries.forEach {
            assertFalse(it.walletType.isLiability)
            assertTrue(it.walletType.acceptsTransactions)
            assertTrue(it.accountName.isNotBlank())
        }
        assertEquals(QuickStart.PayFrom.CASH, QuickStart.PayFrom.fromKey("nonsense"))
    }

    @Test fun `examples are whole numbers sized for the currency`() {
        assertEquals("12", EntryExamples.forCurrency("USD").lunch)
        assertEquals("250", EntryExamples.forCurrency("PHP").lunch)
        assertEquals("12000", EntryExamples.forCurrency("IDR").lunch)
        listOf("USD", "PHP", "IDR").map(EntryExamples::forCurrency).forEach { e ->
            listOf(e.coffee, e.lunch, e.groceries, e.dinner, e.bus, e.taxi, e.salary, e.transfer).forEach { assertTrue(it.all(Char::isDigit)) }
        }
    }
}
