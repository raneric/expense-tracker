package com.app.expensetracker.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.expensetracker.R
import com.app.expensetracker.ui.common.formatDay
import com.app.expensetracker.ui.common.text
import com.app.expensetracker.ui.common.toLocalDate
import com.app.expensetracker.ui.common.toPickerMillis
import com.app.expensetracker.ui.theme.ForecastOrange
import java.time.LocalDate

@Composable
fun EditorRoute(
    withdrawalId: String?,
    onClose: () -> Unit,
    viewModel: EditorViewModel = hiltViewModel<EditorViewModel, EditorViewModel.Factory> {
        it.create(withdrawalId)
    },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onClose()
    }

    EditorScreen(
        state = state,
        actions = EditorActions(
            onReasonTyped = viewModel::onReasonTyped,
            onAddReason = viewModel::addReason,
            onRemoveReason = viewModel::removeReason,
            onAmountChange = viewModel::onAmountChange,
            onDateChange = viewModel::onDateChange,
            onLocationChange = viewModel::onLocationChange,
            onCommentsChange = viewModel::onCommentsChange,
            onAddDetail = viewModel::addDetail,
            onDetailChange = viewModel::onDetailChange,
            onRemoveDetail = viewModel::removeDetail,
            onSave = viewModel::save,
            onClose = onClose,
        ),
    )
}

data class EditorActions(
    val onReasonTyped: (String) -> Unit = {},
    val onAddReason: (String) -> Unit = {},
    val onRemoveReason: (String) -> Unit = {},
    val onAmountChange: (String) -> Unit = {},
    val onDateChange: (LocalDate) -> Unit = {},
    val onLocationChange: (String) -> Unit = {},
    val onCommentsChange: (String) -> Unit = {},
    val onAddDetail: () -> Unit = {},
    val onDetailChange: (DetailInput) -> Unit = {},
    val onRemoveDetail: (Int) -> Unit = {},
    val onSave: () -> Unit = {},
    val onClose: () -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(state: EditorUiState, actions: EditorActions) {
    var askingToDiscard by rememberSaveable { mutableStateOf(false) }
    val close = { if (state.hasChanges) askingToDiscard = true else actions.onClose() }

    BackHandler(enabled = state.hasChanges && !state.isSaved) { askingToDiscard = true }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (state.isNew) R.string.withdrawal_add else R.string.withdrawal_edit))
                },
                navigationIcon = {
                    IconButton(onClick = close) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.editor_close))
                    }
                },
                actions = {
                    TextButton(
                        onClick = actions.onSave,
                        enabled = !state.isLoading && state.loadFailure == null && !state.isSaved,
                    ) { Text(stringResource(R.string.editor_save)) }
                },
            )
        },
    ) { padding ->
        val content = Modifier
            .padding(padding)
            .consumeWindowInsets(padding)
            .imePadding()
            .fillMaxSize()
        when {
            state.isLoading -> Box(content, Alignment.Center) { CircularProgressIndicator() }
            state.loadFailure != null -> Box(content, Alignment.Center) {
                Text(stringResource(state.loadFailure.text))
            }
            else -> Form(state, actions, content)
        }
    }

    if (askingToDiscard) {
        AlertDialog(
            onDismissRequest = { askingToDiscard = false },
            text = { Text(stringResource(R.string.editor_discard_question)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        askingToDiscard = false
                        actions.onClose()
                    },
                ) { Text(stringResource(R.string.editor_discard)) }
            },
            dismissButton = {
                TextButton(onClick = { askingToDiscard = false }) {
                    Text(stringResource(R.string.editor_keep_editing))
                }
            },
        )
    }
}

@Composable
private fun Form(state: EditorUiState, actions: EditorActions, modifier: Modifier) {
    val form = state.form
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ReasonsField(state, actions)
        AmountField(
            value = form.amount,
            onValueChange = actions.onAmountChange,
            label = stringResource(R.string.editor_amount),
            isError = state.showErrors && state.amountInvalid,
            modifier = Modifier.fillMaxWidth(),
        )
        DateField(form.date, form.isForecast, actions.onDateChange)
        OutlinedTextField(
            value = form.location,
            onValueChange = actions.onLocationChange,
            label = { Text(stringResource(R.string.editor_location)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.comments,
            onValueChange = actions.onCommentsChange,
            label = { Text(stringResource(R.string.editor_comments)) },
            minLines = 3,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )
        Details(state, actions)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReasonsField(state: EditorUiState, actions: EditorActions) {
    val form = state.form
    val isError = state.showErrors && state.reasonsMissing
    Column {
        if (form.reasons.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                form.reasons.forEach { reason ->
                    InputChip(
                        selected = true,
                        onClick = { actions.onRemoveReason(reason) },
                        label = { Text(reason) },
                        trailingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.editor_remove_reason, reason),
                                modifier = Modifier.size(InputChipDefaults.IconSize),
                            )
                        },
                    )
                }
            }
        }
        OutlinedTextField(
            value = form.typedReason,
            onValueChange = actions.onReasonTyped,
            label = { Text(stringResource(R.string.editor_reasons)) },
            isError = isError,
            supportingText = {
                Text(
                    stringResource(
                        if (isError) R.string.editor_reasons_required else R.string.editor_reasons_hint,
                    ),
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = {
                // With nothing typed, Done just closes the keyboard.
                if (form.typedReason.isBlank()) defaultKeyboardAction(ImeAction.Done) else actions.onAddReason(form.typedReason)
            }),
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.suggestions.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.suggestions.forEach { reason ->
                    SuggestionChip(onClick = { actions.onAddReason(reason) }, label = { Text(reason) })
                }
            }
        }
    }
}

@Composable
private fun AmountField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        suffix = { Text(stringResource(R.string.currency_suffix)) },
        isError = isError,
        supportingText = if (isError) {
            { Text(stringResource(R.string.editor_amount_invalid)) }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(date: LocalDate, isForecast: Boolean, onDateChange: (LocalDate) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }

    OutlinedTextField(
        value = formatDay(date),
        onValueChange = {},
        readOnly = true,
        label = { Text(stringResource(R.string.editor_date)) },
        supportingText = if (isForecast) {
            { Text(stringResource(R.string.withdrawal_forecast), color = ForecastOrange) }
        } else {
            null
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

@Composable
private fun Details(state: EditorUiState, actions: EditorActions) {
    Text(stringResource(R.string.editor_details), style = MaterialTheme.typography.titleMedium)
    if (state.form.details.isEmpty()) {
        Text(
            text = stringResource(R.string.editor_details_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    state.form.details.forEach { detail ->
        key(detail.key) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = detail.reason,
                    onValueChange = { actions.onDetailChange(detail.copy(reason = it)) },
                    label = { Text(stringResource(R.string.editor_detail_reason)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.weight(1f),
                )
                AmountField(
                    value = detail.price,
                    onValueChange = { actions.onDetailChange(detail.copy(price = it)) },
                    label = stringResource(R.string.editor_detail_price),
                    isError = state.showErrors && detail.hasInvalidPrice,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { actions.onRemoveDetail(detail.key) },
                    modifier = Modifier.padding(top = 12.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.editor_remove_detail))
                }
            }
        }
    }
    OutlinedButton(onClick = actions.onAddDetail, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.editor_add_detail))
    }
}
