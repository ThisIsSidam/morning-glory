package app.morning.glory.core.about

/** Static facts shown in the About sheet. */
object AboutInfo {
    const val REPO_URL = "https://github.com/thisissidam/morning-glory"
    const val ISSUES_URL = "$REPO_URL/issues"
    const val LICENSE_URL = "$REPO_URL/blob/main/LICENSE"

    data class Library(val name: String, val license: String)

    val libraries: List<Library> = listOf(
        Library("Jetpack Compose & AndroidX", "Apache-2.0"),
        Library("ZXing Android Embedded", "Apache-2.0"),
        Library("Gson", "Apache-2.0"),
        // Both font families state "SIL Open Font License, Version 1.1" in their name tables
        Library("Josefin Sans, Orbitron (fonts)", "SIL OFL 1.1"),
    )

    fun formatVersion(versionName: String?, versionCode: Long): String =
        "Version ${versionName ?: "unknown"} ($versionCode)"
}
