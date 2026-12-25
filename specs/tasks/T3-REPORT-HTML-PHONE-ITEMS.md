---
id: T3-REPORT-HTML-PHONE-ITEMS
title: On a phone the HTML report prints each item as a block, with whole words in its name and its notes and photos below it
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
sweep: "On dc7a1815, git grep under android for item-table, item-row, ITEM_TABLE and ITEM_ROW: ReportHtmlStylesheet.kt holds every rule, and ReportHtmlRenderer.kt emits the classes. The style hash is pinned in ReportHtmlRendererTest.kt, and the bytes of four documents in ReportHtmlStreamTest.kt. git grep for 40rem: the media rule of the stylesheet, and ReportHtmlStylesheetTest.kt."
requirements:
  - R1. The stylesheet shall not let the column of the item names become narrower than the longest word of a name in it, also with text at 200 percent on a phone.
  - R2. WHILE the screen is at most 47rem wide, the stylesheet shall show each item as a block - its name beside its status, then its notes, then the area of its photos, each of the two in the full width.
  - R3. WHILE the screen is wider than 47rem, the stylesheet shall keep the four columns and give the photos of an item at least 14rem.
  - R4. The stylesheet shall keep the print layout of the item table as it is.
forbid:
  - A change to ReportHtmlRenderer.kt, to the text or the order of the document, or to the semantic fingerprint
  - A rule that hides an item, a status, a note or a photo
  - A change to a test other than those that the acceptance list names, or to a frozen path
non_goals:
  - "A larger form of a photo or a photo appendix in the HTML: docs/adr/0007-report-interchange.md leaves it out"
  - "The PDF, and the words of the report"
acceptance:
  - "A1 [R1] ReportHtmlStylesheetTest, headings and status words keep their words, and on a phone the status column has room for a short one - the selector is .item-table th in place of .item-table thead th, and the media rule has 47rem in place of 40rem (dod)."
  - "A2 [R2] ReportHtmlStylesheetTest, on a phone an item is a block, and its notes and photo area take the full width - new. In phone and enlarged text keep relative sizing and scrollable evidence, the media rule has 47rem in place of 40rem and nothing else changes (dod)."
  - "A3 [R3][R4] ReportHtmlStylesheetTest, the photos of an item keep 14rem beside the other columns, but not on a phone or on paper - new (dod)."
  - "A4 [R1][R2][R3][R4] ReportHtmlRendererTest and ReportHtmlStreamTest pass with the style hash and the four digests of section Digests, or with those that the lane derived by its steps (dod)."
  - "A5 The other tests of the report packages pass without a change, ReportContentProjectorTest with its two pinned fingerprints among them (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit changes only the three test files. The tests of A1, A2, A3 and A4 fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.*"
dod_exit: 0
dod_assert: every test of the report packages passes, ReportHtmlStylesheetTest, ReportHtmlRendererTest and ReportHtmlStreamTest among them. Without the change of ReportHtmlStylesheet.kt the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the named test - the item names keep the rule anywhere (A1); the row keeps four columns on a phone (A2); notes and photos stay in one column (A2); the name column has no smallest width on a phone (A2); the caption stays a table caption on a phone (A2); the block form ends at 40rem (A2); no minimum width beside the other columns (A3); 14rem on a phone (A3); 14rem on paper (A3)
doc_sync: None after merge.
---

# T3-REPORT-HTML-PHONE-ITEMS

## Deliverable
Measured with headless Chrome on a report with 13 item photos and made-up data (`routine-landlord.html`):

| Screen | Value | Today | With this card |
|---|---|---|---|
| 390 px | width of the cell with the item name | 57 to 104 px | 219 to 302 px |
| 390 px | words of the item table broken in the middle | 50 | 0 |
| 390 px | width of an item photo | 74 to 113 px | 320 px |
| 360 px, text at 200 percent | words of the item table broken in the middle | 351 | 4, each `NOT_APPLICABLE` |
| 645 px | words of the item table broken in the middle | 10 | 0 |
| 768 px | words of the item table broken in the middle | 6 | 0 |
| 768 px | width of an item photo | 96 to 240 px | 228 to 277 px |
| 1280 px | width of an item photo | 136 to 320 px | 245 to 320 px |

## Why
On a phone the item table shares 390 px among four columns. The report has `overflow-wrap: anywhere`, so a column can shrink to one character. "Walls & ceiling condition" prints as "Walls & ceilin g condi tion". The photos of an item, which are the evidence, print as wide as a thumbnail.

## Decisions
- `break-word` in place of `anywhere` for each `th` of the table, and `min-content` as the smallest width of the name column on a phone. The column then never becomes narrower than its longest word. The status gives way first: with text at 200 percent a long status such as `NOT_APPLICABLE` breaks.
- At 47rem and below, the row is a grid of two columns: name and status. The notes and the area of the photos span both. One photo keeps its limit of 20rem.
- The caption, the head and the body of the table are blocks there, so that the rows take the full width.
- The one media rule for narrow screens moves from 40rem to 47rem (752 px). With 40rem, the photos beside the notes would break 24 words of the notes at 645 px. Such words break up to 705 px. At 768 px and 1280 px the wider rule changes nothing.
- Its cost: from 641 to 752 px the facts at the top of the report also stand one below the other. The whole page is still shorter there, 15,131 in place of 16,865 px at 641 px.
- Beside the other columns the photos keep at least 14rem, the width that the gallery already names for one photo. If the table then needs more than the page, it scrolls inside its own box, as today.
- Print resets the minimum width, because its table has four equal columns.

## Stylesheet
The change of `ReportHtmlStylesheet.kt` in the prototype, without its comment. The lane also adds the item names and the block form to the KDoc above `css`. The KDoc is not part of the hash. `...` marks lines that stay.

```diff
         .${HtmlClass.ITEM_ROW.cssName} { background: var(--paper); }
-        .${HtmlClass.ITEM_TABLE.cssName} thead th, .${HtmlClass.ITEM_STATUS.cssName} { overflow-wrap: break-word; }
+        .${HtmlClass.ITEM_TABLE.cssName} th, .${HtmlClass.ITEM_STATUS.cssName} { overflow-wrap: break-word; }
         .${HtmlClass.ITEM_STATUS.cssName} {
...
         }
+        .${HtmlClass.ITEM_ROW.cssName} .${HtmlClass.EVIDENCE_GALLERY.cssName} { min-width: 14rem; }
         .${HtmlClass.EVIDENCE_FIGURE.cssName} { margin: 0; width: 100%; max-width: 20rem; }
...

-        @media screen and (max-width: 40rem) {
+        @media screen and (max-width: 47rem) {
           .${HtmlClass.REPORT.cssName} { padding: 0.75rem; }
...
           .${HtmlClass.ITEM_STATUS.cssName} { min-width: 4rem; overflow-wrap: anywhere; }
+          .${HtmlClass.ITEM_TABLE.cssName} caption, .${HtmlClass.ITEM_TABLE.cssName} thead, .${HtmlClass.ITEM_TABLE.cssName} tbody { display: block; }
+          .${HtmlClass.ITEM_TABLE.cssName} thead tr { display: flex; flex-wrap: wrap; }
+          .${HtmlClass.ITEM_ROW.cssName} { display: grid; grid-template-columns: minmax(min-content, 1fr) auto; }
+          .${HtmlClass.ITEM_ROW.cssName} td:nth-child(n + 3) { grid-column: 1 / -1; border: 0; padding-block: 0; }
+          .${HtmlClass.ITEM_ROW.cssName} .${HtmlClass.EVIDENCE_GALLERY.cssName} { min-width: 0; }
+          .${HtmlClass.ITEM_NOTE.cssName}, .${HtmlClass.ITEM_WEAR.cssName}, .${HtmlClass.ITEM_ROW.cssName} .${HtmlClass.EVIDENCE_GALLERY.cssName} { margin-block: 0.5rem; }
         }
...
           .${HtmlClass.ITEM_TABLE.cssName} th, .${HtmlClass.ITEM_TABLE.cssName} td { width: 25%; padding: 0.35rem; }
-          .${HtmlClass.EVIDENCE_GALLERY.cssName} { display: block; }
+          .${HtmlClass.EVIDENCE_GALLERY.cssName}, .${HtmlClass.ITEM_ROW.cssName} .${HtmlClass.EVIDENCE_GALLERY.cssName} { display: block; min-width: 0; }
           .${HtmlClass.EVIDENCE_FIGURE.cssName} { break-inside: avoid; margin-block: 0.5rem; }
```

## Digests
`ReportHtmlRendererTest` pins the hash of the stylesheet, and `ReportHtmlStreamTest` the first 16 hex digits of the SHA-256 of four documents. The new values come from the old documents, in which only the stylesheet and its hash were replaced. No application code made the replacement.
The new values hold for the exact text of section Stylesheet. IF the lane writes a rule differently, THEN it derives them again with the four steps in `T3-REPORT-HTML-STATUS-WIDTH.md`, never from a failing test, and records them in Attempt evidence.

| Value | Old | New |
|---|---|---|
| style | `6cw+0h8DF3WSwfrjzfK6+eHQJInclkv+gZOy1uG0bIs=` | `Hd0w4K9+6VdVvO2R0sEx9rIFHyJ4zW2QfNr1qlpoIzk=` |
| case 0 | b89187c60183f5db | 36fe43019176c810 |
| case 1 | 33f0c0e56ef22e69 | 7f7fcbacf890b672 |
| case 2 | 3c6f7fcc6a156fd9 | 00f5428c8c1a37d4 |
| case 3 | 22e312ef4da8940b | 59072f48a6fb4f11 |

## Not proven
Only Chrome was used, no Safari and no phone.
From 753 px on, the narrowest notes column has room for a word of about 95 px. A longer one, such as a web address, breaks there. A screen reader was not used: `display: grid` on a table row can take the table role away in some browsers. The document already shows the table as a block today.

## Order
It waits for no card. T3-REPORT-SIGNATURE-LINES changes the same four files and waits for this card. Each other open card that names one of them waits for T3-REPORT-SIGNATURE-LINES.

## Drafting evidence
Runs of 2026-12-25 on c947137c. RED, GREEN and the mutants ran with the Kotlin 2.4.10 compiler and TestNG, on all test classes of the report packages except the database readers.
- RED, the tests alone: 6 tests failed on their assertions, 185 passed.
- GREEN, the prototype: 191 of 191 passed. The four documents and both fingerprint texts that the prototype writes are equal to the derived ones, byte for byte.
- Mutants: each of the 9 mutants of `hygiene` fails its named test, and the control run is green.
- `dod_command` with Gradle on the prototype: exit code 0, 441 tests, 0 failed, 0 skipped.

## Size estimate
A prototype changes 48 lines by `git diff --numstat`, added/deleted: `ReportHtmlStylesheet.kt` 15/4, `ReportHtmlStylesheetTest.kt` 20/3, `ReportHtmlStreamTest.kt` 2/2, `ReportHtmlRendererTest.kt` 1/1.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the report packages passes.

## Attempt evidence
Runs of 2026-12-25 on base 24a3ab3b2. The test commit is 2dbdfe741 and the code commit 532d973ff.

| Item | Proof | Result |
|---|---|---|
| A1 | `ReportHtmlStylesheetTest`, headings and status words keep their words, and on a phone the status column has room for a short one | passes; mutant M1 fails it |
| A2 | `ReportHtmlStylesheetTest`, on a phone an item is a block, and its notes and photo area take the full width; and phone and enlarged text keep relative sizing and scrollable evidence | both pass; mutants M2 to M6 and M10 fail the first, M6 also the second |
| A3 | `ReportHtmlStylesheetTest`, the photos of an item keep 14rem beside the other columns, but not on a phone or on paper | passes; mutants M7 to M9 fail it |
| A4 | `ReportHtmlRendererTest` and `ReportHtmlStreamTest` with the values of section Digests | pass |
| A5 | the `dod_command` on 532d973ff | exit code 0, 442 tests, 0 failed, 0 skipped |
| A6 | the `dod_command` on 2dbdfe741, which changes only the three test files | exit code 1, 442 tests, 6 failed on assertions, the tests of A1 to A4 |

Digests: a script without application code applied the diff of section Stylesheet to the stylesheet of master and put the result into the four old documents. It gave the five old and the five new values of section Digests. The stylesheet of 532d973ff equals that text.

Mutants, one Gradle run, unchanged control green, 10 of 10 killed: M1 the item names keep the rule `anywhere`; M2 the row keeps four columns on a phone; M3 notes and photos stay in one column; M4 the name column has no smallest width on a phone; M5 the caption stays a table caption on a phone; M6 the block form ends at 40rem; M7 no minimum width beside the other columns; M8 14rem on a phone; M9 14rem on paper; M10 the full width starts at the photos, not at the notes.

Headless Chrome with `routine-landlord.html`, with the stylesheet text of 532d973ff:
- The values of section Deliverable came out again at 390, 645, 768 and 1280 px, and at 360 px with text at 200 percent.
- With a scroll bar of 15 px beside the page, 345 px are left. With text at 200 percent, 6 words of the item table break there, `GOOD` among them. No item name breaks.
- The printed PDF of 18 pages is byte-identical before and after, without its dates and its id.
- The pictures at 360, 390, 700, 768 and 1280 px were looked at: no text or photo is cut or covered.
