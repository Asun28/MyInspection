---
id: T2-CAP2-UI-STATUS-SAVE
title: CapturePage stores one status at a time with the stored note, shows what core holds after each save, and holds the page after a failed save
status: todo
depends_on: [T2-CAP2-SVC-CAPTURE-READ]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePage.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePageTest.kt
  - specs/tasks/T2-CAP2-UI-STATUS-SAVE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'roomSaver' 5ab15e5f -- android/app/src/main (2026-12-23): AppComposition.kt only, so no screen saves an answer yet. RoomSaveUseCase passes the note of the answer to setItemStatus, which replaces the stored note."
requirements:
  - R1. WHEN the user picks a status for a room id and an item id of the draft on the page, and it differs from the stored one, CapturePage shall store it with the note that this item has in that draft.
  - R2. WHILE a read or a save runs, CapturePage shall start no other save.
  - R3. WHEN a save ends, stored or not, CapturePage shall read the draft again and show it.
  - R4. IF core does not confirm the save, THEN CapturePage shall keep the failed save and not let the user leave until the user stores it again or keeps the recorded status.
  - R5. IF the read gives no draft, THEN CapturePage shall hold no draft and let the user read again.
  - R6. IF core rejects the save, is unavailable or throws, THEN stores shall return false.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - An Android view, activity or context type in CapturePage.kt
  - A status or a gap that the page computes instead of reading it from core
non_goals:
  - "The buttons, the sheet with the detailed statuses and the failure text: the card for the status buttons, first in the next set"
  - "The edit of a note, Not applicable, Mark remaining items OK and its Undo"
  - "A status on the last-shot panel of the camera (screen fix 4)"
acceptance:
  - "A1 [R1][R2][R3] CapturePageTest - two rooms hold the same item id with different notes. The stored status itself and an unknown room start no save. Two taps on another status make one save with the note of the item in its own room. While the read after the save waits, no save starts and the page cannot be left. Then the page shows the draft that core gives, can be left, and the next save carries the new note of that draft (dod)."
  - "A2 [R3][R4] CapturePageTest - after a failed save the page shows what core holds, cannot be left and takes no other status; the retry sends the same save; after a second failure the page is still held, and a retry that core confirms lets the user leave. On another page the choice to keep the recorded status lets the user leave (dod)."
  - "A3 [R5] CapturePageTest - a read without a draft leaves none on the page, and the next read shows the draft (dod)."
  - "A4 [R6] CapturePageTest - Saved gives true, and Rejected, Unavailable and an exception give false (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and a CapturePage whose rate stores only an unchanged status. A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.CapturePageTest"
dod_exit: 0
dod_assert: CapturePageTest passes - one save at a time with the stored note, a fresh read after each save, a failed save that holds the page, a read that can run again, and only a confirmed answer counts as stored.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the note is lost (A1); the item of another room gives the note (A1); the stored status is saved again (A1); two saves run at once (A1); a save starts during the read (A1); a confirmed retry keeps the failure (A2); a rejected save counts as stored (A4); no read follows a failed save (A2); a failed save lets the user leave (A2); a failed save is dropped (A2); an unavailable core counts as stored (A4)
doc_sync: None after merge.
---

# T2-CAP2-UI-STATUS-SAVE

## Deliverable
The save of a rating from the item card, without a composable (issue #706, screen fix 3).
New: `CapturePage.kt` and `CapturePageTest`.

## Why
`context/DESIGN.md`, card state `SAVE_FAILED`: the card keeps its value and navigation waits for recovery.
Issue #709, gap 1 names the risk: `setItemStatus` replaces the note of the item with the note of the answer, so a rating without the stored note deletes it.

## Design notes
- `rate` takes ids and reads the item from the draft of the object. So an old object of the page cannot bring back an old note, and two bedrooms with the same item ids stay apart.
- The page keeps this object with `retain`, as the Add property page keeps `PropertySave`. So a save outlives the activity.
- The read after a failed save matters: core can commit and then fail in a query listener. The page then shows the new status, and `Try again` stores the same answer once more without harm.
- `Keep recorded status` is the text of DESIGN.md for the same choice on the camera.
- The page of T2-CAP2-UI-CAPTURE-ROOMS reads the draft on its own. The card for the status buttons moves it onto this object. A prototype of that card changes 62 lines.

## Order
- T2-CAP2-SVC-CAPTURE-READ merges before, because this card uses its types.
- This card and T2-CAP2-UI-CAPTURE-STATE add different new files, so both can run side by side, and beside every property card.

## Size estimate
A prototype changes 119 lines: `CapturePage.kt` 50, `CapturePageTest.kt` 69.
The drafter ran a first form of this prototype once on 2026-12-24: green, and each of its mutants failed its test. A review then changed `rate` to take ids and extended the test. Not run, not even compiled: the present form, its four new mutants, and the RED run.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `CapturePageTest` passes.

## Attempt evidence

| Item | Proof | Result |
| --- | --- | --- |
| A1 | CapturePageTest `a status is stored once with the note of its own item, and the page then waits for the draft that core gives` | pass |
| A2 | CapturePageTest `a failed save shows what core holds and keeps the page until the save is confirmed or given up` | pass |
| A3 | CapturePageTest `a read without a draft can run again` | pass |
| A4 | CapturePageTest `only an answer that core confirms counts as stored` | pass |
| A5 | The `dod_command` on the test commit 89cd4d0a: 4 tests completed, 2 failed. A1 failed with `expected status=FAIR but found status=GOOD`. A2 failed because the page still held the draft from before the save | exit 1 |
| Size | 116 added lines outside this card file, of 120 | pass |

After the RED run, commit c24adafc changed only the condition in `rate`. A later test commit added the unknown item `roof` to the test of A1, and no assertion changed.

Mutants on the implementation, in two Gradle runs, each on its own copy of `CapturePage.kt` and of the test. The unchanged copy passed in both runs. Each mutant failed at an assertion of the test of the named item.

| Mutant | Failing test |
| --- | --- |
| M01 the note is lost | A1 |
| M02 the first item with this id in any room gives the note | A1 |
| M03 as M02, but only for a known room | A1 |
| M04 the stored status is saved again | A1 |
| M05 two saves run at once | A1 and A2 |
| M06 a save starts during the read | A1 |
| M07 a confirmed retry keeps the failure | A2 |
| M08 a rejected save counts as stored | A4 |
| M09 no read follows a failed save | A2 |
| M10 a failed save lets the user leave | A2 |
| M11 a failed save is dropped | A2 |
| M12 an unavailable core counts as stored | A4 |
| M13 another status is stored while a failed save is open | A2 |
| M14 the page can be left during the read | A1 |
| M15 an exception counts as stored | A4 |
| M16 `keepRecorded` does nothing | A2 |
| M17 the first item of the room is stored for an unknown item | A1 |

Guard sweep. `rate`: the room lookup M02 and M03, the item lookup M17, the open failure M13, the stored status M04. `update`: the running work M05. `canLeave`: M10 and M14. `stores`: M08, M12 and M15.
Without a mutant: the early return of `rate` without a draft and the null check of `retry`. The types need both, because there is no draft or save to use.
