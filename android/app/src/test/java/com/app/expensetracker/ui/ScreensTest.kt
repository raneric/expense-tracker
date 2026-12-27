package com.app.expensetracker.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.app.expensetracker.data.auth.AuthFailure
import com.app.expensetracker.ui.login.LoginMessage
import com.app.expensetracker.ui.login.LoginScreen
import com.app.expensetracker.ui.login.LoginUiState
import com.app.expensetracker.ui.main.MainScreen
import com.app.expensetracker.ui.theme.ExpenseTrackerTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class ScreensTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun showLogin(state: LoginUiState) = compose.setContent {
        ExpenseTrackerTheme { LoginScreen(state, TextFieldState(), {}, {}, {}, {}) }
    }

    private fun tab(name: String) = compose.onNode(hasText(name) and hasClickAction())

    @Test
    fun `sign in is disabled until both fields are filled`() {
        showLogin(LoginUiState(email = "me@example.com"))
        compose.onNodeWithText("Sign in").assertIsNotEnabled()
    }

    @Test
    fun `a failed sign-in explains the problem`() {
        showLogin(LoginUiState(message = LoginMessage.Failed(AuthFailure.Network, null)))
        compose.onNodeWithText("Can't reach the server. Check your connection and try again.")
            .assertIsDisplayed()
    }

    @Test
    fun `back returns to the dashboard, then leaves the app`() {
        compose.setContent { ExpenseTrackerTheme { MainScreen(onSignOut = {}) } }
        tab("Dashboard").assertIsSelected()

        tab("Gas").performClick()
        tab("Profile").performClick()
        tab("Profile").assertIsSelected()

        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        tab("Dashboard").assertIsSelected()
        assertFalse(compose.activity.isFinishing)

        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        assertTrue(compose.activity.isFinishing)
    }

    @Test
    fun `sign out is reachable from the top bar`() {
        var signedOut = false
        compose.setContent { ExpenseTrackerTheme { MainScreen(onSignOut = { signedOut = true }) } }
        compose.onNodeWithContentDescription("Sign out").performClick()
        assertTrue(signedOut)
    }
}
