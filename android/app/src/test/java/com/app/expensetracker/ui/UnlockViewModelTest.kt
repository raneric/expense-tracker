package com.app.expensetracker.ui

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.biometric.AuthenticationRequest.Biometric.Fallback
import androidx.biometric.AuthenticationResult
import androidx.biometric.BiometricPrompt
import com.app.expensetracker.FakeAuthRepository
import com.app.expensetracker.MainDispatcherRule
import com.app.expensetracker.data.auth.AuthException
import com.app.expensetracker.data.auth.AuthFailure
import com.app.expensetracker.ui.unlock.UnlockStep
import com.app.expensetracker.ui.unlock.UnlockUiState
import com.app.expensetracker.ui.unlock.UnlockViewModel
import com.app.expensetracker.ui.unlock.nextStep
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UnlockViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val auth = FakeAuthRepository()
    private val viewModel by lazy { UnlockViewModel(auth) }

    private fun confirm(password: String) {
        viewModel.askPassword()
        viewModel.password.setTextAndPlaceCursorAtEnd(password)
        viewModel.confirm()
    }

    @Test
    fun `the right password shows the amounts for 30 seconds`() = runTest {
        confirm("secret")
        assertEquals(UnlockUiState(isUnlocked = true), viewModel.state.value)
        assertEquals("", viewModel.password.text.toString())

        advanceTimeBy(29.seconds)
        assertTrue(viewModel.state.value.isUnlocked)
        advanceTimeBy(2.seconds)
        assertFalse(viewModel.state.value.isUnlocked)
    }

    @Test
    fun `a wrong password keeps them hidden and asks again`() = runTest {
        auth.failure = AuthException(AuthFailure.WrongCredentials)
        confirm("wrong")
        val state = viewModel.state.value
        assertFalse(state.isUnlocked)
        assertTrue(state.isAsking)
        assertEquals(AuthFailure.WrongCredentials, state.failure?.failure)
    }

    @Test
    fun `hiding early cancels the timer, so the next 30 seconds are complete`() = runTest {
        confirm("secret")
        advanceTimeBy(20.seconds)
        viewModel.close()
        assertFalse(viewModel.state.value.isUnlocked)

        confirm("secret")
        advanceTimeBy(20.seconds)
        assertTrue(viewModel.state.value.isUnlocked)
    }

    @Test
    fun `a recognised fingerprint shows them for 30 seconds without a password`() = runTest {
        viewModel.onRecognised()
        advanceTimeBy(29.seconds)
        assertEquals(UnlockUiState(isUnlocked = true), viewModel.state.value)
        advanceTimeBy(2.seconds)
        assertFalse(viewModel.state.value.isUnlocked)
    }

    @Test
    fun `the password stands in for a sensor that gave up, but not after a cancel`() {
        fun after(error: Int) = nextStep(AuthenticationResult.Error(error, ""))
        assertEquals(UnlockStep.AskPassword, after(BiometricPrompt.ERROR_LOCKOUT))
        assertEquals(UnlockStep.AskPassword, after(BiometricPrompt.ERROR_HW_UNAVAILABLE))
        assertEquals(UnlockStep.Nothing, after(BiometricPrompt.ERROR_USER_CANCELED))
        assertEquals(
            UnlockStep.AskPassword,
            nextStep(AuthenticationResult.CustomFallbackSelected(Fallback.CustomOption("Use password"))),
        )
    }
}
