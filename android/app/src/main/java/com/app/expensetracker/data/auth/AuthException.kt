package com.app.expensetracker.data.auth

/** The sign-in problems the app explains to the user in plain language. */
enum class AuthFailure {
    WrongCredentials,
    InvalidEmail,
    UserDisabled,
    TooManyRequests,
    Network,
    Unknown,
}

/** @property code Firebase's own error code, kept for problems we don't recognise. */
class AuthException(
    val failure: AuthFailure,
    val code: String? = null,
    cause: Throwable? = null,
) : Exception(code ?: failure.name, cause)

/** Same mapping as the website's `errorFunctions.ts`. */
fun authFailureForCode(code: String): AuthFailure = when (code) {
    "ERROR_INVALID_CREDENTIAL",
    "ERROR_INVALID_LOGIN_CREDENTIALS",
    "ERROR_WRONG_PASSWORD",
    "ERROR_USER_NOT_FOUND",
    -> AuthFailure.WrongCredentials

    "ERROR_INVALID_EMAIL" -> AuthFailure.InvalidEmail
    "ERROR_USER_DISABLED" -> AuthFailure.UserDisabled
    "ERROR_TOO_MANY_REQUESTS" -> AuthFailure.TooManyRequests
    "ERROR_NETWORK_REQUEST_FAILED" -> AuthFailure.Network
    else -> AuthFailure.Unknown
}
