package com.app.expensetracker.ui

import com.app.expensetracker.ui.common.amountToInput
import com.app.expensetracker.ui.common.formatAriary
import com.app.expensetracker.ui.common.formatAriaryCompact
import com.app.expensetracker.ui.common.formatDay
import com.app.expensetracker.ui.common.formatTrend
import com.app.expensetracker.ui.common.formatWeek
import com.app.expensetracker.ui.common.parseAmount
import com.app.expensetracker.ui.common.toLocalDate
import com.app.expensetracker.ui.common.toPickerMillis
import com.app.expensetracker.ui.dashboard.gridStep
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormattingTest {
    @Test
    fun `amounts use French grouping and decimals`() {
        // French groups thousands with a narrow no-break space.
        assertEquals("12\u202F500 Ar", formatAriary(12_500.0))
        assertEquals("12\u202F500,5 Ar", formatAriary(12_500.5))
        assertEquals("0,13 Ar", formatAriary(0.125))
    }

    @Test
    fun `typed amounts accept spaces, commas and dots`() {
        assertEquals(12_500.5, parseAmount("12 500,5")!!, 0.0)
        assertEquals(12_500.5, parseAmount("12500.5")!!, 0.0)
        assertEquals(0.0, parseAmount("0")!!, 0.0)
        listOf("", "-5", "abc", "1.2.3").forEach { assertNull(it, parseAmount(it)) }
    }

    @Test
    fun `a large amount survives being edited`() {
        assertEquals("25000000", amountToInput(25_000_000.0))
        assertEquals("2500.5", amountToInput(2500.5))
    }

    @Test
    fun `picker dates keep the day`() {
        val day = LocalDate.of(2026, 12, 1)
        assertEquals(day, day.toPickerMillis().toLocalDate())
        assertEquals("Tue 1 Dec 2026", formatDay(day))
    }

    @Test
    fun `chart amounts are shortened`() {
        assertEquals("2,5M Ar", formatAriaryCompact(2_500_000.0))
        assertEquals("1,5k Ar", formatAriaryCompact(1_500.0))
        assertEquals("345k Ar", formatAriaryCompact(344_950.0))
        assertEquals("999 Ar", formatAriaryCompact(999.0))
    }

    @Test
    fun `trends are signed percentages`() {
        assertEquals("+25.00%", formatTrend(200.0, 250.0))
        assertEquals("-33.33%", formatTrend(300.0, 200.0))
        assertEquals("+100.00%", formatTrend(0.0, 10.0))
        assertEquals("0.00%", formatTrend(0.0, 0.0))
    }

    @Test
    fun `weeks name the second month only when it changes`() {
        assertEquals("Dec 7 – 13", formatWeek(LocalDate.of(2026, 12, 7)))
        assertEquals("Dec 28 – Jan 3", formatWeek(LocalDate.of(2026, 12, 28)))
    }

    @Test
    fun `chart grid lines fall on round amounts`() {
        assertEquals(100_000.0, gridStep(listOf(0.0, 450_000.0))!!, 0.0)
        assertEquals(200_000.0, gridStep(listOf(150_000.0, 720_000.0))!!, 0.0)
        assertEquals(1_000.0, gridStep(listOf(-5_000.0, 0.0))!!, 0.0)
        assertNull(gridStep(listOf(0.0, 0.0)))
    }
}
