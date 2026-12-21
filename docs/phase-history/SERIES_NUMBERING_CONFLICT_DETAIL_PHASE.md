# Series Numbering Conflict Detail

## Changes
- Expanded overlap detection from a bare episode-number list into detailed conflict records.
- Each conflicting logical episode number now lists the distinct local filename/title claims that produced the overlap.
- Split parts sharing the same episode span remain one claim and are not incorrectly flagged as competing numbering identities.
- Kept `overlappingEpisodeNumbers` as a compatibility view for existing callers.
- The season UI displays up to eight detailed conflicts and a count for additional conflicts.

## Safety
- No external episode guide or inferred canonical numbering is used.
- No local file is renamed, deleted, merged, or automatically preferred because of a conflict.
- Playback queues, ordering, history, resume positions, and database schema are unchanged.

## Verification
- Source-level checks confirm detailed claims retain filenames, distinct spans drive conflict detection, and the compatibility property remains available.
- Full Android/Compose build requires the repository's Android CI environment.
