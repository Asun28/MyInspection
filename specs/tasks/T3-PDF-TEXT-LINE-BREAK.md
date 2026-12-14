---
id: T3-PDF-TEXT-LINE-BREAK
title: pdfTextLineBreak breaks a text into final lines - a hard line break starts a new line, and each paragraph wraps greedily by word, else by character, never inside a surrogate pair
status: merged
depends_on: []
parallelizable_with: [T3-PDF-FONT-ASSET, T3-PDF-TEXT-LINE-BOX]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/PdfTextLineBreak.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfTextLineBreakTest.kt
  - specs/tasks/T3-PDF-TEXT-LINE-BREAK.md
plan_ref: plans/pdf-android-text-measurer.md
requirements:
  - R1. WHEN the text holds CR LF, CR or LF, pdfTextLineBreak shall end the paragraph there and start the next paragraph on a new line.
  - R2. IF a paragraph is empty, THEN pdfTextLineBreak shall give it one line that holds a single space.
  - R3. WHEN a paragraph holds a tab, pdfTextLineBreak shall treat the tab as one space.
  - R4. WHEN the fit count of a remainder equals its length, pdfTextLineBreak shall return that remainder as the last line of its paragraph.
  - R5. WHEN the fit count n of a remainder is smaller than its length, pdfTextLineBreak shall end the line at the last space at an index from 1 to n and drop that space.
  - R6. IF a remainder has no space at an index from 1 to n, THEN pdfTextLineBreak shall end the line after n characters, or after n - 1 when character n is the high half of a surrogate pair.
  - R7. WHEN pdfTextLineBreak asks for a fit count, it shall offer the whole remainder of the paragraph, which holds no line break and no tab.
  - R8. IF the text is empty, a fit count is outside 1 to the remainder length, or no whole character fits, THEN pdfTextLineBreak shall throw IllegalArgumentException.
forbid:
  - Inspecting the language or the script of the text, or choosing a font role from it
  - A new dependency, ICU or java.text.BreakIterator
  - An empty line in the result (MeasuredText refuses one)
non_goals:
  - Other control characters; they reach the fit count unchanged
  - Combining sequences, hyphenation, justification and tail ellipsis
  - Glyph bounds and the line box (T3-PDF-TEXT-LINE-BOX); the port and the profile binding (T3-PDF-METRICS-MEASURER)
acceptance:
  - "A1 [R4, R6] PdfTextLineBreakTest - with a column six characters wide, xxxxxx stays one line and xxxxxxx breaks into xxxxxx and x (dod)."
  - "A2 [R5] aaaa bbbb gives aaaa and bbbb; aa bb cc dd gives aa bb and cc dd; aaaaaa bb, with the space at index 6, gives aaaaaa and bb (dod)."
  - "A3 [R6] abcdefgh gives abcdef and gh; seven CJK characters give six and one; abcdefg hij gives abcdef and g hij (dod)."
  - "A4 [R1] ab LF cd CR LF ef CR gh gives ab, cd, ef and gh; aaaa bbbb LF cc gives aaaa, bbbb and cc (dod)."
  - "A5 [R2] a LF LF b gives a, a single space and b; a LF gives a and a single space (dod)."
  - "A6 [R3] a TAB b gives a b; aaaa TAB bbbb gives aaaa and bbbb (dod)."
  - "A7 [R6, R8] abcde, an emoji surrogate pair and f give abcde and the pair with f; a fit count of 1 for the pair alone is refused (dod)."
  - "A8 [R7] Breaking aaaa bbbb cc TAB x LF d offers the fit count aaaa bbbb cc x, then bbbb cc x, then cc x, then d (dod)."
  - "A9 [R8] Empty text, a fit count of 2 and a fit count of 0 for the text a are refused (dod)."
  - "A10 RED first - with PdfTextLineBreakTest added and a skeleton on base that returns the whole text as one line, the DoD exits 1 because each of the nine tests fails on an assertion; the exit code and the failing assertions are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfTextLineBreakTest"
dod_exit: 0
dod_assert: PdfTextLineBreakTest passes - hard line breaks start new lines, an empty paragraph is one single-space line, a tab is a space, a line ends at the last space that fits or after the last character that fits, a surrogate pair stays whole, each remainder is offered whole, and bad input is refused. On base with the skeleton each test fails on an assertion.
review_gate: codex {verdict:pass}
budget: 125
hygiene: R4 mutants, each must fail a named test of PdfTextLineBreakTest - M1 break at the first space that fits (last-space test); M2 keep the dropped space (last-space test); M3 search for the space before index n only (last-space test); M4 drop the fit-count range check (refusal test, on the count 2); M5 drop the surrogate-pair step back (surrogate test); M6 drop an empty paragraph (empty-paragraph test); M7 keep tabs (tab test); M8 split paragraphs at LF only (hard-break test)
doc_sync: TASK-BOARD row
---

# T3-PDF-TEXT-LINE-BREAK

## Deliverable
The line-break rule of the PDF text measurer: new internal `pdfTextLineBreak` in `app/export/pdf/PdfTextLineBreak.kt`, with `PdfTextLineBreakTest`.

## Why
One of five cards split from `T3-PDF-ANDROID-TEXT-MEASURER` (plan `plans/pdf-android-text-measurer.md`).
Multi-line text is already input: ADR-0007 line 50 joins imported summary paragraphs with one newline into one note.
R1 to R3, R5 and R6 record the owner's answer to Q2 of the plan, "Yes, as recommended" (2026-12-14, session 462b5ede-134c-4cb5-9979-2899f1eac675).
A hard break (CR LF, CR, LF) starts a new line, an empty paragraph is a one-space line, and a tab is a space.
A line breaks greedily at the last space that fits, else after the last character that fits, and a surrogate pair is never split.

## Design notes
- The function is pure. The measurer passes `fitCount` as a closure over its port, font role, size and column width in points.
- On a device the count comes from `Paint.breakText`, which counts UTF-16 characters whose advance fits the width.
- Paragraphs come from `String.lines()`, which splits at CR LF, LF and CR. A trailing line break gives a last single-space line.
- An empty paragraph becomes one space, not an empty line: `MeasuredText` refuses an empty line. The space has no ink, so T3-PDF-TEXT-LINE-BOX accepts its null bounds. `TextRun` and `PdfTextOp` hold the line unchanged and set no text rule.
- CJK text has no spaces, so it breaks after the last character that fits. English text breaks between words.
- A space at index 0 is not a break, so no line is empty. Only the space at the break is dropped.

## Size estimate
Measured sketch on master 865af669 (`git diff --numstat`): `PdfTextLineBreak.kt` 30 added, `PdfTextLineBreakTest.kt` 68 added.
Total 98; budget 125, at least 125% of the sketch.
On the sketch the DoD exits 0 with 9 tests. With the skeleton of A10 on base, the 9 tests fail on assertions.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfTextLineBreakTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.

## PR summary
### What
New internal `pdfTextLineBreak` in `:app` file `export/pdf/PdfTextLineBreak.kt`, with `PdfTextLineBreakTest`.
### Why / Intent
One of five cards split from `T3-PDF-ANDROID-TEXT-MEASURER` (plan `plans/pdf-android-text-measurer.md`). R1 to R3, R5 and R6 record the owner's answer to Q2 of the plan.
### How / Behaviour
CR LF, CR and LF each start a new line. An empty paragraph becomes one line that holds a single space. A tab counts as one space.
The function offers each remainder of a paragraph to the fit count. A line ends at the last space from index 1 to n, and that space is dropped.
Else the line ends after n characters, or after n - 1 when character n is the high half of a surrogate pair.
Empty text, a fit count outside 1 to the remainder length and a fit that leaves no whole character are refused.
### System impact
One new source file and one new test file in `:app`. No change to `:core`, `MeasuredText`, `ReportComposer` or `PdfTextOp`. Nothing calls the function yet; T3-PDF-METRICS-MEASURER does.
### Security
No new input surface. The function is pure and reads no file, network or platform state.
### Tests and review
Nine JVM tests cover A1 to A9. The RED skeleton failed all nine on assertions. The eight card mutants and eight guard loosenings each fail a named test. R3 review is by Codex.
### Risk
Low. The fit count on a device comes from `Paint.breakText`, which T3-PDF-ANDROID-FONT-METRICS adds.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T3-PDF-TEXT-LINE-BREAK.
### Docs
No document changes. The plan defers the TASK-BOARD rows to the closure of T3-PDF-ANDROID-FONT-METRICS.

## Attempt evidence
All runs use the card DoD in worktree `D:/wt/MyInspection/T3-PDF-TEXT-LINE-BREAK`. The column is six characters wide (`minOf(length, 6)`).

| Item | Proof | Result |
| --- | --- | --- |
| A1 | `a line ends at the column width and not before`: xxxxxx gives [xxxxxx]; xxxxxxx gives [xxxxxx, x] | pass |
| A2 | `a line ends at the last space that fits and that space is dropped`: [aaaa, bbbb]; [aa bb, cc dd]; aaaaaa bb gives [aaaaaa, bb]; guard assertion: aaaaaa followed by a space gives [aaaaaa] | pass |
| A3 | `a remainder without a space that fits breaks after the last character that fits`: [abcdef, gh]; seven CJK characters give six and one; [abcdef, g hij]; guard assertion: a space at index 0 is no break, so " abcdefg" gives [" abcde", fg] | pass |
| A4 | `a hard line break starts a new line and each paragraph breaks on its own`: ab LF cd CR LF ef CR gh gives [ab, cd, ef, gh]; aaaa bbbb LF cc gives [aaaa, bbbb, cc] | pass |
| A5 | `an empty paragraph becomes one line holding a single space`: a LF LF b gives [a, " ", b]; a LF gives [a, " "] | pass |
| A6 | `a tab counts as one space`: a TAB b gives [a b]; aaaa TAB bbbb gives [aaaa, bbbb] | pass |
| A7 | `a break never splits a surrogate pair`: abcde, U+1F600 and f give [abcde, U+1F600 f]; the pair alone with a fit count of 1 is refused; guard assertion: a lone high surrogate "\uD83D" before f is no pair, so the line ends after it | pass |
| A8 | `each remainder of a paragraph is offered whole, without a line break or a tab`: offered [aaaa bbbb cc x, bbbb cc x, cc x, d] | pass |
| A9 | `empty text and a fit count outside the remainder are refused`: "", a with a count of 2, a with a count of 0 | pass |
| A10 | RED commit c3472946 on base 3efbef53, skeleton returns `listOf(text)`: DoD exit 1, `tests="9" failures="9" errors="0"`, every failure a `java.lang.AssertionError`, for example `expected [[abcde, U+1F600 f]] but found [[abcde U+1F600 f]]` and `Expected an exception of class java.lang.IllegalArgumentException ... completed successfully` | pass |
| DoD | GREEN commit 28a8721c: exit 0, `TEST-nz.myinspection.app.export.pdf.PdfTextLineBreakTest.xml` reports `tests=9 skipped=0 failures=0 errors=0` | pass |
| Size | 109 added lines, 0 deleted, outside this card file: `PdfTextLineBreak.kt` 35, `PdfTextLineBreakTest.kt` 74. Budget 125 | pass |
| Hygiene | Each mutant ran alone under the DoD on 28a8721c; every run has a new test-result timestamp, so no result came from cache. The source SHA-256 afdf8d63 matched before and after the batch. M1 first space that fits: exit 1, `a line ends at the last space ...` fails. M2 keep the dropped space: exit 1, 3 tests fail, the last-space test among them. M3 search before index n only: exit 1, the last-space test fails. M4 drop the fit-count range check: exit 1, `empty text and a fit count outside the remainder are refused` fails. M5 drop the surrogate step back: exit 1, `a break never splits a surrogate pair` fails. M6 drop an empty paragraph: exit 1, `an empty paragraph becomes ...` fails. M7 keep tabs: exit 1, `a tab counts as one space` and the remainder test fail. M8 split at LF only: exit 1, `a hard line break starts a new line ...` fails | pass |
| Guards | Each loosening ran alone under the DoD in the same batch. G1 drop the empty-text check: exit 1, refusal test fails. G2 accept a fit count of 0: exit 1, refusal test fails. G3 drop the upper bound: exit 1, refusal test fails. G4 drop the whole-remainder return: exit 1, 8 tests fail. G5 break at a space at index 0: exit 1, the A3 test fails. G6 drop the return on an empty remainder after a dropped space: exit 1, the A2 test fails. G7 step back on any high surrogate: exit 1, the surrogate test fails. G8 drop the whole-character check: exit 1, the surrogate test fails (the loop never ends and the test JVM reports `OutOfMemoryError` instead of `IllegalArgumentException`). No guard is equivalent | pass |
