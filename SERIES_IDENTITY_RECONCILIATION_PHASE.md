# Series Identity Reconciliation

## Scope

This phase makes explicit local series-title identity resilient to harmless Unicode and formatting differences. It does not infer a show from episode content, fetch external metadata, or merge titles based on a guessed year or franchise relationship.

## Changes

- Canonical grouping keys use Unicode NFKC normalization, then remove combining accent marks.
- Case, punctuation, underscores, dots, and whitespace remain irrelevant to identity, as before.
- Display titles preserve their readable original spelling; only the internal comparison key is normalized.
- Years and meaningful title words remain part of the key, preventing automatic merging of same-name remakes.
- Existing user-confirmed series renames and per-file URI overrides remain unchanged.
- Existing season/episode numbering, ranges, split parts, overlap warnings, playback ordering, and queue identity are untouched.

## Safety boundaries

A file rename can change its MediaStore URI, and filename-only logic cannot safely prove that a newly named file is the same episode as an old file. This phase therefore does not migrate user overrides across changed URIs or merge different titles based on folder proximity. Those cases need explicit stable file identity or user confirmation.

## Verification

The series engine was compiled with Kotlin using minimal model stubs and exercised with targeted identity-normalization tests. Full Android/Compose build remains a CI verification step.
