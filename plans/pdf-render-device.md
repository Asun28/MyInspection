---
slug: pdf-render-device
title: Split of T3-PDF-RENDER-DEVICE into three loop cards
spec: docs/adr/0007-report-interchange.md
size: T1
status: draft
created: 2026-12-20T00:00:00Z
---

# Plan: Split of T3-PDF-RENDER-DEVICE into three loop cards (from docs/adr/0007-report-interchange.md)

## 1. Goal and boundaries
Goal: deliver the PdfDocument executor of `T3-PDF-RENDER-DEVICE` as three cards.
Owner decision (asun28, session of 2026-12-20, about 02:55Z): "split it", because the old forecast of 363 to 481 changed lines is above the owner's 200-line pre-approval.
Each card has a cap of 150 added plus deleted lines across all files of its PR, run records included.
The design source is the old card, ADR-0007 and the delivered program, text metric, font and image bridge cards.
In scope: the narrow document port and the executor lifecycle, the drawing of text and image ops, and the PdfDocument adapter.
Cut: real-device acceptance (T3-PDF-DEVICE-ACCEPTANCE), publication and receipt (T3-REPORT-EXPORT-CORE), any `:core` change.
Success: every old requirement and acceptance item has an owning new card item, and all three cards merge.

## 2. Minimal acceptable loop
T3-PDF-RENDER-EXECUTOR and T3-PDF-RENDER-PAGE-OPS together run a program with text and pictures through the real bridge on the JVM.

## 4.5 Module design
All new code is in `:app` package `nz.myinspection.app.export.pdf`. No `:core` file changes.
- `PdfExecutionPort.kt`: `PdfExecutionDocument` (`startPage`, `writeTo`, `close`), `PdfExecutionPage` (`draw`, `finish`), and `fun interface PdfTextCanvas`.
- `PdfRenderExecutor.kt`: `PdfRenderExecutor(createDocument)` with `execute(program, out)`, and `PdfPageOps(text, images)`.
- `AndroidPdfExecutionPort.kt`: `AndroidPdfExecutionDocument(paints, sourceOf)` over `PdfDocument`. Device code, source-pinned.

## Files that change
- plans/pdf-render-device.md (new, this plan)
- specs/tasks/T3-PDF-RENDER-EXECUTOR.md, T3-PDF-RENDER-PAGE-OPS.md, T3-PDF-RENDER-ANDROID.md (new)
- specs/tasks/T3-PDF-RENDER-DEVICE.md (registration commit: `superseded_by: T3-PDF-RENDER-ANDROID` and a split note)
- specs/tasks/T3-PDF-DEVICE-ACCEPTANCE.md (registration commit: depends_on replaces T3-PDF-RENDER-DEVICE with T3-PDF-RENDER-ANDROID)

## Order of work
The numbered order is a suggested schedule; depends_on in section 7 is binding.
1. The registration commit adds the plan and the three cards, marks the old card superseded and moves the depends_on entry of T3-PDF-DEVICE-ACCEPTANCE.
2. T3-PDF-RENDER-EXECUTOR.
3. T3-PDF-RENDER-PAGE-OPS. It edits the files of step 2.
4. T3-PDF-RENDER-ANDROID. That meets the code dependency of T3-PDF-DEVICE-ACCEPTANCE. Its master finding [CARD-PLAN-REF] still needs a fix before its run.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Window | Budget (sketch) | UI / ui-verify |
|---|---|---|---|---|---|---|
| T3-PDF-RENDER-EXECUTOR | MUST | port, executor lifecycle, failure cases | T3-PDF-RENDERER (merged) | W1 | 150 (130) | no |
| T3-PDF-RENDER-PAGE-OPS | MUST | text forwarding, ops through the real bridge | EXECUTOR | W2 | 150 (105) | no |
| T3-PDF-RENDER-ANDROID | MUST | PdfDocument adapter, source pin | PAGE-OPS | W3 | 150 (106) | no |

The depends_on column drops the `T3-PDF-RENDER-` prefix of this split's own cards and lists only the open one.
Each budget counts the added and deleted lines of every file in the card PR, run records included.
The sketch count is `git diff --numstat` of a sketch with its acceptance tests, written in a worktree of origin/master c0712da2 on 2026-12-20.
Total 341 sketch lines, below the old forecast of 363 to 481, which included 73 to 96 lines of repairs.
No card changes a screen, so none needs ui-verify.

## Coverage of the old card
Each old item maps to the new card item that owns it. "Supports" names a card that also proves part of it.

| Old item | Owner |
|---|---|
| A1 one page start, its ops, one finish per page | EXECUTOR R1, R2, A1 |
| A1 text metrics forwarded unchanged | PAGE-OPS R1, A1 |
| A1 each image op delegated to the delivered bridge | PAGE-OPS R3, A2; ANDROID R3 binds it |
| A1 no derived layout, dpi, path, fit or text measurement | PAGE-OPS R2, A4; EXECUTOR A3; forbid of all three |
| A2 finish attempt for each started page, close attempt for each created document, also after a draw or finish failure | EXECUTOR R4, A2 |
| A2 success only after page finish, write and close; no completed-artifact claim on failure | EXECUTOR R5, R6, A1, A2 |
| A3 each image op through the real bridge before the next op | PAGE-OPS R3, R5, A2 |
| A3 integration with the real bridge and fake native pictures: consecutive and cross-page cleanup | PAGE-OPS A2 |
| A3 an image failure reaches page and document cleanup | PAGE-OPS R4, A3 |
| dod_assert: assembleDebug green | ANDROID A2 |
| dod_assert: unit tests cover page pairing and no success on failure | EXECUTOR A1, A2 |
| dod_assert: unit tests cover the live bitmap count | PAGE-OPS A2, A3 |
| dod_assert: only pre-measured text drawn; remeasure, wrap or ellipsis fails | PAGE-OPS A1, R2; ANDROID R2 pins the drawText call |
| dod_assert: device acceptance stays with DEVICE-ACCEPTANCE | non_goals of EXECUTOR and ANDROID; ANDROID dod_assert |
| hygiene: omit page or document cleanup | EXECUTOR M1, M2 |
| hygiene: return before write or close | EXECUTOR M3, M4 |
| hygiene: alter text metric forwarding | PAGE-OPS M1, M2, M5 |
| hygiene: bypass the delivered bridge | PAGE-OPS M3 |
| hygiene: sampling, fit and bitmap mutants stay with IMAGE-BRIDGE | PAGE-OPS hygiene |
| forbid 1, 2, 3 (layout, PDF library, font assets) | forbid of all three cards, verbatim |
| non_goals 1 to 5 | ANDROID non_goals, verbatim; EXECUTOR and PAGE-OPS keep the ones they touch |
| body: thin executor, platform calls in program order | EXECUTOR R1 to R3; ANDROID R1 |
| body: no rewrite of the bridge; one real-bridge integration, not all-fake | PAGE-OPS forbid, A2 |
| body: state machine tested on a narrow port; thin PdfDocument adapter | EXECUTOR A1, A2; ANDROID R1, R5 |
| body: one page at a time; each image op waits for the bridge | EXECUTOR R1; PAGE-OPS R3 |
| body: close attempted even when finish throws; a throwing close is not a released document | EXECUTOR R4, R5, A2 |
| body: caller-owned stream; write after all pages, then close; never close before the write | EXECUTOR R3, R6, A1; ANDROID R1 |
| body: the caller opens and closes the stream and owns the path; publication and receipt stay with EXPORT-CORE | EXECUTOR R6 and design notes; non_goals |
| body: font by role through the resolver the measurer uses; no second font choice, load or measurement | PAGE-OPS R1, R2; ANDROID R2 and forbid |
| body: RED first on a fake port before the platform adapter | EXECUTOR A4, PAGE-OPS A5, then ANDROID by depends_on |
| body: create, start, draw, finish, write and close failures; draw with finish; finish with close | EXECUTOR A2 |
| body: empty page | EXECUTOR A1 |
| body: multi-page mixed ops | PAGE-OPS A2 (text and pictures over two pages); EXECUTOR A1 supports it |
| body: caller's stream not closed | EXECUTOR A1, A2 |
| body: no exception aggregation framework or primary-failure contract | EXECUTOR forbid and design notes |
| body: no asset, font, licence, publication or device visual duty | forbid and non_goals |
| body: real 80 photos, CJK, High nameplate, memory, size, appendix | ANDROID non_goals (T3-PDF-DEVICE-ACCEPTANCE) |
| body: recount before RED; stop at 650 lines or 45k characters | replaced by the 150-line cap and stop rule of each card |
| body: author GPT-5.6 Terra, R3 GPT-5.6 Sol | replaced: the author follows the current aidlc loop rules (CLAUDE.md, Delivery workflow), and R3 uses `formalReview` of aidlc.config.json |
| review_gate codex | each card |
| doc_sync ADR-0007 and TASK-BOARD | ANDROID doc_sync (the board note follows CLAUDE.md, Old doc_sync steps) |
| plan_ref context/DESIGN.md | this plan (the old plan_ref fails [CARD-PLAN-REF]) |

Owner notes:
- T3-PDF-ANDROID-FONT-METRICS lists "Building the PdfReportTextMeasurer that the composer receives" as work of T3-PDF-RENDER-DEVICE. The old card itself has no such item. ANDROID leaves it to the first caller, T3-PDF-DEVICE-ACCEPTANCE, which builds the measurer and the document from one `PdfTextPaints`.
- The KDoc of `PdfTextOp` in `:core` says the executor ellipsises an overrunning line. The forbid of the old card rules that out. No card of this split changes `:core`.

## Risks
- T3-PDF-RENDER-EXECUTOR has the least headroom: a 130-line sketch under a cap of 150 with run records. Its lane keeps the evidence to one row per acceptance item.
- PAGE-OPS edits the three files of EXECUTOR. depends_on orders them.
- The Android adapter is pinned, not executed. Its first real run is T3-PDF-DEVICE-ACCEPTANCE.
- A change to the adapter counts twice in ANDROID, in the file and in the pin.

## Proof
- Each card runs its declared DoD and records its specified RED evidence.
- Sketch results: section Sketch results.
- Codex (gpt-6-astra, read-only) agreed the split in round 1 with no required change (`answer-1.txt` in the evidence folder). Its three wording notes are applied.

## Sketch results
All runs used the card DoD form after `D:/k/gradle-wait.ps1`, in the worktree `D:/k/dpdf` of origin/master c0712da2 (2026-12-20).
Evidence: `_local/orch-2026-12-19/split-pdf-render/` of the main checkout.
- EXECUTOR: RED on a skeleton whose `execute` returns at once: exit 1, 1 test, 1 failure, `expected [[create, start:1:595x842, ...]] but found [[]]`. GREEN: exit 0, 1 test. Mutants M1 to M3 each fail the test on an assertion.
- PAGE-OPS: RED on a skeleton whose `draw` does nothing: exit 1, 3 tests, 2 failures (the text test and the picture test), and the lifecycle test passes. GREEN: exit 0, 3 tests. Mutants M1, M3 and M4 each fail their named test.
- ANDROID: RED with the pin test and its Gradle input and no adapter file: exit 1, the pin fails with `cannot locate .../AndroidPdfExecutionPort.kt`, and PdfRenderExecutorTest passes. GREEN: exit 0, `app-debug.apk` built, 1 and 3 tests pass. Mutant M1 fails the pin.
- Each mutant run restored the file, and its SHA-256 matched the baseline after every restore.
- Card checks in the worktree with the registration edits: `aidlc cards validate --worktree --card <id>` reports only the advisory [CARD-TIER] for the three cards. The old card keeps [CARD-PLAN-REF], now a warning because it is superseded. T3-PDF-DEVICE-ACCEPTANCE keeps its master finding [CARD-PLAN-REF]. `scripts/check-cards.ps1`: PASS, 256 cards.

## 10. After merge
ADR-0007 (scope order names the three cards) follows at the close of T3-PDF-RENDER-ANDROID.
