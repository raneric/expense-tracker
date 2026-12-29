package com.app.expensetracker.model

import com.app.expensetracker.at
import com.app.expensetracker.clockAt
import com.app.expensetracker.model.Period.Preset
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/** The week cases use the same dates as the website's `dateUtilities.test.ts`. */
class PeriodTest {
    private fun assertRange(period: Period, now: String, start: String, end: String) =
        assertEquals(InstantRange(at(start), at(end)), period.range(clockAt(now)))

    @Test
    fun `current week runs Monday to Sunday on any day of it`() {
        listOf("2026-12-07T09:00", "2026-12-09T09:00", "2026-12-13T20:00").forEach { now ->
            assertRange(Preset.CurrentWeek, now, "2026-12-07T00:00", "2026-12-13T23:59:59.999")
        }
    }

    @Test
    fun `previous week on a Sunday is the week before`() =
        assertRange(Preset.PreviousWeek, "2026-12-13T20:00", "2026-11-30T00:00", "2026-12-06T23:59:59.999")

    @Test
    fun `current month covers its first and last day`() =
        assertRange(Preset.CurrentMonth, "2026-12-15T10:00", "2026-12-01T00:00", "2026-12-31T23:59:59.999")

    @Test
    fun `previous month reaches its last day even after a shorter month`() =
        assertRange(Preset.PreviousMonth, "2027-02-10T10:00", "2027-01-01T00:00", "2027-01-31T23:59:59.999")

    @Test
    fun `days start at midnight in the phone's time zone`() =
        assertEquals(
            Instant.parse("2026-11-30T21:00:00Z"),
            Preset.CurrentMonth.range(clockAt("2026-12-15T10:00")).start,
        )

    @Test
    fun `custom dates include both whole days`() = assertRange(
        Period.Custom(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 3)),
        "2026-12-15T10:00",
        "2026-12-03T00:00",
        "2026-12-03T23:59:59.999",
    )
}
