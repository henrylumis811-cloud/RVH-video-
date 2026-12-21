# Series Season Artwork Consistency Phase

## Scope

Give each detected season its own representative local frame while preserving the overall series artwork and avoiding online poster lookup or guessed metadata.

## Changes

- Added `SeriesSeason.artworkEpisode`, selecting only from that season's episodes.
- Uses deterministic ranking: complete single-file episode before split parts, then local pixel resolution, duration, episode number, and URI tie-breaker.
- Season headers now show a compact thumbnail generated through the existing local thumbnail pipeline.
- Series-level artwork remains independently selected by `SeriesGroup.artworkEpisode`.
- No new permissions, network lookup, database migration, playback changes, or watch-state changes.

## Verification

- Compiled the actual `SeriesIntelligence.kt` with minimal model stubs using `kotlinc`.
- Runtime test passed: season artwork remains season-local, split-part preference is respected, series artwork remains independent, and reversed input enumeration does not change season artwork selection.
- ZIP integrity checked.
- Full Android/Compose build not run in this environment; the archive has no Gradle wrapper script/JAR and no system Gradle installation.
