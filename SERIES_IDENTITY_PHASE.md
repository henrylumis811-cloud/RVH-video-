# Series Identity & Episode Matching Phase

## Delivered
- Expanded explicit episode-marker recognition to include `S01E02`, `S01 EP02`, `S01 - Episode 02`, `1x02`, bracketed `1x02`, and `Season 1 Episode 2` / `Season 1 Ep 2` naming styles.
- Normalized punctuation and spacing in detected series titles so equivalent names such as `The.Office` and `The-Office` are grouped together.
- Preserved a readable display title while using a normalized identity key only for matching.
- When multiple local files map to the same season/episode number, selection is deterministic and prefers the highest-resolution copy, then duration, then most recently modified file.
- Expanded release-tag cleanup for common resolution, codec, HDR, and audio suffixes in displayed episode titles.
- Ordinary movie filenames without explicit season/episode markers remain ungrouped.

## Boundaries
- Detection remains local and filename-based; no network metadata provider, external service, or database migration was introduced.
- Ambiguous names are deliberately not guessed into series.
- Multiple editions of the same numbered episode collapse to one preferred local copy in the grouped series view; the underlying media files remain in the library and can still be found in the ungrouped view.
- Original filenames, URIs, playback history, resume positions, and playback queue contracts remain unchanged.

## Validation
- Kotlin parser compiled independently against a minimal `LocalVideoEntity` test stub.
- Five filename patterns passed, including bracketed numbering and explicit `EP` / `Episode` variants.
- Punctuation-normalized grouping, deterministic highest-resolution duplicate selection, and ordinary movie exclusion passed.
- ZIP integrity and source-level integration checks passed.
- Full Android/Compose compilation remains unverified: this archive contains neither Gradle wrapper scripts nor the wrapper JAR, and no system Gradle installation is available in this environment. CI must verify the complete Android build.
