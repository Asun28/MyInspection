---
id: T3-REPORT-FILE-VERIFY
title: ReportFiles tells whether a stored report file has exactly the bytes of its digest, and refuses a path that is no report path
status: todo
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

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportFilesTest`: `a report file holds its digest until one byte changes, the length changes or the file goes` | Pass. Mutants M1 to M3 and M6 to M8 fail it. |
| A2 | `ReportFilesTest`: `a path that is no report path and a directory at a report path are refused, and nothing is written` | Pass. Mutants M4 and M5 fail it. |
| A3 | The `dod_command` on the test commit 95bb230f, which holds the stub | Exit 1, 2 tests, 2 failed, each on an assertion; the messages are below. |

Messages of the RED run:
- A1: `java.lang.AssertionError: Expected value to be true.`
- A2: `java.lang.AssertionError: photos/prop-1/insp-1/x.jpg. Expected an exception of class java.lang.IllegalArgumentException to be thrown, but was completed successfully with the result: <false>.`

The `dod_command` with the implementation (e1e537d3): exit 0, 2 tests, 0 failed, 0 skipped.

Mutants M1 to M8 ran in one Gradle run beside an unchanged copy that passed:
- A1: M1 only the size is compared; M2 a missing file holds; M3 the check for a missing file goes, and the read throws; M6 only the hash is compared; M7 another content throws; M8 another content holds.
- A2: M4 the path shape check goes; M5 the `NoFollowLeafDeletion` check goes.

Not tested: a read error propagates (a design note, not an acceptance item). `holds` catches only the `IllegalStateException` of `StreamDigests.verify`.

Changed lines without the card file: 75 (`ReportFiles.kt` 29 added, `ReportFilesTest.kt` 46 added). The budget is 120.
