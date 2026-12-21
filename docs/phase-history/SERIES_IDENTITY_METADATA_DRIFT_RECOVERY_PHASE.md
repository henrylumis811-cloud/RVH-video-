# Series Identity Metadata-Drift Recovery

## Purpose

Make a user-confirmed series title correction more resilient when MediaStore refreshes mutable media metadata after a file has been scanned again.

## Changes

- Added a versioned v5 recovery signature based on a Unicode NFKC-normalized filename (without its extension) and duration rounded to a five-second bucket.
- The v5 signature intentionally ignores video dimensions and MediaStore modification time, which can change during metadata refreshes or remuxing.
- Existing v4 move-and-rename, v3 move-safe, v2 path-bound, and legacy signatures remain available for compatibility.
- Recovery still requires exactly one current file candidate. Duplicate or otherwise ambiguous candidates are not assigned.
- Existing URI-bound user corrections retain precedence over all recovery hints.

## Boundaries

- V5 does not survive a simultaneous filename change; v4 remains the route for move-and-rename when its metadata fields remain stable.
- A duration change large enough to cross a five-second bucket boundary can prevent v5 recovery.
- Files sharing the same normalized filename and duration bucket are intentionally treated as ambiguous.
- No media file is renamed, moved, rewritten, or deleted. Playback history and resume positions are untouched.
- No database migration is required; the existing versioned signature maps are reused.

## Verification

- Source checks confirm v5 is indexed before legacy signatures, URI-bound corrections retain precedence, and recovery still requires exactly one candidate.
- Scenario checks cover dimension/timestamp drift, a small duration variation within one bucket, a different filename, and ambiguous duplicate candidates.
- ZIP integrity verified.
- Full Android/Compose build not run in this environment; CI verification remains required.
