# Series Batch Recovery Arbitration

## What changed

Recovery arbitration now has a deterministic final tie-breaker for historical provenance. When multiple historical records agree on the exact current URI, title, signature strength, and signature value, the lexically stable historical URI is selected as the provenance record. This removes the last dependency on collection/MediaStore iteration order from the selected proposal.

The recovery decision remains conservative:
- A current target with conflicting confirmed titles is rejected.
- An unrelated target with unanimous evidence can still recover in the same batch.
- Multiple signature matches that point to different current files remain unresolved.
- A current URI's explicit correction still takes precedence in `AppSettings`.
- No weak or ambiguous signature is promoted merely to make a batch complete.

## Verification

- Added order-reversal tests for tied provenance selection.
- Added a mixed-batch test proving one conflicting target does not block an independent unanimous target.
- Pure Kotlin policy runtime assertions and source integration checks are run for this milestone.
- Full Android/Compose build is not claimed because the package does not include a usable Gradle wrapper JAR and no system Gradle is available in this environment.
