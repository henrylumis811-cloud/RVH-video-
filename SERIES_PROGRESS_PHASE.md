# Series Progress Visualization Phase

## Delivered
- Added a series-level completion bar derived from each episode's completed state and saved playback position.
- Added a season-level completion bar using the same calculation.
- Completed episodes contribute 100%; incomplete episodes contribute their saved position; episodes without a known duration contribute 0% rather than fabricating progress.
- Uses the greater of the media row resume position and playback-history position so an older value cannot visually move progress backwards.
- No database schema, playback queue, URI, or filename matching changes.

## Validation
- Source-level checks confirm both series and season progress indicators use the shared completion calculation.
- Verified completed-history handling, duration guards, clamped positions, and max(resume, history) logic.
- Full Android compilation remains unverified because this archive has Gradle wrapper properties but does not contain `gradlew`, `gradlew.bat`, or `gradle-wrapper.jar`.
