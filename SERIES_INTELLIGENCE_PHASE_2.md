# RVH Video — Series Intelligence (Phase 2)

## Included
- Adds a dedicated **Series & Episodes** view in the Movies section.
- Conservative filename recognition for explicit episode markers:
  - `Show.S01E02`
  - `Show 1x02`
  - `Show Season 1 Episode 2`
- Groups only titles with at least two distinct recognised episodes; ordinary movie filenames are not guessed into series.
- Orders episodes by season and episode number.
- Displays season and episode counts, and highlights episodes with a saved in-progress position.
- Offers a direct start/resume action for the first in-progress episode, falling back to the earliest episode.
- Leaves unmatched movies accessible under **Other Movies**.
- Uses the existing local MediaStore library and playback positions. No network access or new database schema is required.

## Deliberate limitations
- This phase does not infer episode numbers from arbitrary filenames or folder names; false grouping is worse than leaving a file ungrouped.
- The current `LocalVideoEntity` does not expose a reliable completed flag. Completed playback positions are reset to zero, so this phase does not claim watched counts or a percentage watched.
- Automatic next-episode playback is not enabled yet. It requires a reliable completion signal and a queue lifecycle that can advance without interrupting unrelated playback.
- Manual series naming, metadata-provider matching, season artwork, and cross-folder grouping overrides are future work.

## Validation
- Source-level checks cover supported filename patterns, conservative grouping threshold, season/episode ordering, and preservation of unmatched movies.
- ZIP integrity checked after packaging.
- Android compilation and on-device MediaStore testing remain unverified in this environment; the supplied project has no executable Gradle wrapper and no system Gradle installation.
