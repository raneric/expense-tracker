package com.app.expensetracker.widget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.expensetracker.ui.main.openAppIntent
import com.app.expensetracker.ui.session.SessionState
import com.app.expensetracker.ui.session.SessionViewModel
import com.app.expensetracker.ui.theme.ExpenseTrackerTheme
import com.app.expensetracker.ui.unlock.UnlockDialog
import com.app.expensetracker.ui.unlock.UnlockViewModel
import com.app.expensetracker.ui.unlock.rememberUnlockToggle
import dagger.hilt.android.AndroidEntryPoint

/** A see-through screen that asks for the fingerprint or password over the home screen. */
@AndroidEntryPoint
class BalanceUnlockActivity : ComponentActivity() {
    private val sessionViewModel: SessionViewModel by viewModels()
    private val unlockViewModel: UnlockViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ExpenseTrackerTheme {
                val session by sessionViewModel.state.collectAsStateWithLifecycle()
                val unlock by unlockViewModel.state.collectAsStateWithLifecycle()
                val ask = rememberUnlockToggle(unlockViewModel, onCancelled = ::finish)
                var hasAsked by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(session) {
                    when (session) {
                        SessionState.Loading -> Unit
                        SessionState.SignedOut -> {
                            startActivity(openAppIntent())
                            finish()
                        }
                        is SessionState.SignedIn -> if (!hasAsked) {
                            hasAsked = true
                            ask()
                        }
                    }
                }
                LaunchedEffect(unlock.isUnlocked) {
                    if (unlock.isUnlocked) {
                        BalanceRevealWorker.start(applicationContext)
                        finish()
                    }
                }
                UnlockDialog(unlock, unlockViewModel.password, unlockViewModel::confirm, onDismiss = ::finish)
            }
        }
    }
}
