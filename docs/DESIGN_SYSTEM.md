# Design System

Brand: **clinical teal with saffron accents**. Teal carries structure and actions. Saffron marks
emphasis and "late" status. Green, red and indigo are reserved for attendance status, so colour
always means something.

## Colour

Defined in `ui/theme/Color.kt`. Applied by `AppTheme` in `ui/theme/Theme.kt`. Dynamic colour is
off, so the palette is the same on every device.

| Role | Light | Dark |
|---|---|---|
| Primary (buttons, progress) | `#00695C` teal | `#7FD7C6` |
| Primary container (headers, gradient top) | `#B2EFE3` | `#00504A` |
| Tertiary (emphasis) | `#8A5A00` saffron | `#FFB95A` |
| Background | `#F4F9F8` | `#0E1514` |
| Surface container (cards) | `#E8F0EE` / `#E2EBE8` | `#192321` / `#232C2B` |
| Error | `#B3261E` | `#FFB4AB` |

### Attendance status colours

From `StatusPalette` (`LocalStatusPalette`). Always shown with the status text, never on colour
alone.

| Status | Light | Dark | Used for |
|---|---|---|---|
| On time / Present | `#1B7F4B` green | `#7DDCA3` | Present, On Time |
| Late | `#8A5A00` saffron | `#FFB95A` | Late |
| Absent | `#B3261E` red | `#FFB4AB` | Absent |
| Leave | `#5B4FB0` indigo | `#C4BCFF` | Leave, Maternity Leave |
| Holiday / weekend | `#00695C` teal | `#7FD7C6` | Holiday, Weekend |
| Unknown | `#6F7977` grey | `#899390` | Anything else |

`colorFor(status)` maps the site's status text to these colours.

### Contrast

Measured with the WCAG 2.x formula.

| Pair | Ratio | Result |
|---|---|---|
| Light: button label on primary | 6.61:1 | Pass |
| Light: title on primary container | 13.37:1 | Pass |
| Light: On Time green on background | 4.72:1 | Pass (lowest light value) |
| Light: Late saffron on background | 5.57:1 | Pass |
| Light: Absent red on background | 6.15:1 | Pass |
| Light: Leave indigo on background | 6.19:1 | Pass |
| Light: body text on insight card | 14.09:1 | Pass |
| Dark: button label on primary | 7.74:1 | Pass |
| Dark: title on primary container | 7.27:1 | Pass |
| Dark: all status colours on background | 10.55–11.12:1 | Pass |
| Dark: body text on insight card | 11.07:1 | Pass |

## Shape

`AppShapes` in `Theme.kt`: small 10 dp, medium 16 dp, large 22 dp, extra large 30 dp. Cards use
large; metric tiles use medium; buttons on Home use large; the status badges are pills.

## Typography

`AppTypography` in `Type.kt`. Headlines are bold (the default is regular). Titles are semi-bold.
Body sizes are the Material defaults so the layouts keep their proportions.

## Components

- **Home:** brand headline and subtitle over a teal gradient; two filled primary buttons (64 dp
  high); logout as a filled icon button with the label "Log out".
- **Login:** the same gradient; the form sits at the top and scrolls with the keyboard.
- **Insight cards** (`ui/view/Insights.kt` for the tile): a surface-container-high card with
  metric tiles on the surface colour. Used on both report screens.
- **Report cards:** the summary card keeps the photo, date range and percentage bar. Stat chips
  are merged for screen readers ("9 Total").
- **Filter chips** on the facility staff list: All, Present, Absent, Leave, Late, each with its
  count.
- **Status badges:** tinted background (12–15% alpha) with the status colour text.

## Layout

- Screen padding: 16 dp on lists, 24–32 dp on forms.
- Card gaps: 8–16 dp.
- Touch targets: at least 48 dp (126 px on the test device).

## Interaction patterns

- Date range: tap the field or the calendar icon to open the picker. OK stays disabled until both
  dates are chosen.
- Submit: the keyboard hides and the form scrolls to show the result. Messages sit above the
  keyboard.
- Staff card: long press copies the HRIS ID. A short tap shows the hint.

## Accessibility conventions

- Every icon button has a content description that states its action, and it changes with
  state ("Show password" / "Hide password").
- Field errors are attached to their fields as supporting text.
- Colour is never the only signal: status has text, and errors have text.
- Text scales to 2× without clipping on the login screen.

## Navigation

- Top app bar on every signed-in screen: teal container, back arrow when a page was opened from
  another page, menu icon on section roots.
- Side menu (drawer): Home, Daily Summary, Individual Report, and Log out. Choosing a section
  starts it from Home, so Back always returns to Home.
- Splash and login have no app bar or menu.

## Contrast

`tools/contrast_check.py` checks every text and background pair the screens use, in both themes.
The results are saved in `docs/CONTRAST_REPORT.txt`. All pairs pass WCAG AA (4.5:1 for text,
3:1 for borders). Status badges are drawn on the solid surface colour, not a tinted background,
so their text keeps its contrast.
