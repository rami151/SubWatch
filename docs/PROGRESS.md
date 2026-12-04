# SubWatch Progress

## Current step
All steps completed (Implementation plan finished)

## Pending pull request
None.

## Done
| Step | Commit hash | Date |
|---|---|---|
| Step 1: Theme and navigation skeleton | `43f529d` | 2026-11-01 |
| Step 2: Billing and cost logic, tests first | `38208a4` | 2026-11-01 |
| Step 3: Room data layer per cahier section 8.3 | `b6b6b54` | 2026-11-01 |
| Step 4: Notification spike on branch spike/notifications (never merged) | `570cbce` | 2026-11-01 |
| Step 5: Formulaire, Abonnements list and Fiche, matching Figma designs | `f33e5f4` | 2026-11-24 |
| Step 6: Dashboard and reminders | `4e8c6c8` | 2026-11-28 |
| Step 7: P2 features | `2fcfdb7` | 2026-11-28 |
| Step 8: Quality and release prep | `3d374ca` | 2026-11-28 |
| Step 9: Report support | `6a425f2` | 2026-11-28 |

## Decisions made during the build
- Pre-approved decisions D1 to D8 recorded in PLAN.md.
- **Design source of truth**: Switched from `docs/design/` images to the live [Figma design file](https://www.figma.com/design/3AGWKq5YJaOWEkUHlsqJN9/SubWatch) (`3AGWKq5YJaOWEkUHlsqJN9`). Theme tokens (light/dark) and typography (Gelasio Bold) corrected to match Figma.
- Step 5 decisions: common currency list (15 ISO currencies), decimal amount input in major units converted to minor units, sort mode reset on fragment creation, Archiver button visible but disabled on Fiche pending Step 7.
- Step 6 decisions: multi-currency summary stacked cards (matching Figma 5:2), pure-Java ReminderSelector with injected Clock (D6), OneTimeWorkRequest self-rescheduling daily reminder (D3, RG13), upcoming list with 5 items and empty state (Figma 9:3278).
- Step 7 decisions: Canvas-drawn donut chart without third-party libraries (D1), non-default currency exclusions card in stats (D2), SharedPreferences for theme and default currency (D7, D8), FileProvider cache sharing for CSV export (D8), undo snackbars for archive/reactivation.
- Step 8 decisions: exhaustive audit documented in docs/AUDIT.md, 200 subscriptions mock generator wired under BuildConfig.DEBUG, R8 whole-program optimization and shrinking enabled for assembleRelease with proguard-rules.pro.
- Step 9 decisions: complete project report outline documented in docs/REPORT_OUTLINE.md covering technical, architectural, testing, and git chronology without generating prose text.
- UI fix: custom segmented bottom navigation bar matching Figma 5:127/6:260 ensuring tab label text is enclosed inside the active 12dp pill button rather than below an empty M3 indicator icon container.
- Post-step-9 Tunisian & UX refinement (`fa3db95`, 2026-12-04): replaced 200 generic test subscriptions with 15 Tunisian-market items all in `TND`, changed initial default currency (Preferences & Formulaire) to `TND`, updated Dashboard to show a single card for the configured default currency with live refresh, removed Statistiques excluded-currency card and refreshed stats on currency change, and placed `CoordinatorLayout` strictly above `bottomNav` so tabs and the `+ Ajouter` FAB never overlap.

## Cahier changes to apply
- **RG3 rounding sentence**: Calculations are exact (annual cost in minor units = amount x cycles per year). Rounding (HALF_UP) is only applied when displaying monthly equivalent, and totals are summed before rounding.
- **RG6 is_trial flip**: When a trial end date has passed, `is_trial` becomes false and the next due date is recomputed.
- **RG1 cycle lengths and definition of today**: Weekly = 7 days, monthly = 1 month, quarterly = 3 months, yearly = 12 months. Today is local date from device clock (injected `Clock` in tests).
- **Section 8.4 self-rescheduling reminders**: Reminders use a self-rescheduling OneTimeWorkRequest (unique name, REPLACE), not a PeriodicWorkRequest.

## Manual checks pending
- Verify Step 1 UI on device / emulator: 3 bottom navigation tabs, large CollapsingToolbar with gear icon on main tabs, back arrow on Fiche and Settings, close (X) on Formulaire, bottom bar hidden on Formulaire and Settings.
- Verify Step 5 UI on device / emulator: Formulaire (creation & editing with date pickers), Abonnements list (sorting & empty state), and Fiche (details and deletion confirmation).

## Open questions
None.
