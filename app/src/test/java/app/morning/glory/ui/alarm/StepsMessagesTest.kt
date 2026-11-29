package app.morning.glory.ui.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StepsMessagesTest {

    @Test
    fun progressIsTheShareOfTheGoalWalkedAndNeverPastOne() {
        assertEquals(0f, StepsMessages.progress(0, 50), 0f)
        assertEquals(0.5f, StepsMessages.progress(25, 50), 0f)
        assertEquals(1f, StepsMessages.progress(80, 50), 0f)
        assertEquals(0f, StepsMessages.progress(5, 0), 0f)
    }

    @Test
    fun theAlarmAsksForTheFirstStepThenEncouragesAsTheGoalGetsCloser() {
        val lines = listOf(0, 1, 10, 20, 25, 35, 43, 48).map { StepsMessages.alarm(it, 50, done = false) }
        assertEquals(
            listOf(
                "Get up and walk to stop the alarm",
                "That's it, keep your feet moving",
                "Keep going",
                "Nearly halfway",
                "Over halfway",
                "It's blooming",
                "Almost there",
                "Just a few more"
            ),
            lines
        )
    }

    @Test
    fun theAlarmLinesFollowTheShareOfTheGoalSoTheyFitAnyGoal() {
        // Half of any goal is "Over halfway".
        for (goal in listOf(10, 37, 100, 200, 400)) {
            assertEquals("goal $goal", "Over halfway", StepsMessages.alarm((goal + 1) / 2, goal, done = false))
        }
    }

    @Test
    fun theLineNeverGoesBackWhileTheWalkGoesOn() {
        val order = listOf(
            "Get up and walk to stop the alarm", "That's it, keep your feet moving", "Keep going", "Nearly halfway",
            "Over halfway", "It's blooming", "Almost there", "Just a few more"
        )
        val seen = (0..50).map { order.indexOf(StepsMessages.alarm(it, 50, done = false)) }
        assertFalse(seen.contains(-1))
        assertEquals(seen.sorted(), seen)
    }

    @Test
    fun theAlarmSaysGoodMorningOnceDoneWhateverTheSteps() {
        assertEquals("Good morning", StepsMessages.alarm(50, 50, done = true))
        assertEquals("Good morning", StepsMessages.alarm(0, 50, done = true))
    }

    @Test
    fun noAlarmLineContainsANumber() {
        for (goal in listOf(10, 50, 200)) for (steps in 0..goal) {
            val line = StepsMessages.alarm(steps, goal, done = steps == goal)
            assertFalse("\"$line\" must not show a count", line.any { it.isDigit() })
        }
    }

    @Test
    fun measureWaitsForTheFirstStepThenKeepsGoingThenSaysToStopWhenReady() {
        assertEquals("Start walking. We're counting.", StepsMessages.measure(0).text)
        assertEquals("Keep walking…", StepsMessages.measure(1).text)
        assertEquals("Keep walking…", StepsMessages.measure(9).text)
        assertEquals("Stop when you're where you want to be awake.", StepsMessages.measure(10).text)
        assertEquals("Stop when you're where you want to be awake.", StepsMessages.measure(104).text)
    }

    @Test
    fun theJokesStartAtOneAndAHalfTimesTheOldCounts() {
        // They started at 70, 90, 110, 140, 170, 200, 250 and 320 steps before.
        val first = StepsMessages.measure(StepsMessages.EASTER_EGG_FROM)
        assertEquals(105, StepsMessages.EASTER_EGG_FROM)
        assertTrue(first.easterEgg)
        assertFalse(StepsMessages.measure(104).easterEgg)
        assertEquals("That's a long way from bed. Respect.", StepsMessages.measure(105).text)
        assertEquals("Are you walking to work?", StepsMessages.measure(135).text)
        assertEquals("Your bed has noticed you're gone.", StepsMessages.measure(165).text)
        assertEquals("This is no longer a morning routine. It's cardio.", StepsMessages.measure(210).text)
        assertEquals("Is this a marathon? Please check where you're going.", StepsMessages.measure(300).text)
        assertEquals("We're out of jokes. Sit down and drink some water.", StepsMessages.measure(480).text)
    }

    @Test
    fun noJokeIsEverAboutACapBecauseThereIsNone() {
        for (steps in 0..1_000) {
            assertFalse(StepsMessages.measure(steps).text.contains("most we can ask"))
        }
    }

    @Test
    fun theLineKeepsAJokeForeverOnceTheWalkIsFarEnough() {
        val last = StepsMessages.measure(480)
        for (steps in listOf(481, 1_000, 5_000)) assertEquals(last, StepsMessages.measure(steps))
    }

    @Test
    fun onlyTheJokeLinesAreMarkedAsEasterEggs() {
        for (steps in 0 until StepsMessages.EASTER_EGG_FROM) assertFalse("$steps", StepsMessages.measure(steps).easterEgg)
        for (steps in StepsMessages.EASTER_EGG_FROM..600) assertTrue("$steps", StepsMessages.measure(steps).easterEgg)
    }

    @Test
    fun theButtonNamesTheWalkRoughlyToTheNearestFive() {
        assertEquals(5, StepsMessages.aboutSteps(1))
        assertEquals(35, StepsMessages.aboutSteps(37))
        assertEquals(40, StepsMessages.aboutSteps(38))
        assertEquals(50, StepsMessages.aboutSteps(50))
        assertEquals(420, StepsMessages.aboutSteps(420))
        assertEquals(1_000, StepsMessages.aboutSteps(998))
    }

    @Test
    fun theButtonWaitsUntilTheWalkIsLongEnoughThenSaysAbout() {
        assertEquals("Stop and use steps", StepsMessages.measureButton(4, canUse = false))
        assertEquals("Stop · about 35 steps", StepsMessages.measureButton(37, canUse = true))
        // No ceiling: a long walk is named as it was.
        assertEquals("Stop · about 420 steps", StepsMessages.measureButton(420, canUse = true))
        assertNotEquals(StepsMessages.measureButton(37, true), StepsMessages.measureButton(43, true))
    }
}
