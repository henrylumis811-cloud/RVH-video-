# Series Episode Discovery Phase

## Scope

Make the next playable episode identifiable from collapsed series and season rows, so users can decide what to play without opening every season or scanning episode cards.

## Changes

- The series-level Play/Resume/Replay action now identifies the exact season, episode number, and parsed episode title.
- The season-level Play Next/Resume action now includes the episode title as well as its number.
- Split-file parts remain identifiable in the season action.
- Long labels are constrained to one line and ellipsized so narrow screens do not force the season and series rows to expand horizontally.
- Playback target selection, queue construction, ordering, completion detection, and history storage are unchanged.

## Verification

- Focused source checks confirm both navigation actions include the selected episode identity and remain single-line/ellipsized.
- Existing series intelligence source is unchanged; playback algorithms and database schema are unchanged.
- ZIP integrity checked after packaging.
- Full Android/Compose build not run because the archive does not contain the Gradle wrapper script/JAR and no system Gradle installation is available in this environment.
