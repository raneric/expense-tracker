package com.app.expensetracker.data.gas

import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.model.GasBottle
import com.app.expensetracker.model.GasChange
import kotlinx.coroutines.flow.Flow

/** Writes work offline, as in [com.app.expensetracker.data.withdrawals.WithdrawalRepository]. */
interface GasRepository {
    val writeFailures: Flow<DataFailure>

    /**
     * All the user's gas bottles, updated live.
     * Fails with a [com.app.expensetracker.data.DataException].
     */
    fun bottles(ownerId: String): Flow<List<GasBottle>>

    /**
     * The bottles as the server has them now, or the offline copy without a connection.
     * @throws com.app.expensetracker.data.DataException when they can't be read.
     */
    suspend fun latestBottles(ownerId: String): List<GasBottle>

    /** Saves every record of the change, or none of them. */
    fun save(ownerId: String, change: GasChange)
}
