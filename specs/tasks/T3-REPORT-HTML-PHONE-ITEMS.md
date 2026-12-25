---
id: T3-REPORT-HTML-PHONE-ITEMS
title: On a phone the HTML report prints each item as a block, with whole words in its name and its photos in the width of the page
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/ReportHtmlStylesheet.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStylesheetTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlRendererTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStreamTest.kt
  - specs/tasks/T3-REPORT-HTML-PHONE-ITEMS.md
plan_ref: plans/report-look.md
sweep: "On dc7a1815, git grep under android for item-table, item-row, ITEM_TABLE and ITEM_ROW: ReportHtmlStylesheet.kt holds every rule, and ReportHtmlRenderer.kt emits the classes. The style hash is pinned in ReportHtmlRendererTest.kt, and the bytes of four documents in ReportHtmlStreamTest.kt."
requirements:
  - R1. The stylesheet shall not let the column of the item names become narrower than the longest word of a name in it, also with text at 200 percent on a phone.
  - R2. WHILE the screen is at most 40rem wide, the stylesheet shall show each item as a block - its name beside its status, then its notes, then its photos, each of the two in the full width of the page.
  - R3. WHILE the screen is wider than 40rem, the stylesheet shall keep the four columns and give the photos of an item at least 14rem.
  - R4. The stylesheet shall keep the print layout of the item table as it is.
forbid:
  - A change to ReportHtmlRenderer.kt, to the text or the order of the document, or to the semantic fingerprint
  - A rule that hides an item, a status, a note or a photo
  - A change to a test other than those that the acceptance list names, or to a frozen path
non_goals:
  - "A larger form of a photo or a photo appendix in the HTML: docs/adr/0007-report-interchange.md leaves it out"
  - "The PDF, and the words of the report"
acceptance:
  - "A1 [R1] ReportHtmlStylesheetTest, headings and status words keep their words, and on a phone the status column has room for a short one - the selector is .item-table th in place of .item-table thead th (dod)."
  - "A2 [R2] ReportHtmlStylesheetTest, on a phone an item is a block, and its notes and photos take the width of the page - new (dod)."
  - "A3 [R3][R4] ReportHtmlStylesheetTest, the photos of an item keep 14rem beside the other columns, but not on a phone or on paper - new (dod)."
  - "A4 [R1][R2][R3][R4] ReportHtmlRendererTest and ReportHtmlStreamTest pass with the style hash and the four digests of section Digests (dod)."
  - "A5 The other tests of the report packages pass without a change, ReportContentProjectorTest with its two pinned fingerprints among them (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit changes only the three test files. The tests of A1, A2, A3 and A4 fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.*"
dod_exit: 0
dod_assert: every test of the report packages passes, ReportHtmlStylesheetTest, ReportHtmlRendererTest and ReportHtmlStreamTest among them. Without the change of ReportHtmlStylesheet.kt the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - the item names keep the rule anywhere (A1); the row keeps four columns on a phone (A2); notes and photos stay in one column (A2); the name column has no smallest width on a phone (A2); the caption stays a table caption on a phone (A2); no minimum width beside the other columns (A3); 14rem on a phone (A3); 14rem on paper (A3)
doc_sync: None after merge.
---

# T3-REPORT-HTML-PHONE-ITEMS

## Deliverable
Measured with headless Chrome on a report with 13 item photos and made-up data (`routine-landlord.html`):

| Screen | Value | Today | With this card |
|---|---|---|---|
| 390 px | width of the cell with the item name | 57 to 104 px | 219 to 302 px |
| 390 px | words broken in the middle | 50 | 0 |
| 390 px | width of an item photo | 74 to 113 px | 320 px |
| 360 px, text at 200 percent | words broken in the middle | 351 | 4, each `NOT_APPLICABLE` |
| 1280 px | width of an item photo | 136 to 320 px | 245 to 320 px |

## Why
On a phone the item table shares 390 px among four columns. The report has `overflow-wrap: anywhere`, so a column can shrink to one character. "Walls & ceiling condition" prints as "Walls & ceilin g condi tion". The photos of an item, which are the evidence, print as wide as a thumbnail.

## Decisions
- `break-word` in place of `anywhere` for each `th` of the table, and `min-content` as the smallest width of the name column on a phone. The column then never becomes narrower than its longest word. The status gives way first: with text at 200 percent a long status such as `NOT_APPLICABLE` breaks.
- At 40rem and below, the row is a grid of two columns: name and status. Notes and photos span both. The breakpoint is the one that the stylesheet has.
- Beside the other columns the photos keep at least 14rem, the width that the gallery already names for one photo. If the table then needs more than the page, it scrolls inside its own box, as today.
- Print resets the minimum width, because its table has four equal columns.

## Digests
`ReportHtmlRendererTest` pins the hash of the stylesheet, and `ReportHtmlStreamTest` the first 16 hex digits of the SHA-256 of four documents. The new values come from the old documents, in which only the stylesheet and its hash were replaced. No application code made the replacement.

| Value | Old | New |
|---|---|---|
| style | `6cw+0h8DF3WSwfrjzfK6+eHQJInclkv+gZOy1uG0bIs=` | `ze3B4m2oo7apGohqWKUTgphta2kwEvsqQ/No1XH/aAA=` |
| case 0 | b89187c60183f5db | 8b7be41e033533bc |
| case 1 | 33f0c0e56ef22e69 | 176b13d0ab3c3b91 |
| case 2 | 3c6f7fcc6a156fd9 | fca4013298630e49 |
| case 3 | 22e312ef4da8940b | 7634cfca4b694fca |

IF T3-REPORT-SIGNATURE-LINES merged first, THEN the lane takes the values from the table with both cards in section Digests of that card.

## Not proven
Only Chrome was used, no Safari and no phone. A screen reader was not used: `display: grid` on a table row can take the table role away in some browsers. The document already shows the table as a block today.

## Order
It waits for no card. It shares its four files with T3-REPORT-SIGNATURE-LINES, so the two do not run side by side. No other open card names one of the files.

## Drafting evidence
Runs of 2026-12-25 with the Kotlin 2.4.10 compiler and TestNG, without Gradle, on dc7a1815, all test classes of the report packages except the database readers.
- RED, the tests alone: 5 tests failed on their assertions, 186 passed.
- GREEN, the prototype: 191 of 191 passed.
- Mutants: each of the 8 mutants of `hygiene` fails its named test, and the control run is green.
- Not run: the `dod_command` with Gradle.

## Size estimate
A prototype changes 41 lines by `git diff --numstat`, added/deleted: `ReportHtmlStylesheet.kt` 13/3, `ReportHtmlStylesheetTest.kt` 18/1, `ReportHtmlStreamTest.kt` 2/2, `ReportHtmlRendererTest.kt` 1/1.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the report packages passes.
