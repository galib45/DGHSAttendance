# DGHS Attendance 1.7.0

Release date: to be set on publishing. Version code 11. Compares with 1.6.0 (version code 9).

## Highlights

- **In-app updates.** The app can check GitHub for a new release and install it for you.
  - **Check for updates:** the refresh icon in the top bar, beside Log out, checks right away.
  - **Weekly check:** the app checks once a week while the phone is online. If a new version is
    found, you see it the next time you open the app.
  - **Your choice each time:** Update Now downloads the new version and opens the installer.
    Later keeps the reminder for next time. Skip this version hides only that version.
  - **Stable releases only.** Pre-releases and drafts are never offered.
  - Android asks once for permission to install apps from this app. The app opens that setting
    for you the first time.
- **Full release notes in the update prompt.** Scroll to read them before you decide.

## Improvements

- Report screens show a clear message with a Retry button when a report can't be read, instead of
  failing silently.
- A dropped connection shows one message at a time, not a new one on every return to the app.
- The Individual Report status filters stay on screen, so you can always switch back to All, even
  when a filter has no matches.
- Numbers such as percentages and sizes look the same on every phone, whatever its language.
- Facility search shows "1 facility" and "2 facilities" correctly.

## Fixes

- **Crash when a search returned an unexpected page.** A page that doesn't match the expected
  layout now shows "The report could not be read" with a Retry button, instead of crashing.
- **Snackbar buttons did the wrong thing.** Tapping an action now runs its action, not its
  dismiss handler.
- **Attendance data written to the device log.** Removed. Nothing from a report is logged now.
- **Possible crash after viewing a large report.** Android saves the navigation history when the
  app goes to the background, and it held the whole report. Report screens now store only the
  search inputs and load their own data.
- **Update prompt for an installed version.** Once an update is installed, the app stops offering
  it.

## Security and privacy

- The update check contacts GitHub with its own connection. Your attendance session cookie is
  never sent to GitHub.
- Downloaded update files are kept in the app's private cache and deleted when a new download
  starts.
- Auto-backup is still off, and the session cookie is still excluded from backup and transfer.
- Cleartext network traffic is still allowed only for the attendance server address.
- The HRM password is still never stored on the device.

## Known issues

- **Credentials travel unencrypted.** The attendance server only serves the app over plain HTTP
  at `103.247.238.92`. Until the server offers HTTPS, the password and session are not encrypted in
  transit.
- **Update installs need the same signing key.** An update installs over the app only if it is
  signed with the same key. Builds from a developer machine cannot update to a release.
- **Release notes are plain text.** Markdown formatting from GitHub shows as typed symbols.
- **Early punches count as morning check-ins.** Some punches are recorded at 12:00 or 12:01 am.
  They count towards the average check-in, which lowers it.
- **Facility header counts.** The site's present, absent and leave figures are wrong. The app's
  counts come from the rows and match them.
- **Landscape and TalkBack.** Not fully checked in this release.

## Upgrade notes

- Signing in again is not needed. The session cookie and the remembered email carry over.
- Installing 1.7.0 from 1.6.x is done through the update prompt or by installing the APK
  directly. Android asks for permission to install from this app the first time.
- No data migration is needed. Attendance data is never stored on the device.

## Verification

- 44 unit tests pass, covering the parser (including pages with missing parts), durations,
  insights, login redirects, version comparison and release parsing.
- Lint reports no errors.
- The release build is signed with the release key and its signature verifies (APK Signature
  Scheme v2).
- Not yet checked on a device: the update check against the live GitHub release, the download
  and installer hand-off, and the logged-in screens with a real HRM account. These should be
  checked before the release is published.
