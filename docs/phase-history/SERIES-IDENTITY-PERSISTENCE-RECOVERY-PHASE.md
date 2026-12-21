# Series Identity Persistence and Recovery

## Purpose
Make user-confirmed series title corrections more resilient when Android MediaStore replaces a content URI during a library refresh, while preserving conservative identity boundaries.

## Behavior
- Existing URI-keyed title overrides remain the authoritative and backward-compatible source.
- New corrections also store a SHA-256 recovery signature derived from the normalized relative folder, filename, and duration.
- On library refresh, a stale correction can be reattached only when that signature identifies exactly one current local file.
- Existing URI mappings take precedence over recovered mappings.
- Ambiguous or incomplete matches are ignored; the app never guesses across folders or same-named files.
- RESET removes URI mappings and associated recovery metadata for the selected physical files.
- Media files, playback history, resume positions, and series grouping rules are not modified by the recovery mechanism.

## Safety limits
A moved file may not recover its correction because folder identity is part of the signature. This is intentional: avoiding a correction leaking onto an unrelated same-named file is more important than recovering every possible move.

## Verification
- Source checks cover backward compatibility, signature generation, unique-match gating, URI precedence, and reset cleanup.
- Full Android/Compose build remains subject to CI verification.
