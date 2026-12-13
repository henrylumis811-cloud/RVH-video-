# Series Identity Evidence Aggregation

## Purpose
Make recurring folder/name disagreements visible at the series level without silently merging shows or treating a folder label as authoritative.

## Behavior
- Aggregate folder-derived identity alternatives across the episodes in a detected series.
- Normalize Unicode compatibility forms, accents, punctuation, and case before grouping equivalent alternative labels.
- Count distinct affected local episode files and retain up to three example filenames per alternative.
- Show up to two most-supported alternatives in the series header, with a compact count for additional alternatives.
- Keep the filename-derived identity as the primary series identity; episode-level mismatch details remain available.
- Never merge separate series groups, rename files, delete copies, query external metadata, or modify playback history.

## Verification
- Compiled the actual `SeriesIntelligence.kt` source with minimal model stubs using `kotlinc`.
- Runtime checks passed for aggregation across episodes, distinct-file counting, deterministic evidence ordering, and preserving the original series group.
- Existing numbering-conflict runtime checks passed.
- Full Android/Compose build not run; the archive has no Gradle wrapper script/JAR and no system Gradle is available in this environment.
