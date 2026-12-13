# Shorts Buffering Stall Recovery — Phase 5X

## Behaviour

- Ordinary buffering is left alone; no warning appears immediately.
- A recovery surface appears only after eight continuous seconds in
  Media3 STATE_BUFFERING while the current Short is intended to play.
- The timer is cancelled/reset when buffering ends, playback is paused,
  the page/player changes, or the player returns to STATE_IDLE/STATE_READY.
- Try Again reuses the same pooled player, preserves the current timestamp,
  prepares again, and restores playback only when the user has not explicitly
  paused that Short.
- Actual Media3 playback errors continue to use the Phase 5W recovery surface.
- The Shorts feed is not rebuilt and no additional ExoPlayer is allocated.
- Silent automatic resume remains; no Continue / Start Over prompt exists.

## Validation

Source-level checks cover listener lifecycle, the eight-second threshold,
buffer-state rechecks, user pause protection, same-player retry, timestamp
preservation, and recovery-state clearing. Android compilation and device
testing remain required.
