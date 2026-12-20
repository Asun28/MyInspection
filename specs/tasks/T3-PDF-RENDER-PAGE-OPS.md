---
id: T3-PDF-RENDER-PAGE-OPS
title: PdfPageOps draws each op of a started page, a text op as measured on a narrow text canvas and an image op through the delivered image bridge, before the next op
status: todo
depends_on: [T3-PDF-RENDER-EXECUTOR, T3-PDF-TEXT-METRICS-OPS, T3-PDF-IMAGE-BRIDGE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/PdfExecutionPort.kt
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/PdfRenderExecutor.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfRenderExecutorTest.kt
  - specs/tasks/T3-PDF-RENDER-PAGE-OPS.md
plan_ref: plans/pdf-render-device.md
requirements:
  - R1. WHEN PdfPageOps draws a PdfTextOp, it shall call its text canvas once with the op's text, the font role and font size of the op's metric snapshot, xPt and baselineYPt, all unchanged.
  - R2. PdfPageOps shall not measure, wrap, shorten or ellipsise text, and shall not derive a font role or size from the op's language or style.
  - R3. WHEN PdfPageOps draws a PdfImageOp, it shall hand the op to the delivered PdfImageBridge it was given and return only after the bridge returns or throws.
  - R4. IF the bridge throws, THEN PdfPageOps shall propagate the failure unchanged.
  - R5. WHILE the executor runs a program through PdfPageOps and the real bridge, at most one decoded picture shall be alive, and each picture shall be recycled before the next op.
forbid:
  - 执行器重排、重新分页、测量、换行、tail-ellipsis 或改变布局；不复制或更改已交付 IMAGE-BRIDGE 的采样、FIT_CENTER 或资源逻辑
  - 引入 PDF 三方库（iText=AGPL 禁；平台 PdfDocument 足够，ADR-0003）
  - 修改/复制字体资产、NOTICE 或 LICENSE-POLICY；这些只归 T3-PDF-FONT-ASSET
  - A change to a frozen path or to :core, a change to PdfImageBridge.kt, PdfImageFit.kt or AndroidPdfImagePort.kt, an android.* import in these files, or a new Gradle, runtime or test dependency
  - A test whose every picture call is fake, standing in for the real bridge in A2 or A3
non_goals:
  - "The page and document lifecycle (T3-PDF-RENDER-EXECUTOR) and the PdfDocument, Canvas and Paint binding (T3-PDF-RENDER-ANDROID)."
  - "字体加载与 Paint/Typeface metrics（T3-PDF-ANDROID-FONT-METRICS）、文本 wrap 与行框（T3-PDF-TEXT-LINE-BREAK、T3-PDF-TEXT-LINE-BOX、T3-PDF-METRICS-MEASURER）、ellipsis、资产许可登记（T3-PDF-FONT-ASSET）"
  - "bounds/decode、固定 FIT_CENTER、图片源流与位图生命周期实现（T3-PDF-IMAGE-BRIDGE）；本卡只接线并验证跨页集成"
acceptance:
  - "A1 [R1][R2] PdfRenderExecutorTest - a text op wider than its 20 pt box reaches the text canvas once with its whole text, xPt 40, baseline 71.25, and the snapshot's CJK_FALLBACK role and 9.5 pt size, which its EN language and TITLE style would not give (dod)."
  - "A2 [R3][R5] PdfRenderExecutorTest - the executor runs pages of picture, text and picture, then picture, through PdfPageOps, the real PdfImageBridge and fake native pictures. Each picture opens, decodes, draws and recycles before the next op. At most one picture is alive, none at the end, and execute returns (dod)."
  - "A3 [R4][R5] PdfRenderExecutorTest - in the program of A2 the second picture does not decode. execute throws PdfImageBridgeException, the first page finishes, the document closes, nothing is written, the second page never starts and no picture stays alive (dod)."
  - "A4 [R1][R3] PdfPageOps calls no sampling, fit, geometry, typography or measurer API and builds no bridge or image port of its own. The lifecycle cases of T3-PDF-RENDER-EXECUTOR keep their expectations (reviewer-verified against the diff)."
  - "A5 RED first - with the new tests and a skeleton PdfPageOps whose draw does nothing on the base of this card, the DoD exits 1 on assertions in the two new tests, and the lifecycle test passes. Attempt evidence records the exit code and the messages."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfRenderExecutorTest"
dod_exit: 0
dod_assert: PdfRenderExecutorTest passes on the JVM. A text op reaches the canvas with its text, position and snapshot metrics unchanged. Through the real bridge, pictures on two pages each recycle before the next op with at most one alive. A picture that does not decode fails the run with its page finished, the document closed and nothing written. The lifecycle cases still pass.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail PdfRenderExecutorTest - M1 take the font role from the op's language (A1); M2 draw the text cut to its box width (A1); M3 skip image ops, bypassing the bridge (A2); M4 catch a bridge failure and go on (A3); M5 take the font size from the style profile (A1). Sampling, fit and bitmap mutants stay with T3-PDF-IMAGE-OWNERSHIP and T3-PDF-IMAGE-BRIDGE.
doc_sync: None after merge.
---

# T3-PDF-RENDER-PAGE-OPS

## Deliverable
`PdfPageOps` draws the ops of one started page: text on a narrow `PdfTextCanvas`, pictures through the delivered `PdfImageBridge`.
New: `fun interface PdfTextCanvas` in `export/pdf/PdfExecutionPort.kt` and `PdfPageOps` in `export/pdf/PdfRenderExecutor.kt`.
Tests: one text test and one integration test with two cases, in `PdfRenderExecutorTest`.

## Why
This is the second of three cards split from `T3-PDF-RENDER-DEVICE` (plan `plans/pdf-render-device.md`).
Owner decision (asun28, session of 2026-12-20, about 02:55Z): "split it", because the old forecast of 363 to 481 changed lines is above the owner's 200-line pre-approval.
The old card asks for text forwarding and for one integration test through the real bridge with fake native pictures.
Its A3 also asks that an image failure reaches the page and document cleanup. This card proves both on the JVM.

## Design notes
- `PdfTextOp` already carries the measured line, `xPt`, `baselineYPt` and its `TextMetricSnapshot`. `PdfPageOps` reads the role and size from the snapshot only.
- `PdfTextCanvas` takes the text, role, size, `xPt` and `baselineYPt` unchanged. T3-PDF-RENDER-ANDROID converts the position to the `Float` that `Canvas.drawText` takes.
- An image op goes to the `PdfImageBridge` instance it was given. `PdfImageBridge` is a final class, so a page cannot replace its sampling, fit or recycle rules.
- `PdfImageBridge<*, *>` is the parameter type. `draw(op)` needs neither type argument, and the Android page passes `PdfImageBridge(AndroidPdfImagePort(...))`.
- The calls are synchronous. So the next op starts only after the bridge has recycled its picture or thrown.
- A bridge failure propagates out of the page's `draw`. The executor of T3-PDF-RENDER-EXECUTOR then finishes the page and closes the document.
- The integration test uses the test fake of T3-PDF-RENDER-EXECUTOR with one new hook, `drawer`, which the page calls after it records the draw.
- The fake native pictures count live decodes. Bounds, decode, draw and recycle all run in the real bridge.
- The text op of A1 is valid as `PdfTextOp` data, though the builder would not give its role and size for EN and TITLE. That makes a role or size derived from language or style fail the test.

## Size estimate
A sketch on the T3-PDF-RENDER-EXECUTOR sketch over origin/master c0712da2 changes 105 lines: `PdfExecutionPort.kt` 6 and `PdfRenderExecutor.kt` 15 added, and `PdfRenderExecutorTest.kt` 79 added and 5 deleted.
Sketch evidence: the DoD exits 1 on a skeleton (assertions fail) and 0 on the sketch.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
The budget leaves 45 lines for run records and review repairs. About 15 lines of run records is the planning estimate.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see dod_assert.
## Attempt evidence
| Item | Proof (DoD runs, mutant and guard logs in the lane folder `_local/lanes/T3-PDF-RENDER-PAGE-OPS/`) | Result |
| --- | --- | --- |
| A1 | DoD, the text test of `PdfRenderExecutorTest` | pass; M1, M2 and M5 fail it |
| A2 | DoD, the bridge test, case with no undecodable picture | pass; M3 fails it |
| A3 | DoD, the bridge test, case where picture `b` does not decode | pass; M4 fails it |
| A4 | the diff: `PdfPageOps.draw` forwards text fields and calls `images.draw(op)` only; lifecycle test unchanged | for R3 |
| A5 | DoD on the RED commit 3ed06124 (skeleton `draw` does nothing) | exit 1; 3 tests, 2 failures: `expected [[[A line far wider than its box, CJK_FALLBACK, 9.5, 40, 71.25]]] but found [[]]` and the bridge event list; lifecycle test passes |
| Guards | the `when` on the sealed `PdfDrawOp`: text branch emptied (G1, `guards.txt`), image branch emptied (M3) | each fails a test |
## PR summary
### What
New `PdfPageOps` draws the ops of one started page. New `PdfTextCanvas` is the narrow text call of a page canvas.
### Why / Intent
This is the second of three cards split from T3-PDF-RENDER-DEVICE. It connects the executor to text output and the delivered image bridge.
### How / Behaviour
A text op goes to the canvas with its text, position and snapshot role and size unchanged. An image op goes to `PdfImageBridge`.
### System impact
No caller uses `PdfPageOps` yet. T3-PDF-RENDER-ANDROID binds the canvas and the page to `PdfDocument`.
### Security
No input, storage or permission changes. The page adds no new dependency.
### Tests and review
`PdfRenderExecutorTest` gains a text test and a bridge test with two cases. Mutants M1 to M5 each fail it. R3 reviews the diff.
### Risk
Low. The calls are synchronous, so each picture recycles before the next op. A bridge failure propagates to the executor cleanup.
### Ownership
Card T3-PDF-RENDER-PAGE-OPS owns `PdfPageOps`, `PdfTextCanvas` and the two new tests.
### Docs
None.
