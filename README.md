# DoseMate

An Android app that reminds you to take your medicines on time. You can mark a dose as taken straight from the notification, it warns you before your pills run out, and it shows how well you kept to your treatment over the last week. All data stays on the phone.

[![Android CI](https://github.com/umair935/DoseMate-Android/actions/workflows/android.yml/badge.svg)](https://github.com/umair935/DoseMate-Android/actions/workflows/android.yml)
![Java](https://img.shields.io/badge/Java-17-ED8B00?style=flat&logo=openjdk&logoColor=white)
![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat&logo=android&logoColor=white)
![Room](https://img.shields.io/badge/Room-SQLite-003B57?style=flat&logo=sqlite&logoColor=white)

<p align="center"><img src="docs/images/poster.jpg" alt="DoseMate overview" width="460"></p>

## Screenshots

<p>
  <img src="docs/images/01-today.jpg" alt="Today's doses at a glance" width="49%">
  <img src="docs/images/02-notification.jpg" alt="Act right from the notification" width="49%">
  <img src="docs/images/03-medicines.jpg" alt="Every medicine in one list" width="49%">
  <img src="docs/images/04-fixed-course.jpg" alt="Ongoing or a fixed course" width="49%">
  <img src="docs/images/05-history.jpg" alt="A week of adherence" width="49%">
</p>

The screens in `docs/screenshots` are taken on an Android emulator with sample data by the Store screenshots workflow (`scripts/store_screenshots.py`).

## Features

- Up to six reminder times per medicine, for an ongoing treatment or a fixed number of days
- Taken, Snooze and Skip buttons on the notification, with a snooze length you choose
- A Today screen with a progress ring, the next dose, and Take, Skip and Undo for each dose
- Optional pill count that goes down on every Taken and sends a refill alert at a level you set
- History with the last 7 days' adherence, a daily bar chart and taken, skipped and missed counts
- Medicine details: dosage, form, start date, colour, notes, and pausing reminders
- Reminders survive a reboot and a time zone change
- English and Urdu, following the phone's language
- Local accounts with PBKDF2 password hashes, light and dark themes

## How it works

Each reminder time is booked as an exact alarm with `AlarmManager`. When it fires, `ReminderReceiver` shows the notification and books the next one for that slot first, so a missed broadcast never stops the schedule. If the app does not have permission for exact alarms, it falls back to an inexact alarm that may arrive a few minutes late.

Data is stored in Room in three tables: `users`, `medicines` and `dose_logs`. A dose that is not marked within a set time after it was due counts as missed.

## Tests

14 JUnit tests in `app/src/test` cover the reminder times, course dates, stock counting and input checks.

```bash
./gradlew testDebugUnitTest
```

## Project structure

```
app/src/main/java/com/dosemate/app/
  DoseMateApp.java   theme and notification channels
  data/              Room entities, DAOs, database, repository
  reminder/          alarm scheduling, receivers, notifications
  ui/                login, today, medicines, history, settings
  util/              preferences, password hashing, time helpers, validation
```

## Getting started

Open the project in Android Studio, wait for the Gradle sync and run it on a phone or emulator with Android 8.0 or newer.

## License

MIT
