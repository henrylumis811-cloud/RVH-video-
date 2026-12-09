# Phase 5R — Shorts Feed Intelligence

## Changes
- Kept intelligent ordering scoped to the Shorts session; the underlying library, Movies, and Music ordering are not modified.
- Added defensive URI de-duplication so duplicate repository rows cannot create duplicate pager entries.
- Strengthened the local watch-history cooldown while allowing its penalty to fade over time.
- Added short-term folder rotation to reduce consecutive clips from the same source.
- Added light portrait/landscape alternation and duration-bucket variety when the available library permits it.
- Kept recency as a small influence rather than making the feed chronological.
- All ranking uses on-device library metadata and playback history; no viewing data is transmitted.

## Validation
- Source assertions cover URI de-duplication, watch-history cooldown, folder rotation, orientation variety, duration variety, recency weighting, and unchanged library ordering.
- ZIP integrity is checked after packaging.
- Android compilation and physical-device testing remain outstanding because the project archive has no Gradle wrapper launcher/JAR and the working environment has no system Gradle executable.
