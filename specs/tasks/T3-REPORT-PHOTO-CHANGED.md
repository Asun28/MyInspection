---
id: T3-REPORT-PHOTO-CHANGED
title: A new report is refused when the file of a camera photo no longer has the bytes that the app stored, and the answer names the photos
status: todo
depends_on: []
parallelizable_with: [T3-REPORT-PDF-SUMMARY-TEXT, T3-REPORT-PDF-PHOTO-LEFT]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/ReportExports.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/ReportExportsTest.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/platform/composition/ReportExportProbeActivity.kt
  - specs/tasks/T3-REPORT-PHOTO-CHANGED.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n 'content_hash\\|contentHash' on 1768c87ad, android, without the tests: CameraPhotoIngestPipeline stores the hash of the written JPEG. PhotoImportPipeline and ImportDraftWriter, for a photo of an imported report, store the hash of the source and write a new JPEG. storedPhotos in ReportExports.kt is the one place that gives the photo files to the PDF writer. git grep -n 'ReportExportOutcome': no screen reads an outcome."
requirements:
  - R1. IF the stored file of a camera photo in a new report does not have the SHA-256 of its row, THEN the export shall make no report and shall answer PhotosChanged with the reference of each such photo.
  - R2. The export shall compare no imported photo, because its row holds the hash of the source file and not that of the stored file.
  - R3. WHILE a stored report has the hash of its receipt, the export shall give it back without a look at a photo.
  - R4. IF a photo of the report has no file, THEN the export shall answer PhotosMissing before it compares a hash.
forbid:
  - A change to a frozen path, to the hash of a row or to the photo pipelines
  - A path, a file name or a hash in the answer
  - A new report that leaves the changed photo out
non_goals:
  - "The hash of the stored file of an imported photo. It needs a new column, and the schema is frozen. T2-CAP2-SVC-PHOTO-IMPORT and its successors own the import"
  - "A repair or a deletion of the changed file"
  - "The text on a screen (T3-REPORT-PAGE-STATE)"
  - "A file that changes between this check and the drawing. No code of the app writes a photo of a finalized inspection"
acceptance:
  - "A1 [R1] ReportExportsTest, a new report names each camera photo whose file changed - new. Two of three shown photos get other bytes of the same length, and the answer names those two in the order of the report. After one repair it names the other, and after both the report is made. A private photo that the report does not hold changes too and is not named (dod)."
  - "A2 [R2] The same test - an imported photo, whose row holds another hash than its file, never stops a report (dod)."
  - "A3 [R3] The same test - while two photos are changed, the report that was made before is AlreadyThere, the writer does not run, and the files of the reports are the same (dod)."
  - "A4 [R4] The same test - with one photo changed and a later one missing, the answer is PhotosMissing with the later one. ReportExportsTest, a new report names a missing photo, passes unchanged (dod)."
  - "A5 The fixtures store real hashes: photo() of ReportExportsTest and ReportExportProbeActivity. The other assertions of the class stay (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed tests and the class PhotosChanged, which nothing gives yet. The new test fails on its first PhotosChanged."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.ReportExportsTest" --tests "nz.myinspection.core.report.exporting.*" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.composition.*" :app:assembleDebug
dod_exit: 0
dod_assert: ReportExportsTest passes with the new test, no test of the report files and of the composition fails, and the debug app with the probe is built. Without the comparison the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the new test - no comparison (A1); an imported photo compared too (A2); only the first changed photo named (A1); every photo named (A1); the photos checked before a stored report is found (A3); a changed photo named before a missing one (A4)
doc_sync: Close issue 882 and issue 894 after the merge, with a link to this card.
---

# T3-REPORT-PHOTO-CHANGED

## Deliverable
A new outcome `PhotosChanged(references)` of `ReportExports.exportPdf`. The export compares each camera photo of a new report with its row before the PDF writer runs.

## Why
Issues #882 and #894. The report prints a photo as evidence of the inspection. A damaged or replaced file with a readable picture goes into the report today, and nobody sees it.

## Decisions
- The check stands where `PhotosMissing` stands, before the writer. So one answer names all changed photos, and no PDF is written half.
- It reads each camera photo once more. The app stores a photo with an edge of at most 4,096 pixels, so this is little work beside the drawing of the PDF, which takes a minute or more. The time was not measured on a phone.
- A stored report needs no photo, so an earlier PDF stays usable. A test holds that.
- An imported photo cannot be compared. Its row holds the hash of the source, which finds a second import of the same file. The page and the report must not say that every photo was checked.
- A camera row can share the file of an earlier row with the same hash. That file has the hash of the row, except when the earlier row is an import whose source equals the new camera JPEG in each byte. Two pictures of a sensor do not give that, so the card accepts it.
- A file that cannot be read is no changed photo. The failure is thrown, as every failure of the storage is today.
- Issue #894 proposes a check of each opened stream. The writer opens a photo twice, so this costs two more reads and stops at the first photo. This card takes the check before the writer.

## What it does not protect today
The app has only imported photos until the camera page exists. Until then no report can answer `PhotosChanged`. The card comes now, because the outcome belongs to the texts of the first report page.

## Order
It waits for no card. T3-REPORT-PAGE-STATE needs the outcome, because its text for each outcome is an exhaustive `when`.

## Drafting evidence
2026-12-28, Kotlin 2.4.10 and TestNG on e7e898f3c, without Gradle: the six tests of ReportExportsTest pass. Each of the six mutants fails the new test. The first one, without the comparison, is the RED of the card.

## Size estimate
A prototype changes 46 lines by `git diff --numstat`.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.

## Attempt evidence
Runs of 2026-12-29 (UTC) on base 0cdf6d729. The test commit is f043796cc and the code commit c79bcd65e.

| Item | Proof | Result |
|---|---|---|
| A1, A2, A3, A4 | `ReportExportsTest`, a new report names each camera photo whose file changed | pass |
| A4 | `ReportExportsTest`, a new report names a missing photo; the diff does not touch this test | pass |
| A5 | `photo()` and the probe store the SHA-256 of the file bytes. No assertion of the class changed | see the diff |
| A6 | the `dod_command` on f043796cc | exit code 1; 1 of 47 tests failed: the new test, on its first `PhotosChanged`, with "the PDF writer ran" |
| dod | the `dod_command` with `--rerun` for both test tasks on c79bcd65e | exit code 0; 47 tests in 10 classes, 0 failed, 0 skipped; the debug app is built |

The probe was built and not run on a device.

Mutants of `ReportExports.kt`, one Gradle run on `ReportExportsTest`. The unchanged copy passed its 6 tests:

| Mutant | Failed tests |
|---|---|
| no comparison | the new test |
| an imported photo compared too | the new test |
| only the imported photos compared | the new test |
| only the first changed photo named | the new test |
| every photo named | the new test |
| the order of the names turned round | the new test |
| the size compared in place of the hash | the new test |
| a changed photo not refused | the new test |
| a missing photo not refused | the new test and the one of A4 |
| the photos checked before a stored report is found | the new test and the one of A4 |
| a changed photo named before a missing one | the new test and the one of A4 |

Guard sweep: the change adds the check of the source, the comparison of the hash, the refusal when a photo changed, and the order after the missing photos. The mutants loosen each one.

A scratch test, not committed, looked at cases that the card does not name:

| Case | Result |
|---|---|
| 100 files of 4,000,000 bytes, on this computer, 3 rounds, files probably in the file cache | 0.6 to 1.2 s more than the same photos as imports, and at most 11 MB allocated in all, so no file is read whole into memory |
| a file that exists and cannot be read (locked) | the `IOException` is thrown; no photo is called changed |
| the files after a refusal and after that exception | each one can be deleted on Windows, so no stream stays open |
| a folder in the place of a photo | `PhotosMissing` |
| an empty file | `PhotosChanged` |
| a hash in capitals in the row | `PhotosChanged`, although the file is the same. The app writes only small letters (`ContentHash.hex`) |

The projection refuses a second photo with the same id or reference, so one photo cannot be named twice.
Not proven: the time on a phone.

Size by `git diff --numstat`, the card file not counted: 46 lines.
