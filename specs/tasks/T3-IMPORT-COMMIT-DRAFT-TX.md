---
id: T3-IMPORT-COMMIT-DRAFT-TX
title: One transaction writes the reviewed plan as an ordinary Routine DRAFT with its rated items, imported photo rows and import receipt
status: todo
depends_on: [T3-IMPORT-COMMIT-LIVE-CHECK]
parallelizable_with: [T3-IMPORT-COMMIT-STAGING, T3-IMPORT-COMMIT-ANDROID-ENCODER]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/importing/commit/ImportDraftWriter.kt
  - android/core/src/main/kotlin/nz/myinspection/core/capture/InspectionRepository.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportDraftWriterTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportCommitFixtures.kt
  - specs/tasks/T3-IMPORT-COMMIT-DRAFT-TX.md
plan_ref: plans/report-import-commit.md
requirements:
  - R1. WHEN ImportDraftWriter.write runs with a commit plan and preallocated ids, the writer shall, in one database transaction, recheck the live context, create a ROUTINE DRAFT with that inspection id, write one inspection_item per rated plan item, one IMPORTED photo row per plan photo and one import receipt.
  - R2. The writer shall store each photo row with the source SHA-256 as content_hash, the reviewed privacy flag, the derived photo path of its photo id and the inspection_item of its target.
  - R3. IF any step inside the transaction fails, THEN the writer shall leave no inspection, room_instance, inspection_item, photo or import receipt row of that attempt.
  - R4. IF recheckImportContext returns a code inside the transaction, THEN the writer shall throw ImportLiveRejected with that code and write nothing.
forbid:
  - Any change to a .sq or .sqm file (frozen); any file or network access
  - A change of behaviour for an existing createInspection call site (the new id parameter defaults to uuid.next(); CI runs InspectionRepositoryTest)
non_goals:
  - Photo files and the marker (T3-IMPORT-COMMIT-STAGING); editability and finalize (T3-IMPORT-COMMIT-HISTORY)
acceptance:
  - "A1 [R1, R2] ImportDraftWriterTest on real SQLite (ImportCommitFixture) - after write the inspection with the given id is type ROUTINE, status DRAFT, finalized_at NULL, on the plan property, tenancy and template, scheduled_at 1788825600000 (2026-09-08 12:00 Pacific/Auckland, UTC+12 before the 27 September daylight change); its room instances are KITCHEN 1 and GENERAL 1; it has exactly one inspection_item (KIT-BENCH-01, FAIR) and no row for the unrated targets; the photo row has the given id, that item, the path photos/<property>/<inspection>/<photo>.jpg, content_hash = the source digest, source IMPORTED and privacy_flag 1; the import receipt holds the plan source digest, byte size 4096, DOCX-EXTRACT-1, manifest digest, source date 2026-09-08 and the planner receipt JSON and hash (dod). Old A1, clause - one transaction creates a Routine DRAFT plus immutable provenance. Old A4, clauses - each photo retains its source digest, missing native items remain unrated. Supports old A4, clause - current room-instance identities."
  - "A2 [R3] A failure injected after the photo rows and before the receipt leaves the inspection id absent and zero rows in room_instance, inspection_item, photo and report_import_receipt (dod). Supports old A2, clause - a failure before commit exposes no inspection (inside the transaction)."
  - "A3 [R4] An import receipt of another inspection with the same source digest, written after the plan was built, makes write throw ImportLiveRejected(SOURCE_ALREADY_IMPORTED) with the inspection id absent (dod)."
  - "A4 RED first - on base the DoD exits 1 because no test matches ImportDraftWriterTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportDraftWriterTest"
dod_exit: 0
dod_assert: ImportDraftWriterTest passes on real SQLite - one transaction writes the Routine DRAFT, the rated item, the imported photo row with its source digest and privacy flag, and the receipt; a failure before the receipt and a live change each leave no row. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 125
hygiene: R4 mutants, each must fail a named test - move the receipt insert after the transaction block, so the injected failure no longer rolls the rows back (A2); drop the recheck inside the transaction (A3); write privacy_flag 0 for every photo (A1); write the photo row with inspection_item_id NULL (A1)
doc_sync: TASK-BOARD row
---

# T3-IMPORT-COMMIT-DRAFT-TX

## Deliverable
New internal `ImportDraftWriter`, `ImportDraftIds` and `ImportLiveRejected` in
`core/report/importing/commit/ImportDraftWriter.kt`. `InspectionRepository.createInspection` gains a last parameter
`inspectionId: String = uuid.next()`. A `count(table)` helper is added to `ImportCommitFixture`. New `ImportDraftWriterTest`.

## Why
One of ten cards split from `T3-REPORT-IMPORT-COMMIT` on 2026-12-09 (plan `plans/report-import-commit.md`).
ADR-0007: commit atomically creates one ordinary editable ROUTINE DRAFT and the immutable provenance receipt.

## Design notes
- Ordinary shape: the writer calls `createInspection` and `setItemStatus` inside its own `db.transaction`. SQLDelight
  joins nested transactions to the outer one, and a nested rollback fails the outer one (docs/LESSONS.md, 2026-12-08).
- The inspection and photo ids are preallocated, so the staged files and the rows name the same photos.
- `scheduled_at`: the report date at 12:00 Pacific/Auckland (plan section 6). Previous and baseline links resolve as
  for any new ROUTINE draft.
- Photo rows use the existing `photoQueries.insert`; its finalize guard holds for a new draft. `exif_time_ms` is NULL.
- The receipt insert is last, so its triggers decide duplicates inside the same transaction.
- The test failure seam is an internal `beforeReceipt` callback.
- New comments and messages are in English.

## Size estimate
Measured revised sketch (scratch folder `sketch/r3`, `wc -l`): `ImportDraftWriter.kt` 46 lines;
`InspectionRepository.kt` 2 added and 2 deleted; `ImportDraftWriterTest.kt` 42 lines; fixture `count` helper 3 lines.
Total 95; budget 125. The card text is registered on base before the run; its PR summary and evidence sections do not
count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportDraftWriterTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.
