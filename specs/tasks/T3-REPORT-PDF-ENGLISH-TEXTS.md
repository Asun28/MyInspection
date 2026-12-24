---
id: T3-REPORT-PDF-ENGLISH-TEXTS
title: The PDF of a report prints each fixed text in English only
status: merged
depends_on: [T3-REPORT-TEXT-TYPE]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerLayoutContractTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerPaginationTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/content/RemediationLabelsTest.kt
  - specs/tasks/T3-REPORT-PDF-ENGLISH-TEXTS.md
sweep: the whole report test suite ran against the changed composer, and only these four test files have tests that fail
plan_ref: plans/report-language.md
requirements:
  - R1. ReportComposer shall draw the English text of each heading, glossary entry, room label, item label, cover total, remediation, disclaimer and tenant agreement, and no translation of it.
  - R2. ReportComposer shall measure and draw free text, captions and values as before.
forbid:
  - A change to a minimum block height, a font size, a line height or the font
  - A change to TextLanguage or to the mapping from language to font
  - A change to a frozen path or to a file under data/templates/
non_goals:
  - "The lines that join two texts in one run, such as a room status row (T3-REPORT-PDF-ENGLISH-LINES)"
  - "The HTML report (T3-REPORT-HTML-ENGLISH)"
  - "The Chinese texts in the content and in its fingerprint (T3-REPORT-CONTENT-ENGLISH)"
  - "A rename of bilingualRuns"
acceptance:
  - "A1 [R1] ReportComposerGoldenTest - the disclaimer, the tenant agreement and the two cover totals have English runs only, the totals next to each other, and the six golden pages keep each block and position; only the height of the disclaimer changes, from 26 mm to 24 mm (dod)."
  - "A2 [R1][R2] ReportComposerLayoutContractTest - the measurer gets requests in English, original and neutral text and none in Chinese (dod)."
  - "A3 [R1] ReportComposerPaginationTest and RemediationLabelsTest - the label of each chunk, the split of a long remediation and the refusal of a room title that is too tall hold for one English text (dod)."
  - "A4 RED first - the test commit changes only the tests. The DoD exits 1, and the tests of A1, A2 and A3 fail on their assertions, the two tests with a long remediation included; Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.Report*" --tests "nz.myinspection.core.report.content.*" --tests "nz.myinspection.core.report.html.*" --tests "nz.myinspection.core.report.pdf.*" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfReportWriterTest"
dod_exit: 0
dod_assert: every report test passes. With the old composer the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the composer draws the Chinese text instead (A1); it marks the English text as Chinese (A2); it marks it as neutral (A2); it drops the start line of the text (A3); it draws the English text two times (A1)
doc_sync: None after merge.
---

# T3-REPORT-PDF-ENGLISH-TEXTS

## Deliverable
`bilingualRuns` in `ReportComposer.kt` gives the English runs. It is the one place that chooses the text for the PDF.

## Why
Each heading and label of the PDF prints in English and then in Chinese. The ruling of 2026-12-24 allows English only.

## Design notes
- The fixtures of the pagination tests get their height from both texts. They now use longer English texts, so that each test still reaches its page limit, and their comments name the new heights: 3,660 characters instead of 1,860 and 1,800, and a title line of 12 mm instead of 6 mm.
- More room status rows fit on the cover: 58 instead of 56 for the landlord. For a tenant report with 60 rooms all rows fit, so that report has no marker.
- `splitBlock` and `splitItemRow` keep the rule for both languages. A later language needs it.
- The line box depends on the text style and not on the language, so no other number changes.

## Order
- After T3-REPORT-TEXT-TYPE. T3-REPORT-PDF-ENGLISH-LINES changes the same files and comes next.

## Size estimate
A prototype changes 107 lines: `ReportComposer.kt` 9 and the four test files 98.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named report test passes.
