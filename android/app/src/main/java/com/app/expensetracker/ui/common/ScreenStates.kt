package com.app.expensetracker.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.app.expensetracker.R
import com.app.expensetracker.data.DataFailure

@Composable
fun LoadFailed(failure: DataFailure, onRetry: () -> Unit) = Centered {
    Text(stringResource(failure.text), textAlign = TextAlign.Center)
    TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
}

@Composable
fun Centered(content: @Composable () -> Unit) = Column(
    modifier = Modifier
        .fillMaxSize()
        .padding(32.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
) { content() }

/** Explains a change that the server refused after it had been shown as saved. */
@Composable
fun FailureSnackbar(failure: DataFailure?, onShown: () -> Unit, modifier: Modifier = Modifier) {
    val hostState = remember { SnackbarHostState() }
    val text = failure?.let { stringResource(it.text) }
    LaunchedEffect(text) {
        if (text != null) {
            hostState.showSnackbar(text)
            onShown()
        }
    }
    SnackbarHost(hostState, modifier)
}
