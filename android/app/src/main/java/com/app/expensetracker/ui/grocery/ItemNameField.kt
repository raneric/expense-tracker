package com.app.expensetracker.ui.grocery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

/** An item name, with known names suggested while typing. */
@Composable
fun ItemNameField(
    name: String,
    onNameChange: (String) -> Unit,
    label: String,
    suggestions: List<String>,
    onPick: (String) -> Unit,
    imeAction: ImeAction,
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {},
) = Column {
    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(onDone = {
            // With nothing typed, Done just closes the keyboard.
            if (name.isBlank()) defaultKeyboardAction(ImeAction.Done) else onDone()
        }),
        modifier = modifier.fillMaxWidth(),
    )
    if (suggestions.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            suggestions.forEach { SuggestionChip(onClick = { onPick(it) }, label = { Text(it) }) }
        }
    }
}

/** Only once something is typed, so that the list isn't pushed down for nothing. */
internal fun suggestionsFor(typed: String, reasons: List<String>): List<String> {
    val text = typed.trim()
    if (text.isEmpty()) return emptyList()
    return reasons.filter { it != text && it.contains(text, ignoreCase = true) }.take(5)
}
