package com.app.expensetracker.model

import java.time.Instant

data class GroceryItem(
    /** Null until it has been saved. */
    val id: String?,
    val name: String,
    /** True once the item is in the cart, with its quantity and unit price. */
    val isInCart: Boolean,
    /** Stays when an item is put back, for the next time it's bought. */
    val purchase: Purchase,
    val createdAt: Instant,
    /** Saved on this phone but not confirmed by the server yet. */
    val isPending: Boolean = false,
)

data class Purchase(val quantity: Double = 1.0, val unitPrice: Double = 0.0) {
    val total get() = roundToCents(quantity * unitPrice)
}

fun List<GroceryItem>.total(): Double = roundToCents(sumOf { it.purchase.total })

/**
 * Cleans up a typed item name. A known reason that differs only by case gives
 * its spelling, because the dashboard counts "milk" and "Milk" separately.
 */
fun normalizeItemName(typed: String, reasons: List<String>): String {
    val name = typed.trim().replace(SPACES, " ")
    return reasons.find { it.equals(name, ignoreCase = true) } ?: name
}

private val SPACES = Regex("[\\s\\p{Z}]+")

private fun roundToCents(amount: Double) = Math.round(amount * 100) / 100.0
