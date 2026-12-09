# RVH Video — Phase 5A: Playback & Library Resource Efficiency

## Scope

This checkpoint continues performance work from the Phase 4 project baseline. It makes narrowly scoped lifecycle and memory improvements without changing visible UI or playback behavior.

## Changes

### Music ViewModel listener ownership

- Removed a redundant `Player.Listener` registration from `MusicViewModel`.
- The ViewModel already observes `PlaybackClient.state` in `viewModelScope` and derives its playing state from that stream.
- The removed listener duplicated the same update and was registered on an application-scoped client, where it could outlive a cleared ViewModel.
- State observation remains lifecycle-bound to `viewModelScope`.

### Media scanner memory efficiency

- Construct scan fingerprints directly from the existing URI-indexed snapshot, avoiding an intermediate map allocation.
- Track seen MediaStore URIs in a `HashSet` from the start rather than accumulating a `MutableList` and allocating a second set before pruning.
- Preserve the existing successful-query-only pruning guard, serialized scans, metadata fallback, and user-state preservation.

## Compatibility and behavior

- No database schema changes.
- No UI changes.
- No changes to playback queue, resume position, or media classification rules.
- No new dependencies.

## Validation

- Source-level checks verify the removed listener registration and import, the existing lifecycle-bound playback state collection, direct fingerprint construction, and set-based URI tracking.
- ZIP archive integrity verified.
- Android compilation and physical-device profiling were not run in this environment; the project must still be validated through its Android Gradle build/CI workflow.

## Next targets

1. Measure Shorts player-window allocations and decoder startup on representative devices.
2. Add repeatable large-library scan and playback stress measurements.
3. Profile thumbnail cache hit rate and memory pressure before changing cache policy.
