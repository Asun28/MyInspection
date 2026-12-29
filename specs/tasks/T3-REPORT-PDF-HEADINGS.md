---
id: T3-REPORT-PDF-HEADINGS
title: The headings, the room names and the item names of the PDF are bold, a heading is larger than the text, and a new room stands apart from the room before it
status: todo
depends_on: [T3-REPORT-PDF-SUMMARY-TEXT, T3-REPORT-PDF-PHOTO-LEFT]
parallelizable_with: [T3-REPORT-PHOTO-CHANGED]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportModel.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportTypography.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerLayoutContractTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportTestFixtures.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportTypographyTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/pdf/PdfRenderProgramBuilderTest.kt
  - android/core/src/e2eTest/kotlin/nz/myinspection/core/e2e/GoldenEvidenceCoreHarness.kt
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfFontMetrics.kt
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/PdfTextMeasurer.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/AndroidPdfFontMetricsTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfDeviceAcceptanceTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfReportWriterTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfTextMeasurerTest.kt
  - specs/tasks/T3-REPORT-PDF-HEADINGS.md
plan_ref: plans/report-look.md
sweep: "git grep -n 'roleFor(\\|TextFontRole\\.\\|TextStyle.TITLE' on 1768c87ad, android: roleFor has two callers in the product, ReportComposer.runs and PdfTextMeasurer, and eight test files build or check a measurement with it. PdfTextPaints.typeface alone makes a font of a role. TextStyle.TITLE belongs to the headings, the room name and the address of the cover."
requirements:
  - R1. The PDF shall print each section heading, the heading of the signatures and each room name in bold letters of 16 points, and each item name and each status name of the glossary in bold letters of the size of the text.
  - R2. The PDF shall print every other text in regular letters, and the address on the cover in 16 points.
  - R3. WHERE a room starts below another block on a page, the PDF shall leave 8 mm between that block and the name of the room.
  - R4. The PDF shall measure a text with the font that draws it.
forbid:
  - A change to the content, to a fingerprint, to the HTML or to a page margin
  - A new font file or a dependency
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Bold letters for a text of the user, such as the address. The packaged font for these texts has no bold face"
  - "The room name again on a page that continues the room, or the glossary on the page of another section"
acceptance:
  - "A1 [R1][R2] ReportTypographyTest - a title has 16 points and lines of 8 mm, a label has the size of the text, and only these two styles are bold, in English alone (dod)."
  - "A2 [R1][R2][R3] ReportComposerGoldenTest, a room name and an item name are bold - on a page with two rooms the second one stands 8 mm below the last item of the first, and the first one has no gap above it. In both reports only the texts of R1 are bold, each as the first text of its block. In ReportComposerPaginationTest a room that finds no space starts at the top of the next page, and a long first item splits below its room name (dod)."
  - "A3 [R4] ReportComposerLayoutContractTest asks for the item name in the style LABEL, and the composer refuses a measurement with another font role. PdfTextMeasurerTest measures a title with the bold role and a text with the regular one. PdfReportWriterTest and PdfRenderProgramBuilderTest pass with the new roles (dod)."
  - "A4 [R1][R4] PdfTextPaints takes the bold face of the platform sans-serif font for LATIN_BOLD, for the measurement and for the drawing. AndroidPdfFontMetricsTest pins its source, and PdfDeviceAcceptanceTest passes (dod, reviewer-verified against the diff)."
  - "A5 Attempt evidence holds the section Device check of this card (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, the two new names, and a roleFor that ignores its style. ReportTypographyTest and the new test of ReportComposerGoldenTest fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.*" :core:e2eTest :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.*" :app:assembleDebug
dod_exit: 0
dod_assert: no test of the report packages and of the PDF export fails, and the debug app is built. Without the change of the main files the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - a title in regular letters (A1); an item name in regular letters (A1); each English text bold (A1); the old size of a title (A1); an item name in the style of the text (A2); a status name in the style of the text (A2); no gap (A2); a gap at the top of a page (A2)
doc_sync: Close issue 888 after the merge, when T3-REPORT-PDF-SUMMARY-TEXT and T3-REPORT-PDF-PHOTO-LEFT have merged too. Its fault 6 needs a new template version and gets an issue of its own.
---

# T3-REPORT-PDF-HEADINGS

## Deliverable
| Text | Before | After |
|---|---|---|
| Section heading, room name | 12 points, regular | 16 points, bold |
| Item name, status name in the glossary | 11 points, regular | 11 points, bold |
| Note, status, caption, count | regular | unchanged |
| Space above a room in the middle of a page | none | 8 mm |

## Why
Fault 3 of issue #888. A heading of 12 points beside a text of 11 points does not look like a heading.

## Decisions
- A new style `LABEL` belongs to the name of an item and of a status. It has the size of the text.
- The new font role `LATIN_BOLD` takes the bold face of the platform font, so no font file is added.
- `ReportTypography.label` has the profile of the text as its default, so a caller with its own sizes needs no change.
- The address on the cover can hold any language, so it keeps the packaged font. It grows to 16 points with the headings.

## Device check
As section Device check of T3-REPORT-PDF-PHOTO-LEFT. Look at the page of the first room and at one page with two rooms: the headings and the names are bold, no heading is cut, and there is a gap above the second room.
The result is in Attempt evidence.
## Order
It shares `ReportComposer.kt` with T3-REPORT-PDF-SUMMARY-TEXT and `AndroidPdfFontMetrics.kt` with T3-REPORT-PDF-PHOTO-LEFT. It merges before the first page that makes a report, because a stored PDF keeps its look.

## Drafting evidence
2026-12-28, Kotlin 2.4.10 and TestNG on e7e898f3c with the prototypes of the two cards before it, without Gradle:
- The 45 report test classes: 450 pass, and two fail with and without the change for want of a resource folder. The 13 classes of the PDF export: 77 pass, one skips itself.
- Each of the eight mutants fails its test.

## Size estimate
A prototype changes 93 lines by `git diff --numstat`.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, no test of the report packages and of the PDF export fails, and the debug app is built.

## Attempt evidence
Runs of 2026-12-29 (UTC) on base 8c098d56f. The test commit is 43f9bc886 and the code commit ef87b6775.

| Item | Proof | Result |
|---|---|---|
| A1 | `ReportTypographyTest`, 5 tests | pass |
| A2 | `ReportComposerGoldenTest`, 13 tests, and `ReportComposerPaginationTest`, 35 tests | pass |
| A3 | `ReportComposerLayoutContractTest`, `PdfTextMeasurerTest`, `PdfReportWriterTest`, `PdfRenderProgramBuilderTest` | pass |
| A4 | `AndroidPdfFontMetricsTest`, `PdfDeviceAcceptanceTest` | pass |
| A5 | the device rows below | Met |
| A6 | the `dod_command` on 43f9bc886 | exit code 1; 6 of 536 tests failed, each on an assertion |
| dod | the `dod_command` with `--rerun` on ef87b6775 | exit code 0; 536 tests in 61 classes, 0 failed, 1 skipped (the fixture with the approved photos) |

The 6 failed tests of A6: 2 of `ReportTypographyTest`, the new test of `ReportComposerGoldenTest`, and one each of `ReportComposerLayoutContractTest`, `PdfTextMeasurerTest` and `AndroidPdfFontMetricsTest`.
The code commit adds one case to the new test: a second room that starts with two photos. The mutant "no gap above a room that starts with two photos" shows that this case can fail.

Mutants, one Gradle run each on the four composer and typography test classes. The unchanged code passed, and the files were put back:

| Mutant | Failed tests |
|---|---|
| a title in regular letters | A1, A2 |
| an item name in regular letters | A1, A2 |
| each English text bold | A1, A2 |
| the old size of a title | 2 of A1 |
| an item name in the style of the text | A2, A3 |
| a status name in the style of the text | A2 |
| no gap | A2 |
| a gap at the top of a page | 4 of A2 |
| no gap above a room that starts with two photos | A2 |
| no gap above a room that starts with an item | A2 |
| the gap not counted against the end of the page | 2 of A2 |
| the composer accepts another font role | A3 |

Guard sweep: the change adds the choice of the bold role, the check for an empty page, and the gap in the comparison with the end of the page. The mutants loosen each one.

Device check, run pages1 on emulator-5580, API 35. The emulator ran from a copy of its data on D:, because C: was almost full.
One start of the emulator made three PDFs. The APK of the code commit has SHA-256 c3cd6f2225f2f50f53cb97401c685efe2dd10d27e7a1973dba4fee35e9842293. Each installed APK had the hash of its file.
"Before" is the same probe on the code of PR 910, from the device check of T3-REPORT-PDF-PHOTO-LEFT.
Two more probes are not committed. The extended probe adds portrait photos, item photos and Chinese notes. The names probe also writes three long, Chinese or emoji room names and four such item names into its own database.
The commit after the code commit changes only this card.

| Row | Before | Candidate | Result |
|---|---|---|---|
| probe | `results=[Made, AlreadyThere]_pages=17` | `results=[Made, AlreadyThere]_pages=17_bytes=145908` | Met |
| extended probe, names probe | 21 pages, not run | 21 pages, 21 pages | Met |
| headings and names, page 3 | 12 points, regular | "Lounge" 16 points and bold, item names 11 points and bold, status and note regular | Met |
| gap above a room in the middle of a page | the room stands close under the note | a clear gap above each such room; the first baseline is 17 to 18 mm below the last one of the room before | Met |
| a room at the top of a page | no gap | no gap | Met |
| signatures, appendix, closing | regular | bold headings, and the appendix keeps two photos on a page | Met |
| long names | not run | they wrap inside the column, no letter is cut, and each heading has a photo or an item below it | Met |
| joined letters U+FB00 to U+FB06, headings and names included | none | none in the three PDFs | Met |
| line breaks, standard and extended probe | | no line wraps in another place | Met |
| own data of the app | | the lists of its files are the same before and after | Met |

A Chinese name in a heading prints in the bold Chinese letters of the platform font, beside the bold English ones. An emoji keeps its colours.
Today the app has no field for the name of a room or an item: they come from the template. In such a heading the PDF stores some Chinese signs as their radical form (11 in the names probe), so a plain search for those words can miss them. This was not compared with the code before the change.
The lane looked at pages 1 to 4 of the standard probe and at pages 9 to 14, 19 and 21 of the names probe. The other pages were compared by their text.
Not proven: a real phone, and a report with real photos.
Captures: `D:/k/ui-verify/T3-REPORT-PDF-HEADINGS/pages1/`.

Size by `git diff --numstat`, the card file not counted: 108 lines.
