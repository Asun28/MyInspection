---
id: T1-APP-COMPOSITION-ANDROID
title: The app composition root opens one Android database, assembles the core, and hands screens only the narrow commands and catalogs
status: todo
depends_on: [T1-APP-COMMAND-SHARED-TX, T1-APP-COMMAND-SURFACE, T1-APP-TEMPLATE-DRIFT-GUARD]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AssetTemplateSource.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AssetTemplateSourceTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppCompositionTest.kt
  - specs/tasks/T1-APP-COMPOSITION-ANDROID.md
plan_ref: plans/app-boundary-assembly.md
requirements:
  - R1. WHEN the app composes, AppComposition shall call ApplicationAssembly.assemble once with the registered startup recovery tasks and a factory that opens one AndroidSqliteDriver on the existing app database name.
  - R2. WHEN the assembly is Ready, AppComposition shall return AppServices that hold the room save command, the finalize command and the template catalog, and no database, driver, context, asset manager, file or path.
  - R3. IF the assembly returns Maintenance, THEN AppComposition shall return a maintenance result that names the task and shall not open the database.
  - R4. The production TemplateAssetSource shall open only templates/<name> from the APK AssetManager for a plain file name and shall return null for an absent asset.
forbid:
  - A change to MainActivity, navigation or any screen (T2-CAPTURE-UI wires production navigation)
  - A second database name or a second open connection; a hard-coded absolute path
  - A test that reads repository files at run time (it would widen the input inventory of T0-APP-TEST-SOURCE-INPUTS), Robolectric, an instrumented test, a new dependency or a build.gradle.kts change
non_goals:
  - The device run against the real AssetManager (T1-APP-ASSET-DEVICE-PROBE)
  - Recovery tasks and their registration (T5-BACKUP-IO, T5-LOCAL-DATA-ERASURE add them to the list this card exposes)
acceptance:
  - "A1 [R4] AssetTemplateSourceTest, with an injected opener, shows that routine-v2.json opens templates/routine-v2.json, that a FileNotFoundException becomes null, and that a name holding a slash, a backslash or two dots is refused before the opener runs (dod)."
  - "A2 [R3] AppCompositionTest passes a PENDING recovery task and a database factory that fails the test when called; compose returns Maintenance with that task name (dod)."
  - "A3 [R2] A reflection walk over the public members of AppServices and the composition result finds no parameter, return or property type that is or extends MyInspectionDatabase, SqlDriver, Context, AssetManager, java.io.File or java.nio.file.Path (dod)."
  - "A4 [R1] The production compose path opens its driver with the database name that PhotoRuntimeStorage already uses, so photo cleanup and the business commands share one database file (reviewer-verified against the diff)."
  - "A5 RED first - on base the DoD exits 1 because no test matches nz.myinspection.app.platform.composition.*; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.composition.*"
dod_exit: 0
dod_assert: the composition JVM tests pass - the asset source opens only templates/<plain name> and maps an absent asset to null, a pending recovery task yields Maintenance without opening the database, and AppServices exposes none of the named types. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 130
hygiene: R4 mutants, each must fail a named test - drop the plain-name check; open the database before the Maintenance branch; add a public AssetManager property to AppServices
doc_sync: TASK-BOARD row
---

# T1-APP-COMPOSITION-ANDROID

## Deliverable
In `nz.myinspection.app.platform.composition`: `AssetTemplateSource` (the AssetManager adapter of
`TemplateAssetSource`), `AppServices` (roomSaver, finalizer, templates), a composition result (Ready(services) or
Maintenance(task)), and `AppComposition.compose(context, recovery)`. A port-based overload that takes the recovery
list, the database factory and the asset source carries the logic, so the JVM tests reach it without Android.

## Why
Tenth of eleven cards split from `T1-APP-BOUNDARY-ASSEMBLY` on 2026-12-09 (see `T1-APP-TEMPLATE-ASSETS`). Old R1: one
assembly entry gives the app one database, clock, id source and verified storage; screens get no database and no
file root. T2-CAPTURE-UI consumes AppServices for navigation.

## Design notes
- The app JVM test classpath has no SQLite driver, so the Ready path is not run on the JVM here. The core cards
  test that path; T1-APP-ASSET-DEVICE-PROBE runs it on the phone.
- New comments and messages are in English.

## Size estimate
Main sketch: 57 lines for both files (adapter about 15, services, result and compose about 40). Tests: 3 tests at
about 12 lines plus about 15 lines of setup, about 50. Attempt evidence (RED and three mutants) about 10. Total about
117; budget 130. The card text is registered on base before the run, so only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.composition.*"
```
- Expected exit code: 0
- Assertion: see dod_assert.
