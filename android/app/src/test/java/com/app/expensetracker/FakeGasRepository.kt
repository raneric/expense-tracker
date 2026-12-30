package com.app.expensetracker

import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.gas.GasRepository
import com.app.expensetracker.model.GasBottle
import com.app.expensetracker.model.GasChange
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeGasRepository(vararg initial: GasBottle) : GasRepository {
    override val writeFailures = MutableSharedFlow<DataFailure>()
    val stored = MutableStateFlow(initial.toList())

    override fun bottles(ownerId: String) = stored

    override suspend fun latestBottles(ownerId: String) = stored.value

    override fun save(ownerId: String, change: GasChange) {
        val updated = listOfNotNull(change.finished, change.archived).associateBy { it.id }
        stored.value = stored.value.map { updated[it.id] ?: it } + change.started.copy(id = "new${stored.value.size}")
    }
}
