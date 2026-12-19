---
id: T4-SCHEDULE-RETRY-PERSIST
title: After a failed reminder registration, a schedule refresh or filter change keeps the error and its one Retry until a retry is admitted
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleModels.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/schedule/ScheduleUiTest.kt
  - specs/tasks/T4-SCHEDULE-RETRY-PERSIST.md
diagnosis:
  root_cause: "ScheduleReducer rebuilds the screen with project() on OccurrencesLoaded and FilterSelected. project() never returns Error, so the next refresh or filter change replaces the only screen that offers Retry."
  same_class: "ScrollChanged, RowActivated, RouteSettled and ReminderRequested keep the screen. RegistrationSettled sets it in settle. withoutError calls project() on purpose, after an admission."
requirements:
  - R1. WHILE the screen is Error, WHEN the occurrences load again, the reducer shall keep the Error screen, store the new occurrences and emit no effect.
  - R2. WHILE the screen is Error, WHEN a filter is selected, the reducer shall keep the Error screen, store the new filter and emit no effect.
  - R3. WHEN a retry is admitted after R1 or R2, the reducer shall replace the Error screen with the projection of the stored occurrences and filter.
  - R4. WHILE the screen is not Error, the reducer shall project a refresh or a filter change as on base.
forbid:
  - A change to the reminder scheduler, to persisted reminder data, to a dependency or to the notification-permission contract
non_goals:
  - "A registration without the user's Retry, or the rebuilding of a revoked reminder (issue 610). Refresh and filter changes emit no registration. Resume does not replay the failed submission; it keeps its handling of other pending reminders."
  - "A refresh whose list no longer holds the failed occurrence. The Error and its Retry stay, and the scheduler answers that retry as on base."
  - "A way back to the list without an admitted retry. A retry that fails permanently each time keeps the list hidden; this goes to a follow-up issue."
  - "The count wording of the content screen (issue 614) and the chrome glyphs of T4-SCHEDULE-UI-SYMBOL-CHROME."
acceptance:
  - "A1 [R1][R3] ScheduleUiTest `A1 a refresh keeps the one retry and its admission shows the refreshed list` - after ENQUEUE_SUBMIT_FATAL, a resume and a refresh with a second occurrence keep the Error with one Retry action, no banner and no new registration. Two Retry taps register the same reminder once. Its admission shows the property-a Routine row and the property-b Annual row, in that order (dod)."
  - "A2 [R2][R3] ScheduleUiTest `A2 a filter change keeps the one retry and its admission shows the filtered list` - after ENQUEUE_SUBMIT_FATAL, a Routine filter keeps the Error with one Retry action, no banner and no new registration. Two Retry taps register the same reminder once. Its admission shows only the Routine row (dod)."
  - "A3 [R3][R4] The 72 existing ScheduleUiTest tests pass unchanged in the same Gradle run, among them `A3 a retry that is admitted takes the error state down` and the REQ-006 to REQ-009, REQ-019, REQ-020 and REQ-022 tests (dod)."
  - "A4 UI verification - the diff changes no file that a verify skill covers, and no code outside the schedule package calls ScheduleScreen, so no ui-verify run applies (reviewer-verified against the diff)."
  - "A5 RED first - with the new tests on the base of this card, the DoD exits 1, and A1 and A2 fail with Content where Error is expected; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.schedule.ScheduleUiTest"
dod_exit: 0
dod_assert: ScheduleUiTest passes - after a permanent failure, a refresh and a filter change keep the Error with one Retry and register nothing, two Retry taps register the failed occurrence once, and the admission shows the latest list and filter. Every existing ScheduleUiTest test passes.
review_gate: codex {verdict:pass}
budget: 91
hygiene: R4 mutants, each must fail a named test - a refresh projects and drops the Error (A1); a filter change does (A2); project() keeps an Error, so an admission never ends it (A1, A2, A3); a refresh under an Error drops the new list (A1); a filter change under an Error drops the new filter (A2); the in-flight guard of submit is off (A1, A2)
doc_sync: None after merge.
---

# T4-SCHEDULE-RETRY-PERSIST

## Deliverable
A refresh or a filter change after a failed reminder registration keeps the Error screen and its one Retry (issue #610).
Changed: `ScheduleReducer` gains `refresh` for `OccurrencesLoaded` and `FilterSelected`. `ScheduleUiTest` gains two presenter tests.

## Why
Issue #610: one ordinary refresh removes the only Retry.
`settle` (`ScheduleModels.kt:398-405` on aae7fc46) sets Error and keeps the settled submission for a retry.
`reduce` (`ScheduleModels.kt:296-300`) sends both events through `project` (`:322-331`), which never returns Error.
`ScheduleScreen.kt:64-69` draws the primary action from the screen, and Content offers none (`ACTIONS_BELONG_TO_ROWS`).

## Design notes
- `refresh` stores the new occurrences or filter. It keeps the screen while it is Error and projects otherwise.
- `project` does not change. `withoutError` calls it after an admission, so the screen then shows the latest list and filter.
- Every Error state reachable from `initial()` holds a stored submission, so `refresh` needs no submission check:
  - Only PERMANENT_FAILURE sets Error, and it stores the settled submission in the same step.
  - Only ADMITTED clears the submission, and it ends the Error in the same step.
- Resume does not replay the failed submission, because PERMANENT_FAILURE cleared the matching `pending`.
- On base, Error already replaces FilteredEmpty and NoContentEmpty at the failure. This card keeps that order on later refreshes.
- UI verification: `ScheduleScreen.kt` does not change. No code outside the schedule package calls it or `SchedulePresenter`.
- No verify skill covers a schedule file (`verify-main-screen` covers the main screen only). Compose stays compile-only.
- Issue #614 changes `countPhrase` and the count tests in the same two files. This card touches neither hunk.

## Size estimate
A prototype on 231af984 changes 73 lines: 12 in `ScheduleModels.kt` and 61 in `ScheduleUiTest.kt`.
The budget of 91 is 1.25 times that count, rounded down. The card file does not count.
The issue caps the fix at 105 added plus deleted lines, all files included.
The card is registered in its own commit before the run, so the card PR carries only the run records in this file.
IF the card PR would exceed 105 changed lines, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of ScheduleUiTest passes.

## Attempt evidence
Prototype of 2026-12-19 in a scratch worktree on origin/master 231af984. The two schedule files are unchanged since aae7fc46.
- RED, tests only: the DoD exits 1 in 32 s, 74 tests with 2 failed. A1 and A2 fail on `assertIs<Error>`: the actual screen is Content.
- GREEN: the DoD exits 0 in 21 s, 74 of 74 tests pass.

| Mutant | Change | Failing test |
| --- | --- | --- |
| M1 | `OccurrencesLoaded` calls `project` | `A1 a refresh keeps the one retry and its admission shows the refreshed list` |
| M2 | `FilterSelected` calls `project` | `A2 a filter change keeps the one retry and its admission shows the filtered list` |
| M3 | `project` returns an Error state unchanged | A1, A2 and `A3 a retry that is admitted takes the error state down` |
| M4 | a refresh under an Error keeps the old list | A1 |
| M5 | a filter change under an Error keeps the old filter | A2 |
| M6 | the in-flight guard of `submit` does not return | A1, A2 and both REQ-022 tests |

Each mutant ran alone, and its file was restored and compared by SHA-256.

Lane run of 2026-12-19 in the card worktree on f5e1995c.
- RED at e35fa474 (tests only): the DoD exits 1, 74 tests with 2 failed. A1 and A2 fail on `assertIs<Error>`: the actual screen is Content.
- GREEN at 40db304a: the DoD exits 0 in 23 s, 74 of 74 tests pass.
- Guard sweep: the new guard is the Error check in `refresh`. M1, M2, M4 and M5 loosen it; M1 to M6 above each fail the same tests again.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | `A1 a refresh keeps the one retry and its admission shows the refreshed list` | pass |
| A2 | `A2 a filter change keeps the one retry and its admission shows the filtered list` | pass |
| A3 | the 72 existing ScheduleUiTest tests in the same DoD run | pass |
| A4 | the diff changes only `ScheduleModels.kt`, `ScheduleUiTest.kt` and this card | reviewer-verified |
| A5 | the RED run at e35fa474 above | exit 1, A1 and A2 fail |

## PR summary

### What
After a failed reminder registration, a schedule refresh or filter change keeps the error and its one Retry.

### Why / Intent
Issue #610: one ordinary refresh removed the only Retry, though the failed submission stayed for it.

### How / Behaviour
While the screen is Error, `OccurrencesLoaded` and `FilterSelected` store their data and keep the screen.
The admitted retry ends the Error and shows the latest list and filter.

### System impact
The schedule reducer only. No change to the presenter, the scheduler, the screen or stored data.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`ScheduleUiTest` gains 2 presenter tests. Six mutants each fail a named test.

### Risk
Low. A screen that is not Error projects as before.

### Ownership
Card T4-SCHEDULE-RETRY-PERSIST, issue #610.

### Docs
None.
