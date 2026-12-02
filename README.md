# Parve

A tiny Android app that tracks the wait between meat and dairy. You start as **PARVE** (neutral). After chicken or beef you are **BESARI** until the wait is over; after dairy you are **HALAVI**. When the timer ends you are PARVE again.

The app is in Hebrew (right-to-left): בשרי / חלבי / פרווה.

## Features

- **Timer screen** – start a chicken, beef or dairy timer (a new one replaces a running one), stop it, and see the time left.
- **Settings screen** – separate waits for chicken and beef (1, 3, 4, 5 or 6 hours, or custom) and for dairy (15 min, 30 min, 1 hour, or custom). Defaults: chicken 3 h, beef 6 h, dairy 30 min.
- **Status bar icon** – a drumstick (chicken), steak (beef) or milk bottle (dairy) stays in the status bar with a live countdown in the notification. Each can be hidden in Settings.
- **PARVE push** – when the time is up, or you stop the timer, the icon is removed and you get a notification that you can eat dairy (after meat) or meat (after dairy).
- **Home-screen widget** – shows PARVE / BESARI / HALAVI with a live countdown, plus Chicken, Beef, Dairy and Stop buttons.
- Survives app restarts and phone reboots.

## Build

Requirements: Android Studio (or the Android SDK with platform 36) and JDK 17+.

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Every push to `main` also builds the debug APK in GitHub Actions; download it from the run's **Artifacts**.

## Notes

- Android 13+ asks for notification permission the first time you start the timer.
- On Android 12+ the app can use precise alarms so the PARVE notification arrives exactly on time. If precise alarms are off, Settings shows a button to turn them on; without them the notification can arrive a few minutes late, but the status bar icon is still removed on time.
