package com.app.expensetracker.data

import com.app.expensetracker.data.firestore.Collections
import org.junit.Assert.assertEquals
import org.junit.Test

class CollectionsTest {
    /** Unit tests run against the test build, which must never point at live data. */
    @Test
    fun `the test build uses the dev collections`() {
        val collections = Collections()

        assertEquals("withdrawals_dev", collections.withdrawals)
        assertEquals("saving_dev", collections.saving)
        assertEquals("gas_events_dev", collections.gasEvents)
        assertEquals("users_dev", collections.users)
        assertEquals("grocery_items_dev", collections.groceryItems)
    }

    @Test
    fun `without a suffix the names match the website's live collections`() {
        val collections = Collections(suffix = "")

        assertEquals("withdrawals", collections.withdrawals)
        assertEquals("saving", collections.saving)
        assertEquals("gas_events", collections.gasEvents)
        assertEquals("users", collections.users)
        assertEquals("grocery_items", collections.groceryItems)
    }
}
