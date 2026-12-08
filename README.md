# DoseMate – Smart Medicine Reminder (Android · Java · XML · Room)

DoseMate reminds people to take the right medicine at the right time, lets them mark doses straight from the notification, warns them before pills run out, and shows how well they stick to their treatment.

## Features
| Area | What it does |
|---|---|
| Accounts | Register / login, PBKDF2-hashed passwords, edit profile, change password, delete account |
| Today | Dashboard with greeting, progress ring, next dose, Take / Skip / Undo for each dose |
| Medicines | Add / edit / delete, search, dosage, form, up to 6 times, start date, ongoing or fixed days, colour, notes, pause |
| Reminders | Exact alarms (with fallback), notification actions **Taken / Snooze / Skip**, survive reboot & time-zone change |
| Refill | Optional pill count that drops on every "Taken" and raises a refill alert at your threshold |
| History | 7-day adherence %, daily bar chart, taken/skipped/missed counts, recent activity log |
| Settings | Light / dark / system theme, snooze length, reminders on/off, exact-alarm & notification shortcuts |
| Languages | English + Urdu (follows the phone language; Android 13+ per-app language setting) |
| Quality | Material 3, edge-to-edge (Android 15+), dark mode, input validation, accessibility labels, R8 shrinking |
| Tests | 14 JUnit unit tests in `app/src/test` — run with `gradlew test` or right-click the folder → Run Tests |

## Tech
- **Language:** Java 17 · **UI:** XML layouts + Material Components 3
- **Database:** Room (SQLite) – tables `users`, `medicines`, `dose_logs`
- **Background:** AlarmManager + BroadcastReceivers (reminder, notification actions, boot)
- **minSdk 26 (Android 8.0) · targetSdk 36 (Android 16)** – meets Google Play's current requirement

## Project structure
```
app/src/main/java/com/dosemate/app/
├── DoseMateApp.java              Application: theme + notification channels
├── data/                         Room entities, DAOs, AppDatabase, DoseRepository
├── reminder/                     ReminderScheduler, receivers, NotificationHelper
├── ui/SplashActivity.java        Routes to Login or Home
├── ui/auth/                      LoginActivity, RegisterActivity
├── ui/main/MainActivity.java     Bottom navigation host
├── ui/today/                     TodayFragment, DoseAdapter, DoseItem
├── ui/medicines/                 MedicinesFragment, MedicineAdapter, AddEditMedicineActivity
├── ui/history/                   HistoryFragment, HistoryAdapter, WeeklyChartView
├── ui/profile/                   ProfileFragment, PrivacyPolicyActivity
└── util/                         Prefs, PasswordUtils, TimeUtils, Validator, UiUtils, AppExecutors
```

## Run it
Open the folder in Android Studio → wait for Gradle sync → Run ▶.

## Publish it
See **PLAY_STORE_GUIDE.md**. Store graphics, listing text and the privacy policy page are in `store/`.
