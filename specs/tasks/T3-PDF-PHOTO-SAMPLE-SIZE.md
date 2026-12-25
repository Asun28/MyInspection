---
id: T3-PDF-PHOTO-SAMPLE-SIZE
title: The PDF decodes a photo at the size that the fitted picture needs, so a landlord report of 14 MB at Medium becomes one of 5 MB
status: todo
depends_on: []
parallelizable_with: [T3-REPORT-HTML-PHONE-ITEMS, T3-REPORT-SIGNATURE-LINES, T3-REPORT-READABLE-TIMES]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/pdf/PdfImageSampling.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/pdf/PdfImageSamplingTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfImageBridgeTest.kt
  - specs/tasks/T3-PDF-PHOTO-SAMPLE-SIZE.md
plan_ref: plans/report-look.md
sweep: "On c947137c, git grep for inSampleSize( under android: PdfImageBridge.kt, PdfRenderProgram.kt (decodedByteBound) and the debug PdfDeviceAcceptanceRunner.kt call it, and no caller repeats the rule. Three tests state a value of the old rule, all in the two test files. The import of photos has its own rule and does not call it."
requirements:
  - R1. The sample size of a PDF photo shall be the largest power of two at which the side that fills the box keeps at least its target pixels.
  - R2. IF a photo has fewer pixels than its target on both sides, THEN the sample size shall be 1. IF only one side has fewer, THEN R1 decides.
forbid:
  - A change to the target pixels, to the quality levels and their dpi, to the size or the place of a picture on the page, or to PdfFitCenter
  - A change to a test other than those that the acceptance list names
non_goals:
  - "The second cause of the size: PdfDocument stores each picture almost without compression (issue 686)"
  - "The HTML, which has its own picture limit"
  - "A new run of the device acceptance. docs/spike/PDF-DEVICE-ACCEPTANCE.md stays as the record of its date"
acceptance:
  - "A1 [R1] PdfImageSamplingTest, the sample size is the largest power of two that keeps the side that fills the box at or above target - the changed form of the test for both dimensions. For a source of 4000x3000 it states 1001x751 gives 2, 1001x750 gives 4 and 1000x751 gives 4. The KDoc of inSampleSize states the new rule (dod)."
  - "A2 [R1][R2] PdfImageSamplingTest, a stored photo decodes to the size of the fitted picture in each box of a report - new, 1920x1440 and 1440x1920 in the three boxes at Medium, and 1080x1920, which is narrower than the box of the appendix and still decodes at 2 (dod)."
  - "A3 [R1] PdfImageBridgeTest - an upright photo of 1000x2000 decodes at 4 in place of 1, and the source of 3999x2000 becomes 3999x1999 so that it still decodes at 2 (dod)."
  - "A4 [R2] The other tests of both classes and of the package core.report.pdf pass without a change, a source no larger than its target among them (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit changes only the two test files. The tests of A1 and A2 and the test of A3 with the upright photo fail on their assertions. The other test of A3 passes under both rules."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.pdf.*" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.*"
dod_exit: 0
dod_assert: no test of both packages fails, and PdfImageSamplingTest and PdfImageBridgeTest pass. Without the change of PdfImageSampling.kt the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - the old rule with both sides (A1, A2, A3); only the width counts (A2); only the height counts (A1); a side must stay above its target, not at it (A1); the size is one step larger (A1, A2); the size is always 1 (A1, A2, A3); the size is 1 as soon as one side is below its target (A2)
doc_sync: None after merge.
---

# T3-PDF-PHOTO-SAMPLE-SIZE

## Deliverable
A landlord report with 20 photos and made-up data, written by the Android PDF writer at Medium, has 16.48 MB. With its pictures stored again in full it has 14.29 MB, and with the pictures of the new rule 5.10 MB, 64 percent less.
The gain differs with the photo, its box and the quality. Three real photos (a room, a bathroom, a power meter), stored as the app stores them with a long edge of 1920 px, in bytes of the PDF for the appendix and the one other place of a photo:

| Quality | Photos of a room, today | New | Less | Photos of an item, today | New | Less |
|---|---|---|---|---|---|---|
| Low | 9,757,590 | 4,111,453 | 58 % | 6,377,320 | 3,857,532 | 40 % |
| Medium | 20,060,544 | 8,212,556 | 59 % | 14,846,587 | 7,718,756 | 48 % |
| High | 27,843,710 | 12,326,799 | 56 % | 14,846,587 | 11,640,698 | 22 % |
| Extra High | 27,843,710 | 15,837,125 | 43 % | 14,846,587 | 14,846,587 | 0 % |

## Why
`BitmapFactory` can only divide a photo by a power of two. The rule of today divides while both sides stay at or above the box. The writer fits the whole photo into its box, so only one side fills it. The other side is inside the box and has no need of its target.
Example: a photo of 1920x1440 in the appendix at Medium. The box is 1134x681 pixels and the fitted photo 908x681. Today 960 is below 1134, so the photo stays at 1920x1440 and prints at 339 dpi. The quality asks for 160 dpi. With the new rule it is 960x720 and prints at 169 dpi.

## Decisions
- In the condition of the loop "and" becomes "or", and the KDoc follows. The value is still a power of two. The new rule takes no photo below the dpi of its quality. A photo with too few pixels prints below it today, and still does.
- The approved fixture of 80 photos at Medium decodes to 120 in place of 264 million pixels. The largest single picture needs 10 MB in place of 77 MB. The rule of today gives the sample sizes that the device recorded in `docs/spike/PDF-DEVICE-ACCEPTANCE.md`.
- Some tests of today keep a photo that the new rule would divide. Their sizes change so that they test the same thing.

## What a reader sees
Pages of both kinds were compared by eye.
- At 110 dpi, about the size of a screen page, no difference is visible.
- Enlarged to 300 dpi, a Medium photo is softer. Five photos with a nameplate were compared. The print on four stays readable. On the fifth, a machine from some distance, the two smallest lines can be made out today and not with the new rule.
- High asks for 200 dpi. A photo of 1920x1440 keeps its 339 dpi there. An upright one of 1440x1920 falls from 452 to 226 dpi. Extra High asks for 300 dpi.

## Not proven
The new rule did not run on a device. The nameplate check at High was made with the old sizes. Of the 19 nameplates only 4.1.02 changes there, from 515 to 257 dpi, the density at which the run at Low passed. The numbers come from the stored pictures of real files, decoded again at the new size on a PC. The compression of the PC differs from that of Android: 14.29 in place of 16.48 MB for the same pictures.

## Order
It waits for no card and shares no file with another card of the plan.
No row of the device check in T3-REPORT-EXPORT-WIRING changes: the photos keep their place, their direction and their colours. Only the number of bytes changes, and the check reads it from the PDF.

## Drafting evidence
Runs of 2026-12-25 on c947137c. RED, GREEN and the mutants ran with the Kotlin 2.4.10 compiler and TestNG.
- RED, the tests alone: the tests of A1 and A2 failed on their assertions, 27 others passed. PdfImageBridgeTest failed at A3 with the old rule ("expected decode:4 but found decode:1"), and 19 others passed.
- GREEN, the prototype: 29 of 29 passed in PdfImageSamplingTest, PdfRenderProgramTest and PdfRenderProgramBuilderTest, and 20 of 20 in PdfImageBridgeTest.
- Mutants: each of the 7 mutants of `hygiene` fails its named tests in PdfImageSamplingTest, and the control run is green. For A3 the old rule ran.
- `dod_command` with Gradle on the prototype: exit code 0, 116 tests, 0 failed, 1 skipped itself (the fixture with the approved photos). The case 1080x1920 of A2 came after this run and passed without Gradle.

## Size estimate
A prototype changes 45 lines by `git diff --numstat`, added/deleted: `PdfImageSampling.kt` 6/4, `PdfImageSamplingTest.kt` 23/6, `PdfImageBridgeTest.kt` 3/3.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and no test of both packages fails.

## Attempt evidence
Runs of 2026-12-25 on base ec189bf70. The test commit is 7ad7816b6 and the code commit 313400fca.

| Item | Proof | Result |
|---|---|---|
| A1 | `PdfImageSamplingTest`, the sample size is the largest power of two that keeps the side that fills the box at or above target; the KDoc of `inSampleSize` | passes; mutants M1 to M6 fail it |
| A2 | `PdfImageSamplingTest`, a stored photo decodes to the size of the fitted picture in each box of a report | passes; mutants M1, M2, M3, M5, M6 and M7 fail it |
| A3 | `PdfImageBridgeTest`, the upright photo of 1000x2000 and the source of 3999x1999 | both pass; the old rule (the run of A5) and mutant M6 fail the first |
| A4 | the other tests of both classes and of `core.report.pdf`, unchanged | pass |
| A5 | the `dod_command` on 7ad7816b6, which changes only the two test files | exit code 1; 3 tests failed, each on its assertion: A1 "expected [4] but found [2]", A2 "expected [2] but found [1]", A3 "expected [decode:4] but found [decode:1]". The test with 3999x1999 passed |
| dod | the `dod_command` on 313400fca | exit code 0; 38 core tests and 78 app tests, 0 failed, 1 skipped (the fixture with the approved photos) |

Mutants of `PdfImageSampling.kt`, with a green control. Each fails its named tests on an assertion:
- M1 the old rule with both sides. M2 only the width counts. M3 only the height counts.
- M4 a side must stay above its target, not at it: for both sides, for the width alone and for the height alone.
- M5 the size is one step larger. M6 the size is always 1. M7 the size is 1 as soon as one side is below its target.

Guards: the change adds one condition, the two comparisons of the loop joined by "or". M1 to M4 change it in each part.
