# Parve

A tiny Android app that tracks the wait between meat and dairy. You start as **PARVE** (neutral). After chicken or beef you are **BESARI** until the wait is over; after dairy you are **HALAVI**. When the timer ends you are PARVE again.

The app is in Hebrew (right-to-left): בשרי / חלבי / פרווה. Times use the 24-hour clock.

## Features

- **Timer screen** – start a chicken, beef or dairy timer (a new one replaces a running one), stop it, and see the time left.
- **Tap the picture** – the chicken lays an egg, the cow moos, the milk bottle pours, and the PARVE leaf sways.
- **Settings screen**
  - Separate waits for chicken and beef (1, 3, 4, 5 or 6 hours, or custom) and for dairy (15 min, 30 min, 1 hour, or custom). Defaults: chicken 3 h, beef 6 h, dairy 30 min.
  - Hide any timer you don't use; it disappears from the main screen and the widgets. At least one timer stays visible.
  - Hide the status bar icon while a BESARI or HALAVI timer runs.
- **Status bar icon** – a chicken, cow or milk bottle stays in the status bar while a timer runs, with a live countdown and a Stop button in the notification.
- **PARVE push** – when the time is up, or you stop the timer, the icon is removed and you get a notification that you can eat dairy (after meat) or meat (after dairy).
- **Home-screen widgets** in four sizes, all with a live countdown:
  - **Large (4×2)** – picture, full state, and text buttons
  - **Strip (4×1)** – one row with icon buttons
  - **Square (2×2)** – state on top, 2×2 icon buttons
  - **Mini (2×1)** – state and countdown only
- Survives app restarts and phone reboots.

## Build

Requirements: Android Studio (or the Android SDK with platform 36) and JDK 17+.

```bash
./gradlew testDebugUnitTest assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Every push to `main` runs the unit tests and builds the APK in GitHub Actions; download `parve-debug-apk` from the run's **Artifacts**.

### Signing

GitHub builds are signed with one permanent key, so each new APK installs as an update over the previous one. The key and its password are stored in the repository secrets `SIGNING_KEYSTORE_BASE64` and `SIGNING_STORE_PASSWORD`.

To build a signed APK locally, point the build at your copy of the key:

```bash
SIGNING_KEYSTORE=/path/to/parve.jks \
SIGNING_STORE_PASSWORD="$(cat /path/to/password.txt)" \
./gradlew assembleDebug
```

Without these variables the build uses a temporary debug key, and Android won't install that APK over one signed with the permanent key.

## Notes

- Android 13+ asks for notification permission the first time you start the timer.
- On Android 12+ the app can use precise alarms so the PARVE notification arrives exactly on time. If precise alarms are off, Settings shows a button to turn them on; without them the notification can arrive a few minutes late, but the status bar icon is still removed on time.
