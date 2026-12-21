# Shorts Explicit Selection and Interface Polish

## Changes

- Preserve an explicitly selected Short in `ShortsViewModel.requestedShort` until the next fresh feed session consumes it. This prevents the randomized session started by `ShortsScreen` from replacing a folder/search/details selection before the pager resolves its URI.
- Route the first Short selected through a collection's play action through the same explicit-selection path.
- Keep Feed Settings reachable even when no videos or folders are currently hidden.
- Add a restrained top gradient so the status/header remains readable over bright footage.
- Replace opaque hash-like folder fallback titles with `Untitled Short` and avoid exposing hash-like folder names.
- Replace technical resolution metadata with meaningful source-folder metadata where available.
- Preserve the existing Shorts timeline placement and action rail placement. No Continue/Start Over prompt was added.

## Validation

- Source-level inspection confirms explicit Short selection is retained through fresh-session construction and consumed after it is placed at the front of the feed.
- ZIP integrity and duplicate-root checks are performed on the deliverable.
- Android compilation/device playback was not run: this source archive has `gradle-wrapper.properties` but no `gradle-wrapper.jar`, and no system Gradle executable is available in this environment.
