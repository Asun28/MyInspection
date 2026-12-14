---
id: T3-PDF-ANDROID-FONT-METRICS
title: PdfTextPaints resolves each font role to one typeface and paint for measuring and drawing, and AndroidPdfFontMetricsPort answers the measurer's port with Paint.breakText and Paint.getTextBounds
status: todo
depends_on: [T3-PDF-FONT-ASSET, T3-PDF-METRICS-MEASURER]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfFontMetrics.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/AndroidPdfFontMetricsTest.kt
  - android/app/build.gradle.kts
  - specs/tasks/T3-PDF-ANDROID-FONT-METRICS.md
plan_ref: plans/pdf-android-text-measurer.md
requirements:
  - R1. PdfTextPaints shall resolve LATIN_SANS to Typeface.SANS_SERIF and CJK_FALLBACK to the one typeface it loads from the asset fonts/DroidSansFallback.ttf when it is constructed.
  - R2. PdfTextPaints.paint shall return a new anti-aliased Paint with the resolved typeface and a text size equal to the font size in points.
  - R3. WHEN the measurer asks for a fit count, AndroidPdfFontMetricsPort shall return Paint.breakText of the text, measured forwards, within the width in points.
  - R4. WHEN the measurer asks for glyph bounds, AndroidPdfFontMetricsPort shall return the top and bottom of Paint.getTextBounds of the whole line unchanged, or null when that Rect is empty.
  - R5. The file AndroidPdfFontMetrics.kt shall equal the reviewed source text that AndroidPdfFontMetricsTest pins, CRLF line endings aside.
forbid:
  - PdfDocument, Canvas, BitmapFactory, FileOutputStream or an executor lifecycle (T3-PDF-RENDER-DEVICE)
  - A second asset load or typeface choice for a font role anywhere else in the app
  - A new Gradle, runtime or test dependency, Robolectric, or an instrumented test
non_goals:
  - Real widths, bounds, CJK glyphs or clipping on a device (T3-PDF-DEVICE-ACCEPTANCE)
  - Building the PdfReportTextMeasurer that the composer receives, and drawing text (T3-PDF-RENDER-DEVICE)
acceptance:
  - "A1 [R5] AndroidPdfFontMetricsTest - the adapter file equals the pinned reviewed source, CRLF line endings aside (dod)."
  - "A2 [R1, R2] The pinned source loads the asset once, in the PdfTextPaints constructor, and resolves both roles in one when expression; git grep createFromAsset in android/app/src/main finds this file only (reviewer-verified against the diff)."
  - "A3 [R3, R4] The pinned source calls breakText(text, true, width, null) and getTextBounds(line, 0, line.length, bounds), and returns Rect.top and Rect.bottom as doubles with no scaling (reviewer-verified against the diff)."
  - "A4 RED first - with AndroidPdfFontMetricsTest and its Gradle input added on base and no adapter file, the DoD exits 1 because the test fails on the assertion that the file cannot be located; the exit code and the message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.AndroidPdfFontMetricsTest"
dod_exit: 0
dod_assert: AndroidPdfFontMetricsTest passes - the adapter file equals the reviewed source pinned in the test, and the app main sources compile against the delivered port. On base with no adapter file the test fails on an assertion.
review_gate: codex {verdict:pass}
budget: 145
hygiene: R4 mutants, each must fail AndroidPdfFontMetricsTest - M1 resolve LATIN_SANS to the CJK typeface; M2 omit the text size; M3 measure getTextBounds of line.trim(); M4 call breakText measuring backwards; M5 return bounds for an empty Rect; M6 load the asset inside paint. A kill shows that the pin notices the change, not that Android measures differently, as for AndroidPdfImagePortTest.
doc_sync: ADR-0007 scope order and TASK-BOARD rows for the whole split, at the close of this card
---

# T3-PDF-ANDROID-FONT-METRICS

## Deliverable
The Android side of the PDF text measurer: new `PdfTextPaints` and `AndroidPdfFontMetricsPort` in `app/export/pdf/AndroidPdfFontMetrics.kt`, with the source-pin test `AndroidPdfFontMetricsTest` and its Gradle test input.

## Why
One of five cards split from `T3-PDF-ANDROID-TEXT-MEASURER` (plan `plans/pdf-android-text-measurer.md`); the last card of the split.
T3-PDF-RENDER-DEVICE builds `PdfReportTextMeasurer(typography, AndroidPdfFontMetricsPort(paints))` and draws each `PdfTextOp` with `paints.paint(role, size)`.
Measuring and drawing then use one role resolution and one font source.

## Design notes
- R1 for LATIN_SANS records the owner's answer to Q1 of the plan, "Yes, SANS_SERIF (Recommended)" (2026-12-14, session 462b5ede-134c-4cb5-9979-2899f1eac675): LATIN_SANS is the system `Typeface.SANS_SERIF`, resolved once for measuring and drawing.
- T3-PDF-FONT-ASSET also edits the `inputs.files` list of `build.gradle.kts`. This card merges after it and adds its line to the merged list.
- One canvas unit of a PdfDocument page is one point, so the text size in points needs no conversion.
- `getTextBounds` returns integer bounds around the glyph ink. The ruling of 2026-09-17 chose them over font metrics and path bounds.
- Paint and Typeface do not run in a JVM test (L280). The test pins the source text, as `AndroidPdfImagePortTest` does for the image port.
- The test reads one repository file. `build.gradle.kts` declares it as a test input, as the test-read gate T0-APP-TEST-INPUT-GATE requires.
- No screen changes and nothing calls the adapter yet, so this card has no ui-verify. Device evidence is T3-PDF-DEVICE-ACCEPTANCE.

## Size estimate
Measured sketch on the merged sketches of T3-PDF-METRICS-MEASURER and T3-PDF-FONT-ASSET over master 865af669 (`git diff --numstat`): `AndroidPdfFontMetrics.kt` 43 added, `AndroidPdfFontMetricsTest.kt` 70 added (27 of test code and 43 of pinned source), `build.gradle.kts` 1 added.
Total 114; budget 145, at least 125% of the sketch.
On the sketch the DoD exits 0 with 1 test. On base without the adapter file, the test fails on an assertion.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.AndroidPdfFontMetricsTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.
