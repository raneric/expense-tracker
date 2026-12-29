package com.app.expensetracker.ui.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.app.expensetracker.R
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.AuthFailure

@get:StringRes
val DataFailure.text: Int
    get() = when (this) {
        DataFailure.PermissionDenied -> R.string.error_permission_denied
        DataFailure.SessionExpired -> R.string.error_session_expired
        DataFailure.Network -> R.string.error_network
        DataFailure.Timeout -> R.string.error_timeout
        DataFailure.NotFound -> R.string.error_not_found
        DataFailure.Unknown -> R.string.error_unknown
    }

/** @param code Firebase's own error code, shown for problems the app doesn't recognise. */
@Composable
fun authFailureText(failure: AuthFailure, code: String?): String = when (failure) {
    AuthFailure.WrongCredentials -> stringResource(R.string.error_wrong_credentials)
    AuthFailure.InvalidEmail -> stringResource(R.string.login_email_invalid)
    AuthFailure.UserDisabled -> stringResource(R.string.error_user_disabled)
    AuthFailure.TooManyRequests -> stringResource(R.string.error_too_many_requests)
    AuthFailure.Network -> stringResource(R.string.error_network)
    AuthFailure.Unknown -> code
        ?.let { stringResource(R.string.error_unknown_with_code, it) }
        ?: stringResource(R.string.error_unknown)
}
