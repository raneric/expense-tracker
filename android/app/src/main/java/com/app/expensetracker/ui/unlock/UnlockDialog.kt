package com.app.expensetracker.ui.unlock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.app.expensetracker.R
import com.app.expensetracker.ui.common.authFailureText

@Composable
fun UnlockDialog(
    state: UnlockUiState,
    password: TextFieldState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (!state.isAsking) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.unlock_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.unlock_explanation))
                OutlinedSecureTextField(
                    state = password,
                    label = { Text(stringResource(R.string.login_password)) },
                    isError = state.failure != null,
                    supportingText = state.failure?.let { { Text(authFailureText(it.failure, it.code)) } },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    onKeyboardAction = { onConfirm() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentType = ContentType.Password },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = password.text.isNotEmpty() && !state.isChecking) {
                Text(stringResource(R.string.unlock_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
