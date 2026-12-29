package com.app.expensetracker.ui.gas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.app.expensetracker.R
import com.app.expensetracker.model.GasStatus
import com.app.expensetracker.ui.common.formatDay
import com.app.expensetracker.ui.common.formatMonth
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** One month at a time, with the days a bottle was started and the day the current one should run out. */
@Composable
fun GasCalendar(status: GasStatus, today: LocalDate) {
    var month by rememberSaveable { mutableStateOf(YearMonth.from(today)) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { month = month.minusMonths(1) }) {
                Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.gas_previous_month))
            }
            Text(
                text = formatMonth(month.atDay(1)),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { month = month.plusMonths(1) }) {
                Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.gas_next_month))
            }
        }
        // Decoration for a screen reader: every day below reads its full date.
        Row(Modifier.clearAndSetSemantics {}) {
            DayOfWeek.entries.forEach { day ->
                Text(
                    text = day.getDisplayName(TextStyle.NARROW, Locale.ENGLISH),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        weeksOf(month).forEach { week ->
            Row {
                week.forEach { day ->
                    Box(Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) {
                        if (day != null) {
                            Day(
                                day = day,
                                isToday = day == today,
                                isStart = day in status.startDays,
                                isRunOut = day == status.runsOutOn,
                            )
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        ) {
            LegendItem(
                label = stringResource(R.string.gas_calendar_start),
                mark = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape),
            )
            LegendItem(
                label = stringResource(R.string.gas_calendar_run_out),
                mark = Modifier.border(2.dp, MaterialTheme.colorScheme.error, CircleShape),
            )
        }
    }
}

@Composable
private fun Day(day: LocalDate, isToday: Boolean, isStart: Boolean, isRunOut: Boolean) {
    val description = listOfNotNull(
        formatDay(day),
        stringResource(R.string.gas_calendar_today).takeIf { isToday },
        stringResource(R.string.gas_calendar_start).takeIf { isStart },
        stringResource(R.string.gas_calendar_run_out).takeIf { isRunOut },
    ).joinToString()
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .size(36.dp)
            .then(if (isStart) Modifier.background(colors.primary, CircleShape) else Modifier)
            .then(if (isRunOut) Modifier.border(2.dp, colors.error, CircleShape) else Modifier)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = day.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday) FontWeight.Bold else null,
            color = when {
                isStart -> colors.onPrimary
                isToday -> colors.primary
                else -> colors.onSurface
            },
        )
    }
}

@Composable
private fun LegendItem(label: String, mark: Modifier) = Row(
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Box(Modifier.size(12.dp).then(mark))
    Text(label, style = MaterialTheme.typography.bodySmall)
}

/** The month's days in weeks from Monday to Sunday, with null for the days of other months. */
internal fun weeksOf(month: YearMonth): List<List<LocalDate?>> {
    val blanks = month.atDay(1).dayOfWeek.value - 1
    val days = List(blanks) { null } + (1..month.lengthOfMonth()).map(month::atDay)
    return days.chunked(7) { week -> week + List(7 - week.size) { null } }
}
