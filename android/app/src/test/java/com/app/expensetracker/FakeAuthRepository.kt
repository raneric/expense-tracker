package com.app.expensetracker

import com.app.expensetracker.data.auth.AuthException
import com.app.expensetracker.data.auth.AuthRepository
import com.app.expensetracker.data.auth.User
import kotlinx.coroutines.flow.MutableSharedFlow

class FakeAuthRepository : AuthRepository {
    /** Like Firebase, says nothing until the saved session has been read. */
    override val currentUser = MutableSharedFlow<User?>(replay = 1)

    var failure: AuthException? = null
    val signInCalls = mutableListOf<Pair<String, String>>()
    val resetCalls = mutableListOf<String>()

    override suspend fun signIn(email: String, password: String) {
        signInCalls += email to password
        failure?.let { throw it }
        currentUser.emit(User("uid", email))
    }

    override suspend fun reauthenticate(password: String) {
        failure?.let { throw it }
    }

    override suspend fun sendPasswordReset(email: String) {
        resetCalls += email
        failure?.let { throw it }
    }

    override fun signOut() {
        currentUser.tryEmit(null)
    }
}
