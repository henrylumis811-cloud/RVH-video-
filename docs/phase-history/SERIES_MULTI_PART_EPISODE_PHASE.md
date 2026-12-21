# Series Multi-Part Episode Intelligence

## Purpose
Keep explicitly split files for the same episode together in playback order, instead of treating later parts as duplicate copies and silently discarding them.

## Changes
- Detects explicit trailing split markers: `Part 1`, `Pt. 2`, `CD1`, `Disc 2`, and `Disk 2` (case-insensitive).
- Retains the part number as local parsed metadata; no database migration is needed.
- Deduplicates quality variants by season, episode, and part number, so duplicate encodes of Part 1 still resolve to the strongest local copy while Part 2 remains in the queue.
- Sorts parts deterministically after their shared season/episode number.
- Displays `PART n` beside the episode number in the season list.
- Counts a multi-part set as one logical episode in the series total and season's detected episode count.
- Leaves files without an explicit season/episode marker outside series grouping, even if their names contain `Part 1`.

## Scope and safeguards
- This does not infer episode numbers from arbitrary file order.
- It does not combine unrelated episode numbers into one file or infer missing official season counts.
- Only explicit trailing part markers are interpreted. Ambiguous suffixes such as `.1` or `-02` remain untouched.
- Part files remain separate playback items so playback can progress through each physical file in order.

## Verification
- Kotlin compilation of the actual `SeriesIntelligence.kt` with minimal model stubs passed.
- Eight runtime checks passed: Part 1/2 retention, logical episode counting, `Pt.`, `CD`, and `Disc` parsing, title cleanup, quality-variant deduplication, and ordinary movie exclusion.
- Existing season numbering-gap tests are rerun for regression coverage.
- ZIP integrity and targeted UI/source checks passed.
- Full Android/Compose build remains a CI requirement.
