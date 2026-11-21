package app.morning.glory.ui.home

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import app.morning.glory.core.extensions.canUseFullScreenIntent
import app.morning.glory.core.extensions.hasNotificationPermission
import app.morning.glory.core.extensions.isIgnoringBatteryOptimizations
import app.morning.glory.core.extensions.openFullScreenIntentSettings
import app.morning.glory.core.extensions.openNotificationSettings
import app.morning.glory.core.extensions.requestIgnoreBatteryOptimizations
import app.morning.glory.core.utils.AppPreferences
import app.morning.glory.shared.components.PermissionStatusRow
import app.morning.glory.shared.components.SettingsChevron
import app.morning.glory.shared.components.SettingsDropdownRow
import app.morning.glory.shared.components.SettingsRow
import app.morning.glory.shared.components.SettingsSection
import app.morning.glory.shared.components.rememberResumedCheck
import app.morning.glory.ui.home.components.sheets.QRCodeManagerSheetBody
import app.morning.glory.ui.home.components.sheets.RingtoneManagerSheetBody

enum class SettingsSheet {
    QRSheet,
    RingtoneSheet,
    NONE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsView(onBack: () -> Unit) {
    val context = LocalContext.current
    // Computed once, so the section does not jump around when the user grants something
    val reliabilityNeedsAttention = remember { context.reliabilityNeedsAttention() }
    var showSettingsSheet by remember { mutableStateOf(SettingsSheet.NONE) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var vibrationMode by remember { mutableStateOf(AppPreferences.vibrationMode) }
    var snoozeLimit by remember { mutableIntStateOf(AppPreferences.maxSnoozeCount) }
    var snoozeDuration by remember { mutableIntStateOf(AppPreferences.snoozeDurationMinutes) }
    var wakeCheckTime by remember { mutableIntStateOf(AppPreferences.wakeCheckAlarmTime) }

    val versionName = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        } catch (e: Exception) {
            "NA"
        }
    }

    if (showSettingsSheet != SettingsSheet.NONE) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = SettingsSheet.NONE },
            sheetState = sheetState,
        ) {
            when (showSettingsSheet) {
                SettingsSheet.QRSheet -> QRCodeManagerSheetBody()
                SettingsSheet.RingtoneSheet -> RingtoneManagerSheetBody()
                else -> {}
            }
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {

            // Reliability is at the top when attention is required..
            // If not, it is placed after the other sections.
            if (reliabilityNeedsAttention) {
                ReliabilitySection()
            }

            SettingsSection("Alarm") {
                row { position ->
                    SettingsRow(
                        title = "Ringtones",
                        subtitle = "Manage your alarm ringtones",
                        icon = Icons.AutoMirrored.Filled.QueueMusic,
                        position = position,
                        onClick = { showSettingsSheet = SettingsSheet.RingtoneSheet },
                        trailing = { SettingsChevron() }
                    )
                }
                row { position ->
                    SettingsDropdownRow(
                        title = "Vibration",
                        subtitle = "Set vibration mode for the alarm",
                        icon = Icons.Default.Vibration,
                        position = position,
                        options = listOf("None", "Light", "Heavy"),
                        selected = vibrationMode,
                        label = { it },
                        onSelect = {
                            vibrationMode = it
                            AppPreferences.vibrationMode = it
                        }
                    )
                }
                row { position ->
                    SettingsRow(
                        title = "QR Code",
                        subtitle = "Manage QR codes for dismissing alarms",
                        icon = Icons.Default.QrCode,
                        position = position,
                        onClick = { showSettingsSheet = SettingsSheet.QRSheet },
                        trailing = { SettingsChevron() }
                    )
                }
            }

            SettingsSection("Snooze & wake check") {
                row { position ->
                    SettingsDropdownRow(
                        title = "Snooze limit",
                        subtitle = "The max allowed number of snoozes",
                        icon = Icons.Default.Snooze,
                        position = position,
                        options = (0..4).toList(),
                        selected = snoozeLimit,
                        label = { if (it == 0) "None" else it.toString() },
                        onSelect = {
                            snoozeLimit = it
                            AppPreferences.maxSnoozeCount = it
                        }
                    )
                }
                row { position ->
                    SettingsDropdownRow(
                        title = "Snooze duration",
                        subtitle = "The duration of each snooze in minutes",
                        icon = Icons.Default.MoreTime,
                        position = position,
                        options = listOf(5, 10, 15, 30),
                        selected = snoozeDuration,
                        label = { "$it min" },
                        onSelect = {
                            snoozeDuration = it
                            AppPreferences.snoozeDurationMinutes = it
                        }
                    )
                }
                row { position ->
                    SettingsDropdownRow(
                        title = "Wake check time",
                        subtitle = "How early the wake check notification should be sent",
                        icon = Icons.Default.Timelapse,
                        position = position,
                        options = listOf(15, 30, 60),
                        selected = wakeCheckTime,
                        label = { "$it min" },
                        onSelect = {
                            wakeCheckTime = it
                            AppPreferences.wakeCheckAlarmTime = it
                        }
                    )
                }
            }

            if (!reliabilityNeedsAttention) {
                ReliabilitySection()
            }

            Spacer(modifier = Modifier.height(32.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .clickable {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            "https://github.com/thisissidam/morning-glory".toUri()
                        )
                        context.startActivity(intent)
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = "GitHub",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (versionName != "NA") {
                    Text(
                        text = "v$versionName",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

/**
 * True while any access the alarm depends on is missing. The notification and full-screen rows
 * only exist on the Android versions that have those permissions.
 */
private fun Context.reliabilityNeedsAttention(): Boolean =
    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission()) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !canUseFullScreenIntent()) ||
            !isIgnoringBatteryOptimizations()

@Composable
private fun ReliabilitySection() {
    val context = LocalContext.current
    val notificationsAllowed by rememberResumedCheck { context.hasNotificationPermission() }
    val fullScreenAllowed by rememberResumedCheck { context.canUseFullScreenIntent() }
    val batteryUnrestricted by rememberResumedCheck { context.isIgnoringBatteryOptimizations() }

    SettingsSection("Reliability") {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            row { position ->
                PermissionStatusRow(
                    title = "Notifications",
                    subtitle = "Needed to wake you and show the dismiss screen",
                    icon = Icons.Default.Notifications,
                    position = position,
                    granted = notificationsAllowed,
                    onRequest = { context.openNotificationSettings() }
                )
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            row { position ->
                PermissionStatusRow(
                    title = "Full-screen alarm",
                    subtitle = "Lets the alarm open over your lock screen",
                    icon = Icons.Default.ScreenLockPortrait,
                    position = position,
                    granted = fullScreenAllowed,
                    onRequest = { context.openFullScreenIntentSettings() }
                )
            }
        }
        row { position ->
            PermissionStatusRow(
                title = "Battery Optimization",
                subtitle = "Recommended for reliable alarm triggering",
                icon = Icons.Default.BatteryAlert,
                position = position,
                granted = batteryUnrestricted,
                grantedLabel = "Unrestricted",
                onRequest = { context.requestIgnoreBatteryOptimizations() }
            )
        }
    }
}
