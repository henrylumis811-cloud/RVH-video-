# Series and Season Experience

## Scope

This phase improves the automatically grouped Movies library without introducing a remote metadata dependency or changing the media database schema.

## Changes

- Series groups now expose ordered season groups derived from the detected episode season numbers.
- The Movies screen renders a distinct expandable season row for each detected season.
- The first available season opens by default; other seasons remain collapsed until selected.
- Expanded season episodes are displayed as full-width episode rows.
- Series-level Play/Resume and episode selection continue to use the existing series queue callback and resume timestamp.
- Standalone videos remain in the separate MOVIES section.
- Season headers show episode count and, when applicable, the number of episodes with a saved in-progress position.

## Detection boundary

Series detection remains conservative and filename-based. It only groups files carrying one of the explicit episode markers documented in `SeriesIntelligence.kt`. This phase does not add online metadata matching, watched-state inference, or arbitrary filename guessing.

## Validation

- Source-level structure and targeted behaviour checks performed.
- ZIP archive integrity checked.
- Android compilation was not run in this environment because the supplied archive does not contain `gradlew`/`gradle-wrapper.jar` and no system Gradle installation is available. Run the repository's normal CI build before treating this phase as build-verified.
