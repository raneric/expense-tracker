package com.app.expensetracker.data.auth

import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
) : AuthRepository {

    override val currentUser: Flow<User?> = callbackFlow {
        // Firebase calls the listener once on registration with the saved session.
        val listener = FirebaseAuth.AuthStateListener { state ->
            trySend(state.currentUser?.let { User(id = it.uid, email = it.email.orEmpty()) })
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    override suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).awaitAuth()
    }

    override suspend fun reauthenticate(password: String) {
        val user = auth.currentUser ?: throw AuthException(AuthFailure.Unknown)
        user.reauthenticate(EmailAuthProvider.getCredential(user.email.orEmpty(), password)).awaitAuth()
    }

    override suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email).awaitAuth()
    }

    override fun signOut() = auth.signOut()

    private suspend fun Task<*>.awaitAuth() {
        try {
            await()
        } catch (e: FirebaseException) {
            throw e.toAuthException()
        }
    }

    private fun FirebaseException.toAuthException(): AuthException = when (this) {
        is FirebaseNetworkException -> AuthException(AuthFailure.Network, cause = this)
        is FirebaseTooManyRequestsException -> AuthException(AuthFailure.TooManyRequests, cause = this)
        is FirebaseAuthException -> AuthException(authFailureForCode(errorCode), errorCode, this)
        else -> AuthException(AuthFailure.Unknown, cause = this)
    }
}
