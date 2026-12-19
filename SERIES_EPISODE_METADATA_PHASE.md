# Series Episode Metadata Phase

## Delivered
- Episode filenames now expose a readable episode title when text follows a recognised season/episode marker.
- Common release suffixes (resolution, codec, source, and audio tags) are removed from the displayed episode title without changing the underlying filename or media URI.
- Episode rows show a consistent season/episode label (for example, S01 • E02) and use the parsed episode title as their display title.
- Movies search also matches parsed episode titles, so users can find an episode by its title rather than only by the original filename.
- Files without a readable title after the marker receive a neutral `Episode NN` fallback.

## Boundaries
- Detection remains local and filename-based. No online metadata provider, external service, or new database schema is introduced.
- Only files with the existing explicit episode markers are grouped. The app does not guess that arbitrary files belong to a series.
- Original filenames, URIs, playback history, resume positions, and queue order remain unchanged.

## Validation
- Kotlin parser compiled independently against a minimal LocalVideoEntity stub.
- Representative filename cases are exercised by the validation harness.
- ZIP integrity and source-level integration checks are required before delivery.
- Android/Compose build still requires CI verification using the project's configured Android SDK and Gradle environment.

## Follow-up
See `SERIES_IDENTITY_PHASE.md` for expanded marker recognition, punctuation-normalized grouping, and deterministic duplicate-file selection.
