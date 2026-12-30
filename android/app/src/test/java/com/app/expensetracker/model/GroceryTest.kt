package com.app.expensetracker.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** The same cases as the website's `groceryUtilities.test.ts`. */
class GroceryTest {
    @Test
    fun `a line total has no floating point noise`() {
        assertEquals(4_500.0, Purchase(3.0, 1_500.0).total, 0.0)
        assertEquals(0.3, Purchase(3.0, 0.1).total, 0.0)
    }

    @Test
    fun `an item name is trimmed and takes the spelling of a known reason`() {
        assertEquals("Milk", normalizeItemName("  milk ", listOf("Milk")))
        assertEquals("brown rice", normalizeItemName("brown   rice", listOf("Rice")))
    }
}
