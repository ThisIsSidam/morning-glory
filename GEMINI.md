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
  the logo top left and about half an analog clock peeking in top right (`WelcomeClock`, real
  device time, one-second ticking second hand; hand angles and placement are pure and tested in
  `ClockGeometry.kt`; static when system animations are off). `OnboardingPlan` (pure,
  JVM-tested) decides the pages from a `PermissionSnapshot`; if nothing is missing it is skipped.
  Completion is stored in `AppPreferences.onboardingCompleted`.
- **`AlarmActivity`**: A full-screen, edge-to-edge activity shown when an alarm triggers. It provides
  the UI for dismissal (including QR scanning) and snoozing, and blocks system navigation until
  handled.
- **`NightClockView`**: A dedicated fullscreen bedside mode with immersive UI, adaptive scaling for
  various screen sizes, and gesture-based dimming controls.
- **`SettingsView`**: A standalone, single-page screen for all app preferences and permissions,
  built from grouped sections (`SettingsSection` / `SettingsRow` in `shared/components/`). A
  Reliability section holds the permission rows, and an About row opens the About sheet (version,
  links, licenses).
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
- **Adaptive Scaling**: Use `BoxWithConstraints` and dynamic scale factors to ensure UI elements scale elegantly from small phones to large tablets.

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

- **Custom Images**: Allowing users to set a custom background for the `AlarmScreen`.
- **NFC Support**: Implementing NFC tag scanning as an alternative dismissal method.
