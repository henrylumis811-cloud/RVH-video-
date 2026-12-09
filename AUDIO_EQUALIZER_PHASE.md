# RVH Video — Audio Equalizer Phase

## Included

- A service-owned Android audio effect attached to the active Media3 audio session.
- Six selectable listening curves: Flat, Bass Boost, Vocal, Rock, Classical and Cinema.
- Enable/disable control and persistence of the selected preset and enabled state.
- Equalizer access from the existing player command surface in both Movies and Music.
- The audio effect is released with the player and recreated for a replacement audio session.

## Compatibility notes

Android audio-effect implementations are supplied by device manufacturers. Some devices may not expose a working equalizer or may reject runtime band updates. RVH catches those effect failures so they do not interrupt playback. The presets are approximate tonal curves, not calibrated studio profiles; the audible result depends on the device, output route and headphones/speakers.

## Verification

The source archive was structurally inspected and the modified Kotlin files passed delimiter-balance checks. An Android Gradle build was not run because this environment has no installed Gradle distribution and the archive does not contain `gradlew` or `gradle-wrapper.jar`.
