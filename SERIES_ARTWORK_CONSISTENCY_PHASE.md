# Series Artwork Consistency Phase

## Scope

Make the local series artwork source stable and representative across refreshes without introducing online posters, guessed metadata, or new permissions.

## Changes

- Added a deterministic `SeriesGroup.artworkEpisode` selector.
- Prefers a complete single-file episode over an explicitly split part.
- Among equivalent candidates, prefers the highest local pixel resolution, then duration.
- Uses season/episode and URI tie-breakers so source selection does not depend on MediaStore enumeration order.
- The series header now uses this selector instead of whichever episode happens to be first in the incoming list.
- Artwork continues to come from the existing local thumbnail pipeline; no external artwork lookup or fabricated poster is introduced.
- Playback ordering, episode identity, watch state, and queue behaviour are unchanged.

## Verification

- Kotlin engine compilation and focused selector tests are run for this phase.
- Full Android/Compose build status is reported separately; source-level checks are not a substitute for CI.
