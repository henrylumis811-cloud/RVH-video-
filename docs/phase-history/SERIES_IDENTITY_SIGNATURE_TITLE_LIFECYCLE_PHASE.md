# Series Identity Signature-Title Lifecycle

## What changed

Legacy signature-to-title fallbacks are now retained only while at least one saved URI record still references the signature, either as its primary signature or anywhere in its recovery ladder.

When a stale URI is successfully retired after recovery, orphaned legacy title entries are pruned and the updated map is persisted. Clearing a series-name override uses the same full-ladder reference check rather than checking only primary signatures.

This closes a stale-metadata path where an old signature title could remain indefinitely and later be inherited by an unrelated file that happens to produce the same signature.

## Safety behavior

- URI-specific title corrections remain authoritative.
- A signature fallback remains available while any URI still needs it.
- Shared fallback signatures are not removed while another URI's ladder references them.
- Orphaned signature titles are removed after recovery or explicit clearing.
- Recovery matching and its ambiguity rejection rules are unchanged.

## Verification

- Added pure-policy tests for primary, fallback-ladder, and orphan signature references.
- Kotlin runtime policy tests and source integration checks are run for this milestone.
- Full Android/Compose build is not claimed; no usable Gradle wrapper JAR is present in the archive.
