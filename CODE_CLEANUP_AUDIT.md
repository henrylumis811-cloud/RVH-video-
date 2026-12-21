# RVH Video Code Cleanup — Audit Record

## Baseline

This cleanup is based on `RVH-VIDEO-SHORTS-LIKE-TOGGLE-CORRECTION.zip`.
The cleanup was limited to unreferenced code, unused dependencies/imports,
resource references, and repository organization. No playback, Shorts feed,
favourite, classification, or visual behaviour was intentionally changed.

## Completed cleanup

- Removed seven unreferenced standalone Compose/UI source files, including old
  alternative player-control and dashboard components.
- Removed unreachable dashboard/composable blocks from `MoviesScreen.kt`,
  reducing it from 1,709 to approximately 700 lines while retaining the active
  focus-mode and series-artwork components.
- Removed unreferenced series identity-advisory helpers, the unused old Shorts
  feed planner, and unused playback-history/scan DAO APIs that had no callers.
- Removed the retired, unreferenced `rvh_app_icon.png` asset and the unused
  Paging Compose dependency.
- Removed the unused Navigation Compose and Compose preview dependencies; added
  the direct `lifecycle-viewmodel-compose` dependency for the existing
  `viewModel()` Compose API instead of relying on Navigation's transitive graph.
- Removed 80+ unused imports across the Kotlin source tree.
- Moved 100 historical phase notes under `docs/phase-history/` without deleting
  their contents.
- Moved six standalone regression harnesses into `tools/regression-tests/`,
  repaired two stale tests so they respect the rule that one episode alone is
  not a series, and added a repeatable local test runner.
- Updated the icon/launch audit records to describe the actual current resource
  mapping rather than the retired app-icon resource.

## Checks performed

- ZIP input archive integrity passed.
- Kotlin delimiter scan: 86 source files checked, zero delimiter errors.
- XML parsing: all eight XML files are well formed.
- Unused-import lexical scan: zero remaining candidates.
- Project-wide reference scan: no dangling references to removed symbols.
- Standalone Kotlin regression runner: all six harnesses passed.
- Resource/dependency reference scan: removed resources and dependencies have
  no active source references.

## Outstanding release gates

- A full Android Gradle compile, lint, release package, and physical-device
  regression run have not been performed in this environment. The archive has
  `gradle-wrapper.properties` but no `gradlew` script or wrapper JAR, and no
  system Gradle executable is installed here. CI must perform the authoritative
  Android build before this cleanup is accepted as release-ready.
- The standalone regression harnesses are not yet integrated into Gradle/JUnit
  or the GitHub Actions workflow; use `tools/regression-tests/run.sh` to run
  them locally.
