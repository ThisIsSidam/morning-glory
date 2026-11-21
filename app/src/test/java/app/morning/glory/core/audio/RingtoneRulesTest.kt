package app.morning.glory.core.audio

import app.morning.glory.core.audio.RingtoneRules.alarmPick
import app.morning.glory.core.audio.RingtoneRules.effectiveSelection
import app.morning.glory.core.audio.RingtoneRules.hideDefault
import app.morning.glory.core.audio.RingtoneRules.remove
import app.morning.glory.core.audio.RingtoneRules.visible
import org.junit.Assert.assertEquals
import org.junit.Test

class RingtoneRulesTest {

    private val D = "default"

    private fun st(
        saved: List<String> = emptyList(),
        hidden: Boolean = false,
        sel: String? = null
    ) = RingtoneState(saved, hidden, sel)

    @Test
    fun visible_showsDefaultFirst_whenNotHidden() =
        assertEquals(listOf(D, "a"), visible(D, listOf("a"), false))

    @Test
    fun visible_hidesDefault_whenHiddenAndOthersExist() =
        assertEquals(listOf("a", "b"), visible(D, listOf("a", "b"), true))

    @Test
    fun visible_neverEmpty_evenWithStaleHiddenFlag() =
        assertEquals(listOf(D), visible(D, emptyList(), true))

    @Test
    fun effectiveSelection_keepsSelectionThatIsVisible() =
        assertEquals("b", effectiveSelection(listOf("a", "b"), "b"))

    @Test
    fun effectiveSelection_nullMeansFirstVisible() {
        assertEquals(D, effectiveSelection(listOf(D, "a"), null))
        assertEquals("a", effectiveSelection(listOf("a", "b"), null))
    }

    @Test
    fun effectiveSelection_removedOrStaleSelectionFallsBackToFirstVisible() =
        assertEquals(D, effectiveSelection(listOf(D, "a"), "gone"))

    @Test
    fun alarmPick_randomize_choosesOnlyFromVisible() {
        var seen = emptyList<String>()
        alarmPick(listOf("a", "b"), null, true) { seen = it; it.last() }
        assertEquals(listOf("a", "b"), seen)
    }

    @Test
    fun alarmPick_nonRandom_usesEffectiveSelection() =
        assertEquals("a", alarmPick(listOf("a", "b"), null, false))

    @Test
    fun hideDefault_isNoOp_whenNoSavedSounds() =
        assertEquals(st(), hideDefault(D, st()))

    @Test
    fun hideDefault_movesSelectionToFirstSaved_whenDefaultWasSelected() =
        assertEquals(
            st(listOf("a", "b"), true, "a"),
            hideDefault(D, st(listOf("a", "b")))
        )

    @Test
    fun hideDefault_keepsSavedSelection() =
        assertEquals(
            st(listOf("a", "b"), true, "b"),
            hideDefault(D, st(listOf("a", "b"), false, "b"))
        )

    @Test
    fun remove_selectedSaved_selectsDefault_whenDefaultVisible() =
        assertEquals(
            st(listOf("b"), false, null),
            remove(D, st(listOf("a", "b"), false, "a"), "a")
        )

    @Test
    fun remove_selectedSaved_selectsFirstRemaining_whenDefaultHidden() =
        assertEquals(
            st(listOf("b"), true, "b"),
            remove(D, st(listOf("a", "b"), true, "a"), "a")
        )

    @Test
    fun remove_nonSelected_keepsSelection() =
        assertEquals(
            st(listOf("b"), true, "b"),
            remove(D, st(listOf("a", "b"), true, "b"), "a")
        )

    @Test
    fun remove_lastSaved_restoresDefault_clearsFlagAndSelection() =
        assertEquals(
            st(emptyList(), false, null),
            remove(D, st(listOf("a"), true, "a"), "a")
        )

    @Test
    fun afterRestore_addingASound_keepsDefaultVisible() {
        val s = remove(D, st(listOf("a"), true, "a"), "a")
        assertEquals(listOf(D, "x"), visible(D, listOf("x"), s.defaultHidden))
    }
}
