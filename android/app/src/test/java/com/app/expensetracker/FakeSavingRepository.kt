package com.app.expensetracker

import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.savings.SavingRepository
import com.app.expensetracker.model.Saving
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSavingRepository(vararg initial: Saving) : SavingRepository {
    override val writeFailures = MutableSharedFlow<DataFailure>()
    val stored = MutableStateFlow(initial.toList())

    override fun savings(ownerId: String) = stored

    override fun add(ownerId: String, saving: Saving) {
        stored.value = (stored.value + saving).sortedBy { it.month }
    }
}
