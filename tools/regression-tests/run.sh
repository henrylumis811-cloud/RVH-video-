#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT"
KOTLINC_BIN="${KOTLINC:-kotlinc}"
KOTLIN_BIN="${KOTLIN:-kotlin}"
command -v "$KOTLINC_BIN" >/dev/null 2>&1 || { echo "kotlinc is required" >&2; exit 1; }
command -v "$KOTLIN_BIN" >/dev/null 2>&1 || { echo "kotlin runner is required" >&2; exit 1; }
OUT="${TMPDIR:-/tmp}/rvh-video-regression-tests"
rm -rf "$OUT"
mkdir -p "$OUT"

"$KOTLINC_BIN" \
  tools/regression-tests/stubs/com/rvh/video/data/model/Models.kt \
  app/src/main/java/com/rvh/video/ui/movies/SeriesIntelligence.kt \
  tools/regression-tests/ConflictTest.kt \
  tools/regression-tests/IdentityConflictTest.kt \
  tools/regression-tests/IdentityEvidenceTest.kt \
  tools/regression-tests/TitleConflictTest.kt \
  -d "$OUT/series.jar"
for test in ConflictTestKt IdentityConflictTestKt IdentityEvidenceTestKt TitleConflictTestKt; do
  "$KOTLIN_BIN" -classpath "$OUT/series.jar" "$test"
done

"$KOTLINC_BIN" \
  app/src/main/java/com/rvh/video/data/model/VideoCategory.kt \
  app/src/main/java/com/rvh/video/data/classification/VideoClassifier.kt \
  app/src/main/java/com/rvh/video/data/classification/ExternalVideoCategoryPolicy.kt \
  tools/regression-tests/ExternalOpenWithRoutingTest.kt \
  -include-runtime -d "$OUT/external-routing.jar"
java -jar "$OUT/external-routing.jar"

"$KOTLINC_BIN" \
  app/src/main/java/com/rvh/video/data/local/SeriesIdentityRecoveryPolicy.kt \
  tools/regression-tests/SeriesIdentityCollisionTest.kt \
  -include-runtime -d "$OUT/series-identity-policy.jar"
java -jar "$OUT/series-identity-policy.jar"

echo "All standalone RVH Video regression harnesses passed."
