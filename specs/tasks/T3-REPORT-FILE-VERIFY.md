---
id: T3-REPORT-FILE-VERIFY
title: ReportFiles tells whether a stored report file has exactly the bytes of its digest, and refuses a path that is no report path
status: merged
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/ReportFiles.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/exporting/ReportFilesTest.kt
  - specs/tasks/T3-REPORT-FILE-VERIFY.md
plan_ref: plans/report-export-core.md
requirements:
  - R1. ReportFiles.holds shall return true only while the file at the path has exactly the given SHA-256 and size.
  - R2. IF PdfArtifactPaths or NoFollowLeafDeletion refuses a path, THEN ReportFiles shall throw and write nothing.
forbid:
  - A database read or write
  - A change to a frozen path or to PdfArtifactPaths
  - InputStream.readNBytes and readAllBytes in product code: they need API 33, and the app supports API 26
non_goals:
  - "The write of a report file (T3-REPORT-FILE-PUBLISH)"
  - "A test of an alias: NoFollowLeafDeletionTest covers the shared validator through delete"
acceptance:
  - "A1 [R1] ReportFilesTest - holds is true for the exact bytes, and false after one changed byte, after another length and after a deletion (dod)."
  - "A2 [R2] ReportFilesTest - a photo path, a path with a parent step, a report name without audience and quality, and a directory at the report path are each refused (dod)."
  - "A3 RED first - the test commit holds a stub that always returns false. The DoD exits 1, and both tests fail on their assertions; Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.exporting.ReportFilesTest"
dod_exit: 0
dod_assert: ReportFilesTest passes on a real temporary directory. With the stub the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - holds compares only the size (A1); holds is true for a missing file (A1); the path shape check goes (A2); the NoFollowLeafDeletion check goes (A2)
doc_sync: None after merge.
---

# T3-REPORT-FILE-VERIFY

## Deliverable
The read half of the report files: one check of a stored file against its digest, behind one guard of the path.

## Why
A receipt holds a path as text, and the table does not check it. The export compares the file with the receipt before it gives out a report again.

## Design notes
- `StreamDigests.verify` and `NoFollowLeafDeletion.isSafe` exist in `core/media`; the class uses them.
- A read error propagates. It is not the same as another content.

## Order
- Needs no other card and shares no file with one. T3-REPORT-FILE-PUBLISH extends the class.

## Size estimate
A prototype changes 72 lines: `ReportFiles.kt` 29 and `ReportFilesTest.kt` 43. It was not compiled or run in this form.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of ReportFilesTest passes.
