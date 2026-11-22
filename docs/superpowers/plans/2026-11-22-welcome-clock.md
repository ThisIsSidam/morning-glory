# Welcome Clock Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the turning flower on the onboarding welcome page with about half an analog clock peeking in from the top right (hands showing the real time, second hand ticking) and the app logo alone at the top left.

**Architecture:** Pure geometry (hand angles, tick bounce, clock placement) lives in a Compose-free file with JVM tests. A Canvas composable draws the clock from those numbers. `WelcomePage` composes the logo, the clock and the existing text block, and drops the flower code.

**Tech Stack:** Kotlin 2.0.21, Jetpack Compose (BOM 2024.09.00, Material3 1.3.0), `java.time.LocalTime` (minSdk 26), JUnit 4 on the JVM.

**Spec:** `docs/superpowers/specs/2026-11-22-welcome-clock-design.md`. Mockup source: `docs/handoff/tools/gen_onb4.py` (variant "quiet", the v2 shift).

## Global Constraints

- All colours come from `MaterialTheme.colorScheme`. No `Color(0x…)`, `Color.White` etc., no `colorResource`, no `R.color.` in `ui/onboarding` (`ThemeUsageSourceTest.onboardingAndSettingsDeclareNoColours` enforces it).
- No new dependencies. No numerals on the dial. No hands over the logo.
- The logo is the bare launcher foreground (`R.mipmap.ic_launcher_foreground`) tinted `primary`. Do **not** use `AppIconBadge` (white tile) on this page.
- Hands show the device's real local time (`LocalTime.now()`), not a fixed time.
- Animations off in system settings (`Settings.Global.ANIMATOR_DURATION_SCALE == 0`): static face at the current time, no slide, no ticking loop.
- Dial numbers are given in dp at radius 112 and scale by `radius / 112`.
- Device installs: only the `.dev` build (`app.morning.glory.dev`). Never uninstall or clear data of the real `app.morning.glory`.
- Commit messages in this repo use `enhc:` / `fix:` / `feat:` prefixes and end with the `Co-Authored-By` line from the session's attribution reminder. Commits stay on the branch; nothing is pushed or merged.
- Build and test through `docs/handoff/tools/g.sh` (Temurin 21 override). Do not edit `gradle.properties`.

## Review Focus

1. **Second hand across 59 to 0, and noon/midnight.** The hand must not jump backwards when the minute rolls over, and 00:00 and 12:00 put the hour hand at 0. Pinned in Task 1 (`secondHand_isContinuousAcrossTheMinute`, `hourHand_atMidnightAndNoonIsZero`).
2. **Fraction outside 0..1.** A clock read that lands exactly on a second boundary, or a clamped frame time, must not produce a wild angle. Pinned in Task 1 (`tickBounce_clampsItsInput`).
3. **Animations off.** The page must not start the per-frame loop or the slide-in, and must still show a correct static time. Pinned in Task 3 (`WelcomePageSourceTest.welcomeClock_respectsAnimationsOff`) and the Task 3 device check.
4. **Landscape and short screens.** The clock must not run into the title and button. Pinned in Task 1 (`placement_keepsTheClockInTheTopHalf`).
5. **Time keeps moving while the page is open.** The hands must be read from the clock each frame, not captured once at first composition. Pinned in Task 3 (`WelcomePageSourceTest.welcomeClock_readsTheClockEveryFrame`).

---

## File Structure

- Create `app/src/main/java/app/morning/glory/ui/onboarding/ClockGeometry.kt`: pure functions, no Compose imports.
- Create `app/src/test/java/app/morning/glory/ui/onboarding/ClockGeometryTest.kt`.
- Create `app/src/main/java/app/morning/glory/ui/onboarding/WelcomeClock.kt`: the Canvas composable.
- Modify `app/src/main/java/app/morning/glory/ui/onboarding/WelcomePage.kt`: new layout, flower code removed.
- Delete `ui/onboarding/BloomGeometry.kt` and `test/.../ui/onboarding/BloomGeometryTest.kt`.
- Create `app/src/test/java/app/morning/glory/ui/onboarding/WelcomePageSourceTest.kt`.
- Modify `GEMINI.md` (the Onboarding bullet).

---

### Task 1: Clock geometry (pure)

**Files:**
- Create: `app/src/main/java/app/morning/glory/ui/onboarding/ClockGeometry.kt`
- Test: `app/src/test/java/app/morning/glory/ui/onboarding/ClockGeometryTest.kt`

**Interfaces:**
- Produces (all top level, package `app.morning.glory.ui.onboarding`, no Compose imports):
  - `fun hourHandAngle(time: java.time.LocalTime): Float` degrees clockwise from 12.
  - `fun minuteHandAngle(time: java.time.LocalTime): Float`
  - `fun secondHandAngle(time: java.time.LocalTime): Float` includes the tick bounce; may be negative just after a minute starts.
  - `fun tickBounce(fraction: Float): Float` degrees relative to the resting position of the current second.
  - `fun isMajorTick(index: Int): Boolean`
  - `data class ClockPlacement(val radius: Float, val centerX: Float, val centerY: Float)`
  - `fun clockPlacement(width: Float, height: Float): ClockPlacement` all values in the same unit as the inputs (dp).

- [ ] **Step 1: Write the failing tests** in `ClockGeometryTest` (JUnit 4, `assertEquals(expected, actual, 0.001f)`):
  - `hourHand_at0658` : `LocalTime.of(6, 58)` → 209f.
  - `hourHand_atMidnightAndNoonIsZero` : `LocalTime.of(0, 0)` and `LocalTime.of(12, 0)` → 0f.
  - `hourHand_creepsWithMinutesAndSeconds` : `LocalTime.of(15, 30, 30)` → 105.25f.
  - `minuteHand_at0658` → 348f; `minuteHand_at153030` → 183f.
  - `secondHand_restsOnTheSecondAfterTheBounce` : `LocalTime.of(10, 0, 30, 300_000_000)` → 180f; `LocalTime.of(10, 0, 30)` → 174f.
  - `secondHand_isContinuousAcrossTheMinute` : `LocalTime.of(10, 0, 59, 999_000_000)` → 354f, `LocalTime.of(10, 1, 0)` → -6f, and `(-6f + 360f) % 360f == 354f`.
  - `tickBounce_startsOneStepBehind` : `tickBounce(0f)` → -6f.
  - `tickBounce_overshootsThenSettles` : `tickBounce(0.12f)` → 1.8f; `tickBounce(0.30f)`, `tickBounce(0.5f)`, `tickBounce(1f)` → 0f; `tickBounce(0.2f)` strictly between 0 and 1.8.
  - `tickBounce_risesFastAtFirst` : `-6f < tickBounce(0.03f) && tickBounce(0.03f) < tickBounce(0.06f) && tickBounce(0.06f) < 1.8f`.
  - `tickBounce_clampsItsInput` : `tickBounce(-1f)` → -6f; `tickBounce(2f)` → 0f.
  - `majorTicks_areEveryFifth` : `isMajorTick(0)`, `isMajorTick(55)` true; `isMajorTick(1)`, `isMajorTick(59)` false.
  - `placement_onATypicalPhone` : `clockPlacement(360f, 800f)` → radius 112f, centerX 332f, centerY 84f.
  - `placement_keepsTheClockInTheTopHalf` : for sizes (360,800), (320,480), (800,360), (1280,800), (200,200): `centerY + radius <= 0.5f * height` and `centerX > width - radius` (the dial is cut off by the right edge, not floating free).

- [ ] **Step 2: Run to verify failure**

Run: `docs/handoff/tools/g.sh testDebugUnitTest --tests '*ClockGeometryTest*'`
Expected: compile FAIL, unresolved references.

- [ ] **Step 3: Implement in `ClockGeometry.kt`.**
  - Hour: `(hour % 12) * 30 + minute * 0.5 + second / 120f`. Minute: `minute * 6 + second * 0.1f`.
  - `secondHandAngle`: `6f * second + tickBounce(nano / 1_000_000_000f)`.
  - `tickBounce(f)`: clamp `f` to 0..1, then piecewise: for `f < 0.12`, `t = f / 0.12`, ease-out cubic `e = 1 - (1 - t)^3`, result `-6 + (1.8 + 6) * e`; for `0.12 <= f < 0.30`, `t = (f - 0.12) / 0.18`, smoothstep `e = t*t*(3 - 2t)`, result `1.8 * (1 - e)`; otherwise 0. No Compose easing classes.
  - `clockPlacement`: `radius = min(112f, height * 0.26f)`, `scale = radius / 112f`, `centerX = width - 28f * scale`, `centerY = 84f * scale`.

- [ ] **Step 4: Run tests, expect PASS**

Run: `docs/handoff/tools/g.sh testDebugUnitTest --tests '*ClockGeometryTest*'`
Expected: BUILD SUCCESSFUL, all `ClockGeometryTest` tests pass.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/app/morning/glory/ui/onboarding/ClockGeometry.kt app/src/test/java/app/morning/glory/ui/onboarding/ClockGeometryTest.kt
git commit -m "feat: pure clock geometry for the welcome page"
```

---

### Task 2: The clock composable

**Files:**
- Create: `app/src/main/java/app/morning/glory/ui/onboarding/WelcomeClock.kt`

**Interfaces:**
- Consumes: everything produced by Task 1.
- Produces: `@Composable fun WelcomeClock(radius: Dp, animate: Boolean, modifier: Modifier = Modifier)`. It draws a square of `2 * radius` with the dial centred in it. It does not position itself or slide; the caller offsets it. When `animate` is false it reads `LocalTime.now()` once and draws a static face. When true it re-reads `LocalTime.now()` every frame.

- [ ] **Step 1: Implement `WelcomeClock`** in `WelcomeClock.kt` with a `Canvas`. Colours, all from `MaterialTheme.colorScheme`, read before the `Canvas` lambda:
  - disc `surfaceContainer`; major ticks `onSurfaceVariant`, minor ticks `outline`; hour and minute hands `onSurface`; second hand `tertiary`; hub `primary` with a small centre in `surface`.
  - Dimensions in dp at radius 112, scaled by `radius / 112`: ticks inset 3 from the edge, minor length 5 and width 1.1, major length 11 and width 2.2 (round caps, `isMajorTick(i)`, 60 ticks, tick `i` at `i * 6` degrees); hour hand length 50 width 4.4 tail 8; minute hand length 76 width 3.2 tail 10; second hand length 96 width 1.6 tail 16; hub radius 5, centre dot radius 1.9. Hands are lines drawn with `rotate(angle, pivot = center)`.
  - Time state: `var now by remember { mutableStateOf(LocalTime.now()) }`, and `if (animate) LaunchedEffect(Unit) { while (true) { withFrameNanos { }; now = LocalTime.now() } }`. The `Canvas` reads `now` inside its draw lambda.
  - Angles from `hourHandAngle(now)`, `minuteHandAngle(now)`, `secondHandAngle(now)`. When `animate` is false the second hand uses the resting angle: `6f * now.second`.

- [ ] **Step 2: Compile**

Run: `docs/handoff/tools/g.sh compileDebugKotlin`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/app/morning/glory/ui/onboarding/WelcomeClock.kt
git commit -m "feat: draw the welcome clock on a canvas"
```

---

### Task 3: Wire the welcome page, remove the flower, check on the phone

**Files:**
- Modify: `app/src/main/java/app/morning/glory/ui/onboarding/WelcomePage.kt`
- Delete: `app/src/main/java/app/morning/glory/ui/onboarding/BloomGeometry.kt`, `app/src/test/java/app/morning/glory/ui/onboarding/BloomGeometryTest.kt`
- Test: `app/src/test/java/app/morning/glory/ui/onboarding/WelcomePageSourceTest.kt`
- Modify: `GEMINI.md`

**Interfaces:**
- Consumes: `WelcomeClock(radius: Dp, animate: Boolean, modifier: Modifier)` and `clockPlacement(width: Float, height: Float): ClockPlacement` (dp in and out).
- Produces: `WelcomePage(stepLabel: String, onBegin: () -> Unit)`, unchanged signature (`OnboardingScreen.kt:129` keeps working).

- [ ] **Step 1: Write the failing source test** `WelcomePageSourceTest` (JVM source guards like `AppIconBadgeSourceTest`, reading `File("src/main/java/app/morning/glory/ui/onboarding/…")`):
  - `welcomePage_hasNoFlowerAndNoWhiteTile` : `WelcomePage.kt` contains neither `MorningGloryBloom` nor `AppIconBadge`, and contains `R.mipmap.ic_launcher_foreground`.
  - `welcomeClock_respectsAnimationsOff` : `WelcomePage.kt` contains `ANIMATOR_DURATION_SCALE`.
  - `welcomeClock_readsTheClockEveryFrame` : `WelcomeClock.kt` contains `LocalTime.now()` and `withFrameNanos`, and does not contain `LocalTime.of(`.
  - `bloomGeometry_isGone` : `File(".../BloomGeometry.kt").exists()` is false.

- [ ] **Step 2: Run to verify failure**

Run: `docs/handoff/tools/g.sh testDebugUnitTest --tests '*WelcomePageSourceTest*'`
Expected: FAIL on all four.

- [ ] **Step 3: Rewrite `WelcomePage`.**
  - Outer `BoxWithConstraints(Modifier.fillMaxSize())`. Layers, back to front: the clock, then the existing text `Column`, then the logo.
  - Clock: `val placement = clockPlacement(maxWidth.value, maxHeight.value)`; `WelcomeClock(radius = placement.radius.dp, animate = animate)` offset with `Modifier.offset(x = (placement.centerX - placement.radius).dp, y = (placement.centerY - placement.radius).dp)` plus `graphicsLayer { translationX = (1f - clockReveal.value) * 80.dp.toPx(); alpha = clockFade.value }`. The clock sits behind the status bar (not inside `systemBarsPadding`).
  - `animate` comes from a private `@Composable animationsEnabled(): Boolean` reading `Settings.Global.getFloat(LocalContext.current.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f`, remembered. When false, `clockReveal` and `clockFade` start at 1 (no slide, no fade).
  - Reveal when animating: `clockReveal` 0→1 over 1800 ms with `CubicBezierEasing(0.2f, 0.7f, 0.3f, 1f)`, `clockFade` 0→1 over 1200 ms. The existing `textReveal` animation (900 ms delay, 1600 ms) stays as it is; when animations are off it also starts at 1.
  - Logo: `Image(painterResource(R.mipmap.ic_launcher_foreground), contentDescription = null, colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary), modifier = Modifier.systemBarsPadding().padding(start = 16.dp, top = 8.dp).size(78.dp))` (the art fills 64/108 of the image, so it shows at about 46 dp). Fades in with `clockFade`.
  - The text `Column` keeps its content, spacing and `systemBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp)`, aligned `Alignment.BottomCenter` of the box (no weighted top `Box` any more).
  - Delete `MorningGloryBloom`, `lobedPath`, `drawGlow`, the `PETALS`, `PETAL_DEPTH`, `OUTLINE_POINTS` constants and the imports they leave unused. Delete `BloomGeometry.kt` and `BloomGeometryTest.kt`.

- [ ] **Step 4: Update `GEMINI.md`.** In the Onboarding bullet (line 26) say the welcome page draws half an analog clock (`WelcomeClock`, real time, geometry in `ClockGeometry.kt`) beside the logo, instead of any flower wording.

- [ ] **Step 5: Run the whole suite and build**

Run: `docs/handoff/tools/g.sh testDebugUnitTest assembleDebug`
Expected: BUILD SUCCESSFUL; all unit tests pass, including `ThemeUsageSourceTest`, `AppIconBadgeSourceTest`, `HomeDestinationTest` and the new tests.

- [ ] **Step 6: Install the `.dev` build and look at it**

Run: `adb devices` (the phone `10BG120QYL009DZ` must be listed), then `adb -s 10BG120QYL009DZ install -r app/build/outputs/apk/debug/app-debug.apk`. To see the welcome page again, `adb -s 10BG120QYL009DZ shell pm clear app.morning.glory.dev` (the `.dev` package only), then launch it. Check, and report to the user what you saw: logo top left, about half a clock at the top right, second hand ticking once a second with a small bounce, hands match the phone's time, text and button unobstructed, light and dark theme, rotate to landscape (clock must not cover the title or button), and with system animations off (Developer options, animator duration scale off) the face is static.
Expected: all of the above hold; anything else is reported rather than hidden.

- [ ] **Step 7: Commit** (the spec and this plan go in with it; the handoff folder and the Play Store plan stay untracked)

```bash
git add app/src/main/java/app/morning/glory/ui/onboarding app/src/test/java/app/morning/glory/ui/onboarding GEMINI.md docs/superpowers/specs/2026-11-22-welcome-clock-design.md docs/superpowers/plans/2026-11-22-welcome-clock.md
git commit -m "enhc: welcome page shows half a ticking clock beside the logo"
```
