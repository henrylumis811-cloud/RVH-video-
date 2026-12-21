# Standalone regression harnesses

These focused pure-Kotlin regression harnesses are kept separate from Android production code. They use the lightweight fixtures in `stubs/` and are not executed by Gradle's `testDebugUnitTest` task.

Run them locally with:

```bash
tools/regression-tests/run.sh
```

A successful Gradle unit-test task does not imply these standalone checks ran. A future CI improvement should migrate them to proper JUnit tests using production model types and wire them into the Gradle test source set.
