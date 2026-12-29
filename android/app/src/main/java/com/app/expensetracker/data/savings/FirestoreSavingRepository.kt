package com.app.expensetracker.data.savings

import com.app.expensetracker.data.firestore.Collections
import com.app.expensetracker.data.firestore.WriteFailures
import com.app.expensetracker.data.firestore.liveSnapshots
import com.app.expensetracker.data.firestore.toTimestamp
import com.app.expensetracker.model.Saving
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FirestoreSavingRepository @Inject constructor(
    firestore: FirebaseFirestore,
    collections: Collections,
) : SavingRepository {
    private val collection = firestore.collection(collections.saving)

    private val writes = WriteFailures()
    override val writeFailures = writes.failures

    override fun savings(ownerId: String): Flow<List<Saving>> = collection
        .whereEqualTo("ownerId", ownerId)
        .orderBy("month", Query.Direction.ASCENDING)
        .liveSnapshots()
        .map { snapshot -> snapshot.documents.mapNotNull { it.toSaving() } }

    override fun add(ownerId: String, saving: Saving) = writes.watch(
        collection.add(
            mapOf(
                "ownerId" to ownerId,
                "amount" to saving.amount,
                "month" to saving.month.toTimestamp(),
            ),
        ),
    )

    private fun DocumentSnapshot.toSaving(): Saving? {
        val month = getTimestamp("month") ?: return null
        return Saving(
            id = id,
            amount = (get("amount") as? Number)?.toDouble() ?: 0.0,
            month = month.toDate().toInstant(),
            isPending = metadata.hasPendingWrites(),
        )
    }
}
