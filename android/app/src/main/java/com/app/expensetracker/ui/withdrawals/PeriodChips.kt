package com.app.expensetracker.ui.withdrawals

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.app.expensetracker.R
import com.app.expensetracker.model.Period
import com.app.expensetracker.ui.common.formatShortDay
import com.app.expensetracker.ui.common.toLocalDate
import com.app.expensetracker.ui.common.toPickerMillis

@Composable
fun PeriodChips(period: Period, onPeriodChange: (Period) -> Unit, modifier: Modifier = Modifier) {
    var pickingDates by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Period.Preset.entries.forEach { preset ->
            FilterChip(
                selected = period == preset,
                onClick = { onPeriodChange(preset) },
                label = { Text(stringResource(preset.label)) },
            )
        }
        val custom = period as? Period.Custom
        FilterChip(
            selected = custom != null,
            onClick = { pickingDates = true },
            label = {
                Text(
                    if (custom == null) {
                        stringResource(R.string.period_custom)
                    } else {
                        stringResource(
                            R.string.period_custom_range,
                            formatShortDay(custom.start),
                            formatShortDay(custom.end),
                        )
                    },
                )
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_calendar),
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            },
        )
    }

    if (pickingDates) {
        CustomPeriodDialog(
            initial = period as? Period.Custom,
            onConfirm = {
                pickingDates = false
                onPeriodChange(it)
            },
            onDismiss = { pickingDates = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomPeriodDialog(
    initial: Period.Custom?,
    onConfirm: (Period.Custom) -> Unit,
    onDismiss: () -> Unit,
) {
    val picker = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initial?.start?.toPickerMillis(),
        initialSelectedEndDateMillis = initial?.end?.toPickerMillis(),
    )
    val start = picker.selectedStartDateMillis?.toLocalDate()
    val end = picker.selectedEndDateMillis?.toLocalDate()

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = start != null,
                // A single tapped day means just that day.
                onClick = { start?.let { onConfirm(Period.Custom(it, end ?: it)) } },
            ) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    ) {
        DateRangePicker(state = picker, showModeToggle = false, modifier = Modifier.weight(1f))
    }
}

private val Period.Preset.label: Int
    get() = when (this) {
        Period.Preset.CurrentMonth -> R.string.period_current_month
        Period.Preset.PreviousMonth -> R.string.period_previous_month
        Period.Preset.CurrentWeek -> R.string.period_current_week
        Period.Preset.PreviousWeek -> R.string.period_previous_week
    }
