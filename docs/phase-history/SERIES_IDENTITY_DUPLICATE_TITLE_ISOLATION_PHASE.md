# Series Identity Duplicate-Title Isolation

## Purpose

Prevent one physical copy's user-confirmed series correction from overwriting another copy's historical correction when both files happen to share the same recovery signature.

## Changes

- Added a URI-specific historical title map alongside the existing signature-level title map.
- New corrections persist the confirmed title against every affected source URI, including equivalent physical copies.
- Recovery prefers the URI-specific title and falls back to the legacy signature-level title for installations created before this phase.
- Legacy signature-level entries are no longer overwritten by later corrections when a signature is already present; URI-specific entries retain the distinct decisions.
- On successful recovery, the chosen title is promoted to the new current URI together with the selected signature, and superseded source-URI mappings for that signature are removed.
- RESET removes URI-specific title records for the affected files and preserves signature-level records still referenced by other mappings.
- Existing direct current-URI overrides remain authoritative. Multiple viable claims targeting one current URI still recover only when all claims agree on the exact title.

## Safety boundaries

- This does not relax the exactly-one-current-candidate requirement. Two files sharing a recovery signature remain ambiguous and are not automatically assigned.
- Conflicting historical titles for one current candidate remain unresolved.
- No media files are renamed, moved, rewritten, or deleted. Playback history, resume positions, episode grouping, and database schema are unchanged.
- Existing signature-level records remain readable as a compatibility fallback.

## Verification

- Pure Kotlin recovery policy compiled with `kotlinc`.
- Runtime assertions passed for conflicting claims, agreeing claims, signature precedence, input-order independence, invalid proposals, URI-specific title precedence, and legacy fallback.
- AppSettings integration source checks and ZIP integrity checks passed.
- Full Android/Compose build was not run; this environment does not include the Gradle wrapper script/JAR or a system Gradle installation.
