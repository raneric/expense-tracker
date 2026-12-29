package com.app.expensetracker.model

import com.app.expensetracker.MADAGASCAR
import com.app.expensetracker.at
import com.app.expensetracker.withdrawal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/** The reason cases are the website's `computingFunction.test.ts`. */
class DashboardMetricsTest {
    private fun spending(vararg details: Pair<String, Double>, isForecast: Boolean = false) = withdrawal(
        details = details.map { (reason, price) -> WithdrawalDetail(reason, price) },
        amount = details.sumOf { it.second },
        isForecast = isForecast,
    )

    private fun totals(vararg withdrawals: Withdrawal) =
        amountsByReason(withdrawals.toList()).map { it.reason to it.amount }

    @Test
    fun `sums prices of the same reason across withdrawals`() = assertEquals(
        listOf("Openrouter credit" to 35_000.0, "Food" to 30_000.0),
        totals(
            spending("Openrouter credit" to 25_000.0),
            spending("Openrouter credit" to 10_000.0),
            spending("Food" to 30_000.0),
        ),
    )

    @Test
    fun `sums every detail of one withdrawal`() = assertEquals(
        listOf("Groceries" to 20_000.0, "Food" to 15_000.0),
        totals(spending("Groceries" to 20_000.0, "Food" to 15_000.0)),
    )

    @Test
    fun `ignores withdrawals without details`() {
        assertEquals(emptyList<Any>(), totals(spending()))
        assertEquals(emptyList<Any>(), totals())
    }

    @Test
    fun `leaves out reasons that add up to 0`() =
        assertEquals(listOf("Gas" to 42_000.0), totals(spending("Food" to 0.0, "Gas" to 42_000.0)))

    @Test
    fun `sorts the largest first`() = assertEquals(
        listOf(315_000.0, 30_000.0, 13_500.0),
        totals(spending("Rent" to 13_500.0), spending("Medical" to 315_000.0), spending("Food" to 30_000.0))
            .map { it.second },
    )

    @Test
    fun `keeps reasons with different capitals apart`() = assertEquals(
        listOf("Food" to 10_000.0, "food" to 5_000.0),
        totals(spending("Food" to 10_000.0), spending("food" to 5_000.0)),
    )

    @Test
    fun `returns every reason, leaving the top 10 to the caller`() =
        assertEquals(12, totals(*Array(12) { spending("Reason $it" to it + 1.0) }).size)

    @Test
    fun `keeps the original order for equal amounts`() = assertEquals(
        listOf("Third", "First", "Second"),
        totals(spending("First" to 10_000.0), spending("Second" to 10_000.0), spending("Third" to 30_000.0))
            .map { it.first },
    )

    @Test
    fun `counts forecasts, leaving that filter to the caller`() =
        assertEquals(listOf("Rent" to 13_500.0), totals(spending("Rent" to 13_500.0, isForecast = true)))

    private val december = listOf(
        withdrawal(date = at("2026-12-30T00:00"), amount = 100.0, isForecast = true),
        withdrawal(date = at("2026-12-13T23:59"), amount = 20.0),
        // 21:00 UTC on Sunday the 6th, but already Monday in Madagascar.
        withdrawal(date = at("2026-12-07T00:00"), amount = 5.0),
        withdrawal(date = at("2026-12-02T10:00"), amount = 50.0, isForecast = true),
    )

    @Test
    fun `weeks run Monday to Sunday and keep forecasts with their own week`() = assertEquals(
        listOf(
            WeeklySpending(LocalDate.of(2026, 11, 30), spent = 0.0, withForecast = 50.0),
            WeeklySpending(LocalDate.of(2026, 12, 7), spent = 25.0, withForecast = 25.0),
            WeeklySpending(LocalDate.of(2026, 12, 28), spent = 0.0, withForecast = 100.0),
        ),
        weeklySpending(december, MADAGASCAR),
    )

    private val savings = listOf(
        Saving("s1", 300.0, at("2026-10-31T00:00")),
        Saving("s2", 400.0, at("2026-11-30T00:00")),
    )

    @Test
    fun `the balance adds the last saving to what is left of the salary`() {
        val metrics = dashboardMetrics(december, savings, salary = 1_000.0, MADAGASCAR)
        assertEquals(400.0 + 1_000 - 25, metrics.balance, 0.0)
        assertEquals(1_000.0 - 175, metrics.forecastSaving, 0.0)
        assertEquals(400.0, metrics.previousSaving, 0.0)
        assertEquals(300.0, metrics.savingBeforePrevious, 0.0)
    }

    @Test
    fun `without a salary the balance is the last saving`() {
        listOf(null, 0.0).forEach { salary ->
            val metrics = dashboardMetrics(december, savings, salary, MADAGASCAR)
            assertEquals(400.0, metrics.balance, 0.0)
            assertEquals(0.0, metrics.forecastSaving, 0.0)
        }
    }
}
