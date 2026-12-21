# RVH Video — Episode Autoplay (Phase 2B)

## Included
- Series playback now starts a sequential queue from the selected episode through the remaining recognised episodes in season/episode order.
- The series header action starts or resumes from the suggested in-progress episode, then continues through subsequent episodes.
- Selecting an individual episode from the Series & Episodes list starts a queue at that episode rather than launching it as an isolated movie.
- Uses the existing service-owned playback queue and its `STATE_ENDED` transition to advance between episodes.
- Respects the existing global Auto-Advance preference; shuffle and repeat-one are disabled for a series run so episode order remains intact.
- Reuses the existing playback-history completion recording path; no new database migration is introduced.

## Deliberate limitations
- Automatic advancement applies to the active series queue. It does not infer a future episode from completed-history records when the app is reopened; the current series view does not yet join completion history into its library model.
- A series queue contains the recognised episodes available in the current filtered Movies list. If the user applies a search/filter, only visible matching episodes are queued.
- Missing episode numbers are skipped; playback follows the recognised, sorted episodes without inventing missing files.

## Validation
- Verified that both the series header action and episode-row action build a sequential queue from the selected episode.
- Verified MainActivity sends the queue to the existing PlaybackClient with shuffle/repeat disabled and auto-advance enabled.
- Verified PlayerManager already advances on `Player.STATE_ENDED` when the global Auto-Advance setting is enabled.
- Verified the existing PlaybackHistoryViewModel records `completed = true` on `STATE_ENDED`.
- ZIP integrity checked after packaging.
- Android compilation and on-device playback testing were not run in this environment.
