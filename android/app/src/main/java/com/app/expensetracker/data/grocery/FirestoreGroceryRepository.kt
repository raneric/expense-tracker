package com.app.expensetracker.data.grocery

import com.app.expensetracker.data.auth.User
import com.app.expensetracker.data.firestore.Collections
import com.app.expensetracker.data.firestore.WriteFailures
import com.app.expensetracker.data.firestore.liveSnapshots
import com.app.expensetracker.data.withdrawals.toNewMap
import com.app.expensetracker.model.GroceryItem
import com.app.expensetracker.model.Withdrawal
import com.google.firebase.firestore.FirebaseFirestore
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FirestoreGroceryRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    collections: Collections,
) : GroceryRepository {
    private val collection = firestore.collection(collections.groceryItems)
    private val withdrawals = firestore.collection(collections.withdrawals)

    private val writes = WriteFailures()
    override val writeFailures = writes.failures

    // Sorted here and not in the query, which would need a Firestore index.
    override fun items(ownerId: String): Flow<List<GroceryItem>> = collection
        .whereEqualTo("ownerId", ownerId)
        .liveSnapshots()
        .map { snapshot ->
            snapshot.documents
                .mapNotNull { groceryItemFromMap(it.id, it.data.orEmpty(), it.metadata.hasPendingWrites()) }
                .sortedBy { it.createdAt }
        }

    override fun save(ownerId: String, item: GroceryItem) = writes.watch(
        if (item.id == null) {
            collection.add(item.toMap() + ("ownerId" to ownerId))
        } else {
            collection.document(item.id).update(item.toMap())
        },
    )

    override fun remove(id: String) = writes.watch(collection.document(id).delete())

    override fun checkOut(owner: User, withdrawal: Withdrawal, bought: List<GroceryItem>) {
        val batch = firestore.batch()
        batch.set(withdrawals.document(), withdrawal.toNewMap(owner))
        bought.forEach { batch.delete(collection.document(checkNotNull(it.id))) }
        writes.watch(batch.commit())
    }
}
