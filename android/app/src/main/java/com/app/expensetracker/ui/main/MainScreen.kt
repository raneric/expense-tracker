package com.app.expensetracker.ui.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.app.expensetracker.ui.dashboard.DashboardRoute
import com.app.expensetracker.ui.editor.EditorRoute
import com.app.expensetracker.ui.gas.GasRoute
import com.app.expensetracker.ui.grocery.GroceryRoute
import com.app.expensetracker.ui.profile.ProfileRoute
import com.app.expensetracker.ui.withdrawals.WithdrawalsRoute
import kotlinx.serialization.Serializable

// Not private: saving the back stack finds these by reflection, which crashes on private classes.
@Serializable
internal data object Home : NavKey

/** Adds a withdrawal when [withdrawalId] is null. */
@Serializable
internal data class Editor(val withdrawalId: String?) : NavKey

/** Everything behind the login: the tabs, and the screens that cover them. */
@Composable
fun MainScreen(onSignOut: () -> Unit, destination: Destination?, onDestinationOpened: () -> Unit) {
    val backStack = rememberNavBackStack(Home)

    fun open(screen: NavKey) {
        // Ignore a second tap while the first screen is still opening.
        if (backStack.last() == Home) backStack.add(screen)
    }

    fun close() {
        if (backStack.size > 1) backStack.removeLastOrNull()
    }

    LaunchedEffect(destination) {
        if (destination == Destination.AddWithdrawal) {
            // An open form stays, with what has been typed in it.
            open(Editor(withdrawalId = null))
            onDestinationOpened()
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = ::close,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            // Each screen gets its own ViewModel, so every form starts fresh.
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Home> {
                HomeScreen(
                    onSignOut = onSignOut,
                    // With a form open, this waits until the form is closed.
                    openTab = if (destination == Destination.Gas) Tab.Gas else null,
                    onTabOpened = onDestinationOpened,
                    dashboard = { DashboardRoute() },
                    withdrawals = {
                        WithdrawalsRoute(
                            onAdd = { open(Editor(withdrawalId = null)) },
                            onEdit = { open(Editor(it.id)) },
                        )
                    },
                    grocery = { GroceryRoute() },
                    gas = { GasRoute() },
                    profile = { ProfileRoute() },
                )
            }
            entry<Editor> { key -> EditorRoute(key.withdrawalId, onClose = ::close) }
        },
    )
}
