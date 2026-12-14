---
id: T3-PDF-TEXT-LINE-BREAK
title: pdfTextLineBreak breaks a text into final lines - a hard line break starts a new line, and each paragraph wraps greedily by word, else by character, never inside a surrogate pair
status: todo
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
