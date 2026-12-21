# Series Controlled Identity Correction

## Purpose
Make manual series-name corrections safer by preventing an accidental identity collision from silently merging two independently detected shows.

## Behavior
- Rename dialog is presented as a library identity correction, not a physical file rename.
- Shows the number of selected episode files affected by the correction.
- Checks the proposed normalized alphanumeric title against other currently detected series groups.
- Blocks saving when the proposed title already belongs to another group, and identifies the conflicting series.
- Allows a distinct corrected title to be saved for the selected group's episode URIs only.
- Preserves the existing reset-to-detected-name action.
- Does not merge groups, rename/delete media files, or change playback history/resume positions.

## Verification
- Source checks confirm collision detection excludes the group currently being edited, compares normalized titles, disables save on collision, and applies the correction only to the selected URI set.
- Full Android/Compose build not run; this environment does not have a usable Gradle wrapper/system Gradle for this project.
