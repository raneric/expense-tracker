package com.app.expensetracker.data.profile

import com.app.expensetracker.data.firestore.Collections
import com.app.expensetracker.data.firestore.WriteFailures
import com.app.expensetracker.data.firestore.liveSnapshots
import com.app.expensetracker.model.Profile
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FirestoreProfileRepository @Inject constructor(
    firestore: FirebaseFirestore,
    collections: Collections,
) : ProfileRepository {
    private val collection = firestore.collection(collections.users)

    private val writes = WriteFailures()
    override val writeFailures = writes.failures

    override fun profile(userId: String): Flow<Profile?> =
        collection.document(userId).liveSnapshots().map { if (it.exists()) it.toProfile() else null }

    // Merging leaves the other fields alone, and creates the profile if there is none.
    override fun setSalary(userId: String, salary: Double) =
        writes.watch(collection.document(userId).set(mapOf("salary" to salary), SetOptions.merge()))

    private fun DocumentSnapshot.toProfile() = Profile(
        salary = (get("salary") as? Number)?.toDouble(),
        firstName = get("first_name") as? String ?: "",
        lastName = get("last_name") as? String ?: "",
        email = get("email") as? String ?: "",
        pictureUrl = (get("picture_url") as? String)?.ifBlank { null },
        isPending = metadata.hasPendingWrites(),
    )
}
