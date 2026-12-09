# Shorts Playback Transition Reliability — Phase 5V

## Goal

Prevent the outgoing Short from continuing to play underneath the incoming
page during a vertical swipe, including fast swipes and gestures that are
cancelled before the pager settles.

## Implementation

- `ShortsPlayerPool.pauseForPageTransition()` immediately clears
  `playWhenReady` on every pooled player when a pager scroll begins.
- The method clears lifecycle-resume bookkeeping without changing the user's
  explicit pause preferences.
- When scrolling ends, `ShortsScreen` re-applies the pool window to the
  pager's settled page. Only that page is allowed to play.
- A cancelled swipe reactivates the original settled page; a completed swipe
  activates the destination page.
- Existing audio-focus handling, noisy-route handling, bounded player pool,
  saved playback position, and silent automatic resume remain in place.
- No Continue / Start Over prompt is introduced.

## Validation

Source-level checks verify transition pause wiring, settled-page reactivation,
user pause preservation, lifecycle bookkeeping isolation, and preservation of
the bounded player pool. Android compilation and physical-device testing are
still required.
