package com.app.expensetracker.ui.gas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.expensetracker.data.DataException
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.AuthRepository
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.data.gas.GasRepository
import com.app.expensetracker.model.GasStatus
import com.app.expensetracker.model.gasStatus
import com.app.expensetracker.model.startBottle
import com.app.expensetracker.reminder.GasReminders
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GasUiState(
    /** Null while loading. */
    val status: GasStatus? = null,
    val failure: DataFailure? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GasViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val gasRepository: GasRepository,
    private val reminders: GasReminders,
    private val clock: Clock,
) : ViewModel() {
    private val attempt = MutableStateFlow(0)

    val state: StateFlow<GasUiState> =
        combine(authRepository.currentUser, attempt) { user, _ -> user }
            .flatMapLatest { user -> if (user == null) flowOf(GasUiState()) else load(user) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GasUiState())

    private val _writeFailure = MutableStateFlow<DataFailure?>(null)

    /** Why the server refused a bottle that had already been shown as logged. */
    val writeFailure: StateFlow<DataFailure?> = _writeFailure.asStateFlow()

    /** Whether to remind the user 14 and 7 days before the forecast. */
    val isReminderOn: StateFlow<Boolean> = reminders.isOn

    val today: LocalDate get() = LocalDate.now(clock)

    init {
        viewModelScope.launch {
            gasRepository.writeFailures.collect { _writeFailure.value = it }
        }
    }

    private fun load(user: User): Flow<GasUiState> = gasRepository.bottles(user.id)
        .map { GasUiState(gasStatus(it, clock.instant(), clock.zone)) }
        .catch { error ->
            if (error !is DataException) throw error
            emit(GasUiState(failure = error.failure))
        }

    fun setReminder(on: Boolean) = reminders.setOn(on)

    fun retry() = attempt.update { it + 1 }

    fun startBottle(price: Double, date: LocalDate) {
        val status = state.value.status ?: return
        viewModelScope.launch {
            val user = authRepository.currentUser.first() ?: return@launch
            // Like the website: now for today, and midnight for any other day.
            val picked = if (date == today) clock.instant() else date.atStartOfDay(clock.zone).toInstant()
            // Midnight can be before the current bottle's start when both are on the same day.
            val start = maxOf(picked, status.current?.start ?: picked)
            gasRepository.save(user.id, status.startBottle(start, price, clock.zone))
        }
    }

    fun onWriteFailureShown() {
        _writeFailure.value = null
    }
}
