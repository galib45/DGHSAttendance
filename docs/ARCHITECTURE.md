# Architecture

This describes the code as it is after the changes in this session. It is intentionally small:
one module, one back stack, no DI framework.

## Modules

Single Gradle module `:app`. Packages:

| Package | Responsibility |
|---|---|
| `com.galib.dghsattendance` | `App` (application object, service wiring), `MainActivity` (entry point) |
| `ui.view` | Compose screens and `Router` (navigation, snackbar host, session check) |
| `ui.viewmodel` | `FacilitySearchViewModel` (the only ViewModel) |
| `ui.theme` | Material 3 color scheme and typography |
| `data` | `AttendanceApi` (HTTP client for the attendance site), `ReportParser` (HTML to models), Room entities/DAOs/database, `FacilityRepository` |
| `domain` | `SnackbarManager` (app-wide message channel) |

## Data flow

```
Screen (Compose)
  └─ launches a coroutine in rememberCoroutineScope()
       └─ AttendanceApi.<call>(...)          suspend, OkHttp call, cancelled with the scope
            └─ ApiResult.Success(html) | Redirect(url) | Error(ApiException)
       └─ ReportParser.parse*(html)          run on Dispatchers.Default
       └─ backStack.add(Route…(report))      navigation on the main thread
       └─ SnackbarManager.sendEvent(...)     shown by Router's SnackbarHost
```

Facility browsing is separate: Room → `FacilityRepository` → `FacilitySearchViewModel` (Flows,
`stateIn` with `WhileSubscribed(5000)`) → `FacilitySearchPage`.

## State management

- Form and transient UI state: `remember { mutableStateOf }` inside each screen.
- Facility browsing state: `FacilitySearchViewModel` (selected division, district, upazila,
  loading flag).
- Navigation state: `NavBackStack` in `Router`. Route classes carry parsed report objects, which
  are serialized by Navigation 3 across configuration changes.
- Session: held by the server and the cookie jar. The app only asks the server
  (`checkIfLoggedIn`).

## Navigation

Navigation 3 `NavDisplay` with an `entryProvider`. Routes:

- `RouteSplash` (cold start only), `RouteLogin`, `RouteHome`
- `RouteIndividualSearch` → `RouteIndividualReport(report)`
- `RouteFacilitySearch` → `RouteFacilityReport(report)`

Logout clears the back stack and goes to `RouteLogin`.

## Session verification (`Router.verifySession`)

Runs on the first resume and on every later resume.

| Server answer | On the splash (cold start) | Elsewhere |
|---|---|---|
| Success | Go to Home | Nothing |
| Redirect (not logged in) | Go to Login | Clear stack, go to Login, "Session expired" message |
| Error (network) | Go to Login, show the network message | Keep the screen, show the network message |

This replaces the earlier behaviour, where any error cleared the stack.

## Persistence

- Cookies: `PersistentCookieJar` backed by SharedPreferences (`CookiePersistence.xml`). Excluded
  from backup and device transfer. `allowBackup` is `false`.
- Facility directory: Room database `dghs-public-facilities.db`, created from
  `app/src/main/assets/`. Read-only in practice. Version 1, no migrations. Changing the asset
  requires a schema version bump and a migration or a fresh install.
- No other local data is stored.

## Networking

- Base URL: `http://103.247.238.92/biometric`. This is the only address that serves the current
  app. The domain's HTTPS endpoint does not. Cleartext is blocked everywhere except this IP
  (`network_security_config.xml`). Credentials and session cookies travel unencrypted.
- OkHttp with redirects **not** followed, so a login redirect can be detected.
- Every request sends a browser-like `User-Agent` and `Origin`. The server requires the
  `submit_my` form field for login.
- `isLoginRedirect()` compares the path only, so a Location naming the IP or the domain both match.

## Error handling

- `ApiException` subclasses have user-readable messages. They are shown as-is in snackbars.
- Login: a 2xx login page, a redirect back to the login page, or a 4xx status all mean the
  credentials were rejected. The message says so.
- Parsing: parsers tolerate missing tables and return empty results. They don't throw on
  unexpected HTML, but a page that isn't a report (for example, a session-expired page) can
  parse to an empty report. This is a known limitation.

## Scraping (`ReportParser`)

- Individual summary: values are read from the `<b>` that follows a label such as `Designation :`.
- Detail tables and facility staff tables: cells are read by header name (`In Time`, `Type`, …).
  Column order can change; the header row must keep its labels.
- Facility summary: the organisation regex skips the extra commas the server writes.
- Covered by `app/src/test/.../ReportParserTest.kt` with synthetic HTML.

## Derived figures

- `ClockTime` (`data/ClockTime.kt`) reads the site's clock values (12-hour with or without
  seconds, and 24-hour), works out a duration from in and out (crossing midnight wraps), and
  formats durations and clock times.
- `ReportInsights.kt` computes the insight figures for both reports as pure functions of the
  parsed report. Unusual punches (before 5:00 am or after 11:30 pm) are excluded from averages
  and totals.
- The parser uses the site's duration column only when it has digits. Otherwise it uses the
  computed value.

## Theme

- `ui/theme/Color.kt`: brand palette and attendance status palette.
- `ui/theme/Theme.kt`: colour schemes, shapes, and `LocalStatusPalette` (the status colours for
  the current theme).
- `ui/theme/Type.kt`: typography.

## Important decisions

1. **Keep Navigation 3, Compose, and the current stack.** Upgrades are deferred until there is
   test coverage for navigation and for the report screens.
2. **`suspend` API instead of callbacks.** Gives main-thread delivery and cancellation with no
   extra framework.
3. **No repository layer for the attendance site.** It's a single HTTP client with four calls;
   a repository would add indirection without a second data source.
4. **Plain HTTP to the IP, the only server with the current app.** The domain's HTTPS endpoint does
   not serve it. This is a known security risk: credentials travel unencrypted. Cleartext is
   allowed only for that IP. Revisit when the server offers HTTPS.
5. **Header- and label-based scraping.** The site has changed its layout twice; position-based
   selectors broke both times.
6. **No dependency injection framework.** `App` holds the database and repository lazily.
