# Zero-Duration Library Visibility

## Behavior
- User-facing library streams exclude videos whose stored duration is zero or negative.
- The rule applies to category lists, all-library lists, recently added, continue watching, folders, favorites, watch later, collection contents, playback-history video lists, and the library count.
- Rows are not deleted. They remain indexed internally so MediaStore metadata can be retried on later scans.
- The scanner uses a dedicated unfiltered snapshot; this prevents hidden zero-duration rows from being mistaken for deleted files during pruning.
- Zero-duration rows bypass the scanner's fingerprint short-circuit so duration extraction is retried on later scans. Once a positive duration is available, the item automatically appears in the appropriate library views.

## Verification
- SQLite behavior checks passed for category lists, all-library lists, count, collection contents, and playback-history video lists.
- Source integration assertions passed for the scanner's unfiltered snapshot and zero-duration retry path.
- Android Gradle compilation and device testing have not been run in this environment.
