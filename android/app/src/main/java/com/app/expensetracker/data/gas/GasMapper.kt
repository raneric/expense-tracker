package com.app.expensetracker.data.gas

import com.app.expensetracker.data.firestore.toTimestamp
import com.app.expensetracker.model.GasBottle
import com.app.expensetracker.model.GasStage
import com.google.firebase.Timestamp

private val STAGE_NAMES = mapOf(
    GasStage.Current to "current",
    GasStage.Previous to "previous",
    GasStage.Done to "done",
)

/** Reads a document written by either app. Returns null when there is no start date, which no app writes. */
internal fun gasBottleFromMap(id: String, data: Map<String, Any?>, isPending: Boolean): GasBottle? {
    val start = data["startDate"] as? Timestamp ?: return null
    return GasBottle(
        id = id,
        start = start.toDate().toInstant(),
        end = (data["endDate"] as? Timestamp)?.toDate()?.toInstant(),
        totalDays = (data["totalDays"] as? Number)?.toInt() ?: 0,
        stage = STAGE_NAMES.entries.find { it.value == data["type"] }?.key ?: GasStage.Done,
        price = (data["price"] as? Number)?.toDouble() ?: 0.0,
        isPending = isPending,
    )
}

/** Everything but `ownerId`, which is only written on creation. */
internal fun GasBottle.toMap(): Map<String, Any?> = mapOf(
    "startDate" to start.toTimestamp(),
    "endDate" to end?.toTimestamp(),
    "totalDays" to totalDays,
    "type" to STAGE_NAMES.getValue(stage),
    "price" to price,
)
