package com.app.expensetracker.model

import com.app.expensetracker.MADAGASCAR
import com.app.expensetracker.at
import com.app.expensetracker.gasBottle
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GasTest {
    private val previous =
        gasBottle("prev", "2026-10-01T00:00", GasStage.Previous, totalDays = 31, end = "2026-11-01T00:00")
    private val current = gasBottle("curr", "2026-11-01T00:00", GasStage.Current)

    private fun statusAt(now: String, vararg bottles: GasBottle) = gasStatus(bottles.toList(), at(now), MADAGASCAR)

    @Test
    fun `forecasts that a bottle lasts as long as the previous one`() {
        val status = statusAt("2026-12-02T23:00", previous, current)
        assertEquals(31, status.daysInUse)
        assertEquals(LocalDate.of(2026, 12, 2), status.runsOutOn)
        assertFalse(status.isOverForecast)
        assertTrue(statusAt("2026-12-03T00:00", previous, current).isOverForecast)
    }

    @Test
    fun `gives no forecast without a previous bottle, or when it lasted no time`() {
        assertNull(statusAt("2026-12-01T00:00", current).runsOutOn)
        val status = statusAt("2026-12-01T00:00", previous.copy(totalDays = 0), current)
        assertNull(status.runsOutOn)
        assertFalse(status.isOverForecast)
    }

    // The same case as the website's useGasEventSubmit test.
    @Test
    fun `a new bottle ends the current one and archives the previous one`() {
        val start = at("2026-12-06T00:00")
        val change = statusAt("2026-12-06T12:00", previous, current).startBottle(start, 55_000.0, MADAGASCAR)

        assertEquals(GasBottle(null, start, null, 0, GasStage.Current, 55_000.0), change.started)
        assertEquals(current.copy(end = start, totalDays = 35, stage = GasStage.Previous), change.finished)
        assertEquals(previous.copy(stage = GasStage.Done), change.archived)
    }

    @Test
    fun `the first bottle changes nothing else`() {
        val change = statusAt("2026-12-06T12:00").startBottle(at("2026-12-06T00:00"), 55_000.0, MADAGASCAR)
        assertNull(change.finished)
        assertNull(change.archived)
    }

    @Test
    fun `reminds 14 and 7 days before the forecast, once per bottle`() {
        fun status(id: String, start: String, today: String) = gasStatus(
            listOf(
                gasBottle("old", "2026-10-01T00:00", GasStage.Previous, totalDays = 40),
                gasBottle(id, start, GasStage.Current),
            ),
            at("${today}T09:00"),
            MADAGASCAR,
        )
        // Runs out on January 10.
        var sent: SentReminder? = null
        fun check(day: String): Int? {
            val due = status("b1", "2026-12-01T18:00", day).reminderDue(LocalDate.parse(day), sent)
            sent = due ?: sent
            return due?.daysBefore
        }
        assertEquals(null, check("2026-12-26"))
        assertEquals(14, check("2026-12-27"))
        assertEquals(null, check("2026-12-28"))
        assertEquals(null, check("2027-01-02"))
        assertEquals(7, check("2027-01-03"))
        assertEquals(null, check("2027-01-04"))
        assertEquals(null, check("2027-01-20"))

        val next = status("b2", "2027-01-12T10:00", "2027-02-10")
        assertEquals(SentReminder("b2", 14), next.reminderDue(LocalDate.of(2027, 2, 10), sent))
        // The phone was off for a while: only the closest reminder.
        assertEquals(SentReminder("b2", 7), next.reminderDue(LocalDate.of(2027, 2, 18), sent))
    }

    @Test
    fun `no reminder without a forecast`() {
        val today = LocalDate.of(2026, 12, 20)
        val first = gasBottle("b1", "2026-11-01T00:00", GasStage.Current)
        listOf(emptyList(), listOf(first)).forEach { bottles ->
            assertEquals(null, gasStatus(bottles, at("2026-12-20T09:00"), MADAGASCAR).reminderDue(today, null))
        }
    }
}
