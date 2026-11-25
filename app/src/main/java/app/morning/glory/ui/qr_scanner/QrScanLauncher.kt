package app.morning.glory.ui.qr_scanner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import app.morning.glory.R
import app.morning.glory.core.extensions.appDetailsSettingsIntent
import app.morning.glory.core.extensions.findActivity
import app.morning.glory.core.extensions.toast
import app.morning.glory.core.onboarding.PermissionOutcome
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

private const val CAMERA = Manifest.permission.CAMERA

/**
 * Returns the click handler that scans a code. The camera permission is asked for here, before the
 * scanner opens, so the scanner never opens to a "permission not allowed" state and closes.
 *
 * A denial keeps the user where they were: a toast, or, once Android will no longer show its own
 * dialog, a dialog that leads to the app's settings page. [onScanned] gets the scanned text; a
 * cancelled scan gives nothing.
 */
@Composable
fun rememberQrScanLauncher(onScanned: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val currentOnScanned by rememberUpdatedState(onScanned)
    var showSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var rationaleBeforeRequest by rememberSaveable { mutableStateOf(false) }
    // A second permission request before the first dialog is up comes straight back as a denial,
    // which would show the Settings dialog and swallow the real answer, so taps wait for the result.
    var requestInFlight by rememberSaveable { mutableStateOf(false) }

    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        requestInFlight = false
        result.contents?.let(currentOnScanned)
    }

    fun launchScanner() {
        requestInFlight = true
        scanLauncher.launch(scanOptions())
    }

    fun rationaleNow(): Boolean? =
        context.findActivity()?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, CAMERA) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        requestInFlight = false
        when {
            granted -> launchScanner()
            // Same reading as onboarding: no dialog could be shown, so only Settings can allow it.
            PermissionOutcome.needsSettings(granted, rationaleBeforeRequest, rationaleNow() ?: true) ->
                showSettingsDialog = true
            else -> context.toast(context.getString(R.string.camera_permission_denied_toast))
        }
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text(stringResource(R.string.camera_permission_dialog_title)) },
            text = { Text(stringResource(R.string.camera_permission_dialog_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showSettingsDialog = false
                    context.startActivity(context.appDetailsSettingsIntent())
                }) { Text(stringResource(R.string.camera_permission_open_settings)) }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text(stringResource(R.string.camera_permission_not_now))
                }
            }
        )
    }

    return fun() {
        if (requestInFlight) return
        if (ContextCompat.checkSelfPermission(context, CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchScanner()
        } else {
            requestInFlight = true
            rationaleBeforeRequest = rationaleNow() ?: false
            permissionLauncher.launch(CAMERA)
        }
    }
}

private fun scanOptions(): ScanOptions = ScanOptions().apply {
    setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES)
    setCaptureActivity(ScannerActivity::class.java)
    setBeepEnabled(false)
}
