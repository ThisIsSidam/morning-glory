package app.morning.glory.core.lock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LockModeTest {

    @Test
    fun anInstallFromBeforeTheSettingKeepsItsLock() {
        assertEquals(LockMode.QR, LockMode.resolve(stored = null, hasQrCode = true))
        assertEquals(LockMode.OFF, LockMode.resolve(stored = null, hasQrCode = false))
    }

    @Test
    fun aStoredChoiceWinsOverTheSavedCode() {
        assertEquals(LockMode.STEPS, LockMode.resolve("steps", hasQrCode = true))
        assertEquals(LockMode.OFF, LockMode.resolve("off", hasQrCode = true))
        assertEquals(LockMode.QR, LockMode.resolve("qr", hasQrCode = false))
    }

    @Test
    fun anUnknownStoredValueIsOff() {
        for (raw in listOf("", "STEPS", "walk", " qr")) {
            assertEquals("'$raw'", LockMode.OFF, LockMode.resolve(raw, hasQrCode = true))
        }
    }

    @Test
    fun everyKeyRoundTripsAndIsUnique() {
        for (mode in LockMode.entries) assertEquals(mode, LockMode.resolve(mode.key, hasQrCode = false))
        assertEquals(LockMode.entries.size, LockMode.entries.map { it.key }.toSet().size)
    }

    @Test
    fun everyModeHasAShortHeadlineAndDescription() {
        for (mode in LockMode.entries) {
            assertTrue("${mode.name} headline", mode.headline.length in 1..20)
            assertTrue("${mode.name} description", mode.description.length in 1..70)
        }
        assertEquals(LockMode.entries.size, LockMode.entries.map { it.headline }.toSet().size)
    }

    @Test
    fun everyModeHasASummaryForTheSettingsRow() {
        assertEquals("Stop the alarm with a button", LockMode.OFF.summary(30))
        assertEquals("Scan a QR code to stop it", LockMode.QR.summary(30))
        assertEquals("Walk 45 steps to stop it", LockMode.STEPS.summary(45))
    }

    @Test
    fun theOrderIsOffQrSteps() {
        assertEquals(listOf(LockMode.OFF, LockMode.QR, LockMode.STEPS), LockMode.entries)
        assertEquals(listOf("Off", "QR code", "Steps"), LockMode.entries.map { it.label })
    }
}
