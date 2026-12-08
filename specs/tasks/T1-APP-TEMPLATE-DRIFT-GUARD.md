---
id: T1-APP-TEMPLATE-DRIFT-GUARD
title: The template bootstrap refuses a packaged asset whose bytes differ from the installed version and rolls back every row of that run
status: todo
depends_on: [T1-APP-TEMPLATE-BOOTSTRAP]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/TemplateBootstrap.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/TemplateDriftGuardTest.kt
  - specs/tasks/T1-APP-TEMPLATE-DRIFT-GUARD.md
plan_ref: specs/android-module-boundaries.md
requirements:
  - R1. WHEN the database already holds an active row of the same type and version as a packaged template, the bootstrap shall compare the stored content_hash with the SHA-256 of the asset bytes.
  - R2. IF a stored content_hash differs from the asset hash, THEN the bootstrap shall return Unavailable naming the asset with problem HASH_MISMATCH, and every template_version, template_room_def and check_item_def row inserted in that run shall be rolled back.
  - R3. WHEN the stored content_hash equals the asset hash, the bootstrap shall return Ready with the stored version id.
forbid:
  - Any change under core/template, core/db or to any .sq or .sqm file
  - Overwriting, deleting or soft-deleting an installed template_version row
non_goals:
  - Asset reading and the first install (T1-APP-PACKAGED-ASSET-READ, T1-APP-TEMPLATE-BOOTSTRAP)
  - Migrating an installed template to new bytes under the same version, which needs a new version number
acceptance:
  - "A1 [R2] TemplateDriftGuardTest pre-inserts a ROUTINE version 2 row whose content_hash differs from the asset and no version 1 row; the bootstrap returns Unavailable(routine-v2.json, HASH_MISMATCH), and the row counts of template_version, template_room_def and check_item_def equal the counts before the call, so the version 1 rows inserted earlier in that run are gone (dod)."
  - "A2 [R1][R3] After a first install, a second run with the same bytes returns Ready with the stored version 2 id, and a run whose routine-v2.json bytes differ by one whitespace byte (same type and version) returns Unavailable(routine-v2.json, HASH_MISMATCH) and leaves the stored content_hash unchanged (dod)."
  - "A3 RED first - on base the DoD exits 1 because no test matches TemplateDriftGuardTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.TemplateDriftGuardTest"
dod_exit: 0
dod_assert: TemplateDriftGuardTest passes - a stored version whose content_hash differs from the asset yields HASH_MISMATCH with every row of that run rolled back, equal bytes yield Ready with the stored id, and changed bytes under an installed version leave the stored row unchanged. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 90
hygiene: R4 mutants, each must fail a named test - skip the content_hash comparison (A1, A2); persist v1 and v2 in separate transactions (A1); compare against the hash of the other Routine asset (A2)
doc_sync: TASK-BOARD row
---

# T1-APP-TEMPLATE-DRIFT-GUARD

## Deliverable
The content_hash comparison in the bootstrap of T1-APP-TEMPLATE-BOOTSTRAP, and `TemplateDriftGuardTest`.

## Why
Ninth of eleven cards split from `T1-APP-BOUNDARY-ASSEMBLY` on 2026-12-09 (see `T1-APP-TEMPLATE-ASSETS`).
`LoadedTemplate.contentHash` exists to detect "same version number, different content". An installed database that
meets changed asset bytes must report the drift, never install over it. Codex round 1 of the split asked for a
fixture in which a row is written before the failure, so that a split transaction is visible.

## Design notes
- `T1-APP-TEMPLATE-BOOTSTRAP` must merge first; this card edits its file.
- New comments and messages are in English.

## Size estimate
Main: the comparison and the HASH_MISMATCH failure, about 10 changed lines. Tests: 2 tests at about 15 lines plus
about 20 lines of setup, about 50. Attempt evidence (RED and three mutants) about 10. Total about 70; budget 90. The
card text is registered on base before the run, so only its evidence edits count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.TemplateDriftGuardTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.
