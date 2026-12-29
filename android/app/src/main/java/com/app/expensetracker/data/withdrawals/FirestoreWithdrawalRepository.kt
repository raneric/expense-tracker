package com.app.expensetracker.data.withdrawals

import com.app.expensetracker.data.DataException
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.data.firestore.Collections
import com.app.expensetracker.data.firestore.WriteFailures
import com.app.expensetracker.data.firestore.liveSnapshots
import com.app.expensetracker.data.firestore.toDataException
import com.app.expensetracker.data.firestore.toTimestamp
import com.app.expensetracker.model.InstantRange
import com.app.expensetracker.model.Withdrawal
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreWithdrawalRepository @Inject constructor(
    firestore: FirebaseFirestore,
    collections: Collections,
) : WithdrawalRepository {
    private val collection = firestore.collection(collections.withdrawals)

    private val writes = WriteFailures()
    override val writeFailures = writes.failures

    override fun withdrawals(ownerId: String, range: InstantRange): Flow<List<Withdrawal>> = collection
        .whereEqualTo("ownerId", ownerId)
        .whereGreaterThanOrEqualTo("date", range.start.toTimestamp())
        .whereLessThanOrEqualTo("date", range.end.toTimestamp())
        .orderBy("date", Query.Direction.DESCENDING)
        .liveSnapshots()
        .map { snapshot -> snapshot.documents.mapNotNull { it.toWithdrawal() } }

    override suspend fun withdrawal(id: String): Withdrawal {
        val document = collection.document(id)
        // The list has just shown it, so it's normally in the offline copy.
        val cached = try {
            document.get(Source.CACHE).await().toWithdrawal()
        } catch (_: FirebaseFirestoreException) {
            null
        }
        return cached
            ?: reading { document.get().await() }.toWithdrawal()
            ?: throw DataException(DataFailure.NotFound)
    }

    override suspend fun reasons(ownerId: String): List<String> =
        reading { collection.whereEqualTo("ownerId", ownerId).get().await() }
            .documents
            .flatMap { it.toWithdrawal()?.reasons.orEmpty() }
            .distinct()
            .sorted()

    override fun save(owner: User, withdrawal: Withdrawal) {
        val fields = withdrawal.toMap()
        if (withdrawal.id == null) {
            writes.watch(collection.add(fields + mapOf("ownerId" to owner.id, "email" to owner.email)))
        } else {
            writes.watch(collection.document(withdrawal.id).update(fields))
        }
    }

    override fun markDone(id: String) = writes.watch(collection.document(id).update("isForecast", false))

    override fun delete(id: String) = writes.watch(collection.document(id).delete())

    private suspend fun <T> reading(block: suspend () -> T): T = try {
        block()
    } catch (e: FirebaseFirestoreException) {
        throw e.toDataException()
    }

    private fun DocumentSnapshot.toWithdrawal(): Withdrawal? =
        data?.let { withdrawalFromMap(id, it, metadata.hasPendingWrites()) }
}
