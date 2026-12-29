package com.app.expensetracker.ui.gas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.app.expensetracker.R
import com.app.expensetracker.ui.common.AmountField
import com.app.expensetracker.ui.common.DateField
import com.app.expensetracker.ui.common.formatDay
import com.app.expensetracker.ui.common.parseAmount
import java.time.LocalDate

/**
 * Logs a new bottle, which also ends the one in use.
 * @param currentStart when the bottle in use was started, if there is one.
 */
@Composable
fun BottleDialog(
    today: LocalDate,
    currentStart: LocalDate?,
    onSave: (Double, LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    var price by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(today) }
    val parsed = parseAmount(price)
    val dateError = when {
        date > today -> stringResource(R.string.gas_date_future)
        currentStart != null && date < currentStart ->
            stringResource(R.string.gas_date_too_early, formatDay(currentStart))
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.gas_log)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (currentStart != null) Text(stringResource(R.string.gas_log_explanation))
                DateField(
                    date = date,
                    onDateChange = { date = it },
                    label = stringResource(R.string.gas_started_on),
                    error = dateError,
                )
                AmountField(
                    value = price,
                    onValueChange = { price = it },
                    label = stringResource(R.string.gas_price),
                    isError = price.isNotEmpty() && parsed == null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { parsed?.let { onSave(it, date) } },
                enabled = parsed != null && dateError == null,
            ) { Text(stringResource(R.string.editor_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
