---
id: T3-REPORT-EXPORT-FAILURES
title: The export names damaged rows, missing photos and a full disk, and a write that Android hides fails it
status: todo
depends_on: [T3-REPORT-EXPORT-CORE]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/ReportExports.kt
  - android/core/src/main/kotlin/nz/myinspection/core/media/StreamDigests.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/ReportExportsTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/StreamDigestsTest.kt
  - specs/tasks/T3-REPORT-EXPORT-FAILURES.md
plan_ref: plans/report-export-core.md
sweep: "On dc7a1815, StreamDigests.writeAndClose has one caller in main code, StreamFileStager, and one in the e2eTest harness. StreamFileStager has four callers: ReportFiles, ImportMediaStaging, ImportPhotoPublishing and VerifiedAssetWorkflow. None of them hides a failed write on purpose."
requirements:
  - R1. IF reading the rows or projecting them throws IllegalStateException, IllegalArgumentException, NoSuchElementException or NullPointerException, THEN exportPdf shall return RowsDamaged and write nothing. Every other failure of these two steps shall be thrown. A closed database is not told apart from damaged rows.
  - R2. IF a photo of the report has a path outside of the media root, a path over an alias, or no file, THEN exportPdf shall return PhotosMissing with the printed references of all such photos, and shall not call the PDF writer.
  - R3. IF the publisher holds the report already, THEN exportPdf shall check no photo.
  - R4. IF the disk has no room for the file or for its receipt, THEN exportPdf shall return NoSpace. Every other failure of the writer or the publisher shall be thrown.
  - R5. IF a write into the output of StreamDigests.writeAndClose fails and the producer hides that, THEN writeAndClose shall throw the first such IOException after the producer returned.
forbid:
  - A change to ApplicationAssembly.kt, ReportPublisher.kt, ReportFiles.kt, ReportContentProjector.kt or a frozen path
  - RowsDamaged for a failure of the publisher or of a database query
  - A use of photoFiles or keepingPhotoFiles (section Decisions says why)
non_goals:
  - "The photo of an item that was turned off after the photo. The projection refuses it, so the export gives RowsDamaged. No product code turns an item off yet, and the plan asks for a decision before a screen does"
  - "A check of the bytes of a photo against content_hash. An imported photo keeps the hash of its source. So a changed photo file that decodes still gives Made. A follow-up issue covers camera photos, which store the hash of their own file"
  - "A photo that Android cannot decode. It stays an exception"
  - "The texts for the user: T3-REPORT-EXPORT-UI"
acceptance:
  - "A1 [R1] ReportExportsTest, rows that give no report are damaged rows, and any other failure is thrown - a photo time of zero, a missing item text, a changed rating, a missing property, a folder in place of the stored report, and a database that throws another RuntimeException (dod)."
  - "A2 [R2][R3] ReportExportsTest, a new report names a missing photo, and a stored report needs none - an item photo without a file, then a room photo and an item photo outside of the media root, then only the room photo (dod)."
  - "A3 [R4] ReportExportsTest, a full disk is named, for the file and for the receipt, and another failure of the writer is thrown (dod)."
  - "A4 [R5] StreamDigestsTest, a failed write that the producer hides fails the call with the first failure - for one byte and for a block (dod)."
  - "A5 The other tests of the packages application, media and report.exporting pass without a change (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and the three new result types without a use. The four tests of A1 to A4 fail."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --rerun --tests "nz.myinspection.core.application.*" --tests "nz.myinspection.core.media.*" --tests "nz.myinspection.core.report.exporting.*"
dod_exit: 0
dod_assert: ReportExportsTest, StreamDigestsTest and every other test of the three packages pass in a run that Gradle did not skip. With the test commit of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - one of the four refusals is thrown, four mutants (A1); a failed query is called damaged rows (A1); a failure of the publisher is called damaged rows (A1, A3); a photo without a file, or outside of the media root, is taken, two mutants (A2); the photos of the items, or of the rooms, are not checked, three mutants (A2); a missing room photo is not named, only the first missing photo is, or a stored one is too, three mutants (A2); a missing photo has its id and not its reference (A2); a stored report checks its photos (A2); a full disk for the file, or for the receipt, is thrown, two mutants (A3); every failed write is called a full disk (A3); a hidden failure is lost, or the last one is thrown, two mutants (A4); a failed write of one byte, or of a block, is lost, two mutants (A4)
doc_sync: After merge, T5-LOCAL-MEDIA-RETENTION names the guard `keepingPhotoFiles` and allows ReportExports.kt.
---

# T3-REPORT-EXPORT-FAILURES

## Deliverable
`ReportExportOutcome` gets `RowsDamaged`, `PhotosMissing(references)` and `NoSpace`.

## Why
A user can act on each of the three: restore a backup, find the photo, or free storage. RowsDamaged also stands for whole rows that the projection refuses, and a backup holds the same rows. So the text for the user does not promise that a backup helps.
On a full disk Android even reports success. `PdfDocument.writeTo` drops each failure of its output: `SkJavaOutputStream` clears the Java exception, and `PdfDocument.cpp` does not read the result (sources of Android 8.0 and 15). `StreamDigests` counts the bytes that were written, so a cut file passes its check and gets a receipt.

## Decisions
- **The hidden failure belongs into `StreamDigests`.** All four callers get the repair.
- **No guard against the photo cleanup.** `photo.softDelete` refuses a photo of a finalized inspection, so `orphanedAssets` never names its file, and the cleanup of pending files keeps a file that an active row names. A guard would only make an export wait for a backup. T5-LOCAL-MEDIA-RETENTION deletes such files later and then needs the guard on both sides.
- **No room.** Java has no type for it. The code reads two texts: `No space left on device` of the system, and `database or disk is full` of SQLite. If only the receipt had no room, the file stays without one, and the next export of the same content replaces it.
- **The path that was checked is the path that is opened.** The code opens the normalized path, so a link inside the path cannot lead out of the media root.
- **Comment.** The comment on `TakenByEarlier` also names the case where a receipt of another report names the path (issue 879).
- **Four exceptions for the rows.** The reader and the projection use `check`, `require`, `getValue` and `executeAsOne`. On Android a failed query is a RuntimeException too, and it says nothing about the rows.

## Not proven
No full disk was made on a device. The tests throw the text of Android and use a trigger with the text of SQLite.
No test here has an alias: `NoFollowLeafDeletion.isSafe` refuses it, as NoFollowLeafDeletionTest shows through `delete`.

## Order
After T3-REPORT-EXPORT-CORE. The cards for the look of the report change no file of this card.

## Drafting evidence
Runs of 2026-12-25 on the prototype of T3-REPORT-EXPORT-CORE. RED and the mutants ran without Gradle.
- RED, the test commit of A6: the four tests of A1 to A4 failed.
- GREEN, the `dod_command` with Gradle: exit code 0, 403 tests in 66 classes. 399 passed, 4 symlink tests skipped themselves.
- Mutants: 23 of 23 failed the named test, and the unchanged control passed.

## Size estimate
A prototype changes 109 lines by `git diff --numstat`, added/deleted: `ReportExports.kt` 40/5, `StreamDigests.kt` 8/2, `ReportExportsTest.kt` 42/1, `StreamDigestsTest.kt` 11/0.
IF a review repair takes the count above 120, the limit of the owner, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the three packages passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportExportsTest`: `rows that give no report are damaged rows, and any other failure is thrown` | Pass. M1 to M6 fail it. |
| A2 | `ReportExportsTest`: `a new report names a missing photo, and a stored report needs none` | Pass. M7 to M16 fail it. |
| A3 | `ReportExportsTest`: `a full disk is named, for the file and for the receipt, and another failure of the writer is thrown` | Pass. M6 and M17 to M19 fail it. |
| A4 | `StreamDigestsTest`: `a failed write that the producer hides fails the call with the first failure` | Pass. M20 to M23 fail it. |
| A5 | The `dod_command` on the implementation 47cb5bb6c | Exit 0, 416 tests in 69 classes, 0 failed. 4 symlink tests skipped themselves, because this computer gives no right to make a link. No other test file changed. |
| A6 | The `dod_command` on the test commit fcba57a71, which holds the tests and the three unused result types | Exit 1, 416 tests in 69 classes, 4 failed: the four tests of A1 to A4. |

First messages of the RED run, package names left out:
- A1: `IllegalArgumentException: report photos require a positive rendered capture time`
- A2: `AssertionError: the PDF writer ran`
- A3: `IOException: write failed: ENOSPC (No space left on device)`
- A4: `AssertionError: Expected an exception of class IOException to be thrown, but was completed successfully`

Mutants on 47cb5bb6c, all in one Gradle run, each in a copy of its own. The unchanged copies passed. Each one of M1 to M23 fails the named test:
- Rows: M1 to M4 throw one of the four refusals each (state, argument, missing key, null). M5 calls a failed query damaged rows. M6 calls a failure of the publisher damaged rows.
- Photos taken or not checked: M7 takes a photo without a file, M8 one outside of the media root. M9 skips the photos of the items, M10 those of the rooms, M11 looks only at the photos of the items.
- Photos named: M12 leaves out a room photo, M13 names only the first, M14 names a stored one too, M15 gives the id in place of the reference. M16 checks the photos of a stored report.
- Full disk: M17 throws it for the file, M18 for the receipt. M19 calls every failed write a full disk.
- Hidden failure: M20 loses it, M21 throws the last one. M22 loses a failed write of one byte, M23 one of a block.

M24 opens the path without the normalization. No test on Windows can fail it, because Windows itself removes `none/..` from a path. The photo path `photos/none/../p/i/hidden.jpg` of the A2 test is there for Linux, where CI runs: the folder `none` does not exist, so the path as it stands finds no file. M24 itself did not run on Linux.
Not in a test, as the card says: a path over an alias.

Size by `git diff --numstat`, the card file not counted: 115 lines, main files 61 and test files 54.
