# Series Large-Library Browsing Phase

## Scope

Reduce visual overload when a local library contains many detected shows and seasons, while keeping playback and watch-state behavior unchanged.

## Changes

- Series groups now start collapsed, leaving a compact show-level index instead of immediately rendering every season and episode row.
- Each show has an explicit expand/collapse control in its header; the existing series artwork, progress, counts, Play/Resume/Replay action, and rename action remain available while collapsed.
- Seasons now start collapsed when a show is opened. Users expand only the season they want to browse.
- Expansion state is held in Compose state for the lifetime of the screen, so expanding one show or season does not alter another.
- Existing season artwork, progress, numbering-gap/conflict indicators, episode ordering, and playback queue logic are preserved.

## Verification

- Source checks confirm both hierarchy levels default to collapsed and that episode rows remain gated by the season expansion state.
- Source checks confirm the existing playback target, queue construction, watch-state calculations, and season diagnostics remain present.
- ZIP integrity checked.
- Full Android/Compose build not run in this environment because the archive does not contain the Gradle wrapper script/JAR and no system Gradle installation is available.
