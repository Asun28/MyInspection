---
id: T3-REPORT-RECEIPT-PUBLISH
title: ReportPublisher stores the receipt of a verified PDF report and returns the typed VerifiedReportArtifact
status: todo
depends_on: [T3-REPORT-FILE-PUBLISH]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/ReportPublisher.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/exporting/ReportPublisherTest.kt
  - specs/tasks/T3-REPORT-RECEIPT-PUBLISH.md
plan_ref: plans/report-export-core.md
requirements:
  - R1. WHEN no PDF receipt stands in the way, publish shall write and verify the PDF, then store its receipt, then return a VerifiedReportArtifact with the values of that file.
  - R2. IF a PDF receipt belongs to the inspection, or an existing PDF receipt names the target path, THEN publish shall return ReceiptTaken before it calls the writer or replaces a file.
  - R3. IF the writer fails or the gate refuses admission, THEN publish shall store no receipt.
  - R4. Kotlin code outside :core shall have no way to construct a VerifiedReportArtifact or to read its path.
forbid:
  - A receipt before the file is verified
  - A deletion or a replacement of a file that a receipt names
  - A change to ReportInterchange.sq, MediaArchive.sq or another frozen path
  - A statement that a report was delivered or backed up
non_goals:
  - "A second receipt of the same inspection, and an exact repeat (T3-REPORT-RECEIPT-REPEAT): until then each gives ReceiptTaken"
  - "An update of a stored receipt: ReportInterchange.sq has no such query, and the file is frozen (owner question in the plan)"
  - "The HTML receipt with the quality NONE (a later card)"
  - "A gate that closes after it admitted the receipt: gatedWrite holds no lock during the insert, as for each other command"
acceptance:
  - "A1 [R1] ReportPublisherTest - on real SQLite and real files the receipt holds audience, quality, PDF, size and clock time, its path holds the fingerprint, and the artifact equals the receipt (dod)."
  - "A2 [R2] ReportPublisherTest - another content of the inspection, and a report whose path the receipt of another inspection names, each give ReceiptTaken without a call of the writer, and the file keeps its bytes (dod)."
  - "A3 [R3] ReportPublisherTest - a failed writer and a retired assembly each leave no receipt (dod)."
  - "A4 [R4] The constructor and relPath of VerifiedReportArtifact are internal, and publish holds one lock for the process (reviewer-verified against the diff)."
  - "A5 RED first - the test commit holds a stub that writes nothing and returns Unavailable. The DoD exits 1, and all three tests fail on their assertions; Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.exporting.ReportPublisherTest"
dod_exit: 0
dod_assert: ReportPublisherTest passes on real SQLite in memory and a real temporary directory. With the stub the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the fingerprint is not in the file name (A1); the receipt holds another size (A1); the check of the inspection goes (A2); the check of the path goes (A2); the receipt is stored outside the gate (A3)
doc_sync: None after merge.
---

# T3-REPORT-RECEIPT-PUBLISH

## Deliverable
`ReportPublisher.publish(content, quality, write)`, the results `ReportExport`, and `VerifiedReportArtifact`, the only value that a share or open step may accept.

## Why
The table allows one receipt for each inspection, audience, format and quality. It holds no fingerprint and does not check the path. The publisher therefore puts the fingerprint of the content into the file name, and looks at the path of every PDF receipt before it writes.

## Design notes
- The file name is `<inspection id>-<fingerprint>-<audience>-<quality>.pdf` under `reports/<property id>/`. `PdfArtifactPaths.reportRelPath` builds it, and the existing path check accepts it.
- `selectAllReportExportReceipts` exists and returns the PDF receipts of all inspections.
- `publish` holds one lock for the process, so two publishers cannot write one path at the same time.
- `MediaArchiveLedger.recordReportExport` can store a PDF receipt with any path. It has no caller and checks no file, so the publisher does not use it.
- A crash between the move and the receipt leaves a file without a receipt. The next call writes the file again.

## Order
- Needs T3-REPORT-FILE-PUBLISH. T3-REPORT-RECEIPT-REPEAT extends the class before T3-REPORT-EXPORT-CORE calls it.

## Size estimate
A prototype changes 106 lines: `ReportPublisher.kt` 44 and `ReportPublisherTest.kt` 62. It was not compiled or run in this form.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of ReportPublisherTest passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportPublisherTest`: `a report gets one receipt and an artifact that agree with its file` | Pass. Mutants M1 and M2 fail it. |
| A2 | `ReportPublisherTest`: `a receipt of the inspection and a receipt that names the path each stop a report before its file is replaced` | Pass. Mutants M3 and M4 fail it. |
| A3 | `ReportPublisherTest`: `a failed write and a closed gate store no receipt` | Pass. Mutants M5, M8 and M9 fail it. |
| A4 | The diff: the constructor and `relPath` of `VerifiedReportArtifact` are `internal`, and `publish` runs in `synchronized(LOCK)` with one `LOCK` in the companion object. `ReportPublisherTest`: `a second publisher waits until the first one has stored its receipt` | Pass. Mutants M6 and M7 fail the test. No test covers the `internal` modifiers. |
| A5 | The `dod_command` on the test commit a7ec2674, which holds the stub | Exit 1, 4 tests, 4 failed, each on an assertion; the messages are below. |

The test of the lock is a fourth test. The card asks for three, and all four fail against the stub.

Messages of the RED run (`java.lang.AssertionError` each):
- A1, A2 and the lock: `Expected value to be of type <...VerifiedReportArtifact ...>, actual <class ...ReportExport$Unavailable ...>.`
- A3: `Expected an exception of class java.lang.AssertionError to be thrown, but was completed successfully with the result: <Unavailable>.`

Mutants, in one Gradle run beside an unchanged copy that passed its 4 tests. Each one fails exactly one test:
- M1 the fingerprint is not in the file name; M2 the receipt holds another size.
- M3 the check of the inspection goes; M4 the check of the path goes. Both fail because the writer is called.
- M5 the receipt is stored outside the gate; M8 a closed gate still gives the artifact; M9 a failed write still gets a receipt.
- M6 the lock goes; M7 each publisher has a lock of its own.

Size by `git diff --numstat`, the card file not counted: 120 lines, `ReportPublisher.kt` 44 and `ReportPublisherTest.kt` 76.
