# Series Season-Folder Recovery Phase

## Delivered
- Persisted the complete MediaStore `RELATIVE_PATH` on each local video row, rather than retaining only the final folder name.
- Added Room migration 7 -> 8 with a non-null `relativePath` column defaulting to an empty string, preserving existing library rows and user-owned state.
- Scanner writes the relative path for new and reclassified media and refreshes changed directory paths independently of media modification timestamps.
- On Android versions/providers without `RELATIVE_PATH`, the scanner safely retains any previously stored path.
- Series detection can now recover the show name from structures such as `TV/Breaking Bad/Season 1/S01E01.mkv` by skipping generic roots and `Season N` directories and selecting the nearest meaningful ancestor.
- Explicit filename-derived show names retain precedence. Generic roots such as `TV`, `Downloads`, and `Movies`, season-only directories, and ordinary movie files are not promoted to series.
- Existing episode numbering, season ordering, title overrides, watch state, artwork, and playback queue logic remain unchanged.

## Validation
- Actual `SeriesIntelligence.kt` compiled with Kotlin against a model stub including `relativePath`.
- Runtime test passed for show recovery across two season folders, correct season grouping, explicit filename identity, generic path rejection, and ordinary movie exclusion.
- Source inspection confirmed migration 7 -> 8, scanner path refresh, and DAO update wiring.
- ZIP integrity checked after packaging.
- Full Android/Room/Compose build still requires CI verification; this source archive does not include the Gradle wrapper scripts/JAR.

## Boundaries
- This recovers identity from folder structure only when the path contains a meaningful show folder and the filename has an explicit season/episode marker.
- It does not fabricate missing episode numbers or claim official online metadata.
