# MyDay — Smart Personal Timetable

**MyDay** is a native, offline-first personal timetable and productivity assistant built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, WorkManager, and AlarmManager. It features a true AMOLED black dark theme, bundled precision typography (`Plus Jakarta Sans` + `JetBrains Mono`), a home screen widget, and a dedicated **OnePlus Nord 5 / OxygenOS Optimization Hub**.

## Features

- **Dashboard**: Live digital clock, current date, animated daily completion ring, active & upcoming activity cards, missed-task recovery strip, glowing vertical timeline, one-tap completion, and daily motivational summary.
- **Timetable Creator & Reorder**: Create/edit activities with Material 3 time pickers (supports overnight blocks like `10:30 PM – 6:00 AM`), weekday masks, categories, priority levels, recurring rules, reminders, live overlap detection, notes, and drag-and-drop reordering.
- **Weekly Calendar**: Monday–Sunday view with activity counts, conflict dots, proportional visual time-block grid, compact list toggle, and **Copy Day** support.
- **Smart Daily Planner**: Constraint-based local scheduler (wake/sleep, work hours, lunch, exercise, family time, learning hours, personal goals) with conflict & free-slot inspector and one-tap preview/apply.
- **Productivity Analytics**: Daily completion %, weekly productivity bar chart, 30-day consistency heatmap, category donut breakdown, completed-vs-missed ratio, and recurring habit streaks.
- **Settings & OxygenOS Hub**: AMOLED Dark / Light / System themes, 12/24-hour clock, sound/vibration/lock-screen controls, snooze duration, daily summary time, live permission diagnostics for OxygenOS battery/alarm reliability, JSON backup & restore, CSV export, and plain-text sharing.
- **Home Screen Widget**: Lightweight AMOLED `AppWidget` displaying today's date, completion %, active task, and upcoming activity.

## Initial Editable Sample Timetable

Seeded automatically on first launch (every item can be edited, reordered, or deleted):

- **6:00 AM** – Wake up
- **6:15 AM** – Morning routine
- **6:45 AM** – Exercise
- **7:30 AM** – Family and breakfast
- **9:00 AM** – Work
- **1:00 PM** – Lunch
- **2:00 PM** – Work
- **6:30 PM** – Family time
- **8:00 PM** – Java and DSA learning
- **9:00 PM** – Personal development
- **10:00 PM** – Prepare for sleep
- **10:30 PM** – Sleep

## OnePlus Nord 5 (OxygenOS) Setup

For timely reminders in the background on OxygenOS:
1. Open **Settings → OnePlus Nord 5 • OxygenOS Hub** inside MyDay.
2. Enable **Notifications permission** (`POST_NOTIFICATIONS`).
3. Enable **Exact alarms** (`SCHEDULE_EXACT_ALARM`).
4. Set **Battery optimization** to **Unrestricted**.
5. In **App info → Battery usage**, allow **Background activity** and **Auto-launch**.
6. Pinch the home screen → **Widgets → MyDay** to pin the AMOLED widget.

## Building & Testing

### Run Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest
```

### Build Debug APK
```bash
./gradlew :app:assembleDebug
```
The compiled debug APK will be written to:
`app/build/outputs/apk/debug/app-debug.apk`

### Install via ADB
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Privacy & Permissions

- **100% offline-first** — no account registration or cloud upload required.
- Backup, restore, and CSV export use Android's zero-permission **Storage Access Framework (SAF)**.
- Permissions requested: `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`, `VIBRATE`, `WAKE_LOCK`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
