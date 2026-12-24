---
id: T3-REPORT-FINALIZED-READ
title: FinalizedReports reads one finalized inspection as report input and refuses rows that do not give its data hash
status: todo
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

## Attempt evidence
"DoD" is the `dod_command` of this card. All tests are in `FinalizedReportsTest`.

| Item | Proof | Result |
|---|---|---|
| A1 | T1 `a finalized inspection is read in one transaction and projects with its stored data hash and no import source` | Pass. Mutants M7, M8 and M10 fail it. |
| A2 | T2 `supplements come in chain order, and an imported inspection carries the values of its receipt`; T1 for the null import source | Pass. Mutants M5, M6 and M9 fail T2. |
| A3 | T3 `a draft, a deleted row and an unknown id give null` | Pass. Mutants M3 and M4 fail it. |
| A4 | T4 `rows or supplements changed behind the finalize are refused` | Pass. Mutants M1 and M2 fail it. |
| A5 | DoD on the test commit 79cb44c7, which holds the stub | Exit 1: 4 tests, 3 failed (T1, T2, T4), each on an assertion. T3 passes, because the stub returns null. The messages are below. |

T1 also records the transaction of each query of the read, because R1 asks for one transaction and no acceptance item checks it.

Messages of the RED run:
```text
T1 java.lang.AssertionError: actual value is null expected object to not be null
T2 java.lang.AssertionError: actual value is null expected object to not be null
T4 java.lang.AssertionError: Expected an exception of class java.lang.IllegalStateException to be thrown, but was completed successfully with the result: <null>.
```

The DoD on ddabd50f exits 0: 4 tests, 0 failed, 0 skipped.

Mutants of ddabd50f, one Gradle run, beside an unchanged copy that passed 4 of 4 tests. M1 to M6 are the `hygiene` list.

| Mutant | Failing test | Message |
|---|---|---|
| M1 the data hash check goes | T4 | `Expected an exception of class java.lang.IllegalStateException to be thrown, but was completed successfully` |
| M2 the chain check goes | T4 | the same message as M1 |
| M3 a deleted inspection is read | T3 | `actual value is not null` |
| M4 a draft is read | T3 | `the rows of <id> do not give its data_hash` |
| M5 the supplements come in reverse order | T2 | the supplements differ from S1 `first`, S2 `second` |
| M6 the manifest and mapping hashes are swapped | T2 | the receipt values differ |
| M7 the read opens no transaction | T1 | `actual value is null` |
| M8 the glossary is the one of another inspection type | T1 | `report glossary must exactly cover the ROUTINE status domain` |
| M9 the import source is always null | T2 | `actual value is null` |
| M10 the first room is missing | T1 | `report items do not match canonical snapshot` |
