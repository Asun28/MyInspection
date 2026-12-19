---
id: T3-REPORT-HTML-STREAM
title: The HTML renderer appends the report to a caller's Appendable in document order, with the bytes that render returns
status: todo
depends_on: [T3-REPORT-REMEDIATION-LABELS]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/html/ReportHtmlRenderer.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/html/ReportHtmlStreamTest.kt
  - specs/tasks/T3-REPORT-HTML-STREAM.md
requirements:
  - R1. ReportHtmlRenderer shall provide renderTo(content, out), which appends to the Appendable out the characters that render returns for the same content, image port and bounds.
  - R2. render shall return the UTF-8 bytes it returned on the base of this card, for both audiences, both photo scopes, import provenance, missing pictures, the image bounds and each picture length modulo 3.
  - R3. WHEN renderTo asks the image port for a picture, it shall already have appended every document character up to and including the line of that picture's figure start tag.
  - R4. IF an append to out throws, THEN renderTo shall rethrow that exception unchanged, ask the image port for no later picture and leave out unclosed.
  - R5. WHEN renderTo embeds a picture, it shall append the Base64 text in pieces shorter than 65,536 characters, each of whole 3-byte groups except the last piece.
  - R6. WHEN renderTo writes the landlord report of twelve 2 MiB pictures to a counting sink, its median allocation on the test JVM shall be at most half that of render.
  - R7. The KDoc of renderTo shall state (a) it appends what render returns, in order; (b) a picture is read after the text before its figure; (c) a failed append propagates and stops reads; (d) out stays open.
forbid:
  - A new dependency or a change to a frozen path (issue 616)
  - A copy of the whole document held by renderTo, or output bytes that differ from the base (issue 616, stop conditions)
non_goals:
  - "The temporary file, close and reopen, byte checks and receipt of an HTML export, and every caller of renderTo (T3-REPORT-EXPORT-CORE)"
  - "A streaming image port; ReportImageSource still returns one picture as one byte array, of at most 2 MiB under the default HtmlImageBounds"
  - "Android peak memory or crash rate; the allocation check measures the test JVM only (issue 616)"
  - "Streaming PDF output"
acceptance:
  - "A1 [R1][R2][R5] ReportHtmlStreamTest `renderTo and render give the bytes of the base for each audience, photo scope, missing picture and bound` - four documents: landlord with private photos and import provenance, tenant, landlord without pictures, landlord under HtmlImageBounds(4, 6). Pictures of 6,144, 6,145 and 6,146 bytes span two pieces or more and cover each remainder modulo 3. Both SHA-256 digests, of renderTo into a digest sink and of render, start with the 16 hex digits recorded on the base (dod)."
  - "A2 [R3] ReportHtmlStreamTest `each picture is read only after everything before its figure reached the sink` - the sink keeps no text. At each port read, its length equals the offset after that figure's start tag line in render. Its final length equals that of render (dod)."
  - "A3 [R4] ReportHtmlStreamTest `a failed write reaches the caller at once, no later picture is read and the sink stays open` - an IOException thrown inside the Base64 text of the first picture reaches the caller as the same instance. The port was asked once. The sink was not closed (dod)."
  - "A4 [R5][R6] ReportHtmlStreamTest `twelve 2 MiB pictures stream with at most half the allocation of render and no append of 65,536 characters` - ThreadMXBean medians of five runs after two warm-up runs. No append reaches 65,536 characters (dod)."
  - "A5 [R5] In figure, each Base64 encode call takes at most 3,072 bytes. The loop holds no Base64 string of the whole picture (reviewer-verified against the diff)."
  - "A6 ReportHtmlRendererTest and ReportHtmlStylesheetTest pass unchanged in the same Gradle run (dod)."
  - "A7 [R7] The KDoc of renderTo states R7 (a) to (d) (reviewer-verified against the diff)."
  - "A8 RED first - the new test runs on the base of this card, with renderTo stubbed as out.append(render(content)). The DoD exits 1 on failing assertions of A2, A3 and A4. Attempt evidence holds the exit code, the messages and the base commit of the four digests."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.html.ReportHtmlStreamTest" --tests "nz.myinspection.core.report.html.ReportHtmlRendererTest" --tests "nz.myinspection.core.report.html.ReportHtmlStylesheetTest"
dod_exit: 0
dod_assert: ReportHtmlStreamTest passes. renderTo and render give the bytes of the base for four documents. Each picture is read after the text before it reached a sink that keeps no text. A failed write propagates, stops reads and leaves the sink open. Twelve 2 MiB pictures stream with at most half the allocation of render, and no append reaches 65,536 characters. The two other classes pass unchanged.
review_gate: codex {verdict:pass}
budget: 135
hygiene: R4 mutants, each must fail a named test of ReportHtmlStreamTest. M1 a 3,073-byte piece pads inside a picture (A1). M2 no piece pads (A1). M3 renderTo builds the whole document first (A2, A3, A4). M4 one 3 MiB piece carries a picture whole (A4). M5 renderTo swallows the write failure (A3). M6 renderTo closes a Closeable out (A3). M7 the port is asked for every room photo first (A2, A3). M8 render drops the final line break (A1, A2). M9 a picture is read before its figure start tag (A2).
doc_sync: None after merge.
---

# T3-REPORT-HTML-STREAM

## Deliverable
The HTML renderer appends the report to a caller's `Appendable` in document order, with the bytes that `render` returns.
New: `ReportHtmlRenderer.renderTo(content, out)` and `ReportHtmlStreamTest`. `render` stays and returns the same bytes.
This card implements issue #616.

## Why
Issue #616: the large-picture HTML report is built whole in memory.
On origin/master 19fe0373, `Document` collects the whole text in a `StringBuilder` and returns it as one `String` (`ReportHtmlRenderer.kt:35-67`).
`figure` builds the whole Base64 string of each picture and one line that holds it (`ReportHtmlRenderer.kt:186-197`).
At the default bounds, 12 pictures of 2 MiB make a document of 33,569,115 characters.
On 19fe0373, one `render` of that report allocates 375,496,496 B by median on Temurin 17. The issue measured 375,496,528 B.

## Design notes
- `render` passes a `StringBuilder` to `renderTo`, so both entry points share one serializer.
- `Document` takes the `Appendable`. Every section already writes through `line`, so no section changes.
- `figure` appends the `<img` start, then the Base64 pieces, then the rest of the line.
- A piece is 3,072 bytes: 1,024 whole groups, 4,096 characters and no padding. Only the last piece of a picture can be shorter, so only it can pad.
- So the pieces join to the one Base64 encoding of the picture.
- The image port does not change. One picture is still one byte array, of at most 2 MiB under the default `HtmlImageBounds`.
- `renderTo` catches nothing. A failed append ends the document, and no later picture is read.
- `renderTo` never closes `out`. The export task owns the file and deletes a partial one (T3-REPORT-EXPORT-CORE, A2 and A4).
- The four digests are a golden check: `render` must not change by one byte.
- The lane records the four digests on its own base with a temporary test that prints them. It deletes that test before RED.
- A later card updates the golden digests only for an approved output change, after a review of the expected byte differences.
- The allocation check reads `com.sun.management.ThreadMXBean`. Temurin 17 provides it on this machine and in CI. It measures the test JVM, not an Android device.
- The test JVM has the Gradle default heap of 512 MiB. The twelve-picture test passed within it in under 1 s.

## Sequencing
T3-REPORT-REMEDIATION-LABELS (issue #612) changes `ReportHtmlRenderer.kt` first.
Its one hunk adds the location paragraph in `closing()`, at line 256 on 19fe0373.
This card has three hunks in that file, with line numbers on 19fe0373:
- lines 30-45: `render`, the new `renderTo`, the `Document` header and the head of `build()`;
- line 67: the `return` of `build()`;
- lines 195-196: the `<img` line of `figure()`.
A three-way merge of the two prototypes of `ReportHtmlRenderer.kt` has no conflict and keeps both changes. The two cards share no other file.
After that card lands, the three landlord documents of A1 hold its location paragraph. So the lane records the four digests on its own base, not on 19fe0373.
On 19fe0373 plus the prototype of that card, the three landlord digests of A1 change, and the tenant digest does not.
With both prototypes and digests recorded on that base, the DoD classes of both cards pass.
The lane records the digests, RED and the DoD after T3-REPORT-REMEDIATION-LABELS lands.
T3-REPORT-EXPORT-CORE (todo) writes, closes, reopens and checks each artifact (its A2). It can write the HTML through `renderTo`.
This card adds no caller of `renderTo` and changes no file of that card. Their allow_paths do not overlap.

## Size estimate
A prototype on origin/master 19fe0373 changes 133 lines: 24 in `ReportHtmlRenderer.kt` and 109 in the new test.
The budget of 135 is the fix budget of issue #616. It counts the added and deleted lines of every file in the fix diff.
Register this card before implementation. A later edit of this card in the fix diff counts toward the budget.
IF the card PR exceeds 135 added plus deleted lines across all files, THEN the lane stops before ship and reports.
The lane makes room for concise run records by tightening the new tests while preserving every acceptance assertion and every required mutant kill.
The acceptance table keeps one row per acceptance item and records evidence from this run.
About 15 added lines is a planning estimate; the actual whole-PR diff determines whether the cap is met.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the three classes passes.

## Attempt evidence
Prototype of 2026-12-19 in a scratch worktree on origin/master 19fe0373, without T3-REPORT-REMEDIATION-LABELS:
- Base digests: a temporary test printed the four render digests on 19fe0373. It also printed the twelve-picture render allocation: 375,496,496 B by median of five runs.
- RED, without renderTo: exit 1 in 18 s. The compiler reported `Unresolved reference 'renderTo'` four times.
- RED, behavioural: renderTo stubbed as `out.append(render(content))`. Exit 1 in 12 s. A1 passed, and three tests failed on assertions:
  - A2: `expected [[8541, 18380, 26824]] but found [[0, 0, 0]]`;
  - A3: `a picture was read after the failed write expected [1] but found [3]`;
  - A4: `renderTo allocated 375496224 B, render 375496224 B`.
- GREEN, the DoD on the prototype: exit 0. ReportHtmlStreamTest 4/4, ReportHtmlRendererTest 24/24, ReportHtmlStylesheetTest 5/5. The twelve-picture test took 0.803 s.
- The same DoD with `--rerun-tasks --no-build-cache` also passed, so no result came from the build cache. The twelve-picture test took 0.488 s.
- Allocation on the prototype, median of five runs: renderTo 92,950,088 B, render 344,321,776 B. renderTo allocates 24.8 % of the base render. The longest append was 4,226 characters.
- Combined: on 19fe0373 plus the T3-REPORT-REMEDIATION-LABELS prototype, the landlord digests became `5f4323765c98ac81`, `1bd9b939d02bb77a` and `04c2c33527846e9f`. The tenant digest stayed `d717a6b36e4a4c43`.
- With both prototypes and those digests, the DoD classes of both cards passed: 4, 24, 5, 2, 8, 9, 30 and 8 tests.

| Mutant | Change | Failing test |
| --- | --- | --- |
| M1 | a piece of 3,073 bytes, so a picture pads inside its Base64 text | `renderTo and render give the bytes of the base ...` |
| M2 | no piece carries padding | `renderTo and render give the bytes of the base ...` |
| M3 | renderTo builds the whole document first and appends it at the end | the order, failure and twelve-picture tests |
| M4 | one piece of 3 MiB, so a picture goes out as one Base64 string | `twelve 2 MiB pictures stream ...`: an append of 2,796,204 characters |
| M5 | renderTo swallows the write failure | `a failed write reaches the caller at once ...` |
| M6 | renderTo closes an out that is Closeable | `a failed write reaches the caller at once ...` |
| M7 | the port is asked for every room photo before the document | the order and failure tests |
| M8 | render drops the final line break | the bytes and order tests |
| M9 | a picture is read before its figure start tag is written | `each picture is read only after everything before its figure reached the sink` |

Each mutant ran alone, with ReportHtmlStreamTest only. Its file was restored and compared by SHA-256. A control rewrite kept the SHA-256, and an identity mutant ran 4/4 green.
The runner stops on a failed control or restore. It fails on a skipped pattern, a missing result file or a survivor. Its last line read `declared 9, executed 9, killed 9`.

Lane run of 2026-12-19 on master 2fc94e9b, which holds T3-REPORT-REMEDIATION-LABELS (RED f03d1f72, GREEN 8d48f53b):
| Item | Proof | Result |
| --- | --- | --- |
| A1 | the bytes test | A temporary test printed the base digests `5f4323765c98ac81`, `d717a6b36e4a4c43`, `1bd9b939d02bb77a` and `04c2c33527846e9f` on 2fc94e9b. RED and GREEN pass. |
| A2 | the order test | RED: `expected [[8541, 18380, 26824]] but found [[0, 0, 0]]`. GREEN passes. |
| A3 | the failure test | RED: `a picture was read after the failed write expected [1] but found [3]`. GREEN passes. |
| A4 | the twelve-picture test | RED: `renderTo allocated 375497488 B, render 375497488 B`. GREEN passes. Base render: 375,497,760 B by median. |
| A5 | `figure` in the diff | 3,072-byte pieces, each encoded alone. No Base64 string of the whole picture. |
| A6 | the DoD | GREEN: ReportHtmlRendererTest 24/24 and ReportHtmlStylesheetTest 5/5 in the same run. |
| A7 | KDoc of `renderTo` | It states R7 (a) to (d). |
| A8 | the DoD on RED | Exit 1: 33 tests, 3 failed (A2, A3, A4). GREEN DoD: exit 0. Mutants rerun on GREEN: `declared 9, executed 9, killed 9`. |

## PR summary

### What
The HTML renderer can append the report to a caller's `Appendable` in document order. `render` returns the same bytes as before.

### Why / Intent
Issue #616: a report with twelve 2 MiB pictures was built as one string of 33.5 million characters before anyone could write it.

### How / Behaviour
`renderTo(content, out)` writes each section as before and each picture's Base64 in 4,096-character pieces. `render` is a `StringBuilder` passed to `renderTo`.

### System impact
No caller changes. The export of the HTML file stays with T3-REPORT-EXPORT-CORE.

### Security
No new input. Escaping, the CSP and the stylesheet hash do not change, and the bytes match the base.

### Tests and review
`ReportHtmlStreamTest` has 4 tests. Nine mutants each fail a named test.

### Risk
Low.

### Ownership
Card T3-REPORT-HTML-STREAM, issue #616.

### Docs
None.
