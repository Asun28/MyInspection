---
id: T3-PDF-TEXT-LINE-BOX
title: pdfTextLineBox unites zero with the glyph bounds of every final line of a request, centres that range in the line box, and refuses a range taller than the box
status: merged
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

## PR summary
### What
New `PdfGlyphBounds`, `PdfTextLineBox` and internal `pdfTextLineBox` in `:app` file `export/pdf/PdfTextLineBox.kt`, with `PdfTextLineBoxTest`.
### Why / Intent
One of five cards split from `T3-PDF-ANDROID-TEXT-MEASURER` (plan `plans/pdf-android-text-measurer.md`). The rule is the measurement decision of 2026-09-17 in ADR-0007.
### How / Behaviour
The function unites zero with the glyph bounds of every final line of one request.
It returns top = min(0, tops), bottom = max(0, bottoms) and baseline = (H - bottom - top) / 2.
It refuses a range taller than H, also when each line fits alone. An exact fit passes.
It refuses non-finite or inverted bounds, a null entry for a non-blank line, an empty request and a size mismatch.
### System impact
One new source file and one new test file in `:app`. No change to `:core`, `ReportTypography`, `TextMetricSnapshot`, `MeasuredText`, `ReportComposer` or the `PdfTextOp` builder. Nothing calls the function yet; T3-PDF-METRICS-MEASURER does.
### Security
No new input surface. The function is pure and reads no file, network or platform state.
### Tests and review
Eight JVM tests cover A1 to A5. The RED skeleton failed all eight on assertions. The five card mutants and the guard sweep each fail a named test, apart from one equivalent guard. R3 review is by Codex.
### Risk
Low. Accented TITLE lines that measure 15pt are refused at DEFAULT, as ADR-0007 line 135 rules.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T3-PDF-TEXT-LINE-BOX.
### Docs
No document changes. The plan defers the TASK-BOARD rows to the closure of T3-PDF-ANDROID-FONT-METRICS.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `later lines extend the top and the bottom of the one range`: (-8,1), (-10,2), (-9,3) in 17pt give (-10, 3, 12). `the range always includes the baseline`: (-9,-6) gives (-9, 0, 11.5) and (2,4) gives (0, 4, 5) in 14pt | pass |
| A2 | `two lines that each fit are refused when their union does not`: (-12,1) and (-2,3) fit 14pt alone and are refused together. `a range equal to the line box fits and one point more is refused`: (-11,3) gives baseline 11; (-11,4) is refused | pass |
| A3 | `non-finite or inverted bounds are refused`: NaN top, NaN bottom, -infinite top, infinite bottom and (3,-3) are each refused | pass |
| A4 | `only a blank line may report no ink`: "Kitchen" (-9,0) with a null " " gives (-9, 0, 11.5); a null entry for "x" and for "\u200B" is refused. `an all-blank request centres the baseline in the line box`: gives (0, 0, 7) in 14pt | pass |
| A5 | `bounds are required for every final line`: two lines with one entry, and an empty request, are refused | pass |
| A6 | RED commit 17e47a76 on base 50c6a095, skeleton returns (0, 0, 0): DoD exit 1, `tests="8" failures="8" errors="0"`, every failure a `java.lang.AssertionError` (wrong value or `Expected an exception of class java.lang.IllegalArgumentException ... completed successfully`) | pass |
| DoD | GREEN commit 99be72e0: exit 0, `TEST-nz.myinspection.app.export.pdf.PdfTextLineBoxTest.xml` reports `tests=8 skipped=0 failures=0 errors=0` | pass |
| Size | 99 added lines, 0 deleted, outside this card file: `PdfTextLineBox.kt` 33, `PdfTextLineBoxTest.kt` 66. Budget 125 | pass |
| Hygiene | Each mutant ran alone under the DoD; the source SHA-256 d21e5ca1 matched before and after the batch. M1 start at the first entry: exit 1, `the range always includes the baseline` fails. M2 keep the last line only: exit 1, `later lines extend ...` fails (and two others). M3 `<` for `<=`: exit 1, `a range equal to the line box fits ...` fails. M4 accept any null entry: exit 1, `only a blank line may report no ink` fails. M5 drop top <= bottom: exit 1, `non-finite or inverted bounds are refused` fails | pass |
| Guards | Drop `lines.isNotEmpty()`: exit 1, `bounds are required for every final line` fails. Drop the size check: exit 1, the same test fails. `equivalent:` drop both `isFinite` checks: exit 0, because a NaN or infinite bound makes `bottom - top <= H` false and the range check refuses it; only the message differs, as the card's hygiene line records | pass |
