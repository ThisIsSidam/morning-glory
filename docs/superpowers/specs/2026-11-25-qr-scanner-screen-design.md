# QR scanner screen redesign: design

Date: 2026-11-25. Status: approved by the user in conversation.

## Intent and why
The QR scanner (`ScannerActivity`, used for "Scan to Dismiss" on the alarm screen and "Scan QR Code" in the QR code manager sheet) has two problems:
1. On first run the camera permission is requested after the screen has opened, so the screen shows a "permission not allowed" state and closes.
2. The viewfinder is a sharp-cornered rectangle with hard-coded colours. The user wants something like Google Pay's scanner, in the app's own theme.

## Goals
- Ask for CAMERA permission before the scanner opens, from both launch points, via one shared helper.
- Rounded-corner square cutout in the upper part of the screen, as in Google Pay.
- Close (left) and torch (right) buttons below the cutout, around mid-screen.
- All colours come from `MaterialTheme.colorScheme` roles.

## Non-goals / anti-goals
- No "upload from gallery" button, no scan history, no multicolour brackets.
- Do not change how results are returned (`ScanContract` and `ScanOptions` stay) or the alarm-dismiss logic.
- Do not break scanning over the lock screen (activity keeps showWhenLocked/turnScreenOn).

## Constraints
- zxing-android-embedded 4.3.0 is the decoder and stays.
- Theme rule: no hard-coded colours.
- The visible cutout must equal the decoded region.

## Approaches considered
1. **Keep zxing decoder, draw overlay and controls in Compose (chosen).** Fits the theme rule; buttons are plain Compose.
2. Keep XML and subclass `ViewfinderView`. Smaller, but XML cannot read Material 3 colour roles without a theme-attribute workaround.
3. Replace zxing with CameraX + ML Kit. New dependency and decoder rewrite; too large.

## Design
- **Permission:** a shared helper (composable/launcher wrapper) requests CAMERA first, then launches the scanner. Used by `AlarmScreen.ScanQRButton` and `QRCodeManagerSheet.AddNewQRCode`. On denial the user stays on the previous screen and sees a short message. If permanently denied (the system will no longer show the dialog), the message offers an "Open settings" shortcut to the app's settings page.
- **Cutout position:** roughly square, centred, with its top at 17% of the screen height (moved down from 12% at the user's request). The decoded region is moved to match, via a custom framing rect on zxing's camera view (override of `CameraPreview.calculateFramingRect`, to be confirmed against 4.3.0 in the plan).
- **Overlay:** scrim is the theme scrim colour at partial alpha, with a rounded-rect hole. Primary-colour corner brackets sit just outside the hole.
- **Controls:** circular close and torch buttons side by side, centred horizontally (32dp apart), just below the cutout; the close button is alone and centred when the device has no flash. The torch shows an on-state when lit.
- **Bottom sheet:** a rounded `surfaceContainerHigh` sheet at the bottom of the screen with a handle bar, the title "Scan any QR code or barcode" and a line "QR code • Barcode • Data Matrix • Aztec • PDF417". This is true because `ScanOptions.ALL_CODE_TYPES` is null, so zxing 3.4.1's `MultiFormatReader` tries every reader (QR, Data Matrix, Aztec, PDF417, MaxiCode and all 1D barcodes); the copy must change if a format filter is ever set.
- **Activity:** `ScannerActivity` stays registered in the manifest with its current flags; its content becomes Compose hosting zxing's camera view. Haptic feedback on success is kept.

## Left to the builder
Exact cutout size and offset, bracket stroke/length, corner radius, scrim alpha, message wording, and the helper's name and location. Match existing app conventions.
