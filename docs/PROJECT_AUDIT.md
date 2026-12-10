# DGHS Attendance — Project Audit

Audit date: 2026-12-10. Version audited: 1.5.2 (uncommitted working tree, based on commit `a88fae5`).

> Note: the request referred to the project as "Kolin". The repository is `DGHSAttendance`
> (`com.galib.dghsattendance`). This audit treats that repository as the target.

## 1. Project overview

A client for the Bangladesh DGHS "Biometric Attendance Software" web application. Staff sign in
with their HRM (HRIS) credentials and can:

- Search an individual staff member's attendance for a date range (HRIS Id + date range).
- Browse public health facilities by division → district → upazila and open a facility's
  daily attendance summary.

The app does not own any data. It scrapes HTML from the government web application and renders
it natively. Users are facility/HR staff; the app is used for read-only reporting.

## 2. Technology stack

| Area | Current |
|---|---|
| Language | Kotlin 2.3.20, JVM target 11 |
| Build | AGP 9.1.0, Gradle 9.4.1 wrapper, version catalog (`gradle/libs.versions.toml`) |
| SDK | minSdk 24, targetSdk 36, compileSdk 36 |
| UI | Jetpack Compose (BOM 2026.03.01), Material 3, Navigation 3 (`nav3` 1.1.0) |
| Networking | OkHttp 5.3.2, PersistentCookieJar (SharedPreferences-backed) |
| HTML parsing | jsoup 1.22.1 |
| Local data | Room 2.8.4 (read-only facility DB shipped as an asset) |
| Images | Coil 3.4.0 |
| Serialization | kotlinx.serialization 1.11.0 (used for navigation keys) |
| Tests | **None** (no `src/test`, no `androidTest`) |

## 3. Architecture (as found)

```
MainActivity -> Router (Compose, Navigation 3 back stack, snackbar host, session check)
   ├── SplashPage / LoginPage / HomePage
   ├── IndividualSearchPage  -> AttendanceApi.searchIndividual -> ReportParser -> IndividualReportPage
   ├── FacilitySearchPage    -> FacilitySearchViewModel -> FacilityRepository -> Room (FacilityDatabase)
   │                           -> AttendanceApi.searchFacility -> ReportParser -> FacilityReportPage
   └── LoginPage             -> AttendanceApi.login
SnackbarManager (object, Channel) -> Router collects and shows SnackbarHost
AttendanceApi (object): OkHttpClient, cookie jar, callbacks `(ApiResult) -> Unit`
```

- **State:** `remember { mutableStateOf }` in composables; one `FacilitySearchViewModel`.
- **Navigation:** `NavBackStack` held in `Router`; routes are `@Serializable` data objects/classes
  that carry whole report objects as arguments.
- **Persistence:** cookies in SharedPreferences (`CookiePersistence.xml`); facility data in Room.
- **Error model:** `ApiResult` (Success / Redirect / Error) with an `ApiException` hierarchy whose
  messages are user-readable.

## 4. Strengths

- Small, understandable codebase (~2,700 lines of Kotlin across 25 files).
- Clear separation of the facility data layer (Room DAOs → repository → ViewModel).
- Good use of Compose and Material 3; consistent dark/light color scheme.
- `ApiException` messages are already user-friendly.
- Release build uses R8 minification and resource shrinking.
- The facility database is read-only and created from an asset, so there's no write-path risk.

## 5. Findings

Priority legend: **P0** critical (security, data correctness, crashes, release blockers),
**P1** high (broken or misleading workflows), **P2** medium, **P3** low.

### 5.1 Security and privacy

| ID | Pri | Finding | Evidence |
|---|---|---|---|
| S1 | P0 | Login password and session cookie travel over **plain HTTP** to `103.247.238.92`, which is the only server that serves the current app. The domain's HTTPS endpoint does not serve it (user-confirmed). Accepted as a risk until the server operator offers HTTPS. Cleartext is allowed only for that IP. | `AttendanceApi.kt` (`ORIGIN = "http://$HOST"`); `network_security_config.xml` |
| S2 | P0 | Auto-backup is enabled, and the backup rules don't exclude the session cookie store. The session cookie could be copied to cloud backup or device transfer. | `AndroidManifest.xml` `allowBackup="true"`; `backup_rules.xml` and `data_extraction_rules.xml` contain only commented-out rules |
| S3 | P2 | `println` leftover in production networking code; error logs are not filtered for release. | `AttendanceApi.kt:103` |
| S4 | P2 | The session cookie is stored unencrypted in app-private SharedPreferences. Acceptable for app-private storage, but it's a bearer token. | `PersistentCookieJar` + `SharedPrefsCookiePersistor` |
| S5 | P3 | `FacilityReportPage` copies staff HRIS Ids to the clipboard on long press. Clipboard contents are visible to other apps on older Android versions. | `FacilityReportPage.kt` `copyToClipboard` |

### 5.2 Reliability and correctness

| ID | Pri | Finding | Evidence |
|---|---|---|---|
| R1 | P0 | **Network callbacks run on OkHttp's background thread** and then mutate Compose state and the navigation back stack. This is not main-thread-safe and can cause crashes or missed updates. | `AttendanceApi.executeRequest` → `callback(...)` → `backStack.add/…` |
| R2 | P0 | **A transient network error during the resume session check logs the user out.** `Router` clears the entire back stack and sends the user to Login on any `ApiResult.Error`, so a report on screen is lost. | `Router.kt` `LifecycleResumeEffect` → `is ApiResult.Error -> backStack.clear()` |
| R3 | P0 | **Facility report UI shows a "Duration" column** after the site removed that column (the parser now returns an empty duration). This regression is from my earlier parser fix. | `FacilityReportPage.kt` `TimeItem("Duration", …)` |
| R4 | P1 | Individual search submits the date range from the picker's internal state. Cancelling the picker after changing dates still sends the cancelled dates, while the field shows the old range. | `IndividualSearchPage.kt` `dateRangePickerState` used in `onClick` |
| R5 | P1 | Login errors are swallowed. `ApiResult.Error -> {}` gives no feedback, so the user sees the spinner stop and nothing else. | `LoginPage.kt:145` |
| R6 | P1 | Buttons (Login, Search) stay enabled while a request is running, so a double tap sends duplicate requests. | `LoginPage.kt`, `IndividualSearchPage.kt` |
| R7 | P1 | Non-login redirects on search are ignored silently. The spinner stops and nothing happens. | `IndividualSearchPage.kt` / `FacilitySearchPage.kt` `Redirect` branch |
| R8 | P1 | Responses are rendered after the user has left the screen. Callbacks can push a report onto the back stack after navigation. | Callbacks capture `backStack` and `scope` with no cancellation |
| R9 | P2 | Report HTML is parsed on the callback thread (and in the future on main if the thread fix is wrong). Large pages cause jank. | `ReportParser.parse*` calls in callbacks |
| R10 | P2 | The scraping logic relies on fixed `<b>` indexes and cell indexes. The site changed twice in this project. | `ReportParser.kt` (partially fixed in this session with header and label lookup) |
| R11 | P2 | Room database is built with `createFromAsset` and no migration plan. Replacing the asset requires a version bump or the app crashes on open. | `FacilityDatabase.kt` |
| R12 | P2 | Search text fields are not saved across process death. | `remember { mutableStateOf }` in search and report pages |
| R13 | P2 | The facility summary says "Present: 0 / Absent: 64" but the app recounts from rows (50 / 14). The site's own header may be inconsistent. | `ReportParser.parseFacilityReport` overrides the header counts |

### 5.3 Architecture and code quality

| ID | Pri | Finding |
|---|---|---|
| A1 | P1 | `AttendanceApi` is a global `object` with callbacks. It can't be cancelled, can't be tested, and mixes transport, auth state and HTML-specific URLs. |
| A2 | P1 | Composables hold business logic: validation, network calls, navigation, parsing (LoginPage, IndividualSearchPage, FacilitySearchPage). |
| A3 | P2 | `Router.kt` holds the session check, snackbar pipeline, navigation graph and route classes in one file. |
| A4 | P2 | Dead or unclear code: `checkIfLoggedIn`'s redirect branch, `onPauseOrDispose {}` no-op, `FacilitySearchViewModel.startLoading/finishLoading` only used by one screen. |
| A5 | P2 | Hard-coded strings in code (no `strings.xml` localization), including Bangla-language users' likely need for localized labels. |
| A6 | P2 | Hard-coded dimensions and padding are doubled in places (`FacilityReportPage`: `Modifier.padding(16.dp)` plus `contentPadding = 16.dp`). |
| A7 | P3 | `"%.1f".format(...)` uses the device locale (some locales print a comma decimal separator). |
| A8 | P3 | The `ApiResult.Redirect` login check compares the full URL string exactly. A relative `Location` header would not match. |

### 5.4 Testing

- **No automated tests exist.** Nothing in `src/test` or `src/androidTest`.
- Parsing logic (`ReportParser`) is pure JVM and easy to test, and it is where the site broke twice.
- Repository, ViewModel, and DAO behavior has no coverage.

### 5.5 Performance

- Cold start: not measured. The first screen is a splash that waits on a network request
  (`checkIfLoggedIn`) with a 60-second timeout, so a slow network delays the first usable screen.
- Every resume triggers a network request (`LifecycleResumeEffect`).
- Facility lists: Room `Flow` with `WhileSubscribed(5000)`; list filtering uses `remember` (fine).
- Images: `AsyncImage` loads an HTTPS HRM photo, falling back to an inline data URI.
- Not profiled yet (see `PRODUCTION_READINESS.md`).

### 5.6 UX findings

- Login and search screens give no feedback on network failures (R5, R7).
- Dates: the picker and the field can disagree (R4).
- Facility report: the long-press copy has no visible hint until the user taps the card, which
  shows "Long press to copy HRIS Id" in a snackbar. Discoverable only by accident.
- Empty and loading states are minimal (a spinner over the screen, "No staff records found").
- The Splash screen says "Verifying session" with no way to cancel or retry.
- Logout is a bare FAB with no label or confirmation.

### 5.7 Accessibility (not yet verified on device)

- Stat chips and badges have no semantic grouping for screen readers.
- Color is used to show attendance status (present / absent / late) with text labels, which is
  good, but the status stripe is decorative only.
- Touch targets: the trailing icon buttons use the Material default (48 dp), which is fine.
- Not yet tested with TalkBack or large font scale.

### 5.8 Release configuration

- Release signing: wired to `~/.gradle/gradle.properties` (not in repo). Verified earlier.
- `minifyEnabled` and `shrinkResources` are on for release.
- Application ID: `com.galib.dghsattendance`. Version: 1.5.3 (versionCode 8) in the working tree.
- Cleartext permitted for the government domain and IP (see S1).
- `allowBackup=true` with empty backup rules (see S2).

## 6. Risks and limitations

- The attendance site is an external system outside this repository. Its HTML can change without
  notice (it has already changed twice). Parsers should be treated as fragile.
- Login and report flows can't be exercised without the user's HRM account. Automated tests can
  cover parsing and state logic only.
- Changes must be verified against the live site over HTTPS, which requires user credentials.
- Facility report summary counts differ from the site's own header (R13). Which is correct needs a
  product decision.
- The request mentioned Google Play policy and privacy disclosures; those were not checked (see
  `PRODUCTION_READINESS.md`).
