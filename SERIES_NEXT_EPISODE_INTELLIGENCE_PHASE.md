# Series Next-Episode Intelligence Phase

## Delivered
- Added one shared completion rule for series episodes: explicit completed history wins, and a saved position at or beyond 95% of a known duration is treated as completed if the end event was missed.
- Resume position is derived from the greater of the local-video resume position and playback-history position, except explicitly completed episodes which resume at zero.
- Series Play/Resume now prioritises the earliest in-progress episode; if none is in progress, it selects the earliest unfinished episode.
- When every detected episode is complete, the series action becomes Replay and starts from the first episode.
- Series queues skip already-completed later episodes during normal continuation, while Replay deliberately includes the full series.
- Individual episode playback uses the same queue policy, so completed later episodes do not interrupt a normal watch-through.
- Episode status labels and series/season progress indicators use the same completion and resume calculations.
- No database schema, remote metadata dependency, or online service was added.

## Boundaries
- Episode order and identity still depend on explicit filename season/episode markers.
- Missing episode numbers, titles, and official metadata are not fabricated.
- Existing user-confirmed series names, local artwork, media URIs, and playback history remain intact.

## Validation
- Actual `SeriesIntelligence.kt` compiled with Kotlin against minimal model stubs.
- Runtime checks covered in-progress resume, next-unwatched selection, all-watched replay, near-end completion fallback, completed-episode queue skipping, replay queue inclusion, and ordinary movie exclusion.
- Full Android/Compose build still requires CI verification; the archive has no Gradle wrapper scripts/JAR and no system Gradle executable is available in this environment.
