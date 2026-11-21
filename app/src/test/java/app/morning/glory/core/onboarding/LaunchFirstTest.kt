package app.morning.glory.core.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LaunchFirstTest {

    @Test
    fun firstCandidateLaunches_stopsThere() {
        val launched = mutableListOf<String>()
        val ok = launchFirst(listOf("a", "b")) { launched += it }
        assertTrue(ok)
        assertEquals(listOf("a"), launched)
    }

    @Test
    fun falls_through_whenAnActivityIsMissing() {
        val launched = mutableListOf<String>()
        val ok = launchFirst(listOf("a", "b")) {
            if (it == "a") throw IllegalStateException("no activity") else launched += it
        }
        assertTrue(ok)
        assertEquals(listOf("b"), launched)
    }

    @Test
    fun falls_through_onSecurityException() {
        val launched = mutableListOf<String>()
        val ok = launchFirst(listOf("a", "b")) {
            if (it == "a") throw SecurityException("oem refused") else launched += it
        }
        assertTrue(ok)
        assertEquals(listOf("b"), launched)
    }

    @Test
    fun returnsFalse_whenEveryCandidateFails() {
        val ok = launchFirst(listOf("a", "b")) { throw SecurityException("nope") }
        assertFalse(ok)
    }

    @Test
    fun noCandidates_returnsFalse() =
        assertFalse(launchFirst(emptyList<String>()) { })
}
