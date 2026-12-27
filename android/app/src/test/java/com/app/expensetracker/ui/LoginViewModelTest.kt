package com.app.expensetracker.ui

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.app.expensetracker.FakeAuthRepository
import com.app.expensetracker.MainDispatcherRule
import com.app.expensetracker.data.auth.AuthException
import com.app.expensetracker.data.auth.AuthFailure
import com.app.expensetracker.ui.login.EmailError
import com.app.expensetracker.ui.login.LoginMessage
import com.app.expensetracker.ui.login.LoginUiState
import com.app.expensetracker.ui.login.LoginViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val auth = FakeAuthRepository()
    private val viewModel = LoginViewModel(auth)

    @Test
    fun `signs in with the trimmed email and clears the form`() {
        viewModel.onEmailChange(" me@example.com ")
        viewModel.password.setTextAndPlaceCursorAtEnd(" secret ")
        viewModel.signIn()

        assertEquals(listOf("me@example.com" to " secret "), auth.signInCalls)
        assertEquals(LoginUiState(), viewModel.state.value)
        assertEquals("", viewModel.password.text.toString())
    }

    @Test
    fun `an invalid email is flagged without calling the server`() {
        viewModel.onEmailChange("me@example")
        viewModel.password.setTextAndPlaceCursorAtEnd("secret")
        viewModel.signIn()

        assertEquals(EmailError.Invalid, viewModel.state.value.emailError)
        assertTrue(auth.signInCalls.isEmpty())
    }

    @Test
    fun `a refused sign-in shows why and keeps the form`() {
        auth.failure = AuthException(AuthFailure.WrongCredentials, "ERROR_INVALID_CREDENTIAL")
        viewModel.onEmailChange("me@example.com")
        viewModel.password.setTextAndPlaceCursorAtEnd("wrong")
        viewModel.signIn()

        val state = viewModel.state.value
        assertFalse(state.isSigningIn)
        assertEquals("me@example.com", state.email)
        assertEquals(
            LoginMessage.Failed(AuthFailure.WrongCredentials, "ERROR_INVALID_CREDENTIAL"),
            state.message,
        )
    }

    @Test
    fun `password reset needs an email`() {
        viewModel.sendPasswordReset()

        assertEquals(EmailError.Required, viewModel.state.value.emailError)
        assertTrue(auth.resetCalls.isEmpty())
    }

    @Test
    fun `password reset doesn't reveal that an account is missing`() {
        auth.failure = AuthException(AuthFailure.WrongCredentials, "ERROR_USER_NOT_FOUND")
        viewModel.onEmailChange("nobody@example.com")
        viewModel.sendPasswordReset()

        assertEquals(LoginMessage.ResetSent("nobody@example.com"), viewModel.state.value.message)
    }
}
