# Morning Glory - Minimalist Alarm App

This document outlines the architecture, technology stack, and development guidelines for the
Morning Glory project.

## Architecture Overview

Morning Glory follows a simple, state-driven architecture centered around Android services and
singletons for core logic.

### Core Components

- **`AppPreferences`**: A singleton that manages all persistent state using `SharedPreferences`. It
  uses GSON for complex types like `Uri` and `RingtoneInfo`.
- **`AppAlarmManager`**: A utility singleton for scheduling, snoozing, and cancelling alarms via the
  Android `AlarmManager`. It handles both "Sleep" and "Nap" alarm types.
- **`AlarmService`**: A foreground service triggered when an alarm goes off. It manages sound
  playback (`AppSoundPlayer`), haptic feedback (vibrations), and shows the alarm notification.
- **`AppSoundPlayer`**: A unified class for handling audio playback (alarms and ringtone previews)
  using a single `MediaPlayer` instance.
- **`RingtonePool` / `RingtoneRules`**: The single source of truth for which sounds exist and which
  one rings. `RingtoneRules` is pure Kotlin (JVM-tested): the built-in default can be removed while
  other sounds are saved and comes back when the last one is removed; a stale selection falls back to
  the first visible sound. `RingtonePool` binds those rules to `AppPreferences`. The ringtone sheet,
  `AlarmService` and the selection all go through it, so a hidden default can never ring.
- **Onboarding** (`core/onboarding/`, `ui/onboarding/`): First-run flow of a welcome page and one
  page per missing permission (notifications, full-screen alarm, battery). The welcome page shows
  the logo top left and a big six-petal flower peeking in top right (`WelcomeFlower`, drawn by the
  shared `shared/flower/FlowerArt.kt`; it turns once every two minutes with the inner ring turning
  the other way; the angles are pure and tested in `FlowerGeometry`, the placement in
  `FlowerPlacement`; static when system animations are off, see `animationsEnabled()`).
  `OnboardingPlan` (pure, JVM-tested) decides the pages from a `PermissionSnapshot`; if nothing is
  missing it is skipped. Completion is stored in `AppPreferences.onboardingCompleted`.
- **Theme** (`ui/theme/`): Material You dynamic colour on Android 12+. Older phones, or dynamic
  colour off, get the fallback scheme in `Color.kt` (`FlowerDarkScheme` / `FlowerLightScheme`), a
  sky-blue tonal scheme generated with Material's own `SchemeTonalSpot` from the flower's colour.
  These are the only colour literals allowed in the app; `FallbackSchemeTest` checks the WCAG
  contrast of the text pairs and `ThemeUsageSourceTest` that nothing else declares a colour.
- **Alarm screen look** (`core/alarmscreen/`, `ui/alarm/`, `ui/home/AlarmScreenSettingsView.kt`):
  Settings → Alarm screen lets the user choose a background, a clock and the stop/snooze controls.
  `AlarmScreenStyle` (pure, JVM-tested) holds the choice and is stored by
  `AppPreferences.alarmScreenStyle` (`alarm_bg`, `alarm_bg_blur`, `alarm_clock`, `alarm_controls`,
  unknown or missing values fall back to today's look: theme gradient, digital clock, pill
  buttons; there is no date on the alarm screen, by choice). Backgrounds are
  `AlarmBackground.Gradient` (`GradientPreset`, colours are `ThemeColor` roles resolved against the
  scheme, never literals), `Pattern(preset, animated)` (`PatternPreset`; the geometry is pure in
  `PatternGeometry`) or `Image`. A pattern is stored as `pattern:<key>` or `pattern:<key>:animated`,
  so every pattern can be still or moving, set by one "Animate the pattern" switch that keeps the
  chosen preset. Each pattern moves its own way (`PatternMotion`, pure and tested: the flower turns
  with its inner ring counter-rotating, blooms turn with neighbours opposite, dots carry a travelling
  brightness wave, waves drift in alternating directions, rings ripple outward) as slow seamless
  loops. A pattern only moves when it is set to animate AND the system's animations are on
  (`animationsEnabled()`); swatches in the settings page never move. The clock is one `Long` state
  (`rememberPatternClock`, quantized to about 30 fps) read in the draw phase only, so a frame
  redraws the backdrop's own layer without recomposing anything. `AlarmPatterns.kt` builds each
  pattern's painter once per size in `drawWithCache` (blooms stamp one flower bitmap; dots reuse one
  paint; waves paint each layer's visible strip once, `PatternGeometry.waveBottoms`), because
  stacking translucent full-screen layers was the one thing that cost real GPU time. The custom image goes through the system
  Photo Picker, is downscaled to 1920 px with its EXIF rotation applied and kept as one private
  JPEG (`AlarmImageStore`, maths in `ImageMath`), so the alarm never depends on the original photo
  or a storage permission. Blur is `Modifier.blur` on Android 12+ and a shrink-and-stretch soft
  fallback below; over an image a `scrim` layer keeps the text readable. Clocks are digital,
  stacked and analog (`AlarmClock`; the analog dial is the shared `shared/clock/AnalogClock`).
  Controls are pills, slide-to-stop (`SlideToStop`) and a round
  pulsing button (`AlarmControls`); with a QR code set, Stop becomes "Scan to dismiss" in all three
  (`StopAction`). `AlarmScreenLayout` measures the logo and the controls first and scales the clock
  to what is left (`planAlarmLayout`, pure and tested), so the buttons are never pushed off a short
  screen. The alarm screen is always drawn in the dark scheme. The settings page shows the real
  `AlarmScreen` scaled into a small frame, saves every choice at once, and "Preview full screen"
  opens `AlarmActivity` with `PREVIEW_EXTRA_KEY`, which never binds `AlarmService`, never sets
  the lock-screen flags and just closes on Stop/Snooze (`AlarmScreenSourceTest`).
- **`AlarmActivity`**: A full-screen, edge-to-edge activity shown when an alarm triggers. It provides
  the UI for dismissal (including QR scanning) and snoozing, and blocks system navigation until
  handled. Its look comes from the user's `AlarmScreenStyle` (see "Alarm screen look").
- **`NightClockView`**: A dedicated fullscreen bedside mode with immersive UI, adaptive scaling for
  various screen sizes, and gesture-based dimming controls.
- **`SettingsView`**: A standalone, single-page screen for all app preferences and permissions,
  built from grouped sections (`SettingsSection` / `SettingsRow` in `shared/components/`). A
  Reliability section holds the permission rows, an "Alarm screen" row opens the alarm look page
  (`HomeDestination.ALARM_SCREEN`, Back returns to Settings), and an About row opens the About
  sheet (version, links, licenses).
  Tiles sit on `surfaceContainer` (`surfaceContainerHigh` inside sheets) and secondary buttons use
  `secondaryContainer`; colours always come from `MaterialTheme.colorScheme`, never hard-coded
  (guarded by `ThemeUsageSourceTest`). `SettingsRow` is a plain `Row` rather than a `ListItem` so
  its content stays vertically centred for any number of text lines.
- **`MainActivity`**: The primary entry point. It redirects to `AlarmActivity` while an alarm is
  ringing, hosts the first-run onboarding, and otherwise hosts the `HomeScreen`.
- **`ScannerActivity`** (`ui/qr_scanner/`): Scans QR codes. A Compose screen (`ScannerScreen`: dimmed
  scrim, rounded cutout, primary-colour corner brackets, close and torch side by side below the
  cutout, and a Google Pay style bottom sheet saying any QR code or barcode can be scanned (one plain line); the
  claim holds because the decoder has no format filter, guarded by `QrScanLaunchSourceTest`) around zxing's camera view and `CaptureManager`. `ScanFrame` (pure, tested) is the single
  source of the cutout: the overlay draws it and `ScannerBarcodeView` decodes exactly that square.
  Both launch points (`AlarmScreen`, `QRCodeManagerSheet`) go through `rememberQrScanLauncher`,
  which asks for the camera before the scanner opens (toast on denial, a dialog to app settings
  once Android stops asking).

### Data Flow

1. **Scheduling**: User sets an alarm in `HomeScreen` -> `AppAlarmManager` schedules an exact alarm
   and updates `AppPreferences`.
2. **Triggering**: `AlarmManager` triggers `AlarmService` via a `PendingIntent`.
3. **Action**: `AlarmService` starts in the foreground, plays sound, and launches `AlarmActivity` (
   if the screen is on or via full-screen intent).
4. **Dismissal**: User interacts with `AlarmActivity` -> `AlarmService` is stopped ->
   `AppAlarmManager` may reschedule (for daily sleep alarms).

## Technology Stack

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose with Material 3
- **Image/Barcode**: ZXing (for QR code scanning)
- **Serialization**: Gson (with custom `UriTypeAdapter`)
- **Minimum SDK**: 26 (Android 8.0)
- **Target SDK**: 35 (Android 15)

## Development Guidelines

### State Management

- Use `AppPreferences` for all persistent settings. Avoid direct `SharedPreferences` access
  elsewhere.
- When adding new settings, add a property to `AppPreferences` with appropriate getters and setters.

### UI & Styling

- All UI should be built using Jetpack Compose.
- Follow the established theme in `ui/theme/`.
- Use the shared components in `shared/components/` for consistency.
- **Immersive Mode**: Full-screen views like the Night Clock utilize `WindowInsetsControllerCompat` to hide system bars and `FLAG_KEEP_SCREEN_ON` to prevent timeouts.
- **Adaptive Scaling**: Use `BoxWithConstraints` and dynamic scale factors to ensure UI elements scale elegantly from small phones to large tablets. The alarm screen instead fits its clock to the space the logo and buttons leave (`AlarmScreenLayout`).
- **Touch in previews**: A scaled, non-interactive preview must not consume pointer events (that
  made swatches untappable and blocked scrolling); an empty `pointerInput` overlay stops the
  content below from reacting while events still reach the parent
  (`AlarmScreenSettingsViewSourceTest`).
- **Android decoder**: `BitmapFactory.decodeStream` returns null with `inJustDecodeBounds`; read the
  size from the options (`AlarmImageStoreSourceTest`).

### Alarm Logic

- Always use `AppAlarmManager` for scheduling or cancelling alarms to ensure consistent behavior.
- **Vibration**: `AlarmService` manages repeating vibration patterns based on the user's selected mode (None, Light, Heavy).
- **Enforcement**: Active alarms are tracked globally; if the app is opened while an alarm is ringing, it automatically redirects to the `AlarmActivity`.

### Coding Conventions

- **Naming**: Use descriptive names. Receivers should end in `Receiver`, Services in `Service`,
  Activities in `Activity`, and Compose functions should be UpperCamelCase.
- **Threading**: Use `prepareAsync()` for `MediaPlayer` and handle service starts carefully to avoid
  blocking the main thread.
- **Permissions**: First-run permission prompts live in the onboarding flow. Settings → Reliability
  and the Home app bar chip are the way back to them later. Permission checks and settings intents
  are shared helpers in `core/extensions/ContextExt.kt`.

## Project Structure

- `app/src/main/java/app/morning/glory/`
    - `core/`: Core logic (audio, notifications, services, utilities).
    - `shared/`: Reusable Compose components.
    - `ui/`: Feature-specific screens and UI logic.
- `app/src/main/res/`:
    - `raw/`: Default alarm sounds.
    - `drawable/`: Vector and bitmap assets.
    - `values/`: Strings, themes, and colors.

## Future Roadmap

- **NFC Support**: Implementing NFC tag scanning as an alternative dismissal method.
