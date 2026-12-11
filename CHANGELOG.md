# Changelog

This file records identifiable releases and development milestones supported by the repository's Git history, pull requests, and release metadata. It does not assign invented version numbers to ordinary commits.

## Published releases

### v1.0-b10 — 2026-12-11

- **Status:** Published GitHub Release.
- **Release asset:** `Lumina-v1.0-b10-5bf573e-debug.apk`.
- **Release notes:** Smooth page-transition tuning with a 45 FPS development target, delivered through merged pull request [#1](https://github.com/exexevil/Lumina-music-player-/pull/1).
- This is the only published release currently listed by GitHub.

## Development history

The following milestones are development changes, not additional official releases. Dates are taken from Git commit or pull-request metadata (UTC).

### 2026-12-11 — Current main-branch development

- **Initial project setup:** Android application structure, Gradle configuration, and initial repository commit.
- **Build pipeline:** Android SDK setup and CI workflow improvements.
- **Interface and themes:** Added Liquid-style loading/animation work, theme presets, and navigation customization.
- **Page transitions:** Tuned lightweight page transitions and a coordinated Now Playing entrance animation; merged PR [#1](https://github.com/exexevil/Lumina-music-player-/pull/1).
- **Player gestures:** Added Mini Player swipe navigation, Full-Screen Player swipe navigation, drag feedback, and dismissal animation; merged PR [#2](https://github.com/exexevil/Lumina-music-player-/pull/2).
- **Mini Player customization:** Added persistent preferences and live customization controls, including artist visibility and text-contrast refinements; merged PRs [#3](https://github.com/exexevil/Lumina-music-player-/pull/3) and [#4](https://github.com/exexevil/Lumina-music-player-/pull/4). PR [#6](https://github.com/exexevil/Lumina-music-player-/pull/6) contains a follow-up build/contrast fix.
- **Transparent player and widgets:** Added transparent player transition work and expanded Android home-screen widget implementation; merged PR [#7](https://github.com/exexevil/Lumina-music-player-/pull/7).
- **Finger-follow player interaction:** Added drag-progress reporting, a translation layer, direction/reversal handling, velocity-aware thresholds, and spring-settled open/dismiss behavior; merged PR [#8](https://github.com/exexevil/Lumina-music-player-/pull/8).
- **Compose layout repair:** Fixed a Now Playing layout scope issue after the gesture work.
- **Battery settings:** Added battery-optimization status and links to Android battery/app settings, then connected the live playback-active state to Settings.

### Unmerged or incomplete proposals

- **PR #9 — Front UI Editor with live preview, presets and sticker customization:** Closed without being merged. Its branch contains proposed Home Screen layout editing and decorative sticker/emoji customization, but those changes are not part of `main`. Do not consider this feature released.
- **PR #5 — Mini Player artist visibility contrast:** Closed without merge; related work was subsequently addressed in merged PR #6.

## History and versioning notes

- The repository's initial commit is dated 2026-12-11.
- Git commit messages document development milestones, but commits without release tags are not formal releases.
- The only currently published GitHub Release is `v1.0-b10`.
- Current `main` contains later development changes than the published `v1.0-b10` release. See the [commit history](https://github.com/exexevil/Lumina-music-player-/commits/main) for the full sequence.
