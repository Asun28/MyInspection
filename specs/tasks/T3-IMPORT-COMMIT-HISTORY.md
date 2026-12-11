---
id: T3-IMPORT-COMMIT-HISTORY
title: Tests prove the imported draft is editable, reaches history only through ordinary completeness and finalize, and changes no finalized link
status: todo
depends_on: [T3-IMPORT-COMMIT-DRAFT-TX]
parallelizable_with: [T3-IMPORT-COMMIT-STAGING, T3-IMPORT-COMMIT-RECOVERY, T3-IMPORT-COMMIT-ANDROID-ENCODER]
allow_paths:
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportDraftHistoryTest.kt
  - specs/tasks/T3-IMPORT-COMMIT-HISTORY.md
plan_ref: plans/report-import-commit.md
requirements:
  - R1. WHILE an imported inspection is DRAFT, setItemStatus shall rate and edit its items as for any other draft.
  - R2. WHEN an imported draft has unrated targets, FinalizeInspectionUseCase with DbCompletenessChecker shall return RejectedIncomplete and leave it DRAFT; after every target is rated it shall return Finalized.
  - R3. WHEN a draft is imported and then finalized, every previous_inspection_id and baseline_inspection_id of an existing finalized inspection, and the tenancy baseline_inspection_id, shall stay unchanged.
forbid:
  - Any change to production sources; a finding against them becomes a follow-up issue or an owner amendment
  - Removing or weakening an assertion of another test
non_goals:
  - Commit failure and recovery (T3-IMPORT-COMMIT-DRAFT-TX, T3-IMPORT-COMMIT-RECOVERY)
acceptance:
  - "A1 [R1, R2] ImportDraftHistoryTest on real SQLite (ImportCommitFixture, ImportDraftWriter) - the imported inspection is DRAFT with finalized_at and data_hash NULL; finalize returns RejectedIncomplete while KIT-WALL-01 and GEN-SUMMARY-01 are unrated and the row stays DRAFT; setItemStatus edits the imported KIT-BENCH-01 to GOOD with a note and rates the other two; finalize then returns Finalized (dod). Old A1, clause - a normal editable draft. Old A5, clause - only ordinary completeness and finalize paths place the record in history."
  - "A2 [R3] With a finalized INGOING that is the tenancy baseline and a finalized ROUTINE that names it as baseline, the map of finalized inspection links and the tenancy baseline are equal before the import, after the import and after the import is finalized; the imported draft names the earlier ROUTINE as previous and the INGOING as baseline (dod). Old A5, clause - no existing finalized previous_inspection_id or baseline_inspection_id changes."
  - "A3 RED first - on base the DoD exits 1 because no test matches ImportDraftHistoryTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportDraftHistoryTest"
dod_exit: 0
dod_assert: ImportDraftHistoryTest passes on real SQLite - the imported draft is editable, ordinary completeness refuses to finalize it while targets are unrated, ordinary finalize then succeeds, and no finalized previous or baseline link nor the tenancy baseline changes. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 80
hygiene: R4 mutants in a scratch copy of ImportDraftWriter, each must fail a named test - call finalizeIfDraft at the end of the write (A1); point the tenancy baseline at the imported inspection with a raw update inside the write (A2)
doc_sync: TASK-BOARD row
---

# T3-IMPORT-COMMIT-HISTORY

## Deliverable
A test-only card. `ImportDraftHistoryTest` under `core/src/test/.../report/importing/commit/`.

## Why
One of ten cards split from `T3-REPORT-IMPORT-COMMIT` on 2026-12-09 (plan `plans/report-import-commit.md`).
ADR-0007: imports follow ordinary draft, autosave, completeness, finalize and immutable-history rules, and commit never
auto-finalizes or rewrites finalized history links.

## Design notes
- Finalize through `FinalizeInspectionUseCase(db, DbCompletenessChecker(db))`, the rule that `FinalizeCommandUseCase`
  runs. The fixture template has no photo rule, so completeness depends on ratings only.
- The finalized history uses `DbTestFixtures.insertDraftInspection` and `CaptureTestFixtures.finalize`, with
  `scheduled_at` before the report date; the tenancy baseline is set with raw SQL.
- The links map holds `id -> (previous_inspection_id, baseline_inspection_id)` of every finalized inspection that
  existed before the import, plus the tenancy baseline.
- New comments and messages are in English.

## Size estimate
Measured revised sketch (scratch folder `sketch/r3`, `wc -l`): `ImportDraftHistoryTest.kt` 61 lines with the
after-finalize check. Total 61; budget 80. The card text is registered on base before the run; its PR summary and
evidence sections do not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportDraftHistoryTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.
