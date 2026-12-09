# RVH Video — Phase 5F: Playback Stability & Resource Recovery

## Changes

### MediaController listener lifecycle
- `PlaybackClient.unbind()` now removes both its internal state listener and every externally registered listener from the outgoing controller.
- `onControllerDisconnected()` performs the same external-listener cleanup for the disconnected controller.
- External listeners remain registered in the client-side set and are reattached to the next controller in `bind()`. This preserves the existing subscription contract while preventing old controllers from retaining stale UI callbacks.

### Shorts player-pool lifecycle recovery
- When a page falls outside the active pool window and its ExoPlayer is released, its pending lifecycle-resume marker is removed too.
- An explicit user pause clears that page's pending lifecycle-resume marker, preventing a stale resume intent from overriding the user's pause after an Activity transition.
- The bounded pool, current-page-only playback, adjacent-player preparation policy, and explicit pause persistence remain unchanged.

## Validation performed
- Source-level checks verify listener detach paths for both normal unbind and controller disconnect.
- Source-level checks verify stale Shorts lifecycle markers are cleared on page release and explicit pause.
- ZIP integrity checked after packaging.

## Not performed
- Android Gradle compilation, emulator playback tests, device lifecycle tests, and decoder/resource profiling were not available in this environment. This phase is source-reviewed and packaged, not build-certified.
