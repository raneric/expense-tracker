package com.app.expensetracker.data

import com.app.expensetracker.at
import com.app.expensetracker.data.firestore.toTimestamp
import com.app.expensetracker.data.grocery.groceryItemFromMap
import com.app.expensetracker.data.grocery.toMap
import com.app.expensetracker.groceryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GroceryMapperTest {
    @Test
    fun `writes the fields the website reads, and reads them back`() {
        val item = groceryItem("Rice", isInCart = true, quantity = 1.5, unitPrice = 3_200.0)
        assertEquals(
            mapOf(
                "name" to "Rice",
                "isChecked" to true,
                "quantity" to 1.5,
                "unitPrice" to 3_200.0,
                "createdAt" to at("2026-12-28T09:00").toTimestamp(),
            ),
            item.toMap(),
        )
        assertEquals(item, groceryItemFromMap("Rice", item.toMap(), isPending = false))
    }

    @Test
    fun `reads the whole numbers the website stores`() {
        val item = groceryItem("Rice", quantity = 2.0, unitPrice = 3_200.0)
        val stored = item.toMap() + mapOf("quantity" to 2L, "unitPrice" to 3_200L)
        assertEquals(item, groceryItemFromMap("Rice", stored, isPending = false))
        assertNull(groceryItemFromMap("Rice", emptyMap(), isPending = false))
    }
}
