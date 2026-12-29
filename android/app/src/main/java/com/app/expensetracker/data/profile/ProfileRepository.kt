package com.app.expensetracker.data.profile

import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.model.Profile
import kotlinx.coroutines.flow.Flow

/** Writes work offline, as in [com.app.expensetracker.data.withdrawals.WithdrawalRepository]. */
interface ProfileRepository {
    val writeFailures: Flow<DataFailure>

    /**
     * The user's profile, updated live, or null when there is none.
     * Fails with a [com.app.expensetracker.data.DataException].
     */
    fun profile(userId: String): Flow<Profile?>

    fun setSalary(userId: String, salary: Double)
}
