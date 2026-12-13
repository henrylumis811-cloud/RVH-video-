# Playback Error Recovery — Phase 5G

## Scope

This phase improves recovery feedback and prevents an error from one queue item being displayed over the next item. It deliberately avoids aggressive automatic retries: Media3 already performs its own load retry behavior, while repeated app-level retries can create loops for permanently unavailable files and unsupported codecs.

## Changes

- Clear the previous playback error as soon as Media3 reports a media-item transition. This covers queue advancement, repeat transitions, and externally initiated item changes; the new item is not incorrectly presented with the previous item's failure while it prepares.
- Expand friendly error classification for inaccessible/missing content, DRM-protected content, malformed media, unsupported decoders/codecs, and network/timeout failures.
- Keep raw exception text out of user-facing UI.
- Preserve the existing manual retry action and its current-position resume behavior.
- Preserve service-owned ExoPlayer lifecycle, queue policy, and background audio behavior.

## Validation

Source-level checks verify the transition reset, all error categories, no raw exception message exposure, and preservation of the existing retry position. ZIP integrity is checked after packaging.

Android compilation and physical-device tests are not claimed in this phase; the project archive does not contain a usable Gradle wrapper JAR and no installed Gradle distribution is available in this environment.
