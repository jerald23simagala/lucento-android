package com.lucento.app.feature.onboarding

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.lucento.app.LucentoApplication
import com.lucento.app.MainActivity
import com.lucento.app.domain.CategoryKind
import com.lucento.app.domain.WalletType
import com.lucento.app.feature.widget.WidgetLaunches
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** What a new person does by default, on a fresh install: Get started, one page, the first expense, saved. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class QuickStartFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val container get() =
        (InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as LucentoApplication).container

    private fun tap(text: String) {
        compose.waitUntilAtLeastOneExists(hasText(text), 15_000)
        compose.onNodeWithText(text).performClick()
    }

    @Test fun fromAFreshInstallToASavedExpense() {
        tap("Get started")
        compose.waitUntilAtLeastOneExists(hasText("Record my first expense"), 15_000)
        // Turning the phone keeps the page.
        compose.activityRule.scenario.recreate()
        tap("Record my first expense")

        // The composer opens by itself, once, with the keyboard's field ready.
        compose.waitUntilAtLeastOneExists(hasText("Add transactions"), 20_000)
        compose.onNode(hasSetTextAction()).performTextInput("coffee 5")
        compose.waitUntilAtLeastOneExists(hasContentDescription("Send"), 10_000)
        compose.onNodeWithContentDescription("Send").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Save", substring = true), 10_000)
        compose.onNode(hasText("Save 1", substring = true)).performClick()
        compose.waitUntil(15_000) { runBlocking { container.transactions.observeTransactions().first().size == 1 } }

        runBlocking {
            val wallet = container.wallets.observeWallets().first().single()
            assertEquals("Cash", wallet.name)
            assertEquals(WalletType.CASH, wallet.type)
            val preferences = container.preferences.preferences.first()
            assertTrue(preferences.onboardingComplete)
            assertEquals(wallet.balance.currencyCode, preferences.primaryCurrency)
            assertEquals(12, container.categories.observeCategories().first().count { it.kind == CategoryKind.EXPENSE && !it.archived })
        }
        assertNull("the composer isn't waiting to open again", WidgetLaunches.pending.value)
    }
}
