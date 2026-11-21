package app.morning.glory.core.audio

/**
 * The persisted ringtone choices, expressed with a sound's identity [K] (a `Uri` in production).
 *
 * [selected] == null means "the default sound is selected".
 */
data class RingtoneState<K>(
    val saved: List<K>,
    val defaultHidden: Boolean,
    val selected: K?
)

/**
 * Pure decision rules for which alarm sounds exist and which one plays.
 * No Android types here so the rules can be unit-tested on the JVM; [RingtonePool] binds them
 * to `AppPreferences`.
 */
object RingtoneRules {

    /**
     * The sounds the user sees and the alarm can pick from. The default comes first, unless the
     * user hid it AND other sounds exist, so this is never empty even if the flag is stale.
     */
    fun <K> visible(default: K, saved: List<K>, defaultHidden: Boolean): List<K> =
        if (defaultHidden && saved.isNotEmpty()) saved else listOf(default) + saved

    /**
     * The stored selection if it is still visible, otherwise the first visible sound. This makes a
     * removed sound, or a stale default resource id after an app update, degrade safely.
     */
    fun <K> effectiveSelection(visible: List<K>, selected: K?): K =
        if (selected != null && selected in visible) selected else visible.first()

    /** The sound the alarm should play: a random visible one, or the effective selection. */
    fun <K> alarmPick(
        visible: List<K>,
        selected: K?,
        randomize: Boolean,
        random: (List<K>) -> K = { it.random() }
    ): K =
        if (randomize) random(visible) else effectiveSelection(visible, selected)

    /** Hide the default sound. Only allowed while at least one other sound exists. */
    fun <K> hideDefault(default: K, state: RingtoneState<K>): RingtoneState<K> =
        if (state.saved.isEmpty()) {
            state
        } else {
            normalized(default, state.copy(defaultHidden = true))
        }

    /**
     * Remove a saved sound. If nothing else is left the default comes back (flag cleared) and is
     * selected; if the removed sound was selected, selection moves to the first visible sound.
     */
    fun <K> remove(default: K, state: RingtoneState<K>, target: K): RingtoneState<K> {
        val saved = state.saved.filter { it != target }
        return normalized(
            default,
            state.copy(
                saved = saved,
                defaultHidden = state.defaultHidden && saved.isNotEmpty()
            )
        )
    }

    /** Settles the selection onto a visible sound, stored as null when it is the default. */
    private fun <K> normalized(default: K, state: RingtoneState<K>): RingtoneState<K> {
        val visible = visible(default, state.saved, state.defaultHidden)
        val selected = effectiveSelection(visible, state.selected)
        return state.copy(selected = if (selected == default) null else selected)
    }
}
