# ADR-015

# Treatment Groups, Automatic Resume and "Continue Where I Left Off"

## Status

Accepted (2026-11-29)

Builds on ADR-014 (pause and archive periods).

---

## Date

2026-11-29

---

## Context

Users sometimes stop a set of medications for a while and take another set instead (for example a seasonal course),
or pause several medications at once. Today a medication can only be paused one at a time ("Askıya Al" / "Devam
Et"), there is no way to set a date to continue, and a pause never shifts the schedule: "every X days" and cyclic
counting continue from the first start date and the treatment duration keeps running during the pause.

This is not about several people using the app: groups are sets of one person's medications. The word "profile" is
avoided in the app because it is commonly understood as "another person".

---

## Problem

How can the user pause and resume sets of medications in one step, optionally until a date, and decide whether a
pause shifts the schedule — without making the active/paused state of a medication ambiguous?

---

## Options Considered

### Membership

1. **One group per medication.** Rejected by the owner: a medication can belong to several courses.
2. **Several groups per medication, last action wins.** Rejected: resuming one group would restart a medication the
   user just paused through another group.
3. **Several groups per medication, the medication runs while at least one of its groups runs.** Chosen.

### Where the state lives

1. **Compute "paused" on the fly from groups everywhere.** Rejected: about 33 places check `isSuspended`; every one
   would need the groups.
2. **Keep `isSuspended` as the single "inactive" flag and derive it when anything changes.** Chosen.

### Schedule after a pause

1. **Always continue by the calendar (status quo).** Rejected as the only behaviour: wrong for courses that must be
   completed (e.g. a 10-day course paused for 3 days).
2. **Always continue where it stopped.** Rejected as the only behaviour: wrong for medications tied to the calendar.
3. **Ask on resume, only for medications it affects.** Chosen.

---

## Decision

### Groups

- A treatment group has a name and a paused/running state. A medication may belong to any number of groups, or none.
- Groups are managed on the medications screen; deleting a group never deletes medications.
- A medication is **inactive** when it is paused on its own ("Askıya Al") **or** when it belongs to at least one
  group and **all** of its groups are paused. Archived medications are not affected by groups.
- `isSuspended` stays the single flag the rest of the app reads; it is recomputed from the medication's own pause and
  its groups whenever either changes. The medication's own pause is stored separately.
- When a medication becomes inactive or active again because of its groups, a pause period with reason "group" is
  opened or closed (ADR-014), so its days stay empty in every screen.
- Deleting a paused group turns the pause of medications that were inactive only because of it into their own pause:
  they stay paused.

### Several medications at once

- Several medications can be selected and paused, resumed or added to a group together. This is the same as doing it
  one by one.

### Automatic resume

- When pausing a medication or a group, the user may pick a date. At the start of that day (midnight, local time) it
  resumes on its own and a notification says so. If the phone was off or the alarm was missed, the next app start,
  phone start or daily repair catches up.

### Continue by the calendar or where it stopped

- On resume, only for medications with "every X days", a cyclic schedule or a treatment duration, the user chooses:
  - **by the calendar** (as today): counting continues from the first start date;
  - **where it stopped**: the counting and the treatment end move later by the number of whole days of that pause.
- With an automatic resume date the choice is made when pausing.
- Days before the pause are never affected. Medications without such a schedule are not asked.

### Pause history

- The pause periods of a medication (own, group, archive) are listed in its details and in the PDF report.

### Data and backup

- New tables for groups and memberships; the medication's own pause flag; on pause periods a planned resume date and
  the shift chosen on resume. Database version 25 → 26; existing paused medications become "paused on their own".
- Backup format 4 includes all of it; older backups still restore.

### Unchanged

- Adherence rules, alarms of active medications, the archive.
- No medication is ever suggested; groups and choices are entirely the user's.

---

## Consequences

### Positive

- One step to stop or start a course, optionally until a date.
- Courses that must be completed can be continued where they stopped.
- The rest of the app keeps reading one flag.

### Negative

- More state to keep consistent: every change goes through one place that updates flags, pause periods, upcoming
  reminders and alarms together.
- A medication in several groups can be confusing; its card says why it is paused (own pause or which groups).
- Another migration and backup format.

---

## References

- ADR-014 Pause and Archive Periods
- `domain/usecase/FrequencyCalculator.kt`, `domain/usecase/MedicationUseCases.kt`, `core/notification/AlarmScheduler.kt`
- `docs/product/reminders.md` (Paused and Archived Medications)
