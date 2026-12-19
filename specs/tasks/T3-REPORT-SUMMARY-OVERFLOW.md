---
id: T3-REPORT-SUMMARY-OVERFLOW
title: The PDF summary draws the room status rows that the cover leaves out, so every row of the breakdown is drawn once
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/ReportComposer.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/DocumentPlan.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerPaginationTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportComposerGoldenTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/ReportContentAdapterTest.kt
  - specs/tasks/T3-REPORT-SUMMARY-OVERFLOW.md
sweep: "git grep on aae7fc46 for DocumentBlock subtypes in when expressions. Exhaustive ones: describe and withRuns in ReportComposer.kt, signature in ReportComposerGoldenTest.kt, fields in ReportContentAdapterTest.kt; all are in allow_paths. PdfRenderProgramBuilder draws the textRuns of any TextBearingBlock and has an else branch. :app and e2eTest have no when over DocumentBlock. ReportHtmlRenderer reads ReportContent, not the plan. ReportSourcePurityTest pins the test file list of the package, so the new test goes into ReportComposerPaginationTest.kt."
diagnosis:
  root_cause: "coverBlock stops drawing room status rows at the page budget and appends a marker that sends the reader to the summary. The summary section takes only the adverse items, and CoverBlock.roomStatusCounts is metadata that no renderer draws. So the left-out rows are drawn nowhere."
  same_class: "The cover is the only block that caps a list and points to another section. An image caption elides its own text inside its slot (MAX_CAPTION_LINES) and points nowhere. ReportHtmlRenderer draws the whole breakdown."
requirements:
  - R1. WHEN the cover leaves room status rows out, the composer shall add one RoomStatusCountBlock per left-out row to the summary section, in breakdown order, before the summary adverse rows.
  - R2. A RoomStatusCountBlock shall draw the text that the cover draws for its row, "<roomId> · <status> · <count>", in the BODY style at the full body width.
  - R3. The paginator shall place the RoomStatusCountBlocks as it places other summary blocks, so the rows continue across pages and stay inside the page body.
  - R4. IF the cover draws every row, THEN the composer shall add no RoomStatusCountBlock.
  - R5. The cover shall keep its drawn rows, its elision marker, its one page and its full CoverBlock.roomStatusCounts.
  - R6. The KDoc comments shall state (a) in coverBlock, that it returns the rows it leaves out, in breakdown order; (b) in RoomStatusCountBlock, that the summary draws these rows before its adverse rows.
forbid:
  - A change to a frozen path, to the report projection under report/content/, to the HTML renderer, to the PDF program builder, or to the data hash or semantic fingerprint input
  - A smaller font or line height, a truncated or changed row text, a second cover page, or a removed elision marker (issue 609, stop conditions)
non_goals:
  - "Room labels in place of room ids in the PDF rows; the HTML table already shows labels"
  - "A heading for the left-out rows, or new marker wording; the Chinese marker already names the summary"
  - "The room and item of each remediation in the PDF and HTML closing section (issue 612)"
  - "Streaming HTML output (issue 616)"
acceptance:
  - "A1 [R1][R2][R3] ReportComposerPaginationTest `the cover and the summary draw every room status row once, in order` - for 50, 60 and 200 rooms and both audiences, the PdfTextOp texts hold every breakdown row once, in order; the rows off the cover lie on summary pages; the 200-room rows span pages 3 to 6; nothing overflows; each page has one footer numbered n of N (dod)."
  - "A2 [R1] The same test - the summary adverse rows of the 50 and 200 room reports are drawn unchanged, after the last room status row (dod)."
  - "A3 [R4][R5] The same test - the 50-room cover draws all 50 rows and no marker; at 60 and 200 rooms the marker counts the left-out rows. The tests `a sixty-room property still has exactly one cover on exactly one page` and `no address length can split the cover onto a second page` pass unchanged (dod)."
  - "A4 [R4] ReportComposerGoldenTest passes with one added when branch: the small fixture report keeps its pages and block geometry (dod)."
  - "A5 ReportComposerLayoutContractTest, ReportContentAdapterTest, ReportSourcePurityTest and PdfRenderProgramBuilderTest pass in the same Gradle run (dod)."
  - "A6 [R6] The KDoc of coverBlock makes statement (a), and the KDoc of RoomStatusCountBlock makes statement (b) (reviewer-verified against the diff)."
  - "A7 RED first - with the new test on the base of this card, the DoD exits 1: the 60-room landlord PDF draws 56 of 60 rows. The exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.ReportComposerPaginationTest" --tests "nz.myinspection.core.report.ReportComposerGoldenTest" --tests "nz.myinspection.core.report.ReportComposerLayoutContractTest" --tests "nz.myinspection.core.report.ReportContentAdapterTest" --tests "nz.myinspection.core.report.ReportSourcePurityTest" --tests "nz.myinspection.core.report.pdf.PdfRenderProgramBuilderTest"
dod_exit: 0
dod_assert: ReportComposerPaginationTest passes - for both audiences the drawn PDF text holds every room status row once, in order, the summary carries the rows the cover leaves out before its adverse rows, and a breakdown that fits the cover adds nothing. The five other classes pass.
review_gate: codex {verdict:pass}
budget: 133
hygiene: R4 mutants, each must fail a named test of ReportComposerPaginationTest - the cover returns no left-out rows (A1); it returns one drawn row again (A1); a breakdown that fits still repeats its last row (A3); the adverse rows precede the left-out rows (A2); only the landlord summary gets the rows (A1); a left-out row draws no text (A1); the cover marker is removed (A3, also the sixty-room test)
doc_sync: None after merge.
---

# T3-REPORT-SUMMARY-OVERFLOW

## Deliverable
The PDF summary draws the room status rows that the cover leaves out, so the PDF draws every row of the breakdown once.
New: `RoomStatusCountBlock` in `DocumentPlan.kt`. `coverBlock` returns its left-out rows with the cover block.

## Why
Issue #609. The cover of a 60-room report draws 56 room status rows and the marker `… 4 more rows / 另有 4 行见摘要`.
The marker sends the reader to the summary, but the summary draws only adverse items.
The HTML report draws all 60 rows, and the PDF draws 56. The PDF program builder draws only text runs, so `CoverBlock.roomStatusCounts` never reaches the page.

## Design notes
- `coverBlock` draws the same rows and the same marker as before. It returns the rows it leaves out, in breakdown order.
- Each left-out row is one `RoomStatusCountBlock`. Its fields equal its drawn text, and a one-line row never splits.
- The rows open the summary section, before the adverse rows, as the HTML table precedes the adverse list. `startSection` keeps the section title with the first row.
- A row is as tall as its text plus the 2 mm gap of `sized`: 6 mm at the 4 mm test line, 8 mm at the default 6 mm BODY line.
- A report whose breakdown fits the cover gets the same plan as before. ReportComposerGoldenTest pins that plan.
- The composer reads `ReportContent` and writes only the plan. The projection, the data hash and the fingerprint do not change.
- Issue #612 changes `remediationBlock` and the closing section in the same `ReportComposer.kt`. The two cards do not run in parallel.

## Size estimate
All additions and deletions of the fix diff count toward the 133-line budget of issue #609, in every file the diff changes.
The card is registered on master before the run, so its creation is not part of the fix diff. An edit to the card during the run counts.
A prototype on aae7fc46 changes 122 lines: 11 in `DocumentPlan.kt`, 34 in `ReportComposer.kt`, 75 in `ReportComposerPaginationTest.kt`, and 1 each in `ReportComposerGoldenTest.kt` and `ReportContentAdapterTest.kt`.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the six classes passes.

## Attempt evidence
Run of 2026-12-19 in the card worktree on master 6dac0130.
- RED (A7): with the new test only (commit 7bd662c0), the DoD exits 1. 87 tests run, 1 fails: `60 rooms, LANDLORD: a row is missing, repeated or out of order`; the drawn rows end at `room-56 · GOOD · 1`.
- GREEN: the DoD exits 0. 87 of 87 tests pass in the six classes.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | `the cover and the summary draw every room status row once, in order` | pass |
| A2 | the same test, adverse row assertions | pass |
| A3 | the same test, and the sixty-room and address-length cover tests | pass |
| A4 | ReportComposerGoldenTest, 9 tests | pass |
| A5 | ReportComposerLayoutContractTest, ReportContentAdapterTest, ReportSourcePurityTest, PdfRenderProgramBuilderTest | pass |
| A6 | KDoc of `coverBlock` and of `RoomStatusCountBlock` in the diff | reviewer |
| A7 | RED run above | exit 1 |

Guard sweep. Each mutant ran alone against ReportComposerPaginationTest, and its file was restored and compared by SHA-256.

| Mutant | Change | Failing test |
| --- | --- | --- |
| M1 | the cover returns no left-out rows | `the cover and the summary draw every room status row once, in order` (A1) |
| M2 | the cover returns one drawn row again | A1 |
| M3 | a breakdown that fits still repeats its last row | A1, A3 |
| M4 | the adverse rows precede the left-out rows | A1, A2 |
| M5 | only the landlord summary gets the rows | A1 |
| M6 | a left-out row draws no text | A1 |
| M7 | the cover marker is removed | A3 and `a sixty-room property still has exactly one cover on exactly one page` |

## PR summary

### What
The PDF summary draws the room status rows that the cover leaves out. The PDF now draws every breakdown row once.

### Why / Intent
Issue #609: the cover of a 60-room report drew 56 rows and sent the reader to the summary. The summary drew none of the other 4.

### How / Behaviour
`coverBlock` returns the rows it leaves out. Each row becomes one `RoomStatusCountBlock` before the summary adverse rows, with the cover text.

### System impact
The report composer and the document plan only. The projection, the HTML renderer, the PDF program builder and the data hash do not change.

### Security
Not applicable: no new input and no new data in the report.

### Tests and review
ReportComposerPaginationTest gains one test for 50, 60 and 200 rooms and both audiences. Seven mutants each fail a named test.

### Risk
Low. A report whose breakdown fits the cover gets the same plan, and the golden test pins it.

### Ownership
Card T3-REPORT-SUMMARY-OVERFLOW, issue #609.

### Docs
None.
