---
id: T3-REPORT-PDF-HEADINGS
title: The headings, the room names and the item names of the PDF are bold, a heading is larger than the text, and a new room stands apart from the room before it
status: merged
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
