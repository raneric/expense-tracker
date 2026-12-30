package com.app.expensetracker.ui.withdrawals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.expensetracker.R
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.model.Period
import com.app.expensetracker.model.Withdrawal
import com.app.expensetracker.ui.common.Centered
import com.app.expensetracker.ui.common.FailureSnackbar
import com.app.expensetracker.ui.common.LoadFailed
import com.app.expensetracker.ui.common.PeriodChips
import com.app.expensetracker.ui.common.formatAriary
import com.app.expensetracker.ui.common.formatDay
import com.app.expensetracker.ui.theme.ExpenseTrackerTheme
import com.app.expensetracker.ui.theme.ForecastOnDark
import com.app.expensetracker.ui.theme.ForecastOrange
import com.app.expensetracker.ui.theme.Tint800
import com.app.expensetracker.ui.theme.Tint900
import java.time.Instant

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
        FailureSnackbar(writeFailure, onWriteFailureShown, Modifier.align(Alignment.BottomCenter))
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

/**
 * A summary card that puts the money already spent first, then shows how much the
 * forecasts add on top of it, both as a split bar and as the projected total.
 */
@Composable
private fun Totals(state: WithdrawalsUiState) {
    val spent = state.spent
    val total = state.withForecast
    val forecast = (total - spent).coerceAtLeast(0.0)

    Card(
        shape = RoundedCornerShape(4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent, contentColor = Color.White),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                // Same gradient as the top bar, so the summary reads as part of the header.
                .background(color= Tint800)
                .padding(20.dp),
        ) {
            Text(
                text = stringResource(R.string.withdrawals_spent),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.8f),
            )
            Text(
                text = formatAriary(spent),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(16.dp))
            SplitBar(spent = spent, forecast = forecast)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(ForecastOnDark),
                )
                Text(
                    text = stringResource(R.string.withdrawals_with_forecast),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .weight(1f),
                )
                Text(
                    text = formatAriary(total),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/** Spent in white, forecasts in orange, over a faint track when there is nothing yet. */
@Composable
private fun SplitBar(spent: Double, forecast: Double) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.2f)),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val total = spent + forecast
        if (spent > 0) {
            Box(
                Modifier
                    .weight((spent / total).toFloat())
                    .fillMaxHeight()
                    .background(Color.White),
            )
        }
        if (forecast > 0) {
            Box(
                Modifier
                    .weight((forecast / total).toFloat())
                    .fillMaxHeight()
                    .background(ForecastOnDark),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TotalsPreview() {
    ExpenseTrackerTheme {
        Box(Modifier.padding(16.dp)) {
            Totals(
                WithdrawalsUiState(
                    withdrawals = listOf(
                        previewWithdrawal,
                        previewWithdrawal.copy(id = "forecast", amount = 50_000.0, isForecast = true),
                    ),
                ),
            )
        }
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

private val previewWithdrawal = Withdrawal(
    id = "preview",
    reasons = listOf("Groceries", "Gas"),
    date = Instant.parse("2026-12-24T10:00:00Z"),
    amount = 125_000.0,
    location = "Antananarivo",
    isForecast = false,
    comments = "Weekly shopping",
    details = emptyList(),
)

@Preview(showBackground = true)
@Composable
private fun WithdrawalCardPreview() {
    ExpenseTrackerTheme {
        WithdrawalCard(
            withdrawal = previewWithdrawal,
            onEdit = {},
            onMarkDone = {},
            onDelete = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun WithdrawalCardForecastPendingPreview() {
    ExpenseTrackerTheme {
        WithdrawalCard(
            withdrawal = previewWithdrawal.copy(isForecast = true, isPending = true),
            onEdit = {},
            onMarkDone = {},
            onDelete = {},
            modifier = Modifier.padding(16.dp),
        )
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
