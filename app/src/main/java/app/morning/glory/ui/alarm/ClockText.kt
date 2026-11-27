package app.morning.glory.ui.alarm

import java.time.LocalTime

/** The 24-hour text the alarm screen has always shown, e.g. "06:30". */
fun digitalText(time: LocalTime): String = "%02d:%02d".format(time.hour, time.minute)
