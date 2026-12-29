package com.app.expensetracker.data

import com.app.expensetracker.at
import com.app.expensetracker.data.firestore.toTimestamp
import com.app.expensetracker.data.gas.gasBottleFromMap
import com.app.expensetracker.data.gas.toMap
import com.app.expensetracker.gasBottle
import com.app.expensetracker.model.GasStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GasMapperTest {
    @Test
    fun `writes the fields the website reads, and reads them back`() {
        val bottle =
            gasBottle("b1", "2026-11-01T00:00", GasStage.Previous, totalDays = 35, end = "2026-12-06T00:00")
        assertEquals(
            mapOf(
                "startDate" to at("2026-11-01T00:00").toTimestamp(),
                "endDate" to at("2026-12-06T00:00").toTimestamp(),
                "totalDays" to 35,
                "type" to "previous",
                "price" to 50_000.0,
            ),
            bottle.toMap(),
        )
        assertEquals(bottle, gasBottleFromMap("b1", bottle.toMap(), isPending = false))
    }

    @Test
    fun `a bottle in use has no end date`() {
        val bottle = gasBottle("b1", "2026-11-01T00:00", GasStage.Current)
        assertEquals(bottle, gasBottleFromMap("b1", bottle.toMap(), isPending = false))
        assertNull(gasBottleFromMap("b1", emptyMap(), isPending = false))
    }
}
