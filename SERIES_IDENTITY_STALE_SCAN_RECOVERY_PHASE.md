# Series Identity Stale-Scan Recovery

## Goal
Keep user-confirmed series identity corrections safe when MediaStore temporarily omits files during a scan, while reducing the chance that an old correction attaches to a replacement file with the same name and duration.

## Changes
- New corrections store a versioned SHA-256 recovery fingerprint that includes the normalized local folder, filename, duration, and MediaStore modification timestamp.
- Existing URI mappings still take precedence over recovery hints.
- Recovery still requires exactly one current file matching a saved fingerprint.
- Legacy fingerprints remain readable so previously saved corrections are not abruptly invalidated; they retain the existing exact-unique-match rule.
- Temporary absence does not delete saved identity evidence. Ambiguous candidates remain unresolved.
- No media files are renamed/deleted and no playback history or resume state is changed.

## Verification
- Source checks confirm v2 fingerprints include modification time and are preferred for new writes.
- Compatibility check confirms legacy fingerprints remain indexed for previously saved mappings.
- Recovery guard checks confirm unique-match and current-URI precedence remain in place.
- ZIP integrity checked.
- Full Android build not run in this environment; CI verification is still required.
