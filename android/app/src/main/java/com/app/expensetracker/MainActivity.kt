package com.app.expensetracker

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.expensetracker.ui.login.LoginRoute
import com.app.expensetracker.ui.main.MainScreen
import com.app.expensetracker.ui.session.SessionState
import com.app.expensetracker.ui.session.SessionViewModel
import com.app.expensetracker.ui.theme.ExpenseTrackerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val sessionViewModel: SessionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Keep the splash screen up until we know whether the user is signed
        // in, so the login screen doesn't flash at every launch.
        installSplashScreen().setKeepOnScreenCondition {
            sessionViewModel.state.value == SessionState.Loading
        }
        super.onCreate(savedInstanceState)

        // Every screen is blue at the top, and the app only has a light theme:
        // light icons in the status bar, dark ones in the navigation bar.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )

        setContent {
            ExpenseTrackerTheme {
                val session by sessionViewModel.state.collectAsStateWithLifecycle()
                when (session) {
                    SessionState.Loading -> Unit
                    SessionState.SignedOut -> LoginRoute()
                    is SessionState.SignedIn -> MainScreen(onSignOut = sessionViewModel::signOut)
                }
            }
        }
    }
}
