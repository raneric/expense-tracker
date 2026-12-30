package com.app.expensetracker

import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.data.grocery.GroceryRepository
import com.app.expensetracker.model.GroceryItem
import com.app.expensetracker.model.Withdrawal
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeGroceryRepository(vararg initial: GroceryItem) : GroceryRepository {
    override val writeFailures = MutableSharedFlow<DataFailure>()
    val stored = MutableStateFlow(initial.toList())
    val checkedOut = mutableListOf<Pair<User, Withdrawal>>()

    override fun items(ownerId: String) = stored

    override fun save(ownerId: String, item: GroceryItem) {
        stored.value = if (item.id == null) {
            stored.value + item.copy(id = "new${stored.value.size}")
        } else {
            stored.value.map { if (it.id == item.id) item else it }
        }
    }

    override fun remove(id: String) {
        stored.value = stored.value.filterNot { it.id == id }
    }

    override fun checkOut(owner: User, withdrawal: Withdrawal, bought: List<GroceryItem>) {
        checkedOut += owner to withdrawal
        stored.value -= bought.toSet()
    }
}
