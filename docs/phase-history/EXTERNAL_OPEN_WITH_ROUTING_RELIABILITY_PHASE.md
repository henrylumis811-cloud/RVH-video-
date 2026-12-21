# External Open With Routing Reliability

## Scope

Hardened the existing RVH Video `ACTION_VIEW` flow rather than introducing a second routing system.

## Changes

- Set `MainActivity` to `singleTop` so a second external open can be delivered through `onNewIntent` when RVH Video is already at the top of its task.
- Kept the incoming video URI path and added a conservative extension fallback when a provider supplies no MIME type (or only `application/octet-stream`). Explicit non-video MIME types are not overridden.
- Retain a persistable read grant only when the incoming provider explicitly supplied both read and persistable grant flags. Providers that grant temporary access continue to work without a forced persistence attempt.
- Allow an explicit external video open to bypass the broad media-library permission gate. The URI's own Android grant is sufficient to resolve/play that one item; the normal gate still protects library browsing/scanning.
- Preserve the existing classification precedence: an indexed item's manual category override wins; an unindexed item is classified from its own metadata and remains transient (no Room insertion).
- Preserve the exact incoming URI for Shorts, Music Videos, and Movies. External movie playback now displays the incoming file's real display name instead of the generic fallback title.

## Verification

- Android manifest parsed as XML.
- Source assertions checked for the new activity mode, explicit external-open permission bypass, URI/MIME fallback, grant handling, override-first resolver, and external movie title.
- ZIP integrity checked after packaging.
- Android Gradle compilation and device-level Open with tests were not run in this environment.
