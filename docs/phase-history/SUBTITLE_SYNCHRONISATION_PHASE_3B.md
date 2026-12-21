# Phase 3B — Subtitle Synchronisation

## Delivered implementation

- Added a Media3 `SubtitleParser.Factory` decorator around `DefaultSubtitleParserFactory`.
- Delegates parsing to Media3 for supported text formats (SubRip/SRT, WebVTT, TTML/DFXP and SSA/ASS), then shifts cue start times by the selected offset while preserving cue duration and cue payload.
- Positive offset delays subtitles; negative offset advances them.
- Offset is stored per media URI in `rvh_external_subtitles` preferences and restored when the same media is loaded again.
- Subtitle Studio exposes a -5.0s to +5.0s control in 100ms steps, plus Reset.
- Offset changes are sent through a trusted MediaSession custom command to the app-owned playback service; the current media item is replaced at the saved playback position so the parser is recreated without discarding the queue.

## Technical notes

The parser decorator adjusts `CuesWithTiming.startTimeUs`, not the video's playback clock. This keeps audio/video timing untouched. It also adjusts the parser's requested cue start threshold to avoid losing cues near a seek boundary. The adjustment is applied to parsed text subtitle tracks for the current media item.

## Verification

- Source-level integration assertions: run during packaging.
- ZIP integrity: checked after packaging.
- Android Gradle compilation and device playback tests: not run in this environment because the archive does not include `gradlew` or `gradle-wrapper.jar`, and no system Gradle installation is available.

## Known limitation

Offsets are keyed by the media URI. If a library item is moved or its URI changes, its saved offset will not automatically migrate.
