# Contributing to Lumina

Thanks for considering a contribution. Lumina is an Android/Kotlin project, and focused, reviewable changes make it easier to maintain.

## Before you start

1. Check the [issue tracker](https://github.com/exexevil/Lumina-music-player-/issues) and [pull requests](https://github.com/exexevil/Lumina-music-player-/pulls) for related work.
2. For a substantial change, open an issue first to discuss scope and avoid duplicated effort.
3. Do not assume that a roadmap item has been approved or scheduled.

## Development setup

- Open the repository in Android Studio with a compatible Android SDK.
- Use the Gradle Wrapper supplied by the repository.
- Read [docs/BUILDING.md](docs/BUILDING.md) for build and CI details.

## Pull request guidance

- Keep changes focused and avoid unrelated formatting or architecture changes.
- Explain the problem, the approach, and user-visible behavior.
- Include screenshots for UI changes when practical; use real app captures.
- Note Android versions/devices tested and distinguish emulator tests from physical-device tests.
- Update README, CHANGELOG, or ROADMAP only when the change affects those documents.
- Do not add secrets, signing keys, personal tokens, or generated build outputs.
- Do not claim a feature is tested unless the relevant test was actually performed.

## Validation

Before submitting, run the checks relevant to your change:

```bash
./gradlew :app:testDebugUnitTest
./gradlew assembleDebug
```

GitHub Actions also runs the repository's Android APK workflow for pull requests targeting `main`.

## Review

A maintainer will review the change for correctness, scope, compatibility, and consistency with the existing app. A pull request may receive questions or requested changes before it is merged.
