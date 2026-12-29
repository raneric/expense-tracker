package com.app.expensetracker.ui

import com.app.expensetracker.FakeAuthRepository
import com.app.expensetracker.FakeProfileRepository
import com.app.expensetracker.MainDispatcherRule
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.data.auth.User
import com.app.expensetracker.model.Profile
import com.app.expensetracker.ui.profile.ProfileViewModel
import com.app.expensetracker.ui.profile.initials
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val auth = FakeAuthRepository().apply { currentUser.tryEmit(User("uid", "me@example.com")) }
    private val profiles = FakeProfileRepository(null)

    // Lazy, so that it starts after the rule has replaced the main dispatcher.
    private val viewModel by lazy { ProfileViewModel(auth, profiles) }

    @Test
    fun `an account without a profile can still fill in a salary`() = runTest {
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        assertEquals(Profile(salary = null, email = "me@example.com"), viewModel.state.value.profile)

        viewModel.setSalary(900_000.0)
        runCurrent()
        assertEquals(900_000.0, viewModel.state.value.profile?.salary)
    }

    @Test
    fun `a refused salary is reported once`() = runTest {
        viewModel
        runCurrent()
        profiles.writeFailures.emit(DataFailure.PermissionDenied)
        runCurrent()
        assertEquals(DataFailure.PermissionDenied, viewModel.writeFailure.value)
        viewModel.onWriteFailureShown()
        assertEquals(null, viewModel.writeFailure.value)
    }

    @Test
    fun `initials come from the name, or else the email`() {
        assertEquals("AL", initials(Profile(null, "ada", "Lovelace")))
        assertEquals("M", initials(Profile(null, email = "me@example.com")))
        assertEquals("", initials(Profile(null)))
    }
}
