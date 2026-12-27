package com.app.expensetracker.ui.withdrawals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.expensetracker.data.DataException
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.AuthRepository
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.data.withdrawals.WithdrawalRepository
import com.app.expensetracker.model.Period
import com.app.expensetracker.model.Withdrawal
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WithdrawalsUiState(
    val period: Period = Period.Preset.CurrentMonth,
    /** Null while loading. */
    val withdrawals: List<Withdrawal>? = null,
    val failure: DataFailure? = null,
) {
    val spent: Double get() = withdrawals.orEmpty().filterNot { it.isForecast }.sumOf { it.amount }
    val withForecast: Double get() = withdrawals.orEmpty().sumOf { it.amount }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WithdrawalsViewModel @Inject constructor(
    authRepository: AuthRepository,
    private val repository: WithdrawalRepository,
    private val clock: Clock,
) : ViewModel() {
    private val period = MutableStateFlow<Period>(Period.Preset.CurrentMonth)
    private val attempt = MutableStateFlow(0)

    val state: StateFlow<WithdrawalsUiState> =
        combine(authRepository.currentUser, period, attempt) { user, period, _ -> user to period }
            .flatMapLatest { (user, period) ->
                if (user == null) flowOf(WithdrawalsUiState(period)) else load(user, period)
            }
            // Stops listening shortly after the screen goes away. Coming back
            // starts again, which also moves "this month" on to the right month.
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WithdrawalsUiState())

    private val _writeFailure = MutableStateFlow<DataFailure?>(null)

    /** Why the server refused a change that had already been shown as saved. */
    val writeFailure: StateFlow<DataFailure?> = _writeFailure.asStateFlow()

    init {
        viewModelScope.launch {
            repository.writeFailures.collect { _writeFailure.value = it }
        }
    }

    private fun load(user: User, period: Period): Flow<WithdrawalsUiState> =
        repository.withdrawals(user.id, period.range(clock))
            .map { WithdrawalsUiState(period, it) }
            .onStart {
                // Keep showing the same period's list while it reconnects.
                val shown = state.value
                if (shown.withdrawals == null || shown.period != period) emit(WithdrawalsUiState(period))
            }
            .catch { error ->
                if (error !is DataException) throw error
                emit(WithdrawalsUiState(period, failure = error.failure))
            }

    fun onPeriodChange(newPeriod: Period) {
        period.value = newPeriod
    }

    fun retry() = attempt.update { it + 1 }

    fun markDone(withdrawal: Withdrawal) = repository.markDone(checkNotNull(withdrawal.id))

    fun delete(withdrawal: Withdrawal) = repository.delete(checkNotNull(withdrawal.id))

    fun onWriteFailureShown() {
        _writeFailure.value = null
    }
}
