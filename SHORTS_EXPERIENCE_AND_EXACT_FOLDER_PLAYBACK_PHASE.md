# RVH Video — Shorts Experience and Exact Folder Playback

## Changes
- Explicitly selected Shorts from folders, search, details, and collections are pinned to the front of the active Shorts session before navigation. The requested URI is then resolved by the pager instead of silently falling back to the saved/random feed item.
- The requested Short is included even when the current feed was being initialized; session planning preserves that explicit destination.
- The Shorts top overlay now respects the status-bar inset and uses a restrained `SHORTS` heading with a compact filter indicator.
- Portrait video playback uses a full-bleed zoom resize mode to avoid unnecessary letterboxing in the Shorts viewport.
- Hash-like media-store filenames are replaced in the player caption with a readable folder-based fallback or `Untitled Short`.

## Verification
- ZIP structure checked for a single project tree and no duplicated nested project copy.
- Source-level checks performed for all changed navigation branches and requested-item feed handling.
- Android compilation/device playback not run in this environment; the supplied project has no Gradle wrapper JAR and no system Gradle executable.
