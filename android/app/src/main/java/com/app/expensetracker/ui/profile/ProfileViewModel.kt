package com.app.expensetracker.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.expensetracker.data.DataException
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.AuthRepository
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.data.profile.ProfileRepository
import com.app.expensetracker.model.Profile
import dagger.hilt.android.lifecycle.HiltViewModel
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

data class ProfileUiState(
    /** Null while loading. */
    val profile: Profile? = null,
    val failure: DataFailure? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {
    private val attempt = MutableStateFlow(0)

    val state: StateFlow<ProfileUiState> =
        combine(authRepository.currentUser, attempt) { user, _ -> user }
            .flatMapLatest { user -> if (user == null) flowOf(ProfileUiState()) else load(user) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    private val _writeFailure = MutableStateFlow<DataFailure?>(null)

    /** Why the server refused a salary that had already been shown as saved. */
    val writeFailure: StateFlow<DataFailure?> = _writeFailure.asStateFlow()

    init {
        viewModelScope.launch {
            profileRepository.writeFailures.collect { _writeFailure.value = it }
        }
    }

    private fun load(user: User): Flow<ProfileUiState> = profileRepository.profile(user.id)
        .map { stored ->
            val profile = stored ?: Profile(salary = null)
            // An account without a profile still has the email it signs in with.
            ProfileUiState(profile.copy(email = profile.email.ifBlank { user.email }))
        }
        .catch { error ->
            if (error !is DataException) throw error
            emit(ProfileUiState(failure = error.failure))
        }

    fun retry() = attempt.update { it + 1 }

    fun setSalary(salary: Double) {
        viewModelScope.launch {
            val user = authRepository.currentUser.first() ?: return@launch
            profileRepository.setSalary(user.id, salary)
        }
    }

    fun onWriteFailureShown() {
        _writeFailure.value = null
    }
}
