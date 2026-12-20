---
id: T3-PDF-TEXT-OP-KDOC
title: The PdfTextOp KDoc says the executor draws the measured line unchanged and the layout owns any shortening
status: todo
depends_on: []
parallelizable_with: [T3-PDF-RENDER-EXECUTOR, T3-PDF-RENDER-PAGE-OPS, T3-PDF-RENDER-ANDROID]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/pdf/PdfRenderProgram.kt
  - specs/tasks/T3-PDF-TEXT-OP-KDOC.md
plan_ref: plans/pdf-render-device.md
tdd: false
requirements:
  - R1. The KDoc of PdfTextOp shall state that whoever executes the program draws the line's text unchanged, as measured, and that any shortening to fit widthPt belongs to the layout.
  - R2. The KDoc of PdfTextOp shall not state that whoever executes the program ellipsises text that overruns widthPt.
forbid:
  - A change to a code line, a signature or a behaviour in PdfRenderProgram.kt, or to any file outside allow_paths
  - A change to a frozen path
non_goals:
  - "Implementing shortening or ellipsis in the layout (T3-PDF-TEXT-LINE-BREAK, T3-PDF-TEXT-LINE-BOX and T3-PDF-METRICS-MEASURER implement none)"
  - "The executor's drawing of a text op (T3-PDF-RENDER-EXECUTOR, T3-PDF-RENDER-PAGE-OPS)"
acceptance:
  - "A1 [R1][R2] The source diff changes only the KDoc lines directly above `data class PdfTextOp`; the new text states R1 and makes no claim that the executor ellipsises (reviewer-verified against the diff)."
  - "A2 PdfRenderProgramTest and PdfRenderProgramBuilderTest pass unchanged in the DoD Gradle run (dod)."
  - "A3 [R2] PdfRenderProgram.kt no longer contains the phrase `ellipsised at the tail by whoever executes the program` (reviewer-verified with git grep against the diff)."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.pdf.PdfRenderProgramTest" --tests "nz.myinspection.core.report.pdf.PdfRenderProgramBuilderTest"
dod_exit: 0
dod_assert: The :core PDF program tests pass unchanged after a comment-only change to the PdfTextOp KDoc.
review_gate: codex {verdict:pass}
budget: 10
hygiene: Comment-only change, so no mutant applies and the card has no RED step (tdd false).
doc_sync: None after merge.
---

# T3-PDF-TEXT-OP-KDOC

## Deliverable
The KDoc of `PdfTextOp` (`PdfRenderProgram.kt`, the comment above `data class PdfTextOp`) states what an executor does with a text op. It draws the line's text unchanged, as measured. Any shortening to fit `widthPt` belongs to the layout. The KDoc no longer says that the executor ellipsises an overrunning line.

## Why
Issue #647. The KDoc says: "Text overrunning [widthPt] is ellipsised at the tail by whoever executes the program". The PDF executor cards forbid that. T3-PDF-RENDER-EXECUTOR and T3-PDF-RENDER-PAGE-OPS keep the forbid of the old T3-PDF-RENDER-DEVICE card ("tail-ellipsis"). PAGE-OPS R2 says PdfPageOps shall not measure, wrap, shorten or ellipsise text. So the KDoc names a behaviour that no executor will have.

## Decision
Codex gpt-6-astra triaged #647 READY on 2026-12-20 (`_local/orch-2026-12-19/triage-mi-647-1.answer.txt`). `PdfRenderProgram.kt` is not under FrozenPaths, so the change needs no version review.

## Design notes
- Comment-only change. No code line, signature or behaviour changes.
- `plans/pdf-render-device.md` lists this KDoc as a known gap of the split; the plan cuts `:core` changes from the render cards, and this card makes the one comment change outside them.

## Size estimate
About 4 changed lines in `PdfRenderProgram.kt`; the budget of 10 counts source lines only. The card PR stays within 60 changed lines, added plus deleted, run records in this card file included. IF the PR exceeds 60 changed lines THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- A1 is reviewer-verified against the diff.
- A2: the DoD command exits 0, and both test classes pass unchanged.

## Attempt evidence
No RED: the card is `tdd: false`, and no guard is added. Base master 23388df0.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | reviewer reads the 2-line KDoc diff | pending R3 |
| A2 | DoD command | exit 0 in 40 s; 16 + 5 tests, 0 failures |
| A3 | `git grep "ellipsised at the tail by whoever executes the program"` on the file | no match, exit 1 |

## PR summary

### What
The KDoc of `PdfTextOp` now says the executor draws the measured text unchanged. The layout owns any shortening.

### Why / Intent
Issue #647. The old KDoc said the executor ellipsises overrunning text. The executor cards forbid that.

### How / Behaviour
Two comment lines change. No code line, signature or behaviour changes.

### System impact
None. The change is a comment in `:core`.

### Security
Not applicable: no code changes.

### Tests and review
The DoD runs PdfRenderProgramTest and PdfRenderProgramBuilderTest unchanged, and they pass. R3 reviews the diff.

### Risk
Low. A reader of the KDoc now gets the correct executor contract.

### Ownership
Card T3-PDF-TEXT-OP-KDOC, plan `plans/pdf-render-device.md`.

### Docs
None.
