# RVH Video icon safe-area correction

- Added `drawable-nodpi/rvh_splash_icon.png`, retaining the complete RVH artwork at 68% scale on the existing deep-charcoal canvas.
- Android 12+ `windowSplashScreenAnimatedIcon` now uses the safe-area asset so the system splash icon mask cannot cut off the R/H lettering.
- The Compose dedication screen uses the same safe-area asset for consistent framing.
- Existing adaptive launcher foreground remains separately padded and unchanged; adaptive icon mask handling remains intact.
- Existing app name, colors, and launch-screen layout remain unchanged.

Validation: resource references and ZIP integrity checked. Android compilation and visual confirmation on device remain pending.
