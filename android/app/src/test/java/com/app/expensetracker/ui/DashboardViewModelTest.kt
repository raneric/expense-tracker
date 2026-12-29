package com.app.expensetracker.ui

import com.app.expensetracker.FakeAuthRepository
import com.app.expensetracker.FakeProfileRepository
import com.app.expensetracker.FakeSavingRepository
import com.app.expensetracker.FakeWithdrawalRepository
import com.app.expensetracker.MainDispatcherRule
import com.app.expensetracker.at
import com.app.expensetracker.clockAt
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.model.Period.Preset
import com.app.expensetracker.model.Profile
import com.app.expensetracker.model.Saving
import com.app.expensetracker.ui.dashboard.DashboardViewModel
import com.app.expensetracker.withdrawal
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val auth = FakeAuthRepository().apply { currentUser.tryEmit(User("uid", "me@example.com")) }
    private val withdrawals = FakeWithdrawalRepository(
        withdrawal(id = "november", date = at("2026-11-20T00:00"), amount = 5_000.0),
        withdrawal(id = "december", date = at("2026-12-10T00:00"), amount = 20_000.0),
    )
    private val savings = FakeSavingRepository(Saving("s1", 50_000.0, at("2026-10-31T00:00")))
    private val profile = FakeProfileRepository(Profile(salary = 100_000.0))

    // Lazy, so that it starts after the rule has replaced the main dispatcher.
    private val viewModel by lazy {
        DashboardViewModel(auth, withdrawals, savings, profile, clockAt("2026-12-15T10:00"))
    }

    private val metrics get() = viewModel.state.value.metrics!!

    private fun TestScope.watch() {
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
    }

    @Test
    fun `follows the period, the savings and the salary`() = runTest {
        watch()
        assertEquals(130_000.0, metrics.balance, 0.0)

        viewModel.onPeriodChange(Preset.PreviousMonth)
        runCurrent()
        assertEquals(5_000.0, metrics.spent, 0.0)

        profile.stored.value = Profile(salary = 200_000.0)
        runCurrent()
        assertEquals(245_000.0, metrics.balance, 0.0)
    }

    @Test
    fun `a saving is dated now for today and at midnight for another day`() = runTest {
        watch()
        viewModel.addSaving(70_000.0, LocalDate.of(2026, 11, 30))
        viewModel.addSaving(80_000.0, LocalDate.of(2026, 12, 15))
        runCurrent()

        assertEquals(
            listOf(at("2026-10-31T00:00"), at("2026-11-30T00:00"), at("2026-12-15T10:00")),
            savings.stored.value.map { it.month },
        )
        assertEquals(80_000.0, metrics.previousSaving, 0.0)
        assertEquals(70_000.0, metrics.savingBeforePrevious, 0.0)
    }

    @Test
    fun `a failed load can be retried`() = runTest {
        withdrawals.readFailure = DataFailure.PermissionDenied
        watch()
        assertEquals(DataFailure.PermissionDenied, viewModel.state.value.failure)

        withdrawals.readFailure = null
        viewModel.retry()
        runCurrent()
        assertNull(viewModel.state.value.failure)
        assertEquals(20_000.0, metrics.spent, 0.0)
    }
}
