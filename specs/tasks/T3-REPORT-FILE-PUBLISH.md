---
id: T3-REPORT-FILE-PUBLISH
title: ReportFiles writes one PDF report to a temporary file, reopens and verifies it, and moves it into place in one step
status: todo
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

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportFilesTest`: `a written report is the only file and has the digest of its bytes, and a refused path gets no file` | Pass. Mutants M1 and M9 fail it. |
| A2 | `ReportFilesTest`: `a failed write and bytes that are no PDF leave the earlier file as it was` | Pass. Mutants M2, M3, M8 and M9 fail it. |
| A3 | `ReportFilesTest`: `what an interrupted write left is replaced, and the files of other reports stay` | Pass. Mutants M4, M5, M6 and M9 fail it. |
| A4 | `ReportFilesTest`: `a stale temporary entry that cannot be removed stops the write` | Pass. Mutants M4, M7 and M9 fail it. |
| A5 | The `dod_command` on the test commit d790afb5, which holds the stub | Exit 1, 6 tests, 4 failed, each on an assertion; the messages are below. |

Messages of the RED run (`java.lang.AssertionError` each; the digests are cut):
- A1: `photos/prop-1/insp-1/x.jpg. Expected an exception of class java.lang.IllegalArgumentException to be thrown, but was completed successfully with the result: <StreamDigest(...)>.`
- A2: `expected [{insp-1-tenant-medium.pdf=%PDF-a}] but found [{insp-1-tenant-medium.pdf=?}]` (the one byte that the writer gave before it failed)
- A3: the found files hold `insp-1-tenant-medium.pdf-123.tmp=part`, which the expected files do not.
- A4: `Expected an exception of class java.io.IOException to be thrown, but was completed successfully with the result: <StreamDigest(...)>.`

Mutants, in one Gradle run beside an unchanged copy that passed its 6 tests:
- M1 the path guard goes; M2 the %PDF- check goes; M3 only four bytes are compared; M4 the stale temporary files stay.
- M5 every temporary file of the folder goes; M6 the name is compared by its start and end only, so the temporary file of another report goes.
- M7 a failed removal of a stale file is ignored; M8 the temporary file of a failed write stays; M9 the folder is not created.
- Two mutants pass all tests. M10 removes the second check after the move. M11 replaces the atomic move with a plain replacing move.
- M10 and M11 need a fault between the move and the check, or a crash inside the move. The interface of the class gives a test no way to cause one.

What the tests prove, and what they do not:
- They ran on Windows only. They prove the files before and after a call: the replaced file, the kept file and the removed temporary files.
- They do not prove that the move is one step. The code asks for `ATOMIC_MOVE`, which throws where the file system cannot do it.
- No test here reached the line that forces the folders. It runs only on Linux and Android.
- Windows refuses to replace or remove a file that another process holds open, and Linux and Android allow it. No test holds a file open.
- Two writes of the same report at the same time are not covered: the second one removes the temporary file of the first one.

Changed lines without the card file: 83 (`ReportFiles.kt` 34 added, `ReportFilesTest.kt` 48 added and 1 removed). The budget is 120.
