package com.app.expensetracker.ui.unlock

import android.content.Context
import androidx.biometric.AuthenticationRequest.Biometric
import androidx.biometric.AuthenticationRequest.Companion.biometricRequest
import androidx.biometric.AuthenticationResult
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.biometric.compose.rememberAuthenticationLauncher
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.app.expensetracker.R

/**
 * Hides the amounts, or checks who the user is to show them: by fingerprint or
 * face when the phone has one set up, and otherwise by password.
 */
@Composable
fun rememberUnlockToggle(viewModel: UnlockViewModel, onCancelled: () -> Unit = {}): () -> Unit {
    val context = LocalContext.current
    val title = stringResource(R.string.unlock_biometric_title)
    val explanation = stringResource(R.string.unlock_explanation)
    val usePassword = stringResource(R.string.unlock_use_password)

    val launcher = rememberAuthenticationLauncher { result ->
        when (nextStep(result)) {
            UnlockStep.Show -> viewModel.onRecognised()
            UnlockStep.AskPassword -> viewModel.askPassword()
            UnlockStep.Nothing -> onCancelled()
        }
    }
    return {
        when {
            viewModel.state.value.isUnlocked -> viewModel.close()
            context.hasBiometrics() -> launcher.launch(
                biometricRequest(title, Biometric.Fallback.CustomOption(usePassword)) {
                    setSubtitle(explanation)
                    // Class 2 also accepts the face unlock of most phones.
                    setMinStrength(Biometric.Strength.Class2)
                    setIsConfirmationRequired(false)
                },
            )
            else -> viewModel.askPassword()
        }
    }
}

internal enum class UnlockStep { Show, AskPassword, Nothing }

internal fun nextStep(result: AuthenticationResult): UnlockStep = when (result) {
    is AuthenticationResult.Success -> UnlockStep.Show
    is AuthenticationResult.CustomFallbackSelected -> UnlockStep.AskPassword
    is AuthenticationResult.Error -> when (result.errorCode) {
        BiometricPrompt.ERROR_USER_CANCELED, BiometricPrompt.ERROR_CANCELED -> UnlockStep.Nothing
        // Too many wrong tries, or the sensor doesn't work.
        else -> UnlockStep.AskPassword
    }
}

private fun Context.hasBiometrics() =
    BiometricManager.from(this).canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
