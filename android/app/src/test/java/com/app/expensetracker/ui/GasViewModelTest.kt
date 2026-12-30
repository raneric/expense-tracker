package com.app.expensetracker.ui

import com.app.expensetracker.FakeAuthRepository
import com.app.expensetracker.FakeGasReminders
import com.app.expensetracker.FakeGasRepository
import com.app.expensetracker.MainDispatcherRule
import com.app.expensetracker.at
import com.app.expensetracker.clockAt
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.gasBottle
import com.app.expensetracker.model.GasStage
import com.app.expensetracker.ui.gas.GasViewModel
import com.app.expensetracker.ui.gas.weeksOf
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GasViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val auth = FakeAuthRepository().apply { currentUser.tryEmit(User("uid", "me@example.com")) }
    private val gas = FakeGasRepository(
        gasBottle("b1", "2026-11-01T00:00", GasStage.Previous, totalDays = 30),
        gasBottle("b2", "2026-12-01T18:00", GasStage.Current),
    )

    // Lazy, so that it starts after the rule has replaced the main dispatcher.
    private val viewModel by lazy { GasViewModel(auth, gas, FakeGasReminders(), clockAt("2026-12-15T10:00")) }

    @Test
    fun `logging a bottle moves the others on, each time`() = runTest {
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()

        viewModel.startBottle(52_000.0, LocalDate.of(2026, 12, 10))
        runCurrent()
        viewModel.startBottle(53_000.0, LocalDate.of(2026, 12, 15))
        runCurrent()

        assertEquals(
            listOf(GasStage.Done, GasStage.Done, GasStage.Previous, GasStage.Current),
            gas.stored.value.map { it.stage },
        )
        // Midnight for a past day, and now for today.
        assertEquals(at("2026-12-10T00:00"), gas.stored.value[2].start)
        assertEquals(at("2026-12-15T10:00"), gas.stored.value[3].start)
        assertEquals(listOf(30, 8, 5, 0), gas.stored.value.map { it.totalDays })
    }

    @Test
    fun `a bottle never ends before it started`() = runTest {
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        viewModel.startBottle(52_000.0, LocalDate.of(2026, 12, 1))
        runCurrent()
        assertEquals(at("2026-12-01T18:00"), gas.stored.value[1].end)
        assertEquals(0, gas.stored.value[1].totalDays)
    }

    @Test
    fun `calendar weeks run from Monday to Sunday`() {
        val weeks = weeksOf(YearMonth.of(2026, 12))
        assertEquals(5, weeks.size)
        assertEquals(listOf(null, 1, 2, 3, 4, 5, 6), weeks.first().map { it?.dayOfMonth })
        assertEquals(listOf(28, 29, 30, 31, null, null, null), weeks.last().map { it?.dayOfMonth })
    }
}
