package app.morning.glory.ui.home

import android.Manifest
import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.morning.glory.core.extensions.appDetailsSettingsIntent
import app.morning.glory.core.lock.LockMode
import app.morning.glory.core.lock.StepGoal
import app.morning.glory.core.lock.StepSensors
import app.morning.glory.core.utils.AppPreferences
import app.morning.glory.shared.components.rememberResumedCheck
import app.morning.glory.ui.home.components.QRCodeManager
import app.morning.glory.ui.home.components.sheets.MeasureStepsSheetBody
import kotlin.math.roundToInt

/** The system stops showing the permission dialog after it was refused twice. */
private const val DENIALS_BEFORE_SETTINGS = 2

/**
 * Settings → Dismiss lock: what a sleep alarm asks for before it stops. One lock at a time: nothing
 * (the Stop button), a QR code to scan, or a number of steps to walk. Every choice is saved straight away.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DismissLockView(onBack: () -> Unit) {
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val hasSensor = remember { StepSensors.hasSensor(context) }
    val permissionGranted by rememberResumedCheck { StepSensors.permissionGranted(context) }

    var mode by remember { mutableStateOf(AppPreferences.lockMode) }
    var goal by remember { mutableIntStateOf(AppPreferences.stepGoal) }
    // Steps were asked for but the permission is not there yet: the Steps settings show, greyed.
    var wantsSteps by rememberSaveable { mutableStateOf(false) }
    var denials by rememberSaveable { mutableIntStateOf(0) }
    var walked by rememberSaveable { mutableStateOf<Int?>(null) }
    var measuring by rememberSaveable { mutableStateOf(false) }

    fun chooseMode(new: LockMode) {
        mode = new
        AppPreferences.lockMode = new
        wantsSteps = false
    }

    fun setGoal(steps: Int) {
        goal = StepGoal.coerce(steps)
        AppPreferences.stepGoal = goal
        walked = null
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) chooseMode(LockMode.STEPS) else denials += 1
    }

    @SuppressLint("InlinedApi") // Only asked for when it is missing, which is only possible from Android 10.
    fun requestPermission() {
        if (denials >= DENIALS_BEFORE_SETTINGS) {
            context.startActivity(context.appDetailsSettingsIntent())
        } else {
            permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        }
    }

    fun chooseSteps() {
        if (permissionGranted) {
            chooseMode(LockMode.STEPS)
        } else {
            wantsSteps = true
            requestPermission()
        }
    }

    // Allowing the permission in the system settings and coming back completes the choice.
    LaunchedEffect(permissionGranted) {
        if (permissionGranted && wantsSteps) chooseMode(LockMode.STEPS)
    }

    val showSteps = hasSensor && (mode == LockMode.STEPS || wantsSteps)

    if (measuring) {
        ModalBottomSheet(
            onDismissRequest = { measuring = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            MeasureStepsSheetBody(
                onUse = { steps ->
                    setGoal(StepGoal.fromMeasured(steps))
                    walked = steps
                    measuring = false
                },
                onCancel = { measuring = false }
            )
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Dismiss lock") },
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
            if (showSteps && !permissionGranted) {
                Spacer(modifier = Modifier.height(8.dp))
                PermissionBanner(onAllow = ::requestPermission)
            }

            SectionTitle("Lock")
            Tile {
                ChoiceRow(
                    // Phones without a step sensor are only offered what they can do.
                    options = LockMode.entries.filter { it != LockMode.STEPS || hasSensor },
                    selected = mode,
                    label = { it.label },
                    onSelect = { if (it == LockMode.STEPS) chooseSteps() else chooseMode(it) }
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            when {
                mode == LockMode.QR -> QRCodeManager()

                showSteps -> StepsSettings(
                    goal = goal,
                    enabled = permissionGranted,
                    permissionGranted = permissionGranted,
                    measuredSummary = walked?.let { StepGoal.measuredSummary(it) },
                    onGoal = ::setGoal,
                    onMeasure = { measuring = true }
                )

                else -> Text(
                    text = "Your sleep alarm is stopped with the normal Stop button.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun PermissionBanner(onAllow: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.errorContainer)
            .padding(16.dp)
    ) {
        Text(
            text = "Steps need the Physical activity permission to count. Until it is allowed, your alarm stops normally.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onErrorContainer
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onAllow,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.onErrorContainer,
                contentColor = colors.errorContainer
            ),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Allow") }
    }
}

/** The goal, "Measure the steps" and the permission. Greyed and untouchable while [enabled] is false. */
@Composable
private fun StepsSettings(
    goal: Int,
    enabled: Boolean,
    permissionGranted: Boolean,
    measuredSummary: String?,
    onGoal: (Int) -> Unit,
    onMeasure: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.alpha(if (enabled) 1f else 0.38f)) {
        Tile {
            Text("Steps to walk", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FilledTonalIconButton(
                    onClick = { onGoal(goal - 1) },
                    enabled = enabled && goal > StepGoal.MIN
                ) { Icon(Icons.Default.Remove, contentDescription = "Fewer steps") }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$goal",
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.primary
                    )
                    Text(
                        text = "about ${StepGoal.approximateMetres(goal)} m",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                FilledTonalIconButton(
                    onClick = { onGoal(goal + 1) },
                    enabled = enabled && goal < StepGoal.MAX
                ) { Icon(Icons.Default.Add, contentDescription = "More steps") }
            }
            Slider(
                value = goal.toFloat(),
                onValueChange = { onGoal(it.roundToInt()) },
                valueRange = StepGoal.MIN.toFloat()..StepGoal.MAX.toFloat(),
                enabled = enabled
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${StepGoal.MIN}", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Text("${StepGoal.MAX}", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Tile {
            if (measuredSummary != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(measuredSummary, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Measure the steps", style = MaterialTheme.typography.titleMedium)
                    if (measuredSummary == null) {
                        Text(
                            text = "Walk it once and the phone counts for you.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                FilledTonalButton(onClick = onMeasure, enabled = enabled) {
                    Text(if (measuredSummary == null) "Measure" else "Measure again")
                }
            }
        }

        if (permissionGranted) {
            Spacer(modifier = Modifier.height(12.dp))
            Tile {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Physical activity",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Allowed",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.primary,
                        textAlign = TextAlign.End
                    )
                }
            }
        }
    }
}
