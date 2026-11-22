# Welcome page: half a clock peeking in from the top right

Status: approved by the user on 2026-11-22 (short design, small change).

## Intent and why

The onboarding welcome page needs a calmer, more on-brand visual than the turning flower. The user
explored twelve-dot drip animations first (not chosen), then asked for: about half of an analog clock
peeking in from the top right, its hands ticking, with the app logo sitting alone at the top left.
They picked the "Quiet dial" variant of three mockups and asked for it to sit a little further left
so more than half the dial shows.

## Goals

- Replace `MorningGloryBloom` on `WelcomePage` with the clock and the logo.
- Hands show the phone's real time, the second hand ticking once a second.
- Every colour comes from `MaterialTheme.colorScheme`.

## Non-goals and anti-goals

- No clock hands over the logo, no pivot-in-clover variants (already ruled out).
- No numerals (that was variant B), no outline-only dial (variant C).
- No new dependencies, no change to the other onboarding pages or to the launcher icon.
- Anti-goal: a busy page. The clock must stay quiet next to the title.

## Constraints

- Compose `Canvas`, Material 3 roles only. `ThemeUsageSourceTest` must stay green.
- Pure geometry and timing in a function with a JVM unit test written first (like `petalRadius`).
- Respect "animations off" in system settings: static face at the current time.
- Do not install over or clear the real app. Dev builds are `.dev` only.

## Approaches considered

1. **Compose `Canvas` drawing (chosen).** Same technique as the flower today, takes theme colours and the real time directly, no dependency.
2. Vector or animated drawable asset. Cannot take theme colours or the real time.
3. Lottie-style asset. Adds a dependency, same colour problem.

## Design

- **Layout:** logo top left (16 dp in, about 46 dp, bare logo drawn in `primary`). Clock radius about
  112 dp, centre about 28 dp inside the right edge and 84 dp down, so a bit more than half of the dial
  shows. Title, body and "Begin setup" stay at the bottom as now. The flower is removed.
- **Face:** `surfaceContainer` disc, 60 tick marks (every fifth longer and thicker, in
  `onSurfaceVariant`, the rest in `outline`), no numerals.
- **Hands:** hour and minute in `onSurface`, second in `tertiary`, hub in `primary` with a small
  background-coloured centre. Approximate lengths: hour 50, minute 76, second 96 (of 112).
- **Motion:** the second hand steps once a second with a small overshoot bounce (about 1.8 degrees,
  settling within 0.3 s); minute and hour hands advance continuously from the real time. The clock
  slides in from the right and fades in over about 1.8 s, then the text fades in as it does today.
- **Reduced motion:** static face at the current time, no slide, no ticking.
- **Logo:** the app's four-clover logo drawn in `primary`, not the white `AppIconBadge` tile
  (builder's call, flagged to and accepted by the user).
- **Time source:** the device clock, read on each frame tick. Hand angles come from a pure function.

## Left to the builder

- How to draw the logo in a Canvas (reuse of the foreground bitmap tinted with `primary`, or a
  vector path from the icon geometry in `docs/handoff/tools/gen_v4.py`).
- Exact dp values and the bounce easing, within the figures above.
- Naming and file layout inside `ui/onboarding/`. Update `GEMINI.md` if the welcome page description changes.

Mockup source: `docs/handoff/tools/gen_onb4.py` (variant "quiet", then shifted left in v2).
