# Series Safe Identity Matching

## Purpose
Surface conservative name relationships between already separate series groups without automatically merging shows.

## Behavior
- Compare normalized local series titles after existing Unicode, accent, punctuation, and case normalization.
- Flag a one-character spelling difference as `POSSIBLE_TYPO` only when both normalized titles are at least six characters long.
- Flag identical title stems with different explicit years as `POSSIBLE_REMAKE`, keeping the releases distinct.
- Show up to two advisory candidate labels beneath each affected series header.
- Clearly label all candidates `REVIEW ONLY`; grouping, playback, and user overrides are not changed.
- Do not use online metadata, rename files, delete copies, or change playback history.

## Verification
- Compiled the actual `SeriesIntelligence.kt` source with minimal model stubs using `kotlinc`.
- Runtime checks passed for a one-character typo, distinct year-labelled remake candidates, unrelated titles, and accent/punctuation normalization.
- Source integration checks passed for the UI advisory labels and unchanged group construction.
- Full Android/Compose build not run; the supplied archive has no Gradle wrapper script/JAR and no system Gradle is available in this environment.
