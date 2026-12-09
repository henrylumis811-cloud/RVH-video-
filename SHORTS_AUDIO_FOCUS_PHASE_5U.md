# Phase 5U — Shorts Audio-Focus and Output Safety

## Changes
- Configures every pooled Shorts player with the app's standard media audio attributes.
- Enables ExoPlayer audio-focus handling so Shorts respects competing audio, system focus changes, and duck/pause behaviour.
- Enables automatic pause when the active audio output becomes noisy (for example, wired headphones are disconnected).
- Keeps the existing bounded player pool and only allows the settled page to advance.

## Behaviour and boundaries
- No new players, background services, polling loops, or persistent settings are added.
- Neighbouring pooled players remain unprepared and are not allowed to advance.
- The existing silent automatic Shorts session restoration is unchanged. There is no Continue / Start Over prompt.
- This phase does not alter library order, Shorts ranking, hidden-feed preferences, or saved playback positions.

## Validation
- Source assertions verify the audio attributes, audio-focus handling, noisy-output handling, and existing single-active-page playback rule.
- ZIP integrity is checked after packaging.
- Android compilation and physical-device testing remain outstanding until a Gradle wrapper or Gradle installation is available.
