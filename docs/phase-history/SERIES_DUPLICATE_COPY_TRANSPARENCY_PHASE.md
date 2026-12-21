# Series Duplicate-Copy Transparency

## Purpose
Make duplicate local files for the same explicit series episode visible without silently deleting media or changing playback behavior.

## Behavior
- Files with the same season, episode span, and split-part identity remain one logical episode row.
- The existing deterministic quality selector still chooses the strongest local copy (resolution, duration, modification time, then URI tie-breaker).
- The selected episode row now reports the number of equivalent local copies when more than one exists, and identifies that the best copy was selected.
- Distinct overlapping episode spans continue to use the existing season-level overlap warning; split parts remain separate parts and are not treated as duplicates.
- No media files are deleted, moved, or modified. No database migration or playback-history change is introduced.

## Safety boundaries
This is informational only. The UI does not claim that lower-resolution copies are corrupt or safe to delete. It does not expose a destructive cleanup action.

## Verification
Source-level checks and archive integrity are run for this milestone. A full Android/Compose build requires CI verification because the supplied archive does not include the Gradle wrapper script/JAR.
