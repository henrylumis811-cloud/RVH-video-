# Series Watch State Phase

## Delivered
- Movies now observes the complete local playback-history stream alongside the movie library.
- Series and season headers show completed and in-progress episode counts from recorded playback history.
- Individual episode rows distinguish watched, in-progress, previously played, and not-watched states.
- Series Play/Resume targets the earliest episode not marked completed; if every detected episode is completed, the action becomes Replay.
- Resume position falls back to the playback-history position when the local video row has no saved resume position.
- Existing filename-based series grouping, season grouping, and queue callback remain in place.

## Limits
- Completion depends on playback history being recorded by the existing playback-history observer.
- The current model identifies episodes from explicit filename markers; it does not fetch external metadata or infer arbitrary episode names.
- A next-episode target is therefore the earliest detected episode not marked completed, not an externally verified release order.
- Android compilation still needs CI verification because this source archive does not include the Gradle wrapper JAR and no system Gradle installation is available in this environment.
