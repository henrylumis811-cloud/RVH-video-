# Series Progress Visibility Phase

## Scope

Make series and season completion easier to understand from the collapsed browsing rows without changing playback state or the meaning of local episode detection.

## Changes

- Series summaries now show a completed logical-episode fraction alongside the active/in-progress count, rather than a standalone watched count.
- Season headers now show completed logical episodes out of the season's detected logical total, plus the active count.
- Season progress bars now include an explicit percentage, so the visual indicator has a readable numeric equivalent.
- Counts are based on distinct logical season/episode numbers. Split files and multi-episode files therefore do not inflate the displayed episode total.
- Completion remains conservative: a logical episode represented by multiple local parts is counted complete only when all represented parts are complete. An episode is active when at least one represented file has a saved position and is not complete.
- Playback targets, queue ordering, watch-history storage, artwork selection, and database schema are unchanged.

## Verification

- Compiled the actual `SeriesIntelligence.kt` source with minimal model stubs using `kotlinc`.
- Runtime test passed for distinct logical episode totals, completed count, active count, and selection of the in-progress resume target.
- Focused source checks cover series and season completion ratios, active counts, percentage labels, and use of grouped logical episode numbers.
- ZIP integrity checked after packaging.
- Full Android/Compose build not run because the archive does not contain the Gradle wrapper script/JAR and no system Gradle installation is available in this environment.
