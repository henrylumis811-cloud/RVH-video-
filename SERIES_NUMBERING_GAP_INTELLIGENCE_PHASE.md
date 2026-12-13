# Series Numbering-Gap Intelligence

## Purpose
Make gaps in locally detected episode numbering visible without inventing expected episode counts or claiming that the local library represents a complete season.

## Changes
- `SeriesSeason.numberingGaps` reports only episode numbers strictly between the lowest and highest positive episode numbers found locally.
- `SeriesSeason.detectedEpisodeCount` reports distinct episode numbers represented in the season, rather than raw file count.
- Season headers now say `EPISODES FOUND` to avoid implying a complete season count.
- Season sections display a compact `NUMBERING GAPS IN LOCAL LIBRARY` note, capped at eight explicit numbers with a remaining-count suffix.
- No placeholder episodes are created; playback queues, episode order, watched state, resume positions, artwork and persistent series identity remain unchanged.

## Important interpretation
A numbering gap means only that no matching local episode number was detected between two observed numbers. It does not establish that the episode exists in the official season, nor that the library is incomplete. No leading or trailing missing episodes are inferred because there is no authoritative season episode count.

## Verification
- Kotlin compilation of the actual `SeriesIntelligence.kt` with minimal model stubs passed.
- Five runtime tests passed: internal gap detection, contiguous numbering, no leading-gap inference, multiple internal gaps, and distinct episode counting.
- UI source integration checks and ZIP integrity checked separately.
- Full Android/Compose build remains a CI requirement; this archive does not include the Gradle wrapper scripts/JAR needed for a complete local Android build.
