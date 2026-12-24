---
id: T3-REPORT-FINALIZED-READ
title: FinalizedReports reads one finalized inspection as report input and refuses rows that do not give its data hash
status: merged
depends_on: [T3-REPORT-ROOMS-READ]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/FinalizedReports.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/exporting/FinalizedReportsTest.kt
  - specs/tasks/T3-REPORT-FINALIZED-READ.md
plan_ref: plans/report-export-core.md
requirements:
  - R1. WHEN read gets the id of a finalized inspection that is not deleted, FinalizedReports shall return its canonical snapshot, rooms, glossary and supplements from one transaction.
  - R2. IF the inspection is a draft, deleted or unknown, THEN read shall return null.
  - R3. IF the rows do not give the stored data_hash, or the supplement chain is broken, THEN read shall throw IllegalStateException.
  - R4. WHERE an import made the inspection, read shall return the source hash, manifest hash, mapping hash, extractor version and source date of its receipt; otherwise no import source.
forbid:
  - A write to the database
  - A change to a frozen path
non_goals:
  - "The name of the tenant and a tenancy reference: the snapshot carries null, and the report prints none"
  - "A photo time of zero or less (issue 759), and a photo of an item that was suppressed later: the projector refuses both"
  - "The export itself (T3-REPORT-EXPORT-CORE)"
acceptance:
  - "A1 [R1] FinalizedReportsTest - an inspection that FinalizeInspectionUseCase closed projects through ReportContentAdapter, and the content carries the stored data_hash (dod)."
  - "A2 [R1][R4] FinalizedReportsTest - two supplements read as S1 and S2 in chain order, and the five receipt values come back; without a receipt the import source is null (dod)."
  - "A3 [R2] FinalizedReportsTest - a draft, a deleted row and an unknown id each give null (dod)."
  - "A4 [R3] FinalizedReportsTest - an edited supplement text and an edited item status are each refused, and the same inspection reads before the item edit (dod)."
  - "A5 RED first - the test commit holds a stub that returns null. The DoD exits 1, and the tests of A1, A2 and A4 fail on their assertions; Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.exporting.FinalizedReportsTest"
dod_exit: 0
dod_assert: FinalizedReportsTest passes on real SQLite in memory, over an inspection that the finalize use case closed. With the stub the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the data hash check goes (A4); the chain check goes (A4); a deleted inspection is read (A3); a draft is read (A3); the supplements come in reverse order (A2); the manifest and mapping hashes are swapped (A2)
doc_sync: None after merge.
---

# T3-REPORT-FINALIZED-READ

## Deliverable
`FinalizedReports.read(inspectionId)`: the one way from the database to a `ReportSnapshot`.

## Why
The PDF footer prints `data_hash`. A report over rows that changed after the finalize would print a hash that its content does not have, so the reader computes the hash again and compares.

## Design notes
- `InspectionSnapshotAssembler` and `SupplementChainService.verifyChain` exist; the class repeats neither.
- A wrong hash is a defect of the stored data, not a user choice, so `read` throws and does not return a result value.

## Order
- Needs T3-REPORT-ROOMS-READ. The rewritten T3-REPORT-EXPORT-CORE calls this class.

## Size estimate
A prototype changes 114 lines: `FinalizedReports.kt` 36 and `FinalizedReportsTest.kt` 78.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of FinalizedReportsTest passes.
