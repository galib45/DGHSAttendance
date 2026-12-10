# Improvement Roadmap

Status key: **DONE** (implemented and verified as stated), **DONE – NOT VERIFIED** (implemented,
not tested end-to-end), **OPEN** (not started), **DEFERRED** (intentionally postponed).

Verification in this session: unit tests (11/11), lint (0 errors), signed release build, and
emulator checks of cold start, offline cold start, and a failed login with a fake account.
Logged-in flows (search, reports, logout) need a real HRM account and were **not** verified.

## P0 — Critical

| ID | Item | Status | Notes |
|---|---|---|---|
| S1 | Credentials sent over plain HTTP | OPEN – ACCEPTED RISK | The HTTPS domain does not serve the current app (confirmed by the user). The app uses `http://103.247.238.92`. Cleartext is allowed only for that IP. Needs the server operator to offer HTTPS. |
| S2 | Stop session cookie from being backed up | DONE | `allowBackup="false"`; backup and data-extraction rules exclude `CookiePersistence.xml`. |
| R1 | Network results delivered off the main thread | DONE | `AttendanceApi` now uses `suspend` functions; results come back on the caller's dispatcher. |
| R2 | Network error during session check wiped the screen and logged the user out | DONE – NOT VERIFIED | `verifySession` only redirects to Login on a real redirect/expiry. Verified offline cold start shows Login with the network message. |
| R3 | Facility report showed an empty "Duration" column | DONE | Column removed from the facility staff card. |
| R8 | Results delivered after the user left the screen | DONE – NOT VERIFIED | Requests run in the screen's coroutine scope and are cancelled with it. |

## P1 — High

| ID | Item | Status | Notes |
|---|---|---|---|
| R4 | Date range sent from picker state, not the confirmed field | DONE – NOT VERIFIED | Only the confirmed range is used. OK is disabled until both dates are picked. Dates are formatted in UTC. |
| R5 | Login errors ignored | DONE | Verified: fake-account login shows "Could not log in. Check your HRM email and password." |
| R6 | Double submission on Login and Search | DONE – NOT VERIFIED | Buttons are disabled while a request is running. |
| R7 | Unexpected redirects ignored on search | DONE – NOT VERIFIED | Shows "Unexpected response from the server." |
| R13 | Logout led to a splash that never resolved | DONE | Logout now goes straight to Login. |
| T1 | No automated tests | DONE (partial) | `ReportParserTest` (10 tests) plus login-redirect detection (1 test). Uses synthetic HTML fixtures. |
| — | Logged-in screens: search, reports, logout | OPEN | Needs an HRM account to verify. |


## P2 — Medium

| ID | Item | Status | Notes |
|---|---|---|---|
| S3 | `println` in networking code | DONE | Removed with the networking rewrite. |
| S4 | Session cookie stored unencrypted | DEFERRED | App-private storage; backups are now off. Revisit if the threat model changes. |
| A1 | `AttendanceApi` global object with callbacks | DONE | Now `suspend` functions (see R1). A full repository layer is not needed yet. |
| A2 | Business logic in composables | PARTIAL | Session logic moved to `verifySession` in `Router`. Search and login logic still in composables. |
| A4 | Dead code | PARTIAL | Removed template colours (`purple_*`, `teal_*`, `black`, `white`). Unused `ic_launcher_background` drawable left (referenced by adaptive icon config). |
| A5 | Hard-coded strings, no localization | OPEN | All UI text is in Kotlin. Moving it to `strings.xml` is a mechanical change, and it's a prerequisite for any Bangla UI. |
| R9 | Large HTML parsed on the main thread | DONE | Parsing runs on `Dispatchers.Default`. |
| R10 | Fragile scraping | PARTIAL | Parser reads by header name and by label. Still depends on the site's HTML. |
| R11 | Room `createFromAsset` without migration plan | OPEN | Document: replacing the asset requires bumping the Room version. |
| R12 | Search text not saved across process death | OPEN | Use `rememberSaveable`. |
| R13b | Facility summary counts differ from the site's header | OPEN | Product decision: which count to show. |
| — | Dependency upgrades (Compose BOM, Room, OkHttp, Coil, jsoup, navigation3, Kotlin, AGP, Gradle) | DEFERRED | Lint lists newer versions. Each needs a build and a regression pass. |
| — | Login/home/search dark-theme and large-font checks | OPEN | See `VISUAL_QA.md`. |

## P3 — Low

| ID | Item | Status | Notes |
|---|---|---|---|
| A6 | Doubled padding in `FacilityReportPage` | OPEN | Visual only. |
| A7 | Percentage uses device locale | OPEN | `"%.1f".format` should use a fixed locale. |
| A8 | Redirect comparison | DONE | Now compares host and path; scheme-insensitive. |
| S5 | Clipboard copy of HRIS Id | OPEN | Acceptable for the use case; could show a discoverable hint. |
| — | Accessibility pass (TalkBack, font scale, contrast) | OPEN | Not measured. See `PRODUCTION_READINESS.md`. |
| — | Baseline profiles and startup benchmark | DEFERRED | Measure first; startup is a short splash plus one request. |

## Process items

- Release APK is no longer tracked in git (`app/release/` ignored and untracked). Done in `e7854bd`.
- Signing values are read from `~/.gradle/gradle.properties`; nothing secret is in the repo.
- Earlier fixes are in commit `e7854bd`. This session's changes are uncommitted. Review with
  `git status` and `git diff` before committing.
