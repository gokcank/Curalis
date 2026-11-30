<h1 align="center">
  <img src="store_assets/logo.png" width="42" height="42" valign="middle" alt="Curalis logo" /> Curalis
</h1>

<p align="center">
  <b>English</b> · <a href="README.tr.md">Türkçe</a>
</p>

<p align="center">
  <a href="https://github.com/gokcank/Curalis/releases/latest"><img src="https://img.shields.io/badge/Release-v1.11.0-blue?style=for-the-badge" alt="Latest release" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-B125EA?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Offline_First-00897B?style=for-the-badge" alt="Offline first" />
</p>

<p align="center">
  <img src="store_assets/feature_graphic.png" width="100%" alt="Curalis feature graphic" />
</p>

**Curalis** is a local-first medication and personal health tracker for Android. It reminds you of your doses,
keeps track of what you took, and stores your medications, appointments, doctors and measurements on your phone.
Cloud backup is optional. The app is available in Turkish and English.

Curalis is distributed as an APK on GitHub; it is not on Google Play.

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/01-today.webp" width="200" alt="Today" />
  <img src="docs/screenshots/02-medications.webp" width="200" alt="Medications" />
  <img src="docs/screenshots/03-medication.webp" width="200" alt="Medication page" />
</p>
<p align="center">
  <img src="docs/screenshots/04-history.webp" width="200" alt="History" />
  <img src="docs/screenshots/05-health.webp" width="200" alt="Health" />
  <img src="docs/screenshots/06-alarm.webp" width="200" alt="Full-screen reminder" />
</p>

<p align="center">*Turkish interface, sample data.*</p>

---

## Install

1. Open the [latest release](https://github.com/gokcank/Curalis/releases/latest) on your phone and download the
   `Curalis-x.y.z.apk` file.
2. Open the file and allow installing apps from this source when Android asks.
3. Updates: install the new APK over the old one. Your data is kept.

After the first start, connect Google Drive in *Settings → Backup & Restore* and turn on **automatic backup**.
Backups are not encrypted unless you turn on "Encrypt backups"; if you do, write the password down: a new phone asks
for it once.

---

## Features

**Reminders**
- Exact-time reminders with a full-screen alarm, also on the lock screen. Take, snooze or skip from the notification.
- Daily, specific weekdays, every X days, or as needed. Time changes take effect from today or from tomorrow.
- Repeat reminders for an unanswered dose (count and interval adjustable); afterwards the dose counts as missed.
- Choice of reminder sound, optional spoken reminder, optional morning and evening summaries.
- Three lock-screen privacy levels: full, limited (no medication names), hidden.
- Warnings when reminders cannot work (notification, exact-alarm or battery permission missing), a troubleshooting
  screen, and a notice for doses missed while the phone was off.

**Medications**
- Built-in offline dictionary of 22,259 medications from the Turkish Medicines and Medical Devices Agency (TİTCK);
  search by name or active ingredient, Turkish characters in any case.
- Fill a medication by scanning the barcode or the 2D DataMatrix code on its box; the expiry date is read from the
  2D code.
- Form, meal instruction, color and shape icon per medication; treatment duration; archive.
- Each medication has its own page: schedule, stock, groups, recent doses and its actions.
- Stock tracking: every taken dose lowers the stock, a low-stock warning, "add a box" shortcut, stock history.
- Treatment groups: pause or resume a set of medications in one step (a medication may be in several groups and
  runs while one of them runs), or select several medications and pause them together. A pause can end on its own
  on a chosen date; medications taken every X days or for a set duration can continue where they stopped. Paused
  days stay empty, and each medication lists its pauses (also in the PDF report).

**Tracking and reports**
- Four tabs: Today, Medications, History, Health. Today shows the day's doses and the next one; History holds the
  monthly adherence calendar and statistics (late doses count half); a home-screen widget shows the day's doses.
- Measurements (blood pressure, blood glucose, weight, temperature, pulse, oxygen saturation), symptoms and daily notes.
- Doctors, appointments with reminders, emergency contact (picked from your contacts without contacts permission).
- PDF report of medications and adherence to share with your doctor; share the medication list as text.

**Privacy and data safety**
- Data stays on the phone. No account, no ads, no analytics or tracking libraries.
- Optional app lock with a PIN or biometrics; a forgotten PIN can be reset with the phone's own screen lock.
- Daily automatic backup to a hidden app folder in your Google Drive (the 30 newest are kept) and manual Drive backups,
  with no password to type. Optional "Encrypt backups": a password set once, stored on the phone, asked only on a new
  phone. Without it, Drive backups are protected by your Google account but readable on Google's servers.
- Manual export to a file, always encrypted with a password you enter.
- If the database file is ever damaged, a copy is kept before anything is deleted.

See [CHANGELOG.md](CHANGELOG.md) for the changes in each release.

---

## Architecture and tech stack

Clean architecture with one Compose screen and ViewModel per feature:

```text
UI (Jetpack Compose, Material 3)
      │
ViewModel (StateFlow)
      │
Use cases (framework-independent business logic)
      │
Repositories
 ┌────┴───────────────┬──────────────────────┐
Room database   TİTCK dictionary (SQLite)   Backups (Google Drive, file export)
```

- **Language:** Kotlin, Coroutines, Flow
- **UI:** Jetpack Compose, Material 3, Glance (widget)
- **Dependency injection:** Hilt
- **Storage:** Room; Android Keystore for the optional stored backup password
- **Scheduling:** AlarmManager (exact alarms), WorkManager
- **PDF:** Android `PdfDocument`
- **Barcode:** Google Play services code scanner (no camera permission)
- **Cloud (optional):** Google Identity Authorization API, Google Drive REST API (`appDataFolder`)

Developer documentation: [docs/index.md](docs/index.md). Architecture decisions: [docs/adr/](docs/adr/).

---

## Build

Requirements: JDK 17, Android SDK 36 (min SDK 26).

```bash
git clone git@github.com:gokcank/Curalis.git
cd Curalis

./gradlew assembleDebug                 # debug APK
./gradlew test lintDebug                # unit tests and lint

# Install on one device (find its serial with `adb devices`)
adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk
```

A signed release build (`./gradlew assembleRelease`) reads its signing settings from `local.properties`; without
them the build still works.

---

## Privacy and medical disclaimer

- **Privacy:** Curalis does not collect, track or sell your health data. Your data stays on your phone unless you
  turn on the optional Google Drive backup. See the [privacy policy](PRIVACY_POLICY.md).
- **Medical disclaimer:** Curalis is **not** a medical device and does not give medical advice, diagnosis or
  treatment or dosage recommendations. Medication data comes from the TİTCK dictionary or from what you enter.
  Always follow your doctor or pharmacist.

---

## License

Copyright © 2026 gokcank. All rights reserved. See [LICENSE](LICENSE).

The source code is public for reading only. Using, copying, modifying or distributing it requires prior written
permission. Versions up to and including 1.8.0 were published under the MIT License.
