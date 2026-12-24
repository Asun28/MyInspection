---
id: T3-REPORT-PDF-ENGLISH-LINES
title: The joined lines of the report PDF are English, and only free text can hold Chinese
status: merged
depends_on: [T3-REPORT-PDF-ENGLISH-TEXTS]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportModel.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerLayoutContractTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerPaginationTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/content/RemediationLabelsTest.kt
  - specs/tasks/T3-REPORT-PDF-ENGLISH-LINES.md
sweep: a search for Chinese characters in ReportComposer.kt and for these lines in the report tests found one product file and four test files; ReportModel.kt holds comments that name two languages
plan_ref: plans/report-language.md
requirements:
  - R1. ReportComposer shall draw the room status rows, the marker for left-out rows, the summary rows, the location of a remediation and the import source with English labels only.
  - R2. ReportComposer shall name a fixed text, and not a bilingual pair, when it refuses a block that is too tall.
forbid:
  - A change to a minimum block height, a font size, a line height or the font
  - A change to a frozen path or to a file under data/templates/
non_goals:
  - "The HTML report (T3-REPORT-HTML-ENGLISH)"
  - "A new English wording: each line keeps the English words that it has"
acceptance:
  - "A1 [R1] ReportComposerPaginationTest - an imported report with 70 rooms, left-out rows, an adverse item and a remediation draws no Chinese character outside free text, for each audience, and the import source reads as five English lines with their values (dod)."
  - "A2 [R1] ReportComposerPaginationTest and RemediationLabelsTest - the status rows, the summary rows and the location read Room 1 · POOR · 1, Room 1 · Wall · POOR and Bedroom 1 · Carpet (dod)."
  - "A3 [R2] ReportComposerPaginationTest - the refusal of a remediation that is taller than a page says that a fixed text is never split across pages, and the refusal of such an item label names a label (dod)."
  - "A4 RED first - the test commit changes only the tests. The DoD exits 1, and the tests of A1, A2 and A3 fail on their assertions; Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.Report*" --tests "nz.myinspection.core.report.content.*" --tests "nz.myinspection.core.report.html.*" --tests "nz.myinspection.core.report.pdf.*" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfReportWriterTest"
dod_exit: 0
dod_assert: every report test passes. With the old composer the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - one of these prints both texts again: the room status row, the marker, the summary row, the location of a remediation, one label of the import source (A1); one label of the import source goes, or two of its lines are joined (A1); the room status row loses its status (A2); the refusal of an item label names a bilingual label (A3)
doc_sync: None after merge.
---

# T3-REPORT-PDF-ENGLISH-LINES

## Deliverable
Nine line texts and two refusal messages of `ReportComposer.kt` in English, and the comments that still name two printed languages.

## Why
These lines join both texts in one neutral run, so the change of `bilingualRuns` does not reach them.

## Design notes
- With 70 rooms the cover leaves out rows for both audiences; with 60 rooms the tenant report has no marker.
- The test of A1 reads each drawn run and leaves out only the runs with the language ORIGINAL, which hold what the user typed.
- The Chinese labels of the import source stand only in these strings. The HTML renderer has its own labels with its own Chinese words, and they stay in its code.

## Order
- After T3-REPORT-PDF-ENGLISH-TEXTS. T3-REPORT-HTML-ENGLISH changes `RemediationLabelsTest.kt` too and comes next.

## Size estimate
A prototype changes 101 lines: `ReportComposer.kt` 32, `ReportModel.kt` 6 and the four test files 63.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named report test passes.
