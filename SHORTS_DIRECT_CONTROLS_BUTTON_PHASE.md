# Shorts Direct Controls Button Phase

## User requirement
Remove long-press as the way to access Shorts management controls. Provide a visible button alongside the existing vertical action buttons.

## Implementation
- Removed the `combinedClickable` long-press handler from the Shorts video surface.
- Kept a normal tap on the video for play/pause.
- Added a dedicated `Controls` action with a vertical-more icon to the right-side action rail.
- The new button opens the existing `RecategorizeMenu`, preserving its category, collection, watch-later, details, and hide actions without changing their behavior.
- Existing Like, Comments, Share, timeline and swipe navigation remain in place.

## Validation
- Source inspection confirms there is no long-press gesture attached to the video surface.
- Source inspection confirms the Controls button opens the existing menu.
- Android compilation and on-device interaction testing remain pending in an environment with the Gradle wrapper JAR/system Gradle.
