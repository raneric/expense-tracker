package com.app.expensetracker.data.grocery

import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.model.GroceryItem
import com.app.expensetracker.model.Withdrawal
import kotlinx.coroutines.flow.Flow

/** Writes work offline, as in [com.app.expensetracker.data.withdrawals.WithdrawalRepository]. */
interface GroceryRepository {
    val writeFailures: Flow<DataFailure>

    /**
     * The user's items to buy and in the cart, oldest first, updated live.
     * Fails with a [com.app.expensetracker.data.DataException].
     */
    fun items(ownerId: String): Flow<List<GroceryItem>>

    /** Creates the item, or updates it when it already has an id. */
    fun save(ownerId: String, item: GroceryItem)

    fun remove(id: String)

    /** Creates the withdrawal and removes the bought items together, or does neither. */
    fun checkOut(owner: User, withdrawal: Withdrawal, bought: List<GroceryItem>)
}
