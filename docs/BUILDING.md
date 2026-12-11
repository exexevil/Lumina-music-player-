# Build and install Lumina

## Project requirements

The current Android module configures:

- Minimum SDK: 24 (Android 7.0).
- Compile SDK: 36.1.
- Target SDK: 36.
- Gradle Wrapper: 9.3.1.
- Android Gradle Plugin: 9.1.1.
- Kotlin: 2.4.21.
- CI JDK: 21 (Temurin).

Use a compatible Android Studio release and install the SDK platform/build tools required by the project. Gradle downloads dependencies during sync/build.

## Android Studio

1. Clone or download the repository:
   ```bash
   git clone https://github.com/exexevil/Lumina-music-player-.git
   ```
2. In Android Studio, choose **Open** and select the cloned `Lumina-music-player-` folder.
3. Allow Gradle sync to complete and install any requested Android SDK components.
4. Select the app run configuration and a compatible Android device/emulator.
5. Run the app, or use **Build > Build Bundle(s) / APK(s) > Build APK(s)** to create a debug APK.

## Command-line build

From the repository root:

```bash
./gradlew :app:testDebugUnitTest
./gradlew assembleDebug
```

On Windows:

```bat
gradlew.bat :app:testDebugUnitTest
gradlew.bat assembleDebug
```

The debug APK is normally written to:

```
app/build/outputs/apk/debug/app-debug.apk
```

Install with Android Debug Bridge:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

A debug build is intended for development/testing. It is not a Play Store release build.

## Build from an Android phone using GitHub Actions

A computer is not required to trigger the repository's existing CI workflow from GitHub's mobile website or app:

1. Sign in to GitHub and open the Lumina repository.
2. Open **Actions** and select **Build Android APK**.
3. Choose **Run workflow**, keep the branch set to `main`, and start the run.
4. Wait until the workflow finishes successfully.
5. Open the completed run and download the artifact named similar to `lumina-apk-...`.
6. Extract the downloaded ZIP and install the APK on the Android device. If Android blocks installation, review the system's install-unknown-apps permission for the browser/file manager you used.

The workflow also runs automatically on pushes to `main`, pushes of tags matching `v*`, and pull requests targeting `main`.

## What CI checks

The current `.github/workflows/android-apk.yml` workflow:

1. Checks out the repository and validates the Gradle wrapper.
2. Sets up Temurin JDK 21 and the Android SDK.
3. Installs/verifies platform-tools, Android platform 36.1, and build-tools 36.0.0.
4. Runs `./gradlew :app:testDebugUnitTest`.
5. Builds with `./gradlew assembleDebug`.
6. Checks that the APK exists and is non-empty, tests the ZIP structure, checks package/version metadata, and verifies APK signing.
7. Uploads the APK as a workflow artifact with a 30-day retention period.

The workflow can publish an APK to a GitHub Release when a version tag is pushed, or when a manual workflow run explicitly enables `publish_release` and supplies a release tag. Review the workflow before using release publishing.

## Latest verified build at documentation time

GitHub Actions run [#39](https://github.com/exexevil/Lumina-music-player-/actions/runs/48841004795), for commit `0b66f623b7ab16a829a39c3c4ff157d663241f7b`, completed successfully on 2026-12-11. Its unit-test, Debug APK build, APK validation, and artifact-upload steps all succeeded.

A successful CI build does not replace physical-device testing. Playback reliability, manufacturer battery settings, widget behavior, and gesture smoothness still need testing on real devices.
