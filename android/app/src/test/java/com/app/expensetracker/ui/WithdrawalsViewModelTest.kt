package com.app.expensetracker.ui

import com.app.expensetracker.FakeAuthRepository
import com.app.expensetracker.FakeWithdrawalRepository
import com.app.expensetracker.MainDispatcherRule
import com.app.expensetracker.at
import com.app.expensetracker.clockAt
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.model.Period.Preset
import com.app.expensetracker.ui.withdrawals.WithdrawalsViewModel
import com.app.expensetracker.withdrawal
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
class WithdrawalsViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val auth = FakeAuthRepository().apply { currentUser.tryEmit(User("uid", "me@example.com")) }
    private val repository = FakeWithdrawalRepository(
        withdrawal(id = "november", date = at("2026-11-20T00:00"), amount = 5_000.0),
        withdrawal(id = "december", date = at("2026-12-10T00:00"), amount = 20_000.0),
        withdrawal(id = "forecast", date = at("2026-12-30T00:00"), amount = 10_000.0, isForecast = true),
    )

    // Lazy, so that it starts after the rule has replaced the main dispatcher.
    private val viewModel by lazy { WithdrawalsViewModel(auth, repository, clockAt("2026-12-15T10:00")) }

    private fun TestScope.watch() {
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
    }

    private val shownIds get() = viewModel.state.value.withdrawals?.map { it.id }

    @Test
    fun `starts on this month, newest first, with forecasts counted apart`() = runTest {
        watch()
        assertEquals(listOf("forecast", "december"), shownIds)
        assertEquals(20_000.0, viewModel.state.value.spent, 0.0)
        assertEquals(30_000.0, viewModel.state.value.withForecast, 0.0)
    }

    @Test
    fun `changing the period changes the list`() = runTest {
        watch()
        viewModel.onPeriodChange(Preset.PreviousMonth)
        runCurrent()
        assertEquals(listOf("november"), shownIds)
        assertEquals(Preset.PreviousMonth, viewModel.state.value.period)
    }

    @Test
    fun `marking done and deleting update the list`() = runTest {
        watch()
        viewModel.markDone(viewModel.state.value.withdrawals!!.first())
        runCurrent()
        assertEquals(30_000.0, viewModel.state.value.spent, 0.0)

        viewModel.delete(viewModel.state.value.withdrawals!!.first())
        runCurrent()
        assertEquals(listOf("december"), shownIds)
    }

    @Test
    fun `a failed load can be retried`() = runTest {
        repository.readFailure = DataFailure.PermissionDenied
        watch()
        assertEquals(DataFailure.PermissionDenied, viewModel.state.value.failure)

        repository.readFailure = null
        viewModel.retry()
        runCurrent()
        assertNull(viewModel.state.value.failure)
        assertEquals(2, shownIds?.size)
    }

    @Test
    fun `signing out clears the list`() = runTest {
        watch()
        assertEquals(2, shownIds?.size)

        auth.signOut()
        runCurrent()
        assertNull(viewModel.state.value.withdrawals)
    }

    @Test
    fun `a change refused by the server is reported`() = runTest {
        assertNull(viewModel.writeFailure.value)
        repository.writeFailures.emit(DataFailure.PermissionDenied)
        assertEquals(DataFailure.PermissionDenied, viewModel.writeFailure.value)
        viewModel.onWriteFailureShown()
        assertNull(viewModel.writeFailure.value)
    }
}
