---
id: T3-REPORT-RECEIPT-REPEAT
title: ReportPublisher returns the stored report for an exact repeat, and keeps one report for each audience and quality
status: todo
depends_on: [T3-REPORT-RECEIPT-PUBLISH]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/ReportPublisher.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/exporting/ReportPublisherTest.kt
  - specs/tasks/T3-REPORT-RECEIPT-REPEAT.md
plan_ref: plans/report-export-core.md
requirements:
  - R1. WHEN the receipt of the inspection, audience and quality names the path of this content and its file has the stored SHA-256 and size, publish shall return the artifact and not call the writer.
  - R2. IF that receipt names another path, or its file changed or is gone, THEN publish shall return ReceiptTaken and write nothing.
  - R3. WHEN the inspection has only receipts of other audiences or qualities, publish shall publish the report beside them.
forbid:
  - A deletion or a replacement of a file that a receipt names
  - A change to ReportInterchange.sq, MediaArchive.sq or another frozen path
  - A weaker check of the path: a receipt that names the target path still stops the write
non_goals:
  - "A new export after a supplement at the same audience and quality: it gives ReceiptTaken until a query can update a receipt (owner question in the plan)"
  - "The HTML receipt with the quality NONE (a later card)"
acceptance:
  - "A1 [R1][R3] ReportPublisherTest - a second call returns the same path, hash and size without a call of the writer; another quality and another audience each publish, and the three receipts name three files with their own bytes. A failed export at another quality and a refused gate leave the earlier report verifiable (dod)."
  - "A2 [R2] ReportPublisherTest - a changed file, a lost file, and a receipt that names another path while the file is intact each give ReceiptTaken without a call of the writer (dod)."
  - "A3 [R1][R2] ReportPublisherTest - the four tests of T3-REPORT-RECEIPT-PUBLISH pass (dod). By R1 one assertion changes: in `a second publisher waits until the first one has stored its receipt` the second call gives an artifact with the hash of the first file, in place of ReceiptTaken. Without the lock that test still fails. The other three tests are unchanged (reviewer-verified against the diff)."
  - "A4 RED first - with the new tests on the base of this card the DoD exits 1, and the test of A1 and the changed assertion of A3 fail, because the second call gives ReceiptTaken. The test of A2 passes on the base and guards the change. Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.exporting.ReportPublisherTest"
dod_exit: 0
dod_assert: ReportPublisherTest passes on real SQLite in memory and a real temporary directory. With the new tests on the base the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the lookup ignores the audience (A1); the lookup ignores the quality (A1); the file is not compared (A2); the path of the receipt is not compared (A2); the lock is removed (A3)
doc_sync: None after merge.
---

# T3-REPORT-RECEIPT-REPEAT

## Deliverable
A repeat of an export costs no second PDF, and landlord and tenant reports of each quality stand side by side.

## Why
T3-REPORT-RECEIPT-PUBLISH refuses each report of an inspection that has a receipt. That is safe, and too strict for use.

## Design notes
- The fingerprint is part of the path, so an equal path means an equal content.
- `ReportFiles.holds` compares the file with the hash and the size of the receipt.
- After a supplement the content differs, so the same audience and quality give `ReceiptTaken`. Another quality still works.

- T3-REPORT-RECEIPT-PUBLISH added a fourth test, for the lock (ecb5e965). It publishes the same content twice, so R1 changes its last assertion. The hash of the first file keeps it as strict: without the lock the second call does not return the first file.

## Order
- Needs T3-REPORT-RECEIPT-PUBLISH, which creates both files. The rewritten T3-REPORT-EXPORT-CORE needs this card.

## Size estimate
A prototype changes 50 lines: `ReportPublisher.kt` 20 and `ReportPublisherTest.kt` 30. It was not compiled or run in this form.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of ReportPublisherTest passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportPublisherTest`: `an exact repeat gives the stored report without a write, and each audience and quality has its own` | Pass. Mutants M1, M2 and M8 fail it. |
| A2 | `ReportPublisherTest`: `a changed file, a lost file and a receipt that names another path each stop a repeat before a write` | Pass. Mutants M3, M4 and M9 fail it. |
| A3 | The four tests of T3-REPORT-RECEIPT-PUBLISH | Pass. The diff changes one assertion, the last one of `a second publisher waits until the first one has stored its receipt`. Mutant M5 fails that test. The helper `publish` has two new parameters with the old values as defaults. |
| A4 | The `dod_command` on the test commit 2cc71638, which has the code of the base | Exit 1, 6 tests, 2 failed: the test of A1 and the changed assertion of A3. The test of A2 passes there. |

Both failures of the RED run have this message (`java.lang.AssertionError`):
`Expected value to be of type <...VerifiedReportArtifact ...>, actual <class ...ReportExport$ReceiptTaken ...>.`

Mutants, in one Gradle run beside an unchanged copy that passed its 6 tests. Each one fails at least one test:
- M1 the lookup ignores the audience; M2 the lookup ignores the quality; M8 a repeat is refused.
- M3 the file is not compared; M4 the path of the receipt is not compared; M9 the write goes on after a receipt that does not fit.
- M5 the lock goes.
- M6 the lookup ignores the inspection; M7 the check of the path in other receipts goes. The unchanged test `a receipt of the inspection and a receipt that names the path each stop a report before its file is replaced` fails for both.

Size by `git diff --numstat`, the card file not counted: 63 lines, `ReportPublisher.kt` 21 and `ReportPublisherTest.kt` 42.
