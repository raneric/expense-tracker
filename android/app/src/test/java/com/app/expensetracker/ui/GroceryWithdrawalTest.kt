package com.app.expensetracker.ui

import com.app.expensetracker.at
import com.app.expensetracker.groceryItem
import com.app.expensetracker.model.WithdrawalDetail
import com.app.expensetracker.ui.grocery.groceryWithdrawal
import com.app.expensetracker.withdrawal
import org.junit.Assert.assertEquals
import org.junit.Test

/** The same cases as the website's `groceryUtilities.test.ts`. */
class GroceryWithdrawalTest {
    private val date = at("2026-12-27T10:00")

    @Test
    fun `makes one withdrawal with a reason and a line total per item`() {
        val bought = listOf(
            groceryItem("Rice", isInCart = true, unitPrice = 12_000.0),
            groceryItem("Milk", isInCart = true, quantity = 3.0, unitPrice = 1_500.0),
        )
        assertEquals(
            withdrawal(
                id = null,
                reasons = listOf("Rice", "Milk"),
                date = date,
                amount = 16_500.0,
                location = "Market",
                comments = "Milk: 3 × 1\u202F500 Ar",
                details = listOf(WithdrawalDetail("Rice", 12_000.0), WithdrawalDetail("Milk", 4_500.0)),
            ),
            groceryWithdrawal(bought, " Market ", date),
        )
    }

    @Test
    fun `a product bought twice is one reason with two details`() {
        val bought = listOf(
            groceryItem("Milk", isInCart = true, unitPrice = 1_500.0),
            groceryItem("Milk", isInCart = true, unitPrice = 2_000.0),
        )
        val withdrawal = groceryWithdrawal(bought, "", date)
        assertEquals(listOf("Milk"), withdrawal.reasons)
        assertEquals(listOf(1_500.0, 2_000.0), withdrawal.details.map { it.price })
        assertEquals(3_500.0, withdrawal.amount, 0.0)
    }

    @Test
    fun `without a store the location is Groceries`() {
        val withdrawal = groceryWithdrawal(listOf(groceryItem("Rice", isInCart = true, unitPrice = 1.0)), "  ", date)
        assertEquals("Groceries", withdrawal.location)
        assertEquals("", withdrawal.comments)
    }
}
