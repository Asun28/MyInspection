---
id: T2-CAP2-UNDO-WINDOW-6S
title: The Undo window after a draft discard lasts 6 s in DraftDiscard, for restore and for the photo cleanup
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/DraftDiscard.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DraftDiscardTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DraftCleanupTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DraftCreateTest.kt
  - plans/capture-2.md
  - specs/tasks/T2-CAP2-UNDO-WINDOW-6S.md
plan_ref: plans/capture-2.md
sweep: "git grep on 7201747d for 5 s, five seconds, 5_000, 4_999, 5000 and 4999 near undo, window, discard, draft, restore, snackbar or timeoutMs. This card changes the hits of its section Text and the four literals of its tests. T2-CAP2-PAGE-RUN-STATUS changes context/DESIGN.md:405 and :1741 and plans/capture-2.md:404 and :406. Dated records stay: plans/capture-2.md:275 and :292, docs/LESSONS.md:140, the merged cards and the owner decision that two T2-CAP2-SVC cards quote. DraftCreateTest.kt:66 and :70 bound a thread wait and stay."
requirements:
  - R1. For the open window, DraftDiscard.restore shall return RESTORED at 5999 ms after the discard and WINDOW_ENDED at 6000 ms.
  - R2. For the open window, removeEndedDiscardPhotos shall keep the photos of the discarded draft at 5999 ms after the discard and soft-delete them at 6000 ms.
  - R3. The comments of DraftDiscard.kt, DraftDiscardTest.kt and DraftCreateTest.kt, the test names of DraftDiscardTest.kt, and section 5 and open item W5 of plans/capture-2.md, shall state 6 s for the window.
forbid:
  - A change to context/DESIGN.md, or to a line of plans/capture-2.md that T2-CAP2-PAGE-RUN-STATUS or T2-CAP2-PAGE-RUN-FLOW replaces or adds
non_goals:
  - "The snackbar timeout in context/DESIGN.md (T2-CAP2-PAGE-RUN-STATUS) and the screen that shows Undo (issue 706, screen fix 5)"
  - "Any other rule that ends the window: a later discard, a new draft of the property, the end of the process"
acceptance:
  - "A1 [R1] DraftDiscardTest - restore at 5999 ms reads RESTORED, and restore at 6000 ms reads WINDOW_ENDED (dod)."
  - "A2 [R2] DraftCleanupTest - at 5999 ms the cleanup removes 0 photos, and at 6000 ms it removes the 1 photo of the discarded draft (dod)."
  - "A3 [R3] The comments, the test names and the two plan lines read as section Text states (reviewer-verified against the diff)."
  - "A4 The three test classes keep every other assertion and pass in one Gradle run (dod)."
  - "A5 RED first - with the changed tests on the base of this card, the DoD exits 1. At 5999 ms restore reads WINDOW_ENDED and the cleanup removes 1 photo; Attempt evidence holds the exit code and both messages."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.DraftDiscardTest" --tests "nz.myinspection.core.application.DraftCleanupTest" --tests "nz.myinspection.core.application.DraftCreateTest"
dod_exit: 0
dod_assert: On real SQLite, a discarded draft can be restored at 5999 ms and not at 6000 ms, and the cleanup keeps its photo at 5999 ms and removes it at 6000 ms. DraftDiscardTest, DraftCleanupTest and DraftCreateTest pass. With the changed tests on base the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - restore ends the window at 5000 ms (A1); restore keeps it open at 6000 ms (A1); the cleanup ends it at 5000 ms (A2); the cleanup keeps it open at 6000 ms (A2)
doc_sync: None after merge. The registration commit adds the card to plans/capture-2.md.
---

# T2-CAP2-UNDO-WINDOW-6S

## Deliverable
A discarded draft can be restored for 6 s, and its photos stay for the same 6 s (issue #709).
`DraftDiscard.kt` changes on lines 9, 37 and 66. No signature changes.

## Why
The owner decided on issue #709 on 2026-12-22: "Undo window: 6 s Undo (as prototype v3), in place of the 5 s in DESIGN.md L886."
`DraftDiscard` compares with `5_000` in `restore` and in `removeEndedDiscardPhotos`. No screen calls it yet.

## Text
Line numbers are those of 7201747d.
- `DraftDiscard.kt:9`, `DraftDiscardTest.kt:16`, `:44` and `:64`, and `DraftCreateTest.kt:31`: `5 s` becomes `6 s`.
- `plans/capture-2.md:127`, section 5: `5 s` becomes `6 s` in both places.
- `plans/capture-2.md:383`, open item W5: `hold 5 s until the code card changes them` becomes `hold 6 s since T2-CAP2-UNDO-WINDOW-6S`.

## Merge order
- This card merges before a screen offers Undo (screen fix 5 of issue #706).
- T2-CAP2-PAGE-RUN-STATUS and T2-CAP2-PAGE-RUN-FLOW change other lines of `plans/capture-2.md`. The order is free. The card that merges second takes master first.
- T2-CAP2-PAGE-RUN-STATUS adds a sentence to section 6 that says 5 s stays until this card changes it. T2-CAP2-PAGE-RUN-FLOW checks that block by SHA-256, so this card leaves the sentence.
- The T2-CAP2-SVC cards change none of these files.

## Size estimate
The prototype on 7201747d changes 26 lines by `git diff --numstat`: `DraftDiscard.kt` 6, tests 16, plan 4.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the three classes passes.

## Attempt evidence
Attempt 1, base 82097f39. RED commit aaaa67aa changes the three test files only.
Each run below is the `dod_command` with `--rerun` after `:core:test`, so no result came from the Gradle build cache.

| Item | Proof | Result |
|---|---|---|
| A1 | `DraftDiscardTest` on the changed `DraftDiscard.kt`: restore at 5999 ms and at 6000 ms | pass |
| A2 | `DraftCleanupTest` on the changed `DraftDiscard.kt`: cleanup at 5999 ms and at 6000 ms | pass |
| A3 | `git diff` against section Text | reviewer check |
| A4 | the three classes in one Gradle run | exit 0, 10 tests, 0 failures, 0 skipped |
| A5 | aaaa67aa, with `DraftDiscard.kt` of the base | exit 1, 10 tests, 2 failures. `DraftDiscardTest` at 5999 ms: `expected [RESTORED] but found [WINDOW_ENDED]`. `DraftCleanupTest` at 5999 ms: `expected [0] but found [1]` |

The base moved the lines of `plans/capture-2.md`: open item W5 of section Text is now line 395. The section 6 sentence that this card leaves is line 176.

Guard sweep, one mutant for each run:

| Mutant | Result |
|---|---|
| restore ends the window at 5000 ms | exit 1, `DraftDiscardTest`: `expected [RESTORED] but found [WINDOW_ENDED]` |
| restore keeps the window open at 6000 ms (`>` for `>=`) | exit 1, `DraftDiscardTest`: `expected [WINDOW_ENDED] but found [RESTORED]` |
| the cleanup ends the window at 5000 ms | exit 1, `DraftCleanupTest`: `expected [0] but found [1]` |
| the cleanup keeps the window open at 6000 ms (`<=` for `<`) | exit 1, `DraftCleanupTest`: `expected [1] but found [0]` |

## PR summary
### What
A discarded draft can be restored for 6 s. The photos of that draft stay for the same 6 s.

### Why / Intent
The owner chose 6 s on issue #709, in place of 5 s. The page contract already states 6 s.

### How / Behaviour
`DraftDiscard` compares the elapsed time with 6000 ms in `restore` and in `removeEndedDiscardPhotos`. At 5999 ms the window is open. At 6000 ms the window is closed.

### System impact
No screen offers Undo yet, so the user sees no change. No signature and no database schema changes.

### Security
This change adds no input, permission or network access. The cleanup selects photos by the same rule as before, 1 s later.

### Tests and review
The new tests failed on the old code with exit code 1. The 10 tests of the three classes pass on the new code. Four changed comparisons each made a named test fail.

### Risk
The risk is low, because the change moves one time limit in two comparisons. A revert of this change restores 5 s.

### Ownership
The capture plan `plans/capture-2.md` owns this rule. Issue #709 records the decision.

### Docs
Section 5 and open item W5 of `plans/capture-2.md` now state 6 s. One sentence in section 6 stays, because another card checks that block by SHA-256.
