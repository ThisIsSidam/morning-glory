package app.morning.glory.core.audio

import android.content.Context
import android.net.Uri
import app.morning.glory.core.utils.AppPreferences

/**
 * The single place that decides which alarm sounds exist and which one plays. It binds the pure
 * [RingtoneRules] to [AppPreferences]; the alarm service and the ringtone sheet both go through it.
 *
 * Assumes `AppPreferences.init` has been called (AlarmService and MainActivity both do).
 */
object RingtonePool {

    const val DEFAULT_NAME = "Acoustic Guitar (Default)"

    fun defaultInfo(context: Context): RingtoneInfo =
        RingtoneInfo(DEFAULT_NAME, AppSoundPlayer.getDefaultRingtoneUri(context))

    /** What the user sees, and what the alarm can pick from, in display order. */
    fun visible(context: Context): List<RingtoneInfo> {
        val default = defaultInfo(context)
        val saved = AppPreferences.getRingtoneList()
        val uris = RingtoneRules.visible(
            default.uri,
            saved.map { it.uri },
            AppPreferences.defaultRingtoneHidden
        )
        return uris.map { uri ->
            if (uri == default.uri) default else saved.first { it.uri == uri }
        }
    }

    /** The sound that is currently selected, always one of [visible]. */
    fun effectiveSelection(context: Context): Uri =
        RingtoneRules.effectiveSelection(
            visible(context).map { it.uri },
            AppPreferences.selectedRingtone
        )

    /** The sound the alarm should play right now. */
    fun pickForAlarm(context: Context): Uri =
        RingtoneRules.alarmPick(
            visible(context).map { it.uri },
            AppPreferences.selectedRingtone,
            AppPreferences.randomizeRingtones
        )

    /** Select a sound. The default is stored as "no selection" so it survives resource id changes. */
    fun select(context: Context, info: RingtoneInfo) {
        val isDefault = info.uri == defaultInfo(context).uri
        AppPreferences.selectedRingtone = if (isDefault) null else info.uri
    }

    /** Remove the default sound. Does nothing unless another sound exists. */
    fun hideDefault(context: Context) {
        val default = defaultInfo(context).uri
        val saved = AppPreferences.getRingtoneList()
        write(saved, RingtoneRules.hideDefault(default, currentState(saved)))
    }

    /** Remove a saved sound. Restores the default if it was the last one. */
    fun remove(context: Context, info: RingtoneInfo) {
        val default = defaultInfo(context).uri
        val saved = AppPreferences.getRingtoneList()
        write(saved, RingtoneRules.remove(default, currentState(saved), info.uri))
    }

    private fun currentState(saved: List<RingtoneInfo>) = RingtoneState(
        saved = saved.map { it.uri },
        defaultHidden = AppPreferences.defaultRingtoneHidden,
        selected = AppPreferences.selectedRingtone
    )

    private fun write(saved: List<RingtoneInfo>, after: RingtoneState<Uri>) {
        AppPreferences.saveRingtoneState(
            saved = saved.filter { it.uri in after.saved },
            defaultHidden = after.defaultHidden,
            selected = after.selected
        )
    }
}
