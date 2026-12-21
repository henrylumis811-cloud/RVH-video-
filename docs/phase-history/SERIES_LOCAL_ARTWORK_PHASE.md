# Series Local Artwork Phase

## Scope

Add a visual identity to automatically grouped local series without inventing external metadata or requiring an internet connection.

## Changes

- Series headers now show a compact portrait crop sourced from a representative episode in that series.
- Artwork is resolved through the existing canonical `VideoThumbnailStore` pipeline, keeping extraction off the Compose UI thread and reusing the shared local thumbnail cache.
- Cache identity includes the source URI and modification timestamp so changed media does not keep stale artwork.
- The image is explicitly described as local episode artwork; it is not presented as an official show poster.
- Series identity remains filename-derived and conservative. No network lookup, remote service, or guessed show metadata was introduced.

## Verification

- Source-level integration checks and archive integrity checks are performed for this phase.
- Full Android compilation remains subject to CI because this supplied project copy has no Gradle wrapper script/JAR and no system Gradle executable is available in the working environment.
