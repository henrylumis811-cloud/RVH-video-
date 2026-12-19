# RVH Video — Phase 5H: Playback Timing Consistency

## Scope

This phase hardens playback-speed continuity across service/player recreation and ensures invalid persisted speed values cannot poison playback parameters. Media3/ExoPlayer remains responsible for audio/video clock synchronisation; RVH does not introduce a second clock or manual audio/video drift correction.

## Changes

- Added one shared playback-speed normalizer: finite values are clamped to 0.25x–4.0x; NaN and infinities safely fall back to 1.0x.
- Applied normalization when reading and writing the persisted playback session.
- Restored the saved speed immediately when `PlayerManager` creates a new ExoPlayer instance, before playback listeners and UI depend on it.
- Applied the same normalization to UI/controller speed changes and service-owned speed changes.
- Kept the existing position persistence, seek behavior, queue behavior, subtitle timing, and Media3's shared audio/video playback clock unchanged.

## Why no manual A/V drift correction?

The app uses one Media3 ExoPlayer instance for audio and video. Its playback clock and renderer pipeline coordinate both tracks. Introducing an independent timer or periodic forced seeks would risk creating the very drift and audible discontinuities this phase is intended to avoid. Device-specific sync validation still belongs in real playback testing.

## Validation

Source-level checks verify speed normalization, persistence, player-recreation restoration, and that existing seek and queue pathways remain present. ZIP integrity is checked after packaging.

Android compilation and physical-device timing tests were not run in this environment; the project wrapper JAR is absent.
