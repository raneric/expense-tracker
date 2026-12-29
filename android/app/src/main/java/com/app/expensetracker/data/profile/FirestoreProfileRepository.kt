package com.app.expensetracker.data.profile

import com.app.expensetracker.data.firestore.Collections
import com.app.expensetracker.data.firestore.liveSnapshots
import com.app.expensetracker.model.Profile
import com.google.firebase.firestore.FirebaseFirestore
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FirestoreProfileRepository @Inject constructor(
    firestore: FirebaseFirestore,
    collections: Collections,
) : ProfileRepository {
    private val collection = firestore.collection(collections.users)

    override fun profile(userId: String): Flow<Profile?> =
        collection.document(userId).liveSnapshots().map { document ->
            if (document.exists()) Profile(salary = (document.get("salary") as? Number)?.toDouble()) else null
        }
}
