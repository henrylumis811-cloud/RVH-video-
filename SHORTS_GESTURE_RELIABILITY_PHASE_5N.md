# Phase 5N — Shorts Gesture Reliability

## Changes
- Consolidated seek-track tap and drag handling into one pointer-gesture recognizer instead of stacking separate tap and drag detectors on the same surface.
- Horizontal movement beyond touch slop starts seeking; progress updates while the finger moves and the active pooled player is sought when the gesture ends.
- Vertical movement is not consumed by the seek handler, allowing the vertical pager to retain its swipe interaction.
- A tap on the seek track still seeks immediately, while the track remains accessible through its progress range and `setProgress` action.
- Seeking remains duration-guarded and clamped to the 0–1 progress range. No player instances, polling loops, or timers were added.

## Validation
- Source assertions cover the single gesture recognizer, horizontal/vertical gesture distinction, drag progress updates, tap/drag seek completion, clamping, duration checks, and accessibility semantics.
- Android compilation and physical-device gesture testing remain outstanding because this project archive does not include the Gradle wrapper launcher/JAR, and no system Gradle executable is available in the environment.
