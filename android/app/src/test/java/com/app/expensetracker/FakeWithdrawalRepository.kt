package com.app.expensetracker

import com.app.expensetracker.data.DataException
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.data.withdrawals.WithdrawalRepository
import com.app.expensetracker.model.InstantRange
import com.app.expensetracker.model.Withdrawal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeWithdrawalRepository(vararg initial: Withdrawal) : WithdrawalRepository {
    override val writeFailures = MutableSharedFlow<DataFailure>()
    val stored = MutableStateFlow(initial.toList())
    var readFailure: DataFailure? = null
    val saved = mutableListOf<Pair<User, Withdrawal>>()

    override fun withdrawals(ownerId: String, range: InstantRange): Flow<List<Withdrawal>> = stored.map { all ->
        readFailure?.let { throw DataException(it) }
        all.filter { it.date in range.start..range.end }.sortedByDescending { it.date }
    }

    override suspend fun withdrawal(id: String) =
        stored.value.find { it.id == id } ?: throw DataException(DataFailure.NotFound)

    override suspend fun reasons(ownerId: String): List<String> {
        readFailure?.let { throw DataException(it) }
        return stored.value.flatMap { it.reasons }.distinct().sorted()
    }

    override fun save(owner: User, withdrawal: Withdrawal) {
        saved += owner to withdrawal
    }

    override fun markDone(id: String) {
        stored.value = stored.value.map { if (it.id == id) it.copy(isForecast = false) else it }
    }

    override fun delete(id: String) {
        stored.value = stored.value.filterNot { it.id == id }
    }
}
