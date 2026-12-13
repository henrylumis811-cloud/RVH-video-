# Movie and Music Player Controls — UX Integration

## What changed

- Connected the shared `ReimaginedPlayerControls` surface to both Movie and Music player screens.
- Controls appear when playback starts, return on a screen tap, and auto-hide after the existing inactivity interval.
- Added a visible, draggable seek bar with elapsed and total time, a primary play/pause button, and 10-second backward/forward actions.
- Kept the gesture overlay as a shortcut layer for swipe seeking, brightness, volume, double-tap play/pause, and long-press commands.
- Removed the redundant top-left telemetry HUD from both screens; the player control surface now owns title, playback time, progress, and speed context.
- Applied the Movie marquee accent to Movie controls and the atmospheric violet accent to Music controls.

## Movie controls

- Back follows the existing two-stage orientation/back-navigation behavior.
- Visible actions: play/pause, seek backward/forward, seek bar, speed, lock/unlock, rotation, resize, PiP, audio/subtitle tracks, and equalizer.
- Existing subtitle studio, sleep timer, equalizer sheet, track selection, and long-press command popup remain available.

## Music controls

- Back minimizes to the existing background playback experience.
- Visible actions: previous, play/pause, next, seek backward/forward, seek bar, speed, lock/unlock, rotation, resize, PiP, tracks, queue mode, and equalizer.
- Previous/next and queue mode are promoted out of the long-press-only command popup.
- Existing sleep timer, subtitle studio, equalizer sheet, track selection, and queue behavior remain intact.

## Verification limits

- Source-level integration checks are run for both screens and the shared control component.
- A full Android compile and device interaction test are still required. This archive does not include `gradlew` or `gradle-wrapper.jar`, and no system Gradle executable is available in this environment.
