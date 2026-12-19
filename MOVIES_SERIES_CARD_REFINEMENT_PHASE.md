# Movies and Series Card Refinement

## Scope
Refines the Series overview cards inside the Movies/Series library to use the same compact landscape media-card language as the Music and Movies grids.

## Changes
- Keeps series artwork in a consistent 16:9 landscape frame.
- Adds a restrained season-count badge over the artwork.
- Keeps watch progress as a thin accent strip at the bottom of the artwork.
- Simplifies metadata to episode count, watched count, and in-progress count.
- Keeps Play/Resume, rename, and expand actions available beneath the card.
- Makes artwork/title taps consistently expand or collapse the series.
- Adds the standard artwork placeholder when a series has no representative artwork.

## Preserved
Episode grouping, playback queue selection, resume positions, watched-state calculations, title correction, season navigation, episode search, and episode-level controls are unchanged.

## Verification
Source-level structural checks and ZIP integrity checks performed. Android compilation and device testing have not been performed in this environment.
