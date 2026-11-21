# Onboarding, ringtone fix, settings restyle and About — design

Date: 2026-11-21 · Status: **awaiting approval** · Size: small-to-medium. Three pieces, built and
committed separately in this order: ringtone fix → settings restyle + About → onboarding.

## Intent

1. **Ringtone fix.** The built-in "Acoustic Guitar (Default)" sound cannot be removed and is always
   in the random pool, so someone who doesn't want it still hears it. It must be removable whenever
   another sound exists, and come back when the last other sound is removed.
2. **Settings restyle.** Make the Settings page feel like Metrolist's Settings (the user's
   reference) while keeping Morning Glory's own look: dynamic colour, our fonts, primary-tinted icons.
3. **About.** Add an "About Morning Glory" entry, modelled on Metrolist's "About" (links, licenses).
4. **Onboarding.** A first-run flow like Metrolist's: a welcome page, then one permission per page.
   Reference flow (Metrolist clone, fresh install): Welcome → Sentry opt-in → Notifications →
   Language → Playback → All set. Each step: icon, "Step n of N", big title, one line of text, back
   arrow + two buttons at the bottom.

## Goals / non-goals / anti-goals

Goals: the four items above; every user-visible change in the ringtone sheet animates.

Non-goals: Metrolist's Sentry / language / Cast / login steps (nothing to map to); settings
sub-pages or a settings search bar; new colours or fonts; billing or Pro gating (see
`docs/superpowers/plans/2026-11-18-play-store-pro-release.md`, untouched); any change to alarm
scheduling.

Anti-goals (a failure even if it "works"):
- The alarm fails to ring, or rings silently, because the sound pool is empty or points at a deleted
  sound.
- Onboarding delays or hides a ringing alarm. `MainActivity`'s redirect to `AlarmActivity` already
  runs first and must stay first.
- A user who taps "Not now" in onboarding has no way back except system settings.

## Constraints

- Compose BOM 2024.09.00 → Material 3 1.3.0 and foundation 1.7: `LargeTopAppBar`,
  `exitUntilCollapsedScrollBehavior` and `Modifier.animateItem()` exist; Material 3 *Expressive*
  does not. **No new dependencies**: the welcome shape is drawn on a Compose `Canvas`.
- `minSdk` 26: notification permission checks are API 33+, full-screen-intent special access is
  API 34+. Steps that don't apply to the running Android version are never shown.
- `GEMINI.md` conventions: persistent state goes through `AppPreferences`; shared components in
  `shared/components/`.

## Approaches considered

**Ringtone state.**
- **A. Stored "default hidden" flag + one resolver (chosen).** One new pref; one place decides which
  sounds exist and which plays; the alarm service and the sheet both read it. No data migration.
- B. Move the default into the stored list as a normal entry. Uniform UI, but needs a migration of
  existing users' selection and list, and stores a build-dependent resource id in JSON.
- C. Hide the row in the UI only. Rejected: the service would still add the default to the random
  pool and fall back to it, so it would still ring.

**About placement.** The user left it open. **Chosen: an "About Morning Glory" row in an About
section at the bottom of Settings, opening a bottom sheet** (same pattern as QR Code and Ringtones;
keeps Settings a single page). Rejected: inline content at the bottom of the page, which would push
the version/GitHub footer into a long list.

**Onboarding host.** One sensible way: gate inside `MainActivity.setContent` (flag false →
`OnboardingScreen`, else `HomeScreen`). A separate activity would add a manifest entry and
back-stack handling for nothing.

## Design

### 1. Ringtones (how it is handled in code)

New pref `defaultRingtoneHidden` (default `false`) in `AppPreferences`, with a change-listener key.
New `core/audio/RingtonePool.kt` is the **only** place that decides what sounds exist and what plays.
Its decision rules are pure functions with no Android types (generic over the sound's id), so they
are JVM-unit-testable; thin wrappers bind them to `Context` and `AppPreferences`.

Read rules:
- `visible` = saved sounds only if (`hidden` AND saved is non-empty); otherwise default + saved.
  Because it is derived, the default is always present when nothing else is, even if the flag is stale.
- `effectiveSelection` = stored selection if it is in `visible`, else `visible.first()`. A stored
  selection that points at a removed sound, or at a stale default resource id after an app update,
  safely degrades instead of ringing the wrong thing. No migration needed.
- Alarm pick: randomize on → `visible.random()`; off → `effectiveSelection`. `visible` is never empty.

Write rules:
- Hide default: only if saved is non-empty. Sets the flag; if the default was selected, select
  `saved.first()`.
- Remove a saved sound: if it was the selection, select `visible.first()` of what remains. If the
  list is now empty, clear the flag and the selection, so the default returns and is selected.
- Add a sound: never touches the flag or the selection.

Callers: `AlarmService.playAlarmSound()` (`AlarmService.kt:124-130`, which today hardcodes
`list + default` and `?: default`) calls the resolver. `RingtoneManagerSheetBody` renders `visible`
as **one** `LazyColumn` list keyed by URI, with `Modifier.animateItem()` on every row, so removing
and restoring the default fades and slides exactly like any other sound. The default row is wrapped in
`SwipableItem` only when saved is non-empty (`SwipableItem` gains an `enabled` parameter), so it can't
be swiped away while it is the only sound. The hint reads "Swipe to remove a sound" whenever saved
is non-empty. Existing users: flag defaults to `false`, so nothing visible changes until they remove
something.

### 2. Settings (single page)

`LargeTopAppBar` with a collapsing title. Four sections with accent-coloured labels; rows in a
section form one rounded group (large outer corners, small inner corners, small gap):

| Section | Rows |
|---|---|
| Alarm | Ringtones (sheet) · Vibration · QR code lock (sheet) |
| Snooze & wake check | Snooze limit · Snooze duration · Wake check time |
| Reliability | Notifications · Full-screen alarm · Battery optimization |
| About | About Morning Glory (sheet) |

Dropdown rows show the current value in the accent colour plus a chevron inline (replacing today's
tinted value chip) and keep their popup menu. The four near-identical dropdown tiles in
`SettingsView.kt` collapse into one generic row. **Reliability moves to the top of the page while any
of its rows still needs attention, and sits above About otherwise** (today's battery-tile behaviour,
generalised). The Notifications and Full-screen rows reuse the status check from onboarding and show
"Allowed" or "Allow". Colours, fonts and icon tint are unchanged. `OptionsTile` stays as is for the
two sheets unless reuse is free.

### 3. About sheet

App icon, name, "Version {versionName} ({versionCode})" and a one-line description. Rows: Source
code (the existing GitHub URL), Report an issue (`/issues` on it), License — GNU GPL v3 (`LICENSE` on
GitHub). A short "Open-source libraries" list: Jetpack Compose / AndroidX, ZXing Android Embedded,
Gson (all Apache-2.0); the bundled fonts only after the builder confirms their licence from the font
files. **No author or credit line** unless the user supplies the text. This replaces today's
GitHub-icon-plus-version footer.

### 4. Onboarding

`OnboardingScreen` (`ui/onboarding/`) swaps steps with `AnimatedContent` slides. The decorative
welcome shape is a slowly rotating rounded flower on a `Canvas`.

| Step | Shown when | Buttons | Does |
|---|---|---|---|
| Welcome | always | Begin setup | — |
| Notifications | API ≥ 33 and not granted | Not now / Allow | runtime request |
| Full-screen alarm | API ≥ 34 and `!canUseFullScreenIntent()` | Not now / Allow | opens `ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT` |
| Battery | not ignoring optimizations | Not now / Allow | existing `requestIgnoreBatteryOptimizations()` |
| All set | always | Finish | sets the flag |

- "Step n of N" counts only the steps that apply, fixed when onboarding starts.
- Allow, then advance when the request returns (on resume for the two settings pages), whatever the
  outcome. No nagging.
- `onboardingCompleted` in `AppPreferences`, set only on Finish; killing the app mid-way restarts it.
- **If no permission step applies at launch, onboarding is skipped** and the flag is set. Fresh
  installs always see it (battery is not exempt by default); upgraders who already granted everything
  never do.
- The unconditional `requestNotificationPermission()` in `MainActivity.onCreate` is removed; the
  onboarding step replaces it.
- Back arrow and system back step backwards; back on Welcome exits.
- Copy (draft, builder may polish): Notifications "Your alarm needs notifications to wake you and
  show the dismiss screen." · Full-screen "Let the alarm open its full screen over your lock screen."
  · Battery "Stop the system from delaying your alarm to save power." · All set "Set a sleep or nap
  alarm from the home screen. You can change any of this later in Settings."

## Decisions: the user's vs my calls

The user decided: the three pieces and their order; onboarding mirrors Metrolist (welcome →
permissions); single-page Settings; an About like Metrolist's, placement left to me.

My calls (strike any): Welcome → Notifications → Full-screen → Battery → All set; no Camera step
(zxing's `CaptureManager` asks on first scan); "Not now / Allow" wording instead of No / Yes; skip
onboarding when nothing needs granting; Settings rows for Notifications and Full-screen (the way back
after "Not now"); section names and grouping; no author line in About; `GEMINI.md` updated (not
`README.md`); the Canvas flower in place of Metrolist's Expressive shape and no pause button.

## Left to the builder

Corner radii, gaps, animation specs and durations, icon choices, the exact `SwipableItem` API, file
split inside `ui/onboarding/`, final copy.

## Verification

JVM unit tests for the pure ringtone rules (every write rule above; random and non-random picks; an
empty or stale selection) and for the onboarding step list. `./gradlew assembleDebug` and the unit
tests must pass. I will not install a build on the phone without asking: it replaces the installed
Morning Glory.
