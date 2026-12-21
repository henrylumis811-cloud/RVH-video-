# Series Watch-Status Accuracy

## Purpose
Make the series watch-status filters use one consistent, history-aware classification rather than treating the presence or absence of a history row as the whole status.

## Changes
- Centralized status matching in `episodeMatchesWatchStatus` in `SeriesIntelligence.kt`.
- `UNWATCHED` now requires no effective resume point and no recorded play count; a resume position stored on the library row is no longer incorrectly labelled unwatched merely because a history row is absent.
- `IN PROGRESS` uses the effective resume point from both the library row and playback history, excluding completed episodes.
- `PLAYED BEFORE` identifies a previously played, unfinished item whose effective resume point is at the beginning.
- `WATCHED` continues to use the established explicit-completion and 95%-position completion rule.
- The Movies screen delegates to this shared classifier, keeping status behavior centralized.

## Compatibility
No database schema, playback queue, ordering, resume persistence, permissions, or scanning behavior changed. Existing filter labels and search/season filter composition remain intact.

## Verification
- Compiled the actual `SeriesIntelligence.kt` with minimal model stubs using `kotlinc`.
- Six runtime assertions passed, covering genuinely unwatched, legacy row-only resume, in-progress, previously played at start, completed, and ALL status behavior.
- Source integration checks and ZIP integrity checked separately.
- Full Android/Compose build not run; this supplied archive does not include the Gradle wrapper script/JAR and system Gradle is unavailable in this environment.
