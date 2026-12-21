# Series Identity Move-and-Rename Recovery

## Goal
Allow a user-confirmed series identity correction to survive a file being both moved and renamed, while retaining conservative matching safeguards.

## Changes
- Added a versioned v4 SHA-256 recovery signature built from duration, video dimensions, and MediaStore modification timestamp.
- V4 deliberately excludes filename and folder, allowing recovery after both are changed.
- Recovery still requires exactly one current library file to match the signature. Multiple candidates remain unresolved.
- Existing current-URI mappings retain precedence over every recovery hint.
- Existing v3 move-safe, v2 path-bound, and legacy v1 signatures remain indexed for compatibility.
- A successful recovery is promoted to the current URI and retains RESET behaviour.
- No media files are renamed, moved, or deleted by RVH Video; this only restores the library's user-confirmed series label.

## Important limitation
V4 relies on MediaStore metadata, not a content hash. If Android or a file manager changes the modification timestamp during a move/rename, recovery may not match. If another file has identical duration, dimensions, and timestamp, recovery is intentionally withheld. This avoids guessing but means not every move-and-rename can be recovered automatically.

## Verification
- Source checks confirm v4 excludes filename and folder and includes duration, dimensions, and modification timestamp.
- Compatibility checks confirm v3, v2, and legacy v1 signatures remain indexed.
- Recovery guard checks confirm exact-unique-match and current-URI precedence remain in place.
- Kotlin signature/matching test and ZIP integrity check passed.
- Full Android build not run in this environment; CI verification is still required.
