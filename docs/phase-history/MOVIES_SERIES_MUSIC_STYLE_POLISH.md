# Movies and Series Music-Style Library Polish

## UI changes

- Movie grid cards now use the same compact landscape 16:9 artwork-first structure as Music Video cards.
- Movie titles and quiet year/duration metadata sit directly below the artwork; the separate framed title panel has been removed.
- Resume progress is shown as a slim accent line over the bottom of the artwork.
- Series overview cards now use the same landscape artwork, compact title/metadata, and restrained progress treatment.
- Series overview cards occupy normal grid cells instead of spanning the full library width, while expanded season and episode details retain full-width presentation.
- Existing fixed library toolbar, filters, and search remain outside the independently scrolling media grid.

## Verification

- Source-level structural checks passed for landscape aspect ratios, card hierarchy, series grid placement, and persistent controls.
- Android Gradle compilation and device rendering have not been run in this environment; this archive should be validated through the project's Android CI workflow before release.
