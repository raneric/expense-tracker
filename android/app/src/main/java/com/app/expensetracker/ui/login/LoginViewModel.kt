package com.app.expensetracker.ui.login

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.expensetracker.data.auth.AuthException
import com.app.expensetracker.data.auth.AuthFailure
import com.app.expensetracker.data.auth.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class EmailError { Required, Invalid }

sealed interface LoginMessage {
    data class ResetSent(val email: String) : LoginMessage
    data class Failed(val failure: AuthFailure, val code: String?) : LoginMessage
}

data class LoginUiState(
    val email: String = "",
    val emailError: EmailError? = null,
    val isSigningIn: Boolean = false,
    val isSendingReset: Boolean = false,
    val message: LoginMessage? = null,
) {
    val isBusy get() = isSigningIn || isSendingReset
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    /** Kept out of the UI state and saved state, so it only ever lives in memory. */
    val password = TextFieldState()

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmailChange(email: String) = _state.update { it.copy(email = email, emailError = null) }

    fun onMessageShown() = _state.update { it.copy(message = null) }

    fun signIn() {
        val typedPassword = password.text.toString()
        if (_state.value.isBusy || typedPassword.isEmpty()) return
        val email = validEmailOrNull() ?: return

        _state.update { it.copy(isSigningIn = true, message = null) }
        viewModelScope.launch {
            try {
                // On success the session changes and the login screen goes away.
                authRepository.signIn(email, typedPassword)
                password.clearText()
                _state.value = LoginUiState()
            } catch (e: AuthException) {
                _state.update { it.copy(isSigningIn = false, message = e.toMessage()) }
            }
        }
    }

    fun sendPasswordReset() {
        if (_state.value.isBusy) return
        val email = validEmailOrNull() ?: return

        _state.update { it.copy(isSendingReset = true, message = null) }
        viewModelScope.launch {
            val message = try {
                authRepository.sendPasswordReset(email)
                LoginMessage.ResetSent(email)
            } catch (e: AuthException) {
                // Don't reveal whether an account exists for this address.
                if (e.failure == AuthFailure.WrongCredentials) {
                    LoginMessage.ResetSent(email)
                } else {
                    e.toMessage()
                }
            }
            _state.update { it.copy(isSendingReset = false, message = message) }
        }
    }

    /** Checks the typed address, flags the field when it's wrong, and returns it trimmed. */
    private fun validEmailOrNull(): String? {
        val email = _state.value.email.trim()
        val error = when {
            email.isEmpty() -> EmailError.Required
            !EMAIL_REGEX.matches(email) -> EmailError.Invalid
            else -> null
        }
        _state.update { it.copy(emailError = error) }
        return email.takeIf { error == null }
    }

    private fun AuthException.toMessage() = LoginMessage.Failed(failure, code)

    private companion object {
        /** Same rule as the website's `EMAIL_REGEX`. */
        val EMAIL_REGEX = Regex("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")
    }
}
