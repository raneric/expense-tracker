package com.app.expensetracker.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.expensetracker.data.DataException
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.AuthRepository
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.data.profile.ProfileRepository
import com.app.expensetracker.data.savings.SavingRepository
import com.app.expensetracker.data.withdrawals.WithdrawalRepository
import com.app.expensetracker.model.DashboardMetrics
import com.app.expensetracker.model.Period
import com.app.expensetracker.model.Saving
import com.app.expensetracker.model.dashboardMetrics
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
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val period: Period = Period.Preset.CurrentMonth,
    /** Null while loading. */
    val metrics: DashboardMetrics? = null,
    val failure: DataFailure? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val withdrawalRepository: WithdrawalRepository,
    private val savingRepository: SavingRepository,
    private val profileRepository: ProfileRepository,
    private val clock: Clock,
) : ViewModel() {
    private val period = MutableStateFlow<Period>(Period.Preset.CurrentMonth)
    private val attempt = MutableStateFlow(0)

    val state: StateFlow<DashboardUiState> =
        combine(authRepository.currentUser, period, attempt) { user, period, _ -> user to period }
            .flatMapLatest { (user, period) ->
                if (user == null) flowOf(DashboardUiState(period)) else load(user, period)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    private val _writeFailure = MutableStateFlow<DataFailure?>(null)

    /** Why the server refused a saving that had already been shown as added. */
    val writeFailure: StateFlow<DataFailure?> = _writeFailure.asStateFlow()

    val today: LocalDate get() = LocalDate.now(clock)

    init {
        viewModelScope.launch {
            savingRepository.writeFailures.collect { _writeFailure.value = it }
        }
    }

    private fun load(user: User, period: Period): Flow<DashboardUiState> =
        combine(
            withdrawalRepository.withdrawals(user.id, period.range(clock)),
            savingRepository.savings(user.id),
            profileRepository.profile(user.id),
        ) { withdrawals, savings, profile ->
            DashboardUiState(period, dashboardMetrics(withdrawals, savings, profile?.salary, clock.zone))
        }
            .onStart {
                // Keep showing the same period's figures while it reconnects.
                val shown = state.value
                if (shown.metrics == null || shown.period != period) emit(DashboardUiState(period))
            }
            .catch { error ->
                if (error !is DataException) throw error
                emit(DashboardUiState(period, failure = error.failure))
            }

    fun onPeriodChange(newPeriod: Period) {
        period.value = newPeriod
    }

    fun retry() = attempt.update { it + 1 }

    fun addSaving(amount: Double, date: LocalDate) {
        viewModelScope.launch {
            val user = authRepository.currentUser.first() ?: return@launch
            // Like the website: now for today, and midnight for any other day.
            val month = if (date == today) clock.instant() else date.atStartOfDay(clock.zone).toInstant()
            savingRepository.add(user.id, Saving(id = null, amount = amount, month = month))
        }
    }

    fun onWriteFailureShown() {
        _writeFailure.value = null
    }
}
