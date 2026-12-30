package com.app.expensetracker.ui.unlock

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.expensetracker.data.auth.AuthException
import com.app.expensetracker.data.auth.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** How long private amounts stay visible, in the app and on the widget. */
val VISIBLE_FOR = 30.seconds

data class UnlockUiState(
    val isUnlocked: Boolean = false,
    val isAsking: Boolean = false,
    val isChecking: Boolean = false,
    val failure: AuthException? = null,
)

/**
 * Shows private amounts for 30 seconds once the user has proved who they are.
 * The dashboard and the profile share it, so one check covers both.
 */
@HiltViewModel
class UnlockViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(UnlockUiState())
    val state: StateFlow<UnlockUiState> = _state.asStateFlow()

    /** Kept out of the state so that it's never copied or logged with it. */
    val password = TextFieldState()

    private var work: Job? = null

    fun askPassword() {
        close()
        _state.value = UnlockUiState(isAsking = true)
    }

    /** The phone recognised the user's fingerprint or face. */
    fun onRecognised() {
        close()
        work = viewModelScope.launch { showForAWhile() }
    }

    /** Hides the amounts, or stops asking for the password. */
    fun close() {
        work?.cancel()
        password.clearText()
        _state.value = UnlockUiState()
    }

    fun confirm() {
        if (_state.value.isChecking || password.text.isEmpty()) return
        _state.update { it.copy(isChecking = true, failure = null) }
        work = viewModelScope.launch {
            try {
                authRepository.reauthenticate(password.text.toString())
            } catch (e: AuthException) {
                _state.update { it.copy(isChecking = false, failure = e) }
                return@launch
            }
            password.clearText()
            showForAWhile()
        }
    }

    private suspend fun showForAWhile() {
        _state.value = UnlockUiState(isUnlocked = true)
        delay(VISIBLE_FOR)
        _state.value = UnlockUiState()
    }
}
