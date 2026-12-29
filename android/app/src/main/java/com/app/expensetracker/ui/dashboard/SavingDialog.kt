package com.app.expensetracker.ui.dashboard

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
import com.app.expensetracker.ui.common.parseAmount
import java.time.LocalDate

/** Records how much was really saved in a month. */
@Composable
fun SavingDialog(today: LocalDate, onSave: (Double, LocalDate) -> Unit, onDismiss: () -> Unit) {
    var amount by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(today) }
    val parsed = parseAmount(amount)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.saving_confirm)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AmountField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = stringResource(R.string.editor_amount),
                    isError = amount.isNotEmpty() && parsed == null,
                    modifier = Modifier.fillMaxWidth(),
                )
                DateField(date, onDateChange = { date = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { parsed?.let { onSave(it, date) } }, enabled = parsed != null) {
                Text(stringResource(R.string.editor_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
