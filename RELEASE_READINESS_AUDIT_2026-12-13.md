# RVH Video — Wider Release Readiness Audit

## Scope reviewed

This pass reviewed the active root Android project, build configuration, signed-release workflow, local signed-build helper, Shorts restoration path, and series grouping entry points.

## Confirmed

- Shorts restoration code silently returns to the saved Short and timestamp. There is no Continue / Start Over prompt in the Shorts UI source.
- Series grouping remains based on explicit season/episode markers, with grouped series and seasons represented in `SeriesIntelligence`.
- Release signing is intentionally fail-closed: the release variant refuses to package without the owner's permanent RVH signing credentials.
- GitHub Actions has separate pull-request debug-build and signed-release paths.

## Corrected in this pass

- The local signed-build helper now extracts the APK certificate digest from the current `apksigner` output (`V2 Signer: certificate SHA-256 digest`) while remaining compatible with the older `Signer #1` wording.
- Removed the nested `rvh_nav/` duplicate project snapshot from the deliverable. The active root project is authoritative; the nested copy had diverged in several source files and had no references from the root project.

## Build gate / remaining work

- This environment has no system Gradle and the project archive does not include `gradlew` or `gradle-wrapper.jar`; therefore no Android build is claimed here.
- The root archive contains standalone Kotlin `main()` test harnesses, but there is no `app/src/test` or `app/src/androidTest` source set. The current Gradle `testDebugUnitTest` task therefore does not automatically execute those root-level harnesses. Some legacy harnesses also use constructor shapes that no longer match the current `LocalVideoEntity`; they must be reconciled before they can be treated as a reliable test suite.
- Before calling the next build release-ready, run the GitHub Actions debug build and release build with the approved signing secrets, then install and smoke-test the exact APK on-device.

## Next broad review targets

1. Movies and Series navigation, grouping, filtering, and episode launch behavior.
2. Playback consistency across Movies, Music, and Shorts, including background/session lifecycle.
3. Library scanning, permission behavior, thumbnail/cache pressure, and large-library responsiveness.
4. Settings, support links, app identity/launch screen, and final UI polish.

The intent is to close existing gaps and prepare a build, not to keep adding speculative feature phases.
