# RVH Video — Phase 5B: Shorts Decoder & Player Efficiency

## Scope

Reduce unnecessary video decoder and renderer preparation in the vertical Shorts feed, especially on memory-constrained phones.

## Changes

### Lazy preparation for adjacent Shorts

- Keep the bounded player window around the settled page so adjacent pages retain their player objects and media-item assignment.
- Prepare only the currently settled page. Adjacent players remain unprepared until the pager settles on them.
- When a neighbour becomes the current page, its player is prepared at that point and can begin playback normally.
- Continue releasing players outside the bounded window before allocating players for the new window.
- Preserve explicit user pause intent, repeat-one behavior, lifecycle pause/resume tracking, and the existing page-settled trigger.

## Trade-off

This reduces simultaneous decoder/renderer preparation, but a newly selected adjacent Short may need to initialize its decoder at the moment it becomes active. The change intentionally favors memory and decoder headroom over speculative off-screen decoding. It does not claim zero startup delay.

## Validation

- Source-level checks verify only the settled page calls `prepare()` and that the bounded player window, release path, repeat mode, user pause state, and lifecycle restoration remain present.
- ZIP archive integrity verified.
- Android compilation, playback regression testing, decoder-count measurement, and physical-device profiling were not run in this environment. Validate through Android CI and on representative low-memory devices before release.
