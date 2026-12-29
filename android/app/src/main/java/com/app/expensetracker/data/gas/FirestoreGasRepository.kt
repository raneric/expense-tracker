package com.app.expensetracker.data.gas

import com.app.expensetracker.data.firestore.Collections
import com.app.expensetracker.data.firestore.WriteFailures
import com.app.expensetracker.data.firestore.liveSnapshots
import com.app.expensetracker.model.GasBottle
import com.app.expensetracker.model.GasChange
import com.google.firebase.firestore.FirebaseFirestore
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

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
        .map { snapshot ->
            snapshot.documents.mapNotNull {
                gasBottleFromMap(it.id, it.data.orEmpty(), it.metadata.hasPendingWrites())
            }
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
