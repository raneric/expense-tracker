package com.app.expensetracker.data.savings

import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.model.Saving
import kotlinx.coroutines.flow.Flow

/** Writes work offline, as in [com.app.expensetracker.data.withdrawals.WithdrawalRepository]. */
interface SavingRepository {
    val writeFailures: Flow<DataFailure>

    /**
     * All the user's savings, oldest month first, updated live.
     * Fails with a [com.app.expensetracker.data.DataException].
     */
    fun savings(ownerId: String): Flow<List<Saving>>

    fun add(ownerId: String, saving: Saving)
}
