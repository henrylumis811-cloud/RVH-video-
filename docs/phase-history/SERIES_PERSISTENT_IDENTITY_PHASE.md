# Series Persistent Identity Phase

## Scope

Allow users to correct automatically detected series names and merge differently named detected groups without introducing remote metadata dependencies or changing playback history.

## Changes

- Added a persistent SharedPreferences mapping from episode content URI to a user-confirmed series title.
- Added a rename control to each series header.
- Saving a title applies it to every detected episode in that series across the full Movies library, even when the visible list is filtered.
- Groups with different detected names can be merged by assigning the same confirmed title to both groups.
- Reset removes the user override and returns the episodes to filename-derived identity.
- Series grouping remains conservative: explicit season/episode markers are still required; ordinary movie files are not guessed into a series.
- Existing season ordering, local artwork, watch state, resume positions, and playback queue callbacks are preserved.
- Overrides are local to the device and keyed by media URI; they are not synced or uploaded.

## Verification

- Kotlin compilation of the actual `SeriesIntelligence.kt` with a minimal `LocalVideoEntity` test stub passed.
- Runtime test passed: two differently named detected episode groups merged under one user-confirmed title, while a normal movie remained excluded.
- Seven targeted source integration checks passed.
- Full Android build was not run: this project copy has no `gradlew` script or wrapper JAR, and no system Gradle executable is installed in this environment.
