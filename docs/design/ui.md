# User Interface

## Purpose

This document defines the user interface principles, navigation structure, screen organization, and interaction patterns of Curalis.

It describes how users interact with the application rather than how components are visually styled.

Visual appearance is defined separately in `design-system.md`.

---

# Goals

The interface should be:

- Simple
- Predictable
- Accessible
- Calm
- Efficient
- Consistent

The UI should reduce cognitive load and support daily medication management without overwhelming the user.

---

# Design Philosophy

The interface should prioritize clarity over decoration.

Users should always know:

- Where they are.
- What they can do.
- What just happened.
- What will happen next.

---

# Navigation Principles

Navigation should remain shallow and predictable.

Users should reach frequently used functionality with as few interactions as practical.

Avoid deep navigation hierarchies.

---

# Primary Navigation

The application should expose only the most important sections through primary navigation.

Primary navigation is a bottom bar with four tabs, labels always visible (ADR-016):

- **Bugün (Today):** the day's doses. The app opens here.
- **İlaçlar (Medications):** the medication list and each medication's own page.
- **Geçmiş (History):** adherence calendar and statistics on one screen, and the PDF report.
- **Sağlık (Health):** measurements, symptoms, daily notes, appointments and doctors.

Settings is an icon in the top bar of the tab screens; About is inside Settings. The bar shows only on the four tab
screens; forms, detail pages and settings hide it. Each tab keeps its own back stack.

---

# Screen Responsibilities

Every screen should have one primary purpose.

Avoid mixing unrelated workflows on the same screen.

---

# Today Screen

There is no separate home hub (ADR-016). The Today tab is the first screen.

It should prioritize today's information rather than all available information:

- Warnings that need action (reminder problems, time-zone change)
- A short summary: doses taken today and adherence
- The next dose, with one-tap "take" and "snooze"
- Today's doses as compact rows grouped by time of day; tapping a dose opens its actions
- Today's appointment, if any

---

# Medication Screen

The Medication screen manages medication records.

Users should be able to:

- Browse medications
- Search medications
- Filter medications
- Add medications
- Edit medications
- Archive medications

The list shows simple cards: the medication's color and shape, its name, its times and frequency, and a status only
when one needs attention (paused, treatment ended, low stock). Rarely used list actions (share the list, refill
history, create a treatment group, PDF report) are named items in the top bar's "more" menu. A long press starts
selection (ADR-015).

Tapping a card opens the medication's own page (ADR-016): its details, schedule, stock with "add a box", groups,
recent doses and notes, and its actions (edit, pause or resume, remove from a group, end treatment, delete). An
as-needed medication has "take now" both on its card and on its page.

---

# Reminder Screen

The Reminder screen focuses exclusively on reminder management.

It should not become a medication editor.

---

# Inventory Screen

Inventory management should remain independent from reminder management.

Users should immediately understand:

- Current quantity
- Remaining supply
- Refill status

---

# History Screen

History should provide chronological insight.

Historical information must remain read-only unless correction workflows exist.

The History tab holds the calendar and the statistics on one screen, switched by a "Takvim | İstatistik" control at
the top (ADR-016); the PDF report is in its top bar. In the calendar, the month and the selected day's doses scroll
together; the day's doses use the same compact rows as the Today screen (color and shape, name, time, state).
Each past day is colored by its doses: all taken on time, some not taken or taken late, a missed dose, or no doses
scheduled. Today counts only doses whose time has passed (a dose still waiting for its time is not "not taken"); if no
dose is due yet, today shows only an outline, like a future day.

---

# Settings

Settings should contain application configuration only.

Medical information should never be hidden inside settings.

Settings are grouped in white cards under section titles (ADR-016). A setting that opens another screen is a whole
tappable row with an icon, a title, a short description and an arrow; there are no separate "Manage" or "View"
buttons. Theme is a three-way segmented control; the timeline slot hours are one dropdown per line.

# Health Screen

The Health tab lists its five sections (measurements, symptoms, daily notes, appointments, doctors) with their
section-colored icons (ADR-016). Above them, two summary cards appear only when there is data: the next appointment
not yet visited and the most recent measurement, each as entered by the user and never interpreted. Tapping a card
opens its list.

---

# Information Hierarchy

Important information should receive the highest visual priority.

Recommended order:

1. Critical
2. Time-sensitive
3. Frequently used
4. Supporting information

---

# User Actions

Primary actions should always be obvious.

Secondary actions should never compete visually with primary actions.

Destructive actions should require confirmation where appropriate.

---

# Search

Search should be available wherever users manage large collections.

Search should provide immediate feedback.

Empty searches should remain informative.

---

# Forms

Forms should:

- Minimize typing
- Prefer selection when practical
- Validate continuously
- Explain errors clearly

---

# Empty States

Every empty state should explain:

- Why nothing is shown.
- What the user can do next.

Avoid blank screens.

---

# Error States

Errors should:

- Explain the problem.
- Explain possible recovery.
- Avoid technical language.

---

# Loading States

Loading indicators should communicate progress without blocking unnecessary interaction.

Avoid indefinite loading whenever possible.

---

# Feedback

Every meaningful user action should receive appropriate feedback.

Examples:

- Success
- Warning
- Error
- Information

Feedback should be immediate and understandable.

---

# Confirmation

Only ask for confirmation when the action is:

- Destructive
- Difficult to reverse
- Safety-critical

Avoid confirmation fatigue.

---

# Notifications

Notifications should support—not interrupt—the user's workflow.

Only important events should trigger attention-grabbing notifications.

---

# Accessibility

The interface must follow the principles defined in `accessibility.md`.

Accessibility should never be treated as an optional enhancement.

---

# Responsiveness

The interface should adapt gracefully to:

- Phones
- Foldables
- Tablets
- Larger screens

Layouts should scale without changing interaction patterns.

---

# Consistency

Identical actions should behave identically throughout the application.

Users should never need to relearn common interactions.

---

# Future Evolution

New features should extend the existing interaction model instead of introducing entirely new paradigms.

Consistency should be preserved as the application grows.

---

# References

- philosophy.md
- product.md
- accessibility.md
- design-system.md