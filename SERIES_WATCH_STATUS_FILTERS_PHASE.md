# Series Watch-Status Filters Phase

## Scope

Add per-series watch-state filters so large local series libraries can be browsed by what remains to watch, what is in progress, and what has already been completed.

## Changes

- Added independent per-series filters: ALL, UNWATCHED, IN PROGRESS, PLAYED BEFORE, and WATCHED.
- Filters combine with the existing episode title/identifier search.
- Filters respect the currently selected season; text search continues to search across all seasons.
- Empty states distinguish no search matches from no episodes in the selected watch state.
- Result counts identify physical episode files, matching the actual rows displayed (multi-episode files remain one row).
- Uses existing playback history and completion/resume calculations; no schema, playback queue, ordering, or history changes.

## Verification

- Source checks validate all five filter states, conjunction with episode search, selected-season behavior, result counts, and empty states.
- ZIP integrity checked after packaging.
- Full Android/Compose build not run because the archive does not include Gradle wrapper script/JAR and no system Gradle installation is available in this environment.
