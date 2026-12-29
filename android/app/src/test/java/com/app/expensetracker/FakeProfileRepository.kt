package com.app.expensetracker

import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.profile.ProfileRepository
import com.app.expensetracker.model.Profile
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeProfileRepository(profile: Profile?) : ProfileRepository {
    override val writeFailures = MutableSharedFlow<DataFailure>()
    val stored = MutableStateFlow(profile)

    override fun profile(userId: String) = stored

    override fun setSalary(userId: String, salary: Double) {
        stored.value = (stored.value ?: Profile(null)).copy(salary = salary)
    }
}
