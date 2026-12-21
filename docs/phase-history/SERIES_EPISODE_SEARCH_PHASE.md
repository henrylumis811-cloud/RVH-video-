# Series Episode Search Phase

## Scope

Add a series-scoped episode finder so users can locate a title or episode identifier in large multi-season collections without manually opening and scanning each season.

## Changes

- Added a search field to each expanded series, with independent query state per series.
- Searches episode titles and explicit season/episode identifiers, including compact labels such as `S01E02`, season/episode phrases, episode ranges, and split-part labels.
- Search results span all seasons, even if a season was previously selected in the season navigator.
- Matching seasons automatically expand while search is active; non-matching seasons are hidden from the result view.
- Displays the number of matching local episode files and a clear no-results state.
- Clearing the search restores the existing season selector and season expansion behavior.
- Search only filters the presentation layer. Episode grouping, logical episode counts, playback targets, queues, ordering, watch history, and persistence are unchanged.

## Verification

- Compiled the actual `SeriesIntelligence.kt` source with minimal model stubs using `kotlinc`.
- Seven runtime assertions passed for title, compact season/episode, season-plus-episode, split part, wrong season, no-match, and episode-range searches.
- Twelve focused source checks passed for per-series state, expanded-only visibility, clear action, all-season search, automatic expansion, result count, no-results state, filtered card rendering, title/season/range/part matching, and unchanged queue path.
- Full Android/Compose build not run: the archive has `gradle-wrapper.properties` but no `gradlew` script or wrapper JAR, and no system Gradle executable is installed.
