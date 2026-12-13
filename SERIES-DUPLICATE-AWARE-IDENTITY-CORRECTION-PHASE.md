# Series Duplicate-Aware Identity Correction

## Purpose
Ensure a controlled series identity correction applies to every physical local file represented by the grouped episode rows, not only the selected best-quality representative copy.

## Behavior
- Series grouping retains the URI set for every equivalent physical copy of a logical episode.
- Identity correction and RESET collect all retained URIs across the selected series.
- The rename dialog's affected-file count and collision exclusion use the complete physical URI set.
- Each duplicate copy receives the same per-URI library title override, so a later rescan does not split equivalent copies back into separate series groups.
- Playback still uses the existing deterministic representative copy; this change does not alter duplicate selection.
- No media files are renamed or deleted, and playback history/resume data is untouched.

## Verification
- Source checks verify all equivalent-copy URIs are retained and included in both correction and reset paths.
- Runtime checks should cover multiple duplicate copies, deterministic representative selection, and collision detection against unrelated groups.
- Full Android/Compose build remains subject to CI verification.
