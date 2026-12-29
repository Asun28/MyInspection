---
id: T3-REPORT-MAKING-BACK
title: After the return from another app only a new process makes the report without a tap, and the agreement counts only for its own report
status: todo
depends_on: [T3-REPORT-PAGE-STATE, T3-REPORT-HAND-OFF-STATE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportMaking.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/report/ReportMakingTest.kt
  - specs/tasks/T3-REPORT-MAKING-BACK.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n 'isAgreed\\|HandOffState' on ef0914524, android: only HandOffState.kt and its test. No code sets the agreement after a return, and ReportMaking knows no hand-off."
requirements:
  - R1. WHEN the user comes back from another app, the app shall set no agreement.
  - R2. WHEN the user comes back and the page shows a ready report that they agreed to hand over, the action that they used shall get the focus. Otherwise no action shall get the focus.
  - R3. WHEN the user comes back and the page never made a report, as in a new process, the app shall drop the agreement and then make the report of the chosen audience without a tap.
  - R4. WHEN the user comes back during a run, the run shall go on, and no second one shall start.
  - R5. IF the report of the chosen audience failed, THEN the return shall change nothing. A failure that can pass shall wait for the tap on Try again, and a permanent failure shall stay without an action.
  - R6. WHEN the user comes back and only the other audience has a report or a failure, the app shall make no report. The user taps Generate PDF.
forbid:
  - A change to HandOffState.kt, to ReportHandOff.kt, to core or to a frozen path
  - A new dependency or a new permission
non_goals:
  - "The page and its launcher (T3-REPORT-PAGE-OPEN-SHARE)"
  - "The answer of the file picker (T3-REPORT-PAGE-SAVE). It uses the same function"
acceptance:
  - "A1 [R1][R2][R6] ReportMakingTest, after the return from another app only a new process makes a report without a tap, and the agreement counts only for its own report - the report of the agreement, the other audience, and a report after a reset (dod)."
  - "A2 [R3][R4][R5] The same test goes through the real changes of one page: nothing there, a run that goes on, ready, a failure that can pass, its second run, and a permanent failure of the other audience. It records each run with the agreement at its start, which is gone (dod)."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test, and a back that runs the report, sets the agreement and gives the last action. The new test fails on its first assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*"
dod_exit: 0
dod_assert: The three tests of ReportMakingTest and the other tests of the package pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail ReportMakingTest - a new process has no report; the agreement stays at the start of the run; the other audience without a tap; a failure that can pass without a tap; the focus without an agreement; the focus on a report that is not ready
doc_sync: None after merge.
---

# T3-REPORT-MAKING-BACK

## Deliverable
`ReportMaking.back(audience, handOff, last)`. No page uses it yet.

## Decisions
- An app can stand beside this one on a split screen. So the user can choose the other audience or make a new report before the other app closes. The first draft of the page set the agreement at each return, and so for a report that the user had not agreed to hand over.
- The cases after the return, for the chosen audience: nothing made yet in this process, so the page makes the report; a run, a failure that can pass and a permanent failure stay as they are. The retry rule of `actionFor` does not change.
- When core refuses a report that was ready, the page offers Generate PDF, and the user taps. The page cards remove that report from the page and test this with `back`.
- `HandOffState` belongs to one audience on the page. A new process has a new one without an agreement. So the user reads the callout again there and agrees again.
- This logic stands in a card of its own, because the page card would pass the limit of 120 lines.

## Order
It needs nothing that is not on master, and it shares no file with another open card. It can start now.

## Drafting evidence
Runs of 2026-12-30 on ef0914524 with the Kotlin compiler and TestNG.
- GREEN: the three tests of ReportMakingTest pass. The package also passes in Gradle, in the stack of the four drafts (exit 0).
- RED: with the stub of A3, the first draft of the page, the new test failed.
- Mutants: 6 of 6 failed. The unchanged control passed.

## Size estimate
A prototype changes 35 lines by `git diff --numstat`, without the card file. Above 120 the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root.
- Expected exit code: 0
- Assertion: every named test passes.

## Attempt evidence
Runs of 2026-12-29 (UTC). The test commit is 1b786946b, the code commit 8e749ad2f, both on the base d9ad9baf2. Commit 9690a5616 makes the test stronger after R3 decision 1. The branch then holds master 66d62dc33, which changes no file of this card.

| Item | Proof | Result |
|---|---|---|
| A1 | `ReportMakingTest`, after the return from another app only a new process makes a report without a tap, and the agreement counts only for its own report | pass |
| A2 | The same test: one page goes through its real changes. The last assertion compares each of the three runs with its audience and with no agreement at its start | pass |
| A3 | The `dod_command` on 1b786946b | exit code 1; 14 tests, 1 failed, see below |
| dod | The `dod_command` on 9690a5616, and before the repair on 8e749ad2f | exit code 0; 14 tests in 6 classes, 0 failed, 0 skipped |

The failure of A3 is the first assertion of the new test: `actual value is not null expected [null] but found [SHARE]`. The stub runs the report, sets the agreement and gives the last action.

Mutants of `ReportMaking.kt` in one Gradle run on 9690a5616. The unchanged copy passed, and the worktree was clean after the run. 14 of 14 failed the new test. An asterisk marks the six mutants of `hygiene`.

| Guard | Loosened form |
|---|---|
| `if (!hasRun)` | removed, so a new process has no report *; on a missing report of the chosen audience, so the other audience needs no tap *; also on a failure, so a failure that can pass needs no tap * |
| `handOff.reset()` | removed, so the agreement stays at the start of the run *; after the start of the run; at each return |
| `hasRun = true` | removed |
| No agreement after the return | the return agrees |
| `handOff.isAgreed` in the focus | removed, so the focus needs no agreement * |
| `is ReportState.Ready` in the focus | removed, so the focus goes to a report that is not ready *; any report or failure counts; a ready report of the other audience counts |
| `last` | no focus; always `Open PDF` |

R3 decision 1 found that the test recorded the agreement at the second landlord run and did not check it. The test now resets before that run, as the page does before a new report, and checks all runs.

Equivalent today: `states.isEmpty()` in place of `!hasRun`. Nothing removes an entry of `states` yet, so no input can tell them apart. The page card that removes a refused report tests this with `back`.

Not run: the emulator flow of `verify-main-screen`, whose coverage lists `ReportMaking.kt`. No page calls `back`. On the page of today, the only change is that `run` also sets a Boolean that only `back` reads.

Size by `git diff --numstat`, the card file not counted: 35 lines.
