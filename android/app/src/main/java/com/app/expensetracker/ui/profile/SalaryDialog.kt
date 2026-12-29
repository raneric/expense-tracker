package com.app.expensetracker.ui.profile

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
import com.app.expensetracker.R
import com.app.expensetracker.ui.common.AmountField
import com.app.expensetracker.ui.common.amountToInput
import com.app.expensetracker.ui.common.parseAmount

/** @param shownSalary the salary to start from, or null to start empty when it's hidden. */
@Composable
fun SalaryDialog(shownSalary: Double?, onSave: (Double) -> Unit, onDismiss: () -> Unit) {
    var amount by rememberSaveable { mutableStateOf(shownSalary?.let(::amountToInput).orEmpty()) }
    val parsed = parseAmount(amount)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_edit_salary)) },
        text = {
            AmountField(
                value = amount,
                onValueChange = { amount = it },
                label = stringResource(R.string.profile_new_salary),
                isError = amount.isNotEmpty() && parsed == null,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { parsed?.let(onSave) }, enabled = parsed != null) {
                Text(stringResource(R.string.editor_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
