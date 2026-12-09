# RVH Video — Phase 5C: Thumbnail & Image Cache Efficiency

## Scope

Reduce retained decoded-image memory and avoid repeatedly enumerating/sorting the durable thumbnail directory during large library scans, while preserving thumbnail resolution and visual quality.

## Changes

### Coil decoded-image memory budget

- Replaced the fixed 25% memory-class allocation with a 12% budget.
- Added an 8 MiB floor and 32 MiB ceiling so low-memory devices retain a usable cache without high-memory devices reserving excessive decoded-image memory.
- The source thumbnail dimensions and JPEG quality are unchanged.

### Durable thumbnail cache maintenance

- Reduced the durable generated-thumbnail store ceiling from 256 MiB to 128 MiB.
- Cache pruning still runs on the first generated thumbnail after process start, then every 16 newly generated thumbnails.
- Avoids a full directory listing and last-modified sort for every thumbnail generated during a large scan.
- Keeps the existing URI + DATE_MODIFIED key, in-flight de-duplication, two-worker generation limit, system thumbnail preference, representative-frame fallback, and temporary-file replacement.

## Validation

- Source checks verify the new Coil budget, cache cap, periodic pruning, unchanged thumbnail dimensions/quality, and retained generation bounds.
- ZIP integrity checked after packaging.
- Android compilation, memory profiling, scrolling/jank measurement, and physical-device image-quality checks were not run because this source environment has no Gradle wrapper JAR/executable or installed Gradle distribution. Run CI and profile on low-memory hardware before release.
