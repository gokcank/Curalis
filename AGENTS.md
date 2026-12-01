# Curalis

Local-first medication and health tracker for Android (Kotlin, Jetpack Compose, Material 3, Hilt, Room).

## Build & test
- Verify every change: `./gradlew testDebugUnitTest lintDebug` — all unit tests pass, lint clean
  (fix new warnings, e.g. PluralsCandidate → `<plurals>`; do not add them to `app/lint-baseline.xml`).
- Release APK: `./gradlew assembleRelease` (signed from `local.properties`; builds without it).
- CI (`.github/workflows/android.yml`): JDK 17, Gradle wrapper validation, `./gradlew test assembleDebug`.
- Test UI on the **release** build (R8 is on). Install with `adb -s <serial> install -r app/build/outputs/apk/release/app-release.apk`.
- Use only the test AVD `Pixel_8_Api_34`; serials change and other projects' emulators may run. Check
  `adb -s <serial> emu avd name` before every command.
- **Never run `./gradlew install*` or `connected*`**: they target every attached device, including a personal phone.
  Use `assemble*` + `adb -s <serial>`.

## Layout
- Code root `app/src/main/java/com/gokcank/curalis/`: `core/` (notification = reminder engine, work, theme,
  security, utils/PdfReportGenerator, widget), `domain/` (model, usecase), `data/` (Room DB, backup, provider),
  `presentation/` (one Compose screen + HiltViewModel per folder).
- Room schemas in `app/schemas/`; migration chain in `data/local/DatabaseMigrations.kt` (`CURALIS_MIGRATIONS`).
  Every schema change needs a migration + `DatabaseMigrationsTest` coverage.
- Drug dictionary: `app/src/main/assets/database/medications.db`, rebuilt by `tools/build_titck_dictionary.py`.
- Tests use Robolectric; new DAO/repository methods need overrides in the private fake repositories inside test files (e.g. `FakeReminderRepository`).
- `CHANGELOG.md` is English, one entry per version (`## [x.y.z] — versionCode N`).

## Documentation is the source of truth
- If code conflicts with `docs/`, the docs win until intentionally updated. Do not silently change documented behavior.
- Before implementing, read: `docs/index.md` → `docs/foundation/philosophy.md` → `docs/product/product.md` →
  `docs/architecture/architecture.md`.
- Read on demand, by topic:
  - Reminders: `docs/product/reminders.md` · Database: `docs/architecture/database.md`
  - Providers: `docs/architecture/providers.md` · Sync: `docs/architecture/sync.md`
  - Medical logic: `docs/compliance/medical-safety.md` · Privacy: `docs/compliance/privacy.md`
  - UI: `docs/design/ui.md`, `docs/design/design-system.md` · Security: `docs/engineering/security.md`
  - Coding: `docs/engineering/coding.md` · Testing: `docs/engineering/testing.md` · ADRs: `docs/adr/`
- When behavior changes, update the docs (and roadmap/glossary if needed); the change is not done until then.
  If docs are missing, propose them before implementing.
- Conflict priority: philosophy → product → architecture → topic docs → ADRs → code.
- **ADR rule**: propose an ADR and pause implementation until it is accepted when a change affects architecture,
  project structure, data model, public APIs, provider integrations, security, privacy, sync, the design system,
  development workflow or long-term direction.

## Project rules
- **Architecture boundaries**: UI → ViewModel → UseCase → Repository → Provider/DB. Business logic stays
  framework-independent.
- **Medical safety**: never implement medical advice, dosage or treatment recommendations, or diagnosis. Medication
  data comes only from the trusted provider (TİTCK dictionary) or explicit user input.
- **Privacy**: no unnecessary data collection; cloud features stay optional; user data belongs to the user.
  Never log sensitive information or disable certificate validation.
- **Dependencies**: check necessity, maintenance, license and long-term viability first.
- **Reference app anonymity**: internal reference apps (more than one) are used as benchmarks in chat and local,
  git-ignored review files only. Their names must never appear in code, comments, UI strings, commit messages or
  public docs; say "a reference app". Never copy their code, text, images or sounds. All work stays original.
- **Agreed reminder/adherence behavior** (time changes "from today/tomorrow", late dose = half weight, binding
  treatment duration, single-dose reschedule, taken-time rules): do not change without asking. Adherence math lives
  only in `DoseAdherence`; DST-safe day math only via `FrequencyCalculator.calendarDaysBetween`.
- **Design identity** (ADR-016): bottom bar Bugün · İlaçlar · Geçmiş · Sağlık, no home hub; light theme =
  section gradient fixed to the screen + white bordered cards; section colors as accents only (no full-color tiles),
  add/edit forms accent only, settings/utility screens `colorScheme.primary`; PIN lock screen untouched. Use `core/theme/SectionColors.kt` +
  `rememberSectionThemeMode()`; no per-screen color constants. Allow text wrapping (large fonts).
- **Distribution**: sideloaded APKs via GitHub releases only (not on Google Play). Do not suggest Play uploads, AABs,
  store listings or Play policy work unless asked. Keep `USE_EXACT_ALARM`.
- Release notes and store-facing text: **Turkish only** by default.
- Each release: bump the static version badge in `README.md` and `README.tr.md` (a live GitHub badge does not load).

## Status (as of 2026-12-01)
- Project status: **active** (set 2026-11-18; source of truth: the brain page).
- Latest version **1.11.1 (versionCode 23)**, released 2026-12-01 (GitHub `v1.11.1`; 1.11.0 was never released): calendar marks today
  by past-due doses only, dark-theme progress tracks visible. 1.11.0: new layout per ADR-016 (bottom bar Bugün · İlaçlar · Geçmiş ·
  Sağlık, Today screen, medication page, History with calendar and statistics, Health summary, light gradient theme).
  1.10.2: unanswered past doses settled on start; 1.10.1: TİTCK dictionary of 27.11.2026; 1.10.0: treatment groups
  (ADR-015). Room DB version 26, backup format 4.
- Redesign per ADR-016 done (9 steps). Designs: Google Stitch project "Curalis tasarım". Easy mode and profiles wait
  for their own plan.
- Revision plan (22 steps) and data-safety plan (ADR-011: automatic folder/Drive backup, DB rescue copy, PIN
  recovery, startup alarm repair) are done.
- License: **all rights reserved** (ADR-012); README in English and Turkish, screenshots in `docs/screenshots/`.
  The add-medication form, easy mode and profiles wait for a separate design session.
- Screen-reader rules (toggle rows, silent decorative icons, named choices): `docs/compliance/accessibility.md`.
- Robolectric tests run on API 34 (`app/src/test/resources/robolectric.properties`): API 36 needs Java 21, API 35/36
  break on a font-copy error. Verify with `./gradlew test` (debug + release), not only `testDebugUnitTest`.

## Open items
- The calendar's "Doz Kayıtları" list once said "no dose records" for today while the timeline showed today's doses;
  not reproduced on 2026-11-30 (1.10.2 and the History redesign), cause unknown.
- The ADR-016 screens were never checked with a real screen reader (TalkBack): spoken order, single-pass dose rows,
  calendar days and button names are unverified. TalkBack 12.2 is installed on the test AVD (off), but driving it over
  adb was unreliable on 2026-12-01 (swipe gestures and key shortcuts ignored, taps sometimes activate); needs a manual
  pass or another method.
- System bars and display modes (checked 2026-12-01 on the test AVD in 3-button and gesture navigation, font 1.3 with
  display density 520, landscape, keyboard; screen-reader check is a separate item above):
  - Onboarding, app lock and database-recovery screens apply no system-bar insets (root `Column(fillMaxSize)` outside
    any Scaffold in `presentation/startup/OnboardingScreen.kt`, `presentation/lock/AppLockScreen.kt`,
    `presentation/startup/DatabaseRecoveryScreen.kt`): with 3-button navigation the onboarding "Continue" button sits
    under the navigation bar (seen on a phone, SM-G990E). Lock and recovery screens have the same shape, not seen yet.
  - Add/edit form ignores the keyboard inset: with the keyboard open the form does not shrink, so the lower fields and
    "Kaydet" stay behind the keyboard and cannot be scrolled into view (the focused field itself does scroll up).
  - Large font + large display size on Today: the week strip overflows (Saturday and Sunday cut off), and medication
    names in the "Sıradaki" card and dose rows are cut after 2 lines with "…" (`maxLines = 2` in
    `DailyTimelineScreen.kt`), against the "allow text wrapping" rule.
  - Landscape works and scrolls, but top bar + bottom bar + navigation bar leave a very short content area; cards
    stretch to full width. Low priority.
  - Fine in 3-button navigation: tab screens, bottom bar, add button, medication page, dose sheet, end of Settings.
- Privacy policy (`PRIVACY_POLICY.md` and the in-app text) is outdated (no automatic backups); on hold by the user.
- Remove the unused `WEB_CLIENT_ID` BuildConfig field from `app/build.gradle.kts`.
- PDF: preview card lacks the late-dose count; archived medications still appear in the medicine-cabinet list.
- The per-time dose field exists in the model but not in the form, so every take decrements stock by 1.
- The form resets the initial stock to the current stock on every save, so "add a box" adds the last entered stock.
- A dose that turns missed leaves its "Son hatırlatma" notification in the shade with stale text.
- A new medication's default color `#1E88E5` is not in the 7-color palette, so no color shows as selected in the form.
- Daily timeline often jumps back to the top after a scroll on the emulator (not checked on a phone; cause unknown).

## More context
Background, decisions and history are in the second brain: `/home/gokcank/ikinci-beyin/projects/curalis.md` (read on demand).
