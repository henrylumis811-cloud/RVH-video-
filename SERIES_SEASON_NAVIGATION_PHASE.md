# Series Season Navigation Phase

## Scope

Make multi-season series easier to navigate without changing episode detection, playback queues, or watch-history data.

## Changes

- Added a compact, horizontally scrollable season selector to expanded series that contain more than one detected season.
- `ALL SEASONS` preserves the full season overview.
- Selecting a season filters the expanded series view to that season and expands its season panel, reducing scrolling through large libraries.
- Selecting another season switches the focused season; the existing season expand/collapse behavior remains available in the all-seasons view.
- Single-season series keep the simpler existing layout and do not receive redundant navigation controls.
- Selection is held in screen state only; no database or settings migration is introduced.

## Verification

- Focused source checks confirm the selector is only shown for expanded multi-season series, provides an all-seasons reset, filters to the selected season, and expands the selected season.
- Confirmed the selected-season filter is applied only to season presentation; series grouping, episode parsing, progress calculations, playback targets, and queue construction are unchanged.
- ZIP integrity checked after packaging.
- Full Android/Compose build not run because the archive contains only `gradle-wrapper.properties` (no wrapper script or JAR), and no system Gradle executable is installed.
