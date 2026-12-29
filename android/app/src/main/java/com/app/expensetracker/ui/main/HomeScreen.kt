package com.app.expensetracker.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.app.expensetracker.R
import com.app.expensetracker.ui.theme.ExpenseTrackerTheme

/** The four tabs, with the top bar and bottom navigation around them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onSignOut: () -> Unit,
    dashboard: @Composable () -> Unit,
    withdrawals: @Composable () -> Unit,
) {
    val backStack = rememberNavBackStack(Tab.Dashboard)
    val current = backStack.last() as Tab

    // Back from any other tab returns to the dashboard, and back again leaves the app.
    fun select(tab: Tab) {
        if (tab == current) return
        if (tab != Tab.Dashboard) backStack.add(tab)
        if (current != Tab.Dashboard) backStack.remove(current)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(current.label)) },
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
            modifier = Modifier.padding(padding),
            entryProvider = entryProvider {
                entry<Tab> { tab ->
                    when (tab) {
                        Tab.Dashboard -> dashboard()
                        Tab.Withdrawals -> withdrawals()
                        Tab.Gas, Tab.Profile -> ComingSoon()
                    }
                }
            },
        )
    }
}

/** Stands in for each screen until its own phase replaces it. */
@Composable
private fun ComingSoon() {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(R.string.coming_soon),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
private fun HomeScreenPreview() {
    ExpenseTrackerTheme { HomeScreen(onSignOut = {}, dashboard = {}, withdrawals = {}) }
}
