package app.morning.glory.ui.qr_scanner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.morning.glory.R

private val CUTOUT_RADIUS = 28.dp
private val BRACKET_GAP = 10.dp
private val BRACKET_ARM = 36.dp
private val BRACKET_STROKE = 4.dp
private val CONTROL_SIZE = 56.dp
private val FRAME_TO_CONTROLS = 28.dp
private val CONTROLS_TO_HINT = 24.dp
private const val SCRIM_ALPHA = 0.6f

/**
 * The scanner: [camera] full screen, a dimmed scrim with a rounded cutout and corner brackets
 * over it, and below the cutout a close button on the left, the torch on the right and a hint.
 * [camera] must fill the same space so the cutout is the area that gets decoded.
 */
@Composable
fun ScannerScreen(
    camera: @Composable () -> Unit,
    hasFlash: Boolean,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onClose: () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val frame = scanFrameFor(constraints.maxWidth, constraints.maxHeight)
        val density = LocalDensity.current

        camera()
        ScannerOverlay(frame)

        Column(
            modifier = Modifier
                .offset { IntOffset(frame.left, frame.bottom + FRAME_TO_CONTROLS.roundToPx()) }
                .width(with(density) { frame.size.toDp() }),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CONTROLS_TO_HINT)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlButton(
                    iconRes = R.drawable.round_close_24,
                    description = stringResource(R.string.scanner_close),
                    active = false,
                    onClick = onClose
                )
                if (hasFlash) {
                    ControlButton(
                        iconRes = R.drawable.round_flashlight_on_24,
                        description = stringResource(
                            if (torchOn) R.string.turn_off_flashlight else R.string.turn_on_flashlight
                        ),
                        active = torchOn,
                        onClick = onToggleTorch
                    )
                } else {
                    Spacer(Modifier.size(CONTROL_SIZE))
                }
            }
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = stringResource(R.string.scan_qr_code_description),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ControlButton(iconRes: Int, description: String, active: Boolean, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(CONTROL_SIZE),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (active) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (active) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurface
        )
    ) {
        Icon(painter = painterResource(iconRes), contentDescription = description)
    }
}

/** The scrim with a rounded hole over [frame], and a primary-colour bracket at each corner. */
@Composable
fun ScannerOverlay(frame: ScanFrame) {
    val scrim = MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM_ALPHA)
    val bracketColor = MaterialTheme.colorScheme.primary

    Canvas(Modifier.fillMaxSize()) {
        val left = frame.left.toFloat()
        val top = frame.top.toFloat()
        val rect = Rect(left, top, frame.right.toFloat(), frame.bottom.toFloat())
        val radius = CUTOUT_RADIUS.toPx()

        val scrimPath = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(Offset.Zero, size))
            addRoundRect(RoundRect(rect, CornerRadius(radius)))
        }
        drawPath(scrimPath, scrim)

        // Top-left bracket, hugging the rounded corner from outside; the others are it rotated
        // about the (square) frame's centre.
        val gap = BRACKET_GAP.toPx()
        val arm = BRACKET_ARM.toPx()
        val outer = radius + gap
        val centre = Offset(left + radius, top + radius)
        val bracket = Path().apply {
            moveTo(left - gap, centre.y + arm)
            lineTo(left - gap, centre.y)
            arcTo(
                Rect(centre.x - outer, centre.y - outer, centre.x + outer, centre.y + outer),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 90f,
                forceMoveTo = false
            )
            lineTo(centre.x + arm, top - gap)
        }
        val stroke = Stroke(width = BRACKET_STROKE.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        listOf(0f, 90f, 180f, 270f).forEach { degrees ->
            rotate(degrees, pivot = rect.center) { drawPath(bracket, bracketColor, style = stroke) }
        }
    }
}
