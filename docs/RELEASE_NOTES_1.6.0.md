# DGHS Attendance 1.6.0

Release date: to be set on publishing. Version code 9. Compares with 1.5.3 (version code 8).

## Highlights

- **Insights on both reports.** Individual reports show on-time and late days, average morning
  check-in, average and total hours. Daily summaries show attendance rate, on-time and late counts,
  face-verified count, missing check-outs and the largest staff groups.
- **Durations for every row.** The site does not send durations, so the app works them out from
  check-in and check-out.
- **Mobile numbers.** Shown on the individual report and on each staff card. Tap a number to open
  the dialler. Nothing is dialled until you confirm.
- **Filters on the daily summary.** All, Present, Absent, Leave and Late, each with its count.
- **Remembered email.** The HRM email is kept on the phone, across app restarts and reboots.
  Passwords are never stored.
- **New look.** A teal brand palette with light and dark themes. Status colours mark present,
  late, absent, leave and holiday days. Colour is always shown with text.
- **System font.** The app uses the device's own font, so no font is downloaded at runtime.
- **Simpler navigation.** One top bar on every signed-in screen, with back, a Home shortcut and a
  labelled Log out.

## Improvements

- Login: the form sits at the top and moves with the keyboard. Submitting hides the keyboard.
  A rejected login shows a message that stays on screen. Done on the keyboard submits the form.
- Date range: the search uses the dates you confirmed in the picker. Dates are formatted in UTC,
  so they no longer shift by a day.
- Search screens keep the values you entered when you return from a report.
- Report parser reads fields by label and column header, so it copes better with layout changes.
- Duplicate taps on Login and Search are ignored while a request is running.

## Fixes

- **Login failing with a 403 or no response.** The login form's submit field was renamed on the
  server. The app now sends the field the site expects.
- **Losing your place after a network error.** A momentary network error during the session
  check no longer clears the screen. It shows a message instead.
- **Stuck splash after logging out.** Logging out goes straight to the login screen.
- **Changed report layouts.** The site added a mobile column, a biometric-type column and a
  phone number in the individual summary. The parser now reads these correctly.
- **Facility name with a trailing comma.** Removed.
- **"H M" shown as duration.** The site's placeholder is replaced by the computed duration.
- **Silent failures.** Errors on login and search now show a message. Unexpected responses are
  reported instead of being ignored.
- **Network results arriving on the wrong thread.** Results now return on the main thread, and a
  request is cancelled when its screen closes.
- **Facility report headers.** The present count is counted from the staff rows. The site's own
  header shows "Present 0", which is wrong. The app notes the difference on screen.

## Security and privacy

- Auto-backup is off, and the session cookie is excluded from backup and device transfer.
- Cleartext network traffic is allowed only for the attendance server address.
- The HRM password is never stored on the device.

## Known issues

- **Credentials travel unencrypted.** The attendance server only serves the app over plain HTTP
  at `103.247.238.92`. Its HTTPS endpoint does not serve the app. Until the server offers HTTPS,
  the password and session are not encrypted in transit.
- **Early punches count as morning check-ins.** Some punches are recorded at 12:00 or 12:01 am.
  They count towards the average check-in, which lowers it. Confirm whether these are real before
  relying on the average.
- **Facility header counts.** The site's present, absent and leave figures are wrong. The app's
  counts come from the rows and match them.
- **Landscape and TalkBack.** Not fully checked in this release.

## Upgrade notes

- Signing in again is not needed. The session cookie and the remembered email carry over.
- No data migration is needed. Attendance data is never stored on the device.

## Verification

- 29 unit tests pass, covering the parser, durations, insights and login redirects.
- Lint reports no errors.
- The release build is signed with the release key.
- On the emulator: login, rejected login, offline start, individual and daily reports, the
  date picker, the top bar, light and dark themes, and the remembered email after a reboot.
