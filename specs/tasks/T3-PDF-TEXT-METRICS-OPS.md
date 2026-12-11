---
id: T3-PDF-TEXT-METRICS-OPS
title: PdfTextOp measured metric and baseline forwarding
depends_on: [T3-PDF-MEASUREMENT-BINDING]
parallelizable_with: []
status: todo
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/pdf/PdfRenderProgram.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/pdf/PdfRenderProgramBuilder.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/pdf/PdfRenderProgramTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/pdf/PdfRenderProgramBuilderTest.kt
forbid:
  - ReportTypography/default/profile recomputation, Android imports, font measurement, wrapping, pagination, geometry policy changes, or asset work
  - accepting direct TextRun metrics without validating style/language binding and the actual rounded placed line box
non_goals:
  - changing predecessor profiles, TextMeasurer, MeasuredText, TextRun, Composer or legacy migration tests
  - Android adapter/executor/device acceptance
acceptance:
  - "A1 PdfTextOp carries the supplied metric snapshot and baselineYPt; builder preserves the approved snapshot and adds only supplied baselineOffsetPt to the existing converted y origin"
  - "A2 builder rejects direct invalid metrics and validates the actual rounded placed line box, including a 2mm placement whose converted height differs from a local/abstract box"
  - "A3 signed snapshot and baseline forwarding are exact behavior, including valid negative glyphTopPt; no defaults, font metrics or sample/layout policy are recomputed"
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q :core:test --tests "nz.myinspection.core.report.*" :core:e2eTest
dod_exit: 0
dod_assert: behavior tests prove direct invalid rejection, actual rounded-box rejection and literal baseline/snapshot forwarding; all core report and e2e tests remain green.
review_gate: codex {verdict:pass}
hygiene: named R4 mutations remove actual-box validation, replace forwarded metrics, drop baseline offset, or omit run binding; each must fail an assertion rather than compilation.
doc_sync: ADR-0007 + TASK-BOARD
---

# T3-PDF-TEXT-METRICS-OPS

This successor receives the validated TextRun snapshot from T3-PDF-MEASUREMENT-BINDING but owns every `PdfTextOp` change and all behavior that makes it executable: direct-constructor rejection, actual placed-box rounding guard and exact baseline forwarding. It must not reconsult `ReportTypography`; a second lookup could silently replace the measured snapshot.

The nested-thumbnail expected-op migration and the existing no-picture `PdfTextOp` constructor migration are part of B. The frozen candidate extraction is **144 changed lines / 11,443 LF unified-diff characters** (`b-source.patch` / `b-budget.json` in the ignored evidence mirror). It is not GREEN evidence: R4 receipt, repair iterations and final exact extraction remain outstanding.

The snapshot is inert data, so validation of direct runs occurs in the builder, not in its constructor. The existing shared guard requires finite point values, fontSizePt > 0, baselineOffsetPt >= 0, glyphTopPt <= 0 and glyphBottomPt >= 0. Against the actual converted placed height, baselineOffsetPt + glyphTopPt >= 0 and baselineOffsetPt + glyphBottomPt <= heightPt. Builder also checks carried style/language against the run. It must not consult another profile or calculate font metrics.

Tests pin a valid negative glyph top, invalid direct evidence without prior composition, and the 2mm line at y=2mm: local conversion is 6pt while converted edges y=2..4mm leave only 5pt. A 6pt glyph extent must be rejected. A valid forwarding case pins yPt=6, baselineYPt=9.25 and the complete unchanged snapshot. JVM evidence never proves actual Android glyphs, CJK or clipping; DEVICE-ACCEPTANCE retains that obligation.
Recompute the complete diff after R4 and repairs; at 800 lines or 50,000 characters pause and split. Do not compress code or remove acceptance. The hard 1,000-line / 60,000-character review gate remains unchanged.

## Attempt evidence
| Item | Proof | Result |
| --- | --- | --- |
| A1 | `a placed run forwards its supplied signed snapshot and baseline from converted y origin`: a run at y = 2 mm gives yPt 6 and baselineYPt 9.25 (6 + 3.25) and the unchanged snapshot. The nested-thumbnail test expects baselineYPt 65.0 and 133.0 with each run's own snapshot | pass |
| A2 | `each nonfinite metric field is refused after a valid control`, `metric signs and actual line edges are checked for direct runs` and `style and language mismatches are each refused for direct runs` build plans directly, without the composer. `six point glyph extent fits abstract two mm but not the actual rounded placed box`: the extent fits 6 pt, the 2 mm line at y = 2 mm is refused at 5 pt, and the 3 mm line is accepted | pass |
| A3 | The forwarding test pins glyphTopPt -2.0 and compares the whole snapshot. `PdfTextOp` has no default values; the builder reads only `run.metricSnapshot` and the converted box | pass |
| RED | Base f48e359e builder with only the two new fields (baselineYPt = yPt, snapshot passed through, no checks): 21 pdf tests, 6 fail at assertions, for example `expected [9.25] but found [6.0]` and `Expected an exception of class java.lang.IllegalArgumentException` | pass |
| Hygiene | Each mutant ran alone under `:core:test --tests "nz.myinspection.core.report.*"` (373 tests); the builder was restored and its SHA-256 compared after each (331d1d69...0dd404); a no-op rewrite kept the bytes. M27 remove actual-box validation: 3 fail, including the 2 mm test. M28 replace forwarded metrics (fontSizePt + 1): 6 fail. M29 drop baseline offset: 2 fail (`expected [9.25] but found [6.0]`). M30 omit run binding: the mismatch test fails. Each compiled and failed an assertion | pass |
| Guards | M31 check only language: the mismatch test fails. M32 check only style: the mismatch test fails. M33 check the local run height instead of the placed box: the 2 mm test fails | pass |
| Size | 124 added and 6 deleted lines outside this card file, in the four `allow_paths` files. The change is commit f794daf9 of 2026-10-05, merged with master | pass |

## PR summary

### What
`PdfTextOp` now carries the run's `TextMetricSnapshot` and `baselineYPt`. The builder validates each run's snapshot before it emits the op.

### Why / Intent
An Android executor needs the measured baseline and glyph bounds to draw a line. The snapshot comes from the composer. The builder must forward it unchanged and must not look up `ReportTypography` again.

### How / Behaviour
- `baselineYPt` is the converted y origin of the run box plus the supplied `baselineOffsetPt`.
- The builder refuses a snapshot whose style or language differs from the run.
- The builder checks the snapshot with the shared `requireFitsLineBox` guard against the actual rounded placed box height. A 2 mm line at y = 2 mm is 5 pt high, not 6 pt.

### System impact
Only `PdfRenderProgram.kt` and `PdfRenderProgramBuilder.kt` in `core/report/pdf` change. No other code constructs `PdfTextOp`. No Android code, typography profile, measurement or layout policy changes.

### Security
No new input source, file, network or secret. Invalid metric data now fails with `IllegalArgumentException` instead of reaching the executor.

### Tests and review
`PdfRenderProgramBuilderTest` pins forwarding (yPt 6, baselineYPt 9.25, unchanged snapshot with glyphTopPt -2.0), each non-finite field, sign and edge violations, style and language mismatch, and the 2 mm rounded box. RED on master f48e359e: 6 tests failed at assertions. Four named R4 mutants each fail an assertion. R3 runs through `aidlc review r3`.

### Risk
Low. `ReportComposer` checks a snapshot against the local line height. The builder now also refuses a snapshot that fits the local height but not the rounded placed box, which can be 1 pt shorter. That refusal is the intended A2 behaviour. The DoD runs the composed-plan and e2e tests.

### Ownership
Card T3-PDF-TEXT-METRICS-OPS, successor of T3-PDF-MEASUREMENT-BINDING.

### Docs
None in this PR. The card's `doc_sync` names ADR-0007 and TASK-BOARD; neither is in `allow_paths`, and closure does not update TASK-BOARD.
