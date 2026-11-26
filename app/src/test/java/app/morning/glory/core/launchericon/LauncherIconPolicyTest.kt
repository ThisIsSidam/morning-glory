package app.morning.glory.core.launchericon

import android.content.pm.PackageManager
import app.morning.glory.core.launchericon.LauncherIconVariant.Default
import app.morning.glory.core.launchericon.LauncherIconVariant.Material
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherIconPolicyTest {

    @Test
    fun materialIconNeedsTheSettingAndAndroid12() {
        assertEquals(Material, LauncherIconPolicy.variantFor(materialYouEnabled = true, sdk = 31))
        assertEquals(Material, LauncherIconPolicy.variantFor(materialYouEnabled = true, sdk = 35))
        assertEquals(Default, LauncherIconPolicy.variantFor(materialYouEnabled = true, sdk = 30))
        assertEquals(Default, LauncherIconPolicy.variantFor(materialYouEnabled = false, sdk = 35))
        assertEquals(Default, LauncherIconPolicy.variantFor(materialYouEnabled = false, sdk = 26))
    }

    @Test
    fun untouchedComponentsFollowTheManifest() {
        val untouched = PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        assertTrue(LauncherIconPolicy.isEnabled(untouched, manifestEnabled = true))
        assertFalse(LauncherIconPolicy.isEnabled(untouched, manifestEnabled = false))
        assertTrue(LauncherIconPolicy.isEnabled(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, manifestEnabled = false))
        assertFalse(LauncherIconPolicy.isEnabled(PackageManager.COMPONENT_ENABLED_STATE_DISABLED, manifestEnabled = true))
        assertFalse(LauncherIconPolicy.isEnabled(PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER, manifestEnabled = true))
    }

    @Test
    fun nothingChangesWhenTheRightIconIsAlreadyShown() {
        assertEquals(emptyList<Pair<LauncherIconVariant, Boolean>>(), LauncherIconPolicy.changesFor(Material, mapOf(Default to false, Material to true)))
        assertEquals(emptyList<Pair<LauncherIconVariant, Boolean>>(), LauncherIconPolicy.changesFor(Default, mapOf(Default to true, Material to false)))
    }

    @Test
    fun theNewIconIsEnabledBeforeTheOldOneIsDisabled() {
        assertEquals(
            listOf(Default to true, Material to false),
            LauncherIconPolicy.changesFor(Default, mapOf(Default to false, Material to true))
        )
        assertEquals(
            listOf(Material to true, Default to false),
            LauncherIconPolicy.changesFor(Material, mapOf(Default to true, Material to false))
        )
    }

    @Test
    fun aStrayDoubleEntryIsCleanedUp() {
        assertEquals(
            listOf(Material to false),
            LauncherIconPolicy.changesFor(Default, mapOf(Default to true, Material to true))
        )
    }
}
