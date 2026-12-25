---
id: T3-REPORT-EXPORT-CORE
title: ReportExports makes one verified PDF file of a finalized inspection and names what came of it
status: todo
depends_on: [T3-REPORT-FINALIZED-READ, T3-REPORT-RECEIPT-REPEAT, T3-REPORT-PDF-WRITE, T3-REPORT-CONTENT-ENGLISH, T3-REPORT-PHOTO-SCOPE-WORDS]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/ReportExports.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/ReportExportsTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/CommandSurfaceTest.kt
  - specs/tasks/T3-REPORT-EXPORT-CORE.md
plan_ref: plans/report-export-core.md
sweep: "On dc7a1815, git grep under android/core/src/main and android/app/src/main finds no caller of FinalizedReports or ReportPublisher outside of their own files, and none of PdfReportWriter. So nothing joins the parts yet, and no code is replaced."
requirements:
  - R1. WHEN exportPdf gets the id of a finalized inspection, ReportExports shall read it once, project it once for the audience, and give that one ReportContent to the PDF writer and to the publisher.
  - R2. The projection shall leave out the private photos and shall carry the import source of an imported inspection.
  - R3. exportPdf shall return Made for a file that this call wrote, AlreadyThere for the stored file of the same report, TakenByEarlier for ReceiptTaken, NotFinalized for a draft, a deleted or an unknown inspection, and Unavailable for a new report whose receipt the closed write gate refused.
  - R4. IF the result is AlreadyThere, TakenByEarlier or NotFinalized, THEN exportPdf shall not call the PDF writer.
  - R5. Only Made and AlreadyThere shall hold a VerifiedReportArtifact. No public member of a type that ReportExports reaches shall have a file, path or database type.
forbid:
  - A change to ReportPublisher.kt, FinalizedReports.kt, ReportContentProjector.kt or a frozen path
  - A second projection, a File, a path, a hash or a Boolean in place of the artifact, or a text that says a report was sent or backed up
  - A network call or a cloud account
non_goals:
  - "Results for damaged rows, a missing photo and a full disk: T3-REPORT-EXPORT-FAILURES. Until then these are exceptions. A write that the PDF writer hides is not seen before that card, so T3-REPORT-EXPORT-WIRING does not merge before it"
  - "The Android side: T3-REPORT-EXPORT-WIRING"
  - "The HTML export, and private photos after a confirmation: later card 6 of the plan"
acceptance:
  - "A1 [R1][R2][R3][R4] ReportExportsTest, an export makes one verified file for each audience and quality, and the same export again gives the stored one - on real SQLite and files, with one shown and one private photo, a draft, an unknown id, a later supplement and a retired assembly. The artifact has the fingerprint of the content that the writer got (dod)."
  - "A2 [R2] ReportExportsTest, an imported inspection prints as an import (dod)."
  - "A3 [R5] CommandSurfaceTest walks from ReportExports to VerifiedReportArtifact and finds no banned type (dod)."
  - "A4 The other tests of the packages application and report.exporting pass without a change (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and a ReportExports.kt with all types, whose exportPdf always returns NotFinalized. Both tests of ReportExportsTest fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --rerun --tests "nz.myinspection.core.application.*" --tests "nz.myinspection.core.report.exporting.*"
dod_exit: 0
dod_assert: ReportExportsTest, CommandSurfaceTest and every other test of the two packages pass in a run that Gradle did not skip. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - the import source is dropped (A2); a new report is called an earlier one (A1); a stored report is called new (A1); the projection takes the private photos (A1); the projection is always for the tenant (A1); the writer gets another quality (A1); the receipt gets another quality (A1); the photo comes from another folder (A1); TakenByEarlier and Unavailable are exchanged, two mutants (A1); the publisher gets a projection of its own (A1); a draft is called Unavailable (A1); the result names a file (A3)
doc_sync: In the closing commit, the row T3-REPORT-EXPORT-CORE of docs/TASK-BOARD.md names the PDF export of a finalized inspection as its scope.
---

# T3-REPORT-EXPORT-CORE

## Deliverable
`ApplicationAssembly.reportExports(reportRoot, mediaRoot, pdf)` in `:core` gives a `ReportExports` with one function, `exportPdf(inspectionId, audience, quality)`. No product code calls it yet.

## Why
The reader, the projection, the PDF writer and the publisher are merged, and nothing joins them. The screens must not do that: they get no file, no path and no database.

## Decisions
- **This text replaces the first form of the card.** `plans/report-export-core.md` shows where each old requirement went.
- **The writer comes from outside.** `ReportPdfWriter` and `ReportExports` are public `fun interface`s, because `PdfDocument` is Android code. It gets the content, the quality, a function that opens a photo by its id, and the output.
- **Made or AlreadyThere.** The publisher calls its writer only for a new file. So a call of the writer means Made. `ReportExport`, the result of the publisher, stays as it is.
- **A closed write gate** still gives AlreadyThere for a stored report. The file of a new report stays without a receipt, and the next export of the same content replaces it.
- **TakenByEarlier** also stands for a stored file that changed or is gone. A supplement or a new text of the disclaimer changes the fingerprint and gives it too. A change of the printed form alone (times, words, labels) keeps the fingerprint, so AlreadyThere gives the file with the old look. The publisher does not tell these cases apart. The way out needs a new query (plan, Open for the owner, 2).
- **Two roots.** The receipt holds a path below the report root, and the photo row holds one below the media root. Only the assembly function sees them, and `:app` calls it once.
- `exportPdf` blocks, for a minute or more with many photos. The caller runs it off the main thread.

## Not proven
No PDF is made. The writer of the tests prints what it got. T3-REPORT-EXPORT-WIRING makes the first real one.
A process that ends between the file and its receipt leaves a whole PDF without one. If the content changes before the next export, that file stays, and no code deletes it. No record leads to it.

## Order
First of three: then T3-REPORT-EXPORT-FAILURES, then T3-REPORT-EXPORT-WIRING. The cards for the look of the report are merged. They changed `ReportComposer.kt` and its neighbours, and no file of this card.

## Drafting evidence
Runs on 177b5b49, whose code is that of c947137c. RED and the mutants ran without Gradle.
- RED, the stub of A5: both tests of ReportExportsTest failed on an assertion, and CommandSurfaceTest passed.
- GREEN, the `dod_command` with Gradle on 2026-12-25: exit code 0, 136 tests in 38 classes passed. Merged cards have added tests since.
- Mutants: 13 of 13 failed the named test, and the unchanged control passed.

## Size estimate
A prototype changes 114 lines by `git diff --numstat`, added/deleted: `ReportExports.kt` 49/0, `ReportExportsTest.kt` 58/0, `CommandSurfaceTest.kt` 5/2.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two packages passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportExportsTest`: `an export makes one verified file for each audience and quality, and the same export again gives the stored one` | Pass. M2 to M12, M14 and M15 fail it. |
| A2 | `ReportExportsTest`: `an imported inspection prints as an import` | Pass. M1 fails it, and M2, M4 and M8 too. |
| A3 | `CommandSurfaceTest`: `the assembly and command surface names no database, driver, transacter, query, file or path` | Pass. M13 fails it: `ReportExportOutcome$Made.getFile: java.io.File`. |
| A4 | The `dod_command` on the implementation ca38f3508 | Exit 0, 146 tests in 40 classes, 0 failed, 0 skipped. No other test file changed. |
| A5 | The `dod_command` on the test commit 57b126ea1, whose `exportPdf` always returns `NotFinalized` | Exit 1, 146 tests, 2 failed: both tests of `ReportExportsTest`, each on an assertion. |

The message of both failures in the RED run: `java.lang.AssertionError: Expected value to be of type <ReportExportOutcome$Made>, actual <class ReportExportOutcome$NotFinalized>` (package names left out).

Added to the test of the prototype: after the write gate closed, a stored report still gives `AlreadyThere` without a call of the writer (Decisions, "A closed write gate").
The deleted inspection of R3 has its test in `FinalizedReportsTest`: the reader gives null for it, as for a draft and an unknown id.

Mutants of `ReportExports.kt` on ca38f3508, all in one Gradle run, each in a copy of its own. The unchanged copy passed its 4 tests. Each mutant fails the named test:
- The projection: M1 drops the import source, M4 takes the private photos, M5 is always for the tenant, M11 gives the publisher a projection of its own.
- The result: M2 calls a new report an earlier one, M3 calls a stored report new, M9 and M10 exchange `TakenByEarlier` and `Unavailable`, M12 calls a draft `Unavailable`, M13 names a file.
- The arguments: M6 gives the writer another quality, M7 gives the receipt another quality, M8 takes the photo from the report root.
- Beyond the `hygiene` list: M14 refuses each export when the gate is closed, M15 calls the PDF writer before the publisher decides.

Size by `git diff --numstat`, the card file not counted: 116 lines, main file 49 and test files 67.
