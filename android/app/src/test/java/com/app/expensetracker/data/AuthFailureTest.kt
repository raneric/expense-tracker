package com.app.expensetracker.data

import com.app.expensetracker.data.auth.AuthFailure
import com.app.expensetracker.data.auth.authFailureForCode
import org.junit.Assert.assertEquals
import org.junit.Test

class AuthFailureTest {
    @Test
    fun `every wrong email or password code reads the same`() {
        listOf(
            "ERROR_INVALID_CREDENTIAL",
            "ERROR_INVALID_LOGIN_CREDENTIALS",
            "ERROR_WRONG_PASSWORD",
            "ERROR_USER_NOT_FOUND",
        ).forEach { assertEquals(it, AuthFailure.WrongCredentials, authFailureForCode(it)) }
    }

    @Test
    fun `unrecognised codes are unknown`() {
        assertEquals(AuthFailure.Unknown, authFailureForCode("ERROR_SOMETHING_NEW"))
    }
}
