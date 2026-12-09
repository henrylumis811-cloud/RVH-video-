# Shorts Playback Recovery — Phase 5W

- Observes Media3 player errors on the active pooled player.
- Shows an in-place retry surface without rebuilding the Shorts feed.
- Retry reuses the same player, preserves its current position, and respects
  the user's explicit pause preference.
- Listener is detached when the pooled player changes or the page leaves.
- A transition to STATE_READY clears the error state.
- No Continue / Start Over prompt is introduced.
