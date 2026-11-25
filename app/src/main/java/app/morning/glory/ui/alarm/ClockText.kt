package app.morning.glory.ui.alarm

import java.time.LocalTime

/** The 24-hour text the alarm screen has always shown, e.g. "06:30". */
fun digitalText(time: LocalTime): String = "%02d:%02d".format(time.hour, time.minute)

/** Hours and minutes as two separate strings for the stacked clock, e.g. "06" and "30". */
fun stackedParts(time: LocalTime): Pair<String, String> =
    "%02d".format(time.hour) to "%02d".format(time.minute)

/** Height of a digit as a share of the font size, measured on the app's font (Josefin Sans). */
const val DIGIT_HEIGHT_EM = 0.77f

private const val DIGIT_ROW_MARGIN = 1.08f

/**
 * Height of one row of the stacked clock for a [fontSize]: the digits themselves and a thin margin,
 * with none of the font's own line spacing, so the two rows sit close together.
 */
fun digitRowHeight(fontSize: Float): Float = fontSize * DIGIT_HEIGHT_EM * DIGIT_ROW_MARGIN
