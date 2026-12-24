---
id: T3-REPORT-FILE-PUBLISH
title: ReportFiles writes one PDF report to a temporary file, reopens and verifies it, and moves it into place in one step
status: merged
depends_on: [T3-REPORT-FILE-VERIFY]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/ReportFiles.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/exporting/ReportFilesTest.kt
  - specs/tasks/T3-REPORT-FILE-PUBLISH.md
plan_ref: plans/report-export-core.md
requirements:
  - R1. WHEN write gets a report path, ReportFiles shall write and close a temporary file beside it, force, reopen and verify it, move it into place atomically, verify it again, and return its SHA-256 and size.
  - R2. IF the writer fails, or the bytes do not start with %PDF-, THEN ReportFiles shall leave the earlier file at that path unchanged and remove its temporary file.
  - R3. WHEN write starts, ReportFiles shall remove the temporary files that an interrupted write of the same report left, and no other file.
  - R4. IF such a temporary file cannot be removed, THEN write shall fail and leave the earlier file unchanged.
forbid:
  - A receipt or any other database write
  - A change to a frozen path or to PdfArtifactPaths
  - InputStream.readNBytes and readAllBytes in product code: they need API 33, and the app supports API 26
non_goals:
  - "HTML files: a later card adds them"
  - "The removal of report files whose receipt is gone"
acceptance:
  - "A1 [R1] ReportFilesTest - the written report is the only file and has the SHA-256 and size of its bytes, and each rejected path of FILE-VERIFY A2 gets no file (dod)."
  - "A2 [R2] ReportFilesTest - a writer that fails after one byte and an HTML text each throw, and the earlier file is the only file, with its old bytes (dod)."
  - "A3 [R3] ReportFilesTest - a stale temporary file of the report goes, and the file and the temporary file of another quality stay (dod)."
  - "A4 [R4] ReportFilesTest - a folder with a file in it under the name of a stale temporary file stops the write, and the earlier file keeps its bytes (dod)."
  - "A5 RED first - the test commit holds a stub that creates the folder and writes straight to the target. The DoD exits 1, and the tests of A1 to A4 fail on their assertions; Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.exporting.ReportFilesTest"
dod_exit: 0
dod_assert: ReportFilesTest passes on a real temporary directory. With the stub the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the path guard goes (A1); the %PDF- check goes (A2); the stale temporary files stay (A3); every temporary file of the folder goes (A3); a failed removal of a stale file is ignored (A4)
doc_sync: None after merge.
---

# T3-REPORT-FILE-PUBLISH

## Deliverable
The write half of the report files: a report file is either complete and verified or not there.

## Why
A receipt may name only a file that was closed, reopened and compared. `StreamFileStager` does that for the temporary file. The move and the second check have no code yet.

## Design notes
- `write` uses the path guard and `holds` of T3-REPORT-FILE-VERIFY.
- The caller has no receipt for the path, so an earlier file there is what an interrupted attempt left, and it is replaced.
- On Linux and Android each folder up to the root is forced after the move, as `ImportMediaStaging` does. Windows cannot open a folder as a channel, so a test run on Windows does not reach that line.
- The type check is the first five bytes. It proves the format of the file, not a valid PDF; the renderer tests own that.

## Order
- Needs T3-REPORT-FILE-VERIFY, which creates both files. T3-REPORT-RECEIPT-PUBLISH needs this card.

## Size estimate
A prototype changes 70 lines: `ReportFiles.kt` 32 and `ReportFilesTest.kt` 38. It was not compiled or run in this form.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of ReportFilesTest passes.
