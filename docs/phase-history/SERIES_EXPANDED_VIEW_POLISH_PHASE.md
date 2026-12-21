# Series Expanded View Polish

## Changes
- Reworked season headers into a compact hierarchy: season label, episode count, watched count, in-progress count, and a concise progress percentage.
- Removed the long next-episode title from the season-level action to prevent narrow-screen overflow; the action now communicates Resume/Play Next and episode number, while the episode title remains in its episode card.
- Preserved season expansion, episode search/status filters, numbering diagnostics, playback queue, and per-episode long-press actions.

## Validation
- Source-level target checks completed.
- ZIP structure checked; project files remain at archive root.
- Android Gradle build not run: this archive has no gradle-wrapper.jar and the environment has no system Gradle.
- Device layout validation remains required, especially on narrow screens.
