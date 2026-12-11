---
id: T3-IMPORT-COMMIT-LIVE-CHECK
title: A live recheck refuses a commit plan whose property, tenancy, template, suppression, room plan, draft state or source digest changed
status: todo
depends_on: [T3-IMPORT-COMMIT-PLAN]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/importing/commit/ImportLiveCheck.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportCommitFixtures.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportLiveCheckTest.kt
  - specs/tasks/T3-IMPORT-COMMIT-LIVE-CHECK.md
plan_ref: plans/report-import-commit.md
requirements:
  - R1. WHEN recheckImportContext runs inside a caller's transaction, it shall only read the database and shall return null if every live fact still matches the commit plan.
  - R2. IF the property is inactive or the tenancy is inactive or on another property, THEN recheckImportContext shall return PROPERTY_INACTIVE or TENANCY_MISMATCH.
  - R3. IF the plan's template is no longer the single active Routine v2 or its content hash differs, or the property's suppression set or the planned room instances differ, THEN recheckImportContext shall return TEMPLATE_NOT_CURRENT, SUPPRESSION_CHANGED or ROOM_PLAN_CHANGED.
  - R4. IF the property has a DRAFT, or an import receipt already holds the plan's source SHA-256, THEN recheckImportContext shall return ACTIVE_DRAFT or SOURCE_ALREADY_IMPORTED.
forbid:
  - Any write to the database; any change to a .sq or .sqm file (frozen)
  - Any change to InspectionRepository or RoomInstancePlanning
non_goals:
  - The transaction that calls the recheck (T3-IMPORT-COMMIT-DRAFT-TX) and the end-to-end duplicate commit (T3-IMPORT-COMMIT-COMMITTER)
acceptance:
  - "A1 [R1] ImportLiveCheckTest on real SQLite (ImportCommitFixture: a Routine v2 template matching pBinding, a property, its tenancy) - an unchanged context returns null (dod)."
  - "A2 [R2, R3] A soft-deleted property returns PROPERTY_INACTIVE; a soft-deleted tenancy returns TENANCY_MISMATCH; a soft-deleted template, and a plan whose binding content hash differs from the stored one, each return TEMPLATE_NOT_CURRENT (dod). Old A4, clause - imported items use the current template."
  - "A3 [R3] A newly suppressed item returns SUPPRESSION_CHANGED; a room plan with an added room returns ROOM_PLAN_CHANGED (dod). Old A4, clause - current room-instance identities."
  - "A4 [R4] An existing DRAFT on the property returns ACTIVE_DRAFT; an import receipt of another inspection with the same source SHA-256 returns SOURCE_ALREADY_IMPORTED (dod). Supports old A3, clause - source SHA idempotency (the check itself)."
  - "A5 ImportCommitFixture, the shared fixture of the commit tests (real SQLite, the template, property and tenancy, and a plan builder, with the source digest and the binding hash as parameters, over a READY review with Bench rated FAIR and one TENANT_BELONGINGS photo, plus the photo bytes and an imageBytes source for staging), is used by this test and by the later commit cards."
  - "A6 RED first - on base the DoD exits 1 because no test matches ImportLiveCheckTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportLiveCheckTest"
dod_exit: 0
dod_assert: ImportLiveCheckTest passes on real SQLite - an unchanged context passes, and each changed live fact (property, tenancy, template, template hash, suppression, room plan, active draft, existing source receipt) returns its own code. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 140
hygiene: R4 mutants, each must fail a named test - drop the source receipt lookup (A4 SOURCE_ALREADY_IMPORTED row); drop the room plan comparison (A3); compare only the template id, not its content hash (A2 hash row); drop the active draft check (A4 ACTIVE_DRAFT row)
doc_sync: TASK-BOARD row
---

# T3-IMPORT-COMMIT-LIVE-CHECK

## Deliverable
New internal `recheckImportContext(db, plan)` and `ImportLiveRejection` in `core/report/importing/commit/ImportLiveCheck.kt`.
New shared test fixture `ImportCommitFixture` and test class `ImportLiveCheckTest`.

## Why
One of ten cards split from `T3-REPORT-IMPORT-COMMIT` on 2026-12-09 (plan `plans/report-import-commit.md`).
The planner context is a snapshot. ADR-0007 says commit rechecks property, tenancy, template, room configuration and
active-draft state; the schema card leaves source idempotency to COMMIT.

## Design notes
- Same shape as `recheckDraft` in `core/application/DraftRecheck.kt`: read only, caller's transaction, null on pass.
- The current template is the one `TemplateStore.currentRoutineVersionId` would return (single active ROUTINE v2); its
  `content_hash` must equal `plan.templateContentHash`.
- Suppression: the active `property_item_override` rows with `suppressed = 1`, as `InspectionRepository` reads them.
- Room plan: `planRoomInstances(propertyId, templateVersionId, suppressed)` mapped to `ImportRoomInstance` must equal
  `plan.rooms`, in order.
- Source: `selectImportReceiptBySource(plan.sourceSha256)`. A DRAFT: `selectDraftByProperty`.
- The fixture builds the template with `CaptureTestFixtures` rows (KITCHEN, GENERAL; KIT-BENCH-01, KIT-WALL-01,
  GEN-SUMMARY-01; statuses GOOD and FAIR) and passes its id and content hash in `pBinding`. The template_version row
  needs a 64-character lowercase hex content hash, because the planner blocks any other binding hash
  (`DbTestFixtures.insertTemplateVersion` writes `hash-<id>`, so the fixture inserts the row itself).
- Where no query exists for a test change (soft-delete a property, tenancy or template), the test uses raw SQL on the driver. A differing hash is a plan built with another binding hash.
- New comments and messages are in English.

## Size estimate
Measured revised sketch (scratch folder `sketch/r3`, `wc -l`): `ImportLiveCheck.kt` 26 lines;
`ImportCommitFixtures.kt` 47 lines with the 64-hex template row and the imageBytes source; `ImportLiveCheckTest.kt` 37
lines with the raw soft deletes and the hash row. Total 110; budget 140. The card text is registered on base before
the run; its PR summary and evidence sections do not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportLiveCheckTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.
