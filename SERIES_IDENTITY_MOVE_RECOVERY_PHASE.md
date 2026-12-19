# Series Identity Move Recovery

## Goal
Allow a user-confirmed series identity correction to survive a file being moved to a different folder, without weakening the safeguards against assigning a correction to the wrong file.

## Changes
- New corrections use a versioned, folder-independent SHA-256 recovery signature built from normalized filename, duration, video dimensions, and MediaStore modification timestamp.
- A moved file can therefore retain its correction when those file attributes remain stable.
- Recovery still requires exactly one matching current library file; duplicate or ambiguous candidates remain unresolved.
- Existing URI mappings retain precedence over all recovery hints.
- Existing v2 path-bound and legacy v1 signatures remain indexed for backward compatibility.
- Successful recovery promotes the new URI mapping using the matched signature, preserving RESET behaviour.
- No media files are moved, renamed, or deleted; playback history and resume positions are untouched.

## Verification
- Source checks confirm v3 includes filename, duration, dimensions, and modification time but excludes folder path.
- Compatibility checks confirm v2 and legacy signatures remain indexed.
- Recovery guard checks confirm exact-unique-match and current-URI precedence remain in place.
- ZIP integrity checked.
- Full Android build not run in this environment; CI verification is still required.
