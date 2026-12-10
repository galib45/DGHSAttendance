# Server Response Analysis

Checked on 2026-12-10 and 2026-12-11 with an authenticated session. Two pages were read in full:
- Individual report: `POST /report/individual_attendance`, HRIS 203895, 02/12/2026 to 10/12/2026.
- Daily summary: `GET /report/daily_attendance/10002208` (Sreepur Upazila Health Complex).

## Individual report

### Added (shown in the app)

| Column or field | Where on the site | Where in the app |
|---|---|---|
| Mobile | Summary `Mobile :` label | Summary card. Tap to open the dialler. |
| Print date | Summary `Print Date :` label | Summary card footer ("Report generated …") |
| Work date, facility, in, out, status, type | Detail table | Attendance cards (already used before) |
| Hour:Min | Detail table, always the literal "H M" | Replaced by a duration worked out from in and out |

Figures computed from the rows (not columns on the site):
- On-time and late counts, days, missing check-outs.
- Average check-in, using morning punches only (before 12:00 pm).
- Average hours per day and total hours, over every day that has both punches.

### Not added

| Column or field | Reason |
|---|---|
| SL | Row number, no meaning on its own |
| Chart data (`myChartjobs_product`) | Repeats the summary counts (present, absent, leave) |
| Designation, facility name, total days, percentage, biometric and HRM photos | Already shown before this round |
| Weekend and holiday counts | Shown on the summary (already used) |
| Excel export, PDF manual link, jQuery date picker | Page furniture, not data |

## Daily summary

### Added (shown in the app)

| Column or field | Where on the site | Where in the app |
|---|---|---|
| Mobile | Table column | Each staff card. Tap to open the dialler. |
| B.Type (FACE) | Table column | "Face verified" count in the insights card |
| Print date | Header `Print Date :` label | Summary card row "Generated" |
| Designation groups | Designation column | "Largest groups" list in the insights card |
| Duration | Not sent | Worked out from in and out, shown on each card |

Figures computed from the rows: attendance rate, on-time and late counts among present staff,
missing check-outs, average morning check-in, and status filter counts.

### Not added

| Column or field | Reason |
|---|---|
| SL | Row number |
| Hour:Min | Empty on the site (always "H M" or blank), so the app works out durations itself |
| Present / absent / leave counts in the header and chart | The site's own figures are wrong (Present 0). The app counts the rows instead and says so on screen. |
| Chart data | Same wrong counts as the header |
| Division, district, upazila, code, total staff | Already shown before this round |

### The present count

The site's header and chart say "Present: 0". The rows show 50 present, 14 absent and 3 on leave,
with all 50 present verified by face. The app keeps its recount, which matches the rows. This is
a server-side bug.

## Other notes

- The server is reachable over plain HTTP only, at `103.247.238.92`. Credentials and session
  cookies travel unencrypted. See `PROJECT_AUDIT.md`.
- Some punches on the site read 12:00 or 12:01 am. These count as morning punches in the average
  check-in, which lowers the average. Whether they are real is a question for the site's data
  owners.
