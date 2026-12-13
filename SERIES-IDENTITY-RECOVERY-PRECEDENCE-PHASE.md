# Series Identity Recovery Precedence

## Purpose
Prevent an older URI-recovery hint from overwriting a newer explicit series-title correction already attached to the current MediaStore URI.

## Behavior
- Recovery still requires a nonblank saved title, a stale source URI, and exactly one current file matching the conservative recovery signature.
- Before applying a recovered title, the resolver now checks whether the current URI already has an explicit title override.
- If the current URI is already present in the resolved override map, that explicit mapping wins and the stale recovery hint is not promoted over it.
- If no current-URI override exists, the existing unique-match recovery and URI-promotion behavior remains unchanged.
- Ambiguous matches remain unresolved; no media files, playback history, resume positions, or grouping rules are changed.

## Verification
- Source checks cover the explicit-current-URI precedence guard, unique-match gating, stale-URI requirement, recovery signature, and promotion path.
- Full Android/Compose build remains subject to CI verification because this archive does not include the Gradle wrapper script or wrapper JAR.
