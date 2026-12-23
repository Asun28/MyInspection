---
id: T2-CAP2-UI-PAGE-STEPS
title: CapturePage holds the next step of the screen until no save is left, and CaptureState has the words for a rated item and a failed save
status: todo
depends_on: [T2-CAP2-UI-STATUS-SAVE, T2-CAP2-UI-CAPTURE-STATE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePage.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureState.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePageTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CaptureStateTest.kt
  - specs/tasks/T2-CAP2-UI-PAGE-STEPS.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'keepRecorded\\|canLeave\\|statusWord(' on the prototype of T2-CAP2-UI-STATUS-SAVE (2026-12-24), android/app/src: CapturePage.kt, CaptureState.kt and their tests. T2-CAP2-UI-CAPTURE-ROOMS adds one more caller, statusWord( in CaptureScreen.kt, and statusWord keeps its form."
requirements:
  - R1. WHEN the screen asks for a step, CapturePage shall give it back at once if no save or read runs, and otherwise after it. WHEN a save starts before the screen has done the step, CapturePage shall take the step back until that save is over. Of several steps that wait, only the last one shall come back.
  - R2. CapturePage shall keep a step as data until the screen says that it is done, and then not give it again. A step that the screen cannot see at that moment shall stay.
  - R3. IF a save fails, THEN the waiting step shall wait until a second try is stored or the user gives the save up. Until then CapturePage shall take no other step.
  - R4. CapturePage shall keep the last draft that it could read. WHILE a failed save has no answer, it shall keep the draft of that save, also when a new read has another one or fails.
  - R5. The text of an item shall hold its status in words and the evidence that core still needs.
  - R6. The text of a failed save shall name the status, the item and the room. IF the draft does not have the item, THEN the text shall name only the status.
  - R7. IF the read of core throws, THEN the read of the page shall end without a draft.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - An Android view, activity or context type in CapturePage.kt or CaptureState.kt
  - A callback of a screen that CapturePage keeps
  - A completeness rule in :app: the texts show only the status and the gaps that core gives
non_goals:
  - "The steps themselves, the adverse statuses of the sheet and every composable (T2-CAP2-UI-STATUS-BUTTONS)"
  - "The note (T2-CAP2-UI-NOTE-RULES)"
  - "A step that survives the end of the process: a save that runs then is lost too"
acceptance:
  - "A1 [R1][R2] CapturePageTest - without a save a step comes back at once. A rating before the screen does the step takes it back, also while the read after the save runs, and a stepDone in that time does not drop it. After that read the step is there again. After stepDone it is gone, and a further read does not bring it again. Of two steps during another save the second one comes back (dod)."
  - "A2 [R3][R4] CapturePageTest - after a failed save whose read fails too, the step does not come back, another step is not taken, and the last draft is still there. After a second try that is stored the first step comes back. After another failed save, whose read gives another draft, the draft of that save is still there, and the step comes back only when the user keeps the recorded status. After a read without a draft the last draft is still there too (dod)."
  - "A3 [R5] CaptureStateTest - an item rated FAIR with two gaps reads Fair · Photo needed · Note needed, and one rated GOOD without a gap reads OK (dod)."
  - "A4 [R6] CaptureStateTest - of two rooms, a failed save for the second item of the second room names that status, that item and that room. For an unknown item the text names the status alone (dod)."
  - "A5 [R7] CapturePageTest - a page that reads with readCapture is not busy and has no draft after core throws. This test also passes on the test commit, because readCapture of T2-CAP2-UI-CAPTURE-STATE already gives null then (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed tests and stubs: ask does nothing, the last draft is never kept, the text of an item holds only the gaps, and the text of a failure holds the stored keys. A1 to A4 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CapturePageTest passes - a step waits for the save and for the answer to a failed one, and comes back once. CaptureStateTest passes - the text of an item and the text of a failed save. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a step stays when a save starts (A1); a step comes back before the read after the save (A1); the first of two steps wins (A1); a step that is done comes back (A1); stepDone drops a step that still waits (A1); a step comes back after a failed save without an answer (A2); a second try drops the step (A2); keep recorded drops the step (A2); another step is taken while a failed save waits (A2); a failed read drops the last draft (A2); a new draft replaces the draft of the failed save (A2); the text of an item loses the status (A3); it loses the gaps (A3); it shows the stored key (A3); the failure names the first room (A4); the failure names the first item of the room (A4); the failure shows the stored key (A4); an unknown item reads null (A4); readCapture lets the exception of core through (A5)
doc_sync: None after merge.
---

# T2-CAP2-UI-PAGE-STEPS

## Deliverable
The rules that the status buttons need, without a composable (issue #706, screen fix 3).
Changed: `CapturePage.kt` with the next step of the screen, `CaptureState.kt` with two texts, and their two test classes.

## Why
`context/DESIGN.md`, `inspection-capture-scaffold`: room changes cross a save barrier, and a failure keeps the edits and offers Retry.
A rotation during a save makes a new activity. A kept callback would then call the old one.

## Design notes
- `CaptureStep` is an empty interface. The screen adds its own steps as data, and the page only gives them back. So the screen that is present after a rotation does the step.
- A step that waits is dropped when the user asks for another one. The user can only want the last one.
- `step` is computed from the asked step and `canLeave`, and not stored when the save ends. The user can rate an item in the moment between the end of the save and the step. A stored step would then leave the page during the new save, and nobody would hear that the save failed.
- The screen names a failed save from `lastDraft`. So the message holds the item and the room also when the draft cannot be read.

## Order
- T2-CAP2-UI-STATUS-SAVE and T2-CAP2-UI-CAPTURE-STATE merge before, because they add the changed files.
- T2-CAP2-UI-STATUS-BUTTONS and T2-CAP2-UI-NOTE-RULES follow and need this card.
- This card shares no file with T2-CAP2-UI-SETUP and T2-CAP2-UI-CAPTURE-ROOMS, so it can run beside them.

## Size estimate
A prototype changes 80 lines: `CapturePage.kt` 21, `CaptureState.kt` 12, `CapturePageTest.kt` 33, `CaptureStateTest.kt` 14.
The drafter compiled the prototype and its tests with the Kotlin compiler and ran them with TestNG, without Gradle, 2026-12-24: the tests pass, and each mutant of the hygiene line fails a test that it names. A copy with the stubs of the RED fails the tests of each item that the RED names. The version before the last repair also passed in one Gradle run on a stack of the prototypes. The repair has no Gradle run. Not run: the DoD and the RED on the branch of this card.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection package passes.

## Attempt evidence

| Item | Proof | Result |
| --- | --- | --- |
| A1 | CapturePageTest `a step goes when a save starts and comes back after it, and any screen can then do it` | pass |
| A2 | CapturePageTest `a failed save holds the step until a second try is stored or the user gives the save up` and `a read without a draft can run again` | pass |
| A3 | CaptureStateTest `a rated item reads its status and its gaps` | pass |
| A4 | CaptureStateTest `a failed save names its status, its item and its room` | pass |
| A5 | CapturePageTest `a read that throws in core ends without a draft, so the page is not busy for ever` | pass |
| A6 | The `dod_command` on the test commit 200ea653: 18 tests completed, 5 failed, each at an assertion. A1 failed because `step` gave null for the first step. Both tests of A2 failed because `lastDraft` was null. A3 failed with `expected [Fair · Photo needed · Note needed, OK] but found [Photo needed · Note needed, ]`. A4 failed because the text held the stored keys | exit 1 |
| Size | 90 changed lines outside this card file (83 added, 7 deleted), of 120 | pass |

In the RED run the test of A5 passed, as A5 says. Mutant S08 shows that it can fail.

Changed after the prototype: `lastDraft` is computed from the last read and the draft of the failed save. In the prototype it kept the draft of the failed save after the user gave that save up, although the page had read a later draft, against R4. The assertion after `keepRecorded` in the test of A2 covers this, and mutant P12 fails it.
Added after the test commit: one more failed try in the test of A2. It shows that a second try keeps the draft of the save. Mutants P13 and P14 fail it.

Mutants on the implementation, in one Gradle run, each on its own copy of the source file and its tests. The unchanged copies passed in the same run.

| Mutant | Failing test |
| --- | --- |
| P01 a step stays when a save starts | A1 |
| P02 a step comes back before the read after the save | A1 |
| P03 the first of two steps wins | A1 |
| P04 a step that is done comes back | A1 |
| P05 stepDone drops a step that still waits | A1 |
| P06 a step comes back after a failed save without an answer | A2 |
| P07 a second try drops the step | A2 |
| P08 keep recorded drops the step | A2 |
| P09 another step is taken while a failed save waits | A2 |
| P10 a failed read drops the last draft | A2 |
| P11 a new draft replaces the draft of the failed save | A2 |
| P12 the draft of the failed save stays after the user gave it up | A2 |
| P13 a second try takes the draft of the page | A2 |
| P14 a second try takes the last read draft | A2 |
| S01 the text of an item loses the status | A3 |
| S02 it loses the gaps | A3 |
| S03 it shows the stored key | A3 |
| S04 the failure looks in the first room | A4 |
| S05 the failure names the first item of the room | A4 |
| S06 the failure shows the stored key | A4 |
| S07 an unknown item reads null | A4 |
| S08 readCapture lets the exception of core through | A5 |
| S09 the failure names the first room | A4 |

Guard sweep. `step`: P01 and P06. `ask`: P09. `stepDone`: P05. `lastDraft`: P11 and P12. The last read: P10. `failure`: the room S04, the item S05, the unknown item S07.
