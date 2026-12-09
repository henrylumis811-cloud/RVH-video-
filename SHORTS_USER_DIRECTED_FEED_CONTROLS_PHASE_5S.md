# Phase 5S — User-Directed Shorts Feed Controls

## Changes
- Added long-press actions to hide one video from the Shorts feed or hide its source folder from Shorts.
- Persisted exclusions locally in `AppSettings` using URI and folder-name sets.
- Applied exclusions only when building the Shorts session; source media and the underlying library remain unchanged.
- Added active-session removal so a hidden item/folder disappears immediately without waiting for the next app opening.
- Added a feed-preferences surface that reports the number of hidden videos/folders and restores all hidden content in one action.
- Added an empty-feed recovery action when exclusions leave no Shorts available.
- Kept exclusions independent from watch history, favorites, Watch Later, Movies, and Music ordering.

## Behaviour and boundaries
- “Hide this video from Shorts” affects the exact media URI only.
- “Hide this folder from Shorts” affects Shorts whose `folderName` exactly matches the selected source folder.
- Neither action deletes files, changes media categories, nor removes items from the main library.
- All preference data remains on-device.

## Validation
- Source assertions verify persistent preference keys, planner filtering, immediate session filtering, restore controls, and isolation from library mutation.
- ZIP integrity is checked after packaging.
- Android compilation and physical-device testing remain outstanding because this project archive does not include the Gradle wrapper launcher/JAR and the working environment has no system Gradle executable.
