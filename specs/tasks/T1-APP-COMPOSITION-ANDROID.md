---
id: T1-APP-COMPOSITION-ANDROID
title: The app composition root opens one Android database, assembles the core, and hands screens only the narrow commands and catalogs
status: merged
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

## PR summary
### What
New package `nz.myinspection.app.platform.composition` in `:app`. It adds `AssetTemplateSource`, `AppServices`, `CompositionResult` and `AppComposition`, with two JVM test files.
### Why / Intent
Screens need the save and finalize commands and the template catalog. They must not get the database, a driver, a context or a file root.
### How / Behaviour
`AppComposition.compose(context)` calls `ApplicationAssembly.assemble` once with the registered recovery tasks. Its database factory opens one `AndroidSqliteDriver` on `PhotoRuntimeStorage.DATABASE_NAME`. A Ready assembly gives `AppServices` with `roomSaver`, `finalizer` and `templates`. A Maintenance assembly gives `CompositionResult.Maintenance` with the task name, and the database stays closed. `AssetTemplateSource` opens only `templates/<name>` for a plain name and maps an absent asset to null.
### System impact
No screen, navigation or `MainActivity` change. Nothing calls `compose` yet; T2-CAPTURE-UI wires it. The registered recovery list is empty.
### Security
The asset source refuses a name with a slash, a backslash or two dots before it opens anything. `AppServices` exposes no database, driver, context, asset manager, file or path.
### Tests and review
Five JVM tests pass. Three card mutants and three guard mutants each fail a named test. R3 review is by Codex.
### Risk
Low. The code adds an unused entry point. The Ready path does not run on the JVM; T1-APP-ASSET-DEVICE-PROBE runs it on the phone.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T1-APP-COMPOSITION-ANDROID.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `AssetTemplateSourceTest`: `a plain name opens the same name under templates`, `an absent asset is null`, `a name with a slash, a backslash or two dots is refused before the opener runs` | pass |
| A2 | `AppCompositionTest`: `a pending recovery task yields Maintenance without opening the database` | pass |
| A3 | `AppCompositionTest`: `AppServices and the composition result expose no database, driver, context, asset manager, file or path` (Java reflection over methods, constructors and fields of AppServices, CompositionResult, Ready and Maintenance; it also asserts that the walk saw RoomSaver, InspectionFinalizer, TemplateCatalog and AppServices) | pass |
| A4 | `AppComposition.compose(context)` opens `AndroidSqliteDriver(MyInspectionDatabase.Schema, app, PhotoRuntimeStorage.DATABASE_NAME)`, the name that `PhotoOrphanCleanupWorker` uses (reviewer-verified) | pass |
| A5 | RED on base 96c7ce49: DoD exit 1, `No tests found for given includes: [nz.myinspection.app.platform.composition.*](--tests filter)` | pass |
| DoD | exit 0; AppCompositionTest 2 tests, AssetTemplateSourceTest 3 tests, 0 failures, 0 skipped | pass |
| Size | 128 added lines, 0 deleted, outside this card; budget 130 | pass |
| Hygiene | Scratch copy with `--continue`; each file restored and its SHA-256 matched before the next mutant. Plain-name check dropped: exit 1, A1 refusal test (`x/routine-v2.json. Expected an exception`). Database opened before the Maintenance branch: exit 1, A2 test (`the database opened during maintenance`). Public `AssetManager?` property on AppServices: exit 1, A3 test (`found [[class android.content.res.AssetManager]]`) | pass |
| Guards | Each condition of the plain-name check dropped alone fails the A1 refusal test: slash (`x/routine-v2.json`), backslash (`x\routine-v2.json`), two dots (`..routine-v2.json`). The `FileNotFoundException` catch removed fails `an absent asset is null`; widened to `Exception` it is equivalent for these tests, because no test opener throws another exception | pass |
