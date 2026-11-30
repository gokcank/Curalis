# ADR-016

# Bottom Navigation, No Home Hub, and a Light Gradient Theme

## Status

Proposed (2026-11-30)

Changes the "design identity" rule of the 2026-08-27 design rollout (section colors on list/hub screens). Builds on
ADR-005 (Material Design 3 as foundation).

---

## Date

2026-11-30

---

## Context

A design review on the emulator (13 screens, light, dark and 130 % font) found why the app feels heavy:

- The light theme is built from mid greys: background #C9C9C9, surface #D3D3D3, cards (`surfaceVariant`) #B0B0B0.
  Dark and AMOLED look much lighter by comparison.
- Every section is one level below a home hub of six large colored tiles. The main daily job (today's doses) is a
  small strip of times without names.
- A dose card in the daily timeline is about 120–130 dp tall, with a full-width action button on every card; a
  sticky date card and week strip take about a third of the screen. About 3.5 doses fit on a screen.
- A medication has no page of its own: its actions open inside the list card. Top bars carry up to four icons
  without labels.
- The same doses appear in three places (timeline, calendar, analytics), each reached differently.

Both reference apps reviewed internally use a bottom navigation bar, give each medication its own page and keep
status warnings in one place. Nothing is copied from them.

Designs were explored in Google Stitch (project "Curalis tasarım", owner's account). The owner chose the tabs and the
light theme from those drafts and an interactive prototype.

---

## Problem

How can the daily job be one tap away, every section be reachable without a hub, and the light theme look calm and
light — without losing any feature or changing reminder, adherence or data behavior?

---

## Options Considered

### Navigation

1. **Keep the home hub, polish it.** Rejected: the hub itself is the extra level.
2. **Four tabs: Today · Medications · History · Health.** Chosen.
3. **Four tabs with "More" instead of "Health".** Rejected: health records deserve a named place; settings fit in the
   top bar.
4. **Five tabs (Measurements as its own tab).** Rejected: narrow tabs, and measurements are one of five health records.

### Light theme

1. **Near-white neutral.** Considered: clean, but drops the section gradient the app is known for.
2. **Warm cream.** Considered: soft, but cards and background separate less.
3. **The section gradient on every screen, fixed to the viewport, with white bordered cards.** Chosen. The owner's
   prototype showed that cards stay distinct when the gradient is fixed to the screen rather than stretched over a
   long page.

### Scope

- Easy mode and several people (profiles) are left for separate plans. The structure leaves room for them (for
  example a person switcher in the top bar); profiles would need their own data-model ADR.

---

## Decision

### Navigation

- A bottom navigation bar with four tabs, labels always visible:
  - **Bugün (Today):** the day's doses — the daily timeline becomes this screen. The app opens here.
  - **İlaçlar (Medications):** the medication list; each medication gets its own page.
  - **Geçmiş (History):** the adherence calendar and analytics on one screen, and the PDF report.
  - **Sağlık (Health):** measurements, symptoms, daily notes, appointments and doctors (emergency contacts stay
    under doctors).
- Settings is an icon in the top bar of the tab screens; About moves into Settings.
- The bar shows only on the four tab screens. Forms, detail pages and settings hide it and use Back.
- Each tab keeps its own back stack: returning to a tab shows the screen the user left.
- The home hub screen is removed. What it held moves:

| Home hub item | New place |
|---|---|
| Today's doses strip, next dose | Today (summary and "next" card) |
| Reminder-problem banner, time-zone-change dialog | Top of Today |
| Streak and adherence percentage | Today summary |
| Section tiles | Bottom bar tabs; Health lists the five records |
| Next appointment card | Health (and a small row on Today when it is today) |
| PDF report | History top bar |
| Calendar icon | History tab |
| Settings, About | Top-bar settings icon; About inside Settings |
| Exit confirmation | Back on Today |

- Notifications and the widget open the matching place: "missed while off" and the evening summary open Today,
  backup failure opens Backup, PIN recovery opens app-lock settings; others open Today.
- Larger screens use the same bottom bar for now; a navigation rail may mirror it later (design-system.md).

### Light theme

- Every light screen draws the section gradient (light blue → light mint → light cream) fixed to the screen, so the
  full gradient is visible at any scroll position.
- Cards are white with a thin `outlineVariant` border and a soft shadow; secondary surfaces (chips, fields) are very
  light grey. The top bar and bottom bar are slightly translucent in the gradient's end colors.
- Dark and AMOLED themes do not change.

### Section colors

- Section colors stay as identity, but as **accents** — icons, chips, the selected tab, the add button and small
  headers — not as full-color tiles or header cards. Each medication shows its own color.
- Add/edit forms keep accent-only color; settings and utility screens keep `colorScheme.primary`; the PIN lock screen
  is unchanged.

### Unchanged

- Reminder engine, adherence math (`DoseAdherence`), taken-time rules, "from today / from tomorrow" rules, treatment
  groups, data and backups. Every action that exists today stays available; only its place changes.

---

## Consequences

### Positive

- Today's doses are the first screen; most actions are one tap from it.
- Every section is one tap from anywhere at the top level; no hub level.
- A light theme that looks light, keeps the app's gradient identity and keeps status colors readable.
- Medication actions are on a page of their own instead of inside list cards.

### Negative

- A large UI change: users must find moved items (PDF in History, About in Settings).
- The navigation graph, the timeline, the medication list, the calendar/analytics and every card style change; risk
  of regressions in back behavior and notification entry points.
- The "full section color on list/hub screens" rule is replaced; `AGENTS.md` and the design docs change with it.

---

## References

- ADR-005 Material Design 3 as Foundation
- `docs/design/ui.md` (Primary Navigation, Home Screen), `docs/design/design-system.md` (Color Philosophy, Bottom
  Navigation)
- `core/navigation/NavGraph.kt`, `core/navigation/OpenDestination.kt`, `core/theme/Color.kt`,
  `core/theme/SectionColors.kt`
