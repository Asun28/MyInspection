---
id: T3-PDF-RENDER-EXECUTOR
title: PdfRenderExecutor runs a PdfRenderProgram on a narrow document port one page at a time, finishes every started page, closes the document, and returns only after the write and the close succeed
status: todo
depends_on: [T3-PDF-RENDERER]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/PdfExecutionPort.kt
  - android/app/src/main/kotlin/nz/myinspection/app/export/pdf/PdfRenderExecutor.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/pdf/PdfRenderExecutorTest.kt
  - specs/tasks/T3-PDF-RENDER-EXECUTOR.md
plan_ref: plans/pdf-render-device.md
requirements:
  - R1. PdfRenderExecutor shall create one document per execution and start the pages of the program in program order, each with its number, width and height, one started page at a time.
  - R2. PdfRenderExecutor shall hand each op of a started page to that page unchanged and in program order, and then finish the page.
  - R3. WHEN every page has finished, PdfRenderExecutor shall write the document to the caller's stream and then close the document.
  - R4. IF creating, starting, drawing, finishing or writing fails, THEN PdfRenderExecutor shall make no further start, draw or write call, attempt the finish of the started page and the close of a created document, and throw.
  - R5. IF closing the document fails, THEN PdfRenderExecutor shall throw.
  - R6. PdfRenderExecutor shall return normally only after every page finished, the write completed and the close completed, and it shall never close the caller's stream.
forbid:
  - 执行器重排、重新分页、测量、换行、tail-ellipsis 或改变布局；不复制或更改已交付 IMAGE-BRIDGE 的采样、FIT_CENTER 或资源逻辑
  - 引入 PDF 三方库（iText=AGPL 禁；平台 PdfDocument 足够，ADR-0003）
  - 修改/复制字体资产、NOTICE 或 LICENSE-POLICY；这些只归 T3-PDF-FONT-ASSET
  - A change to a frozen path or to :core, an android.* import in these files, or a new Gradle, runtime or test dependency
  - A general exception aggregation framework, or a contract on which of two failures propagates
non_goals:
  - "Drawing an op: text forwarding and the image bridge (T3-PDF-RENDER-PAGE-OPS). Here the page receives each op as given."
  - "The PdfDocument adapter and any production caller of the executor (T3-PDF-RENDER-ANDROID, then T3-PDF-DEVICE-ACCEPTANCE and T3-REPORT-EXPORT-CORE)."
  - "落盘位置、原子发布、重开逐字节核验与 receipt（T3-REPORT-EXPORT-CORE）；完整真机验收（T3-PDF-DEVICE-ACCEPTANCE）"
  - "质量档位、dpi、采样算术、mm→pt 几何、产物路径派生（T3-PDF-RENDERER 已定，只消费不重判）"
acceptance:
  - "A1 [R1][R2][R3][R6] PdfRenderExecutorTest - a three-page program with an empty second page gives create, then start with the A4 size, draws and finish of each page in order, then write to the caller's stream and close. The ops arrive unchanged, the stream stays open, and execute returns (dod)."
  - "A2 [R4][R5][R6] PdfRenderExecutorTest - a failure of create, of the third start, of a draw, of a finish, of the write or of the close, and the pairs draw with finish and finish with close, each make execute throw. The call log shows a finish attempt for the started page, a close attempt for a created document, and no later start, draw or write (dod)."
  - "A3 [R2] PdfExecutionPort.kt and PdfRenderExecutor.kt import no android.* class and call no sampling, fit, geometry, typography or measurer API. The executor passes each op object to the page as given (reviewer-verified against the diff)."
  - "A4 RED first - with PdfRenderExecutorTest, PdfExecutionPort.kt and a skeleton PdfRenderExecutor whose execute returns at once on the base of this card, the DoD exits 1 on an assertion. Attempt evidence records the exit code and the message."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.pdf.PdfRenderExecutorTest"
dod_exit: 0
dod_assert: PdfRenderExecutorTest passes on the JVM. A three-page program with an empty page runs create, start, draws and finish per page, write and close in order, with the ops unchanged and the caller's stream open. Each of the eight failure cases throws, with a finish attempt for the started page, a close attempt for a created document, and nothing started, drawn or written after the failure.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail PdfRenderExecutorTest - M1 finish a page only when its ops succeed (A2); M2 close the document only after success (A2); M3 swallow a write failure and return (A2); M4 return before the write (A1); M5 close the caller's stream after the write (A1, A2).
doc_sync: None after merge.
---

# T3-PDF-RENDER-EXECUTOR

## Deliverable
`PdfRenderExecutor` runs a `PdfRenderProgram` on a narrow document port, and only a normal return reports success.
New: `PdfExecutionDocument` and `PdfExecutionPage` in `export/pdf/PdfExecutionPort.kt`, `PdfRenderExecutor` in `export/pdf/PdfRenderExecutor.kt`, and `PdfRenderExecutorTest`.

## Why
This is the first of three cards split from `T3-PDF-RENDER-DEVICE` (plan `plans/pdf-render-device.md`).
Owner decision (asun28, session of 2026-12-20, about 02:55Z): "split it", because the old forecast of 363 to 481 changed lines is above the owner's 200-line pre-approval.
`:app` unit tests run on the JVM, where `android.graphics.pdf.PdfDocument` throws `Stub!` (L280).
So this card tests the page and document lifecycle against a replaceable port. T3-PDF-RENDER-ANDROID binds the port to `PdfDocument`.

## Design notes
- The port follows `PdfDocument`: `startPage(number, widthPt, heightPt)` returns a page with `draw(op)` and `finish()`, and the document has `writeTo(out)` and `close()`.
- The executor takes a function that creates the document, so a create failure is one of its cases. Nothing exists to close after a failed create.
- Two nested `try`/`finally` blocks do the cleanup. The inner block finishes the started page, and the outer block closes the document.
- The write runs only after the last finish. The close runs after the write, never before it.
- A failure propagates as thrown. When a cleanup call fails too, Kotlin `finally` propagates the later failure. The old card asks for no rule on which failure wins.
- A failing close also propagates, so a close that threw is never reported as a released document.
- The executor keeps no result object and claims nothing about a file. The caller owns the path and the stream, and opens and closes the stream.
- Atomic publication and the receipt stay with T3-REPORT-EXPORT-CORE.
- `PdfPageProgram` gives the A4 width and height in points. The executor passes them and the page number unchanged.
- The test fake records each port call and throws at the calls a case names. One table-driven test holds the success case and the eight failure cases.
- The test ops are image ops only, because the page receives them as opaque values here. Mixed text and image pages are tested in T3-PDF-RENDER-PAGE-OPS.
- No class implements the port in this card, and nothing in the app calls the executor yet.

## Size estimate
A sketch on origin/master c0712da2 changes 130 lines, all added: `PdfExecutionPort.kt` 17, `PdfRenderExecutor.kt` 29 and `PdfRenderExecutorTest.kt` 84.
Sketch evidence: the DoD exits 1 on a skeleton (an assertion fails) and 0 on the sketch, and mutants M1 to M3 each fail the test.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
The budget leaves 20 lines for run records. About 15 lines is the planning estimate, one table row per acceptance item.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see dod_assert.
## Attempt evidence
| Item | Proof (DoD runs, mutant logs in the lane folder `_local/lanes/T3-PDF-RENDER-EXECUTOR/`) | Result |
| --- | --- | --- |
| A1 | DoD, the success case of `PdfRenderExecutorTest` | exit 0, 1 of 1 test passes; M4 and M5 fail it |
| A2 | DoD, the eight failure cases of the same test | pass; M1, M2, M3 and M5 fail them |
| A3 | the diff of `PdfExecutionPort.kt` and `PdfRenderExecutor.kt`: no android.* import, each op passed as given | for R3 |
| A4 | DoD on the RED commit 959d4e22 (skeleton `execute` returns at once) | exit 1, `AssertionError: [] expected [[create, start:1:595x842, ...]] but found [[]]` |
## PR summary
### What
New `PdfRenderExecutor` runs a `PdfRenderProgram` on a narrow document port, `PdfExecutionDocument` and `PdfExecutionPage`.
### Why / Intent
This is the first of three cards split from T3-PDF-RENDER-DEVICE. The JVM cannot run `PdfDocument`, so a port carries the lifecycle.
### How / Behaviour
The executor starts each page in order, draws each op as given and finishes the page. Then it writes the document and closes it.
### System impact
No caller uses the executor yet, and no class implements the port. T3-PDF-RENDER-ANDROID binds the port to `PdfDocument`.
### Security
No input, storage or permission changes. The executor never closes the caller's stream.
### Tests and review
`PdfRenderExecutorTest` checks the success run and eight failure cases. Mutants M1 to M5 each fail it. R3 reviews the diff.
### Risk
Low. Two nested `finally` blocks finish each started page and close the document, also after a failure.
### Ownership
Card T3-PDF-RENDER-EXECUTOR owns the three new files under `export/pdf`.
### Docs
None.
