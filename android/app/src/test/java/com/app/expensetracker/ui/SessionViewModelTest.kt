package com.app.expensetracker.ui

import com.app.expensetracker.FakeAuthRepository
import com.app.expensetracker.MainDispatcherRule
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.ui.session.SessionState
import com.app.expensetracker.ui.session.SessionViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SessionViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val auth = FakeAuthRepository()

    @Test
    fun `stays loading until the saved session is known`() {
        assertEquals(SessionState.Loading, SessionViewModel(auth).state.value)
    }

    @Test
    fun `restores a saved session, then signs out`() {
        val user = User("uid", "me@example.com")
        auth.currentUser.tryEmit(user)
        val viewModel = SessionViewModel(auth)
        assertEquals(SessionState.SignedIn(user), viewModel.state.value)

        viewModel.signOut()
        assertEquals(SessionState.SignedOut, viewModel.state.value)
    }
}
