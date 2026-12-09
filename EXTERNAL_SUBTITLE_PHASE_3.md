# RVH Video — External Subtitle Support (Phase 3)

## Included
- Open the Android document picker directly from Subtitle Studio.
- Import sidecar subtitle files in SRT, WebVTT, TTML/DFXP, and ASS/SSA formats.
- Attach the selected subtitle to the currently playing item through the trusted MediaSession custom-command boundary; the Activity never mutates the service-owned ExoPlayer directly.
- Preserve the current queue and playback position by replacing the current queue item with an updated MediaItem.
- Persist the selected sidecar URI, MIME type, and display label against the media URI, then reattach it when that media item is played again (including queue playback).
- Persist Android document read permission when the selected provider supports it.
- Keep existing embedded subtitle tracks and subtitle appearance preferences available.

## User flow
1. Open a movie or music-video player.
2. Open Subtitle Studio and choose Import.
3. Select an SRT, VTT, TTML/DFXP, or ASS/SSA file.
4. Open Audio & subtitles and select the imported track if it is not selected automatically.

## Compatibility and limitations
- File access is through Android's Storage Access Framework; RVH does not request broad storage access.
- Actual decoding depends on Media3 renderer support and the subtitle file's encoding/content. Unsupported or malformed files may fail to render.
- The current phase stores one external sidecar per media URI; importing another replaces that media item's saved sidecar.
- Per-subtitle timing offset is not included in this phase. Media3's public Player API does not expose a generic subtitle-delay setter, so that requires a separately designed renderer-level solution rather than a misleading UI control.

## Validation
- Source-level integration checks cover the picker, extension-to-MIME mapping, persisted URI permission request, trusted session command, service-side validation, queue-preserving MediaItem replacement, and per-media persistence/re-attachment.
- ZIP integrity checked after packaging.
- Android Gradle compilation and device playback tests were not run in this environment: `gradle` is not installed and the project archive contains only `gradle-wrapper.properties` (no `gradlew` or wrapper JAR).
