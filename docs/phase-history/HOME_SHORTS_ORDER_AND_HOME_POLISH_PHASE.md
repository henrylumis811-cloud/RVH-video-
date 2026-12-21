# Home, source-ordered Shorts, and media-card polish

## Shorts source order
- Direct Shorts entry now uses the existing local library feed order (newest modified first), without session randomization.
- Shorts opened from a Home rail, folder, or collection use that source's current order, beginning at the selected Short and continuing forward.
- Folder ordering follows the local library query; collection ordering follows the user's saved collection positions.
- Hidden URI/folder preferences remain applied when the session is assembled.

## Home structure
- Removed the overlapping cockpit metrics and universal quick-action panels.
- Removed the overlapping For You and Recently Played rails from the Home surface.
- Kept one compact destination row, Continue Watching, Favorites, Recently Added, and Explore Folders.
- Continue Watching, Favorites, and Recently Added are mutually de-duplicated by media URI.
- Removed the inert arrow affordance from section headings.

## Media cards
- Landscape Movies/Music artwork uses a 16:9 card; Shorts use a portrait card and fit presentation.
- Cards show a human-readable title, category, and duration.
- Opaque provider/hash filenames fall back to a useful folder-aware title such as "Short from Camera".
- Folder and Collection rows use the same title formatting and portrait-aware Short artwork.

## Verification
- Source structure and ZIP integrity checked.
- Android Gradle build and device validation remain pending; this environment has no Gradle executable and the archive contains only Gradle wrapper properties.
