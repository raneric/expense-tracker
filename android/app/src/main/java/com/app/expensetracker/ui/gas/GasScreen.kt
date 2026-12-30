package com.app.expensetracker.ui.gas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.expensetracker.R
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.model.GasBottle
import com.app.expensetracker.model.GasStatus
import com.app.expensetracker.ui.common.Centered
import com.app.expensetracker.ui.common.FailureSnackbar
import com.app.expensetracker.ui.common.LoadFailed
import com.app.expensetracker.ui.common.SecondaryText
import com.app.expensetracker.ui.common.Section
import com.app.expensetracker.ui.common.formatDay
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun GasRoute(viewModel: GasViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val writeFailure by viewModel.writeFailure.collectAsStateWithLifecycle()
    val isReminderOn by viewModel.isReminderOn.collectAsStateWithLifecycle()
    var logging by rememberSaveable { mutableStateOf(false) }

    GasScreen(
        state = state,
        today = viewModel.today,
        writeFailure = writeFailure,
        reminder = rememberReminderState(isReminderOn, viewModel::setReminder),
        onLog = { logging = true },
        onRetry = viewModel::retry,
        onWriteFailureShown = viewModel::onWriteFailureShown,
    )

    val status = state.status
    if (logging && status != null) {
        BottleDialog(
            today = viewModel.today,
            currentStart = status.current?.start?.atZone(ZoneId.systemDefault())?.toLocalDate(),
            onSave = { price, date ->
                logging = false
                viewModel.startBottle(price, date)
            },
            onDismiss = { logging = false },
        )
    }
}

@Composable
fun GasScreen(
    state: GasUiState,
    today: LocalDate,
    writeFailure: DataFailure?,
    reminder: ReminderState,
    onLog: () -> Unit,
    onRetry: () -> Unit,
    onWriteFailureShown: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        when {
            state.failure != null -> LoadFailed(state.failure, onRetry)
            state.status == null -> Centered { CircularProgressIndicator() }
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Section(stringResource(R.string.gas_current)) {
                    if (state.status.current == null) {
                        SecondaryText(stringResource(R.string.gas_empty))
                    } else {
                        CurrentBottle(state.status, state.status.current)
                    }
                    if (state.status.isPending) SecondaryText(stringResource(R.string.withdrawal_pending))
                    Button(onClick = onLog, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.gas_log))
                    }
                }
                ReminderSection(reminder)
                Section(stringResource(R.string.gas_calendar)) { GasCalendar(state.status, today) }
            }
        }
        FailureSnackbar(writeFailure, onWriteFailureShown, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun CurrentBottle(status: GasStatus, current: GasBottle) {
    val previousDays = status.previous?.totalDays ?: 0
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        if (status.runsOutOn != null) {
            CircularProgressIndicator(
                progress = { (status.daysInUse.toFloat() / previousDays).coerceIn(0f, 1f) },
                color = if (status.isOverForecast) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainer,
                strokeWidth = 14.dp,
                // The text inside says the same.
                modifier = Modifier.size(168.dp).clearAndSetSemantics {},
            )
        }
        Text(
            text = if (status.runsOutOn != null) {
                stringResource(R.string.gas_days_of, status.daysInUse, previousDays)
            } else {
                pluralStringResource(R.plurals.days, status.daysInUse, status.daysInUse)
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
    InfoRow(stringResource(R.string.gas_in_use_since), formatDay(current.start))
    if (status.runsOutOn != null) {
        InfoRow(stringResource(R.string.gas_runs_out_on), formatDay(status.runsOutOn))
        InfoRow(
            stringResource(R.string.gas_previous),
            pluralStringResource(R.plurals.days, previousDays, previousDays),
        )
    } else {
        SecondaryText(stringResource(R.string.gas_no_forecast))
    }
}

@Composable
private fun InfoRow(label: String, value: String) = Row(verticalAlignment = Alignment.CenterVertically) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.weight(1f),
    )
    Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
}
