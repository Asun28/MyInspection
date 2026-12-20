---
id: T3-PDF-RENDER-ANDROID
title: AndroidPdfExecutionDocument binds the executor's document port to PdfDocument, drawing text with PdfTextPaints and pictures through the delivered bridge on each page canvas
status: todo
depends_on: [T3-PDF-RENDER-PAGE-OPS, T3-PDF-ANDROID-FONT-METRICS, T3-PDF-FONT-ASSET, T3-PDF-IMAGE-BRIDGE, T1-SPIKE-PLATFORM]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfExecutionPort.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/AndroidPdfExecutionPortTest.kt
  - android/app/build.gradle.kts
  - specs/tasks/T3-PDF-RENDER-ANDROID.md
plan_ref: plans/pdf-render-device.md
requirements:
  - R1. AndroidPdfExecutionDocument shall create one PdfDocument, start each page with PageInfo.Builder(widthPt, heightPt, number), finish it with finishPage, write with writeTo to the caller's stream and close with close.
  - R2. WHEN a page draws a text op, the adapter shall call drawText of that page's canvas with the given text, xPt, baselineYPt and paints.paint(role, fontSizePt) of the PdfTextPaints it was given.
  - R3. WHEN a page draws an image op, the adapter shall hand it to a PdfImageBridge over AndroidPdfImagePort on that page's canvas and the caller's sourceOf.
  - R4. Each page shall draw its ops through PdfPageOps.
  - R5. The file AndroidPdfExecutionPort.kt shall equal the reviewed source text that AndroidPdfExecutionPortTest pins, CRLF line endings aside.
forbid:
  - 执行器重排、重新分页、测量、换行、tail-ellipsis 或改变布局；不复制或更改已交付 IMAGE-BRIDGE 的采样、FIT_CENTER 或资源逻辑
  - 引入 PDF 三方库（iText=AGPL 禁；平台 PdfDocument 足够，ADR-0003）
  - 修改/复制字体资产、NOTICE 或 LICENSE-POLICY；这些只归 T3-PDF-FONT-ASSET
  - A change to a frozen path, to :core or to another export/pdf source, a new Gradle, runtime or test dependency, Robolectric, or an instrumented test
  - A Typeface, asset load, Paint measurement, BitmapFactory call, file path, or stream open or close in the adapter
non_goals:
  - 字体加载与 Paint/Typeface metrics（T3-PDF-ANDROID-FONT-METRICS）、文本 wrap 与行框（T3-PDF-TEXT-LINE-BREAK、T3-PDF-TEXT-LINE-BOX、T3-PDF-METRICS-MEASURER）、ellipsis、资产许可登记（T3-PDF-FONT-ASSET）
  - bounds/decode、固定 FIT_CENTER、图片源流与位图生命周期实现（T3-PDF-IMAGE-BRIDGE）；本卡只接线并验证跨页集成
  - 质量档位、dpi、采样算术、mm→pt 几何、产物路径派生（T3-PDF-RENDERER 已定，只消费不重判）
  - 落盘位置、原子发布、重开逐字节核验与 receipt（T3-REPORT-EXPORT-CORE）；完整真机验收（T3-PDF-DEVICE-ACCEPTANCE）
  - 导出 UI、系统分享、chooser、应用内阅读（T3-REPORT-EXPORT-UI）
  - "A production caller, and building the PdfReportTextMeasurer the composer receives. The first caller (T3-PDF-DEVICE-ACCEPTANCE) builds that measurer and this document from one PdfTextPaints."
acceptance:
  - "A1 [R5] AndroidPdfExecutionPortTest - the adapter file equals the pinned reviewed source, CRLF line endings aside (dod)."
  - "A2 :app:assembleDebug succeeds, and PdfRenderExecutorTest passes unchanged, in the DoD run (dod)."
  - "A3 [R1][R2][R3][R4] The pinned source makes the calls of R1 to R4 and passes the caller's stream to writeTo. It has none of the calls the forbid lists (reviewer-verified against the diff)."
  - "A4 RED first - with AndroidPdfExecutionPortTest and its Gradle input added on base and no adapter file, the DoD exits 1 because the test fails on the assertion that the file cannot be located. Attempt evidence records the exit code and the message."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.AndroidPdfExecutionPortTest" --tests "nz.myinspection.app.export.pdf.PdfRenderExecutorTest"
dod_exit: 0
dod_assert: assembleDebug succeeds, so the adapter compiles against PdfDocument, the delivered port, PdfPageOps, PdfTextPaints and AndroidPdfImagePort. AndroidPdfExecutionPortTest passes, so the file equals the reviewed source pinned in the test. PdfRenderExecutorTest passes. On base with no adapter file the pin test fails on an assertion. No JVM test runs PdfDocument, and this card claims no device or complete-export acceptance; T3-PDF-DEVICE-ACCEPTANCE does.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail AndroidPdfExecutionPortTest - M1 swap width and height in PageInfo.Builder; M2 draw the text at a rounded baseline (baselineYPt.toInt().toFloat()); M3 paint with a fixed role; M4 build the image port on a new Canvas; M5 close the caller's stream after writeTo; M6 return from writeTo without calling PdfDocument.writeTo. A kill shows that the pin notices the change, not that Android draws differently, as for AndroidPdfImagePortTest.
doc_sync: ADR-0007 scope order names the three split cards, at the close of this card. The TASK-BOARD note of the old doc_sync follows CLAUDE.md, section Delivery workflow, Old doc_sync steps.
---

# T3-PDF-RENDER-ANDROID

## Deliverable
`AndroidPdfExecutionDocument` binds the executor's document port to `android.graphics.pdf.PdfDocument`.
New: `AndroidPdfExecutionDocument` in `export/pdf/AndroidPdfExecutionPort.kt`, the source-pin test `AndroidPdfExecutionPortTest`, and its Gradle test input.

## Why
This is the last of three cards split from `T3-PDF-RENDER-DEVICE` (plan `plans/pdf-render-device.md`). The old card names it in `superseded_by`.
Owner decision (asun28, session of 2026-12-20, about 02:55Z): "split it", because the old forecast of 363 to 481 changed lines is above the owner's 200-line pre-approval.
After this card a caller can run `PdfRenderExecutor { AndroidPdfExecutionDocument(paints, sourceOf) }.execute(program, out)`.
T3-PDF-DEVICE-ACCEPTANCE depends on this card in place of the old one.

## Design notes
- The adapter is a thin direct-call layer, as the old card asks. All order and cleanup rules stay in `PdfRenderExecutor`, tested on the JVM.
- `startPage` builds `PageInfo.Builder(widthPt, heightPt, number)`. One canvas unit of a PdfDocument page is one point, so sizes need no conversion.
- Each page builds one `PdfPageOps`. Its text canvas calls `canvas.drawText(text, xPt.toFloat(), baselineYPt.toFloat(), paints.paint(role, fontSizePt))`.
- Its bridge is `PdfImageBridge(AndroidPdfImagePort(sourceOf, canvas))` on the same page canvas. The bridge and the image port are the delivered classes, unchanged.
- `paints` is the `PdfTextPaints` instance that the caller also gives to `AndroidPdfFontMetricsPort`. Measuring and drawing then share one role resolution and one asset load.
- `sourceOf` is the caller's authorized access to the bytes behind a photoId, as for `AndroidPdfImagePort`.
- `writeTo` passes the caller's stream to `PdfDocument.writeTo` and does not close it.
- `PdfDocument` and `Canvas` do not run in a JVM test (L280). The test pins the source text, as `AndroidPdfImagePortTest` and `AndroidPdfFontMetricsTest` do.
- The test reads one repository file. `build.gradle.kts` declares it as a test input, as the test-read gate T0-APP-TEST-INPUT-GATE requires.
- The DoD runs `:app:assembleDebug`, which the old card's dod_assert requires, and `PdfRenderExecutorTest`, so the JVM chain is green in the same run.
- No screen changes, so this card has no ui-verify. Device pages, CJK glyphs, memory and size are T3-PDF-DEVICE-ACCEPTANCE.
- The KDoc of `PdfTextOp` in `:core` says the executor ellipsises an overrunning line. The forbid kept from the old card rules that out, and this card does not change `:core`.

## Size estimate
A sketch on the T3-PDF-RENDER-PAGE-OPS sketch over origin/master c0712da2 changes 106 lines, all added: `AndroidPdfExecutionPort.kt` 39, `AndroidPdfExecutionPortTest.kt` 66 (27 of test code and 39 of pinned source) and `build.gradle.kts` 1.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
A change to the adapter source counts twice, once in the file and once in the pin.
The budget leaves 44 lines for run records and review repairs. About 15 lines of run records is the planning estimate.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see dod_assert.
## Attempt evidence
| Item | Proof (DoD runs, mutant and guard logs in the lane folder `_local/lanes/T3-PDF-RENDER-ANDROID/`) | Result |
| --- | --- | --- |
| A1 | DoD, `AndroidPdfExecutionPortTest` | pass; M1 to M6 each fail it (`mutants.txt`) |
| A2 | DoD: `:app:assembleDebug` and `PdfRenderExecutorTest` (3 tests), file unchanged | pass |
| A3 | the diff: the pinned source makes the calls of R1 to R4 and none the forbid lists | for R3 |
| A4 | DoD on the RED commit f6cdf5bf (test and Gradle input, no adapter file) | exit 1; `AssertionError: cannot locate src/main/kotlin/nz/myinspection/app/export/pdf/AndroidPdfExecutionPort.kt from ...\android\app` |
| Guards | the adapter adds no guard; G1 drops the Gradle test input line (`guards.txt`) | the test input gate fails: `[APP-TEST-INPUT-UNDECLARED]` |
## PR summary
### What
New `AndroidPdfExecutionDocument` binds the executor document port to `PdfDocument`. New `AndroidPdfExecutionPortTest` pins its source.
### Why / Intent
This is the last of three cards split from T3-PDF-RENDER-DEVICE. A caller can now run `PdfRenderExecutor` on a real `PdfDocument`.
### How / Behaviour
Each page draws through `PdfPageOps`. Text goes to the page canvas with a paint of `PdfTextPaints`. Pictures go through the delivered bridge on that canvas.
### System impact
No caller uses the adapter yet. T3-PDF-DEVICE-ACCEPTANCE is the first caller. `build.gradle.kts` declares the pinned file as a test input.
### Security
No input, storage or permission changes. The card adds no dependency. `writeTo` does not close the caller's stream.
### Tests and review
The pin test fails on any change to the adapter. Mutants M1 to M6 each fail it. R3 reviews the calls against the diff.
### Risk
Low. No JVM test runs `PdfDocument`, so device output stays unproven until T3-PDF-DEVICE-ACCEPTANCE.
### Ownership
Card T3-PDF-RENDER-ANDROID owns the adapter, its pin test and the Gradle input line.
### Docs
ADR-0007 scope order is updated at the close of this card.
