---
id: T1-APP-TEMPLATE-BOOTSTRAP
title: The assembly installs the packaged routine templates once, keeps v1 readable, and returns a blocked catalog when an asset is missing or wrong
status: todo
depends_on: [T1-APP-ASSEMBLY-ROOT, T1-APP-PACKAGED-ASSET-READ]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/TemplateBootstrap.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/TemplateBootstrapTest.kt
  - specs/tasks/T1-APP-TEMPLATE-BOOTSTRAP.md
plan_ref: specs/android-module-boundaries.md
requirements:
  - R1. WHEN the bootstrap runs and the database holds no active row of a packaged template, the bootstrap shall persist that template through TemplateStore, with all rows of one run in one transaction.
  - R2. WHEN the database already holds an active row of the same type and version, the bootstrap shall insert no second row.
  - R3. IF the packaged asset reader reports a failure, THEN the bootstrap shall return Unavailable naming the asset and the problem, shall return no template version id, and shall commit no template row in that run, whether or not templates are already installed.
  - R4. WHEN the bootstrap returns Ready, the catalog shall carry the Routine v2 id from TemplateStore.currentRoutineVersionId and the loaded phrase library, and Routine v1 shall stay readable through TemplateStore.read.
  - R5. WHILE the assembly is retired, the bootstrap shall return Unavailable with problem MAINTENANCE and write nothing.
forbid:
  - Any change under core/template, core/phrase, core/capture or core/db, or to any .sq or .sqm file
  - Choosing the Routine version by the highest installed number, or falling back to v1 when v2 is unavailable (data/templates/README.md)
  - Persisting phrases into phrase_entry
non_goals:
  - The content_hash comparison for an installed (type, version) and its rollback proof (T1-APP-TEMPLATE-DRIFT-GUARD)
  - The start-inspection screen and navigation (T2-CAPTURE-UI); the AssetManager adapter (T1-APP-COMPOSITION-ANDROID)
  - Ingoing, Exit and Annual templates (T6-TEMPLATES-REST)
acceptance:
  - "A1 [R1][R4] TemplateBootstrapTest on an empty in-memory database with the real classpath bytes returns Ready; its id equals currentRoutineVersionId(); TemplateStore.read returns 83 items for v1 and 92 for v2; the phrase library holds 66 phrases; and InspectionRepository.createInspection of type ROUTINE with the Ready id succeeds for a fixture property (dod)."
  - "A2 [R2][R4] A second run on the same database, after a ROUTINE version 3 row is inserted directly, returns the id of version 2 again and adds no template_version, template_room_def or check_item_def row (dod)."
  - "A3 [R3] A source without routine-v2.json returns Unavailable(routine-v2.json, MISSING) on an empty database, leaves no template_version row and keeps currentRoutineVersionId() null; on a database where both Routine versions are installed, a source without phrases-v1.json still returns Unavailable with no version id (dod). Old A3, clause - a missing or wrong-version asset blocks the use cases that need it."
  - "A4 [R5] After retire(), the bootstrap returns Unavailable(MAINTENANCE) and writes no row (dod)."
  - "A5 RED first - on base the DoD exits 1 because no test matches TemplateBootstrapTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.TemplateBootstrapTest"
dod_exit: 0
dod_assert: TemplateBootstrapTest passes - an empty database gets Routine v1 and v2 once with v2 current and v1 readable, a higher installed Routine version does not replace v2, a reader failure yields Unavailable with no version id on an empty and on an installed database, and a retired assembly yields MAINTENANCE. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail a named test - return the highest installed ROUTINE version in place of currentRoutineVersionId (A2); persist again when a row exists (A2); return the installed v2 id when the reader fails on an installed database (A3); ignore the gate result (A4). The separate-transactions mutant is killed in T1-APP-TEMPLATE-DRIFT-GUARD A1.
doc_sync: TASK-BOARD row
---

# T1-APP-TEMPLATE-BOOTSTRAP

## Deliverable
In `nz.myinspection.core.application`: `TemplateCatalog` (Ready(routineV2Id, phrases), Unavailable(asset,
problem)), an internal bootstrap, and `fun ApplicationAssembly.templates(source: TemplateAssetSource): TemplateCatalog`.
All template rows of one run go into one transaction under the assembly gate.

## Why
Eighth of eleven cards split from `T1-APP-BOUNDARY-ASSEMBLY` on 2026-12-09 (see `T1-APP-TEMPLATE-ASSETS`). Old R3:
on first open or after a restore the app installs templates and phrases by the existing version policy - Routine v2
for new inspections, v1 for history (`docs/inspection-app-requirements.md`, `data/templates/README.md`).
`TemplateStore.currentRoutineVersionId` already says bootstrap belongs to application assembly.

## Design notes
- "Blocks the use case" here means the catalog is Unavailable and holds no version id. No start-inspection command
  is added. `InspectionRepository.createInspection` does not check the catalog, so later callers (T2-CAPTURE-UI)
  must start an inspection only with the id of a Ready catalog; A3 shows the catalog stays Unavailable on an
  installed database too.
- T1-APP-TEMPLATE-DRIFT-GUARD adds the content_hash comparison for an installed (type, version) in this file.
- New comments and messages are in English.

## Size estimate
Main sketch (bootstrap.kt, with the reading that T1-APP-PACKAGED-ASSET-READ owns and the hash comparison removed):
about 45 lines. Tests: 4 tests (A1 about 25, A2 about 16, A3 about 14, A4 about 10) plus about 20 lines of setup,
about 85. Attempt evidence (RED and four mutants) about 10. Total about 140; budget 150. The card text is registered
on base before the run, so only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.TemplateBootstrapTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.
