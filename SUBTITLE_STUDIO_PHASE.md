# RVH Video — Subtitle Studio (Phase 1C)

## Included
- Subtitle appearance controls shared by Movies and Music Video playback.
- Persistent text size, foreground colour, background opacity, and edge-style preferences.
- Preferences are applied to Media3 PlayerView subtitle rendering and override embedded subtitle styling for consistent presentation.
- Existing audio/subtitle track selection remains available from the player command surface.
- Defaults are readable white text, a translucent dark background, and an outline edge.

## Scope and compatibility
- The studio changes presentation only; it does not transcode or modify source media.
- Available subtitle tracks remain dependent on the media container, decoder, and Media3 track support.
- External subtitle file import and per-track timing offset are not included in this phase; they require a separate media-item/track workflow and validation against local content providers.
- Preferences are stored locally in app SharedPreferences.

## Validation
- Source-level integration checks completed for both movie and music-video PlayerView instances.
- ZIP integrity checked after packaging.
- Android compilation/device playback not verified in this environment because the archive contains gradle-wrapper.properties but not gradlew or gradle-wrapper.jar, and no system Gradle executable is installed.
