package com.app.expensetracker.data.withdrawals

import com.app.expensetracker.data.auth.User
import com.app.expensetracker.data.firestore.toTimestamp
import com.app.expensetracker.model.Withdrawal
import com.app.expensetracker.model.WithdrawalDetail
import com.google.firebase.Timestamp

/**
 * Reads a document written by either app. Old ones can lack `details` or
 * `comments`. Returns null when there is no date, which no app writes.
 */
internal fun withdrawalFromMap(id: String, data: Map<String, Any?>, isPending: Boolean): Withdrawal? {
    val date = data["date"] as? Timestamp ?: return null
    return Withdrawal(
        id = id,
        reasons = (data["reasons"] as? List<*>).orEmpty().filterIsInstance<String>(),
        date = date.toDate().toInstant(),
        amount = (data["amount"] as? Number)?.toDouble() ?: 0.0,
        location = data["location"] as? String ?: "",
        isForecast = data["isForecast"] as? Boolean ?: false,
        comments = data["comments"] as? String ?: "",
        details = (data["details"] as? List<*>).orEmpty().filterIsInstance<Map<*, *>>().map {
            WithdrawalDetail(
                reason = it["reason"] as? String ?: "",
                price = (it["price"] as? Number)?.toDouble() ?: 0.0,
            )
        },
        isPending = isPending,
    )
}

/** The fields of a new document. */
internal fun Withdrawal.toNewMap(owner: User): Map<String, Any> =
    toMap() + mapOf("ownerId" to owner.id, "email" to owner.email)

/** The fields the user can edit. `ownerId` and `email` are only written on creation. */
internal fun Withdrawal.toMap(): Map<String, Any> = mapOf(
    "reasons" to reasons,
    "date" to date.toTimestamp(),
    "amount" to amount,
    "location" to location,
    "isForecast" to isForecast,
    "comments" to comments,
    "details" to details.map { mapOf("reason" to it.reason, "price" to it.price) },
)
