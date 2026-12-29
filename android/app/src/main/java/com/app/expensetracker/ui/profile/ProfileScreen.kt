package com.app.expensetracker.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.app.expensetracker.R
import com.app.expensetracker.data.DataFailure
import com.app.expensetracker.model.Profile
import com.app.expensetracker.ui.common.Centered
import com.app.expensetracker.ui.common.FailureSnackbar
import com.app.expensetracker.ui.common.HIDDEN_AMOUNT
import com.app.expensetracker.ui.common.LoadFailed
import com.app.expensetracker.ui.common.SecondaryText
import com.app.expensetracker.ui.common.Section
import com.app.expensetracker.ui.common.formatAriary
import com.app.expensetracker.ui.unlock.UnlockDialog
import com.app.expensetracker.ui.unlock.UnlockViewModel
import com.app.expensetracker.ui.unlock.rememberUnlockToggle

@Composable
fun ProfileRoute(
    viewModel: ProfileViewModel = hiltViewModel(),
    unlockViewModel: UnlockViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val writeFailure by viewModel.writeFailure.collectAsStateWithLifecycle()
    val unlock by unlockViewModel.state.collectAsStateWithLifecycle()
    var editingSalary by rememberSaveable { mutableStateOf(false) }

    ProfileScreen(
        state = state,
        isSalaryVisible = unlock.isUnlocked,
        writeFailure = writeFailure,
        onToggleSalary = rememberUnlockToggle(unlockViewModel),
        onEditSalary = { editingSalary = true },
        onRetry = viewModel::retry,
        onWriteFailureShown = viewModel::onWriteFailureShown,
    )

    UnlockDialog(unlock, unlockViewModel.password, unlockViewModel::confirm, unlockViewModel::close)
    if (editingSalary) {
        SalaryDialog(
            shownSalary = state.profile?.salary?.takeIf { unlock.isUnlocked },
            onSave = {
                editingSalary = false
                viewModel.setSalary(it)
            },
            onDismiss = { editingSalary = false },
        )
    }
}

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    isSalaryVisible: Boolean,
    writeFailure: DataFailure?,
    onToggleSalary: () -> Unit,
    onEditSalary: () -> Unit,
    onRetry: () -> Unit,
    onWriteFailureShown: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        when {
            state.failure != null -> LoadFailed(state.failure, onRetry)
            state.profile == null -> Centered { CircularProgressIndicator() }
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Header(state.profile)
                Section(stringResource(R.string.profile_details)) {
                    Detail(stringResource(R.string.profile_first_name), state.profile.firstName)
                    Detail(stringResource(R.string.profile_last_name), state.profile.lastName)
                    Detail(stringResource(R.string.login_email), state.profile.email)
                }
                Section(stringResource(R.string.profile_salary)) {
                    Salary(state.profile, isSalaryVisible, onToggleSalary, onEditSalary)
                }
            }
        }
        FailureSnackbar(writeFailure, onWriteFailureShown, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun Header(profile: Profile) = Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(12.dp),
) {
    var hasPicture by remember(profile.pictureUrl) { mutableStateOf(false) }
    val name = "${profile.firstName} ${profile.lastName}".trim()
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        // Shown when there is no picture, or no connection to load it.
        if (!hasPicture) {
            Text(
                text = initials(profile),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        AsyncImage(
            model = profile.pictureUrl,
            contentDescription = null,
            onSuccess = { hasPicture = true },
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
    if (name.isNotEmpty()) {
        Text(
            text = name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

internal fun initials(profile: Profile): String =
    listOf(profile.firstName, profile.lastName)
        .mapNotNull { it.trim().firstOrNull() }
        .ifEmpty { listOfNotNull(profile.email.firstOrNull()) }
        .joinToString("")
        .uppercase()

@Composable
private fun Detail(label: String, value: String) = Column {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(value.ifBlank { "–" }, style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun Salary(profile: Profile, isVisible: Boolean, onToggle: () -> Unit, onEdit: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = when {
                profile.salary == null -> stringResource(R.string.profile_no_salary)
                isVisible -> formatAriary(profile.salary)
                else -> HIDDEN_AMOUNT
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onEdit) {
            Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.profile_edit_salary))
        }
        if (profile.salary != null) {
            IconButton(onClick = onToggle) {
                Icon(
                    painterResource(if (isVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                    stringResource(if (isVisible) R.string.profile_hide_salary else R.string.profile_show_salary),
                )
            }
        }
    }
    if (profile.isPending) SecondaryText(stringResource(R.string.withdrawal_pending))
}
