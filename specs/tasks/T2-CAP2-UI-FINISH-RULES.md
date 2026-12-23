---
id: T2-CAP2-UI-FINISH-RULES
title: InspectionFinish starts one finish at a time, never with missing evidence, and tells a finish from a refusal and a failure
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionFinish.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/InspectionFinishTest.kt
  - specs/tasks/T2-CAP2-UI-FINISH-RULES.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'InspectionFinalizer\\|finalizer' on f1c4a695 (2026-12-24), android/app/src/main: AppComposition.kt only, so no screen finishes an inspection yet."
requirements:
  - R1. WHEN the user finishes an inspection for which Review lists no missing item, InspectionFinish shall call core once with the id of that inspection, also after a second tap.
  - R2. WHILE Review lists a missing item, during a run and after a finish, InspectionFinish shall start nothing. After a refusal or a failure it shall allow the next run.
  - R3. WHEN core answers that the inspection is finalized, now or already, finish shall give FINISHED. IF core refuses the inspection as incomplete, THEN it shall give INCOMPLETE. IF core gives any other answer or throws, THEN it shall give FAILED.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A completeness rule in :app: finalize in :core stays the authority
  - An Android view, activity or context type in InspectionFinish.kt
non_goals:
  - "The page, the dialog about the permanence, and the messages after INCOMPLETE and FAILED (the page card of issue #771, after the photo cards)"
  - "A read of core that gives the same answer as finalize (the follow-up in :core that the plan names)"
  - "The reports after a finish (the report cards)"
acceptance:
  - "A1 [R1][R2] InspectionFinishTest - with a missing item no run starts, and two taps make one run. After a failure and after a refusal the next run starts, and after a finish none. Three runs call core three times with the id of the inspection (dod)."
  - "A2 [R1][R3] InspectionFinishTest - Finalized and RejectedAlreadyFinalized give FINISHED, RejectedIncomplete gives INCOMPLETE, and RejectedNotFound, Unavailable, a rejected draft and an exception give FAILED. Core writes down each call before it answers, and each of the seven runs calls it once with the id of the inspection (dod)."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and stubs: run starts without a check, and finish gives FAILED for each answer. A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: InspectionFinishTest passes - one finish at a time, a new run after a refusal or a failure, and the meaning of each answer of core. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a run starts with a missing item (A1); two runs start at once (A1); a run starts after the finish (A1); no run starts after a refusal (A1); no run starts after a failure (A1); one finish calls core twice (A2); a second call follows an exception (A2); an inspection that is already finalized is a failure (A2); a refused one is a failure (A2); an exception escapes (A2)
doc_sync: None after merge.
---

# T2-CAP2-UI-FINISH-RULES

## Deliverable
The one finish of an open Review page, without a composable (issue #771).
New: `InspectionFinish.kt` and `InspectionFinishTest`.

## Why
Issue #771: no screen can finish an inspection.
`context/DESIGN.md`, interaction table: `Finish inspection` shows the dialog `FINALIZE_CONFIRMATION` only without missing items, and the confirmed finish goes to core.

## Design notes
- Core can commit and then fail in a query listener. The user then sees a failure and taps again, and core answers that the inspection is already finalized. That is a finish, not an error.
- Finalize checks more than the gaps that Review lists. So INCOMPLETE can follow the confirmation, and the page then shows it.
- `InspectionFinish` follows `InspectionStart` of T2-CAP2-UI-SETUP-FORM: the page keeps it with `retain`, so a finish outlives the activity.

## Order
- `AppServices.finalizer` and its types have merged, so this card needs no other card.
- This card adds two new files, so it runs beside every other registered card. The page card of issue #771 uses it.

## Size estimate
A prototype changes 78 lines: `InspectionFinish.kt` 38, `InspectionFinishTest.kt` 40.
The drafter compiled the prototype and its tests with the Kotlin compiler and ran them with TestNG, without Gradle, 2026-12-24: the tests pass, and each mutant of the hygiene line fails a test that it names. A copy with the stubs of the RED fails the tests of each item that the RED names. Not run: the DoD and the RED on the branch of this card.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection package passes.

## Attempt evidence

| Item | Proof | Result |
| --- | --- | --- |
| A1 | InspectionFinishTest `two taps make one finish, a failure or a refusal allows the next, and missing evidence or a finished inspection starts none` | pass |
| A2 | InspectionFinishTest `an inspection that core has finalized is finished, and each other answer is not` | pass |
| A3 | The `dod_command` on the test commit 2017a118: 20 tests completed, 2 failed, each at an assertion. A1 failed with `expected [0] but found [1]`, because a run started with a missing item. A2 failed because each of the seven results was FAILED | exit 1 |
| Size | 77 changed lines outside this card file (77 added, 0 deleted), of 120 | pass |

Added after the prototype: in the test of A1, a tap with two missing items after the refusal, and the end of the run after the refusal.

Order check, not committed: a throwaway test compared `InspectionFinish` with a model of R1 and R2 after each event, for each possible order of up to 7 events (a tap with 0, 1 or 2 missing items, and the end of a run with each result). 20209 orders, no difference.

Mutants on the implementation, in two Gradle runs, each on its own copy of the source file and its test. The unchanged copies passed in both runs.

| Mutant | Failing test |
| --- | --- |
| F01 a run starts with a missing item | A1 |
| F02 two runs start at once | A1 |
| F03 a run starts after the finish | A1 |
| F04 no run starts after a refusal | A1 |
| F05 no run starts after a failure | A1 |
| F06 one finish calls core twice | A2 |
| F07 a second call follows an exception, and its exception escapes | A2 |
| F07b a second call follows an exception, and its exception is caught | A2 |
| F08 an inspection that is already finalized is a failure | A2 |
| F09 a refused one is a failure | A2 |
| F10 an exception escapes | A2 |
| F11 only one missing item stops a run | A1 |
| F12 only two or more missing items stop a run | A1 |

Guard sweep. `isRunning`: F02. `missing > 0`: F01, F11 and F12. `result == FINISHED`: F03, F04 and F05. The `catch`: F10.
