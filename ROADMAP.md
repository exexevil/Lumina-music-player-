# Lumina Roadmap

This roadmap separates functionality present on the current `main` branch from work proposed outside that branch and possible future improvements. Items are not release commitments.

## Completed on current main

Verified in the current source tree:

- Local audio library, browsing, playback queue, favorites, and playlists.
- Media3 ExoPlayer playback service and MediaSession integration.
- Android media notification and lock-screen media controls.
- Theme Studio with built-in presets and navigation customization.
- Mini Player appearance preferences and swipe interactions.
- Full-Screen Player with playback, queue, lyrics, and visualizer presentation.
- Swipe-based track navigation and finger-follow vertical open/dismiss gestures.
- Glance-based small, medium, and large home-screen music widget implementations.
- Widget appearance settings and playback action callbacks.
- Battery-optimization status display and shortcuts to Android battery/app settings.
- Debug APK CI workflow with unit tests, APK validation, and artifact upload.

“Completed” here means implemented in source; it does not mean every behavior has been verified on every device.

## In development / not yet merged

- **Front UI Editor and sticker customization:** Proposed in closed, unmerged PR [#9](https://github.com/exexevil/Lumina-music-player-/pull/9). The proposal includes a live preview, presets, and editable decorative sticker placement. It is not present on current `main`.
- **Further gesture and animation validation:** Physical-device testing and frame-pacing review remain necessary, especially on lower/mid-range devices.
- **Background playback validation:** Verify long-duration playback and manufacturer-specific battery behavior across supported Android devices.

## Planned / potential improvements

These are ideas for future work, not existing capabilities or promises:

- Extend Mini Player layout and visual customization.
- Refine Full-Screen Player transitions and shared-element continuity.
- Improve gesture accessibility and reduce conflicts with scrolling/controls.
- Continue theme consistency, including transparent surfaces and readable contrast.
- Revisit the Front UI Editor proposal and determine an appropriate merge/rework path.
- Expand widget customization and test widget refresh behavior across launchers.
- Improve UI performance and measure frame pacing on representative devices.
- Add broader automated UI/instrumentation coverage and device compatibility testing.
- Add a clear license and maintainer-approved contribution/security guidance.

## How to follow progress

- Watch [the repository](https://github.com/exexevil/Lumina-music-player-) for commits.
- Review [open and closed pull requests](https://github.com/exexevil/Lumina-music-player-/pulls).
- Check [published releases](https://github.com/exexevil/Lumina-music-player-/releases) for tagged builds.
- See [CHANGELOG.md](CHANGELOG.md) for verified milestones.
