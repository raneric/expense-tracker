package com.app.expensetracker.data.auth

import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    /** The signed-in user, or null. Emits the current value on collection, then every change. */
    val currentUser: Flow<User?>

    /** @throws AuthException when the sign-in is refused or can't reach the server. */
    suspend fun signIn(email: String, password: String)

    /** @throws AuthException when the request is refused or can't reach the server. */
    suspend fun sendPasswordReset(email: String)

    fun signOut()
}
