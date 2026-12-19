# Shorts media-identity playback intent phase

## Scope

Hardened the Shorts player pool against feed-index reuse during filtering, hiding, reordering, and session refreshes.

## Change

- Explicit pause state is now associated with the media URI currently assigned to a pool slot, rather than the numeric pager index alone.
- When a slot is assigned a different URI, its old pause choice and any queued lifecycle-resume marker are cleared.
- Lifecycle restoration rechecks the current media's explicit pause state before resuming it.
- Existing low-RAM pool sizing, neighbor release policy, direct Controls action, and silent last-Short restoration remain unchanged.

## Why

The Shorts feed is allowed to change order while the player pool is alive. A pause choice stored only against index `2`, for example, could accidentally pause a different Short later moved into index `2`. The inverse could also cause a newly assigned item to resume unexpectedly. Media identity prevents that state leakage.

## Validation

- Source-level reference scan confirms the old index-only pause set is no longer used.
- Android build and real-device playback were not run in this environment; verify with the repository's Android CI before release.
