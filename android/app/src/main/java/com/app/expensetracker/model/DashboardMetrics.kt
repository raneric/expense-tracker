package com.app.expensetracker.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * Everything the dashboard shows, calculated like the website's
 * `useDashboardMetrics.ts` and `computingFunction.ts`.
 */
data class DashboardMetrics(
    /** The last saving, plus what is left of the salary after the spending so far. */
    val balance: Double,
    /** The last two recorded savings, 0 when missing. */
    val previousSaving: Double,
    val savingBeforePrevious: Double,
    /** What will be left of the salary once the forecasts are spent too. */
    val forecastSaving: Double,
    val spent: Double,
    val spentWithForecast: Double,
    val weeks: List<WeeklySpending>,
    val topReasons: List<ReasonTotal>,
    /** Oldest first. */
    val savings: List<Saving>,
    val hasSalary: Boolean,
)

/** Spending from [monday] to the Sunday after it. */
data class WeeklySpending(val monday: LocalDate, val spent: Double, val withForecast: Double)

data class ReasonTotal(val reason: String, val amount: Double)

fun dashboardMetrics(
    withdrawals: List<Withdrawal>,
    savings: List<Saving>,
    salary: Double?,
    zone: ZoneId,
): DashboardMetrics {
    val done = withdrawals.filterNot { it.isForecast }
    val spent = done.sumOf { it.amount }
    val spentWithForecast = withdrawals.sumOf { it.amount }
    val previousSaving = savings.lastOrNull()?.amount ?: 0.0
    return DashboardMetrics(
        balance = previousSaving + leftOfSalary(salary, spent),
        previousSaving = previousSaving,
        savingBeforePrevious = savings.getOrNull(savings.size - 2)?.amount ?: 0.0,
        forecastSaving = leftOfSalary(salary, spentWithForecast),
        spent = spent,
        spentWithForecast = spentWithForecast,
        weeks = weeklySpending(withdrawals, zone),
        topReasons = amountsByReason(done).take(MAX_REASONS),
        savings = savings,
        hasSalary = salary != null && salary != 0.0,
    )
}

/** 0 without a salary, instead of a misleading negative amount. */
private fun leftOfSalary(salary: Double?, spent: Double): Double =
    if (salary == null || salary == 0.0) 0.0 else salary - spent

/** Weeks in order, leaving out those without withdrawals. */
fun weeklySpending(withdrawals: List<Withdrawal>, zone: ZoneId): List<WeeklySpending> = withdrawals
    .groupBy { it.date.atZone(zone).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
    .map { (monday, week) ->
        WeeklySpending(
            monday = monday,
            spent = week.filterNot { it.isForecast }.sumOf { it.amount },
            withForecast = week.sumOf { it.amount },
        )
    }
    .sortedBy { it.monday }

/**
 * Totals per reason, largest first, from the details of each withdrawal.
 * Reasons that add up to 0 are left out: older withdrawals can have details without prices.
 */
fun amountsByReason(withdrawals: List<Withdrawal>): List<ReasonTotal> = withdrawals
    .flatMap { it.details }
    .groupBy { it.reason }
    .map { (reason, details) -> ReasonTotal(reason, details.sumOf { it.price }) }
    .filter { it.amount > 0 }
    .sortedByDescending { it.amount }

private const val MAX_REASONS = 10
