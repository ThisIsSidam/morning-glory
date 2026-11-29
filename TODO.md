# TODO

Open items from the alarm-reliability work (branch `fix/alarm-reliability`, 2026-11-28).
What was done and proven on the phone is in the commit message; this file is only what is left.

## Alarm reliability

- [ ] **Alarm after a reboot before the first unlock.** If the phone restarts overnight and nobody
  unlocks it, the alarm does not ring: `BOOT_COMPLETED` only arrives after the first unlock. The fix
  is to move the preferences the alarm needs (`app_prefs`) to device-protected storage, migrate the
  existing file, and also handle `LOCKED_BOOT_COMPLETED` in `BootReceiver`. AOSP's clock does this.
  Needs a real test: reboot the phone and leave it locked past the alarm time.
- [ ] **Android 17 audio hardening.** `dumpsys audio | grep AudioHardening` on the phone (Android 16)
  logs "background playback would be muted", "focus request would be ignored" and "volume control
  would be ignored" for the app on every ring, in log-only mode (alarms still ring). Android 17
  enforces it for apps targeting API 37. The documented exemption is the exact-alarm permission plus
  `USAGE_ALARM` audio, which the app has, but the flag appears anyway. Re-check on Android 17 (or with
  `adb shell cmd audio set-enable-hardening enable`) before targeting 37. If alarms get muted,
  consider a different foreground service type or media3's `MediaSessionService`. The volume boost
  and audio focus request may also be ignored under enforcement.
- [ ] **Recommend battery exemption.** The phone's Reliability section shows Battery Optimization as
  "Allow" (not exempted) and alarms still rang, but vivo is known for killing apps. Consider asking for
  it during onboarding, and pointing at vivo's autostart and high-background-power settings.

## Not tested on a device

- [ ] Real snooze cycle: snooze, open the app, confirm the next ring still reports the right snooze
  count (the fix is covered by a source test, not seen on the phone).
- [ ] A sleep alarm with the Steps or QR lock ringing with the screen off (only Nap alarms were used).
- [ ] The backup path: alarm service refused, system plays the default alarm sound from the
  `alarm_fallback` channel, and the alarm screen starts the service itself.
- [ ] A notification channel deleted in system settings (the service recreates channels before
  `startForeground`; guarded by a source test only).
- [ ] Time zone change and clock change for a daily alarm.
- [ ] A PIN-locked phone: the alarm screen over the lock screen, then dismissing.
- [ ] The "Missed alarm" notification (phone off at alarm time, turned on later).
- [ ] Android 12 / 12L (`SCHEDULE_EXACT_ALARM` path) and Android 8-9.

## Small things noticed

- [ ] The alarm log gets two lines ("restoring ...", "set ... alarm") every time the app opens while
  an alarm is pending. Harmless, but it pushes real events out of the 400-line log sooner.
- [ ] A sleep alarm set less than the wake-check time away (30 min by default) shows the "dismiss if
  you are awake" reminder straight away. That is how it behaved before; decide if it is wanted.
- [ ] vivo does not let apps set the alarm volume below 5, so a volume the user muted below that is
  put back as 5. The log says so; nothing to fix unless it matters.
- [ ] The alarm screen's first tap right after the screen is re-created can be swallowed (seen once
  while testing); the second tap worked. Not reproduced.

## Release (older, still open)

- [ ] v1.2.0 is built and signed with the new release key but not published. Back up the keystore and
  its password first. Users of v1.0 and v1.1 have to uninstall once because the signing key changed.
