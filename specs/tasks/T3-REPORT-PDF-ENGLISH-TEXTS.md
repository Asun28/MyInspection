---
id: T3-REPORT-PDF-ENGLISH-TEXTS
title: The PDF of a report prints each fixed text in English only
status: todo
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

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ReportComposerGoldenTest`: `fixed inspection produces the golden six-page layout tree`, `closing tail pins exact disclaimer supplement and audience-specific blocks` and `the cover draws labelled totals and ISO-8601 times rather than epoch milliseconds` | Pass. Mutant M5 fails all three, and M1 fails the last two. |
| A2 | `ReportComposerLayoutContractTest`: `composer forwards every language but Chinese to the measurer and carries its accepted snapshot` and `known fixture requests keep their independent language at every entry` | Pass. Mutants M2 and M3 fail both. |
| A3 | `ReportComposerPaginationTest`: `a long dictated note and six photos are each drawn once across the chunks`, `a section title is grouped with the first chunk of an oversized first block` and `a room opening too tall for one page fails loudly instead of stranding its heading`; `RemediationLabelsTest`: both tests | Pass. Mutant M4 fails `the cover and the summary draw every room status row once, in order`. |
| A4 | The `dod_command` on the test commit 76ef1792, which changes only the four test files | Exit 1, 178 core tests, 15 failed, each on an assertion. The messages are below. |

Messages of the RED run, shortened (`...`):
- `RemediationLabelsTest`
  - `a long label with markup characters wraps, is escaped in HTML and is drawn once when the block splits`: `the long remediation was refused: ... has a bilingual pair measuring 250mm, over the 247mm available`
  - `moving a remediation to the other bedroom moves its drawn room, in list order, in both landlord formats`: `expected [[[Replace carpet, Bedroom 1 ...]]] but found [[[Replace carpet, 更换地毯, Bedroom 1 ...]]]`
- `ReportComposerGoldenTest`
  - `closing tail pins exact disclaimer supplement and audience-specific blocks`: `tail contract differs for LANDLORD`
  - `fixed inspection produces the golden six-page layout tree`: `expected [[[cover@15:100, footer@272:10], ...` with `disclaimer@59:24`
  - `the cover draws labelled totals and ISO-8601 times rather than epoch milliseconds`: `cover does not draw the two totals: ...|Adverse items: 1|不利项：1|Pending remediation: 1|待处理：1|...`
- `ReportComposerLayoutContractTest`
  - `composer forwards every language but Chinese to the measurer and carries its accepted snapshot`: `expected [[EN, ORIGINAL, NEUTRAL]] but found [[EN, ZH, ORIGINAL, NEUTRAL]]`
  - `default profile places two worst case appendix photographs on one page`: `expected [254] but found [256]`
- `ReportComposerPaginationTest`
  - `a long dictated note and six photos are each drawn once across the chunks`: `chunk 0 does not carry the item's label expected [[Carpet]] but found [[Carpet, 地毯]]`
  - `a measurer that cannot draw an appendix page is refused, naming both styles and both values`: `the refusal for a taller heading than caption never mentions '258mm'`
  - `a room opening too tall for one page fails loudly instead of stranding its heading`: `the refusal never mentions 'room title room-kitchen'`
  - `a section title is grouped with the first chunk of an oversized first block`: `the long remediation was refused: ... has a bilingual pair measuring 490mm, over the 247mm available`
  - `injected text measurement expands a wrapped item row without overflowing the page`: `expected [154] but found [158]`
  - `room heading and first row move together when remaining space is too small`: `expected [[EN]] but found [[EN, ZH]]`
  - `room opening uses its reduced budget only for the first item chunk`: `room opening fixture must compose successfully`
  - `the cover and the summary draw every room status row once, in order`: `expected [[..., 60 rooms, LANDLORD: 58 on the cover, [3], 60 rooms, TENANT: 60 on the cover, [], ...`

The `dod_command` with the implementation (88deab99): exit 0, 178 core tests and 2 app tests, 0 failed, 0 skipped.

Mutants M1 to M5 of `bilingualRuns` ran in one Gradle run beside an unchanged copy that passed its 65 tests. Each one failed named tests:
- M1 the composer draws the Chinese text instead: 10 tests, the disclaimer and the cover totals of A1 included.
- M2 it marks the English text as Chinese: 7 tests, both tests of A2 included.
- M3 it marks the English text as neutral: 9 tests, both tests of A2 included.
- M4 it drops the start line of the text: 3 tests of `ReportComposerPaginationTest`.
- M5 it draws the English text two times: 14 tests, the three tests of A1 included.

The change adds no guard.

Changed lines without the card file: 113 (`ReportComposer.kt` 9 and the four test files 104). The budget is 120.
