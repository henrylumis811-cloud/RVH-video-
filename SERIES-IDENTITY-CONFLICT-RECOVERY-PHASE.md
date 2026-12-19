# Series Identity Conflict Recovery

## Purpose
Expose disagreement between an episode filename's explicit show title and its containing show folder. The filename remains the primary identity because it carries the explicit season/episode marker; the folder name is retained as local evidence rather than silently overriding it.

## Behavior
- When both filename-derived and folder-derived show names exist and differ after Unicode/punctuation normalization, retain the folder name as an identity alternative on the episode.
- Equivalent copies of the same episode aggregate those alternatives deterministically.
- The episode row displays `SERIES FOLDER MISMATCH` and the alternative folder identity.
- Harmless differences in case, accents, punctuation, and spacing do not create a warning.
- No automatic merging, renaming, deletion, external metadata lookup, playback-history mutation, or database migration occurs.

## Verification
- Compiled `SeriesIntelligence.kt` with minimal model stubs using `kotlinc`.
- Runtime checks passed for genuine filename/folder disagreement, normalized matching names, and propagation into grouped series.
- Full Android/Compose build not run; this project archive does not include the Gradle wrapper script/JAR and no system Gradle is available in this environment.
