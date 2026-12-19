# Series Identity Collision Safeguards

## Purpose
Prevent multiple historical identity-recovery records from assigning conflicting user-confirmed series names to the same current media file.

## Behavior
- Recovery proposals are collected before any mapping is applied; no longer apply stale records in JSON/map iteration order.
- If multiple viable historical claims target one current URI, recovery proceeds only when every claim agrees on the exact saved title.
- Conflicting titles leave the current file unchanged for manual review.
- When claims agree, the strongest available signature is selected deterministically (v5, v4, v3, v2, then legacy); ties use stable lexical ordering.
- A direct correction already attached to the current URI continues to take precedence over all stale recovery hints.
- Recovery still requires each signature to identify exactly one current candidate. Duplicate candidate collisions remain unresolved.
- The selected signature is promoted to the current URI using the existing reset-compatible storage behavior.

## Scope and safety
No media files are renamed, moved, or deleted. No playback history, resume position, episode grouping, database schema, or external metadata is changed. Existing signature formats remain supported.

## Verification
- Compiled the new pure Kotlin recovery policy with `kotlinc`.
- Runtime assertions passed for conflicting claims, agreeing claims, strongest-signature selection, input-order independence, multiple targets, and invalid proposals.
- Source integration checks and ZIP integrity checks passed.
- Full Android/Compose build was not run; the archive does not include the Gradle wrapper script/JAR and no system Gradle is available in this environment.
