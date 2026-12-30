package com.app.expensetracker.data.gas

import com.app.expensetracker.data.firestore.Collections
import com.app.expensetracker.data.firestore.WriteFailures
import com.app.expensetracker.data.firestore.liveSnapshots
import com.app.expensetracker.data.firestore.toDataException
import com.app.expensetracker.model.GasBottle
import com.app.expensetracker.model.GasChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.QuerySnapshot
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreGasRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    collections: Collections,
) : GasRepository {
    private val collection = firestore.collection(collections.gasEvents)

    private val writes = WriteFailures()
    override val writeFailures = writes.failures

    override fun bottles(ownerId: String): Flow<List<GasBottle>> = collection
        .whereEqualTo("ownerId", ownerId)
        .liveSnapshots()
        .map { it.toBottles() }

    override suspend fun latestBottles(ownerId: String): List<GasBottle> = try {
        collection.whereEqualTo("ownerId", ownerId).get().await().toBottles()
    } catch (e: FirebaseFirestoreException) {
        throw e.toDataException()
    }

    private fun QuerySnapshot.toBottles() = documents.mapNotNull {
        gasBottleFromMap(it.id, it.data.orEmpty(), it.metadata.hasPendingWrites())
    }

    override fun save(ownerId: String, change: GasChange) {
        val batch = firestore.batch()
        batch.set(collection.document(), change.started.toMap() + ("ownerId" to ownerId))
        listOfNotNull(change.finished, change.archived).forEach { bottle ->
            batch.update(collection.document(checkNotNull(bottle.id)), bottle.toMap())
        }
        writes.watch(batch.commit())
    }
}
