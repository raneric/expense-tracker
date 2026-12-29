package com.app.expensetracker.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.app.expensetracker.MADAGASCAR
import com.app.expensetracker.at
import com.app.expensetracker.data.auth.AuthFailure
import com.app.expensetracker.model.Saving
import com.app.expensetracker.model.Withdrawal
import com.app.expensetracker.model.dashboardMetrics
import com.app.expensetracker.ui.dashboard.DashboardScreen
import com.app.expensetracker.ui.dashboard.DashboardUiState
import com.app.expensetracker.ui.editor.EditorActions
import com.app.expensetracker.ui.editor.EditorForm
import com.app.expensetracker.ui.editor.EditorScreen
import com.app.expensetracker.ui.editor.EditorUiState
import com.app.expensetracker.ui.login.LoginMessage
import com.app.expensetracker.ui.login.LoginScreen
import com.app.expensetracker.ui.login.LoginUiState
import com.app.expensetracker.ui.main.HomeScreen
import com.app.expensetracker.ui.theme.ExpenseTrackerTheme
import com.app.expensetracker.ui.withdrawals.WithdrawalsScreen
import com.app.expensetracker.ui.withdrawals.WithdrawalsUiState
import com.app.expensetracker.withdrawal
import java.time.LocalDate
import org.junit.Assert.assertEquals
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
        compose.setContent { ExpenseTrackerTheme { HomeScreen(onSignOut = {}, dashboard = {}, withdrawals = {}) } }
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
        compose.setContent { ExpenseTrackerTheme { HomeScreen(onSignOut = { signedOut = true }, dashboard = {}, withdrawals = {}) } }
        compose.onNodeWithContentDescription("Sign out").performClick()
        assertTrue(signedOut)
    }

    private fun showWithdrawals(
        vararg withdrawals: Withdrawal,
        onMarkDone: (Withdrawal) -> Unit = {},
        onDelete: (Withdrawal) -> Unit = {},
    ) = compose.setContent {
        ExpenseTrackerTheme {
            WithdrawalsScreen(
                state = WithdrawalsUiState(withdrawals = withdrawals.toList()),
                writeFailure = null,
                onPeriodChange = {},
                onAdd = {},
                onEdit = {},
                onMarkDone = onMarkDone,
                onDelete = onDelete,
                onRetry = {},
                onWriteFailureShown = {},
            )
        }
    }

    @Test
    fun `deleting asks first`() {
        val deleted = mutableListOf<Withdrawal>()
        val item = withdrawal()
        showWithdrawals(item, onDelete = { deleted += it })

        compose.onNodeWithContentDescription("More actions").performClick()
        compose.onNodeWithText("Delete").performClick()
        assertTrue(deleted.isEmpty())

        compose.onNodeWithText("Delete").performClick()
        assertEquals(listOf(item), deleted)
    }

    @Test
    fun `only forecasts can be marked as done`() {
        showWithdrawals(withdrawal(id = "a"), withdrawal(id = "b", isForecast = true))
        compose.onAllNodesWithText("Mark as done").assertCountEquals(1)
    }

    @Test
    fun `closing the form with changes asks first`() {
        var closed = false
        val state = EditorUiState(
            isNew = true,
            form = EditorForm(date = LocalDate.of(2026, 12, 15)),
            hasChanges = true,
        )
        compose.setContent {
            ExpenseTrackerTheme { EditorScreen(state, EditorActions(onClose = { closed = true })) }
        }
        compose.onNodeWithContentDescription("Close").performClick()
        assertFalse(closed)
        compose.onNodeWithText("Discard").performClick()
        assertTrue(closed)
    }

    private fun showDashboard(isBalanceVisible: Boolean) = compose.setContent {
        val metrics = dashboardMetrics(
            withdrawals = listOf(withdrawal(amount = 20_000.0)),
            savings = listOf(Saving("s1", 50_000.0, at("2026-11-30T00:00"))),
            salary = 100_000.0,
            zone = MADAGASCAR,
        )
        ExpenseTrackerTheme {
            DashboardScreen(DashboardUiState(metrics = metrics), isBalanceVisible, null, {}, {}, {}, {}, {})
        }
    }

    @Test
    fun `the balance is hidden until it is unlocked`() {
        showDashboard(isBalanceVisible = false)
        compose.onNodeWithText("•••••• Ar").assertIsDisplayed()
        compose.onAllNodesWithText("130\u202F000 Ar").assertCountEquals(0)
    }

    @Test
    fun `an unlocked balance is shown`() {
        showDashboard(isBalanceVisible = true)
        compose.onNodeWithText("130\u202F000 Ar").assertIsDisplayed()
    }

    @Test
    fun `the weekly chart reads its amounts aloud`() {
        showDashboard(isBalanceVisible = false)
        compose.onNodeWithContentDescription(
            "Dec 7 – 13: 20\u202F000 Ar spent, 20\u202F000 Ar with forecast",
        ).assertExists()
    }
}
