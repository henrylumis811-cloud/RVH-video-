# Phase 5T — Shorts Session Continuity (Corrected)

## Changes
- Persists the active Short URI and its playback timestamp locally.
- Saves the active timestamp approximately once per second while Shorts is open.
- Saves again on Activity pause and Shorts screen disposal, before the player pool is paused or released.
- Automatically restores the last watched Short and its saved timestamp when Shorts is reopened.
- Restores directly into playback without displaying a Continue / Start Over prompt or any other resume-choice dialog.
- A direct launch of a specific Short from Home takes precedence over the previous Shorts session.
- If the saved Short is no longer available in the active feed, Shorts opens at the first available item.
- Keeps continuity data on-device; no database migration or network access is introduced.

## Explicit UX constraint
The Continue / Start Over prompt was previously rejected and is removed. Do not reintroduce a resume-choice prompt. Session continuity is automatic and silent.

## Behaviour and boundaries
- Resume position is approximate; periodic persistence means a sudden process kill can lose up to roughly one second of viewing progress.
- When the viewer swipes to another Short, that item becomes the new automatic restoration destination.
- Existing feed ordering, exclusions, playback pool size, and main-library ordering are unchanged.

## Validation
- Source checks cover absence of the resume dialog and its labels, automatic saved-URI restoration, direct Home launch precedence, timestamp persistence, and timestamp seeking.
- ZIP integrity is checked after packaging.
- Android compilation and physical-device testing remain outstanding because the source archive has no Gradle wrapper launcher/JAR and the working environment has no system Gradle executable.
