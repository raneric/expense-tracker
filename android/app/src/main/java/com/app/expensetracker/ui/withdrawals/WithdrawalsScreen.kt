package com.app.expensetracker.ui.withdrawals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.expensetracker.R
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.model.Period
import com.app.expensetracker.model.Withdrawal
import com.app.expensetracker.ui.common.formatAriary
import com.app.expensetracker.ui.common.formatDay
import com.app.expensetracker.ui.common.text
import com.app.expensetracker.ui.theme.ForecastOrange

@Composable
fun WithdrawalsRoute(
    onAdd: () -> Unit,
    onEdit: (Withdrawal) -> Unit,
    viewModel: WithdrawalsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val writeFailure by viewModel.writeFailure.collectAsStateWithLifecycle()
    WithdrawalsScreen(
        state = state,
        writeFailure = writeFailure,
        onPeriodChange = viewModel::onPeriodChange,
        onAdd = onAdd,
        onEdit = onEdit,
        onMarkDone = viewModel::markDone,
        onDelete = viewModel::delete,
        onRetry = viewModel::retry,
        onWriteFailureShown = viewModel::onWriteFailureShown,
    )
}

private sealed interface Confirmation {
    val withdrawal: Withdrawal

    data class Delete(override val withdrawal: Withdrawal) : Confirmation
    data class MarkDone(override val withdrawal: Withdrawal) : Confirmation
}

@Composable
fun WithdrawalsScreen(
    state: WithdrawalsUiState,
    writeFailure: DataFailure?,
    onPeriodChange: (Period) -> Unit,
    onAdd: () -> Unit,
    onEdit: (Withdrawal) -> Unit,
    onMarkDone: (Withdrawal) -> Unit,
    onDelete: (Withdrawal) -> Unit,
    onRetry: () -> Unit,
    onWriteFailureShown: () -> Unit,
) {
    var confirmation by remember { mutableStateOf<Confirmation?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val failureText = writeFailure?.let { stringResource(it.text) }
    LaunchedEffect(failureText) {
        if (failureText != null) {
            snackbarHostState.showSnackbar(failureText)
            onWriteFailureShown()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            PeriodChips(state.period, onPeriodChange, Modifier.padding(vertical = 8.dp))
            when {
                state.failure != null -> LoadFailed(state.failure, onRetry)
                state.withdrawals == null -> Centered { CircularProgressIndicator() }
                else -> WithdrawalList(
                    state = state,
                    withdrawals = state.withdrawals,
                    onEdit = onEdit,
                    onMarkDone = { confirmation = Confirmation.MarkDone(it) },
                    onDelete = { confirmation = Confirmation.Delete(it) },
                )
            }
        }
        FloatingActionButton(
            onClick = onAdd,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            Icon(painterResource(R.drawable.ic_add), stringResource(R.string.withdrawal_add))
        }
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }

    confirmation?.let { current ->
        ConfirmationDialog(
            confirmation = current,
            onConfirm = {
                confirmation = null
                when (current) {
                    is Confirmation.Delete -> onDelete(current.withdrawal)
                    is Confirmation.MarkDone -> onMarkDone(current.withdrawal)
                }
            },
            onDismiss = { confirmation = null },
        )
    }
}

@Composable
private fun WithdrawalList(
    state: WithdrawalsUiState,
    withdrawals: List<Withdrawal>,
    onEdit: (Withdrawal) -> Unit,
    onMarkDone: (Withdrawal) -> Unit,
    onDelete: (Withdrawal) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Room at the bottom so the add button never covers the last item.
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "totals") { Totals(state) }
        if (withdrawals.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = stringResource(R.string.withdrawals_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                )
            }
        }
        items(withdrawals, key = { it.id.orEmpty() }) { withdrawal ->
            WithdrawalCard(
                withdrawal = withdrawal,
                onEdit = { onEdit(withdrawal) },
                onMarkDone = { onMarkDone(withdrawal) },
                onDelete = { onDelete(withdrawal) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun Totals(state: WithdrawalsUiState) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Total(stringResource(R.string.withdrawals_spent), state.spent, Modifier.weight(1f))
            Total(stringResource(R.string.withdrawals_with_forecast), state.withForecast, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Total(label: String, amount: Double, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Text(
            text = formatAriary(amount),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun WithdrawalCard(
    withdrawal: Withdrawal,
    onEdit: () -> Unit,
    onMarkDone: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = if (withdrawal.isForecast) ForecastOrange else MaterialTheme.colorScheme.primary

    OutlinedCard(
        onClick = onEdit,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (withdrawal.isForecast) {
            BorderStroke(1.5.dp, ForecastOrange)
        } else {
            CardDefaults.outlinedCardBorder()
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = withdrawal.reasons.joinToString().ifEmpty {
                        stringResource(R.string.withdrawal_no_reason)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                ActionsMenu(onEdit, onDelete)
            }
            Row(
                modifier = Modifier.padding(end = 16.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    SecondaryText(formatDay(withdrawal.date))
                    if (withdrawal.location.isNotBlank()) SecondaryText(withdrawal.location)
                }
                Text(
                    text = formatAriary(withdrawal.amount),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
            if (withdrawal.comments.isNotBlank()) {
                Text(
                    text = withdrawal.comments,
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 16.dp),
                )
            }
            if (withdrawal.isPending) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_pending_sync),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    SecondaryText(stringResource(R.string.withdrawal_pending))
                }
            }
            if (withdrawal.isForecast) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.withdrawal_forecast),
                        style = MaterialTheme.typography.labelLarge,
                        color = ForecastOrange,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onMarkDone) {
                        Text(stringResource(R.string.withdrawal_mark_done))
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondaryText(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun ActionsMenu(onEdit: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(painterResource(R.drawable.ic_more), stringResource(R.string.withdrawal_actions))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.withdrawal_edit)) },
                onClick = {
                    expanded = false
                    onEdit()
                },
            )
            DropdownMenuItem(
                text = {
                    Text(stringResource(R.string.withdrawal_delete), color = MaterialTheme.colorScheme.error)
                },
                onClick = {
                    expanded = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun ConfirmationDialog(confirmation: Confirmation, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val (question, action) = when (confirmation) {
        is Confirmation.Delete -> R.string.withdrawal_delete_question to R.string.withdrawal_delete
        is Confirmation.MarkDone -> R.string.withdrawal_mark_done_question to R.string.withdrawal_mark_done
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            val withdrawal = confirmation.withdrawal
            Text(stringResource(question, formatAriary(withdrawal.amount), formatDay(withdrawal.date)))
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(action)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun LoadFailed(failure: DataFailure, onRetry: () -> Unit) = Centered {
    Text(stringResource(failure.text), textAlign = TextAlign.Center)
    TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
}

@Composable
private fun Centered(content: @Composable () -> Unit) = Column(
    modifier = Modifier
        .fillMaxSize()
        .padding(32.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
) { content() }
