# PlanetHour for Android

Native Java Android app in the PlanetHour repository, alongside the existing desktop Maven project. The old Java ME MIDlet and artwork remain under `legacy-source/` as historical reference.

## Tracker features

- Saved location from the bundled offline city list or manually entered coordinates. Location and tracker data stay in app-private local storage; the app has no network permission and Android backup is disabled.
- Today view with 12 daytime and 12 nighttime horas based on calculated local sunrise and sunset. Calculations use the saved place timezone; the Time options menu controls 12/24-hour display.
- Top-left menu opens a full-screen animated planet screensaver adapted from the original Java ME imagery; tap it to return to the tracker.
- Day and night Rahu Kaal, Gulika Kaal, Yamaganda, and Ketu Kaal windows. Ketu mirrors Rahu within each span. Night windows use the reverse eighth positions from the corresponding daytime weekday positions.
- Hora change alerts with sound, vibration, and a notification when the app is not visible. Allow notifications and exact alarms in Android settings/app prompts for the most timely background alerts.
- Popup counters stage single-tap `+1` and double-tap `-1` changes until OK. Two native home-screen widget layouts (compact 2×2 and tall 2×4) write immediately to the same append-only SQLite tap history.
- Every stored event records its second-level timestamp, category, delta, source, and hora start/end/planet for future date-range reporting.

City names are resolved through the bundled city list without a network lookup. If the desired city is absent, enter its coordinates directly.

## Build

Open this project in Android Studio with JDK 17 or newer and Android SDK Platform 36 installed. The Gradle configuration uses Android Gradle Plugin 9.5.3 and Gradle 9.8.2. The normal build command is `./gradlew assembleDebug`.

The installable debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. This APK was assembled and signed with the Android SDK tools because the Gradle wrapper could not download its distribution in this environment. Rebuild with Android Studio or the wrapper when network access is available.

Application id: `com.sounaks.planethour`. The desktop Maven project remains at the repository root and keeps its existing build and release setup.

Release signing is intentionally supplied outside Git. The Jenkins release stage expects these protected credentials: `planethour-upload-keystore` (Secret file), `planethour-upload-store-password` (Secret text), `planethour-upload-key-alias` (Secret text), and `planethour-upload-key-password` (Secret text). They are injected only for `bundleRelease`; debug CI does not require them. Keep the keystore and passwords backed up securely and never commit them.
