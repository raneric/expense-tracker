package com.app.expensetracker.data.grocery

import com.app.expensetracker.data.firestore.toTimestamp
import com.app.expensetracker.model.GroceryItem
import com.app.expensetracker.model.Purchase
import com.google.firebase.Timestamp

/** Reads a document written by either app. Returns null without a creation date, which no app writes. */
internal fun groceryItemFromMap(id: String, data: Map<String, Any?>, isPending: Boolean): GroceryItem? {
    val createdAt = data["createdAt"] as? Timestamp ?: return null
    return GroceryItem(
        id = id,
        name = data["name"] as? String ?: "",
        isInCart = data["isChecked"] as? Boolean ?: false,
        purchase = Purchase(
            quantity = (data["quantity"] as? Number)?.toDouble() ?: 1.0,
            unitPrice = (data["unitPrice"] as? Number)?.toDouble() ?: 0.0,
        ),
        createdAt = createdAt.toDate().toInstant(),
        isPending = isPending,
    )
}

/** Everything but `ownerId`, which is only written on creation. */
internal fun GroceryItem.toMap(): Map<String, Any> = mapOf(
    "name" to name,
    "isChecked" to isInCart,
    "quantity" to purchase.quantity,
    "unitPrice" to purchase.unitPrice,
    "createdAt" to createdAt.toTimestamp(),
)
