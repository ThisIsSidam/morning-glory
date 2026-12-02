package app.morning.glory.ui.home

import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.morning.glory.core.about.WhatsNew
import app.morning.glory.core.extensions.canUseFullScreenIntent
import app.morning.glory.core.extensions.hasNotificationPermission
import app.morning.glory.core.extensions.isIgnoringBatteryOptimizations
import app.morning.glory.core.extensions.openFullScreenIntentSettings
import app.morning.glory.core.extensions.openNotificationSettings
import app.morning.glory.core.extensions.requestIgnoreBatteryOptimizations
import app.morning.glory.core.launchericon.LauncherIconPolicy
import app.morning.glory.core.utils.AppPreferences
import app.morning.glory.shared.components.PermissionStatusRow
import app.morning.glory.shared.components.SettingsChevron
import app.morning.glory.shared.components.SettingsDropdownRow
import app.morning.glory.shared.components.SettingsRow
import app.morning.glory.shared.components.SettingsSection
import app.morning.glory.shared.components.SettingsSwitchRow
import app.morning.glory.shared.components.rememberResumedCheck
import app.morning.glory.ui.home.components.sheets.AboutSheetBody
import app.morning.glory.ui.home.components.sheets.AlarmLogSheetBody
import app.morning.glory.ui.home.components.sheets.RingtoneManagerSheetBody
import app.morning.glory.ui.home.components.sheets.WhatsNewSheetBody

enum class SettingsSheet {
    RingtoneSheet,
    AboutSheet,
    AlarmLogSheet,
    WhatsNewSheet,
    NONE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsView(onBack: () -> Unit, onOpenAlarmScreen: () -> Unit, onOpenDismissLock: () -> Unit) {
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
    var materialYou by remember { mutableStateOf(AppPreferences.materialYouEnabled) }
    // Read when the page opens; the Dismiss lock page is a separate screen, so they cannot change meanwhile.
    val lockMode = remember { AppPreferences.lockMode }
    val stepGoal = remember { AppPreferences.stepGoal }

    if (showSettingsSheet != SettingsSheet.NONE) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = SettingsSheet.NONE },
            sheetState = sheetState,
        ) {
            when (showSettingsSheet) {
                SettingsSheet.RingtoneSheet -> RingtoneManagerSheetBody()
                SettingsSheet.AboutSheet -> AboutSheetBody()
                SettingsSheet.AlarmLogSheet -> AlarmLogSheetBody()
                SettingsSheet.WhatsNewSheet -> WhatsNewSheetBody()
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                ),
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
                ReliabilitySection(onOpenLog = { showSettingsSheet = SettingsSheet.AlarmLogSheet })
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
                        title = "Dismiss lock",
                        subtitle = lockMode.summary(stepGoal),
                        icon = Icons.Default.Lock,
                        position = position,
                        onClick = onOpenDismissLock,
                        trailing = { SettingsChevron() }
                    )
                }
                row { position ->
                    SettingsRow(
                        title = "Alarm screen",
                        subtitle = "Choose the background",
                        icon = Icons.Default.Palette,
                        position = position,
                        onClick = onOpenAlarmScreen,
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
                ReliabilitySection(onOpenLog = { showSettingsSheet = SettingsSheet.AlarmLogSheet })
            }

            // Material colours exist from Android 12; below that there is nothing to choose.
            if (LauncherIconPolicy.materialAvailable(Build.VERSION.SDK_INT)) {
                SettingsSection("Appearance") {
                    row { position ->
                        SettingsSwitchRow(
                            title = "Material You colours",
                            subtitle = "Wallpaper colours for the app and its icon",
                            icon = Icons.Default.ColorLens,
                            position = position,
                            checked = materialYou,
                            onCheckedChange = {
                                materialYou = it
                                AppPreferences.materialYouEnabled = it
                            }
                        )
                    }
                }
            }

            SettingsSection("About") {
                row { position ->
                    SettingsRow(
                        title = "What's new",
                        subtitle = "The key changes in ${WhatsNew.VERSION}",
                        icon = Icons.Default.AutoAwesome,
                        position = position,
                        onClick = { showSettingsSheet = SettingsSheet.WhatsNewSheet },
                        trailing = { SettingsChevron() }
                    )
                }
                row { position ->
                    SettingsRow(
                        title = "About Morning Glory",
                        subtitle = "Version, source code and licenses",
                        icon = Icons.Default.Info,
                        position = position,
                        onClick = { showSettingsSheet = SettingsSheet.AboutSheet },
                        trailing = { SettingsChevron() }
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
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
private fun ReliabilitySection(onOpenLog: () -> Unit) {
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
        row { position ->
            SettingsRow(
                title = "Alarm log",
                subtitle = "What the alarm did and when, to find out why one did not ring",
                icon = Icons.Default.History,
                position = position,
                onClick = onOpenLog,
                trailing = { SettingsChevron() }
            )
        }
    }
}
