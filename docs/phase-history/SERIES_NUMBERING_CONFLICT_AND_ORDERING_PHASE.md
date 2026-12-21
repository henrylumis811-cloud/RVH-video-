# Series Numbering Conflict and Ordering Intelligence

## Scope

This phase improves local filename interpretation and makes ambiguous episode coverage visible. It does not fetch external episode guides or infer missing official episodes.

## Changes

- Supports the shortened explicit range form `S01E01-02` in addition to `S01E01-E02` and compact `S01E01E02`.
- The shortened form requires a hyphen and a valid increasing episode number (1–999). A four-digit release year such as `2024` is not accepted as an episode number.
- Keeps the existing season/episode marker formats, so mixed conventions such as `S01E02`, `1x03`, and `Season 1 Episode 4` can coexist in the same canonical series group.
- Orders episodes numerically by season, starting episode, range end, split-part number, then stable title and URI tie-breakers. This avoids lexical ordering such as E10 before E2 and avoids scan-order-dependent ties.
- Detects overlapping logical episode labels when distinct file spans claim the same episode number. The season UI reports these as labels to review; it does not silently delete, merge, or choose between files.
- Split parts with the same episode span are not treated as overlapping numbering conflicts.
- Existing multi-episode files remain one physical playback item. Existing split-part files remain separate playback items.

## Safety boundaries

A filename cannot establish which of two differently labelled overlapping files is authoritative. Both are retained and the overlap is surfaced for review. Likewise, local numbering gaps remain observations about the scanned library, not proof of missing official episodes.

## Verification

Targeted Kotlin compilation and runtime assertions cover shortened and explicit ranges, compact markers, release-year safety, split-part retention, overlap reporting, exclusion of same-span split parts from overlap warnings, and numeric ordering. The Compose UI and full Android application build still require the repository's Android CI environment.
