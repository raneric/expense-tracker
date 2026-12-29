package com.app.expensetracker.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.expensetracker.R
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.model.DashboardMetrics
import com.app.expensetracker.model.Period
import com.app.expensetracker.ui.common.Centered
import com.app.expensetracker.ui.common.FailureSnackbar
import com.app.expensetracker.ui.common.LoadFailed
import com.app.expensetracker.ui.common.PeriodChips
import com.app.expensetracker.ui.common.formatAriary
import com.app.expensetracker.ui.common.formatTrend
import com.app.expensetracker.ui.theme.TrendGreen
import com.app.expensetracker.ui.unlock.UnlockDialog
import com.app.expensetracker.ui.unlock.UnlockUiState
import com.app.expensetracker.ui.unlock.UnlockViewModel
import java.time.LocalDate

@Composable
fun DashboardRoute(
    viewModel: DashboardViewModel = hiltViewModel(),
    unlockViewModel: UnlockViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val writeFailure by viewModel.writeFailure.collectAsStateWithLifecycle()
    val unlock by unlockViewModel.state.collectAsStateWithLifecycle()
    var addingSaving by rememberSaveable { mutableStateOf(false) }

    DashboardScreen(
        state = state,
        isBalanceVisible = unlock.isUnlocked,
        writeFailure = writeFailure,
        onPeriodChange = viewModel::onPeriodChange,
        onToggleBalance = unlockViewModel::toggle,
        onAddSaving = { addingSaving = true },
        onRetry = viewModel::retry,
        onWriteFailureShown = viewModel::onWriteFailureShown,
    )

    UnlockDialog(unlock, unlockViewModel.password, unlockViewModel::confirm, unlockViewModel::close)
    if (addingSaving) {
        SavingDialog(
            today = viewModel.today,
            onSave = { amount, date ->
                addingSaving = false
                viewModel.addSaving(amount, date)
            },
            onDismiss = { addingSaving = false },
        )
    }
}

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    isBalanceVisible: Boolean,
    writeFailure: DataFailure?,
    onPeriodChange: (Period) -> Unit,
    onToggleBalance: () -> Unit,
    onAddSaving: () -> Unit,
    onRetry: () -> Unit,
    onWriteFailureShown: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            PeriodChips(state.period, onPeriodChange, Modifier.padding(vertical = 8.dp))
            when {
                state.failure != null -> LoadFailed(state.failure, onRetry)
                state.metrics == null -> Centered { CircularProgressIndicator() }
                else -> Metrics(state.metrics, isBalanceVisible, onToggleBalance, onAddSaving)
            }
        }
        FailureSnackbar(writeFailure, onWriteFailureShown, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun Metrics(
    metrics: DashboardMetrics,
    isBalanceVisible: Boolean,
    onToggleBalance: () -> Unit,
    onAddSaving: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BalanceCard(metrics, isBalanceVisible, onToggleBalance)
        FigureRow {
            Figure(
                label = stringResource(R.string.dashboard_previous_saving),
                amount = metrics.previousSaving,
                comparedTo = metrics.savingBeforePrevious,
                modifier = it,
            )
            Figure(
                label = stringResource(R.string.dashboard_forecast_saving),
                amount = metrics.forecastSaving,
                comparedTo = metrics.previousSaving,
                modifier = it,
            )
        }
        FigureRow {
            Figure(stringResource(R.string.dashboard_spent), metrics.spent, modifier = it)
            Figure(stringResource(R.string.dashboard_with_forecast), metrics.spentWithForecast, modifier = it)
        }
        Section(stringResource(R.string.dashboard_weekly)) {
            if (metrics.weeks.isEmpty()) {
                EmptyText(stringResource(R.string.withdrawals_empty))
            } else {
                WeeklySpendingChart(metrics.weeks)
            }
        }
        Section(stringResource(R.string.dashboard_savings)) {
            if (metrics.savings.isEmpty()) {
                EmptyText(stringResource(R.string.dashboard_savings_empty))
            } else {
                SavingsChart(metrics.savings)
            }
            if (metrics.savings.any { it.isPending }) {
                EmptyText(stringResource(R.string.withdrawal_pending))
            }
            OutlinedButton(onClick = onAddSaving, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.saving_validate))
            }
        }
        Section(stringResource(R.string.dashboard_reasons)) {
            if (metrics.topReasons.isEmpty()) {
                EmptyText(stringResource(R.string.dashboard_reasons_empty))
            } else {
                TopReasonsChart(metrics.topReasons)
            }
        }
    }
}

@Composable
private fun BalanceCard(metrics: DashboardMetrics, isVisible: Boolean, onToggle: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.dashboard_balance), style = MaterialTheme.typography.labelLarge)
                Text(
                    text = if (isVisible) formatAriary(metrics.balance) else HIDDEN_AMOUNT,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (!metrics.hasSalary) {
                    Text(stringResource(R.string.dashboard_no_salary), style = MaterialTheme.typography.bodySmall)
                }
            }
            IconButton(onClick = onToggle) {
                Icon(
                    painterResource(if (isVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                    stringResource(if (isVisible) R.string.unlock_hide else R.string.unlock_show),
                )
            }
        }
    }
}

/** Two cards side by side, equally wide and tall. */
@Composable
private fun FigureRow(content: @Composable (Modifier) -> Unit) = Row(
    modifier = Modifier.height(IntrinsicSize.Min),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
) { content(Modifier.weight(1f).fillMaxHeight()) }

/** @param comparedTo adds the change from this amount to [amount], in percent. */
@Composable
private fun Figure(label: String, amount: Double, modifier: Modifier = Modifier, comparedTo: Double? = null) {
    OutlinedCard(
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatAriary(amount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (comparedTo != null) Trend(comparedTo, amount)
        }
    }
}

@Composable
private fun Trend(previous: Double, current: Double) {
    val isUp = previous < current
    val color = if (isUp) TrendGreen else MaterialTheme.colorScheme.error
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
            painter = painterResource(if (isUp) R.drawable.ic_trending_up else R.drawable.ic_trending_down),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp),
        )
        Text(formatTrend(previous, current), style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) = OutlinedCard(
    colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    modifier = Modifier.fillMaxWidth(),
) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun EmptyText(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

private const val HIDDEN_AMOUNT = "•••••• Ar"
