# Steps dismiss lock

**Status (2026-11-27):** all parts built, uncommitted. 284 JVM tests pass, lint 0 errors, `.dev` build installed on the phone and seen there: Dismiss lock page (Steps, QR, Off), Measure sheet (waiting state), Steps and QR alarm screens (waiting state), Alarm screen settings (Background only). NOT yet seen on a phone: the trail while really walking, the Measure count climbing, the goal reached ("Good morning" then the alarm stops), the sensor-failure and permission-refused paths, a real ringing alarm with the screen off.

Designs were reviewed on the visual companion (final page `lock-final.html`, five rounds). Decisions:

- One lock at a time: **Off / QR code / Steps** (`LockMode`). A saved QR code is kept when the user switches to Steps. An install from before the setting existed keeps its lock: a saved code means QR.
- Sleep alarms only, like the QR lock.
- Steps: goal 10..100 (default 30, about 0.7 m a step), needs the Physical activity permission (`ACTIVITY_RECOGNITION`, Android 10+) and a step sensor (detector, else counter). The Steps choice is hidden when the phone has no step sensor. If the permission is off or the sensor fails the alarm screen shows a note and a plain **Stop** (the lock never traps the user).
- Counting lives in `AlarmService` so it survives the screen turning off. Snoozing stops the service, so the count restarts when the alarm rings again.
- Reaching the goal silences the alarm, shows "Good morning" for a moment, then stops it.
- **Measure the steps** (sheet on the Dismiss lock page): counting starts when the sheet opens, the button is greyed until 10 steps, "Stop and use N steps" uses the **exact** count (no rounding), capped at 100.
- Alarm screen: the **look is fixed** (digital clock, button pills). Settings → Alarm screen keeps only Background. `ClockStyle`, `ControlsStyle`, the stacked/analog clocks, slide-to-stop, round controls and the `alarm_clock` / `alarm_controls` prefs are removed. **Snooze is the quiet tonal button on every alarm screen.**
- QR alarm screen: as committed (no illustration). Steps alarm screen: a fading trail of footprints that slides one print per step, with the count a little below the trail's middle (`StepTrailGeometry.COUNT_CENTRE` 0.62: first at the centre, then 0.75 which was too low and left nothing under the number), the fade clearing the ground around it and a faint tail of prints below.
- Settings → "QR Code" row becomes **Dismiss lock**, a full page (no alarm-screen preview): the segmented Off/QR/Steps row, then the existing "Saved QR Codes" content for QR, or the steps goal, Measure and the permission row for Steps.

## Parts

1. [x] Core, pure and tested: `LockMode`, `StepGoal`, `AlarmLock` (+ `StepsAvailability`), `StepTally`.
2. [x] Preferences: `lockMode`, `stepGoal`; style loses clock and controls.
3. [x] Remove the clock/controls choices and their code and tests.
4. [x] `StepTrail` + steps panel; alarm layout gets a middle slot.
5. [x] `AlarmScreen`, `AlarmActivity`, `AlarmService` wired to the lock.
6. [x] Dismiss lock page, Measure sheet, permission request, Settings row, navigation.
7. [x] Manifest: `ACTIVITY_RECOGNITION`, optional step-sensor features.
8. [x] Docs (GEMINI.md), build, tests, lint, check on the phone's `.dev` build.
