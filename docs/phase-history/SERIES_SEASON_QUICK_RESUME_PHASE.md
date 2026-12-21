# Series Season Quick Resume Phase

## Scope

Make large series libraries easier to navigate by allowing a user to start the next unfinished episode directly from a season row, without first expanding the episode list. Playback queue and watch-history storage remain unchanged.

## Changes

- Added season-scoped next-episode selection. It prioritizes an unfinished episode with saved progress, then falls back to the earliest unfinished logical episode number.
- Split files are evaluated as the same logical episode number while retaining their existing physical-file playback behavior.
- Added a compact season-level PLAY NEXT / RESUME action. It uses the existing series queue builder, so playback continues to follow the established series ordering and watched-episode filtering.
- Fully watched seasons show SEASON COMPLETE and do not offer a misleading next action.
- Kept the action on a separate line below the season header to avoid squeezing the season title, artwork, and watch counts on narrow screens.
- No database schema, permission, scanning, or playback-history changes.

## Verification

- Compiled the actual SeriesIntelligence.kt with minimal model stubs using kotlinc.
- Runtime tests passed for earliest unfinished selection, in-progress priority, and completed-season behavior.
- 10 focused source checks passed, including preservation of existing queue and completion semantics.
- ZIP integrity checked after packaging.
- Full Android/Compose build not run: this source archive does not include the Gradle wrapper script/JAR, and no system Gradle installation is available in this environment.
