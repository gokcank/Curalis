# ADR-014

# Pause and Archive Periods

## Status

Accepted (2026-11-28)

---

## Date

2026-11-28

---

## Context

A medication can be paused ("Askıya Al" / "Devam Et") or archived ("Sadece İlacı Sil" / "Arşivden Çıkar"). Both are
stored only as flags on the medication (`isSuspended`, `isArchived`); the time the medication was paused or archived
is not stored.

Doses of past days that have no stored reminder row are computed on the fly from the medication's schedule
(`GetRemindersBetweenDatesUseCase`), which feeds the daily timeline, calendar, home screen, widget, PDF report,
analytics and evening summary. While a medication is paused or archived it is skipped. Once it is resumed or
unarchived, the computation no longer knows the medication was inactive, so the days in between get doses again.

Verified on the emulator with 1.9.0 on 2026-11-28: after a three-day pause (and, separately, a three-day archive),
those days show "Bekliyor" doses with "Aldım / Atla" in the timeline (including the rest of the day the pause
started) and the calendar marks them "some doses not taken". The adherence percentage is not affected (unmarked
doses are not counted), but the screens are misleading and "Tümünü Al" on such a day would record doses that were
never taken and lower the stock.

---

## Problem

The app has to know when a medication was inactive, also after it became active again.

---

## Options Considered

1. **Store a start time on the medication only.** Rejected: a second pause overwrites the first, and the earlier
   pause days would show doses again.
2. **Write placeholder reminder rows for the inactive days.** Rejected: rows for days nobody was supposed to take
   anything, a new reminder state that every screen and the adherence rule must ignore, and no record of the
   period itself.
3. **A table of inactive periods per medication (start, optional end, reason).** Chosen. It also gives a pause
   history for the planned treatment groups (pause a group, resume on a date).

---

## Decision

- New table `medication_pauses`: one row per inactive period of a medication with its reason (paused or archived),
  start time and end time (empty while the period is open). Deleting a medication deletes its periods.
- Pausing or archiving opens a period at that moment; resuming or unarchiving closes it at that moment.
- No dose is shown for a time inside a period, on any screen. On the day the medication becomes active again, doses
  after that moment are shown; doses before it are not.
- Database version 24 → 25. The migration opens a period at upgrade time for every medication that is already paused
  or archived (the real start is unknown).
- Backups include the periods. Restoring an older backup without them opens a period at restore time for paused or
  archived medications.

### Unchanged

- Adherence rules (`DoseAdherence`), interval and cyclic counting and the treatment duration: a pause still does not
  shift them. Letting the user choose "continue by the calendar" or "continue where I left off" belongs to the
  treatment group design.
- Upcoming reminders and alarms: still removed when pausing or archiving and set again when resuming.

---

## Consequences

### Positive

- Inactive days stay empty in every screen, the PDF report and the calendar, however many pauses there were.
- A pause history exists for later features (treatment groups, an optional automatic resume date).

### Negative

- One more table, a migration and backup format change to maintain.
- For medications already paused or archived before the update, the days between the real start and the update can
  still show doses; there is no way to recover that start time.

---

## References

- `domain/usecase/GetRemindersBetweenDatesUseCase.kt`, `domain/usecase/MedicationUseCases.kt`
- `docs/architecture/database.md`, `docs/product/reminders.md`
- ADR-006 Room Database
