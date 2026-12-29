package com.app.expensetracker.data.withdrawals

import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.model.InstantRange
import com.app.expensetracker.model.Withdrawal
import kotlinx.coroutines.flow.Flow

/**
 * Writes are applied on the phone at once and sent to the server when there is
 * a connection, so they return immediately. If the server later refuses one,
 * the change is undone and [writeFailures] says why.
 */
interface WithdrawalRepository {
    val writeFailures: Flow<DataFailure>

    /**
     * The user's withdrawals in [range], newest first, updated live.
     * Fails with a [com.app.expensetracker.data.DataException].
     */
    fun withdrawals(ownerId: String, range: InstantRange): Flow<List<Withdrawal>>

    /** @throws com.app.expensetracker.data.DataException when it can't be read. */
    suspend fun withdrawal(id: String): Withdrawal

    /**
     * Every reason the user has used, sorted. This reads all their withdrawals.
     * @throws com.app.expensetracker.data.DataException when they can't be read.
     */
    suspend fun reasons(ownerId: String): List<String>

    /** Creates the withdrawal for [owner], or updates it when it already has an id. */
    fun save(owner: User, withdrawal: Withdrawal)

    fun markDone(id: String)

    fun delete(id: String)
}
