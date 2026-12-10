# Production Readiness

Classification:

- **VERIFIED**: tested with evidence in this session.
- **IMPLEMENTED, NOT VERIFIED**: code exists; testing not completed.
- **NOT IMPLEMENTED**: work remains.
- **BLOCKED**: cannot be completed here (external dependency or environment).

Last updated: 2026-12-10.

## Build and tests

| Item | Status | Evidence |
|---|---|---|
| Debug build compiles | VERIFIED | `assembleDebug` succeeded |
| Release build compiles, shrinks, and is signed | VERIFIED | `assembleRelease`; `apksigner verify` OK; signer CN=Asadul Al Galib |
| Unit tests pass | VERIFIED | 11 of 11 (`ReportParserTest`, login-redirect detection) |
| Lint: no errors | VERIFIED | `lintDebug`: 0 errors, 20 warnings (dependency versions, `OldTargetApi`, `AndroidGradlePluginVersion`) |
| Lint warnings triaged | PARTIAL | Unused template colours removed. Dependency upgrades deferred. |
| Instrumentation (`androidTest`) tests | NOT IMPLEMENTED | None written |
| ViewModel and repository unit tests | NOT IMPLEMENTED | Only `ReportParser` and redirect logic are covered |
| Screenshot or UI tests | NOT IMPLEMENTED | Manual screenshots only |

## Runtime (emulator)

| Item | Status | Evidence |
|---|---|---|
| App installs and launches | VERIFIED | `adb install`, `monkey` launch |
| No crash on cold start (online) | VERIFIED | Logcat: no `FATAL` / `AndroidRuntime: E` |
| Login screen renders correctly | VERIFIED | Screenshot |
| Rejected login shows a message | VERIFIED | Fake account over HTTP to `103.247.238.92`: "Could not log in…" |
| Keyboard Done submits the login form | VERIFIED | Fake account; snackbar shown above the keyboard |
| Offline cold start shows network message | VERIFIED | Airplane mode; screenshot |
| Successful login | BLOCKED | Needs the user's HRM account. **User to verify.** |
| Home, search, reports, facility browsing | BLOCKED | Needs an account |
| Logout | BLOCKED | Needs an account |
| Session re-check on resume | BLOCKED | Needs an account |
| Process death / rotation / back navigation | BLOCKED | Needs an account |

## Security and privacy

| Item | Status | Evidence |
|---|---|---|
| Cleartext limited to the one server IP | VERIFIED (config) | `network_security_config.xml`: cleartext blocked by default; allowed for `103.247.238.92` only |
| Credentials sent over plain HTTP | **OPEN – ACCEPTED RISK** | The current app is only served over HTTP at that IP. The domain's HTTPS endpoint does not serve it (user-confirmed). Needs the server operator. |
| Session cookie excluded from backup | VERIFIED (config) | `allowBackup="false"`; rules exclude `CookiePersistence.xml` |
| Session cookie not in backup on a real device | NOT IMPLEMENTED | Would need a backup run |
| No hard-coded credentials | VERIFIED | Searched the source; none found |
| Signing secrets kept out of the repo | VERIFIED | Keystore and passwords in `~/`; `.gitignore` covers `*.jks` etc. |
| Release APK not tracked | VERIFIED | `app/release/` ignored and untracked; removal is in commit `e7854bd` |
| Logging does not include credentials | VERIFIED (review) | Only error type and message are logged; no request bodies |
| OWASP MASVS review | NOT IMPLEMENTED | Only the items above were checked. No formal assessment. |
| Third-party dependency vulnerability scan | NOT IMPLEMENTED | Not run |

## Reliability

| Item | Status |
|---|---|
| Network failure does not clear the user's screen | IMPLEMENTED, partly verified (offline cold start only) |
| Duplicate submissions prevented | IMPLEMENTED, NOT VERIFIED |
| Request cancelled when the user leaves the screen | IMPLEMENTED, NOT VERIFIED |
| Room database migration plan | NOT IMPLEMENTED (documented as a limitation) |
| Scraping tolerates layout changes | PARTIAL: header- and label-based; covered by tests with synthetic HTML |

## Performance

| Item | Status |
|---|---|
| Cold start time measured | NOT IMPLEMENTED |
| Jank / frame timing measured | NOT IMPLEMENTED |
| Macrobenchmark / baseline profile | DEFERRED |
| HTML parsing off the main thread | IMPLEMENTED (`Dispatchers.Default`), NOT VERIFIED |
| APK size | Release APK ~2.9 MB (`app-release.apk`, 3,010,849 bytes) |

## Accessibility

| Item | Status |
|---|---|
| TalkBack walk-through | NOT IMPLEMENTED |
| Font scale 1.3× / 2× | NOT IMPLEMENTED |
| Colour contrast measured | NOT IMPLEMENTED |
| Content descriptions on icon buttons | VERIFIED (code review) |
| Status conveyed without colour alone | VERIFIED (code review) |

## Store and policy

| Item | Status |
|---|---|
| Play Console target API requirements | NOT IMPLEMENTED. Target SDK 36 is set. Check the current policy before submitting. |
| Privacy policy and data safety form | NOT IMPLEMENTED. The app handles staff login and attendance data. A policy is needed. |
| Google Play policy compliance | BLOCKED: requires the Play Console and current policy text. Not claimed. |
| Crash reporting | NOT IMPLEMENTED |
| Analytics | None included |

## Release configuration

| Item | Status | Notes |
|---|---|---|
| Application ID | VERIFIED | `com.galib.dghsattendance` |
| Version | VERIFIED | `1.5.3` (`versionCode 8`) in the working tree |
| Signing | VERIFIED | Gradle reads `~/.gradle/gradle.properties` |
| Minify and shrink | VERIFIED | Release build succeeds with R8 |
| Debug-only code excluded | VERIFIED (review) | No debug menus or test endpoints |

## Git state

Commit `e7854bd` ("fix login and ui bugs due to server side changes") contains the earlier work:
the release APK removal, the `.gitignore` update, the signing config, the first login fix and
the first parser fix. Everything in this session's review (HTTPS switch, `suspend` API, session
check, parser tests, docs, `colors.xml`) is **uncommitted** on top of it.

## Blocking items before release

1. **Verify a real login on the device** (user).
2. **Verify search and reports on the device** (user, with the account).
3. **Get HTTPS on the attendance server** (server operator). Until then, credentials are sent in clear text.
4. **Privacy policy and Play data-safety declaration.**
5. **Commit the changes** after review.
