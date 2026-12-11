# Lumina Music Player

[![Android APK build](https://github.com/exexevil/Lumina-music-player-/actions/workflows/android-apk.yml/badge.svg?branch=main)](https://github.com/exexevil/Lumina-music-player-/actions/workflows/android-apk.yml)
[![Latest release](https://img.shields.io/github/v/release/exexevil/Lumina-music-player-?display_name=tag)](https://github.com/exexevil/Lumina-music-player-/releases/latest)
[![Platform](https://img.shields.io/badge/platform-Android%207.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/about/versions/nougat)

Lumina Music Player is an offline Android music player for audio files stored on your device. Built with Kotlin and Jetpack Compose, Lumina combines local music library management, Media3 playback, a customizable glassmorphism-inspired interface, a real-time audio visualizer, synchronized LRC lyrics, home-screen music widgets, and Android media controls. It is designed for people looking for an Android local music player with visual customization and on-device playback.

> **Project status:** Active development. The repository currently has one published release, `v1.0-b10`. The latest `main` branch includes unreleased development changes; see [Releases](https://github.com/exexevil/Lumina-music-player-/releases) and [CHANGELOG.md](CHANGELOG.md).

## Contents

- [Highlights](#highlights)
- [Screenshots](#screenshots)
- [Technology](#technology)
- [Requirements](#requirements)
- [Get Lumina](#get-lumina)
- [Build from source](#build-from-source)
- [Project documentation](#project-documentation)
- [Development status](#development-status)
- [License](#license)

## Highlights

Features below are based on the current `main` branch source code. Their presence in source does not imply testing on every Android device.

### Music library and playback

- Scans and browses local audio files.
- Library views for songs, albums, artists, genres, folders, favorites, and playlists.
- Playback queue controls, including next/previous, shuffle, repeat, seeking, and playback speed.
- Room-backed library data and Preferences DataStore for user settings.
- Media3 ExoPlayer playback with a MediaSession service.
- Background playback service and Android media notification/lock-screen integration.
- Sleep timer and audio-effect controls exposed by the player.

Lumina is a **local music player**. Online music streaming is not currently advertised as a supported feature.

### Interface and personalization

- Jetpack Compose interface with a glass-inspired visual style.
- Theme Studio with eight built-in theme presets and navigation customization.
- Dark/light appearance support where provided by the selected theme and system configuration.
- Customizable Mini Player options, including display/appearance preferences and swipe-to-dismiss behavior.
- Full-Screen Player with artwork, lyrics, queue, playback controls, and visualizer presentation.
- Liquid-style loading and interaction feedback.

### Gestures and animation

- Animated page and Now Playing entrance transitions.
- Mini Player swipe gestures for track navigation and dismissal.
- Full-Screen Player swipe navigation and dismissal feedback.
- Finger-follow vertical drag to open the Full-Screen Player and a dedicated top-handle drag to dismiss it, with spring settling.

Animation smoothness depends on the device, Android version, workload, and display refresh rate. A 45 FPS target in development history is a tuning target, not a guaranteed frame rate.

### Audio and lyrics

- Real-time audio visualizer with selectable presentation styles.
- Audio settings and playback speed controls.
- Support for loading an external LRC lyrics file and displaying synchronized lyrics when timing data is available.

### Android home-screen widgets

- Small, medium, and large Glance-based music widgets are defined in the app.
- Track title/artist information, artwork and progress presentation.
- Playback actions including play/pause and track navigation; shuffle/repeat and favorite actions are also wired in the widget implementation.
- Widget appearance settings include artwork/progress visibility, artist visibility, opacity, corner radius, and colors.

Available widget layouts and controls can vary with launcher and Android version.

### Background playback and battery settings

- Existing Media3 foreground playback service and MediaSession integration.
- A Settings shortcut to Android's battery-optimization settings, plus a link to the app's system settings page.
- The app displays the Android Doze exemption state and whether playback is currently active.

**Important:** The shortcut opens Android system settings; it does not silently grant unrestricted battery access. Some manufacturers expose additional per-app battery controls that Android's public Doze API cannot report. Background reliability also depends on device firmware and user settings.

### Not included in the current main-branch feature list

The Front UI Editor, editable Home Screen sticker placement, and the associated customization workflow are present in a closed, unmerged pull request (#9), not in `main`. They are therefore not described as released/current features. See the [roadmap](ROADMAP.md).

## Screenshots

The following gallery uses image files already stored in this repository. These are project-provided application screenshots, not generated mockups.

| Home and library | Player and playback |
|---|---|
| ![Lumina screenshot 1](public/assets/aistudio/Screenshot_20261211-180346_b3e1251a.png) | ![Lumina screenshot 2](public/assets/aistudio/Screenshot_20261211-180354_b881f85b.png) |
| ![Lumina screenshot 3](public/assets/aistudio/Screenshot_20261211-180402_48f06d92.png) | ![Lumina screenshot 4](public/assets/aistudio/Screenshot_20261211-180405_9210d1bf.png) |
| ![Lumina screenshot 5](public/assets/aistudio/Screenshot_20261211-180407_c72c4a5b.png) | ![Lumina screenshot 6](public/assets/aistudio/Screenshot_20261211-180409_e8626e25.png) |

## Technology

Verified from the Gradle configuration and application source:

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3
- **Navigation:** Navigation Compose
- **Playback:** AndroidX Media3 ExoPlayer, Media3 Session
- **Widgets:** AndroidX Glance AppWidget
- **Persistence:** Room and Preferences DataStore
- **Images:** Coil Compose
- **Concurrency:** Kotlin Coroutines
- **Serialization:** kotlinx.serialization
- **Build:** Gradle Kotlin DSL, Gradle Wrapper, Android Gradle Plugin
- **Code generation:** KSP

The repository currently configures compile SDK 36.1, target SDK 36, and minimum SDK 24 (Android 7.0). The CI workflow uses JDK 21. See `app/build.gradle.kts`, `gradle/libs.versions.toml`, and [the build guide](docs/BUILDING.md) for the exact configuration.

## Requirements

- Android 7.0 (API 24) or later for installation.
- Android Studio with a compatible Android SDK and JDK for local development.
- Git and internet access to clone the repository and resolve Gradle dependencies.

## Get Lumina

### Download a published APK

Open [GitHub Releases](https://github.com/exexevil/Lumina-music-player-/releases). The currently published release is **v1.0-b10**, which includes a debug APK asset. Download the APK from that release and install it on a compatible Android device. Android may ask you to allow installation from the source you used.

The latest development build is not necessarily the latest published release. Do not treat a workflow artifact as a stable release.

### Build from source

1. Clone this repository:
   ```bash
   git clone https://github.com/exexevil/Lumina-music-player-.git
   cd Lumina-music-player-
   ```
2. Open the project folder in Android Studio and allow Gradle sync to finish.
3. Build the debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
4. Find the generated APK at:
   ```
   app/build/outputs/apk/debug/app-debug.apk
   ```
5. Install it on a connected device with Android Debug Bridge:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

On Windows, use `gradlew.bat assembleDebug` instead of `./gradlew assembleDebug`. More detailed instructions, including an Android-only GitHub Actions workflow, are in [docs/BUILDING.md](docs/BUILDING.md).

## Project documentation

- [Build and install guide](docs/BUILDING.md)
- [Changelog and verified development history](CHANGELOG.md)
- [Roadmap](ROADMAP.md)
- [Contributing guide](CONTRIBUTING.md)
- [Support](SUPPORT.md)
- [GitHub Actions workflow](.github/workflows/android-apk.yml)
- [Published releases](https://github.com/exexevil/Lumina-music-player-/releases)
- [Merged and closed pull requests](https://github.com/exexevil/Lumina-music-player-/pulls?q=is%3Apr)

## Development status

The repository was created on 11 December 2026 and currently uses `main` as its default branch. Its Git history records incremental development commits and merged feature pull requests. Only `v1.0-b10` is currently listed as a published GitHub Release; no other version numbers are inferred from commit history.

The Android APK workflow runs on pushes to `main`, version-tag pushes matching `v*`, pull requests targeting `main`, and manual dispatch. It runs unit tests, builds and validates a debug APK, and uploads a 30-day workflow artifact. Tag pushes and eligible manual runs can publish a GitHub Release.

## Frequently asked questions

### Is Lumina an offline music player?

Yes. Lumina is designed to play music files stored locally on your Android device. Online music streaming is not currently listed as a supported feature.

### Which Android versions does Lumina support?

The current app configuration sets Android 7.0 (API 24) as the minimum supported version. Device-specific behavior can vary.

### Does Lumina include an audio visualizer and music widgets?

The current `main` branch includes a real-time audio visualizer and Android home-screen music widgets. See [Highlights](#highlights) for implementation details and limitations.

### Where can I download the Lumina Music Player APK?

Download the currently published APK from the [latest Lumina GitHub Release](https://github.com/exexevil/Lumina-music-player-/releases/latest). Check the release notes and version before installing. The published APK is a debug build, not a Play Store release.

### Is Lumina available on Google Play?

This repository does not currently provide a Google Play listing. The official project source and published APK are available through this GitHub repository and its Releases page.

## License

**No LICENSE file or GitHub license metadata is currently present.** The project does not yet declare an open-source license. Until the maintainer adds one, do not assume that the source code is licensed for redistribution, modification, or other reuse.
