# External Open With — Media-Type Routing

## Behavior

- `ACTION_VIEW` videos are first matched against the existing RVH library by URI.
- Existing library classification is authoritative; `userOverrideCategory` takes precedence over `heuristicCategory`.
- Files not present in the library are inspected with `MediaMetadataRetriever`. Width/height are corrected for 90°/270° rotation before the existing `VideoClassifier` is applied.
- `SHORT` opens in the Shorts feed at the incoming URI. The external item is transiently included in the active feed so it can play even when it has not been scanned.
- `MUSIC_VIDEO` opens in the full-screen Music Video player and is transiently included in its playback queue.
- `MOVIE` opens in the full-screen Movie player.
- External media is not inserted into Room, moved, copied, or automatically reclassified. Existing library records are not modified by the resolver.
- Unreadable metadata follows the existing classifier's conservative `MOVIE` fallback.

## Regression checks

`ExternalOpenWithRoutingTest.kt` is a standalone Kotlin harness, matching the repository's existing root-level harness convention. Run it with:

```bash
kotlinc \
  app/src/main/java/com/rvh/video/data/model/VideoCategory.kt \
  app/src/main/java/com/rvh/video/data/classification/VideoClassifier.kt \
  app/src/main/java/com/rvh/video/data/classification/ExternalVideoCategoryPolicy.kt \
  ExternalOpenWithRoutingTest.kt \
  -include-runtime -d external-open-with-routing-tests.jar
java -jar external-open-with-routing-tests.jar
```

The checks cover manual override precedence, stored classification precedence, vertical Shorts, Music Video folder/duration signals, long Movie classification, and unreadable-metadata fallback.

## Verification limitation

The pure Kotlin routing regression harness passes. A full Android Gradle build and file-manager/device smoke test have not been run in this environment because this project archive does not include `gradlew` or `gradle-wrapper.jar`, and no system Gradle installation is available. The next verification gate remains the repository's GitHub Actions Android build followed by testing ACTION_VIEW with representative Short, Music Video, and Movie files on-device.
