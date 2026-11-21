# Onboarding, Ringtone Fix, Settings Restyle and About — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make the default ringtone removable (and restorable), restyle Settings into grouped sections with an About sheet, and add a Metrolist-style first-run onboarding.

**Architecture:** Ringtone decisions live in one pure, JVM-tested rules object (`RingtoneRules`) behind a thin Android binding (`RingtonePool`) that both `AlarmService` and the ringtone sheet call. Settings gets small shared row/section components. Onboarding is a Compose screen whose step list comes from a pure function (`OnboardingPlan`) and which `MainActivity` gates in front of `HomeScreen`.

**Tech Stack:** Kotlin 2.0.21, Jetpack Compose BOM 2024.09.00 (Material 3 1.3.0), AGP 8.10.1, JDK 21, JUnit 4.13.2 (JVM tests only).

**Spec:** `docs/superpowers/specs/2026-11-21-onboarding-ringtones-settings-design.md`

## Global Constraints

- **No new dependencies.** Material 3 *Expressive* is unavailable; the welcome shape is drawn on a Compose `Canvas`.
- `minSdk` 26. Notification-permission logic is API 33+; full-screen-intent special access is API 34+. Steps and rows for an API that does not exist on the device are never shown.
- Persistent state goes through `AppPreferences`; shared components go in `app/src/main/java/app/morning/glory/shared/components/`; UI strings are literals, like the rest of the UI. Keep the dynamic colours, fonts and primary-tinted icons.
- No billing/Pro work (`docs/superpowers/plans/2026-11-18-play-store-pro-release.md` is untouched) and no change to alarm scheduling.
- `MainActivity`'s redirect to `AlarmActivity` for a ringing alarm stays above everything else.
- Do not edit `gradle.properties` (it pins `org.gradle.java.home=/usr/lib/jvm/java-21-openjdk`).
- Commit messages follow the repo style (`fix:`, `enhc:`, `refactor:`, `docs:`) and end with the trailer `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`. Never stage `docs/superpowers/plans/2026-11-18-play-store-pro-release.md`.
- Every `./gradlew` call needs `export ANDROID_HOME=$HOME/Android/Sdk` (there is no `local.properties`).

## Review Focus

1. **Removing the selected sound while the default is hidden** must move the selection to a remaining sound, never leave it on a deleted URI. Pinned in Task 1 (`remove_selectedSaved_selectsFirstRemaining_whenDefaultHidden`).
2. **A stale selection** (a removed sound, or the default's build-dependent resource id after an app update) must still ring something, and the pool is never empty. Pinned in Task 1 (`effectiveSelection_removedOrStaleSelectionFallsBackToFirstVisible`, `visible_neverEmpty_evenWithStaleHiddenFlag`).
3. **Removing the last custom sound and later adding another** must leave the default visible (the flag is cleared on restore). Pinned in Task 1 (`afterRestore_addingASound_keepsDefaultVisible`).
4. **Older Android versions and upgraders**: Android ≤ 12 has no notification step, ≤ 13 no full-screen step, and a device with everything already granted skips onboarding instead of showing an empty flow. Pinned in Task 7.
5. **Rotation mid-onboarding, a permanently denied permission, and a ringing alarm while onboarding is pending**: the step list and position survive recreation; "Allow" never dead-ends; the alarm redirect still wins. Pinned by Task 9's requirements and manual checks (not unit-testable).

Known and out of scope: a saved ringtone whose file was deleted from the phone makes `MediaPlayer` error and the alarm plays nothing (existing behaviour; there is no fallback to the default). Report it to the user at the end.

---

### Task 0: Environment, branch, docs commit

**Files:** none created.

- [ ] **Step 1: JDK 21.** This machine only has JDK 25, so the build cannot start. Ask the user to run `! sudo dnf install -y java-21-openjdk-devel` (it installs to the exact path `gradle.properties` expects). Check: `/usr/lib/jvm/java-21-openjdk/bin/javac -version` prints 21.
- [ ] **Step 2: Baseline.** Run `export ANDROID_HOME=$HOME/Android/Sdk && ./gradlew :app:testDebugUnitTest`. Expected: `BUILD SUCCESSFUL`, `ExampleUnitTest` passes. If AGP asks for build-tools 35.0.0 (only 36.0.0 is installed), stop and tell the user; do not download SDK parts.
- [ ] **Step 3: Branch.** `git switch -c feat/onboarding-ringtones-settings`.
- [ ] **Step 4: Commit the spec and this plan only.** `git add docs/superpowers/specs/2026-11-21-onboarding-ringtones-settings-design.md docs/superpowers/plans/2026-11-21-onboarding-ringtones-settings.md && git commit -m "docs: add design and plan for ringtone fix, settings restyle and onboarding"`.

---

### Task 1: Ringtone rules (pure logic)

**Files:**
- Create: `app/src/main/java/app/morning/glory/core/audio/RingtoneRules.kt`
- Test: `app/src/test/java/app/morning/glory/core/audio/RingtoneRulesTest.kt`

**Interfaces:**
- Produces (no Android imports; `K` is a sound's identity, a `Uri` in production; a `null` selection means "the default"):
```kotlin
data class RingtoneState<K>(val saved: List<K>, val defaultHidden: Boolean, val selected: K?)
object RingtoneRules {
    fun <K> visible(default: K, saved: List<K>, defaultHidden: Boolean): List<K>
    fun <K> effectiveSelection(visible: List<K>, selected: K?): K
    fun <K> alarmPick(visible: List<K>, selected: K?, randomize: Boolean, random: (List<K>) -> K = { it.random() }): K
    fun <K> hideDefault(default: K, state: RingtoneState<K>): RingtoneState<K>
    fun <K> remove(default: K, state: RingtoneState<K>, target: K): RingtoneState<K>
}
```

- [ ] **Step 1: Write the failing tests** (`D = "default"`, `st(saved, hidden, sel)` builds a `RingtoneState<String>`):
```kotlin
@Test fun visible_showsDefaultFirst_whenNotHidden() = assertEquals(listOf(D, "a"), visible(D, listOf("a"), false))
@Test fun visible_hidesDefault_whenHiddenAndOthersExist() = assertEquals(listOf("a", "b"), visible(D, listOf("a", "b"), true))
@Test fun visible_neverEmpty_evenWithStaleHiddenFlag() = assertEquals(listOf(D), visible(D, emptyList(), true))
@Test fun effectiveSelection_keepsSelectionThatIsVisible() = assertEquals("b", effectiveSelection(listOf("a", "b"), "b"))
@Test fun effectiveSelection_nullMeansFirstVisible() { assertEquals(D, effectiveSelection(listOf(D, "a"), null)); assertEquals("a", effectiveSelection(listOf("a", "b"), null)) }
@Test fun effectiveSelection_removedOrStaleSelectionFallsBackToFirstVisible() = assertEquals(D, effectiveSelection(listOf(D, "a"), "gone"))
@Test fun alarmPick_randomize_choosesOnlyFromVisible() { var seen = emptyList<String>(); alarmPick(listOf("a", "b"), null, true) { seen = it; it.last() }; assertEquals(listOf("a", "b"), seen) }
@Test fun alarmPick_nonRandom_usesEffectiveSelection() = assertEquals("a", alarmPick(listOf("a", "b"), null, false))
@Test fun hideDefault_isNoOp_whenNoSavedSounds() = assertEquals(st(), hideDefault(D, st()))
@Test fun hideDefault_movesSelectionToFirstSaved_whenDefaultWasSelected() = assertEquals(st(listOf("a", "b"), true, "a"), hideDefault(D, st(listOf("a", "b"))))
@Test fun hideDefault_keepsSavedSelection() = assertEquals(st(listOf("a", "b"), true, "b"), hideDefault(D, st(listOf("a", "b"), false, "b")))
@Test fun remove_selectedSaved_selectsDefault_whenDefaultVisible() = assertEquals(st(listOf("b"), false, null), remove(D, st(listOf("a", "b"), false, "a"), "a"))
@Test fun remove_selectedSaved_selectsFirstRemaining_whenDefaultHidden() = assertEquals(st(listOf("b"), true, "b"), remove(D, st(listOf("a", "b"), true, "a"), "a"))
@Test fun remove_nonSelected_keepsSelection() = assertEquals(st(listOf("b"), true, "b"), remove(D, st(listOf("a", "b"), true, "b"), "a"))
@Test fun remove_lastSaved_restoresDefault_clearsFlagAndSelection() = assertEquals(st(emptyList(), false, null), remove(D, st(listOf("a"), true, "a"), "a"))
@Test fun afterRestore_addingASound_keepsDefaultVisible() { val s = remove(D, st(listOf("a"), true, "a"), "a"); assertEquals(listOf(D, "x"), visible(D, listOf("x"), s.defaultHidden)) }
```
- [ ] **Step 2: Run to verify failure.** `./gradlew :app:testDebugUnitTest --tests "app.morning.glory.core.audio.RingtoneRulesTest"`. Expected: compilation FAIL, `Unresolved reference: RingtoneRules`.
- [ ] **Step 3: Implement `RingtoneRules`.** `visible` = saved alone only if `defaultHidden && saved.isNotEmpty()`, else `listOf(default) + saved`. `effectiveSelection` = `selected` if it is in `visible`, else `visible.first()`. `alarmPick` = `random(visible)` when `randomize`, else `effectiveSelection`. Both write rules end with one private `normalized(default, state)` step: recompute `visible`, set `selected = effectiveSelection(...)`, and store `null` when that equals `default`. `hideDefault` returns the state unchanged if `saved` is empty, else `normalized(state.copy(defaultHidden = true))`. `remove` drops `target` from `saved`, forces `defaultHidden = false` if `saved` is now empty, then `normalized`.
- [ ] **Step 4: Run to verify pass.** Same command. Expected: 16 tests PASS.
- [ ] **Step 5: Commit.** `git add app/src/main/java/app/morning/glory/core/audio/RingtoneRules.kt app/src/test/java/app/morning/glory/core/audio/RingtoneRulesTest.kt && git commit -m "enhc: add pure rules for hiding and restoring the default ringtone"`.

---

### Task 2: Persist the flag, add `RingtonePool`, route the alarm through it

**Files:**
- Modify: `app/src/main/java/app/morning/glory/core/utils/AppPreferences.kt` (ringtone section, after line ~200)
- Create: `app/src/main/java/app/morning/glory/core/audio/RingtonePool.kt`
- Modify: `app/src/main/java/app/morning/glory/core/service/AlarmService.kt:121-131` (`playAlarmSound`)

**Interfaces:**
- Consumes: Task 1's `RingtoneRules`, `RingtoneState`.
- Produces:
```kotlin
// AppPreferences
const val DEFAULT_RINGTONE_HIDDEN_KEY = "default_ringtone_hidden"
var defaultRingtoneHidden: Boolean                       // default false
fun saveRingtoneState(saved: List<RingtoneInfo>, defaultHidden: Boolean, selected: Uri?)  // one prefs.edit {} for list, flag and selection
// RingtonePool (assumes AppPreferences.init was called; AlarmService and MainActivity already do)
object RingtonePool {
    fun defaultInfo(context: Context): RingtoneInfo      // name "Acoustic Guitar (Default)", uri AppSoundPlayer.getDefaultRingtoneUri
    fun visible(context: Context): List<RingtoneInfo>
    fun effectiveSelection(context: Context): Uri
    fun pickForAlarm(context: Context): Uri
    fun select(context: Context, info: RingtoneInfo)    // stores null when info is the default
    fun hideDefault(context: Context)
    fun remove(context: Context, info: RingtoneInfo)
}
```

- [ ] **Step 1: Implement the `AppPreferences` additions.** Keep `addRingtone` and (for now) `removeRingtone`; Task 3 deletes the latter.
- [ ] **Step 2: Implement `RingtonePool`.** Read `AppPreferences` into a `RingtoneState<Uri>` (saved URIs, flag, `selectedRingtone`), call `RingtoneRules`, then write back with `saveRingtoneState`, mapping the resulting saved URIs back onto the stored `RingtoneInfo` list (`saved.filter { it.uri in after.saved }`). `visible` returns `defaultInfo` plus the saved infos in the order `RingtoneRules.visible` gives.
- [ ] **Step 3: Switch `AlarmService.playAlarmSound()`** to `appSoundPlayer.playAlarm(RingtonePool.pickForAlarm(this))`. Delete the `list + AppSoundPlayer.getDefaultRingtoneUri(this)` and `?: ...` branches; keep the explanatory comment accurate.
- [ ] **Step 4: Verify.** `./gradlew :app:assembleDebug` → `BUILD SUCCESSFUL`. `grep -n "getDefaultRingtoneUri" app/src/main/java/app/morning/glory/core/service/AlarmService.kt` → no match. For an existing user (flag false) behaviour is unchanged: random pool is default + saved, otherwise the selected sound.
- [ ] **Step 5: Commit.** `git commit -am "enhc: add hidden-default ringtone state and route alarm sound choice through RingtonePool"` (stage the new `RingtonePool.kt` first).

---

### Task 3: Ringtone sheet — removable, animated default

**Files:**
- Modify: `app/src/main/java/app/morning/glory/shared/components/SwipableItem.kt`
- Modify: `app/src/main/java/app/morning/glory/ui/home/components/sheets/RingtoneListItem.kt`
- Modify: `app/src/main/java/app/morning/glory/ui/home/components/sheets/RingtoneManagerSheetBody.kt`
- Modify: `app/src/main/java/app/morning/glory/core/utils/AppPreferences.kt` (delete `removeRingtone`)

**Interfaces:**
- Consumes: Task 2's `RingtonePool`, `AppPreferences.DEFAULT_RINGTONE_HIDDEN_KEY`.
- Produces: `SwipableItem(onDismiss: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit)`; when `enabled` is false both swipe directions are disabled.

- [ ] **Step 1: `SwipableItem` gains `enabled`**, passed to `SwipeToDismissBox` as `enableDismissFromStartToEnd` and `enableDismissFromEndToStart`.
- [ ] **Step 2: `RingtoneListItem`'s click** calls `RingtonePool.select(LocalContext.current, ringtoneInfo)` instead of writing `AppPreferences.selectedRingtone` directly (so the default is stored as `null`).
- [ ] **Step 3: Rewrite the list in `RingtoneManagerSheetBody`.**
  - State: `ringtones` (= `RingtonePool.visible`), `selectedUri` (= `RingtonePool.effectiveSelection`), `hasSaved` (= `AppPreferences.getRingtoneList().isNotEmpty()`), `randomizeOn`. Refresh all of them from the existing prefs listener when the list, `DEFAULT_RINGTONE_HIDDEN_KEY`, selection or randomize key changes.
  - One `LazyColumn` over `ringtones`, `key = { it.uri.toString() }`, every row starting with `Modifier.animateItem()`. No separate default `item {}`.
  - Each row is a `SwipableItem(enabled = it.uri != defaultInfo.uri || hasSaved)`; `onDismiss` calls `RingtonePool.hideDefault(context)` for the default and `RingtonePool.remove(context, it)` otherwise.
  - Fix the existing bug that `AppSoundPlayer(context)` is rebuilt on every recomposition: `remember` it. Stop the preview and clear `playingUri` when the playing sound is no longer in `ringtones`.
  - Hint text becomes "Swipe to remove a sound", shown whenever `hasSaved`.
  - The outer `Column` has `.animateContentSize()`; if it visibly fights `animateItem()`, remove it.
- [ ] **Step 4: Delete `AppPreferences.removeRingtone`.** `grep -rn removeRingtone app/src` → no match.
- [ ] **Step 5: Verify.** `./gradlew :app:testDebugUnitTest :app:assembleDebug` → success. Manual checklist (needs a device; ask the user before installing, see Task 9): default alone → not swipeable, no hint; add a sound → hint appears, default swipeable; swipe default → fades out, rows slide up; remove the last custom sound → default fades back in and is selected; with default hidden and random off, remove the selected custom sound → the next one becomes selected; remove a sound while its preview plays → audio stops.
- [ ] **Step 6: Commit.** `git commit -am "fix: allow removing the default ringtone when other sounds exist"`.

---

### Task 4: Settings components and sectioned page

**Files:**
- Create: `app/src/main/java/app/morning/glory/shared/components/SettingsSection.kt`
- Create: `app/src/main/java/app/morning/glory/shared/components/SettingsRow.kt`
- Test: `app/src/test/java/app/morning/glory/shared/components/GroupPositionTest.kt`
- Modify: `app/src/main/java/app/morning/glory/ui/home/SettingsView.kt`

**Interfaces:**
- Produces:
```kotlin
enum class GroupPosition { SINGLE, FIRST, MIDDLE, LAST }
fun groupPosition(index: Int, count: Int): GroupPosition
class SettingsSectionScope { fun row(content: @Composable (GroupPosition) -> Unit) }
@Composable fun SettingsSection(title: String, modifier: Modifier = Modifier, content: SettingsSectionScope.() -> Unit)
@Composable fun SettingsRow(title: String, position: GroupPosition, icon: ImageVector, onClick: () -> Unit, subtitle: String? = null, trailing: @Composable (() -> Unit)? = null)
@Composable fun SettingsValueTrailing(value: String, dropdown: Boolean)   // accent-coloured value + chevron (down for dropdown, right otherwise)
@Composable fun <T> SettingsDropdownRow(title: String, subtitle: String?, icon: ImageVector, position: GroupPosition, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit)
```

- [ ] **Step 1: Write the failing test.**
```kotlin
@Test fun groupPosition_single() = assertEquals(GroupPosition.SINGLE, groupPosition(0, 1))
@Test fun groupPosition_two() { assertEquals(GroupPosition.FIRST, groupPosition(0, 2)); assertEquals(GroupPosition.LAST, groupPosition(1, 2)) }
@Test fun groupPosition_three() { assertEquals(GroupPosition.FIRST, groupPosition(0, 3)); assertEquals(GroupPosition.MIDDLE, groupPosition(1, 3)); assertEquals(GroupPosition.LAST, groupPosition(2, 3)) }
```
- [ ] **Step 2: Run to verify failure.** `./gradlew :app:testDebugUnitTest --tests "app.morning.glory.shared.components.GroupPositionTest"` → compilation FAIL.
- [ ] **Step 3: Implement the components.** `SettingsSection` runs `content` on a `SettingsSectionScope`, draws the accent-coloured (`MaterialTheme.colorScheme.primary`) section label, then one `Column` with a small gap whose rows get their `GroupPosition`; row shapes have large outer and small inner corners (pick radii like Metrolist's); row container colour stays `surfaceVariant` at 0.5 alpha as in today's `OptionsTile`. `SettingsDropdownRow` owns its popup state and reuses today's selected-item highlight from `SettingsView.kt`.
- [ ] **Step 4: Rebuild `SettingsView`.** Scaffold with `LargeTopAppBar` + `TopAppBarDefaults.exitUntilCollapsedScrollBehavior()` and `Modifier.nestedScroll(...)`; keep the back button and the `SettingsSheet` handling. Sections: **Alarm** (Ringtones → sheet, Vibration → dropdown None/Light/Heavy, QR code lock → sheet), **Snooze & wake check** (Snooze limit 0..4 with 0 shown as "None", Snooze duration 5/10/15/30 min, Wake check time 15/30/60 min), **Reliability** (the existing battery behaviour: value "Unrestricted"/"Allow", toast "No Action Needed", status refreshed on resume). Reliability goes first while `!isInitiallyUnrestricted` (computed once with `remember`, as today), otherwise after the other sections. Hold each dropdown's value in `remember { mutableIntStateOf(AppPreferences.…) }` and write the pref in `onSelect`; delete the four old tile composables and their `SharedPreferences` listeners. Keep the GitHub/version footer for now (Task 6 replaces it). `OptionsTile` stays (the ringtone sheet still uses it).
- [ ] **Step 5: Verify.** `./gradlew :app:testDebugUnitTest :app:assembleDebug` → `GroupPositionTest` passes, build succeeds.
- [ ] **Step 6: Commit.** `git commit -am "enhc: restyle settings page into grouped sections"` (stage the new files first).

---

### Task 5: Permission helpers and the Notifications / Full-screen rows

**Files:**
- Modify: `app/src/main/java/app/morning/glory/core/extensions/ContextExt.kt`
- Create: `app/src/main/java/app/morning/glory/shared/components/PermissionStatus.kt`
- Modify: `app/src/main/java/app/morning/glory/ui/home/SettingsView.kt`
- Modify: `app/src/main/java/app/morning/glory/ui/home/components/HomeAppBar.kt` (the private `checkNotificationPermission` / `requestNotificationPermission` at the bottom)

**Interfaces:**
- Consumes: Task 4's `SettingsSection`, `SettingsRow`, `SettingsValueTrailing`.
- Produces (`ContextExt.kt`):
```kotlin
fun Context.hasNotificationPermission(): Boolean        // POST_NOTIFICATIONS granted on API 33+, true below
fun Context.canUseFullScreenIntent(): Boolean           // NotificationManager.canUseFullScreenIntent() on API 34+, true below
fun Context.openNotificationSettings()                  // ACTION_APP_NOTIFICATION_SETTINGS, fallback ACTION_APPLICATION_DETAILS_SETTINGS (move HomeAppBar's logic here)
fun Context.fullScreenIntentSettingsIntent(): Intent    // ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT + package data on API 34+, else app details
fun Context.openFullScreenIntentSettings()
fun Context.batteryOptimizationIntent(): Intent         // ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS + package data; requestIgnoreBatteryOptimizations() now builds on it and keeps its fallback
```
```kotlin
// PermissionStatus.kt
@Composable fun rememberResumedCheck(check: () -> Boolean): State<Boolean>   // re-evaluated on every ON_RESUME
@Composable fun PermissionStatusRow(title: String, subtitle: String, icon: ImageVector, position: GroupPosition, granted: Boolean, onRequest: () -> Unit)  // trailing "Allowed"/"Allow"; tap when granted toasts "No Action Needed"
```

- [ ] **Step 1: Add the `ContextExt` helpers** above. Keep `HomeAppBar`'s warning chip and its behaviour exactly; make it call `hasNotificationPermission()` / `openNotificationSettings()` and delete the two private functions.
- [ ] **Step 2: Implement `rememberResumedCheck` and `PermissionStatusRow`** (move the lifecycle-observer pattern from the old `BatteryOptimizationTile`; delete that tile).
- [ ] **Step 3: Reliability section** in `SettingsView`: Notifications row (API ≥ 33 only, `openNotificationSettings`), Full-screen alarm row (API ≥ 34 only, `openFullScreenIntentSettings`), Battery optimization row (as in Task 4, now a `PermissionStatusRow`). `isInitiallyUnrestricted` becomes "no row in this section needed attention when the page opened", computed once with `remember`.
- [ ] **Step 4: Verify.** `./gradlew :app:assembleDebug` → success. `grep -n "private fun checkNotificationPermission" app/src/main/java/app/morning/glory/ui/home/components/HomeAppBar.kt` → no match. Manual (device): revoke notifications in system settings, return → row says "Allow" and the app-bar chip appears; grant, return → both clear.
- [ ] **Step 5: Commit.** `git commit -am "enhc: add notification and full-screen alarm rows to settings"` (stage `PermissionStatus.kt`).

---

### Task 6: About sheet

**Files:**
- Create: `app/src/main/java/app/morning/glory/core/about/AboutInfo.kt`
- Test: `app/src/test/java/app/morning/glory/core/about/AboutInfoTest.kt`
- Create: `app/src/main/java/app/morning/glory/shared/components/AppIconBadge.kt`
- Create: `app/src/main/java/app/morning/glory/ui/home/components/sheets/AboutSheetBody.kt`
- Modify: `app/src/main/java/app/morning/glory/ui/home/SettingsView.kt` (add `SettingsSheet.AboutSheet`, About section, remove footer), `ContextExt.kt` (`openUrl`)

**Interfaces:**
- Produces:
```kotlin
object AboutInfo {
    const val REPO_URL = "https://github.com/thisissidam/morning-glory"
    const val ISSUES_URL = "$REPO_URL/issues"
    const val LICENSE_URL = "$REPO_URL/blob/main/LICENSE"
    data class Library(val name: String, val license: String)
    val libraries: List<Library>
    fun formatVersion(versionName: String?, versionCode: Long): String
}
fun Context.openUrl(url: String)          // ACTION_VIEW; on ActivityNotFoundException toast "No app can open this link"
@Composable fun AppIconBadge(modifier: Modifier = Modifier, size: Dp = 72.dp)
@Composable fun AboutSheetBody()
```

- [ ] **Step 1: Write the failing test.**
```kotlin
@Test fun formatVersion_usesNameAndCode() = assertEquals("Version 1.1.0 (3)", AboutInfo.formatVersion("1.1.0", 3L))
@Test fun formatVersion_handlesMissingName() = assertEquals("Version unknown (3)", AboutInfo.formatVersion(null, 3L))
```
- [ ] **Step 2: Run to verify failure.** `./gradlew :app:testDebugUnitTest --tests "app.morning.glory.core.about.AboutInfoTest"` → compilation FAIL.
- [ ] **Step 3: Implement `AboutInfo`.** `libraries` = Jetpack Compose / AndroidX, ZXing Android Embedded, Gson, all "Apache-2.0". Check the fonts: `fc-scan app/src/main/res/font/josefin_sans_regular.ttf app/src/main/res/font/orbitron_regular.ttf | grep -i -E "license|copyright"`; add `Library("Josefin Sans, Orbitron (fonts)", "SIL OFL 1.1")` only if both report OFL, otherwise omit and tell the user.
- [ ] **Step 4: Implement `AppIconBadge` and `AboutSheetBody`.** The badge draws `R.drawable.ic_launcher_foreground` inside a rounded `primaryContainer` square (never `painterResource` a `mipmap` adaptive icon, it crashes Compose). The sheet shows badge, "Morning Glory", `formatVersion(versionName, PackageInfoCompat.getLongVersionCode(packageInfo))`, a one-line description taken from the first sentence of `README.md`, rows Source code / Report an issue / License — GNU GPL v3 (each `openUrl`), then the libraries list. No author or credit line.
- [ ] **Step 5: Wire it into `SettingsView`.** Add `SettingsSheet.AboutSheet` to the enum and the `when`; add an **About** section last with one row, "About Morning Glory", subtitle "Version, source code and licenses", info icon, chevron; delete the GitHub-icon + version footer and the `versionName` state it used.
- [ ] **Step 6: Verify.** `./gradlew :app:testDebugUnitTest :app:assembleDebug` → success, `AboutInfoTest` passes. Manual (device): the row opens the sheet; each link opens in a browser.
- [ ] **Step 7: Commit.** `git commit -am "enhc: add About sheet to settings"` (stage the new files).

---

### Task 7: Onboarding step plan and flag

**Files:**
- Create: `app/src/main/java/app/morning/glory/core/onboarding/OnboardingPlan.kt`
- Test: `app/src/test/java/app/morning/glory/core/onboarding/OnboardingPlanTest.kt`
- Modify: `AppPreferences.kt` (add `ONBOARDING_COMPLETED_KEY = "onboarding_completed"`, `var onboardingCompleted: Boolean` default false), `ContextExt.kt`

**Interfaces:**
- Consumes: Task 5's `hasNotificationPermission()`, `canUseFullScreenIntent()`; existing `isIgnoringBatteryOptimizations()`.
- Produces:
```kotlin
enum class OnboardingStep { WELCOME, NOTIFICATIONS, FULL_SCREEN, BATTERY, ALL_SET }
data class PermissionSnapshot(val sdkInt: Int, val notificationsGranted: Boolean, val fullScreenAllowed: Boolean, val batteryUnrestricted: Boolean)
object OnboardingPlan { fun stepsFor(snapshot: PermissionSnapshot): List<OnboardingStep> }   // empty = skip onboarding
fun Context.permissionSnapshot(): PermissionSnapshot                                           // in ContextExt.kt, reads Build.VERSION.SDK_INT and the three checks
```

- [ ] **Step 1: Write the failing tests** (`snap(sdk, notif, fullScreen, battery)` builds a snapshot):
```kotlin
@Test fun allGranted_returnsEmpty() = assertEquals(emptyList<OnboardingStep>(), stepsFor(snap(35, true, true, true)))
@Test fun freshInstall_api35_everyStepInOrder() = assertEquals(listOf(WELCOME, NOTIFICATIONS, FULL_SCREEN, BATTERY, ALL_SET), stepsFor(snap(35, false, false, false)))
@Test fun api32_hasNoNotificationOrFullScreenStep() = assertEquals(listOf(WELCOME, BATTERY, ALL_SET), stepsFor(snap(32, false, false, false)))
@Test fun api33_hasNoFullScreenStep() = assertEquals(listOf(WELCOME, NOTIFICATIONS, BATTERY, ALL_SET), stepsFor(snap(33, false, false, false)))
@Test fun grantedStepsAreOmitted() = assertEquals(listOf(WELCOME, BATTERY, ALL_SET), stepsFor(snap(35, true, true, false)))
@Test fun api26_onlyBatteryMissing() = assertEquals(listOf(WELCOME, BATTERY, ALL_SET), stepsFor(snap(26, true, true, false)))
```
- [ ] **Step 2: Run to verify failure.** `./gradlew :app:testDebugUnitTest --tests "app.morning.glory.core.onboarding.OnboardingPlanTest"` → compilation FAIL.
- [ ] **Step 3: Implement.** NOTIFICATIONS if `sdkInt >= 33 && !notificationsGranted`; FULL_SCREEN if `sdkInt >= 34 && !fullScreenAllowed`; BATTERY if `!batteryUnrestricted`; if none apply return `emptyList()`, else `WELCOME` + the applicable ones in that order + `ALL_SET`. Add the pref and `permissionSnapshot()`.
- [ ] **Step 4: Run to verify pass.** Same command → 6 tests PASS.
- [ ] **Step 5: Commit.** `git commit -am "enhc: add onboarding step plan and completion flag"` (stage the new files).

---

### Task 8: Onboarding screens

**Files:**
- Create: `app/src/main/java/app/morning/glory/ui/onboarding/OnboardingScreen.kt`
- Create: `app/src/main/java/app/morning/glory/ui/onboarding/OnboardingPage.kt`
- Create: `app/src/main/java/app/morning/glory/ui/onboarding/WelcomePage.kt` (includes `MorningGloryBloom`)

**Interfaces:**
- Consumes: Task 7's `OnboardingStep`; Task 5's `fullScreenIntentSettingsIntent()`, `batteryOptimizationIntent()`; Task 6's `AppIconBadge`.
- Produces: `@Composable fun OnboardingScreen(steps: List<OnboardingStep>, onFinish: () -> Unit)`.

- [ ] **Step 1: `OnboardingPage`**: a shared layout (top icon, "Step n of N", headline, body, bottom bar slot) styled after Metrolist's pages, in our theme and fonts.
- [ ] **Step 2: `WelcomePage`**: `AppIconBadge` + "Morning Glory" top-left; `MorningGloryBloom` (a slowly rotating rounded flower, `r(θ) = R·(1 + a·cos(petals·θ))`, drawn on a `Canvas` in `primaryContainer`, upper right) on `rememberInfiniteTransition`; "Step 1 of N", title "Welcome to Morning Glory", body "A minimalist alarm for people who struggle to wake up. Let's set up a few things so your alarm rings reliably.", full-width pill button "Begin setup" with an arrow.
- [ ] **Step 3: `OnboardingScreen`** with `index` in `rememberSaveable`, `AnimatedContent` sliding forward/back, and `BackHandler(enabled = index > 0)` stepping back (back on Welcome leaves the screen). Permission pages use a bottom bar of back arrow, `TextButton("Not now")` (advance) and `Button("Allow")`:
  - NOTIFICATIONS "Allow notifications": `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` launching `Manifest.permission.POST_NOTIFICATIONS`; the result advances whatever it is.
  - FULL_SCREEN "Show alarm over lock screen": `StartActivityForResult` with `fullScreenIntentSettingsIntent()`; BATTERY "Keep alarms on time": same with `batteryOptimizationIntent()`. Wrap `launch` in try/catch and advance on failure; the result advances on return.
  - Bodies: "Your alarm needs notifications to wake you and show the dismiss screen." · "Let the alarm open its full screen over your lock screen." · "Stop the system from delaying your alarm to save power."
  - ALL_SET "You're all set": body "Set a sleep or nap alarm from the home screen. You can change any of this later in Settings."; bottom bar back arrow + `Button("Finish")` → `onFinish()`. No login or restore buttons.
  - "Step n of N" uses `index + 1` and `steps.size`.
- [ ] **Step 4: Verify.** `./gradlew :app:assembleDebug` → success.
- [ ] **Step 5: Commit.** `git add app/src/main/java/app/morning/glory/ui/onboarding && git commit -m "enhc: add onboarding screens"`.

---

### Task 9: Gate onboarding in `MainActivity`, docs, final verification

**Files:**
- Modify: `app/src/main/java/app/morning/glory/MainActivity.kt`
- Modify: `GEMINI.md`

**Interfaces:**
- Consumes: Task 7's `OnboardingPlan`, `permissionSnapshot()`, `AppPreferences.onboardingCompleted`; Task 8's `OnboardingScreen`.

- [ ] **Step 1: Edit `MainActivity`.** Delete `requestPermissionLauncher` and `requestNotificationPermission()` (and unused imports). Keep, in this order: `enableEdgeToEdge()`, `AppPreferences.init`, the active-alarm redirect block, `NotificationChannelType.createAllChannels(this)`. Then, before `setContent`: if `onboardingCompleted` the steps are empty; otherwise restore the step list from `savedInstanceState` (`putStringArrayList` of step names in `onSaveInstanceState`) or compute `OnboardingPlan.stepsFor(permissionSnapshot())`; if it is empty and the flag is unset, set the flag. In `setContent`, `var showOnboarding by rememberSaveable { mutableStateOf(steps.isNotEmpty()) }` chooses `OnboardingScreen(steps, onFinish = { AppPreferences.onboardingCompleted = true; showOnboarding = false })` or `HomeScreen()`.
- [ ] **Step 2: Update `GEMINI.md`.** Add `RingtonePool`/`RingtoneRules` and the onboarding to "Core Components"; change `MainActivity`'s line to say it hosts first-run onboarding, redirects for active alarms and hosts `HomeScreen`; replace the "Handle runtime permissions … in `MainActivity`" bullet with "first-run permission prompts live in the onboarding flow; Settings → Reliability and the Home app bar chip are the way back"; mention the sectioned Settings page with About. Leave `README.md` alone.
- [ ] **Step 3: Verify.** `./gradlew :app:testDebugUnitTest :app:assembleDebug` → all tests pass, build succeeds. Read `MainActivity.kt` once more: the alarm redirect is still above `setContent`.
- [ ] **Step 4: Device checks (ask the user first).** Installing replaces the installed Morning Glory, and `pm clear` would wipe their alarms and settings, so do not clear data. To see a true fresh install without touching user 0 data, offer `adb install --user 999` into the App clone (it may fail if the signing key differs; then stop and ask). Check: onboarding shows each applicable step; "Not now" and "Allow" both advance; rotating mid-flow keeps the step; denying notifications twice does not dead-end; Finish lands on Home and onboarding never returns; a ringing alarm still opens `AlarmActivity` first; then re-run the Task 3 and Task 5 manual lists.
- [ ] **Step 5: Commit.** `git commit -am "enhc: show onboarding on first launch"`.
- [ ] **Step 6: Report** the pre-existing "ringtone file deleted → silent alarm" risk to the user.
