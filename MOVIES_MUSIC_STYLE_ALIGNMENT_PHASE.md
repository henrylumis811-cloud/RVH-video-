# Movies and Series Library — Music Style Alignment

## Changes
- Reworked `MoviesScreen` to use the same fixed-header / fixed-search / independently-scrolling-content structure as `MusicScreen`.
- Toolbar, section/filter chips, and search remain visible while the media collection scrolls.
- The media grid now uses the remaining available height with `weight(1f)`.
- Replaced the generic GARAGE heading with RVH Video and a clear Movies or Series Library subtitle.
- Made Movies and Series explicit section selectors.
- Removed the permanent READY/RUNNING/FAVORITES statistics strip and the large Garage Intelligence banner from the browsing flow. Garage Intelligence remains available from a compact toolbar icon.
- Preserved sorting, focus mode, display mode, grid-column selection, filters, search binding, movie/series cards, playback actions, and the existing Garage Intelligence dialog.

## Verification
- Source-level structure checks passed: fixed controls precede the media grid; the grid is the only vertically scrolling library surface; removed banner/statistics are absent from the browsing grid.
- A local Android build was not run: this archive does not include `gradlew` or `gradle-wrapper.jar`, and no system Gradle installation is available in the execution environment. Run the repository GitHub Actions `clean assembleRelease` workflow for compiler verification.
