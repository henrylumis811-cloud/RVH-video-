# Shorts Resource Intelligence — Phase 5Y

## Device-aware player allocation
- Detects Android's low-RAM device classification through ActivityManager.
- Low-RAM devices allocate only the visible Short player.
- Other devices retain the existing current + immediate-neighbor window.
- Neighbor players remain unprepared until they become the active page.

## Runtime memory pressure
- Registers ComponentCallbacks2 while Shorts is on screen.
- On low-memory / running-low / UI-hidden trim signals, releases speculative
  neighbor players and retains the current page's player.
- Removes the callback when Shorts leaves composition.
- The next settled-page update reconstructs the normal device-appropriate pool.

## Preservation
- Existing audio focus, pause intent, silent session resume, buffering recovery,
  playback error recovery and swipe transition handling remain in place.
- No Continue / Start Over prompt is introduced.

## Validation
Source-level checks are included in PHASE_5Y_VALIDATION_NOTES.md.
Android compilation and physical-device memory-pressure testing remain required.
