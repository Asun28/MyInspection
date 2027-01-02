---
id: T2-CAP2-UI-COMPARE-RULES
title: CompareChoice holds which one or two earlier inspections compare mode shows, its first choice, its chips and its layout
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CompareChoice.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CompareChoiceTest.kt
  - specs/tasks/T2-CAP2-UI-COMPARE-RULES.md
plan_ref: plans/capture-2.md
sweep: "git grep on 132e6e18b (2027-01-02), android/app/src/main, for CompareChoice, for a call of History.earlierInspections and for EarlierInspection: no match, so no screen compares yet. The card adds two files and changes no caller."
requirements:
  - R1. WHEN an inspection first opens, startCompare shall choose the baseline for an Exit inspection when core lists it, and else the newest earlier inspection. It shall take the mode and the layout from the stored defaults.
  - R2. WHEN the user taps a chip, CompareChoice shall add it or take it away. A third chip shall take the place of the one that was chosen first, and the last chip shall stay.
  - R3. WHEN a choice is restored, within shall keep only the inspections that core still lists. IF none of them remains, THEN it shall choose as R1 does. The layout shall stay.
  - R4. WHILE core lists no earlier inspection, the mode shall be off and the choice shall be empty.
  - R5. IF side by side would make a pane narrower than 144 dp, THEN shown shall give the stacked layout, and the chosen layout shall keep its value.
  - R6. WHILE an Exit inspection has earlier inspections without its baseline, baselineNotice shall say so. Otherwise it shall say nothing.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A rule in :app that decides which inspections are earlier, or which one is the baseline. EarlierInspections in :core stays the authority
  - A type of Android or of Compose in CompareChoice.kt
non_goals:
  - "The words of a date, of a relation and of a pane: T2-CAP2-UI-COMPARE-WORDS"
  - "The switch, the compare bar, the panes, and the choice in the saved state of the route: the page card, with its emulator run. Until then nothing makes a CompareChoice"
  - "What the page does when the list of earlier inspections cannot be read. It must not call within then, because an empty list turns the mode off"
  - "The overlay: T2-GHOST-EDGE-OVERLAY"
acceptance:
  - "A1 [R1][R4] CompareChoiceTest - with the previous inspection, the baseline and an older one in the list, an Exit starts on the baseline, and Routine, Ingoing and Annual start on the newest, with the stored mode on and stacked. An Exit without a baseline starts on the newest. With the first defaults the mode is off and the layout is side by side. With an empty list the mode is off and nothing is chosen (dod)."
  - "A2 [R2] CompareChoiceTest - six taps in a row give the choices c a, a b, b c, c, c and c a. So a third chip removes the first chosen one, a second tap removes a chip, and the last chip stays (dod)."
  - "A3 [R3][R4] CompareChoiceTest - two listed inspections stay in their order, a deleted one goes, and without a listed one an Exit gets its baseline, with the mode as it was, on or off. Each of these choices keeps its layout. An empty list turns the mode off and empties the choice (dod)."
  - "A4 [R5] CompareChoiceTest - with a gap of 8 dp, two panes are side by side at 296 dp and stacked at 295 dp. Three panes are side by side at 448 dp and stacked at 447 dp. A stacked choice stays stacked at 900 dp (dod)."
  - "A5 [R6] CompareChoiceTest - the notice shows for an Exit with a list without a baseline. It does not show with a baseline, with an empty list, or for a Routine inspection (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and stubs: a tap chooses only its own chip, a restore starts anew, the baseline does not count, no tested width stacks, and the notice ignores the type and an empty list. The five tests fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CompareChoiceTest passes - the first choice, the chips, a restored choice, the layout for a width, and the notice of a missing baseline. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - a third chip is refused (A2); three chips stay (A2); the last chip goes (A2); a second tap leaves the chip (A2); a deleted inspection stays (A3); no new choice after a restore (A3); the mode stays on without a list (A3); a restore turns the mode on (A3); the gap does not count (A4); the new pane does not count (A4); the exact width stacks (A4); a stacked choice turns side by side (A4); the stored mode is ignored (A1); the mode starts on without a list (A1); the stored layout is ignored (A1); the baseline is ignored (A1); each type starts on the baseline (A1); the oldest inspection is chosen (A1); the notice for each type (A5); the notice without a list (A5); the notice with a baseline (A5)
doc_sync: None after merge.
---

# T2-CAP2-UI-COMPARE-RULES

## Deliverable
The rules of compare mode, without a screen (issue #706, screen fix 6).
New: `CompareChoice.kt` and `CompareChoiceTest`.

## Why
The owner asked for a compare mode with an easy switch (U3 of `plans/capture-2.md`). `:core` lists the earlier inspections and pairs the photos, and no screen uses either.
`context/DESIGN.md`, "Compare mode", holds the rules: the first selection, the chips, the layout and its 144 dp, and the restored state.

## Decisions
- **A value and no holder.** Nothing here waits for core, so a data class is enough. The page keeps it in the saved state of the route: a mode, a layout and a list of ids.
- **The order of `selected` is the order of the taps.** The panes follow it, and its first entry is the one that the overlay later uses.
- **The list comes in the order of core,** which is newest first. `startCompare` takes the first entry and sorts nothing.
- **The gap is a parameter,** because the page knows the spacing of its theme.
- **Without an earlier inspection the mode is off** and the stored default does not change, as `context/DESIGN.md` says. When core lists an inspection later, the mode stays off until the user turns it on.

## Not proven
- The text size does not count in `shown`. `context/DESIGN.md` allows side by side to stack at 200% text. The page card decides it on the emulator.
- No device run, because no page uses this file. The page card runs it on the emulator.

## Order
- It only adds files and needs no other open card, so it runs beside each of them. It shares no file with T2-CAP2-UI-COMPARE-WORDS.
- The page card also needs the privacy mark of an earlier photo from core (T2-CAP2-UI-COMPARE-WORDS, Order). No rule of this card uses it.
- The page card follows both and adds `CompareChoice.kt` to the Coverage of the verify-main-screen skill.

## Size estimate
The prototype changes 84 lines: `CompareChoice.kt` 34, `CompareChoiceTest.kt` 50, on 132e6e18b by `git diff --numstat`. The owner limit of 2026-12-22 is 120 lines, the card file not counted.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
Runs of 2027-01-02 on 132e6e18b, in one worktree with the prototypes of both compare cards.
- RED: exit 1. The five tests of CompareChoiceTest failed on their assertions. Of the other tests of the package, only those of the second compare card failed.
- GREEN: exit 0 for the `dod_command` with `:app:lintDebug`. The five tests pass.
- Mutants: each of the twenty-one of the hygiene line fails the test that it names. The unchanged copy passes.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `CompareChoiceTest`, `an Exit starts on its baseline and each other inspection on the newest, with the stored mode and layout` | passes, DoD exit 0, 84 tests of the package, 2027-01-02T11:55Z |
| A2 | `CompareChoiceTest`, `a third chip takes the place of the first chosen one, and the last chip stays` | passes, same run |
| A3 | `CompareChoiceTest`, `a restored choice keeps what core still lists, starts anew without it, and turns off without a list` | passes, same run |
| A4 | `CompareChoiceTest`, `side by side needs 144 dp for each pane, and stacked stays stacked` | passes, same run |
| A5 | `CompareChoiceTest`, `the bar names a missing baseline of an Exit only` | passes, same run |
| A6 | the `dod_command` on the test commit 1011951ff, 2027-01-02T11:52Z | exit 1: 84 tests, 5 failed, the five of `CompareChoiceTest`, each on an assertion |

- Mutants, one run with a green control: each of the twenty-one of the hygiene line fails a test of the item that it names.
- Guard sweep, five more faulty copies in the same run, each killed: a restore that chooses as for an Exit for each type (A3), a restore in the order of the list (A3), a restore that takes the newest inspection only (A3), one gap for three panes (A4), a second tap that clears both chips (A2).
- The prepared test did not catch the first of these five. The test now also restores a Routine inspection, which gets the newest one (R3).
- Size by `git diff --numstat origin/master`, without the card file: 85 lines, `CompareChoice.kt` 34 and `CompareChoiceTest.kt` 51. Budget 120.
