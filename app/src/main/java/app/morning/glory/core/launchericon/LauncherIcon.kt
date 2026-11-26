package app.morning.glory.core.launchericon

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import app.morning.glory.R
import app.morning.glory.core.utils.AppPreferences

/**
 * The two launcher entries (`<activity-alias>` in the manifest). The icon is the entry's own icon, so
 * showing a different icon means enabling a different entry. Light and dark, and the wallpaper's
 * colours, are not entries: the system resolves them from the icon's resources.
 */
enum class LauncherIconVariant(val className: String) {
    /** The app's own colours: violet on white, light violet on deep violet at night. */
    Default("app.morning.glory.LauncherDefault"),

    /** Colours from the wallpaper (Android 12+). */
    Material("app.morning.glory.LauncherMaterial")
}

object LauncherIconPolicy {
    /** Material colours come from the system palette, which exists from Android 12. */
    fun materialAvailable(sdk: Int): Boolean = sdk >= Build.VERSION_CODES.S

    fun variantFor(materialYouEnabled: Boolean, sdk: Int): LauncherIconVariant =
        if (materialYouEnabled && materialAvailable(sdk)) LauncherIconVariant.Material
        else LauncherIconVariant.Default

    /**
     * Whether a component is enabled given what the package manager reports. Components that were
     * never touched report "default", which means what the manifest says.
     */
    fun isEnabled(state: Int, manifestEnabled: Boolean): Boolean = when (state) {
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
        PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> manifestEnabled
        else -> false
    }

    /**
     * What to change to show [wanted], given which entries are enabled now. The entry to enable
     * comes first, so there is never a moment without a launcher entry; nothing is returned when
     * the right entry is already the only one enabled.
     */
    fun changesFor(
        wanted: LauncherIconVariant,
        enabledNow: Map<LauncherIconVariant, Boolean>
    ): List<Pair<LauncherIconVariant, Boolean>> {
        val changes = mutableListOf<Pair<LauncherIconVariant, Boolean>>()
        if (enabledNow[wanted] != true) changes += wanted to true
        LauncherIconVariant.entries
            .filter { it != wanted && enabledNow[it] != false }
            .forEach { changes += it to false }
        return changes
    }
}

object LauncherIconSwitcher {
    /**
     * Makes the launcher show the icon the settings ask for. Safe to call any time: it does nothing
     * when the right entry is already enabled. Call it when the app goes to the background, because
     * some launchers close the app when its entry changes under it.
     */
    fun sync(context: Context) {
        AppPreferences.init(context.applicationContext)
        val wanted = LauncherIconPolicy.variantFor(AppPreferences.materialYouEnabled, Build.VERSION.SDK_INT)
        val pm = context.packageManager
        val manifestDefaults = mapOf(
            LauncherIconVariant.Default to context.resources.getBoolean(R.bool.launcher_default_enabled),
            LauncherIconVariant.Material to context.resources.getBoolean(R.bool.launcher_material_enabled)
        )
        val enabledNow = LauncherIconVariant.entries.associateWith { variant ->
            LauncherIconPolicy.isEnabled(
                pm.getComponentEnabledSetting(component(context, variant)),
                manifestDefaults.getValue(variant)
            )
        }
        for ((variant, enable) in LauncherIconPolicy.changesFor(wanted, enabledNow)) {
            pm.setComponentEnabledSetting(
                component(context, variant),
                if (enable) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }

    private fun component(context: Context, variant: LauncherIconVariant) =
        ComponentName(context.packageName, variant.className)
}
