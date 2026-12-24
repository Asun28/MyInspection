---
id: T3-REPORT-HTML-STATUS-WIDTH
title: The item table of the HTML report keeps each heading and each short status on one line from 360 to 1600 px, and an unused colour goes
status: merged
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/ReportHtmlStylesheet.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlRendererTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStreamTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStylesheetTest.kt
  - specs/tasks/T3-REPORT-HTML-STATUS-WIDTH.md
plan_ref: plans/report-language.md
sweep: "On df603323, git grep -n 'item-status' under android finds ReportHtmlStylesheet.kt, HtmlClass.kt and tests. git grep -n -e '--muted' finds the four palettes of ReportHtmlStylesheet.kt and two lines of ReportHtmlStylesheetTest.kt, and no rule that reads it. The style digest stands in ReportHtmlRendererTest.kt, and the file digests stand in ReportHtmlStreamTest.kt."
diagnosis: "Issue #813: .report sets overflow-wrap: anywhere. With it a cell can become as narrow as one letter, so a long note takes the width of the Status column and GOOD breaks into G, O, O, D."
requirements:
  - R1. In the item table, the stylesheet shall let the words of a heading and of a status count for the smallest width of their column.
  - R2. WHILE the window is at most 40rem wide, the stylesheet shall give the Status column at least 4rem and let a longer status word break.
  - R3. Each colour of the four palettes shall have a rule that reads it, so --muted goes.
  - R4. The HTML files shall change only in their stylesheet and in its digest in the policy.
forbid:
  - A change to ReportHtmlRenderer.kt, HtmlClass.kt, the content security policy, the escaping or the picture budget
  - A new expected digest that was read from a failing test instead of derived from the old bytes
  - A change to a frozen path or to a file under data/templates/
non_goals:
  - "The words of a status: NOT_APPLICABLE stays as it is printed today"
  - "A new layout of the table on a phone, for example one block for each item"
  - "The table with the counts of the summary: its headings and status words stand on one line at the six widths today"
  - "The PDF report"
acceptance:
  - "A1 [R1][R2] ReportHtmlStylesheetTest - the rule for .item-table thead th and .item-status has overflow-wrap: break-word. Inside the media rule for 40rem, .item-status has min-width: 4rem and overflow-wrap: anywhere (dod)."
  - "A2 [R3] ReportHtmlStylesheetTest - each colour that a palette declares is read by a rule (dod)."
  - "A3 [R4] ReportHtmlRendererTest and ReportHtmlStreamTest - the policy holds the style digest, and the four files have the digests, of section Digests (dod)."
  - "A4 [R4] The new digests come from a script that imports no application code: it changes the stylesheet and the policy in the bytes of the old files. Attempt evidence holds its output (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit changes only the three test files. The two new tests, the policy test and the digest test fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.html.*"
dod_exit: 0
dod_assert: every test of the html package passes. With the old stylesheet the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - no rule for the status (A1); no rule for the headings (A1); no rule for a phone (A1); the rule for a phone has no smallest width (A1); one palette keeps --muted (A2)
doc_sync: None after merge.
---

# T3-REPORT-HTML-STATUS-WIDTH

## Deliverable
Two rules in `ReportHtmlStylesheet.kt`. The colour `--muted` goes from its four palettes.
In the item table each heading and each short status, such as `GOOD`, stands on one line on a phone, a tablet and a desktop.

## Why
Issue #813. At 412 px each status took four lines, at 1000 px two. A phone opens a shared HTML file, so this is the usual view.

## Design notes
- `break-word` still breaks a word that does not fit. It differs from `anywhere` in one point: the whole word counts for the smallest width of the column.
- The fix of the issue without the rule for a phone was measured too. With `NOT_APPLICABLE` at 360 px it made the Item column 47 px wide, and the table grew from 1273 to 1939 px. So a long status breaks on a phone.
- 4rem holds `GOOD`, `POOR` and `FAIR` with the padding of the cell. It does not hold `NOT_APPLICABLE`.
- `40rem` is the width of the media rule that the stylesheet has. It has no second limit.
- The two lines for `--muted` in the test of the contrast go, because the colour goes. That test keeps each colour that a rule reads.

## Digests
| Value | Old | New |
|---|---|---|
| Style | `6v8B/kn0i3VcOJJzTeTcAutX8Gzcahd6ipo7ohjhmhg=` | `6cw+0h8DF3WSwfrjzfK6+eHQJInclkv+gZOy1uG0bIs=` |
| File 1 | `cab7aa6b83e5d674` | `7159157ace1d3a90` |
| File 2 | `04d804299a9c60d5` | `c69ca8471ae8b2d0` |
| File 3 | `b7c89981207e7c82` | `ee728b340a815d08` |
| File 4 | `5983a5d1e8208e5c` | `77f76a72b9758573` |

The files stand in the order of `ReportHtmlStreamTest`. Derivation:
1. Write the four files with the old renderer and compare them with the old digests.
2. In the bytes of each file, apply the changes of the stylesheet as text replacements. Each must occur exactly as often as the script expects.
3. Take the SHA-256 of the new `style` text in base64 and put it into the policy of the file.
4. Take the SHA-256 of the whole file and its first 16 characters.

The new values hold for the exact text of the prototype. IF the lane writes a rule differently, THEN it derives the values again in this way.

## Measured
Headless Edge, 2026-12-24. The landlord file and the tenant file of `ReportHtmlStreamTest`, unchanged, each in a frame of the width.

| Width in px | Lines of GOOD and POOR | Table height, landlord | Table height, tenant |
|---|---|---|---|
| 360 | 4 to 1 | 929 to 778 | 515 to 413 |
| 412 | 4 to 1 (POOR of the tenant: 2 to 1) | 855 to 684 | 467 to 364 |
| 768 | 2 to 1 | 529 to 480 | 335 to 309 |
| 1000 | 2 to 1 | 431 to 406 | 286 to 261 |
| 1280 | 1 | 355, no change | 235, no change |
| 1600 | 1 | 355, no change | 235, no change |

- The page gets no horizontal scroll bar at any of these widths, before and after. The table does not scroll in its own box either.
- Copies with longer item names, a real note and other status words: `NOT_APPLICABLE` took 8, 7, 4 and 3 lines at 360, 412, 768 and 1000 px. It takes 3, 3, 1 and 1.
- The table with the counts of the summary was measured with the new stylesheet: one line for each heading and status at the six widths. No rule of this card reaches it. With text at 200 percent and 360 px its words break, as before.
- Print: the PDF of the landlord file, the tenant file and a copy with `NOT_APPLICABLE` is byte-identical before and after, without its dates.

The cost, on a phone with longer item names:
- The Item column gets narrower: 144 to 90 px at 360 px, and 173 to 120 px at 412 px.
- Four words of the item names break there at 360 px, before it was one. At 412 px three break, before none did.
- The table is still shorter: 1247 to 1127 px, and 1096 to 922 px.
- With text at 200 percent and 360 px, the table scrolls 192 px in its own box. Before, it did not scroll and `GOOD` took four lines. The page does not scroll.

## Not proven
Other browsers, other fonts and a real phone were not measured. The tests of the DoD read the text of the stylesheet and drive no browser.

## Order
No todo card changes one of these files.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler and TestNG, without Gradle. The `dod_command` was not run.
- RED, the tests alone: 4 tests failed on their assertions, the four of A5. The other 32 tests of those classes passed.
- GREEN, the prototype: 53 of 53 tests of five classes of the html package passed. The app wrote the four derived files byte for byte.
- Mutants: 5 of 5 failed their named test, and the unchanged control passed.

## Size estimate
A prototype changes 34 lines by `git diff --numstat`, added/deleted: `ReportHtmlStylesheet.kt` 7/4, `ReportHtmlRendererTest.kt` 1/1, `ReportHtmlStreamTest.kt` 2/2, `ReportHtmlStylesheetTest.kt` 15/2.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the html package passes.
