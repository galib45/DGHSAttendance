# Visual QA

Device: Android emulator `Medium_Phone` (Android 36.1, Google Play, x86_64), 1080×2400, 420 dpi.
Build: debug build of the working tree on 2026-12-10 (about 23:21).

Screenshots were taken with `adb shell screencap`. They are not stored in the repo. Logged-in
screens could not be captured (no HRM account), so this file covers the login screen only so far.
The accessibility details are in `ACCESSIBILITY_AUDIT.md`.

## Screen inventory

| Screen | Reached? | Result |
|---|---|---|
| Splash ("Verifying session") | Briefly, on cold start | Not captured |
| Login: cold start, online | Yes | Layout correct: title, two outlined fields, full-width button. No clipping. |
| Login: empty submit | Yes | "Required" shown inside each field (supporting text). |
| Login: typing with keyboard open | Yes | Keyboard covers the lower half. Button is hidden while typing, so Done submits. |
| Login: rejected credentials | Yes | Snackbar "Could not log in. Check your HRM email and password." Shown above the keyboard. |
| Login: offline cold start | Yes | Snackbar "No internet connection. Please check your network." |
| Login: font scale 2.0 | Yes | Fits; no clipping. |
| Login: light theme | Yes | Correct; contrast in `ACCESSIBILITY_AUDIT.md`. |
| Login: landscape | No | Emulator stayed in portrait. Not verified. |
| Home | No | Needs an account |
| Individual search | No | Needs an account |
| Individual report | No | Needs an account |
| Daily summary | No | Needs an account |
| Facility report | No | Needs an account. The Duration column was removed in code and covered by a unit test. |

## Defects found and fixed in this session

| # | Screen | Defect | Fix | Verified |
|---|---|---|---|---|
| V1 | Login | Failed login showed nothing | Shows a message | Screenshot |
| V2 | Login | Failed login with a 4xx showed "Request failed with code 403" | Shows the credentials message | Screenshot |
| V3 | Login | Offline start gave no feedback | Shows the network message | Screenshot |
| V4 | Login | Done key did nothing; keyboard hid the button | Done submits | Screenshot with snackbar |
| V5 | Login | Snackbar hidden behind the open keyboard | `imePadding()` on the snackbar | Screenshot with keyboard open |
| V6 | Login | Password toggle label never changed | "Show" / "Hide" | UI dump |
| V7 | Login | Field errors not attached to fields | `supportingText` | UI dump |
| V8 | Splash | After logout, splash never resolved | Logout goes to Login | Build only (not exercised on device) |
| V9 | Facility report | Empty "Duration" column | Column removed | Unit test and code (not seen on screen) |

## Responsive and theme checks

- Phone portrait 1080×2400: login checked.
- Font scale 1.0 and 2.0: login checked.
- Light and dark: login checked.
- Landscape, tablets, other densities, and logged-in screens: not checked.

## Interaction checks

- Typed both fields, tapped Login: works.
- Keyboard Done: works (after V4).
- Show/hide password: works.
- Airplane mode on a cold start: shows the network message.
- Back navigation, rotation, process death, and resume on logged-in screens: not tested.

## Remaining visual issues

- Facility report: doubled padding (roadmap A6).
- Snackbar duration is short for long messages (accessibility audit).
- Landscape not verified on the login screen.
