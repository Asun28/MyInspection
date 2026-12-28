---
id: T3-REPORT-EXPORT-WIRING
title: The app composition holds ReportExports with the Android PDF writer, and a device check makes the first PDF from database rows
status: todo
depends_on: [T3-REPORT-EXPORT-FAILURES, T3-REPORT-SIGNATURE-LINES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/PdfReportWriter.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfReportWriterTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppCompositionTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/AppRootTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/PhotoOrphanCleanupWorkerTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/StoragePlacesTest.kt
  - android/app/src/debug/AndroidManifest.xml
  - android/app/src/debug/kotlin/nz/myinspection/app/platform/composition/
  - specs/tasks/T3-REPORT-EXPORT-WIRING.md
plan_ref: plans/report-export-core.md
sweep: "On dc7a1815, git grep finds six calls of the internal AppComposition.compose outside of its file: TemplateAssetProbeActivity (2), AppRootTest, PhotoOrphanCleanupWorkerTest and AppCompositionTest (2, one test and one helper). PdfReportWriter has no caller but its test."
requirements:
  - R1. AppServices shall hold the ReportExports that was built for its own assembly, and shall still name no database, context, file or path.
  - R2. The production composition shall put reports below the private files folder of the app and read photos from the media root of PhotoRuntimeStorage.
  - R3. The production writer shall measure and draw with one PdfTextPaints, and shall load its font for a report and not at the start of the app.
  - R4. PdfReportWriter shall open a photo by its id through the function that it gets, and shall know no path.
  - R5. On Android, exportPdf shall make a PDF that PdfRenderer opens, with its text, the shown photos and the line for the tenant, and without a private photo.
forbid:
  - A change under android/core, a new dependency, or a button that starts an export
  - A run of the probe on the database or the files of the app
  - Any use of a physical phone, adb kill-server, or an adb device call without -s
  - A capture or an APK inside a checkout, a worktree or a _local folder. The ignored Gradle output is allowed
non_goals:
  - "Share, save and open: the later cards 3 to 5 of the plan"
  - "The look of the report, and the size of the PDF (issue 686)"
acceptance:
  - "A1 [R1] AppCompositionTest - the services hold the exports that compose got, no banned type is reachable, and a pending recovery builds no exports (dod)."
  - "A2 [R4] PdfReportWriterTest passes with a writer that has no path parameter. Its assertions stay as they are (dod)."
  - "A3 [R2] StoragePlacesTest passes with two new lines, for AppComposition and for the probe (dod)."
  - "A4 [R2][R3] compose passes filesDir, the mediaRoot of PhotoRuntimeStorage and PdfReportWriter.of. That function builds PdfTextPaints inside the write (reviewer-verified against the diff)."
  - "A5 [R2][R3][R5] Attempt evidence holds the rows of section Device check on the emulator with the candidate APK, each Met with its command output or its capture (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, the new signatures, and a compose whose services get an export of its own. AppCompositionTest and StoragePlacesTest fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --rerun --tests "nz.myinspection.app.AppRootTest" --tests "nz.myinspection.app.export.pdf.*" --tests "nz.myinspection.app.media.PhotoOrphanCleanupWorkerTest" --tests "nz.myinspection.app.platform.composition.*" --tests "nz.myinspection.app.platform.StoragePlacesTest"
dod_exit: 0
dod_assert: AppCompositionTest, PdfReportWriterTest, StoragePlacesTest, AppRootTest and PhotoOrphanCleanupWorkerTest pass in a run that Gradle did not skip. The run starts no device. With the test commit of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail as named - the services get another export (A1); a pending recovery builds the exports (A1); AppServices holds the report folder (A1); the writer opens no photo through its function (A2); the report root is the cache folder (A3)
doc_sync: After merge, the line reports/ of plans/local-data-erasure.md names its root, the files folder.
---

# T3-REPORT-EXPORT-WIRING

## Deliverable
`AppServices.reportExports`, `PdfReportWriter.of(assets)` and a debug probe. No screen uses them yet.

## Decisions
- **One more argument.** The internal `compose` gets `exports: (ApplicationAssembly) -> ReportExports`. It has no default, so no caller can forget it.
- **`photoPath` goes.** The core opens the photo files now.
- **The probe runs the production `compose(context)`.** Its context has the files folder and the database in `cache/probe-report`. So the check covers the real roots, writer and font, and not the data of the app.

## Device check
On the emulator emulator-5580 (API 35) with the debug APK of the candidate, and `-s` in each adb call. Captures go outside every checkout.
Before: `am force-stop nz.myinspection.app`, `logcat -c`, and `run-as nz.myinspection.app ls -lR databases files`. Start: `am start -n nz.myinspection.app/.platform.composition.ReportExportProbeActivity`. Wait at most three minutes for the REPORT-PROBE line. Then copy the PDF and each `page-<n>.png` of `cache/probe-report` (`exec-out run-as`, `cat`). `pdftotext -enc UTF-8 -layout` of Git for Windows gives the text.

| Row | Met when |
|---|---|
| made | The line is `results=[Made, AlreadyThere]_pages=N_bytes=B`, and the copied PDF has B bytes |
| pages | PdfRenderer gave N pictures, and the footers of the text count from 1/N to N/N |
| text | The text holds `1 Example Probe Road`, `Probe note` and `Private photos: left out`. The picture of page 1 shows no cut line |
| photo | Page pictures show photos that are red on the left and blue on the right, not cut and not turned |
| signature | The last page holds `Agreement and signatures` and a line beside `Tenant signature`, in the text and in the picture |
| private | No page picture shows green |
| own data | The list of the two folders is the same as before, except `total` and `files/profileInstalled` (a library writes it after an install) |

After: `am force-stop`, then `run-as nz.myinspection.app rm -r cache/probe-report`.
IF a card changed another word before, THEN the lane checks the new one and says so.

## Not proven
- The check ran on one emulator. It has no full disk, no real phone and no report with many large photos.

## Order
After T3-REPORT-EXPORT-FAILURES. T3-REPORT-SIGNATURE-LINES (`plans/report-look.md`) merges first, so that the first PDF shows its signature block. Not beside T5-BACKUP-SERVICE, T5-BACKUP-ATTEMPT, T5-ERASURE-RUN, T5-ERASURE-RESUME or T5-RESTORE-SWAP, which share a file with it.

## Drafting evidence
Runs on the prototypes of the two cards before. RED and the mutants ran without Gradle.
- RED, the test commit of A6: AppCompositionTest and StoragePlacesTest failed on an assertion, 12 others passed.
- Mutants: 5 of 5 failed the named test, and the control passed.
- GREEN, the `dod_command` with Gradle after both cards: exit code 0, 97 tests passed, 1 skipped itself.

## Size estimate
A prototype changes 114 lines by `git diff --numstat`: the probe 58, and 56 in nine other files.
IF a review repair takes the count above 120, the limit of the owner, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.

## Attempt evidence
Run of 2026-12-28 (UTC) in the orch lane, goal g-20261228022838-1ee939, on base a051b7259.

| Step | Result |
|---|---|
| RED (A6), the `dod_command` on the test commit 61c918875 | Exit 1, 98 tests in 19 classes, 2 failed on an assertion, 1 skipped itself |
| GREEN, the `dod_command` on the implementation bcd05a37a | Exit 0, 98 tests in 19 classes, 0 failed, 1 skipped itself (it needs a folder of real photos) |

First messages of the RED run, shortened:
- AppCompositionTest: `expected [AppCompositionTest$$Lambda] but found [AppComposition$$Lambda]`, the services held an export of their own.
- StoragePlacesTest: `line without a place in the code: app/platform/composition/AppComposition getFilesDir`, and the same for `ReportExportProbeActivity getCacheDir`.

| Item | Proof | Result |
|---|---|---|
| A1 | AppCompositionTest: `compose builds Drafts, History, ...`, `AppServices and the composition result expose no database, ...` and `a pending recovery task yields Maintenance ...` | Pass |
| A2 | PdfReportWriterTest, both tests | Pass |
| A3 | StoragePlacesTest with the two new lines | Pass |
| A4 | `AppComposition.compose(context)` and `PdfReportWriter.of` in the diff | For the reviewer |
| A5 | The device rows below | Met |
| A6 | The RED row | Exit 1 |

Mutants and guard sweep on bcd05a37a. The unchanged copies passed, and the worktree was clean after the runs:

| Mutant | Fails |
|---|---|
| The services get another export | A1, `compose builds ...` |
| A pending recovery builds the exports | A1, `a pending recovery task ...` |
| AppServices holds the report folder | A1, `AppServices and the composition result ...` |
| The writer opens no photo through its function | A2, both tests |
| The report root is the cache folder | A3 |

The change adds no other guard to product code.

Device check, run probe1 on emulator-5580, API 35, debug APK of bcd05a37a with SHA-256 7a224f568b40923230a792b785a62102e7c73ec27793478ac1b8724f6c1dc12c. The installed bytes had the same hash. The commit after it changes only this card.
The REPORT-PROBE line came 82 s after the start: `results=[Made, AlreadyThere]_pages=18_bytes=113153`.
Captures: `D:/k/ui-verify/T3-REPORT-EXPORT-WIRING/probe1/`. The lane looked at all 18 page pictures.

| Row | Observed | Result |
|---|---|---|
| made | The line above. The copied PDF has 113153 bytes and SHA-256 6f137653a659f49d142858c025c19257577407e26ca8d785925b4c2040d316e2, as on the device | Met |
| pages | 18 pictures, and the footers count from 1/18 to 18/18 | Met |
| text | `1 Example Probe Road`, `Probe note` 92 times, `Private photos: left out`. No line of page 1 is cut | Met |
| photo | 16 photos, red on the left and blue on the right, 4 to 3, not cut and not turned: one for each of 8 rooms, and the same 8 in the appendix | Met |
| signature | Page 18 has `Agreement and signatures` and a line beside `Tenant signature`, in the text and in the picture | Met |
| private | A count of the pixels found no green in 18 pictures | Met |
| own data | The two lists are the same, except `files/profileInstalled` | Met |

The run ended with `rm -r cache/probe-report`. The video that the driver records is no row of this card. It lasted 91 s of 104 s, so the driver called it Unverified and exited with 2.

`verify-schedule` covers the debug manifest, so its two flows ran on the same APK. The list flow (run schedule2) and the banner flow (run banners1) each ended with exit 0 and 9 rows Met. The first run of the list flow (schedule1) ended with exit 1 before any row: the driver read an empty navigation bar frame after the start of the emulator.

Size by `git diff --numstat`, the card file not counted: 114 lines.
