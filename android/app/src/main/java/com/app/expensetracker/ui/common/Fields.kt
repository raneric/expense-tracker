package com.app.expensetracker.ui.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import com.app.expensetracker.R
import com.app.expensetracker.ui.theme.ForecastOrange
import java.time.LocalDate

@Composable
fun AmountField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
    errorText: String = stringResource(R.string.editor_amount_invalid),
    suffix: String? = stringResource(R.string.currency_suffix),
    /** Called by the keyboard's Done key. Without it, the key goes to the next field. */
    onDone: (() -> Unit)? = null,
    /** Typing then replaces the amount, instead of adding digits to it. */
    selectOnFocus: Boolean = false,
) {
    var typed by remember { mutableStateOf(TextFieldValue(value)) }
    // The amount can also be changed from outside.
    val field = if (typed.text == value) typed else TextFieldValue(value, TextRange(value.length))

    OutlinedTextField(
        value = field,
        onValueChange = {
            typed = it
            if (it.text != value) onValueChange(it.text)
        },
        label = { Text(label) },
        suffix = suffix?.let { { Text(it) } },
        isError = isError,
        supportingText = if (isError) {
            { Text(errorText) }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = onDone?.let { { it() } }),
        modifier = modifier.onFocusChanged {
            if (it.isFocused && selectOnFocus) typed = field.copy(selection = TextRange(0, value.length))
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    isForecast: Boolean = false,
    label: String = stringResource(R.string.editor_date),
    error: String? = null,
) {
    var picking by rememberSaveable { mutableStateOf(false) }

    OutlinedTextField(
        value = formatDay(date),
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        isError = error != null,
        supportingText = when {
            error != null -> { { Text(error) } }
            isForecast -> { { Text(stringResource(R.string.withdrawal_forecast), color = ForecastOrange) } }
            else -> null
        },
        trailingIcon = {
            IconButton(onClick = { picking = true }) {
                Icon(painterResource(R.drawable.ic_calendar), stringResource(R.string.editor_pick_date))
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )

    if (picking) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = date.toPickerMillis())
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        picking = false
                        picker.selectedDateMillis?.let { onDateChange(it.toLocalDate()) }
                    },
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) { DatePicker(picker) }
    }
}
