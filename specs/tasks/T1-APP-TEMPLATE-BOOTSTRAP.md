---
id: T1-APP-TEMPLATE-BOOTSTRAP
title: The assembly installs the packaged routine templates once, keeps v1 readable, and returns a blocked catalog when an asset is missing or wrong
status: merged
depends_on: [T1-APP-ASSEMBLY-ROOT, T1-APP-PACKAGED-ASSET-READ]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/TemplateBootstrap.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/TemplateBootstrapTest.kt
  - specs/tasks/T1-APP-TEMPLATE-BOOTSTRAP.md
plan_ref: plans/app-boundary-assembly.md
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

## PR summary
### What
New template bootstrap in `:core` `nz.myinspection.core.application`: `TemplateCatalog`, `CatalogProblem` and `ApplicationAssembly.templates(source)`. The bootstrap installs the packaged Routine templates once and returns the catalog.
### Why / Intent
On first open or after a restore, the app must install the packaged templates by the version policy. Routine v2 serves new inspections and v1 stays readable for history. This is card 8 of 11 from `T1-APP-BOUNDARY-ASSEMBLY`.
### How / Behaviour
The bootstrap runs under the assembly gate. It reads every asset first; a read failure returns `Unavailable(asset, problem)` and writes nothing. Then one transaction persists each template that has no active row of its type and version. `Ready` carries the id from `TemplateStore.currentRoutineVersionId` and the phrase library. A retired assembly returns `Unavailable(null, MAINTENANCE)`.
### System impact
No caller uses the bootstrap yet. No file under `core/template`, `core/phrase`, `core/capture` or `core/db` changes. No `.sq` or `.sqm` file changes.
### Security
The bootstrap opens assets only through the whitelist reader. It writes only template rows through `TemplateStore`.
### Tests and review
`TemplateBootstrapTest` runs four tests on an in-memory database with the real classpath bytes. Hand mutants each fail a named test. R3 review is by Codex.
### Risk
Low. The files are new and nothing calls them yet. `InspectionRepository.createInspection` does not check the catalog, so later callers must use the id of a Ready catalog.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T1-APP-TEMPLATE-BOOTSTRAP.
### Docs
No document changes. The TASK-BOARD row follows at closure.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `an empty database gets routine v1 and v2 with v2 current, v1 readable and the phrase library`: Ready id equals `currentRoutineVersionId()`; ROUTINE v1 reads 83 items and v2 92; 66 phrases; `createInspection("ROUTINE", ...)` with the Ready id stores that id | pass |
| A2 | `a second run after a routine v3 row is inserted returns v2 again and adds no template row`: same v2 id; template_version, template_room_def and check_item_def counts unchanged | pass |
| A3 | `a reader failure returns unavailable with no version id on an empty and on an installed database`: empty database without routine-v2.json gives `Unavailable(routine-v2.json, MISSING)`, 0 template_version rows, `currentRoutineVersionId()` null; routine-v1 bytes as routine-v2.json give WRONG_VERSION; a 0xFF routine-v1.json gives INVALID; installed database without phrases-v1.json gives `Unavailable(phrases-v1.json, MISSING)` with row counts unchanged | pass |
| A4 | `a retired assembly returns maintenance and writes no row`: `Unavailable(null, MAINTENANCE)` with real bytes and without routine-v2.json; all three counts 0 | pass |
| A5 | RED on base fe2be663: DoD exit 1, `No tests found for given includes: [nz.myinspection.core.application.TemplateBootstrapTest](--tests filter)`. Test commit 5c314b3f with a stub that returns `Unavailable("", INVALID)`: DoD exit 1, `4 tests completed, 4 failed`, each on its assertion | pass |
| Guards | Each mutant ran alone under the DoD; the unmutated control passed. Highest ROUTINE version in place of `currentRoutineVersionId`: A2 test, `expected [<v2 id>] but found [<v3 id>]`. Persist again when a row exists: A2 test, `SQLITE_CONSTRAINT_UNIQUE`. Installed v2 id when the reader fails: A3 test, `IllegalStateException: no phrases`, because `Ready` needs a phrase library that a missing phrases-v1.json cannot give. Gate result ignored: A4 test, `found [Ready]`. Assets read before the gate: A4 test, `found Unavailable(routine-v2.json, MISSING)`. Each of the three AssetProblem mappings changed: A3 test, the expected problem differs. Survives as the card states: rows written outside one transaction; T1-APP-TEMPLATE-DRIFT-GUARD A1 kills it. Equivalent: the `checkNotNull` on `currentRoutineVersionId()`; a Loaded read always holds routine-v2.json, so the transaction persists it or finds it active | pass |
