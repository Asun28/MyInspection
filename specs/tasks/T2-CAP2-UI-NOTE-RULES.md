---
id: T2-CAP2-UI-NOTE-RULES
title: CapturePage holds one open note, stores its text before the next step, and keeps typed text until core has it or the user gives it up
status: todo
depends_on: [T2-CAP2-UI-PAGE-STEPS]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePage.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePageTest.kt
  - specs/tasks/T2-CAP2-UI-NOTE-RULES.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'keepRecorded\\|canLeave\\|\\.rate(\\|\\.ask(' on master 30a9482a, android/app/src: only CapturePage.kt and CapturePageTest.kt. T2-CAP2-UI-STATUS-BUTTONS adds calls in CaptureScreen.kt, and each keeps its meaning."
requirements:
  - R1. WHEN the screen asks for the note of a rated item, CapturePage shall open it with its stored text. It shall open no note for an item without a status.
  - R2. WHEN a step is asked for and the typed text differs from the stored note, CapturePage shall first store the text with the stored status, and do the step only after core confirms it.
  - R3. CapturePage shall compare the typed text with the answer that core last confirmed. So a draft that cannot be read, or that no longer has the item, shall not hide typed text.
  - R4. IF the user types during a save or before the screen has done a step, THEN CapturePage shall store the newer text too before the step is done.
  - R5. CapturePage shall store a note without its outer spaces, and a blank note as none.
  - R6. IF the save of a note fails, THEN CapturePage shall keep the typed text and give no step until the text is stored or the user keeps the recorded note.
  - R7. WHEN the user rates an item, CapturePage shall keep typed text in the note. A failed rating shall not count as a failed note, and the next save of the note shall carry the status that core then confirmed.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - An Android view, activity or context type in CapturePage.kt
  - A note without a status, or a status that the user did not choose
  - A way to drop typed text without an action of the user
non_goals:
  - "A failed save that core stored all the same, the second try of a note and the return to its text (T2-CAP2-UI-NOTE-RECOVERY). No screen shows a note before that card"
  - "The note that opens after an adverse rating, and the save when the page loses its window (T2-CAP2-UI-NOTE)"
  - "The text field, the buttons and the failure text (T2-CAP2-UI-NOTE), and the phrases (T2-CAP2-UI-PHRASES)"
  - "The save after a pause in the typing (T2-CAP2-UI-NOTE-AUTOSAVE). Until that card merges, the text typed since the last save is lost when the process ends"
acceptance:
  - "A1 [R1][R2][R4][R5] CapturePageTest - an unchanged note starts no save, and the step comes at once. Text typed before the screen does that step takes the step back and goes to core without its outer spaces and with the stored status. No step comes while that save or the save of the newer text runs. A blank note is stored as none, and only then the note of the other room opens. Its text is stored too when it equals the note of an item that was rated in between (dod)."
  - "A2 [R2][R3][R6] CapturePageTest - the draft cannot be read after a save, or it has lost the item. Text typed during that save goes to core with the ids of the last draft. A rating during that save starts nothing. When the save fails, it is reported as a failed note, and no step comes. Keep recorded closes the note, and the step comes without a further save (dod)."
  - "A3 [R1][R7] CapturePageTest - a rating goes to core with the stored note and not with the typed text. When it fails, no note is reported as failed, and the typed text stays. After a second try that is stored the next step stores the typed text with the new status. An item without a status has no note to open (dod)."
  - "A4 The tests of T2-CAP2-UI-STATUS-SAVE and T2-CAP2-UI-PAGE-STEPS pass with no change to an assertion (dod, and reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test and one stub: no note opens. A1 to A3 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CapturePageTest passes - typed text is stored before the next step, and it survives a failed save, a failed rating, a lost draft and a lost item. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the step comes before the save (A1); typing leaves a step that the screen has not done yet (A1); the text of the save replaces the newer text (A1); a blank note is stored as an empty text (A1); the outer spaces stay (A1); the note goes with another status (A1); the note of another item opens before the text is stored (A1); the answer of another room counts as the stored note (A1); a lost draft hides typed text (A2); a lost item hides typed text (A2); a save after a lost draft has no inspection id (A2); keep recorded keeps the typed text of a failed note (A2); a rating during the save of a note hides that the note failed (A2); a rating takes the typed text (A3); the old status comes back with the next note (A3); a failed rating counts as a failed note (A3); an item without a status opens a note (A3)
doc_sync: None after merge.
---

# T2-CAP2-UI-NOTE-RULES

## Deliverable
The rules of the note of an item, without a composable (issue #706, screen fix 3).
Changed: `CapturePage.kt` and `CapturePageTest`.

## Why
`context/DESIGN.md`, exit guards: capture uses the autosave barrier and never shows a dialog for unsaved changes.
`context/DESIGN.md`, draft writes: after a failure the input stays in memory until it is saved or the user gives it up.

## Design notes
- Core replaces the note with each status save, and refuses a note without a status. So one class holds both.
- One note is open at a time, because DESIGN.md lets exactly one item be expanded. `OpenNote` is a step like leaving, so typed text is stored before another note opens.
- The note keeps the answer that core last confirmed. The text is unsaved while it differs from that answer, whatever the draft says.
- `lastDraft` gives the id of the inspection for a save after a failed read, and the draft that names a failed note.
- Each save of a note or of a status holds exactly one answer, because `failure` in `CaptureState.kt` expects exactly one.
- A failed save does not show by its content if it was a rating or a note. So the class remembers which one it was.
- The step is computed (T2-CAP2-UI-PAGE-STEPS), and each change of the text starts the next save when a step waits. So there is no moment in which the screen can leave without the last letters.
- A text that core can never store again, for example because its item is gone, leaves only by Keep recorded. That is an action of the user.

## Order
- T2-CAP2-UI-PAGE-STEPS merges before, because the note waits as a step.
- This card shares no file with T2-CAP2-UI-STATUS-BUTTONS, T2-CAP2-UI-SETUP and T2-CAP2-UI-CAPTURE-ROOMS, so it can run beside them.
- T2-CAP2-UI-NOTE-RECOVERY follows on the same two files. T2-CAP2-UI-NOTE then shows this note.

## Size estimate
A prototype changes 103 lines: `CapturePage.kt` 61, `CapturePageTest.kt` 42.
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
| A1 | CapturePageTest `typed text is stored with the stored status before the page goes on, and a blank note as none` and `an unchanged note starts no save, also when core holds it with outer spaces` | pass |
| A2 | CapturePageTest `typed text holds the page also when the draft or its item is gone, until the user gives it up` | pass |
| A3 | CapturePageTest `a rating keeps the typed text, its failure is no failed note, and an item without a status has no note` | pass |
| A4 | The diff changes no assertion of an earlier test. It changes the helper `draft` (a note can be null, and a status can be given) and the number of answers of `Run` from 4 to 5. The seven earlier tests of CapturePageTest pass | pass |
| A5 | The `dod_command` on the test commit db4ce253: 26 tests completed, 4 failed, each at an assertion, because `note` was null. The failed tests are the four of A1 to A3. One value, `isNoteFailed` after Keep recorded, came into the test of A2 after the implementation; mutant N28 shows that it can fail | exit 1 |
| Size | 119 changed lines outside this card file (105 added, 14 deleted), of 120 | pass |

The prototype trimmed each text, so an unchanged note that core holds with outer spaces started a save. `NoteEdit.typed` now gives the stored answer for an unchanged text. The second test of A1 covers it.

Order check, not committed: a throwaway test walked the orders of 23 events over the page and a small model of core with three items, one of them without a status. All orders of 9 events: 112242 distinct states, no fault. A fault is typed text or a chosen status that is gone, a step before all is stored, two calls of core at once, a wrong status or note in a save, an unneeded save, a wrong kind of failure, or a request that never ends. A failed save in this model never stored its answer, because the other case belongs to T2-CAP2-UI-NOTE-RECOVERY.

Mutants on the implementation, in one Gradle run, each on its own copy of the class and its test. The unchanged copy passed, and each mutant failed a test.

| Mutant | Failing test |
| --- | --- |
| N01 the step comes before the save | A1, A2 and A3 |
| N02 typing leaves a step that the screen has not done yet | A1 |
| N03 the text of the save replaces the newer text | A1, A2 and A3 |
| N04 a blank note is stored as an empty text | A1 |
| N05 the outer spaces stay | A1 |
| N06 the note goes with another status | A1, A2 and A3 |
| N07 the note of another item opens before the text is stored | A1 |
| N08 the answer of another room counts as the stored note | A1 |
| N09 a lost draft hides typed text | A2 |
| N10 a lost item hides typed text | A2 |
| N11 a save after a lost draft has no inspection id | A2 |
| N12 keep recorded keeps the typed text of a failed note | A2 |
| N13 a rating during the save of a note hides that the note failed | A2 |
| N14 a rating takes the typed text | A3 |
| N15 the old status comes back with the next note | A3 |
| N16 a failed rating counts as a failed note | A3 |
| N17 an item without a status opens a note | A3 |
| N18 the answer of another item in the room counts as the stored note | A1 |
| N19 an unchanged note with outer spaces is saved | A1 |
| N20 a failed rating that is given up gives the step before the text is stored | A3 |
| N21 typed text is saved without a step | A3 |
| N22 the request for a note stays after the note has opened | A3 |
| N23 a new step is taken during a failure | the earlier test of a failed save and its step |
| N24 a failed save counts as the stored note | A3 |
| N25 the next save starts during a failure | A2 |
| N26 the first item of the room takes the place of the one asked for | the earlier test of a stored status |
| N27 the end of a save does not go on | A1 and A2 |
| N28 a note that was given up still counts as failed | A2 |

Guard sweep. `typed`: N04, N05 and N19. `rate`: N13. `ask`: N23. `keepRecorded`: N12 and N20. `goOn`: N01, N07, N09, N10, N21, N22 and N25. The status of the item that opens: N17. `store`: N08, N18 and N24. `isNoteFailed`: N16 and N28. The end of `update`: N27.
