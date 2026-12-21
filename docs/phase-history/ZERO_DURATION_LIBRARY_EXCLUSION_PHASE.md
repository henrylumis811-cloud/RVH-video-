# Zero-duration media exclusion

## Scope

Ensure media with unknown or zero duration is never presented as a playable library item, including secondary Movies command/timeline surfaces.

## Findings

- The Room library/category/folder/recent/favorites/watch-later/history queries already require `durationMs > 0`.
- Collection item queries already require `local_videos.durationMs > 0`.
- The scanner deliberately retains zero-duration rows internally so later scans can retry metadata extraction; these rows are not part of user-facing library streams.
- Two secondary Movies surfaces had a permissive fallback that allowed zero-duration items through when marked Watch Later or Favorite.

## Changes

- `MissionSequence` now includes only items with `durationMs > 0`.
- `MissionTimeline` now includes only items with `durationMs > 0`.
- Favorite/Watch Later status no longer bypasses the zero-duration exclusion.

## Verification

- Source assertion: both permissive predicates removed.
- Source assertion: DAO library/category/folder/favorites/watch-later/history and collection queries retain positive-duration constraints.
- Scanner retry behavior retained.
- Android build/device validation not performed in this environment.
