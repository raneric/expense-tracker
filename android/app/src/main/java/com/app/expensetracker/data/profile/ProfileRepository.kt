package com.app.expensetracker.data.profile

import com.app.expensetracker.model.Profile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    /**
     * The user's profile, updated live, or null when there is none.
     * Fails with a [com.app.expensetracker.data.DataException].
     */
    fun profile(userId: String): Flow<Profile?>
}
