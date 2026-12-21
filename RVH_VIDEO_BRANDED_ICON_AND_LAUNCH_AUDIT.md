# RVH Video Branded Icon and Launch Audit

## Current source mapping

- Main and round launcher icons are declared by `@mipmap/ic_launcher` and
  `@mipmap/ic_launcher_round` in the manifest.
- Both adaptive icon resources use `@drawable/ic_launcher_foreground` and
  `@drawable/ic_launcher_background`.
- The adaptive foreground uses `rvh_launcher_foreground.png`, padded for the
  Android adaptive-icon safe region.
- The Compose dedication screen uses `rvh_splash_icon.png`.
- Android 12+ system splash uses the same `rvh_splash_icon.png` artwork and a
  deep-charcoal background.
- The product name remains a separate app/launcher label.

## Retired resource

`rvh_app_icon.png` was an unreferenced duplicate/older artwork resource and has
been removed. No active source or resource file references it.

## Validation boundary

`BRANDED_ICON_LAUNCH_VALIDATION.txt` records source-level resource checks.
Android compilation, generated APK inspection, and physical-device launcher
verification must still be completed as release checks.
