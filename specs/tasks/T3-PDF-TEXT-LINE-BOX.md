---
id: T3-PDF-TEXT-LINE-BOX
title: pdfTextLineBox unites zero with the glyph bounds of every final line of a request, centres that range in the line box, and refuses a range taller than the box
status: todo
depends_on: [T3-PDF-TEXT-METRICS-OPS]
parallelizable_with: [T3-PDF-FONT-ASSET, T3-PDF-TEXT-LINE-BREAK]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/PdfTextLineBox.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfTextLineBoxTest.kt
  - specs/tasks/T3-PDF-TEXT-LINE-BOX.md
plan_ref: plans/pdf-android-text-measurer.md
requirements:
  - R1. WHEN pdfTextLineBox receives one bounds entry per final line of a request and the line-box height H, it shall return top = min(0, tops), bottom = max(0, bottoms) and baseline = (H - bottom - top) / 2.
  - R2. IF bottom minus top of the united range exceeds H, THEN pdfTextLineBox shall throw IllegalArgumentException, also when each line alone fits H.
  - R3. IF a bounds entry has a top or a bottom that is not finite, or a top greater than its bottom, THEN pdfTextLineBox shall throw IllegalArgumentException.
  - R4. IF a line has a null bounds entry and is not blank, THEN pdfTextLineBox shall throw IllegalArgumentException; a blank line with a null entry adds nothing to the range.
  - R5. IF the lines are empty or the bounds list size differs from the number of lines, THEN pdfTextLineBox shall throw IllegalArgumentException.
forbid:
  - A tolerance on the line-box check, a change of font size or line height, a dropped line, or a baseline per line
  - A change to ReportTypography, TextMetricSnapshot, MeasuredText, ReportComposer or the PdfTextOp builder
non_goals:
  - Line breaking (T3-PDF-TEXT-LINE-BREAK), the measurer and its port (T3-PDF-METRICS-MEASURER), Paint and Typeface (T3-PDF-ANDROID-FONT-METRICS)
  - A larger DEFAULT line box for accented capitals; ADR-0007 line 135 keeps DEFAULT and refuses such a TITLE line
acceptance:
  - "A1 [R1] PdfTextLineBoxTest - bounds (-8,1), (-10,2) and (-9,3) in a 17pt box give top -10, bottom 3 and baseline 12; a range wholly above or below the baseline still includes 0 (dod)."
  - "A2 [R2] Bounds (-12,1) and (-2,3) each fit a 14pt box alone and are refused together; a range of exactly 14pt fits with baseline 11, and a range of 15pt is refused (dod)."
  - "A3 [R3] A NaN or infinite top or bottom, and the inverted bounds (3,-3), are refused (dod)."
  - "A4 [R4] A blank line with null bounds adds nothing to the range of a non-blank line; an all-blank request gives top 0, bottom 0 and baseline H/2; a null entry for x or for a zero-width space is refused (dod)."
  - "A5 [R5] Two lines with one bounds entry, and an empty request, are refused (dod)."
  - "A6 RED first - with PdfTextLineBoxTest added and a skeleton on base whose function returns (0, 0, 0), the DoD exits 1 because each of the eight tests fails on an assertion; the exit code and the failing assertions are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfTextLineBoxTest"
dod_exit: 0
dod_assert: PdfTextLineBoxTest passes - the range unites zero with every line's bounds, the baseline centres it, a union taller than the box is refused even when each line fits, an exact fit passes, and malformed bounds, a non-blank line without ink and a size mismatch are refused. On base with the skeleton each test fails on an assertion.
review_gate: codex {verdict:pass}
budget: 125
hygiene: R4 mutants, each must fail a named test of PdfTextLineBoxTest - M1 start top and bottom at the first entry instead of 0 (the includes-the-baseline test); M2 keep only the last line's bounds (the later-lines test); M3 refuse a range equal to H (the exact-fit test); M4 accept a null entry for any line (the no-ink test); M5 drop the top <= bottom check (the non-finite-or-inverted test, (3,-3)). Without the finite check a non-finite bound still fails the range comparison, so that check has no killing mutant; it gives the refusal its message
doc_sync: TASK-BOARD row
---

# T3-PDF-TEXT-LINE-BOX

## Deliverable
The signed line-box rule of the PDF text measurer: new `PdfGlyphBounds`, `PdfTextLineBox` and internal `pdfTextLineBox` in `app/export/pdf/PdfTextLineBox.kt`, with `PdfTextLineBoxTest`.

## Why
One of five cards split from `T3-PDF-ANDROID-TEXT-MEASURER` (plan `plans/pdf-android-text-measurer.md`).
The rule is the ruling of 2026-09-17 in that card, measured on API 33 and API 35.
Global font metrics do not cover the glyphs of a request, so the rule uses the bounds of the request's own final lines.

## Design notes
- One request has one snapshot. A line that fits alone can still make the union too tall; that request is refused.
- Zero is always in the range, so a line wholly above or below the baseline never moves the baseline out of the box.
- The returned values satisfy the existing guard `requireFitsLineBox`: baseline >= 0, baseline + top >= 0 and baseline + bottom <= H.
- A null entry means the platform reported no ink. Only `String.isBlank` lines may report none; a zero-width space is not blank.
- The single-space line of an empty paragraph (T3-PDF-TEXT-LINE-BREAK R2) is such a blank line.
- H is an integer in points: the measurer passes `PdfGeometry.mmToPt(lineHeightMm)`. DEFAULT TITLE is 5mm = 14pt.
- Known limit, kept from the old card: accented TITLE samples measure [-12, 3], 15pt, so DEFAULT refuses them. No smaller path bounds replace the integer bounds.

## Size estimate
Measured sketch on master 865af669 (`git diff --numstat`): `PdfTextLineBox.kt` 33 added, `PdfTextLineBoxTest.kt` 66 added.
Total 99; budget 125, at least 125% of the sketch.
On the sketch the DoD exits 0 with 8 tests. With the skeleton of A6 on base, the 8 tests fail on assertions.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfTextLineBoxTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.
