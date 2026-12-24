---
id: T2-CAP2-UI-NOTE-RECOVERY
title: After a failed save CapturePage sends the open note only with an answer that a new read gave, and the user can try again or go back to the text
status: todo
depends_on: [T2-CAP2-UI-NOTE-RULES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePage.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePageTest.kt
  - specs/tasks/T2-CAP2-UI-NOTE-RECOVERY.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'NoteEdit(\\|goOn(\\|retry' on the prototype of T2-CAP2-UI-NOTE-RULES (2026-12-24), android/app/src/main: CapturePage.kt only. T2-CAP2-UI-STATUS-BUTTONS calls retry in CaptureScreen.kt, and retry keeps its form."
requirements:
  - R1. WHEN a save fails for the item of the open note, or for an item that has a status in the draft, CapturePage shall treat the stored answer of that item as unclear. This shall last until a read gives the item with a status or a later save of the item is confirmed, also after the user gave up the note.
  - R2. WHILE the stored answer of the item of the open note is unclear, CapturePage shall send no note and give no step. WHEN a step is asked for, it shall first read the draft again.
  - R3. IF that read does not give the item with a status, THEN CapturePage shall report the note as failed and keep its text, without a save.
  - R4. WHEN a read gives the item of the open note with a status while its stored answer is unclear, the note shall take the status and the stored note of its item from that read, and shall keep the typed text.
  - R5. WHEN the user tries a failed note again, CapturePage shall store the text that is open now with the status that core last showed, and never send the failed answer again.
  - R6. WHEN the user rates an item whose stored answer is unclear, CapturePage shall send nothing and read the draft again.
  - R7. WHEN the user goes back to the text of a failed note, CapturePage shall keep the text and drop the step that waits.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - An Android view, activity or context type in CapturePage.kt
  - A read that repeats without an action of the user
  - A way to drop typed text without an action of the user
non_goals:
  - "A read that shows a rated item as unrated when no save of that item failed: the page then has nothing but the draft to go by"
  - "A change of core, so that a save never fails after it stored the answer"
  - "The field, the buttons and the failure text (T2-CAP2-UI-NOTE)"
acceptance:
  - "A1 [R1][R2][R3][R5] CapturePageTest - a rating fails, and the read after it gives no draft, a draft without the item, or the item without a status. The user keeps the recorded status and wants to leave. The note is reported as failed, its text stays, no step comes, and core has got only the rating. A second try with the same read changes nothing. Then a read gives FAIR, either during the second try or by itself before it. The text goes to core with FAIR, and then the step comes (dod)."
  - "A2 [R1][R4][R6] CapturePageTest - the save of a note fails, but core has stored it. The user goes back to the text, types the old text and wants to leave. The old text goes to core before the step comes, when the read after the failure gave the new note, when it had no such item and when it gave no draft. A rating that a second try stores ends the doubt also without a draft: the next step stores the text with that rating. A rating while the draft shows the item without a status sends nothing and reads again, both after Keep editing and after Keep recorded. The next rating then goes to core with the note that this read gave. The same holds without an open note after a failed rating of an item that had a status. An item that had none can be rated again at once (dod)."
  - "A3 [R5][R7] CapturePageTest - the user types more after a failed save, and a second try stores the newest text and then gives the step. After another failed save Keep editing keeps the text and drops the step (dod)."
  - "A4 The tests of T2-CAP2-UI-NOTE-RULES pass with no change (dod, and reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test and one stub, a keepEditing that does nothing. A1 to A3 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CapturePageTest passes - after a save with an unclear result the note goes to core only with an answer that a new read gave, and no typed text is lost. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the page never doubts a failed save (A1); a draft without the item ends the doubt (A1); an item without a status ends the doubt (A1); the doubt stays after a good read (A1); a second try sends the answer that was never sent (A1); a step does not read again (A1); the doubt stays after a confirmed save (A2); the note takes only the status of the draft (A2); the old text counts as stored during the doubt (A2); a rating during the doubt goes to core with the note of the draft (A2); Keep recorded ends the doubt (A2); without an open note a failed rating gives no doubt (A2); an item that had no status cannot be rated again (A2); the note takes the answer of each draft, also after a confirmed save (A4); Keep editing gives the step (A3); Keep editing drops the text (A3)
doc_sync: None after merge.
---

# T2-CAP2-UI-NOTE-RECOVERY

## Deliverable
The note after a save with an unclear result (issue #706, screen fix 3).
Changed: `CapturePage.kt` and `CapturePageTest`.

## Why
Core can store an answer and then fail, for example in a query listener. The page then hears "failed", and core holds the new answer.
Each save of a note also writes the status. So a note with an old status would take back a rating that core has stored.
`context/DESIGN.md`, draft writes: after a failure the input stays in memory until it is saved or the user gives it up.

## Design notes
- This card stands apart from T2-CAP2-UI-NOTE-RULES, because both together pass 120 lines. No screen shows a note before T2-CAP2-UI-NOTE, so no user meets the state between them.
- After a confirmed save the note keeps the answer that it sent, and does not take the one of the draft. So a store that would change a note cannot start an endless row of saves.
- The doubt is kept by room and item, and not in the note. So it stays when the user gives up the note, and a later rating cannot replace a note that core has stored.
- An item that had no status before the failed rating has no older note, so a new rating can replace nothing. It needs no doubt, and the user can tap again.
- After such a rating the page also reports an open note that the user did not change. It cannot tell yet what core holds. `Keep recorded note` lets the user leave.
- A read that fails is not repeated by itself. Each tap on `Try again` or on a step makes one read.
- The report of R3 holds an answer that was never sent, because its status can be old. So a second try of a note always goes the way of a step and never sends `failed` itself. The second try of a rating sends the rating again, because the user chose that status.
- The drafter also ran a model check on the prototype, which is not part of this card: every order of 14 events over two items against a simple model of core. No order lost typed text without an answer of the user, and none sent an older status or note.

## Order
- T2-CAP2-UI-NOTE-RULES merges before; both change the same two files.
- This card shares no file with T2-CAP2-UI-STATUS-BUTTONS, T2-CAP2-UI-SETUP and T2-CAP2-UI-CAPTURE-ROOMS, so it can run beside them.
- T2-CAP2-UI-NOTE-STORE follows on the same two files. T2-CAP2-UI-NOTE then shows the note.

## Size estimate
A prototype changes 98 lines: `CapturePage.kt` 40, `CapturePageTest.kt` 58.
The drafter compiled the prototype with the Kotlin compiler and ran five test classes of the inspection package with TestNG, without Gradle, 2026-12-24: CapturePageTest, CaptureStateTest, CapturePlaceTest, InspectionReviewTest and InspectionFinishTest pass, and each mutant of the hygiene line fails a test that it names. A copy with the stubs of the RED fails the tests of each item that the RED names. This version also passed in one Gradle run on the stack of the prototypes up to T2-CAP2-UI-RESUME-PLACE. Not run: the DoD and the RED on the branch of this card.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection package passes.

## Attempt evidence

| Item | Proof | Result |
| --- | --- | --- |
| A1 | CapturePageTest `after a failed rating whose read does not show the item, the note goes to core only with the status that a later read gives` | pass |
| A2 | CapturePageTest `a note that core stored although its save failed does not stay when the user types the old text again`, `a rating that a second try stores ends the doubt, and a failed note starts a new one, also when the draft cannot be read`, `a rating during the doubt only reads the draft again, because its note can be old`, `the doubt also counts without an open note, but an item that had no status can be rated again` and `the doubt about one item leaves the note of another item alone` | pass |
| A3 | CapturePageTest `a failed note is stored by a second try, and the text can also be edited again` | pass |
| A4 | The diff of CapturePageTest only adds lines. The eleven earlier tests pass | pass |
| A5 | The `dod_command` on the test commit 6d814d2e: 33 tests completed, 5 failed, each at an assertion: the tests of A1 and A3 and three of the five of A2. The commit holds the changed test and the stub `keepEditing` | exit 1 |
| Size | 107 changed lines outside this card file (100 added, 7 deleted), of 120 | pass |

Two tests of A2 passed on the test commit: the second try of a rating, and the doubt about one item. They guard against a doubt that lasts too long or covers too much, and the page of the test commit had no doubt. Mutants R07, R09, R14, R21 and R22 show that they can fail.

Differences from the prototype:
- `rate` looks at the doubt before it looks for the item. So a rating also reads again when the draft is gone or has lost the item (R6).
- The report of a note that was not sent keeps `lastDraft` of the last save. That draft still names the item when the new read has lost it.
- `keepEditing` changes nothing after a failed rating, so it cannot drop the status that the user chose.

Order check, not committed: a throwaway test walked the orders of 26 events over the page and a small model of core with three items, one of them without a status. In this model core can store an answer and report a failure, and a read can give no draft, a draft without the item or the item without a status. All orders of 8 events, and a part of those of 9: 130359 distinct states, no fault. A fault is typed text or a chosen status that is gone, a new save or a step during the doubt, an old status or note in a save, a step before all is stored, a read that repeats itself, or a request that never ends.

Mutants on the implementation, each on its own copy of the class and its test. The unchanged copy passed, and each mutant failed a test.

| Mutant | Failing test |
| --- | --- |
| R01 the page never doubts a failed save | A1 and A2 |
| R02 a draft without the item ends the doubt | A1 and A2 |
| R03 an item without a status ends the doubt | A1 and A2 |
| R04 the doubt stays after a good read | A1, A2 and A3 |
| R05 a second try sends the answer that was never sent | A1 and A3 |
| R06 a step does not read again | A1 and A2 |
| R07 the doubt stays after a confirmed save | A2 |
| R08 the note takes only the status of the draft | A2 |
| R09 the old text counts as stored during the doubt | A2 |
| R10 a rating during the doubt goes to core with the note of the draft | A2 |
| R11 a rating during the doubt reads only when the draft has the item | A2 |
| R12 Keep recorded ends the doubt | A1 and A2 |
| R13 without an open note a failed rating gives no doubt | A2 |
| R14 a failed note gives no doubt when the draft is gone | A2 |
| R15 an item that had no status cannot be rated again | A2 |
| R16 the note takes the answer of each draft, also after a confirmed save | two tests of T2-CAP2-UI-NOTE-RULES (A4), A1, A2 and A3 |
| R17 Keep editing gives the step | A3 |
| R18 Keep editing drops the text | A3 |
| R19 Keep editing drops a failed rating | A3 |
| R20 the report of R3 is no failed note | A1 |
| R21 the doubt of any item holds the step | A2 |
| R22 the open note takes the answer of another item | A2 |
| R23 the report names the draft of the last read | A1 |
| R24 the read repeats without end | the order check; with the store of CapturePageTest this mutant never ends |
| N03, N08, N15, N18, N20 and N27 of T2-CAP2-UI-NOTE-RULES, on the changed lines | the tests of that card |

Guard sweep. `rate`: R10 and R11. `retry`: R05. `keepEditing`: R17 and R19. `goOn`: R06, R09, R20, R21 and R24. `store`: R01, R07, R13, R14, R15, N08 and N18. `endDoubts`: R02, R03, R04, R16 and R22.
