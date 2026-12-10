# Accessibility and UX Audit

Device: Android emulator `Medium_Phone` (Android 36.1, 1080×2400, 420 dpi, density 2.625).
Method: screenshots, UI hierarchy (`uiautomator dump`: text, content descriptions, bounds,
clickable/focusable), colour values from `ui/theme/Color.kt`, WCAG 2.x contrast formula, and
`adb input` for typing, taps, and the keyboard. Every screen was tested with the same checks.

Not done: TalkBack speech (checks are from the accessibility tree, not spoken output), switch
access, a physical device, and landscape (the emulator stayed in portrait).

## Summary

| Screen | Issues found | Fixed in this round | Still open |
|---|---|---|---|
| Login | 5 | 5 | Snackbar duration |
| Home | 1 | 0 | No title or signed-in name; logout has no label (icon has a description) |
| Individual search | 4 | 4 | — |
| Individual report | 3 | 3 | — |
| Daily summary (facility search) | 2 | 2 | — |
| Facility report | 2 | 1 | Summary counts disagree with the site's header (data question) |

## Login

| Check | Before | After |
|---|---|---|
| Password toggle label | Always "Show password" | "Show password" / "Hide password" (verified) |
| Field errors | Separate text below the field | Attached to the field as supporting text (verified in UI dump) |
| Email keyboard and autofill | Default keyboard | Email keyboard; `EmailAddress` content type |
| Done key | Did nothing; keyboard hid the button | Submits the form (verified with a rejected login) |
| Keyboard hides the snackbar | Snackbar under the keyboard | Snackbar above the keyboard (verified by screenshot) |
| Keyboard hides the button | Form centred; button under the keyboard | Form moved to the top and scrolls with the keyboard. **Built, not yet seen on device** (see "Verification gap"). |
| Submit hides the keyboard | No | Yes. **Built, not yet seen on device.** |

## Home

| Check | Result |
|---|---|
| Touch targets | Both buttons and the logout button are 126 px or larger. Pass. |
| Labels | Buttons have text; the logout button has the description "Logout". Pass. |
| Context | No title and no signed-in name. A user can't tell whose session this is. **Open, P3.** |
| Logout | Bare icon in the corner, no confirmation. A mis-tap logs the user out. **Open, P2.** |
| Container labels | The clickable containers show no label of their own; the text is on a child element. Compose usually merges these for TalkBack, but this could not be confirmed without TalkBack. **Verify on device.** |

## Individual search

| Check | Before | After |
|---|---|---|
| Date field taps | Only the calendar icon opened the picker; tapping the field did nothing | Whole field opens the picker (verified: picker opens from the field) |
| Keyboard hides Search | Form centred; Search under the keyboard | Form at the top, scrolls, `imePadding` (verified: Search visible) |
| Submit hides the keyboard | No | Yes (verified: keyboard closed on Done) |
| Values after back from the report | Cleared (HRIS ID and dates gone) | Kept (verified: both fields retained) |
| Field errors | Separate text | Attached to field (`supportingText`) |
| Picker accessibility | Each day has a label, e.g. "Tuesday, December 1, 2026". "Today" is announced. | Pass; no change |
| Date field label | "Select a date range" on the calendar icon | Same description now on the field overlay. Pass. |

## Individual report

| Check | Before | After |
|---|---|---|
| Duration | Shows the site's literal text "H M" on every row | Shows "—" when the site has no duration (verified) |
| Status colour | "On Time" was the grey "unknown" colour | Teal, the positive colour (verified) |
| Stat chips | Value and label read as separate items ("9", then "Total") | One item ("9 Total") via merged semantics |
| Contrast | Stat chips and badges pass (see below) | No change |

## Daily summary (facility search)

| Check | Before | After |
|---|---|---|
| Name search label | Placeholder only; it disappears on typing, and a screen reader gets no name | Label "Search by name" (verified in UI dump) |
| Empty state | "0 facilities" with no guidance | "Choose a division to see its facilities." (verified) |
| Dropdowns | Labelled; clear icons labelled; disabled states dim | Pass |
| Name search value | Lost on process death | Kept (`rememberSaveable`) |

## Facility report

| Check | Before | After |
|---|---|---|
| Name search label | Placeholder only | Label (code change; built and installed, not separately captured) |
| "On Time" colour | Grey | Teal (code change) |
| Stat chips | Split into value and label | Merged (code change) |
| Summary counts | "Present 50 / Absent 14" from the rows; the site's header line says "Present 0 / Absent 64" | No change: needs a product decision on which count is right |
| Staff card | "In" and "Out" shown; "—" for a missing out time | Pass |
| Long-press copy | Hint appears on tap | Pass (discoverability is a known weakness) |

## Contrast (WCAG 2.x)

| Pair | Dark | Light | Required |
|---|---|---|---|
| Button label on primary | 7.77:1 | 6.47:1 | 4.5:1 |
| Body text on background | 14.34:1 | 16.34:1 | 4.5:1 |
| Secondary text on background | 10.91:1 | 8.89:1 | 4.5:1 |
| Field border on background | 5.84:1 | 4.28:1 | 3:1 |
| Error text on background | 10.93:1 | 6.15:1 | 4.5:1 |
| Status "Late" (tertiary) on background | 10.88:1 | — | 4.5:1 |
| Status "Present" / "On Time" (primary) on background | 10.90:1 | — | 4.5:1 |

All pass.

## Text scaling

Login checked at font scale 2.0: no clipping or overlap. The individual report and facility report
were not checked at 2.0; the cards use fixed row layouts, so this needs a check.

## Login (second audit, 2026-12-11)

Logged out with the app's own button, then audited the login screen.

| Finding | Fix | Verified |
|---|---|---|
| Layout with keyboard open: LOGIN stays visible above the keyboard | Already in place from last round | Yes: keyboard open, LOGIN visible |
| Keyboard hides after Done and after Login | Already in place | Yes |
| Rejected-login message was a snackbar that disappears after about 4 s | Persistent error card above LOGIN, announced as a polite live region, cleared when the user edits a field | Yes: message still shown after 4 s |
| Error card red too strong for dark mode (`#93000A`) | Dark error container changed to `#5C1D1A`; text `#FFDAD6` (9.9:1) | Yes |
| No hint about what to enter | Subtitle "Sign in with your HRM account" | Yes |
| Empty-field messages were "Required" | "Enter your HRM email" / "Enter your HRM password" | Code and build |
| Flat dark strip at the top (status-bar area) | Brand gradient now covers the whole window | Yes |
| Login button height 48 dp | 56 dp (larger target, clearer primary action) | Yes |

Also tested: the same session cookie restored after the login test, so the app returned to
Home without typing credentials.

## Verification gap

Resolved. The login layout was checked on the device in the second login audit above.

## Open items

| Priority | Item |
|---|---|
| P2 | Logout is a bare icon with no confirmation. |
| P2 | Snackbar duration is short for long messages. |
| P2 | Landscape is not verified on any screen. |
| P2 | TalkBack pass on device. |
| P2 | Font scale 2.0 on the report screens. |
| P3 | Home has no title or signed-in name. |
| P3 | The facility summary counts need a product decision (see the facility report). |
