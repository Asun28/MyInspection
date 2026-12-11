---
id: T3-IMPORT-COMMIT-LIVE-CHECK
title: A live recheck refuses a commit plan whose property, tenancy, template, suppression, room plan, draft state or source digest changed
status: merged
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

## PR summary
### What
New internal `recheckImportContext(db, plan)` and enum `ImportLiveRejection` in `:core` package `report.importing.commit`, with `ImportLiveCheckTest` and the shared test fixture `ImportCommitFixture`.
### Why / Intent
Second of the ten cards split from `T3-REPORT-IMPORT-COMMIT` (plan `plans/report-import-commit.md`). The commit plan is a snapshot; ADR-0007 says the commit rechecks the live context before it writes.
### How / Behaviour
The recheck only reads the database, inside the caller's transaction, and returns null when every live fact matches the plan. It returns `PROPERTY_INACTIVE` for an inactive property and `TENANCY_MISMATCH` for an inactive tenancy or a tenancy on another property. It returns `TEMPLATE_NOT_CURRENT` when the plan's template is not the single active Routine v2 that `TemplateStore.currentRoutineVersionId` returns, or when its content hash differs. It returns `SUPPRESSION_CHANGED` when the property's active suppressed stable ids differ, and `ROOM_PLAN_CHANGED` when `planRoomInstances` gives other room instances or another order. It returns `ACTIVE_DRAFT` for a DRAFT on the property and `SOURCE_ALREADY_IMPORTED` for an import receipt with the plan's source SHA-256.
### System impact
One new source file and two new test files. No change to the schema, `InspectionRepository`, `RoomInstancePlanning` or any caller. Nothing calls the recheck yet; T3-IMPORT-COMMIT-DRAFT-TX does.
### Security
Read-only queries through the generated SQLDelight API. The tests assert that `total_changes()` does not move during a recheck.
### Tests and review
Eight tests on real in-memory SQLite through `ImportCommitFixture`. The four card mutants and five guard mutants each fail a named test. R3 review is by Codex.
### Risk
Low. The checks run in a fixed order, so a plan with several changed facts gets the first code: property, tenancy, template, suppression, room plan, draft, source.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T3-IMPORT-COMMIT-LIVE-CHECK.
### Docs
No document changes. The plan defers ADR-0007 and the other documents to the closure of T3-IMPORT-COMMIT-ANDROID-WIRING. The `doc_sync` TASK-BOARD row belongs to the scaffold workflow (CLAUDE.md, Delivery workflow).

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `an unchanged context passes`: the fixture plan against the fixture database gives null. Every recheck runs inside `transactionWithResult`, and `total_changes()` is the same before and after it | pass |
| A2 | `another template hash, an inactive tenancy and an inactive property are refused`: a plan with binding hash `ddd...d` gives `TEMPLATE_NOT_CURRENT`; a soft-deleted tenancy gives `TENANCY_MISMATCH`; then a soft-deleted property gives `PROPERTY_INACTIVE`. `a tenancy on another property is refused`: `TENANCY_MISMATCH`. `a soft-deleted template is not current, also beside a new Routine v2 with the same hash`: `TEMPLATE_NOT_CURRENT` both times | pass |
| A3 | `a restored item passes and a newly suppressed item is refused`: an override with `suppressed = 0` gives null; a suppressed `KIT-WALL-01` gives `SUPPRESSION_CHANGED`. `a room plan with an added room is refused`: a `BEDROOM` item def adds a room instance and gives `ROOM_PLAN_CHANGED` | pass |
| A4 | `a draft on the property is refused`: `ACTIVE_DRAFT`. `an import receipt of another inspection with the same source digest is refused`: a receipt with source `aaa...a` gives null for a plan with source `999...9` and `SOURCE_ALREADY_IMPORTED` for the fixture plan | pass |
| A5 | `ImportCommitFixture` in `ImportCommitFixtures.kt`: in-memory SQLite with the schema, a ROUTINE v2 `template_version` row with the 64-hex hash `ccc...c`, room defs KITCHEN and GENERAL, item defs KIT-BENCH-01, KIT-WALL-01 and GEN-SUMMARY-01 (GOOD, FAIR), a property and its tenancy. `plan(sourceSha256, bindingHash)` builds an `ImportCommitPlan` over a READY review with Bench rated FAIR and one TENANT_BELONGINGS photo. `photoBytes` and `imageBytes(part)` are the staging source. Every test of this card uses it | pass |
| A6 | RED on base aae998c5: DoD exit 1, `Execution failed for task ':core:test'. > No tests found for given includes: [nz.myinspection.core.report.importing.commit.ImportLiveCheckTest](--tests filter)`. Behavioural RED at 96cbfa26 (recheck stub returns null): 7 tests, 6 failed, each with `did not expect to find [<code>] but found [null]` | pass |
| DoD | Exit 0; `TEST-...ImportLiveCheckTest.xml` reports `tests="8" skipped="0" failures="0" errors="0"` | pass |
| Size | 136 added lines, 0 deleted, outside this card file: `ImportLiveCheck.kt` 31, `ImportCommitFixtures.kt` 43, `ImportLiveCheckTest.kt` 62. Budget 140 | pass |
| Hygiene | Each mutant ran alone under the DoD; the source was restored from a copy and compared with `cmp`. Drop the source receipt lookup (`takeIf { false }`): A4 test `an import receipt of another inspection with the same source digest is refused` fails. Drop the room plan comparison: A3 test `a room plan with an added room is refused` fails. Compare only the template id: A2 test `another template hash, an inactive tenancy and an inactive property are refused` fails. Drop the active draft check: A4 test `a draft on the property is refused` fails | pass |
| Guards | Drop the property check: the A2 hash/tenancy/property test fails (`TENANCY_MISMATCH` for `PROPERTY_INACTIVE`). Tenancy check loosened to `tenancy == null`: `a tenancy on another property is refused` fails. Count every override row, not only `suppressed = 1`: `a restored item passes and a newly suppressed item is refused` fails. Drop the suppression comparison: the same test fails. Compare only the template hash, not its id: `a soft-deleted template is not current, also beside a new Routine v2 with the same hash` fails | pass |
