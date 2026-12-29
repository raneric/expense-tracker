package com.app.expensetracker.data.firestore

import com.app.expensetracker.data.DataException
import com.app.expensetracker.data.DataFailure
import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import java.time.Instant
import java.util.Date
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.callbackFlow

// Both listen to metadata changes too: they tell when a waiting change
// reaches the server. Both fail with a DataException.

internal fun Query.liveSnapshots(): Flow<QuerySnapshot> = callbackFlow {
    val registration = addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
        when {
            error != null -> close(error.toDataException())
            snapshot != null -> trySend(snapshot)
        }
    }
    awaitClose { registration.remove() }
}

internal fun DocumentReference.liveSnapshots(): Flow<DocumentSnapshot> = callbackFlow {
    val registration = addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
        when {
            error != null -> close(error.toDataException())
            snapshot != null -> trySend(snapshot)
        }
    }
    awaitClose { registration.remove() }
}

/** Collects why the server refused writes that nothing waited for. */
internal class WriteFailures {
    private val _failures = MutableSharedFlow<DataFailure>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val failures: SharedFlow<DataFailure> = _failures.asSharedFlow()

    /** Offline, the task stays pending until the server answers. */
    fun watch(write: Task<*>) {
        write.addOnFailureListener { error ->
            val failure = (error as? FirebaseFirestoreException)?.toDataException()?.failure
            _failures.tryEmit(failure ?: DataFailure.Unknown)
        }
    }
}

internal fun FirebaseFirestoreException.toDataException() = DataException(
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

internal fun Instant.toTimestamp() = Timestamp(Date.from(this))
