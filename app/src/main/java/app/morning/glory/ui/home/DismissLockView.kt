package app.morning.glory.ui.home

import android.Manifest
import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import app.morning.glory.shared.components.animationsEnabled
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

            Spacer(modifier = Modifier.height(8.dp))
            LockTiles(
                // Phones without a step sensor are only offered what they can do.
                options = LockMode.entries.filter { it != LockMode.STEPS || hasSensor },
                selected = mode,
                onSelect = { if (it == LockMode.STEPS) chooseSteps() else chooseMode(it) }
            )
            Spacer(modifier = Modifier.height(28.dp))
            LockDescription(mode)
            Spacer(modifier = Modifier.height(16.dp))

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

                else -> Unit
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FilledTonalIconButton(
                    onClick = { onGoal(StepGoal.nudge(goal, -1)) },
                    enabled = enabled && goal > StepGoal.MIN,
                    modifier = Modifier.size(52.dp)
                ) { Icon(Icons.Default.Remove, contentDescription = "Fewer steps") }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GoalNumber(goal)
                    Text(
                        text = "steps · about ${StepGoal.approximateMetres(goal)} m",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                FilledTonalIconButton(
                    onClick = { onGoal(StepGoal.nudge(goal, 1)) },
                    enabled = enabled && goal < StepGoal.MAX,
                    modifier = Modifier.size(52.dp)
                ) { Icon(Icons.Default.Add, contentDescription = "More steps") }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StepGoal.PRESETS.forEach { preset ->
                    PresetChip(
                        steps = preset,
                        selected = goal == preset,
                        enabled = enabled,
                        onClick = { onGoal(preset) },
                        modifier = Modifier.weight(1f)
                    )
                }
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

/** The goal as a big number that rolls up or down as it changes. */
@Composable
private fun GoalNumber(goal: Int) {
    val animate = animationsEnabled()
    AnimatedContent(
        targetState = goal,
        transitionSpec = {
            if (!animate) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val up = targetState > initialState
                (slideInVertically(tween(180)) { if (up) it / 2 else -it / 2 } + fadeIn(tween(180))) togetherWith
                    (slideOutVertically(tween(180)) { if (up) -it / 2 else it / 2 } + fadeOut(tween(120)))
            }
        },
        label = "goal"
    ) { value ->
        Text(
            text = "$value",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Light,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/** A one-tap goal: filled with the primary colour while it is the current goal. */
@Composable
private fun PresetChip(
    steps: Int,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(if (selected) colors.primary else colors.secondaryContainer, label = "chip")
    val content by animateColorAsState(if (selected) colors.onPrimary else colors.onSecondaryContainer, label = "chipText")
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$steps",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = content
        )
    }
}

private fun LockMode.tileLabel(): String = when (this) {
    LockMode.OFF -> "Tap"
    LockMode.QR -> "Scan"
    LockMode.STEPS -> "Walk"
}

private fun LockMode.tileIcon(): ImageVector = when (this) {
    LockMode.OFF -> Icons.Default.TouchApp
    LockMode.QR -> Icons.Default.QrCode2
    LockMode.STEPS -> Icons.AutoMirrored.Filled.DirectionsWalk
}

/** What the lock is, as a screen reader says it: "Tap to stop", "Scan a code", "Walk steps". */
private fun LockMode.tileDescription(): String = when (this) {
    LockMode.OFF -> "Tap the Stop button"
    LockMode.QR -> "Scan a QR code"
    LockMode.STEPS -> "Walk some steps"
}

/** Three big square tiles, one per lock; the chosen one springs from a rounded square into a circle. */
@Composable
private fun LockTiles(options: List<LockMode>, selected: LockMode, onSelect: (LockMode) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        options.forEach { mode ->
            LockTile(
                mode = mode,
                selected = mode == selected,
                onClick = { onSelect(mode) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LockTile(mode: LockMode, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val animate = animationsEnabled()
    val corner by animateIntAsState(
        targetValue = if (selected) 50 else 26,
        animationSpec = if (animate) spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow) else snap(),
        label = "corner"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.04f else 1f,
        animationSpec = if (animate) spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium) else snap(),
        label = "scale"
    )
    val container by animateColorAsState(if (selected) colors.primary else colors.surfaceContainer, label = "tile")
    val content by animateColorAsState(if (selected) colors.onPrimary else colors.onSurface, label = "tileContent")
    Column(
        modifier = modifier
            .aspectRatio(1f)
            .scale(scale)
            .clip(RoundedCornerShape(corner.coerceIn(0, 50)))
            .background(container)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = mode.tileDescription() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(mode.tileIcon(), contentDescription = null, tint = content, modifier = Modifier.size(34.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = mode.tileLabel(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = content
        )
    }
}

/** What the chosen lock is, left-aligned under the tiles; the text changes with the choice. */
@Composable
private fun LockDescription(mode: LockMode) {
    val animate = animationsEnabled()
    AnimatedContent(
        targetState = mode,
        transitionSpec = {
            if (animate) fadeIn(tween(220, delayMillis = 60)) togetherWith fadeOut(tween(120))
            else EnterTransition.None togetherWith ExitTransition.None
        },
        label = "lockDescription",
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
    ) { shown ->
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(shown.headline, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = shown.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
