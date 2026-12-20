---
id: T4-SCHEDULE-LIST-WITH-RETRY
title: After a failed reminder registration, the schedule shows the current list or its empty state under a banner that holds the one Retry
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleModels.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleScreen.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/schedule/ScheduleUiTest.kt
  - specs/tasks/T4-SCHEDULE-LIST-WITH-RETRY.md
plan_ref: plans/schedule-retry-visibility.md
diagnosis:
  root_cause: "A permanent registration failure sets the Error screen state, and that state replaces the list. The Error screen holds the only Retry, so T4-SCHEDULE-RETRY-PERSIST keeps it through a refresh, and the list stays hidden until an admission."
  same_class: "The permission banner already sits above the screen through feedbackBannerOf. No other screen state stands for a reminder outcome: SKIPPED and RETRYABLE_FAILURE leave the screen alone."
requirements:
  - R1. WHEN a PERMANENT_FAILURE settlement names the current submission, the reducer shall set `reminderFailed` and keep the screen it had.
  - R2. WHILE `reminderFailed` is set, `failureBannerOf` shall return one banner with the copy `That reminder did not go through` and the RETRY slot as its one recovery.
  - R3. WHILE `reminderFailed` is set, WHEN the occurrences load or a filter is selected, the reducer shall project the current rows or empty state and emit no effect.
  - R4. WHILE `reminderFailed` is set, the presenter shall submit no registration on a resume, a refresh, a filter change or a row activation.
  - R5. WHILE `reminderFailed` is set, WHEN the user taps Retry twice before the registration settles, the presenter shall submit the failed submission once.
  - R6. The schedule presentation shall offer RETRY only as the recovery of the failure banner, never as the primary action of a screen state.
  - R7. WHEN an ADMITTED settlement names the current submission, the reducer shall clear `reminderFailed` and keep the screen.
  - R8. WHEN a SKIPPED or RETRYABLE_FAILURE settlement arrives, or a settlement names another occurrence, the reducer shall keep `reminderFailed` unchanged.
  - R9. WHILE `reminderFailed` is set and the permission is BLOCKED, the schedule presentation shall offer the failure banner and the permission banner together.
  - R10. ScheduleScreen shall draw the failure banner, then the permission banner, above the screen state and its primary action.
forbid:
  - A change to the reminder scheduler, to persisted reminder data, to a dependency or to the notification-permission contract
  - A registration that the user's Retry tap or reminder action did not ask for
non_goals:
  - "A dismiss or show-list action. The decision rejects both: each adds a step and can hide the recovery."
  - "A new banner copy. The banner keeps the Error text `That reminder did not go through`."
  - "A reminder action for another occurrence while the banner shows. As on base, it replaces the submission that Retry replays, and its admission clears the flag."
  - "A resume that replays the failed submission, or the rebuilding of a revoked reminder (issue 610)."
  - "Compose tests, glyphs and tokens of the schedule screen (T4-SCHEDULE-UI-SYMBOL-CHROME)."
acceptance:
  - "A1 [R1][R3][R4][R5][R7] ScheduleUiTest `A1 a refresh keeps the one retry and its admission shows the refreshed list` - after ENQUEUE_SUBMIT_FATAL, a resume and a refresh with a second occurrence keep one failure banner with RETRY, no permission banner and no new registration. Two Retry taps register once. The screen is the same before and after the admission: the property-a Routine row, then the property-b Annual row (dod)."
  - "A2 [R1][R3][R5][R7] ScheduleUiTest `A2 a filter change keeps the one retry and its admission shows the filtered list` - after ENQUEUE_SUBMIT_FATAL, a Routine filter keeps the failure banner with RETRY and registers nothing. Two Retry taps register once. The Routine row alone shows before and after the admission (dod)."
  - "A3 [R3][R4][R8] ScheduleUiTest `A3 viewing filtering and failing again keep the current screen under the one retry` - after the failure, a row activation navigates once and an Exit filter shows FilteredEmpty(EXIT). A second permanent failure and a retryable failure keep the banner. A cleared filter and an empty refresh show NoContentEmpty, with three registrations in all (dod)."
  - "A4 [R9] ScheduleUiTest `A1 retry at API 33 reads again and a grant revoked since then stops it` - after a permanent failure and a revoked grant, Retry registers nothing. The state offers the failure banner with RETRY and the permission banner with OPEN_SETTINGS (dod)."
  - "A5 [R1][R2][R6][R7][R8] Each test of the table in `## Changed tests` asserts what its row states, and every other ScheduleUiTest test passes unchanged in the same Gradle run, 78 tests in all (dod)."
  - "A6 [R10] UI verification - no verify skill covers a schedule file, and no code outside the schedule package calls ScheduleScreen, so no ui-verify run applies. The DoD compiles ScheduleScreen.kt. Its banner order is reviewer-verified against the diff."
  - "A7 RED first - with the new and changed tests on the base of this card, the DoD exits 1. Test compilation fails, because `failureBannerOf` and `reminderFailed` do not exist. The exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.schedule.ScheduleUiTest"
dod_exit: 0
dod_assert: ScheduleUiTest passes - after a permanent failure, the current rows or empty state stay on screen under one failure banner that holds the one Retry. A resume, a refresh, a filter change and a row activation register nothing, two Retry taps register once, an admission removes the banner, and a blocked permission adds its own banner. Every other test passes.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail a named test - M1 a permanent failure leaves the flag unset (A1, A2, A3, A4, A5); M2 an admission keeps the flag (A5); M3 a refresh under a failure keeps the old screen (A1, A3); M4 a filter change under a failure keeps the old screen (A2, A3); M5 the failure banner never shows (A1 to A5); M6 the failure banner always shows (A5); M7 the banner offers OPEN_SETTINGS (A1 to A5); M8 the banner drops its copy (A5); M9 a skipped settlement clears the flag (A5); M10 a retryable settlement clears the flag (A3); M11 a settlement for another occurrence applies (A5); M12 the in-flight guard of submit is off (A1, A2)
doc_sync: None after merge.
---

# T4-SCHEDULE-LIST-WITH-RETRY

## Deliverable
After a failed reminder registration, the schedule shows the current list or its empty state under a banner that holds the one Retry (issue #623).
Changed: `ScheduleUiState` gains `reminderFailed`, `SchedulePresentation` gains `failureBannerOf`, and `ScheduleScreen` draws that banner.
Removed: the `Error` screen state, `ScheduleRecovery`, and the reducer helpers `refresh` and `withoutError`.

## Why
Issue #623 is a follow-up of #610 (T4-SCHEDULE-RETRY-PERSIST, a non-goal there).
`settle` sets `ScheduleScreenState.Error` on a permanent failure (`ScheduleModels.kt:405-412` on 34fc5013).
`refresh` keeps that Error through a refresh and a filter change (`:337-338`), because it offers the only Retry (`:141`).
So a Retry that keeps failing, for example under a revoked permission, hides the list until an admission.
The `feedback-banner` row of `context/DESIGN.md` (line 1716) lets an Error banner persist with exactly one recovery.

## Decision
The owner asked for Codex advice on 2026-12-20, and it decides: a persistent banner above the current list or empty state holds the one Retry.

## Design notes
- `reminderFailed` has one way in, a PERMANENT_FAILURE settlement, and one way out, an admission. That is the life of the old Error screen.
- While the flag is set, a submission is always there for Retry: only an admission clears the submission, and it clears the flag in the same step.
- While a Retry is in flight, its submission is unsettled and the banner stays. A second tap then submits nothing (REQ-022).
- `OccurrencesLoaded` and `FilterSelected` call `project` again, as before T4-SCHEDULE-RETRY-PERSIST. `refresh` and `withoutError` have no Error left to guard.
- The screen keeps its own primary action under the banner: CLEAR_FILTER on FilteredEmpty, NEXT on NoContentEmpty, none on Content and Loading.
- `failureBannerOf` returns a `ScheduleFeedbackBanner` whose recovery is a `ScheduleSecondaryAction`, the type of the permission banner. So the screen still has at most one primary action (REQ-030).
- `ScheduleScreen` draws the failure banner first, then the permission banner. The failure banner holds the action the user took last.
- Rejected, as the advice lists: the full-screen Error hides usable rows; a dismiss or show-list action adds a step; a retry on refresh breaks the explicit Retry.
- UI verification: no verify skill covers a schedule file (`verify-main-screen` covers the main screen only). No code outside the schedule package calls `ScheduleScreen` or `SchedulePresenter`, so no device run can reach it.
- The R4 receipt comments at the end of `ScheduleUiTest.kt` record earlier cards. This card leaves them unchanged, as T4-SCHEDULE-RETRY-PERSIST does.

## Changed tests
The decision replaces the full-screen Error. Each test below changes only for that reason; no test is deleted.

| Test | Before | Now |
| --- | --- | --- |
| `A1 a refresh keeps the one retry and its admission shows the refreshed list` | Error screen with the RETRY primary action | the failure banner holds RETRY; the screen is the same before and after the admission (helpers `assertOneRetry`, `retryTwiceAndAdmit`) |
| `A2 a filter change keeps the one retry and its admission shows the filtered list` | as A1 | as A1, with the Routine row |
| `A1 retry at API 33 reads again and a grant revoked since then stops it` | the permission recovery | adds the failure banner with RETRY and the permission banner with OPEN_SETTINGS |
| `REQ-019 every permanent cause discards the pending and errors with one recovery` | Error screen, recovery RETRY, slot RETRY | the screen before the settlement, and a failure banner with RETRY |
| `REQ-021 retry after a permanent failure re-registers the occurrence that failed` | Error screen after the failure | a failure banner after the failure |
| `A3 a retry that is admitted takes the error state down` | Error screen after the failure | a failure banner after the failure, none after the admission |
| `A3 a skipped settlement leaves the retry it did not resolve available` | three registrations | adds: the banner stays after the skipped settlement |
| `REQ-023 no id cause name or property id reaches the error state or the recovery` | screen and permission recovery text | adds the failure banner text, which must exist |
| `A2 the failure banner says what failed and offers the retry as its one recovery` (was `A2 the error state says what failed and offers the retry as its only action`) | Error content and one primary action | the banner copy and the recovery `ScheduleSecondaryAction(RETRY, RETRY)` |
| `REQ-009 each screen state declares at most one action slot and never a collection` | five states, Error with RETRY | four states: the Error pair leaves with the state |
| `A1 each acting state declares one named action and the rest declare why they do not` | Error declares the RETRY action | the Error line leaves with the state; the A2 banner test asserts the RETRY name |
| helper `everyScreenState`, used by three tests | five states | four states |

## Order with other cards
- The base cards T4-SCHEDULE-RETRY-PERSIST (#610) and T4-SCHEDULE-LISTED-COUNT (#614) are merged.
- T4-SCHEDULE-UI-SYMBOL-CHROME (todo, never run) lists the same three files. Row 1 of its glyph table named the `RETRY` slot of the `Error` state.
- The registration commit of this card changed that row to the Retry of the failure banner, so that card needs no amendment.
- No other card that is not merged lists a schedule file.

## Size estimate
The prototype on origin/master 34fc5013 changes 130 lines: 58 in `ScheduleModels.kt`, 5 in `ScheduleScreen.kt` and 67 in `ScheduleUiTest.kt`.
`ScheduleModels.kt` deletes 39 lines: the Error state, `ScheduleRecovery`, `refresh` and `withoutError`. The test file replaces Error expectations and adds one test.
The owner's rule caps a card PR at 150 changed lines. The budget is that cap.
The budget counts the added and deleted lines of every file in the card PR, run records included.
Register this card and `plans/schedule-retry-visibility.md` before the run. A later edit of this card in the card PR counts toward the budget.
The prototype leaves 20 lines for run records. The lane records its run in at most 15 lines.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of ScheduleUiTest passes.

## Attempt evidence
Prototype of 2026-12-20 in a scratch worktree on origin/master 34fc5013.
- RED, tests only: the DoD exits 1 in 41 s. `compileDebugUnitTestKotlin` fails with `Unresolved reference 'failureBannerOf'` and `No parameter with name 'reminderFailed' found`.
- GREEN: the DoD exits 0 in 54 s, 78 of 78 tests pass.
- DoD: the `dod_command` exits 0, 78 of 78 tests pass.

Card run of 2026-12-20 on origin/master 91f74661. RED commit 4bd22ba6 holds the tests only.
- RED: the DoD exits 1. Test compilation fails with `Unresolved reference 'failureBannerOf'` and `No parameter with name 'reminderFailed' found`.
- Behavioural RED: with both names stubbed on base, the DoD exits 1 and 10 of 78 tests fail, for example REQ-019 on the Error screen.
- GREEN and DoD: the DoD exits 0, 78 of 78 tests pass. Each of the 12 mutants below fails its named test again.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | `A1 a refresh keeps the one retry and its admission shows the refreshed list` | pass |
| A2 | `A2 a filter change keeps the one retry and its admission shows the filtered list` | pass |
| A3 | `A3 viewing filtering and failing again keep the current screen under the one retry` | pass |
| A4 | `A1 retry at API 33 reads again and a grant revoked since then stops it` | pass |
| A5 | the `## Changed tests` rows and ScheduleUiTest, 78 of 78 in one run | pass |
| A6 | ScheduleScreen.kt compiles in the DoD; banner order for the reviewer | compiled |
| A7 | RED above, exit 1 | pass |

| Mutant | Change | A failing test |
| --- | --- | --- |
| M1 | a permanent failure leaves the flag unset | `REQ-019 every permanent cause discards the pending and errors with one recovery` |
| M2 | an admission keeps the flag | `A3 a retry that is admitted takes the error state down` |
| M3 | a refresh under a failure keeps the old screen | `A1 a refresh keeps the one retry and its admission shows the refreshed list` |
| M4 | a filter change under a failure keeps the old screen | `A2 a filter change keeps the one retry and its admission shows the filtered list` |
| M5 | the failure banner never shows | `A2 the failure banner says what failed and offers the retry as its one recovery` |
| M6 | the failure banner always shows | `A3 a retry that is admitted takes the error state down` |
| M7 | the banner offers OPEN_SETTINGS instead of RETRY | `A1 retry at API 33 reads again and a grant revoked since then stops it` |
| M8 | the banner drops its copy | `A2 the failure banner says what failed and offers the retry as its one recovery` |
| M9 | a skipped settlement clears the flag | `A3 a skipped settlement leaves the retry it did not resolve available` |
| M10 | a retryable settlement clears the flag | `A3 viewing filtering and failing again keep the current screen under the one retry` |
| M11 | a settlement that names another occurrence applies | `A3 a settlement that does not name the current submission changes nothing` |
| M12 | the in-flight guard of submit is off | `A1 a refresh keeps the one retry and its admission shows the refreshed list` |

Each mutant ran alone in `ScheduleModels.kt`, and the file was restored and compared by SHA-256. No mutant failed to compile.
No mutant targets `ScheduleScreen.kt`: no test runs Compose, so A6 is reviewer-verified.

## PR summary

### What
After a failed reminder registration, the schedule list or its empty state stays on screen under a banner that holds the one Retry.

### Why / Intent
Issue #623: a Retry that keeps failing hid the list until an admission.

### How / Behaviour
A permanent failure sets `reminderFailed` instead of the Error screen. `failureBannerOf` draws the banner; an admission clears it.

### System impact
`ScheduleModels.kt` and `ScheduleScreen.kt` in the app schedule package. No scheduler, stored data or permission change.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`ScheduleUiTest` gains 1 test and changes 11 tests and one helper for the banner. Twelve mutants each fail a named test.

### Risk
Low. The Error screen state leaves the sealed type; no code outside the schedule package uses it.

### Ownership
Card T4-SCHEDULE-LIST-WITH-RETRY, issue #623.

### Docs
None.
