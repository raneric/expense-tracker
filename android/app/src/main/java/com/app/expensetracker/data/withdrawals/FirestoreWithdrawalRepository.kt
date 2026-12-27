package com.app.expensetracker.data.withdrawals

import com.app.expensetracker.data.DataException
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.data.firestore.Collections
import com.app.expensetracker.model.InstantRange
import com.app.expensetracker.model.Withdrawal
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import javax.inject.Inject
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreWithdrawalRepository @Inject constructor(
    firestore: FirebaseFirestore,
    collections: Collections,
) : WithdrawalRepository {
    private val collection = firestore.collection(collections.withdrawals)

    override val writeFailures = MutableSharedFlow<DataFailure>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    override fun withdrawals(ownerId: String, range: InstantRange): Flow<List<Withdrawal>> = callbackFlow {
        val registration = collection
            .whereEqualTo("ownerId", ownerId)
            .whereGreaterThanOrEqualTo("date", range.start.toTimestamp())
            .whereLessThanOrEqualTo("date", range.end.toTimestamp())
            .orderBy("date", Query.Direction.DESCENDING)
            // Metadata changes tell us when a waiting change reaches the server.
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                when {
                    error != null -> close(error.toDataException())
                    snapshot != null -> trySend(snapshot.documents.mapNotNull { it.toWithdrawal() })
                }
            }
        awaitClose { registration.remove() }
    }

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
            collection.add(fields + mapOf("ownerId" to owner.id, "email" to owner.email)).reportFailure()
        } else {
            collection.document(withdrawal.id).update(fields).reportFailure()
        }
    }

    override fun markDone(id: String) = collection.document(id).update("isForecast", false).reportFailure()

    override fun delete(id: String) = collection.document(id).delete().reportFailure()

    /** Offline, the task stays pending until the server answers, so nothing waits for it. */
    private fun Task<*>.reportFailure() {
        addOnFailureListener { error ->
            val failure = (error as? FirebaseFirestoreException)?.toDataException()?.failure
            writeFailures.tryEmit(failure ?: DataFailure.Unknown)
        }
    }

    private suspend fun <T> reading(block: suspend () -> T): T = try {
        block()
    } catch (e: FirebaseFirestoreException) {
        throw e.toDataException()
    }

    private fun DocumentSnapshot.toWithdrawal(): Withdrawal? =
        data?.let { withdrawalFromMap(id, it, metadata.hasPendingWrites()) }
}

private fun FirebaseFirestoreException.toDataException() = DataException(
    when (code) {
        Code.PERMISSION_DENIED -> DataFailure.PermissionDenied
        Code.UNAUTHENTICATED -> DataFailure.SessionExpired
        Code.UNAVAILABLE -> DataFailure.Network
        Code.DEADLINE_EXCEEDED -> DataFailure.Timeout
        Code.NOT_FOUND -> DataFailure.NotFound
        else -> DataFailure.Unknown
    },
    this,
)
