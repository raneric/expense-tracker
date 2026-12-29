package com.app.expensetracker.model

import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Both ends are included. */
data class InstantRange(val start: Instant, val end: Instant)

/** A date filter. Weeks run Monday to Sunday, like on the website. */
sealed interface Period {
    fun days(today: LocalDate): ClosedRange<LocalDate>

    /** From 00:00 on the first day to 23:59:59.999 on the last, in the clock's time zone. */
    fun range(clock: Clock): InstantRange {
        val days = days(LocalDate.now(clock))
        return InstantRange(
            start = days.start.atStartOfDay(clock.zone).toInstant(),
            end = days.endInclusive.plusDays(1).atStartOfDay(clock.zone).toInstant().minusMillis(1),
        )
    }

    enum class Preset : Period {
        CurrentMonth {
            override fun days(today: LocalDate) = monthOf(today)
        },
        PreviousMonth {
            override fun days(today: LocalDate) = monthOf(today.minusMonths(1))
        },
        CurrentWeek {
            override fun days(today: LocalDate) = weekOf(today)
        },
        PreviousWeek {
            override fun days(today: LocalDate) = weekOf(today.minusWeeks(1))
        },
    }

    data class Custom(val start: LocalDate, val end: LocalDate) : Period {
        override fun days(today: LocalDate) = start..end
    }
}

private fun monthOf(day: LocalDate): ClosedRange<LocalDate> =
    day.withDayOfMonth(1)..day.with(TemporalAdjusters.lastDayOfMonth())

private fun weekOf(day: LocalDate): ClosedRange<LocalDate> {
    val monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return monday..monday.plusDays(6)
}
