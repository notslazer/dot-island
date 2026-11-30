# Dot Island

Dot Island is a Nothing OS styled Dynamic Island app that displays a compact, music-aware pill over other apps. It uses the device's active media session for track information and playback controls, and includes calibration settings for aligning the pill with a device's camera cutout.

## Features
### Music Player
- Shows album art and a dot-matrix visualizer while music is playing.
- Expands to show track title, artist, playback progress, and previous, play/pause, and next controls.
- Lets you seek through a track using the expanded pill's progress dots.
- Provides a live preview and controls for the overlay's vertical position and camera cutout spacing.
- Removes the overlay after playback becomes idle.

### More Features Coming Soon...

## Requirements

- Android 10 (API 29) or later.
- Android SDK 36 and JDK 17 for building.
- Android Studio or the included Gradle wrapper.

## Build

From the project root, build a debug APK:

**Windows (PowerShell):**

```powershell
.\gradlew.bat assembleDebug
```

**macOS / Linux:**

```bash
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

To install it on a connected device with Android Debug Bridge (ADB):

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## First-time setup

1. Open Dot Island and enable **Overlay Permission** from the app's permissions section. This allows the pill to appear over other apps.
2. Enable **Media Session Access** in Android's notification-listener settings. This lets Dot Island read active playback metadata and send playback controls to the media app.
3. Return to Dot Island. The app refreshes permission status when it resumes.
4. Leave **Enable Overlay Service** switched on, then start music in a media app.
5. Adjust **Vertical Offset** and **Camera Cutout Padding** in Calibration to fit the pill to your screen. Use **Reset** to restore the defaults.

Android settings labels and navigation can vary by device manufacturer.

## Project structure

- `app/src/main/kotlin/com/nothing/island/` — app, media listener, overlay service, and Compose UI.
- `app/src/main/res/` — app resources and launcher icons.
- `gradle/libs.versions.toml` — dependency and plugin versions.
- `app/build.gradle.kts` — Android app configuration and dependencies.

The app is built with Kotlin, Jetpack Compose, and the Android Gradle Plugin. It targets Android API 36 and supports Android API 29 and newer.
