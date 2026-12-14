---
slug: pdf-android-text-measurer
title: Split of T3-PDF-ANDROID-TEXT-MEASURER into five loop cards
spec: docs/adr/0007-report-interchange.md
size: T2
status: draft
created: 2026-12-13T00:00:00Z
---

# Plan: Split of T3-PDF-ANDROID-TEXT-MEASURER into five loop cards (from docs/adr/0007-report-interchange.md)

## 1. Goal and boundaries
Goal: deliver the PDF text measurer of `T3-PDF-ANDROID-TEXT-MEASURER` as five cards.
Each card changes at most 150 lines, with a budget of at least 125% of a measured sketch of at most 120 lines.
The old card predicts 380 to 570 lines, has no measuring adapter, and its font is still in the debug asset set.
The design source is ADR-0007 (scope order, measurement decision of 2026-09-17) and the old card.
In scope: the font asset move and its licence row, the line-box rule, the line-break rule, the JVM measurer over a port, and the Android port with the shared role resolver.
Cut: PdfDocument execution and drawing (T3-PDF-RENDER-DEVICE), device glyph evidence (T3-PDF-DEVICE-ACCEPTANCE), any core contract change.
Success: every old acceptance clause has exactly one owning new card item, and all five cards merge.

## 2. Minimal acceptable loop
T3-PDF-TEXT-LINE-BOX, T3-PDF-TEXT-LINE-BREAK and T3-PDF-METRICS-MEASURER together give `ReportComposer` a real `TextMeasurer`, tested on the JVM through a fake port.

## 4.5 Module design
All new code is in `:app` package `nz.myinspection.app.export.pdf`. No `:core` file changes.
- `PdfTextLineBox.kt`: `PdfGlyphBounds`, `PdfTextLineBox`, internal `pdfTextLineBox(lines, bounds, lineHeightPt)`. Pure.
- `PdfTextLineBreak.kt`: internal `pdfTextLineBreak(text, fitCount)`. Pure. Splits paragraphs at CR LF, CR and LF; an empty paragraph is one single-space line; a tab is a space.
- Non-empty line contract: `MeasuredText` refuses an empty line, so an empty paragraph is a line holding one space. Its null bounds pass LINE-BOX (blank lines only). `TextRun` and `PdfTextOp` copy the line and add no text rule.
- `PdfTextMeasurer.kt`: `PdfFontMetricsPort` (`fitCount`, `glyphBounds`) and `PdfReportTextMeasurer(typography, port) : TextMeasurer`.
- `AndroidPdfFontMetrics.kt`: `PdfTextPaints(assets)` (role to typeface, `paint(role, sizePt)`) and `AndroidPdfFontMetricsPort(paints)`. Device code, source-pinned.
- Assets: `android/app/src/main/assets/fonts/DroidSansFallback.ttf` and `NOTICE`, moved from `src/debug/`.

Measurement of one request, in order:
1. profile = `typography.profileFor(style)`; role = `typography.roleFor(language)`.
2. lines = `pdfTextLineBreak(text) { port.fitCount(role, size, it, mmToPt(widthMm)) }`.
3. bounds = `port.glyphBounds(role, size, line)` for each final line.
4. box = `pdfTextLineBox(lines, bounds, mmToPt(lineHeightMm))`: T = min(0, tops), B = max(0, bottoms), refuse B - T > H, baseline = (H - B - T) / 2.
5. `MeasuredText(lines, lineHeightMm, TextMetricSnapshot(style, language, role, size, baseline, T, B))`.

## Files that change
- plans/pdf-android-text-measurer.md (new, this plan)
- specs/tasks/T3-PDF-FONT-ASSET.md, T3-PDF-TEXT-LINE-BOX.md, T3-PDF-TEXT-LINE-BREAK.md, T3-PDF-METRICS-MEASURER.md, T3-PDF-ANDROID-FONT-METRICS.md (new)
- specs/tasks/T3-PDF-ANDROID-TEXT-MEASURER.md (registration commit: `superseded_by: T3-PDF-ANDROID-FONT-METRICS`)
- specs/tasks/T3-PDF-RENDER-DEVICE.md (registration commit: depends_on replaces T3-PDF-ANDROID-TEXT-MEASURER with T3-PDF-ANDROID-FONT-METRICS and T3-PDF-FONT-ASSET; its non_goals and forbid name the new cards)
- docs/TASK-BOARD.md (registration commit: the status cell of the old row becomes superseded and names the five cards; the old text stays after "原记录：", as for the LIVE-WORK and DECOMPOSE splits. The dependency cell of the T3-PDF-RENDER-DEVICE row takes the new depends_on of that card. The five new rows follow at the close of T3-PDF-ANDROID-FONT-METRICS, section 10.)

## Order of work
The numbered order is a suggested schedule; depends_on in section 7 is binding.
1. The registration commit adds the plan and the five cards, marks the old card superseded and moves the depends_on entry of T3-PDF-RENDER-DEVICE. The owner answered Q1, Q2 and Q4 on 2026-12-14 (section Owner answers).
2. W1, three lanes free: T3-PDF-FONT-ASSET, T3-PDF-TEXT-LINE-BOX and T3-PDF-TEXT-LINE-BREAK, in parallel. Two idle lanes take two of them.
3. W2: T3-PDF-METRICS-MEASURER.
4. W3: T3-PDF-ANDROID-FONT-METRICS. Then T3-PDF-RENDER-DEVICE, T3-PDF-DEVICE-ACCEPTANCE and T3-REPORT-EXPORT-CORE can start in turn. The last two do not depend on the old card and do not change.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Window | Budget (sketch) | UI / ui-verify |
|---|---|---|---|---|---|---|
| T3-PDF-FONT-ASSET | MUST | font and NOTICE in the main asset set, licence row | T1-SPIKE-PLATFORM (merged) | W1 | 55 (43) | no |
| T3-PDF-TEXT-LINE-BOX | MUST | signed union of final-line bounds, centred baseline, refusal | T3-PDF-TEXT-METRICS-OPS (merged) | W1 | 125 (99) | no |
| T3-PDF-TEXT-LINE-BREAK | MUST | hard line breaks, blank line for an empty paragraph, tab as space, greedy break by word else by character, surrogate pairs kept whole | - | W1 | 125 (98) | no |
| T3-PDF-METRICS-MEASURER | MUST | TextMeasurer over the port, profile and role binding | LINE-BOX, LINE-BREAK | W2 | 140 (110) | no |
| T3-PDF-ANDROID-FONT-METRICS | MUST | Paint and Typeface port, shared role resolver | FONT-ASSET, METRICS-MEASURER | W3 | 145 (114) | no |

The depends_on column drops the `T3-PDF-` prefix of this split's own cards.
Each budget counts production, test, build and doc lines outside the card file; the font rename counts 0 lines (git rename detection).
The sketch count is `git diff --numstat` of a complete sketch with its acceptance tests, written in a clone of master 865af669 on 2026-12-13 (`D:/k/T3-PDF-SPLIT/clone`, branches `sketch/<card>`).
Total 464 sketch lines, inside the old forecast of 380 to 570, and 590 budget lines.
No card changes a screen, so none needs ui-verify. Device screenshots and the real-glyph check on SM-A346E stay with T3-PDF-DEVICE-ACCEPTANCE.
Codex proposed four parts: asset migration, measuring logic, platform adapter, tests. The logic part measured 137 lines as one card, so it is three cards here. Each card carries its own tests, so a separate test card would have no RED of its own.

Acceptance mapping from the old card (old clause -> the one owning new card item; other items that cite the clause say "Supports"):
- dod_assert: assembleDebug and assembleRelease green -> T3-PDF-FONT-ASSET A3. CI `required` supports it for every card.
- dod_assert: :app:testDebugUnitTest green -> the DoD of each card (its own test class); CI runs the full suite.
- dod_assert: fake port covers profile, language and role binding -> T3-PDF-METRICS-MEASURER A1.
- dod_assert: wrap result at the width boundary -> T3-PDF-TEXT-LINE-BREAK A1. METRICS-MEASURER A1 supports it (column in points).
- dod_assert: snapshot and line box returned unchanged -> T3-PDF-METRICS-MEASURER A2. LINE-BOX A1 supports it.
- dod_assert: no Android stub touched -> forbid of T3-PDF-METRICS-MEASURER; the three logic cards have no Android import.
- dod_assert: one git move from debug to main, no duplicate source -> T3-PDF-FONT-ASSET A1 and A2.
- dod_assert: debug and release APK hold the same path and SHA-256 -> T3-PDF-FONT-ASSET A3.
- dod_assert: the debug probe resolves the same path -> T3-PDF-FONT-ASSET A3 (the debug APK path PdfStressProbe loads).
- dod_assert: LICENSE-POLICY registers Apache-2.0, AOSP android-15.0.0_r3, both SHA-256 values, no new runtime dependency -> T3-PDF-FONT-ASSET A4.
- dod_assert: no claim of real CJK glyphs, clipping or device Paint results -> non_goals of T3-PDF-ANDROID-FONT-METRICS and T3-PDF-FONT-ASSET; T3-PDF-DEVICE-ACCEPTANCE owns it.
- body: a narrow FontMetricsPort; JVM tests with a fake port -> T3-PDF-METRICS-MEASURER A1.
- body: one font-role to Typeface resolution for measuring and drawing, one font source -> T3-PDF-ANDROID-FONT-METRICS A2.
- body: getTextBounds of every final line, integer bounds to Double -> T3-PDF-ANDROID-FONT-METRICS A3. METRICS-MEASURER A2 supports it (every final line).
- body: reject non-finite or inverted port bounds -> T3-PDF-TEXT-LINE-BOX A3.
- body: T = min(0, tops), B = max(0, bottoms), baseline = (H - B - T) / 2 -> T3-PDF-TEXT-LINE-BOX A1.
- body: H = mmToPt(lineHeightMm) of the selected profile -> T3-PDF-METRICS-MEASURER A1 (baselines 8.5 and 16).
- body: B - T > H fails; two lines that each fit but whose union does not -> T3-PDF-TEXT-LINE-BOX A2. METRICS-MEASURER A3 supports it.
- body: exact boundary and one over -> T3-PDF-TEXT-LINE-BOX A2.
- body: a later line extends the bounds -> T3-PDF-TEXT-LINE-BOX A1.
- body: different requests do not reuse a snapshot -> T3-PDF-METRICS-MEASURER A2.
- body: every final line is sent to the port -> T3-PDF-METRICS-MEASURER A2.
- body: no ink only for a blank line; all blank gives T = B = 0, baseline H/2 -> T3-PDF-TEXT-LINE-BOX A4.
- body: keep the non-empty string and non-empty lines contract, no fabricated empty line -> T3-PDF-TEXT-LINE-BREAK A9 (empty text refused) and A5 (an empty paragraph is a single-space line, never an empty one). LINE-BOX A5 and METRICS-MEASURER A4 support it.
- body: no epsilon, no size or line-height change, no dropped line, no per-line baseline -> forbid of T3-PDF-TEXT-LINE-BOX; LINE-BOX A2 proves the exact edge.
- body: accented TITLE [-12, 3] refused at DEFAULT, no smaller path bounds -> T3-PDF-TEXT-LINE-BOX design notes and non_goals; ADR-0007 line 135 rules it.
- body: composer local guard and OPS placed-box guard kept -> forbid of T3-PDF-TEXT-LINE-BOX and T3-PDF-METRICS-MEASURER.
- hygiene: binding, width boundary and snapshot mutants -> hygiene of T3-PDF-METRICS-MEASURER (M1 to M5) and T3-PDF-TEXT-LINE-BREAK (M1 to M8); line-box mutants -> T3-PDF-TEXT-LINE-BOX (M1 to M5); asset path and hash check -> T3-PDF-FONT-ASSET (M1 to M3).
- doc_sync: ADR-0007 and TASK-BOARD -> doc_sync of T3-PDF-ANDROID-FONT-METRICS.

## Owner answers
The owner answered Q1, Q2 and Q4 on 2026-12-14, in session 462b5ede-134c-4cb5-9979-2899f1eac675. Each answer takes the recommended default. No question is open.
- Q1. Is LATIN_SANS the system `Typeface.SANS_SERIF`, resolved once for measuring and drawing? Owner: "Yes, SANS_SERIF (Recommended)". Basis: context/DESIGN.md line 1520 sets system `sans-serif` only; docs/spike/PLATFORM-SPIKE.md line 103 records Roboto for Latin. Carried by T3-PDF-ANDROID-FONT-METRICS R1 and A2.
- Q2. Is the line-break default right? Owner: "Yes, as recommended". A hard line break (CR LF, CR, LF) starts a new line. An empty paragraph is a one-space line. A tab is a space. A line breaks greedily at the last space that fits, else after the last character that fits. A surrogate pair is never split. Basis: ADR-0007 line 50 joins imported summary paragraphs with one newline, so multi-line text is input. Carried by T3-PDF-TEXT-LINE-BREAK R1 to R3, R5 and R6.
- Q4. Is the bundled NOTICE plus the LICENSE-POLICY row enough for the font? Owner: "Yes, NOTICE + policy row (Recommended)". An in-app licence page is a separate product decision. Basis: docs/LICENSE-POLICY.md line 42 requires each font to be registered; docs/THIRD-PARTY-NOTICES.md line 3 has no font rule. Carried by T3-PDF-FONT-ASSET A4.
- Q3 was closed before the questions were asked: ADR-0007 line 135 keeps DEFAULT and refuses an over-tall accented TITLE line. T3-PDF-TEXT-LINE-BOX cites it.
Line numbers are those of master 47731434 (2026-12-14).

## Risks
- The release APK grows by the font, 3,451,900 bytes before compression.
- T3-PDF-FONT-ASSET and T3-PDF-ANDROID-FONT-METRICS both add a line to the `inputs.files(...)` list of `android/app/build.gradle.kts`. depends_on orders them; the second merges onto the first and keeps both lines. No other card of the split edits that file.
- The asset card relies on rename detection; with it off, the NOTICE alone counts 378 lines. Neither file may be edited in that card.
- The Android adapter is pinned, not executed. Widths and bounds on a device are first seen in T3-PDF-DEVICE-ACCEPTANCE.
- T3-PDF-RENDER-DEVICE already fails [CARD-PLAN-REF] on master (its plan_ref is `context/DESIGN.md`). The registration commit does not fix it; that card needs its own revision before its run.
- `PdfTextPaints` creates a Paint per port call. That is a cost per line, not per glyph; the executor card can cache if the device run shows a need.

## Proof
- Each card runs its declared DoD and records its specified RED evidence.
- RED and GREEN results of the sketches: see section Sketch results.

## Sketch results
All runs used the card DoD form from cmd, after `D:/k/gradle-wait.ps1`, in the clone of master 865af669 (2026-12-13).
Evidence files under `D:/k/T3-PDF-SPLIT/sketch/`: `red-all.txt`, `red-rev2.txt`, `<card>/green.txt`, `green-all-on-final.txt`, `T3-PDF-FONT-ASSET/apk-check.txt`, `T3-PDF-TEXT-LINE-BREAK/mutants.txt`.

RED on master (branch `red/all`), exit 1 in both runs, 23 tests, 23 failures, every one a `java.lang.AssertionError`. The first run covered all five classes; after the line-break revision, `red-rev2` reran LINE-BREAK and METRICS-MEASURER:
- T3-PDF-FONT-ASSET (fonts still in debug, no stub): 2/2 fail, `missing ...src\main\assets\fonts\DroidSansFallback.ttf` and `expected [[]] but found [[src/debug/assets/fonts/DroidSansFallback.ttf, src/debug/assets/fonts/NOTICE]]`.
- T3-PDF-TEXT-LINE-BOX (skeleton returns (0, 0, 0)): 8/8 fail, wrong values or `Expected an exception ... but was completed successfully`.
- T3-PDF-TEXT-LINE-BREAK (skeleton returns the whole text): 9/9 fail, for example `expected [[abcde, 😀f]] but found [[abcde😀f]]`.
- T3-PDF-METRICS-MEASURER (skeleton returns the whole text and a fixed snapshot): 3/3 fail, for example `expected [([ab], 4)] but found [([ab], 1)]`.
- T3-PDF-ANDROID-FONT-METRICS (no adapter file): 1/1 fails, `cannot locate src/main/kotlin/.../AndroidPdfFontMetrics.kt`.
The measurer and adapter REDs ran with the skeletons of their predecessors in place of the sketches. Neither test calls a predecessor, so the result on the real base is the same.

GREEN: each card's DoD on its own sketch branch exited 0: FONT-ASSET 2 tests, LINE-BOX 8, LINE-BREAK 9, METRICS-MEASURER 3, ANDROID-FONT-METRICS 1.
All five classes together on the final sketch (`sketch/T3-PDF-ANDROID-FONT-METRICS`, rebuilt on the revised line break) also exit 0, with the test-read gate passing.
FONT-ASSET A3 on its sketch: `assembleDebug` and `assembleRelease` exit 0; `app-debug.apk` and `app-release-unsigned.apk` each hold both assets with the registered SHA-256 values.
LINE-BREAK mutants M1 to M8, each applied alone to the sketch: every DoD exits 1 and the card's named test fails on an assertion; the source hash is unchanged afterwards. The other cards' mutants were not run.

Card checks, in the clone on branch `cards/registration` (master plus the five cards and this plan as `plans/pdf-android-text-measurer.md`):
- `node D:/Projects/AIDLC/bin/aidlc.js cards validate --card <id>`: ok true for all five; the only finding is the advisory [CARD-TIER] that every card gets.
- `scripts/check-cards.ps1 -TaskId <id>`: PASS for all five. Advisories: [CARD-ID-REUSE] (inert, every T3 card) and the allow_paths width of T3-PDF-FONT-ASSET (9 entries, `sweep:` recorded).
- Registry-wide `aidlc cards validate`: 168 blocking findings with and without the five cards; none names a new card.
- With the registration edits applied (old card `superseded_by`, RENDER-DEVICE depends_on), both edited cards report only the findings they already have on master: the old card [CARD-SWEEP] and [CARD-ACCEPTANCE], RENDER-DEVICE [CARD-PLAN-REF].

## Recheck on master 47731434 (2026-12-14)
Master moved 32 commits from 865af669 to 47731434.
- No file that a card changes, reads in its DoD or compiles against changed: the `export/pdf` main and test sources, `android/app/build.gradle.kts`, the font assets, `:core`, the Gradle files, `docs/LICENSE-POLICY.md` and `docs/spike/PLATFORM-SPIKE.md`. The `:app` changes are in `importing/` and `media/` only.
- context/DESIGN.md moved the `sans-serif` rule from line 1480 to line 1520; section Owner answers cites the new line.
- ADR-0007 gained 12 lines at line 21. On master, line 50 holds the one-newline summary join and line 135 the measurement decision, as the cards cite.
- PLATFORM-SPIKE.md lines 103 and 111, LICENSE-POLICY.md line 42, THIRD-PARTY-NOTICES.md line 3, `PdfStressProbe.kt:54`, `SkeletonPdf.kt:18` and lesson L280 are unchanged. The T3-PDF-FONT-ASSET sweep grep gives the same hits.
- The five sketch diffs apply to master in depends_on order with no conflict: 463 lines added and 1 deleted, as on 865af669.
- No RED or GREEN was rerun, because no target file of a prototype changed.

Card checks on master 47731434 with the registration edits:
- `aidlc cards validate --worktree`: 167 blocking findings with and without the registration, the same set. Each of the five cards reports only the advisory [CARD-TIER].
- `scripts/check-cards.ps1`: PASS, 220 cards (215 on master). The new advisories are [CARD-ID-REUSE] for the five cards and the allow_paths width of T3-PDF-FONT-ASSET.

## 10. After merge
ADR-0007 (scope order names the five cards) and the TASK-BOARD rows follow at the close of T3-PDF-ANDROID-FONT-METRICS.
