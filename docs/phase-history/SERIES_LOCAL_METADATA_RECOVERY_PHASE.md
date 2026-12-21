# Series Local Metadata Recovery Phase

## Delivered
- Episode files with an explicit season/episode marker can now be grouped even when the filename contains no show-name prefix, provided the file's containing folder has a specific, non-generic name.
- Supported standalone forms include `S01E02`, `Season 1 Episode 2`, and `1x02`, with optional episode-title text after the marker.
- The folder fallback is deliberately conservative. Generic containers such as `Movies`, `Videos`, `TV`, `Series`, `Shows`, `Media`, and `Downloads` are rejected as show identities.
- Existing filename-prefixed detection continues to take precedence, so a file such as `The.Office.S01E01.Pilot.mkv` does not become identified as `Downloads` merely because of its folder.
- Parsed episode titles, season/episode ordering, persistent user title overrides, local artwork, watch state, and playback queue logic remain unchanged.
- No network lookup, external metadata provider, database migration, or new permission was introduced.

## Boundaries
- A folder name is only used when the episode marker itself is explicit and the folder is not a known generic container. Files with no explicit season/episode marker are not promoted to series.
- MediaStore currently supplies the final folder name to this model, not the complete directory hierarchy. If a library uses a generic final folder such as `Season 1`, the app cannot safely recover the show title from its parent directory with the current model.
- This is local structural metadata recovery, not official show/episode metadata or poster matching.

## Validation
- `SeriesIntelligence.kt` compiled independently with Kotlin against minimal model stubs.
- Runtime tests verified folder-derived show identity for `S01E01`, `1x02`, and `Season 1 Episode 3`; episode titles and ordering were preserved.
- Runtime tests verified generic `TV` folder rejection, explicit filename-prefix precedence, and ordinary movie exclusion.
- Existing series playback regression tests passed for in-progress resume, next-unwatched selection, all-watched replay, near-end completion, and completed-episode queue skipping.
- ZIP integrity checked after packaging.
- Full Android/Compose build still requires CI verification; this source archive does not contain the Gradle wrapper scripts/JAR.
