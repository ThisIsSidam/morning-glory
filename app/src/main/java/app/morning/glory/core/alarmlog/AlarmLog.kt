package app.morning.glory.core.alarmlog

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A small history of what the alarm machinery did (set, fired, started, failed), kept in a file so
 * that when an alarm does not ring there is something to read afterwards. Shown in Settings.
 *
 * It works from any receiver or service without the app's preferences being initialised, never
 * throws, and keeps only the newest [MAX_LINES] lines.
 */
object AlarmLog {
    private const val FILE_NAME = "alarm.log"
    private const val MAX_LINES = 400
    private const val TRIM_AT = 500

    private val stamp = SimpleDateFormat("MM-dd HH:mm:ss", Locale.US)

    @Synchronized
    fun add(context: Context, tag: String, message: String) {
        Log.i(tag, message)
        try {
            val file = file(context)
            file.appendText("${stamp.format(Date())} $tag: ${message.replace('\n', ' ')}\n")
            if (file.length() > TRIM_AT * 60L) trim(file)
        } catch (_: Exception) {
            // A log must never be the reason an alarm fails.
        }
    }

    fun add(context: Context, tag: String, message: String, error: Throwable) =
        add(context, tag, "$message (${error.javaClass.simpleName}: ${error.message})")

    /** Oldest first. */
    @Synchronized
    fun lines(context: Context): List<String> = try {
        file(context).takeIf { it.exists() }?.readLines().orEmpty()
    } catch (_: Exception) {
        emptyList()
    }

    @Synchronized
    fun clear(context: Context) {
        try {
            file(context).delete()
        } catch (_: Exception) {
        }
    }

    private fun trim(file: File) {
        val lines = file.readLines()
        if (lines.size > TRIM_AT) file.writeText(lines.takeLast(MAX_LINES).joinToString("\n", postfix = "\n"))
    }

    private fun file(context: Context) = File(context.applicationContext.filesDir, FILE_NAME)
}
