---
id: T1-VERIFIED-REPORT-STAGING
title: Core makes a copy of a verified report for another app, under a random name in a folder of its own, and deletes such copies after a day
status: todo
depends_on: []
parallelizable_with: [T3-REPORT-PDF-SUMMARY-TEXT, T3-REPORT-PDF-PHOTO-LEFT, T3-REPORT-PDF-HEADINGS, T3-REPORT-PHOTO-CHANGED, T3-REPORT-PAGE-STATE, T3-REPORT-PAGE]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/ReportCopies.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/ReportFiles.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/exporting/ReportCopiesTest.kt
  - plans/local-data-erasure.md
  - specs/tasks/T1-VERIFIED-REPORT-STAGING.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n 'reports/' on 1768c87ad, android, without the tests: PdfArtifactPaths makes the paths of the reports, reports/<property id>/<name>-<audience>-<quality>.pdf, so a report stands two folders below the root of the app and never three. The path of an artifact is internal to core, so the copy is made in core. No backup holds a report PDF (plans/local-data-erasure.md)."
requirements:
  - R1. WHEN the app asks for a copy of a verified report, core shall write it into reports/export/copies under the private folder of the app, with a random name and the bytes that the receipt of the report names.
  - R2. IF the stored report has other bytes or no file, THEN core shall give no copy and leave none.
  - R3. WHEN the app asks for a copy, core shall first delete the files of reports/export/copies that are older than 24 hours by the clock of the phone, and no other file.
  - R4. IF reports/export/copies leads to another folder, THEN core shall refuse and shall write and delete nothing there.
  - R5. Only a VerifiedReportArtifact, which core makes, shall give a copy. The app shall not pass a path, a hash or a type.
forbid:
  - A deletion of a report, or a copy outside of reports/export/copies
  - A claim that a report was sent, received or backed up
  - A change to a frozen path, to the manifest or to the receipts
non_goals:
  - "The provider, the temporary read grant and the manifest (T1-SHARE-SCREEN-PRIVACY)"
  - "Open, Save and Share on the report page"
  - "HTML: no HTML report has a receipt yet"
  - "A deletion of old copies at the start of the app. The next copy deletes them"
  - "A folder that another process replaces between the check and the write. The private folder belongs to the app alone"
acceptance:
  - "A1 [R1] ReportCopiesTest, each copy has the bytes of the report - two copies of one report have two names of the form of a random UUID, each has the bytes of the report, and the report stays (dod)."
  - "A2 [R2] ReportCopiesTest, a report that changed or is gone gives no copy - another byte, another length and a missing file each give nothing and leave no file. The copied bytes are compared, so a change during the copy counts too. A path that is no report path is refused (dod)."
  - "A3 [R3] ReportCopiesTest, a new copy deletes the files here that are older than a day - a copy and an unfinished file of 25 hours go. A copy of 23 hours, a folder and an old report of a property with the id export stay (dod)."
  - "A4 [R4] ReportCopiesTest, a folder for copies that leads elsewhere is refused - with a link to another folder, which keeps its old file (dod)."
  - "A5 [R5] The one parameter is a VerifiedReportArtifact, whose constructor is internal to core. The line of files/reports/ in plans/local-data-erasure.md names the copies (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and a copy that always gives nothing. The tests of A1, A3 and A4 fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.exporting.ReportCopiesTest" --tests "nz.myinspection.core.report.exporting.ReportFilesTest"
dod_exit: 0
dod_assert: the four tests of ReportCopiesTest and the tests of ReportFilesTest pass. The stub of the RED commit makes the command exit 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - one fixed name (A1); the report moved and not copied (A1); no comparison with the receipt (A2); only the size compared (A2); a copy of 23 hours deleted (A3); a copy of 25 hours kept (A3); no look at the folder (A4)
doc_sync: None after merge.
---

# T1-VERIFIED-REPORT-STAGING

## Deliverable
`ReportCopies.copy(artifact)` gives the file of a new copy, or nothing. The later provider shares only the folder `reports/export/copies`.
It is the first cut that T1-SHARE-SCREEN-PRIVACY names in its section on size.

## Decisions
- `StreamFileStager` writes the copy: a temporary file, close, force, reopen and compare. Then the copy gets its name in one move. So another app never reads half of a file.
- The digest of the copy is compared with the receipt. This finds a changed report, and a report that changes while it is copied.
- Another app can read a copy after the user left the app, so a copy lives for a day. Android ends the read grant itself.
- The name is random, so no app can guess it. The provider can show a readable name to the receiver.
- T1-SHARE-SCREEN-PRIVACY names `reports/export`. The code allows a property with the id export, whose reports would stand there. The folder `copies` below it holds no report. That card gets the new path when it is drafted.
- The folder lies in `files/reports/`, which the erasure of all local data takes whole. No receipt names a copy.
- A full disk throws, as in every write of the publisher. The card for the actions gives it a text.

## Order
It waits for no card and shares no file with one. The provider and the actions need it.

## Drafting evidence
2026-12-28, Kotlin 2.4.10 and TestNG on e7e898f3c, without Gradle: the four tests of ReportCopiesTest pass, and each of the seven mutants fails one of them.

## Size estimate
A prototype changes 110 lines by `git diff --numstat`.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.

## Attempt evidence
Runs of 2026-12-29 (UTC) on base 7923e74e4. The test commit is 462a04375 and the last code commit 1d52e2858.

| Item | Proof | Result |
|---|---|---|
| A1 | `ReportCopiesTest`, each copy has the bytes of the report. The names have the form of a version 4 UUID, whose other parts are random | pass |
| A2 | `ReportCopiesTest`, a report that changed or is gone gives no copy. In one case the report changes after it was opened and before its first byte is read | pass |
| A3 | `ReportCopiesTest`, a new copy deletes the files that are older than a day. It also keeps a copy of exactly 24 hours, a copy from before the clock was set back, and an old folder | pass |
| A4 | `ReportCopiesTest`, a folder for copies that leads elsewhere is refused | pass |
| A5 | read in the diff: the one parameter, its internal constructor, and the line of `files/reports/` in plans/local-data-erasure.md | for the reviewer |
| A6 | the `dod_command` on 462a04375 | exit code 1. All four tests of ReportCopiesTest failed on their assertions. The six tests of ReportFilesTest passed |
| dod | the `dod_command` with `--rerun` on 1d52e2858 | exit code 0; 10 tests, 0 failed, 0 skipped |

Mutants of `ReportCopies.kt`, one Gradle run on `ReportCopiesTest`. The unchanged copy passed its 4 tests. Each of these failed one test:

| Mutant | Failed test of |
|---|---|
| one fixed name | A1 |
| a version 7 name, which shows the time | A1 |
| the report moved and not copied | A1 |
| no comparison with the receipt | A2 |
| only the size compared | A2 |
| the report compared before the copy, and the copied bytes not | A2 |
| the temporary file not deleted | A2 |
| a missing report throws | A2 |
| a path that is no report path accepted | A2 |
| a copy of 23 hours deleted | A3 |
| a copy of 25 hours kept | A3 |
| a copy of exactly 24 hours deleted | A3 |
| the age without its sign, so a clock that was set back deletes | A3 |
| only `.pdf` files deleted | A3 |
| an old folder deleted | A3 |
| no look at the folder | A4 |

Guard sweep: the mutants loosen each guard. Two loosened forms pass, and one guard has no test:
- equivalent: only the hash compared. Two contents of different length do not have the same SHA-256.
- equivalent: no `isFile` before the deletion. `NoFollowLeafDeletion` itself refuses all that is no regular file.
- The lock has no test, because such a test depends on timing. The probe below shows its effect.

Seen in a probe on Windows that is not in the diff:
- Without the lock, 38 of 80 copies on 8 threads failed, because two calls deleted one old file. With the lock, all 80 have the bytes of the report.
- An old copy that a program still reads cannot be deleted on Windows. The call throws and writes nothing. After the program closed the file, the next copy worked. Android can delete a file that is open.
- A read that fails in the middle of the report throws and leaves no file.
