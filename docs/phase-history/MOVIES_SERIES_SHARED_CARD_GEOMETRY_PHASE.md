# Movies and Series Shared Card Geometry

## Changes
- Centralised the overview-card artwork corner radius and content spacing in one shared style definition.
- Applied the same geometry to standalone Movie cards and Series overview cards.
- Kept the Music-inspired 16:9 artwork, title-under-artwork hierarchy, subtle progress indicator, and compact metadata.
- No changes to series identity, episode grouping, playback queues, favorites, watch-later, or context-menu behaviour.

## Verification
- Kotlin source assertions confirm both overview card implementations use the shared geometry constants.
- ZIP structure and integrity checks performed after packaging.
- Android compilation and physical-device rendering remain unverified; the archive does not include `gradle-wrapper.jar`.
