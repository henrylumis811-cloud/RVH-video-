# Series Duplicate-Copy Recovery Ladder

## What changed

Series identity corrections now retain the complete ordered set of conservative file signatures for each corrected physical URI, rather than retaining only the first signature.

During a later MediaStore rescan, recovery evaluates that URI's saved signatures against the current library:

- A signature that matches multiple current files is treated as ambiguous and skipped.
- A weaker signature may recover one exact physical copy when it uniquely identifies that copy (for example, a path-bound signature after otherwise identical copies have diverged into separate folders).
- If different saved signatures uniquely point to different current files, the historical record is rejected rather than guessed.
- If several signatures identify the same current file, the strongest matching signature is selected deterministically.
- Multiple historical claims for one current file still recover only when their exact user-confirmed titles agree.
- Existing current-URI corrections continue to take precedence.

When recovery succeeds, the selected copy receives its current signature ladder. Only historical records that independently resolved to the same current URI with the same title are retired; a separate duplicate copy's correction is not deleted merely because it shares a broad signature.

## Compatibility and safety

Existing installations remain compatible. Historical records created before this change still use their previously stored single signature; new and subsequently edited corrections store the full ladder. Reset removes the new per-URI signature ladder alongside the existing correction records.

No media files are renamed, moved, deleted, or modified. Playback history is untouched. Copies that remain indistinguishable across every saved signature remain unresolved and require an explicit correction.

## Verification

- Pure Kotlin recovery-policy runtime assertions pass, including duplicate candidates, unique path-specific recovery, ambiguous-only rejection, and conflicting-target rejection.
- Source integration checks and ZIP integrity are run for this milestone.
- Full Android/Compose build is not claimed; this source package does not include a usable Gradle wrapper JAR and no system Gradle is available in the environment.
