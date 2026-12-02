# Besari Halavi

A tiny Android app that tracks how long you have been **BESARI** (after eating meat) and tells you when you are **HALAVI** again (you can eat dairy).

## Features

- **Timer screen** – start or stop the BESARI timer and see the time left.
- **Settings screen** – wait 1, 3, 4, 5 or 6 hours, or set a custom time (hours + minutes).
- **Status bar icon** – while the timer runs, a meat icon stays in the status bar with a live countdown in the notification.
- **HALAVI push** – when the time is up, or you stop the timer, the icon is removed and you get a notification that you can eat dairy.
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
- On Android 12+ the app can use precise alarms so the HALAVI notification arrives exactly on time. If precise alarms are off, Settings shows a button to turn them on; without them the notification can arrive a few minutes late, but the status bar icon is still removed on time.
