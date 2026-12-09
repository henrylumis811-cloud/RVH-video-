# RVH Video — Phase 4: Manual Audio Equalizer

## Delivered

- Added a Custom equalizer profile alongside Flat, Bass Boost, Vocal, Rock, Classical and Cinema.
- Added five user-adjustable frequency bands (60 Hz, 230 Hz, 910 Hz, 3.6 kHz and 14 kHz).
- Each band ranges from -12 dB to +12 dB in 1 dB steps.
- Added a one-tap reset to a flat custom curve.
- Custom band values and enabled state are persisted in the existing `rvh_audio_preferences` store.
- Routed custom values through the trusted Media3 session command to the service-owned Android `Equalizer` effect.
- Maps the five UI control points across the actual number of hardware equalizer bands exposed by the device.
- Retains all six named presets and applies the selected custom curve again when a new audio session is attached.
- Available from the existing equalizer sheet in Movies and Music Video.

## Compatibility

Android audio effects are device/vendor dependent. The equalizer remains best-effort: unsupported effects or rejected band updates are caught so playback continues. The five displayed frequencies are control points for an interpolated curve, not a promise that every device exposes those exact hardware centre frequencies.

## Verification

- Source-level integration checks cover UI, client command, trusted service dispatch, persistence and service-owned effect application.
- ZIP integrity checked after packaging.
- Android Gradle compilation and device listening tests were not run because the source archive does not include `gradlew` or `gradle-wrapper.jar`, and no Gradle executable is installed in this environment.
