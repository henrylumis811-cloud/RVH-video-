# Series Multi-Episode File Intelligence

## Purpose
Represent one local video file that explicitly contains more than one consecutive episode without duplicating that physical file in playback queues.

## Supported explicit patterns
- `Show.S01E01-E02.mkv`
- `Show.S01E01E02.mkv`
- Existing single-episode forms remain supported, including `S01E02`, `S1 EP02`, `1x02`, and `Season 1 Episode 2`.

Only a second explicit `E`, `EP`, or `EPISODE` marker is treated as a range. A bare suffix such as `-02` is not interpreted as another episode because it can be release metadata or a filename suffix.

## Behaviour
- Stores the ending episode number as parsed metadata on the existing local-file model; no Room schema migration is required.
- Exposes the covered logical episode numbers for counts and numbering-gap analysis.
- Counts each covered episode in series and season totals and progress summaries.
- Displays a range such as `S01 • E01–E02` on the single file row.
- Keeps the file as one `SeriesEpisode` playback item, so it is queued and played exactly once.
- Preserves split-file part handling; each physical part remains a distinct playback item, while quality variants of the same range and part are still deduplicated.
- Numbering gaps are computed from all locally represented episode numbers, including ranges.

## Safeguards
- Does not infer ranges from bare trailing numbers or arbitrary file order.
- Does not create synthetic episode files or duplicate playback queue entries.
- Does not infer official season totals or leading/trailing missing episodes.
- Does not alter ordinary movie classification when explicit season/episode markers are absent.

## Verification
- Kotlin compilation of the actual `SeriesIntelligence.kt` with minimal model stubs passed.
- Runtime checks passed for hyphenated and concatenated explicit ranges, single-episode non-range filenames, logical episode counts, split-part retention, one-file/one-queue-entry behaviour, and numbering-gap regression.
- Source integration checks and ZIP integrity checks passed.
- Full Android/Compose build remains a CI verification requirement.
