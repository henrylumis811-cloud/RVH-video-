# RVH Video — Movies / Series Classification Phase

## Changes
- Series candidates now require at least two distinct episode files after equivalent local copies are collapsed. A lone file with an S/E-style filename remains a standalone movie.
- Classification is performed against the complete movie library, rather than the current filtered/search result. Searching for one episode no longer changes the underlying classification.
- The Movies view excludes videos belonging to detected multi-episode series.
- The Series view shows only confirmed series groups; unmatched single-file candidates are no longer displayed under a Movies subsection inside Series.
- Duplicate local copies continue to count as one episode, and the strongest local copy remains the selected playback/artwork candidate.

## Packaging correction
- Removed the accidental second full project copy previously nested under `rvh_nextwork/`.
- The archive now contains one project tree at its root.

## Validation
- Source-level checks and ZIP integrity checks performed.
- Android compilation and device rendering were not run in this environment. The project archive does not include `gradle-wrapper.jar`, and no system Gradle executable is available here.
