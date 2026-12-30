package com.app.expensetracker.ui.main

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.app.expensetracker.R
import com.app.expensetracker.ui.common.AppTopBar
import com.app.expensetracker.ui.theme.ExpenseTrackerTheme

/** The tabs, with the top bar and bottom navigation around them. */
@Composable
fun HomeScreen(
    onSignOut: () -> Unit,
    dashboard: @Composable () -> Unit,
    withdrawals: @Composable () -> Unit,
    grocery: @Composable () -> Unit,
    gas: @Composable () -> Unit,
    profile: @Composable () -> Unit,
    /** A tab to switch to, from outside the app. */
    openTab: Tab? = null,
    onTabOpened: () -> Unit = {},
) {
    val backStack = rememberNavBackStack(Tab.Dashboard)
    val current = backStack.last() as Tab

    // Back from any other tab returns to the dashboard, and back again leaves the app.
    fun select(tab: Tab) {
        if (tab == current) return
        if (tab != Tab.Dashboard) backStack.add(tab)
        if (current != Tab.Dashboard) backStack.remove(current)
    }

    LaunchedEffect(openTab) {
        if (openTab != null) {
            select(openTab)
            onTabOpened()
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(current.title),
                icon = current.icon,
                actions = {
                    IconButton(onClick = onSignOut) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sign_out),
                            contentDescription = stringResource(R.string.sign_out),
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == current,
                        onClick = { select(tab) },
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { Text(stringResource(tab.label)) },
                    )
                }
            }
        },
    ) { padding ->
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            entryProvider = entryProvider {
                entry<Tab> { tab ->
                    when (tab) {
                        Tab.Dashboard -> dashboard()
                        Tab.Withdrawals -> withdrawals()
                        Tab.Grocery -> grocery()
                        Tab.Gas -> gas()
                        Tab.Profile -> profile()
                    }
                }
            },
        )
    }
}

@Preview
@Composable
private fun HomeScreenPreview() {
    ExpenseTrackerTheme { HomeScreen({}, {}, {}, {}, {}, {}) }
}
