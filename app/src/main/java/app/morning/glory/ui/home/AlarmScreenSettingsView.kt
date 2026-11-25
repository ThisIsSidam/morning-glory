package app.morning.glory.ui.home

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.morning.glory.core.alarmscreen.AlarmBackground
import app.morning.glory.core.alarmscreen.AlarmImageStore
import app.morning.glory.core.alarmscreen.AlarmScreenStyle
import app.morning.glory.core.alarmscreen.ClockStyle
import app.morning.glory.core.alarmscreen.ControlsStyle
import app.morning.glory.core.alarmscreen.GradientPreset
import app.morning.glory.core.alarmscreen.PatternPreset
import app.morning.glory.core.extensions.toast
import app.morning.glory.core.utils.AlarmType
import app.morning.glory.core.utils.AppPreferences
import app.morning.glory.shared.components.animationsEnabled
import app.morning.glory.ui.alarm.AlarmActivity
import app.morning.glory.ui.alarm.AlarmBackdrop
import app.morning.glory.ui.alarm.AlarmScreen
import app.morning.glory.ui.theme.MorningGloryTheme
import kotlinx.coroutines.launch

/** The three groups of backgrounds, shown as one segmented choice. */
private enum class BackgroundKind(val label: String) {
    GRADIENT("Gradient"),
    PATTERN("Pattern"),
    IMAGE("Image")
}

private fun AlarmBackground.kind(): BackgroundKind = when (this) {
    is AlarmBackground.Gradient -> BackgroundKind.GRADIENT
    is AlarmBackground.Pattern -> BackgroundKind.PATTERN
    AlarmBackground.Image -> BackgroundKind.IMAGE
}

private val ScreenWidth = 411.dp
private val ScreenHeight = 891.dp

/**
 * Settings → Alarm screen. A live preview of the real alarm screen on top, then the choices. Every
 * change is saved straight away and shows in the preview; "Preview full screen" opens the actual
 * alarm screen silently.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmScreenSettingsView(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var style by remember {
        val saved = AppPreferences.alarmScreenStyle
        // A saved "image" whose file is gone shows the theme gradient, so show it as chosen too.
        val usable = if (saved.background == AlarmBackground.Image && !AlarmImageStore.exists(context)) {
            saved.copy(background = AlarmBackground.DEFAULT)
        } else {
            saved
        }
        mutableStateOf(usable)
    }
    var imageStamp by remember { mutableLongStateOf(0L) }
    var hasImage by remember { mutableStateOf(AlarmImageStore.exists(context)) }
    var lastGradient by remember {
        mutableStateOf((style.background as? AlarmBackground.Gradient)?.preset ?: GradientPreset.THEME)
    }
    var lastPattern by remember {
        mutableStateOf((style.background as? AlarmBackground.Pattern) ?: AlarmBackground.Pattern(PatternPreset.FLOWER))
    }

    fun update(new: AlarmScreenStyle) {
        style = new
        AppPreferences.alarmScreenStyle = new
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                if (AlarmImageStore.import(context, uri)) {
                    imageStamp = System.currentTimeMillis()
                    hasImage = true
                    update(style.copy(background = AlarmBackground.Image))
                } else {
                    context.toast("That picture could not be used.")
                }
            }
        }
    }

    fun choosePhoto() =
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Alarm screen") },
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
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            ScaledScreen(
                width = 176.dp,
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
            ) {
                MorningGloryTheme(darkTheme = true) {
                    AlarmScreen(
                        alarmType = AlarmType.SLEEP,
                        style = style,
                        onSnooze = {},
                        snoozeCount = 0,
                        imageStamp = imageStamp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            FilledTonalButton(
                onClick = {
                    context.startActivity(
                        Intent(context, AlarmActivity::class.java)
                            .putExtra(AlarmActivity.PREVIEW_EXTRA_KEY, true)
                    )
                }
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Preview full screen")
            }

            // ---- Background
            SectionTitle("Background")
            Tile {
                ChoiceRow(
                    options = BackgroundKind.entries,
                    selected = style.background.kind(),
                    label = { it.label },
                    onSelect = { kind ->
                        when (kind) {
                            BackgroundKind.GRADIENT ->
                                update(style.copy(background = AlarmBackground.Gradient(lastGradient)))

                            BackgroundKind.PATTERN ->
                                update(style.copy(background = lastPattern))

                            BackgroundKind.IMAGE ->
                                if (hasImage) update(style.copy(background = AlarmBackground.Image)) else choosePhoto()
                        }
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))

                when (val background = style.background) {
                    is AlarmBackground.Gradient -> SwatchRow(
                        items = GradientPreset.entries,
                        label = { it.label },
                        selected = background.preset,
                        swatchStyle = { style.copy(background = AlarmBackground.Gradient(it)) },
                        onSelect = {
                            lastGradient = it
                            update(style.copy(background = AlarmBackground.Gradient(it)))
                        }
                    )

                    is AlarmBackground.Pattern -> {
                        SwatchRow(
                            items = PatternPreset.entries,
                            label = { it.label },
                            selected = background.preset,
                            swatchStyle = { style.copy(background = background.copy(preset = it)) },
                            onSelect = {
                                val next = background.copy(preset = it)
                                lastPattern = next
                                update(style.copy(background = next))
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Animate the pattern",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = background.animated,
                                onCheckedChange = {
                                    val next = background.copy(animated = it)
                                    lastPattern = next
                                    update(style.copy(background = next))
                                }
                            )
                        }
                        if (background.animated && !animationsEnabled()) {
                            Text(
                                text = "Animations are turned off in your phone's settings, so the pattern stays still.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    AlarmBackground.Image -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(onClick = { choosePhoto() }) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Change photo")
                            }
                            OutlinedButton(
                                onClick = {
                                    AlarmImageStore.remove(context)
                                    hasImage = false
                                    update(style.copy(background = AlarmBackground.Gradient(lastGradient)))
                                }
                            ) { Text("Remove") }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Blur", style = MaterialTheme.typography.bodyLarge)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Slider(
                                value = style.blurPercent / 100f,
                                onValueChange = { update(style.copy(blurPercent = (it * 100f).toInt())) },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (style.blurPercent == 0) "Off" else "${style.blurPercent}%",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // ---- Clock
            SectionTitle("Clock")
            Tile {
                ChoiceRow(
                    options = ClockStyle.entries,
                    selected = style.clock,
                    label = { it.label },
                    onSelect = { update(style.copy(clock = it)) }
                )
            }

            // ---- Buttons
            SectionTitle("Stop and snooze")
            Tile {
                ChoiceRow(
                    options = ControlsStyle.entries,
                    selected = style.controls,
                    label = { it.label },
                    onSelect = { update(style.copy(controls = it)) }
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
    )
}

@Composable
private fun Tile(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(16.dp)
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ChoiceRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size)
            ) {
                Text(label(option))
            }
        }
    }
}

/** A scrolling row of small previews of the alarm backdrop, one per preset. */
@Composable
private fun <T> SwatchRow(
    items: List<T>,
    label: (T) -> String,
    selected: T,
    swatchStyle: (T) -> AlarmScreenStyle,
    onSelect: (T) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(items) { item ->
            val isSelected = item == selected
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            border = BorderStroke(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(item) })
                ) {
                    ScaledScreen(width = 68.dp) {
                        MorningGloryTheme(darkTheme = true) {
                            AlarmBackdrop(style = swatchStyle(item))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = label(item),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Draws [content] at the size of a phone screen (411 x 891 dp) and shrinks it to [width], so a small
 * preview shows exactly what the full screen would. Touches do not reach the content: an invisible
 * layer on top takes them, without consuming them, so a tap or a drag over a preview still reaches
 * whatever holds it (a swatch's click, the page's scroll).
 */
@Composable
private fun ScaledScreen(
    width: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scale = width / ScreenWidth
    val height = ScreenHeight * scale
    Box(modifier = modifier.size(width, height)) {
        Box(
            modifier = Modifier
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(
                        Constraints.fixed(ScreenWidth.roundToPx(), ScreenHeight.roundToPx())
                    )
                    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0f)
                }
        ) {
            content()
        }
        // Being on top, this is the only child that is hit, so the buttons below never see a touch.
        Box(modifier = Modifier.matchParentSize().pointerInput(Unit) {})
    }
}
