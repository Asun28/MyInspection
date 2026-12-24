---
id: T3-REPORT-PDF-ENGLISH-LINES
title: The joined lines of the report PDF are English, and only free text can hold Chinese
status: todo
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

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportComposerPaginationTest`: `a report draws Chinese only in the texts that the user typed` | Pass for each audience. Mutants M1 to M7 fail it. |
| A2 | `ReportComposerPaginationTest`: `summary rows draw the labels of their own room and item, never the ids` and `the cover and the summary draw every room status row once, in order`; `RemediationLabelsTest`: both tests | Pass. Mutants M1, M3 and M8 fail the first two, and M4 fails both tests of `RemediationLabelsTest`. |
| A3 | `ReportComposerPaginationTest`: `a fixed text taller than the body is refused rather than split across pages` and `an item label taller than the body is refused as a label` | Pass. Mutant M10 fails the first and M9 the second. |
| A4 | The `dod_command` on the test commit 22e72111, which changes only the four test files | Exit 1, 180 core tests, 11 failed, each on an assertion. The messages are below. |

Messages of the RED run, shortened (`...`):
- `ReportComposerPaginationTest`
  - `a report draws Chinese only in the texts that the user typed`: `LANDLORD expected [[]] but found [[Room 1 / 房间 1 · GOOD · 1, ..., … 12 more rows / 另有 12 行见摘要, ..., Room 2 · Wall / 房间 2 · 墙面 · POOR, Source SHA-256 / 源文件 SHA-256: aaa..., Normalized manifest / 归一化清单: bbb..., Mapping receipt / 映射回执: ccc..., Extractor / 提取器: extractor-1, Source report date / 源报告日期: 2026-03-01, Room 2 · Wall / 房间 2 · 墙面]]`
  - `summary rows draw the labels of their own room and item, never the ids`: `POOR in room 1, LANDLORD expected [[Room 1 · POOR · 1, Room 2 · GOOD · 1, Room 1 · Wall · POOR]] but found [[Room 1 / 房间 1 · POOR · 1, ...`
  - `the cover and the summary draw every room status row once, in order`: `50 rooms, LANDLORD: a row is missing, repeated or out of order expected [[Room 1 · GOOD · 1, ...`
  - `a fixed text taller than the body is refused rather than split across pages`: `expected the fixed-text refusal, got: remediation for item-poor has a bilingual pair measuring 334mm, over the 247mm available; an en/zh pair is never split across pages`
  - `an item label taller than the body is refused as a label`: `expected the label refusal, got: item item-good has a bilingual label measuring 322mm, over the 195mm available`
  - `an individually oversized summary line is refused rather than placed beyond the body`: `Expected an exception of class java.lang.IllegalArgumentException to be thrown, but was completed successfully ...`
- `RemediationLabelsTest`
  - `a long label with markup characters wraps, is escaped in HTML and is drawn once when the block splits`: `expected [Bedroom <2> & "Annex" www... · Carpet] but found [...`
  - `moving a remediation to the other bedroom moves its drawn room, in list order, in both landlord formats`: `expected [[[Replace carpet, Bedroom 1 · Carpet, HIGH]]] but found [[[Replace carpet, Bedroom 1 · Carpet / 卧室 1 · 地毯, HIGH]]]`
- `ReportComposerGoldenTest`
  - `the cover draws labelled totals and ISO-8601 times rather than epoch milliseconds`: `the room breakdown is not drawn: ...|Kitchen / Lounge / 厨房 / 客厅 · GOOD · 1|...`
- `ReportComposerLayoutContractTest`
  - `height reserve validates its own metric`: `reserve: fixed request is absent`
  - `known fixture requests keep their independent language at every entry`: `missing fixed request: MeasureRequest(text=… 2 more rows, language=NEUTRAL, style=BODY, widthMm=180)`

The `dod_command` with the implementation (12554d13): exit 0, 180 core tests and 2 app tests, 0 failed, 0 skipped.

Mutants M1 to M10 of `ReportComposer.kt` ran in one Gradle run beside an unchanged copy that passed its 67 tests. Each one failed named tests:
- M1 the room status row prints both texts again: 4 tests, the test of A1 included.
- M2 the marker prints both texts again: 4 tests, the test of A1 included.
- M3 the summary row prints both texts again: 4 tests, the test of A1 included.
- M4 the location of a remediation prints both texts again: 3 tests, the test of A1 included.
- M5 the label `Mapping receipt` prints both texts again: the test of A1.
- M6 the label `Extractor` goes: the test of A1.
- M7 the lines `Extractor` and `Source report date` are joined: the test of A1.
- M8 the room status row loses its status: 3 tests, the first two tests of A2 included.
- M9 the refusal of an item label names a bilingual label: the second test of A3.
- M10 the refusal of a remediation names an en/zh pair: the first test of A3.

The change adds no guard.

Changed lines without the card file: 103 (`ReportComposer.kt` 32, `ReportModel.kt` 6 and the four test files 65). The budget is 120.
