package com.lucento.app.feature.onboarding

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.lucento.app.core.crash.CrashReportsFlag
import com.lucento.app.core.money.Money
import com.lucento.app.data.local.WalletDao
import com.lucento.app.data.local.WalletEntity
import com.lucento.app.data.preferences.UserPreferencesRepository
import com.lucento.app.data.repository.CategoryRepository
import com.lucento.app.data.repository.FakeCategoryDao
import com.lucento.app.data.repository.FakeTransactionDao
import com.lucento.app.data.repository.FakeWalletDao
import com.lucento.app.data.repository.WalletRepository
import com.lucento.app.domain.CategoryKind
import com.lucento.app.domain.QuickStart
import com.lucento.app.domain.WalletType
import com.lucento.app.feature.budget.CategoryPicks
import com.lucento.app.feature.widget.WidgetLaunch
import com.lucento.app.feature.widget.WidgetLaunches
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** What the quick start writes, and what a second try does after one that stopped half-way. */
class QuickStartViewModelTest {
    @get:Rule val folder = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val preferences by lazy {
        UserPreferencesRepository(
            PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "user_preferences.preferences_pb") },
            object : CrashReportsFlag.Store {
                override fun getBoolean(key: String, default: Boolean) = default
                override fun commit(edits: Map<String, Boolean>) = Unit
            },
        )
    }

    private val walletDao = FakeWalletDao()
    private val transactionDao = FakeTransactionDao()
    private val categoryDao = FakeCategoryDao()
    private val categories = CategoryRepository(categoryDao, clock = { 1L })
    private val viewModels = ViewModelStore()

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        clearLaunch()
    }

    @After fun tearDown() {
        clearLaunch()
        viewModels.clear()
        scope.cancel()
        Dispatchers.resetMain()
    }

    private fun clearLaunch() = WidgetLaunches.pending.value?.let(WidgetLaunches::consume)

    private fun viewModel(dao: WalletDao = walletDao): OnboardingViewModel = ViewModelProvider(
        viewModels,
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = OnboardingViewModel(
                SavedStateHandle(), preferences, categories, wallets = WalletRepository(dao, transactionDao, clock = { 1L }),
            ) as T
        },
    )[OnboardingViewModel::class.java]

    private suspend fun until(condition: suspend () -> Boolean) = withTimeout(10_000) { while (!condition()) delay(10) }
    private suspend fun completed() = preferences.preferences.first().onboardingComplete
    private fun expenseCategories() = categoryDao.rows.value.count { it.kind == CategoryKind.EXPENSE.name && !it.archived }

    @Test fun `one page writes the categories and one account, then opens the composer`() = runBlocking {
        val vm = viewModel()
        vm.selectCurrency("PHP")
        vm.setPayFrom(QuickStart.PayFrom.BANK)
        vm.setQuickBalance("1500")
        vm.finishQuickStart()
        vm.finishQuickStart() // a double tap
        until { completed() }

        val wallet = walletDao.rows.value.single()
        assertEquals("Bank account", wallet.name)
        assertEquals(WalletType.BANK.name, wallet.type)
        assertEquals(Money(150_000, "PHP"), Money(wallet.openingBalanceMinor, wallet.currencyCode))
        assertEquals("PHP", preferences.preferences.first().primaryCurrency)
        assertEquals(12, expenseCategories())
        assertTrue(WidgetLaunches.pending.value is WidgetLaunch.Composer)
    }

    @Test fun `a failed save leaves setup open, says so and opens nothing`() = runBlocking {
        var broken = true
        val vm = viewModel(
            object : WalletDao by walletDao {
                override suspend fun insert(wallet: WalletEntity): Long =
                    if (broken) throw IllegalStateException("disk full") else walletDao.insert(wallet)
            },
        )
        vm.selectCurrency("USD")
        vm.finishQuickStart()
        until { vm.error.value != null }
        assertFalse(completed())
        assertFalse(vm.quickBusy.value)
        assertNull(WidgetLaunches.pending.value)

        broken = false
        vm.finishQuickStart()
        until { completed() }
        assertEquals(1, walletDao.rows.value.size)
        assertEquals("the categories aren't added twice", 12, expenseCategories())
    }

    @Test fun `a second try brings the account an earlier one left to the answers on the page`() = runBlocking {
        WalletRepository(walletDao, transactionDao, clock = { 1L }).create("Cash", WalletType.CASH, Money.zero("USD"))
        val vm = viewModel()
        vm.selectCurrency("PHP")
        vm.setPayFrom(QuickStart.PayFrom.E_WALLET)
        vm.finishQuickStart()
        until { completed() }
        val wallet = walletDao.rows.value.single()
        assertEquals("E-wallet", wallet.name)
        assertEquals("the account and the locked main currency agree", preferences.preferences.first().primaryCurrency, wallet.currencyCode)
    }

    @Test fun `accounts already here in another currency stop it, so the main currency never disagrees`() = runBlocking {
        val repository = WalletRepository(walletDao, transactionDao, clock = { 1L })
        repository.create("Cash", WalletType.CASH, Money.zero("USD"))
        repository.create("Bank", WalletType.BANK, Money.zero("USD"))
        val vm = viewModel()
        vm.selectCurrency("PHP")
        vm.finishQuickStart()
        until { vm.error.value != null }
        assertFalse(completed())
        assertEquals(2, walletDao.rows.value.size)
    }

    @Test fun `an unclear balance is asked about, and changing the currency clears the question`() = runBlocking {
        val vm = viewModel()
        vm.selectCurrency("JPY")
        vm.setQuickBalance("12.5")
        vm.finishQuickStart()
        assertNotNull(vm.quickBalanceError.value)
        assertTrue(walletDao.rows.value.isEmpty())
        vm.selectCurrency("USD")
        assertNull(vm.quickBalanceError.value)
    }

    @Test fun `with no categories left from the step-by-step setup the everyday ones are used`() = runBlocking {
        val vm = viewModel()
        vm.setPicks(CategoryPicks())
        assertEquals(12, vm.quickPicks(vm.picks.value).count)
        vm.finishQuickStart()
        until { completed() }
        assertEquals(12, expenseCategories())
    }
}
