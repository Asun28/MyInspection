---
id: T3-PDF-ANDROID-FONT-METRICS
title: PdfTextPaints resolves each font role to one typeface and paint for measuring and drawing, and AndroidPdfFontMetricsPort answers the measurer's port with Paint.breakText and Paint.getTextBounds
status: merged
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

## PR summary
### What
New `PdfTextPaints` and `AndroidPdfFontMetricsPort` in `:app` file `export/pdf/AndroidPdfFontMetrics.kt`, with the source-pin test `AndroidPdfFontMetricsTest` and its Gradle test input.
### Why / Intent
This is the last of five cards split from `T3-PDF-ANDROID-TEXT-MEASURER` (plan `plans/pdf-android-text-measurer.md`). It gives `PdfReportTextMeasurer` a real Android port.
### How / Behaviour
`PdfTextPaints` loads `fonts/DroidSansFallback.ttf` once, in its constructor. One `when` expression maps LATIN_SANS to `Typeface.SANS_SERIF` and CJK_FALLBACK to that typeface.
`paint` returns a new anti-aliased `Paint` with the typeface and a text size in points. The port returns `breakText(text, true, width, null)` and the top and bottom of `getTextBounds`, or null for an empty `Rect`.
### System impact
One new source file, one new test file and one new test input line in `android/app/build.gradle.kts`. Nothing in the app calls the adapter yet. T3-PDF-RENDER-DEVICE will build the measurer and draw with the same paints.
### Security
No new input surface. The adapter reads one packaged asset and no file, network or user data.
### Tests and review
`AndroidPdfFontMetricsTest` pins the adapter source text, CRLF line endings aside, because Paint and Typeface do not run in a JVM test (L280). The six card mutants each fail it. R3 review is by Codex.
### Risk
Low. Real widths, bounds and CJK glyphs on a device are first seen in T3-PDF-DEVICE-ACCEPTANCE.
### Ownership
The repository owner owns the change. The aidlc loop delivers it as card T3-PDF-ANDROID-FONT-METRICS.
### Docs
No document change in this pull request. At closure, ADR-0007 names the five cards in its scope order and TASK-BOARD gets their rows.

## Attempt evidence
All runs use the card DoD in worktree `D:/wt/MyInspection/T3-PDF-ANDROID-FONT-METRICS`, on RED commit df853855 over base 61adedda. Every run wrote a new TestNG result file, so no result came from cache. Logs: `_local/lanes/T3-PDF-ANDROID-FONT-METRICS/batch-log.txt`.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | `AndroidPdfFontMetricsTest`: the adapter file equals `REVIEWED_SOURCE`, CRLF aside. GREEN: DoD exit 0, `tests=1 failures=0 errors=0` | pass |
| A2 | Pinned source: `Typeface.createFromAsset(assets, CJK_FALLBACK_ASSET)` in the `PdfTextPaints` property initialiser, one `when (role)` for both roles. `git grep createFromAsset -- android/app/src/main` finds only `AndroidPdfFontMetrics.kt` | reviewer |
| A3 | Pinned source: `breakText(text, true, maxWidthPt.toFloat(), null)`, `getTextBounds(line, 0, line.length, bounds)`, `PdfGlyphBounds(bounds.top.toDouble(), bounds.bottom.toDouble())`, null when `bounds.isEmpty` | reviewer |
| A4 | RED on df853855 with no adapter file: DoD exit 1, `tests=1 failures=1`, `java.lang.AssertionError: cannot locate src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfFontMetrics.kt from D:\wt\MyInspection\T3-PDF-ANDROID-FONT-METRICS\android\app`. Behavioural RED with a compiling stub of the same API and wrong bodies: exit 1, `tests=1 failures=1`, `java.lang.AssertionError: expected [package nz.myinspection.app.export.pdf ...` | pass |
| Size | 114 added lines, 0 deleted, outside this card file: `AndroidPdfFontMetrics.kt` 43, `AndroidPdfFontMetricsTest.kt` 70, `build.gradle.kts` 1. Budget 145 | pass |
| Hygiene | Each mutant ran alone under the DoD with `--rerun`. The source SHA-256 358050DE36774715FECAF9FF4089A76F2B4AB97A0C0E4417BA9EC119D3FBA13E matched after every restore. Each mutant compiled (1 test ran) and failed on `java.lang.AssertionError`, exit 1: M1 LATIN_SANS to the CJK typeface; M2 no text size; M3 `getTextBounds` of `line.trim()`; M4 `breakText` measuring backwards; M5 bounds for an empty Rect; M6 the asset loaded on each `paint` call through a getter | pass |
| Guards | The change adds two guards: the role `when` and the empty-Rect null return. Loosened forms M1 and M5 each fail `AndroidPdfFontMetricsTest`. The pin fails on any other edit of the file too | pass |
