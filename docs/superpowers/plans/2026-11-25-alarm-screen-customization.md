# Alarm Screen Customization Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking. (This branch's convention is native inline execution, test first.)

**Goal:** (1) The welcome page shows the flower art, slowly moving, in place of the analog clock. (2) The built-in fallback colour scheme (no Material You colours: Android 8 to 11) takes the flower's blues instead of stock purple. (3) The alarm screen becomes customizable: premade gradients, premade patterns, a custom image with a blur level, three clock styles and three stop/snooze control styles, all set from a new Settings page with a live preview.

**Architecture:** Everything the alarm screen shows is described by one pure value, `AlarmScreenStyle` (background, blur, clock, controls), stored as plain keys in `AppPreferences` and parsed with safe fallbacks. `AlarmScreen` renders from that value; the Settings page renders the same `AlarmScreen` composable inside a scaled preview frame, so what you pick is what rings. Presets are data (theme colour *roles*, never colour values), drawn by small pure-geometry functions. A custom image is copied once into the app's private storage at screen size, so the alarm never depends on the original photo or on a permission. The alarm screen always uses the dark colour scheme, so light text on every background is a theme role (`onSurface`), not a literal.

**Tech Stack:** Kotlin, Jetpack Compose + Material 3 (BOM 2024.09.00), system Photo Picker (`PickVisualMedia`, no permission), JUnit 4 (JVM tests only). No new dependencies.

**Mockups (approved direction):** shown on localhost during the design session; the user picked: flower art for onboarding, flower colours as the fallback theme, premade patterns + gradients + custom image + blur + clock types + cancel/snooze types.

## Decisions taken while the user's answers were pending

Change any of these before they are built on, not after.

- One look for all alarms (no per-alarm looks).
- The alarm screen always uses the **dark** colour scheme (dynamic dark on Android 12+, the new fallback otherwise). Text is `onSurface`, accents `primary`; the dim layer over an image is the `scrim` role.
- The flower is the six-petal art from the mockup (not the four-clover launcher logo). Its geometry is one pure function, so swapping the shape later is local.
- The fallback palette is a Material tonal scheme seeded from the flower's blue (HCT hue 240); light and dark values were generated with Material's own colour utilities and are checked in as constants.
- Custom image: system photo picker, a downscaled JPEG copy in `filesDir`, blur adjustable 0-100%.

## Global Constraints

- All UI colours come from `MaterialTheme.colorScheme`; no `Color(0x…)`, `Color.White/Black…`, `colorResource`, `R.color.` in onboarding or alarm-screen UI. The only literals are the generated fallback scheme in `ui/theme/Color.kt`.
- Presets store theme colour **roles** (`ThemeColor`), mapped to `colorScheme` in the UI layer only; the pure model has no Compose imports.
- Respect system "animations off": the welcome flower and the pulsing/sweeping parts are static then.
- The alarm must still work exactly as before: sound and snooze go through `AlarmService`, QR dismissal (`rememberQrScanLauncher`) still replaces Stop on sleep alarms with a code, `snoozeCount < maxSnoozeCount` still hides Snooze.
- A missing or unreadable custom image falls back to the Theme gradient; the alarm screen never fails to appear because of styling.
- minSdk 26, compileSdk 35. Blur uses `Modifier.blur` on Android 12+ and a cheap soft-scale fallback below.
- Build and test with `docs/handoff/tools/g.sh`. On a device install only the `.dev` build; never uninstall or clear data of `app.morning.glory`.
- Commit steps give the intended message (repo style `feat:` / `fix:` / `enhc:`); run them only once the user has asked for commits. Commit message ends with the `Co-Authored-By` line from the session reminder.

## Review Focus

- Welcome page: the flower stays clear of the logo and above the text on small and landscape screens (Task 2 test); static with animations off.
- Fallback scheme: every text/background pair reaches WCAG 4.5:1 in both schemes (Task 3 test).
- Unknown or corrupt stored values (old app version, hand-edited prefs) never crash: they parse to the defaults (Task 4 test).
- Image import: huge photos are sampled down before decoding (no OOM on a locked phone), EXIF rotation is honoured, a failed import leaves the previous image and setting intact (Task 5).
- Slide-to-stop cannot fire from a tap or a short drag, and never fires twice (Task 7 test).
- Preview from Settings must not start, bind or stop `AlarmService` (Task 8).

---

### Task 1: Flower geometry and drawing

**Files:**
- Create: `app/src/main/java/app/morning/glory/shared/flower/FlowerGeometry.kt`, `FlowerArt.kt`
- Test: `app/src/test/java/app/morning/glory/shared/flower/FlowerGeometryTest.kt`

**Interfaces:**
- Produces: `data class PetalShape(val centreDistance: Float, val radiusAlong: Float, val radiusAcross: Float)` (unit: flower outer radius = 1); `object FlowerGeometry { const val PETALS = 6; val outer: PetalShape; val inner: PetalShape; const val HUB_RADIUS; fun petalAngles(rotationDegrees: Float): List<Float>; fun slowRotation(millis: Long): Float; fun innerCounterRotation(millis: Long): Float }`; `fun DrawScope.drawFlower(center: Offset, radius: Float, rotationDegrees: Float, innerRotationDegrees: Float, petal: Color, glow: Color, hub: Color)`.

- [ ] **Step 1: Write `FlowerGeometryTest`:** six petals 60° apart; outer petal tip reaches exactly 1.0 (`centreDistance + radiusAlong == 1`); inner petals are the outer scaled by 0.52; `slowRotation(0) == 0`, one full turn (360°) after 120 000 ms, monotonic, continuous across wrap; `innerCounterRotation` turns the other way.
- [ ] **Step 2: Run** `docs/handoff/tools/g.sh :app:testDebugUnitTest --tests "app.morning.glory.shared.flower.FlowerGeometryTest"`. Expected: FAIL (unresolved reference).
- [ ] **Step 3: Implement** the geometry (outer petal: distance 0.521, along 0.479, across 0.281; inner = outer × 0.52; hub 0.104) and `drawFlower` (outer petals `petal` at 0.8 alpha, inner ring `glow` at 0.22 alpha, hub disc `hub`).
- [ ] **Step 4: Run the same command.** Expected: PASS.
- [ ] **Step 5: Commit** `feat: flower art geometry and drawing`.

### Task 2: Welcome page shows the flower

**Files:**
- Move: `ui/onboarding/ClockGeometry.kt` → `shared/clock/ClockGeometry.kt` (hand angles, `tickBounce`, `isMajorTick` stay; `ClockPlacement`/`clockPlacement` are deleted), `ui/onboarding/WelcomeClock.kt` → `shared/clock/AnalogClock.kt` (colours become parameters, reused by the alarm screen in Task 6), test `ClockGeometryTest.kt` moves with it minus the placement tests.
- Create: `ui/onboarding/FlowerPlacement.kt`, `ui/onboarding/WelcomeFlower.kt`; test `FlowerPlacementTest.kt`
- Modify: `ui/onboarding/WelcomePage.kt`, `WelcomePageSourceTest.kt`

**Interfaces:**
- Produces: `data class FlowerPlacement(val radius: Float, val centerX: Float, val centerY: Float)`; `fun flowerPlacement(width: Float, height: Float): FlowerPlacement` (dp); `@Composable fun WelcomeFlower(radius: Dp, animate: Boolean, modifier: Modifier)`.

- [ ] **Step 1: Write `FlowerPlacementTest`** (same guarantees the clock had): on 360×800 the radius is 187.2 and the centre (313.2, 240); for 360×800, 320×480, 800×360, 1280×800, 200×200 the flower stays above 0.56 of the height, is cut by the right edge, and its left edge is right of the logo (`8 + 78` dp).
- [ ] **Step 2: Run** the new test. Expected: FAIL.
- [ ] **Step 3: Implement** `flowerPlacement` with the clock's old constants (0.52 of width, 0.25 of height, centre at width − 0.25·radius, 0.30 of height). `WelcomeFlower` draws with `drawFlower`, driven by `withFrameNanos` → `slowRotation`/`innerCounterRotation` when `animate`, a fixed pose otherwise; colours `primaryContainer`, `primary`, `background`. In `WelcomePage` replace the clock with it (slide-in and fade kept; the flower then drifts: one turn per two minutes, the inner ring the other way). Update the page doc comment.
- [ ] **Step 4: Update `WelcomePageSourceTest`:** page has no `WelcomeClock`, uses `WelcomeFlower`, keeps the `ANIMATOR_DURATION_SCALE` check, the flower reads `withFrameNanos`, `BloomGeometry.kt` still absent.
- [ ] **Step 5: Run** `docs/handoff/tools/g.sh :app:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 6: Commit** `enhc: welcome page shows a slowly turning flower instead of the clock`.

### Task 3: Fallback colour scheme from the flower

**Files:**
- Modify: `ui/theme/Color.kt` (replace the Purple/Pink constants with the generated `FlowerLight` / `FlowerDark` role constants), `ui/theme/Theme.kt` (full `lightColorScheme` / `darkColorScheme` from them)
- Test: `app/src/test/java/app/morning/glory/ui/theme/FallbackSchemeTest.kt`

- [ ] **Step 1: Write the test:** for both schemes the pairs (primary, onPrimary), (primaryContainer, onPrimaryContainer), (secondaryContainer, onSecondaryContainer), (tertiaryContainer, onTertiaryContainer), (surface, onSurface), (surfaceVariant, onSurfaceVariant), (errorContainer, onErrorContainer) have WCAG contrast ≥ 4.5; the dark primary is a light blue (blue channel > red channel); no `Purple`/`Pink` identifiers are left in `ui/theme`. Expose the schemes as `internal val FlowerDarkScheme` / `FlowerLightScheme` so the test can read them.
- [ ] **Step 2: Run** the test. Expected: FAIL.
- [ ] **Step 3: Implement** with the values generated by Material's `SchemeTonalSpot` (seed hue 240, chroma 48, tone 40): dark `primary 0xFF94CDF6`, `primaryContainer 0xFF004C6D`, `surface 0xFF101417`, … (full table in `Color.kt`).
- [ ] **Step 4: Run** the test. Expected: PASS.
- [ ] **Step 5: Commit** `enhc: fallback colours come from the flower's blues instead of stock purple`.

### Task 4: Alarm screen style model and preferences

**Files:**
- Create: `core/alarmscreen/AlarmScreenStyle.kt` (enums `ClockStyle { DIGITAL, STACKED, ANALOG }`, `ControlsStyle { PILLS, SLIDE, ROUND }`, `sealed interface AlarmBackground { Gradient(preset), Pattern(preset), Image }`, `data class AlarmScreenStyle(background, blurPercent, clock, controls)`, `AlarmScreenStyle.DEFAULT`, `parseBackground(key)`, `AlarmBackground.key`), `core/alarmscreen/Gradients.kt` (`ThemeColor`, `GradientPreset`), `core/alarmscreen/Patterns.kt` (`PatternPreset`)
- Modify: `core/utils/AppPreferences.kt` (`alarmScreenStyle` get/set over five keys, one `edit`)
- Test: `core/alarmscreen/AlarmScreenStyleTest.kt`

**Interfaces:**
- `GradientPreset { THEME, SUNRISE, DUSK, AURORA, DEEP, MIDNIGHT }` each with `key`, `label`, `stops: List<ThemeColor>`, `direction: GradientDirection` (`DIAGONAL`, `ANTI_DIAGONAL`, `VERTICAL`); `PatternPreset { FLOWER, BLOOM_FIELD, DOTS, WAVES, RINGS }` with `key`, `label`. Keys are stable strings (`"gradient:theme"`, `"pattern:flower"`, `"image"`).

- [ ] **Step 1: Write the test:** `DEFAULT` is Theme gradient / blur 0 / digital / pills / date off (today's look has no date); key round-trips for every preset; unknown, empty, null and `"gradient:"` parse to the default background; `blurPercent` is clamped to 0..100; every gradient has ≥ 2 stops, unique keys, and `THEME` is `primary → surface` (today's look); preset keys are unique across gradients and patterns.
- [ ] **Step 2: Run** the test. Expected: FAIL.
- [ ] **Step 3: Implement** the model and the `AppPreferences` property (keys `alarm_bg`, `alarm_bg_blur`, `alarm_clock`, `alarm_controls`; unknown values parse to defaults).
- [ ] **Step 4: Run** the test. Expected: PASS.
- [ ] **Step 5: Commit** `feat: alarm screen style model and its preferences`.

### Task 5: Backgrounds (gradients, patterns, custom image with blur)

**Files:**
- Create: `core/alarmscreen/ImageMath.kt` (pure), `core/alarmscreen/AlarmImageStore.kt`, `ui/alarm/AlarmBackdrop.kt`
- Test: `core/alarmscreen/ImageMathTest.kt`, `core/alarmscreen/PatternGeometryTest.kt`

**Interfaces:**
- `ImageMath`: `fun sampleSizeFor(width: Int, height: Int, maxEdge: Int): Int` (power of two), `fun scaledSize(width: Int, height: Int, maxEdge: Int): Pair<Int, Int>`, `fun exifRotationDegrees(orientation: Int): Int`, `fun blurRadiusDp(percent: Int): Float` (0 → 0, 100 → 28), `fun softScale(percent: Int): Float` (fallback: 1 → 1/16).
- `AlarmImageStore`: `suspend fun import(context, uri): Boolean` (decode bounds, sample, rotate, scale to 1920 on the long edge, write JPEG q90 to a temp file then rename; false and nothing changed on any failure), `fun file(context): File`, `fun exists(context): Boolean`, `fun remove(context)`.
- `AlarmBackdrop(style: AlarmScreenStyle, modifier)`: draws a gradient preset (roles → `colorScheme`), a pattern preset on `surface`, or the image (`ContentScale.Crop`, blur, `scrim` dim 35 % → 60 %); falls back to the Theme gradient if the image is missing.

- [ ] **Step 1: Write the pure tests:** `sampleSizeFor` (4000×3000 at 1920 → 2; 1080×2400 → 1; 12000×9000 → 4; never below 1); `scaledSize` keeps the aspect ratio and never upscales; `exifRotationDegrees` (6 → 90, 3 → 180, 8 → 270, others 0); `blurRadiusDp` monotonic and clamped; pattern geometry (dot grid count for a size and spacing, wave y stays inside its band, ring radii increase).
- [ ] **Step 2: Run** them. Expected: FAIL.
- [ ] **Step 3: Implement** `ImageMath`, the pattern geometry helpers in `Patterns.kt`, `AlarmImageStore` and `AlarmBackdrop`.
- [ ] **Step 4: Run** `docs/handoff/tools/g.sh :app:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 5: Commit** `feat: alarm screen backgrounds with gradients, patterns and a blurred custom image`.

### Task 6: Clock styles

**Files:**
- Create: `ui/alarm/AlarmClocks.kt`, `ui/alarm/ClockText.kt` (pure formatters)
- Test: `ui/alarm/ClockTextTest.kt`

**Interfaces:**
- `fun stackedParts(time: LocalTime): Pair<String, String>` (`"06"`, `"30"`), `fun digitalText(time: LocalTime): String` (`"06:30"`).
- `@Composable fun AlarmClock(style: ClockStyle, animate: Boolean)` (it reads the time itself) drawing digital (120 sp, as today), stacked (two rows of 200 sp digits, minutes in `primary`) or analog (the shared `AnalogClock` on a tonal disc plus small digital time). `rememberNow()` ticks every second so the time moves while the alarm rings (today it is frozen at composition).

- [ ] **Step 1: Write `ClockTextTest`** (midnight `"00:00"`, `"09:05"` → `"09"`/`"05"`).
- [ ] **Step 2: Run.** Expected: FAIL. **Step 3: Implement.** **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Commit** `feat: digital, stacked and analog clocks for the alarm screen`.

### Task 7: Stop and snooze control styles

**Files:**
- Create: `ui/alarm/AlarmControls.kt`, `ui/alarm/SlideToStop.kt` (pure state + composable)
- Test: `ui/alarm/SlideToStopTest.kt`

**Interfaces:**
- `fun slideProgress(offsetPx: Float, trackPx: Float, thumbPx: Float): Float` (0..1), `fun isSlideComplete(progress: Float): Boolean` (≥ 0.85).
- `@Composable fun AlarmControls(style: ControlsStyle, stop: StopAction, canSnooze: Boolean, onSnooze: () -> Unit)` with `data class StopAction(label: String, icon: Painter, onActivate: () -> Unit)`. For a QR alarm the action is "Scan to dismiss" with the QR icon and `onActivate` starts the scanner: pills keep two buttons, slide says "Slide to scan" and the thumb springs back after launching the scanner, round shows a QR icon inside the circle.

- [ ] **Step 1: Write `SlideToStopTest`** (progress is 0 at rest and 1 at the far end, clamped outside; a drag of 40 % is not complete, 90 % is; a zero-width track gives 0 and never completes).
- [ ] **Step 2: Run.** Expected: FAIL. **Step 3: Implement** pills (today's buttons), slide (drag with `detectHorizontalDragGestures`, fires once, springs back unless it was the final stop) and round (pulsing ring, static when animations are off). **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Commit** `feat: pills, slide and round stop and snooze controls`.

### Task 8: AlarmScreen uses the style; preview mode

**Files:**
- Modify: `ui/alarm/AlarmScreen.kt` (compose backdrop + indicator + clock + controls from `AppPreferences.alarmScreenStyle`; takes the style as a parameter so Settings can preview an unsaved one), `ui/alarm/AlarmActivity.kt` (dark theme; `PREVIEW_EXTRA_KEY` skips the service bind, the keyguard calls and `AlarmService` calls, dismiss and snooze just `finish()`)
- Test: `ui/alarm/AlarmScreenSourceTest.kt`

- [ ] **Step 1: Write the source guard:** `AlarmScreen.kt`/`AlarmControls.kt`/`AlarmClocks.kt`/`AlarmBackdrop.kt` declare no colour literals; `AlarmActivity` uses `darkTheme = true`; the preview path never references `alarmService` outside the non-preview branch.
- [ ] **Step 2: Run.** Expected: FAIL. **Step 3: Implement.** **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Commit** `enhc: alarm screen renders from the saved style, with a silent preview mode`.

### Task 9: Settings page "Alarm screen"

**Files:**
- Create: `ui/home/AlarmScreenSettingsView.kt`
- Modify: `ui/home/HomeDestination.kt` (`ALARM_SCREEN`, whose Back target is `SETTINGS`), `HomeScreen.kt`, `SettingsView.kt` (new row in the Alarm section), `HomeDestinationTest.kt`

- [ ] **Step 1: Extend `HomeDestinationTest`:** Back from `ALARM_SCREEN` returns to `SETTINGS`; the others are unchanged.
- [ ] **Step 2: Run.** Expected: FAIL. **Step 3: Implement** the destination, the row and the page: a live preview frame (the real `AlarmScreen`, scaled, dark scheme), then Background (chips Gradient / Pattern / Image; a swatch row per preset; Choose photo via `PickVisualMedia`, Remove; blur slider only for Image), Clock (three chips + "Show the date" switch), Buttons (three chips), and a Preview button that opens `AlarmActivity` in preview mode. Choices save immediately.
- [ ] **Step 4: Extend `ThemeUsageSourceTest`** so `ui/alarm` and the new page are scanned for colour literals. **Step 5: Run** `docs/handoff/tools/g.sh :app:testDebugUnitTest assembleDebug`. Expected: PASS.
- [ ] **Step 6: Commit** `feat: Settings page to customize the alarm screen`.

### Task 10: Docs, full check, device

- [ ] Update `GEMINI.md` (onboarding flower, fallback scheme, alarm screen customization: model, presets, image store, preview mode) and the README feature list.
- [ ] Run `docs/handoff/tools/g.sh testDebugUnitTest assembleDebug lintDebug`; fix anything real.
- [ ] If the phone is connected, `adb install -r` the `.dev` build, open the welcome page (reset onboarding only via the `.dev` app's own data, never the real app) and the new Settings page, try each background, clock and control style, and the Preview button; take screenshots.
- [ ] Commit `docs: describe the flower welcome page and the customizable alarm screen`.

## Status (2026-11-25)

All ten tasks are built and checked on a phone (the `.dev` build only). 179 JVM tests passed at that point; the follow-up below brings it to 206.

### Follow-up (2026-11-25): no date, animated patterns

- **The date was dropped altogether**: no setting (`alarm_show_date`), no `dateLine`, no date row on the alarm screen. Nothing of it is left to hide.
- **Every pattern can animate or stay still.** `AlarmBackground.Pattern(preset, animated)`, stored as `pattern:<key>[:animated]`; one "Animate the pattern" switch on the settings page keeps the chosen preset. Motion lives in pure `PatternMotion`; it runs only when the pattern is set to animate and the system's animations are on; swatches never move.
- **Cost, measured on the phone** (`dumpsys gfxinfo` framestats, full-screen preview, 120 frames each, 30 fps cadence): waves were the expensive one (render thread median 24 ms, five full-screen translucent layers). Painting each layer's visible strip once (`PatternGeometry.waveBottoms`) brought it to about 10 ms; blooms went from drawing every petal of about 120 flowers every frame to stamping one cached flower bitmap (UI draw 13 ms to 7 ms). Every pattern now renders in about 9-13 ms per frame against a 33 ms budget, with no janky frames reported. Not measured: battery drain over a long-ringing alarm.

Found on the device, not by the unit tests, and fixed:

- **Every photo import failed.** `BitmapFactory.decodeStream` returns null when `inJustDecodeBounds` is set, and the code treated that null as "could not open". Now the size is read from the options (`AlarmImageStoreSourceTest`).
- **Swatches could not be tapped and the page would not scroll from them.** The non-interactive preview consumed every touch. An empty `pointerInput` overlay now blocks the content below without consuming (`AlarmScreenSettingsViewSourceTest`).
- **Stacked clock with round buttons pushed Snooze off the screen** and the round button's pulse ring was cut flat (`animateContentSize` clips). The column gave the buttons whatever the clock left. Replaced by `AlarmScreenLayout`, which measures the logo and buttons first and scales the clock to fit (`planAlarmLayout`, tested), with the stacked digits placed by baseline so the font's line spacing no longer spreads the rows.
- The flower pattern touched the "Morning Glory" label: smaller and further into the corner.

Not exercised on the device: a real ringing alarm (it would sound on the phone), and scanning a QR code from the three control styles (covered by `AlarmScreenSourceTest` and the unchanged scan launcher).
