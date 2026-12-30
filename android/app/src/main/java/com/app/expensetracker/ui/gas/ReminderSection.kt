package com.app.expensetracker.ui.gas

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.app.expensetracker.R
import com.app.expensetracker.ui.common.SecondaryText
import com.app.expensetracker.ui.common.Section

class ReminderState(
    val isOn: Boolean = false,
    /** Android doesn't let the app show notifications. */
    val isBlocked: Boolean = false,
    val onChange: (Boolean) -> Unit = {},
    val onOpenSettings: () -> Unit = {},
)

/** Asks to allow notifications when the reminder is turned on, and follows changes made in Android's settings. */
@Composable
fun rememberReminderState(isOn: Boolean, onChange: (Boolean) -> Unit): ReminderState {
    val context = LocalContext.current
    var isAllowed by remember { mutableStateOf(context.canNotify()) }
    LifecycleResumeEffect(Unit) {
        isAllowed = context.canNotify()
        onPauseOrDispose {}
    }
    val askPermission = rememberLauncherForActivityResult(RequestPermission()) { isAllowed = context.canNotify() }

    return ReminderState(
        isOn = isOn,
        isBlocked = isOn && !isAllowed,
        onChange = { on ->
            onChange(on)
            if (on && !isAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onOpenSettings = {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        },
    )
}

@Composable
fun ReminderSection(state: ReminderState) = Section(stringResource(R.string.gas_reminder)) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = state.isOn, role = Role.Switch, onValueChange = state.onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.weight(1f)) { SecondaryText(stringResource(R.string.gas_reminder_explanation)) }
        Switch(checked = state.isOn, onCheckedChange = null)
    }
    if (state.isBlocked) {
        SecondaryText(stringResource(R.string.gas_reminder_blocked))
        OutlinedButton(onClick = state.onOpenSettings, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.gas_reminder_settings))
        }
    }
}

private fun Context.canNotify() = NotificationManagerCompat.from(this).areNotificationsEnabled()
