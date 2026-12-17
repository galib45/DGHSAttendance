# DGHS Attendance

An Android app for reading the biometric attendance reports of the Directorate General of Health
Services (DGHS). Staff sign in with their HRM account and can look up:

- an **individual's** attendance for a date range, with insights such as on-time and late days,
  average check-in and hours worked;
- a **facility's** daily attendance (division → district → upazila → facility), with attendance
  rate, face-verified count, filters and staff contact numbers.

The app does not store attendance data. It reads the HTML of the attendance web application
and shows it natively. Current version: **1.7.0** (see `docs/RELEASE_NOTES_1.7.0.md`).

## Features

- Sign in with an HRM email and password. The email is remembered on the device.
- Individual report: summary card with photo, designation, mobile number (tap to call),
  attendance percentage and status counts; insight tiles; daily attendance cards with in, out,
  duration and status.
- Daily summary: facility search by division, district and upazila, name search, facility
  summary, attendance rate, status filters (All, Present, Absent, Leave, Late), staff cards with
  mobile numbers, and face-verified count.
- Durations are worked out from check-in and check-out times.
- Top bar on every signed-in screen with back navigation, a Home shortcut and Log out.
- Light and dark themes.

## Requirements

- Android Studio (or the Android SDK command-line tools) with **Platform 36** and build tools 36+.
- JDK 17 or newer (the project was built with JDK 23).
- Android 7.0 (API 24) or newer on the device.
- Network access to the attendance server (see *Server and security* below).

## Build

```sh
./gradlew assembleDebug          # debug APK
./gradlew assembleRelease        # release APK (signed if the signing properties below are set)
```

Install a debug build on a connected device or emulator:

```sh
./gradlew installDebug
```

### Release signing

Signing values are **not** kept in the repository. Put them in your user Gradle file,
`~/.gradle/gradle.properties`, and keep that file private (`chmod 600`):

```properties
RELEASE_STORE_FILE=/absolute/path/to/your-release.jks
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=...
RELEASE_KEY_PASSWORD=...
```

If `RELEASE_STORE_FILE` is missing, the release build is produced unsigned.
`~` is expanded to your home folder.

## Releases and in-app updates

The app checks GitHub for a newer stable release (`galib45/DGHSAttendance`, latest non-draft,
non-pre-release). Only the APK attached to the release is offered.

- **Manual:** the refresh icon in the top bar checks now. It also offers a version that was
  skipped earlier.
- **Automatic:** a background check runs once a week on a connected network. It records the
  update, and the app shows it on the next launch. "Skip this version" hides that version
  only. "Later" keeps the update for the next launch.

To publish a release:

1. Bump `versionName` and `versionCode` in `app/build.gradle.kts`.
2. Build the release APK with the signing values from `~/.gradle/gradle.properties` (see above).
   The installed app only updates to an APK signed with the same key.
3. Tag the commit `vX.Y.Z` (the number must match `versionName`) and create a GitHub release
   with the APK attached and the release notes in the description. Do not mark it as a
   pre-release, or the app won't offer it.

Installing an update needs the user's permission to install from this app (Android asks once).

## Test

```sh
./gradlew testDebugUnitTest      # unit tests (parsing, durations, insights, login redirects)
./gradlew lintDebug              # lint
python3 tools/contrast_check.py  # colour contrast for every text/background pair, both themes
```

The parser tests use made-up HTML that follows the site's current layout. If the site changes,
update the fixtures from a real page with personal data removed.

## Project layout

```
app/src/main/java/com/galib/dghsattendance/
  App.kt                      application object (cookie store, facility database)
  MainActivity.kt             entry point
  data/
    AttendanceApi.kt          HTTP client for the attendance site (suspend functions)
    ReportParser.kt           HTML → report models (labels and column headers, not positions)
    ReportInsights.kt         figures derived from report rows
    ClockTime.kt              clock-time parsing, durations, formatting
    LoginPreferences.kt       remembers the HRM email
    FacilityDatabase.kt, Dao.kt, Entities.kt, FacilityRepository.kt   facility directory (Room)
  ui/
    theme/                    colour scheme, status colours, typography, shared component colours
    view/                     screens, top bar (AppChrome.kt), router (Router.kt)
    viewmodel/                facility search state
  domain/SnackbarManager.kt   app-wide messages
app/src/main/assets/dghs-public-facilities.db   facility directory (read-only)
app/src/test/                 unit tests
docs/                         audit, architecture, design system, QA and release documents
tools/contrast_check.py       contrast checker for the theme
```

## Architecture in brief

- **UI:** Jetpack Compose with Material 3 and Navigation 3. `Router` owns the back stack, the
  session check on resume and the top bar.
- **Networking:** OkHttp with cookies persisted in SharedPreferences. Calls are `suspend`
  functions, so results return on the caller's dispatcher and requests are cancelled with the
  screen.
- **Data:** the attendance pages are parsed with jsoup. The facility directory is a Room database
  shipped as an asset.
- More detail: `docs/ARCHITECTURE.md`.

## Server and security

Reports come from the attendance web application at `http://103.247.238.92/biometric`. This is
the only address that serves the current application. Its HTTPS endpoint does not.

**Credentials and session cookies are sent unencrypted to this server.** The app allows cleartext
traffic only for this address (`app/src/main/res/xml/network_security_config.xml`). This is a known
risk until the server offers HTTPS. See `docs/PROJECT_AUDIT.md`.

Other security settings:

- Auto-backup and device transfer are off (`allowBackup="false"`). The session cookie is also
  excluded from the backup rules.
- The password is never stored. Only the email is remembered.
- Release builds are minified and resource-shrunk with R8.

## Known limitations

- The daily summary's own header and chart report "Present 0", which is wrong. The app counts the
  staff rows instead and says so on screen.
- Some punches read 12:00 or 12:01 am. They count as morning check-ins, which lowers the average.
- Landscape orientation and TalkBack have not been fully verified.

## Documentation

| Document | Contents |
|---|---|
| `docs/RELEASE_NOTES_1.7.0.md` | What changed in this release (in-app updates) |
| `docs/RELEASE_NOTES_1.6.0.md` | What changed in 1.6.0 |
| `docs/PROJECT_AUDIT.md` | Audit findings, including security |
| `docs/IMPROVEMENT_ROADMAP.md` | Prioritised improvements and status |
| `docs/ARCHITECTURE.md` | Structure, data flow and decisions |
| `docs/DESIGN_SYSTEM.md` | Colours, type, components, navigation |
| `docs/ACCESSIBILITY_AUDIT.md` | Accessibility checks and results |
| `docs/SERVER_RESPONSE_ANALYSIS.md` | Fields used and not used from the server |
| `docs/CONTRAST_REPORT.txt` | Contrast results for every pair |
| `docs/VISUAL_QA.md`, `docs/PRODUCTION_READINESS.md` | QA results and release checklist |

## Licence

To be decided by the project owner.
