package com.app.expensetracker.ui.scan

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.app.expensetracker.R
import com.app.expensetracker.ui.common.SecondaryText

/** Asks for the camera the first time. Not shown on a device without one. */
@Composable
fun ScanButton(hasScanned: Boolean, onScan: () -> Unit) {
    val context = LocalContext.current
    if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) return

    var isRefused by remember { mutableStateOf(false) }
    val askPermission = rememberLauncherForActivityResult(RequestPermission()) { isAllowed ->
        isRefused = !isAllowed
        if (isAllowed) onScan()
    }
    OutlinedButton(
        onClick = { if (context.canUseCamera()) onScan() else askPermission.launch(Manifest.permission.CAMERA) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(painterResource(R.drawable.ic_camera), contentDescription = null, Modifier.padding(end = 8.dp))
        Text(stringResource(if (hasScanned) R.string.grocery_scan_again else R.string.grocery_scan))
    }
    if (isRefused) SecondaryText(stringResource(R.string.scan_refused))
}

private fun Context.canUseCamera() =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
