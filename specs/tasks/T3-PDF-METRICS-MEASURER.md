---
id: T3-PDF-METRICS-MEASURER
title: PdfReportTextMeasurer implements TextMeasurer over a narrow font-metrics port, binding the style profile and the language role to every port call and returning one snapshot per request
status: todo
depends_on: [T3-PDF-TEXT-LINE-BOX, T3-PDF-TEXT-LINE-BREAK]
parallelizable_with: [T3-PDF-FONT-ASSET]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/PdfTextMeasurer.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfTextMeasurerTest.kt
  - specs/tasks/T3-PDF-METRICS-MEASURER.md
plan_ref: plans/pdf-android-text-measurer.md
requirements:
  - R1. WHEN PdfReportTextMeasurer measures a request, it shall take the font size and the line height from typography.profileFor(style) and the font role from typography.roleFor(language), and pass that role and size to every port call.
  - R2. WHEN the measurer breaks the text, it shall give pdfTextLineBreak a fit count that asks the port with the column width PdfGeometry.mmToPt(widthMm) in points.
  - R3. WHEN the final lines are known, the measurer shall ask the port once for the glyph bounds of each final line, in order, and pass them with PdfGeometry.mmToPt(lineHeightMm) to pdfTextLineBox.
  - R4. The measurer shall return the final lines, the profile line height and one TextMetricSnapshot of the request's style, language, role and font size with the top, bottom and baseline of its line box.
  - R5. IF pdfTextLineBreak or pdfTextLineBox refuses a request, THEN the measurer shall throw that IllegalArgumentException and return no MeasuredText.
forbid:
  - An Android import, Robolectric, or an Android stub on the tested path
  - A change to TextMeasurer, MeasuredText, TextMetricSnapshot, ReportTypography, ReportComposer or the PdfTextOp builder
  - A font role chosen from the text content, or typography defaults other than the injected ReportTypography
non_goals:
  - The Android port, Paint, Typeface and the font asset (T3-PDF-ANDROID-FONT-METRICS, T3-PDF-FONT-ASSET)
  - Choosing the measurer that the composer receives in the app (the export wiring of T3-PDF-RENDER-DEVICE or T3-REPORT-EXPORT-CORE)
acceptance:
  - "A1 [R1, R2, R4] PdfTextMeasurerTest - a ZH CAPTION request and an EN TITLE request at 10mm with bounds (-8,2): the port calls carry CJK_FALLBACK 7.0 and LATIN_SANS 20.0 with the column 28.0pt; the line heights are 4 and 9; the snapshots have baselines 8.5 and 16 (dod)."
  - "A2 [R3, R4] aaaa bbbb as BODY at 2mm gives the lines aaaa and bbbb, asks for the bounds of aaaa then bbbb, and returns top -9, bottom 3 and baseline 11.5; a second request bbbb gets its own snapshot with top -6 and baseline 10 (dod)."
  - "A3 [R5] Bounds (-14,1) for aaaa and (-3,4) for bbbb each fit the 17pt BODY box alone, and the request is refused (dod)."
  - "A4 [R3, R4] aa LF LF bb as BODY at 10mm gives the lines aa, a single space and bb; the port is asked for the bounds of all three; the blank line reports none, and the snapshot is top -6, bottom 3 and baseline 10 (dod)."
  - "A5 RED first - with PdfTextMeasurerTest added and a skeleton on base whose measure returns the whole text with a fixed snapshot, the DoD exits 1 because each of the three tests fails on an assertion; the exit code and the failing assertions are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfTextMeasurerTest"
dod_exit: 0
dod_assert: PdfTextMeasurerTest passes on a JVM fake port - the profile, role and converted column bind every port call and the snapshot, every final line goes to the port once, including the single-space line of an empty paragraph, each request gets its own snapshot, and a union taller than the box is refused. On base with the skeleton each test fails on an assertion.
review_gate: codex {verdict:pass}
budget: 140
hygiene: R4 mutants, each must fail a named test of PdfTextMeasurerTest - M1 always use the BODY profile (the binding test); M2 always use LATIN_SANS (the binding test); M3 pass widthMm to the port without conversion (the binding test); M4 ask for the bounds of the first line in place of each line (the every-final-line test); M5 keep the first snapshot of the measurer for later requests (the every-final-line test)
doc_sync: TASK-BOARD row
---

# T3-PDF-METRICS-MEASURER

## Deliverable
The JVM-tested PDF text measurer: new `PdfFontMetricsPort` and `PdfReportTextMeasurer` in `app/export/pdf/PdfTextMeasurer.kt`, with `PdfTextMeasurerTest`.

## Why
One of five cards split from `T3-PDF-ANDROID-TEXT-MEASURER` (plan `plans/pdf-android-text-measurer.md`).
`ReportComposer` takes a `TextMeasurer`; this card gives it one that is not a test fake.
The composer guard and the builder's placed-box guard stay as they are.

## Design notes
- The port is the only platform seam: `fitCount` for line breaking and `glyphBounds` for one final line.
- The measurer adds no rule of its own. It composes `pdfTextLineBreak` and `pdfTextLineBox` with the profile and the role.
- Widths and heights convert once through `PdfGeometry.mmToPt`, as the builder does; the algorithm is not copied.
- The fake port in the test advances one point per character. No Android class runs.
- The measurer keeps no state between requests, so no snapshot is reused.
- Non-empty line contract: an empty paragraph arrives as a single-space line (T3-PDF-TEXT-LINE-BREAK R2). It goes to the port like any line; its null bounds add nothing (T3-PDF-TEXT-LINE-BOX R4). `MeasuredText` keeps its rule that no line is empty.

## Size estimate
Measured sketch on the merged sketches of T3-PDF-TEXT-LINE-BOX and T3-PDF-TEXT-LINE-BREAK over master 865af669 (`git diff --numstat`): `PdfTextMeasurer.kt` 42 added, `PdfTextMeasurerTest.kt` 68 added.
Total 110; budget 140, at least 125% of the sketch.
On the sketch the DoD exits 0 with 3 tests. With the skeleton of A5 on base, the 3 tests fail on assertions.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfTextMeasurerTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.
