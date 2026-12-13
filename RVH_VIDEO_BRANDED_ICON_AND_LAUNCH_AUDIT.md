# RVH Video Branded Icon and Launch Audit

## Correction
The previous Phase 5Y archive still contained the old full-wordmark icon.
It has now been replaced using the exact standalone emblem supplied by the
user in this conversation.

## Updated surfaces
- Main launcher icon resource (`@mipmap/ic_launcher`)
- Round launcher icon resource (`@mipmap/ic_launcher_round`)
- Adaptive launcher foreground artwork
- Compose dedication/launch screen artwork (`R.drawable.rvh_app_icon`)
- Android 12+ system splash icon and background

## Brand treatment
- The emblem remains free of RVH VIDEO lettering.
- The app name remains a separate launcher label: RVH Video.
- Deep charcoal (#03070C) is retained as the launch and adaptive background.
- Adaptive foreground artwork is padded to keep the emblem within the
  Android adaptive icon safe region.

## Validation
See `BRANDED_ICON_LAUNCH_VALIDATION.txt`.

## Full-emblem launch refinement
- Replaced the previous generic play-mark artwork with the exact RVH emblem supplied by the user.
- Full 1536x1536 artwork is used on the Compose branded launch screen.
- The Compose emblem is displayed at 268dp without additional clipping.
- Android adaptive foreground uses a safely inset copy so the complete design survives launcher masks.
- Android 12+ system splash points to the full artwork rather than the inset adaptive foreground.
- Product name remains outside the icon artwork.
