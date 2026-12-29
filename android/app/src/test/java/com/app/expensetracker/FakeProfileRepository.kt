package com.app.expensetracker

import com.app.expensetracker.data.profile.ProfileRepository
import com.app.expensetracker.model.Profile
import kotlinx.coroutines.flow.MutableStateFlow

class FakeProfileRepository(profile: Profile?) : ProfileRepository {
    val stored = MutableStateFlow(profile)

    override fun profile(userId: String) = stored
}
