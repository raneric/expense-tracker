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
}
