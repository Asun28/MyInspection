---
id: T2-CAP2-UI-NOTE-STORE
title: CapturePage can store the open note without a step, tells whether all is saved, and tells the screen whether core got a rating
status: merged
depends_on: [T2-CAP2-UI-NOTE-RECOVERY]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePage.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePageTest.kt
  - specs/tasks/T2-CAP2-UI-NOTE-STORE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n '\\.rate(\\|\\.ask(\\|keepRecorded' on the stack of the prototypes with T2-CAP2-UI-STATUS-BUTTONS (2026-12-24), android/app/src/main: CapturePage.kt and CaptureScreen.kt. The one call of rate in CaptureScreen.kt ignores the new result, so that file does not change."
requirements:
  - R1. WHEN the screen asks to store the note without a step, CapturePage shall store typed text and give the screen no step. A step that waits shall keep its place.
  - R2. WHILE a save runs or a failed save has no answer, that request shall wait.
  - R3. WHEN the user gives up a failed rating, CapturePage shall open no note that was asked for after it, and shall store the typed text of the open note, also when nothing has asked to store it. R8 names the one exception.
  - R4. CapturePage shall tell that all is saved only WHILE no save has failed, the typed text equals the stored answer, and that answer is not unclear.
  - R5. CapturePage shall tell that it saves only WHILE core stores an answer, and not WHILE it reads the draft.
  - R6. WHEN the screen rates an item, CapturePage shall tell whether core gets that status or has it.
  - R7. WHEN the screen asks for the note that is already open, CapturePage shall keep its text as the user typed it.
  - R8. WHILE the stored answer of the open note is unclear and no request waits, a failed rating that the user gives up shall start no save. The next step or request shall store the text after a read that shows the status of the item.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - An Android view, activity or context type in CapturePage.kt
  - A way to drop typed text without an action of the user
non_goals:
  - "The field, the buttons, the words and the calls when the page loses its window (T2-CAP2-UI-NOTE)"
  - "The save after a pause in the typing (T2-CAP2-UI-NOTE-AUTOSAVE)"
  - "A save by itself in these cases without a request that waits: after Keep editing, after Try again has stored a failed rating, and after an ordinary rating such as OK has succeeded while the user typed. The text then waits for the next step or the next request to store. T2-CAP2-UI-NOTE-AUTOSAVE adds the save after a pause"
  - "A text that is visible in each case. In the case of R8 and in the cases above CapturePage keeps the text in memory. The screen cannot show it while the draft or the item is gone"
acceptance:
  - "A1 [R1][R2] CapturePageTest - a request to store without a step stores the text and gives the screen no step. During the save of a rating it stores the text right after it, and a step that was asked before still comes. Typed text does not count as saved (dod)."
  - "A2 [R2][R3][R7] CapturePageTest - the user types in one note while a rating of another item runs, and the rating fails. After Keep recorded status the text goes to core without any request to store it, also when the rating had asked for its own note. A request to store during the failure sends nothing, and after Try again the text goes to core. Without a request the text stays after Try again, and the next step stores it. A new request for the open note leaves the space at the end of the text (dod)."
  - "A3 [R3][R4] CapturePageTest - a failed rating does not count as saved and opens no note. A second try stores it and opens the note of its item. After Keep recorded status no note opens. A note whose stored answer is unclear does not count as saved, also with an unchanged text (dod)."
  - "A4 [R5][R6] CapturePageTest - a write counts as a save, and the read after it does not. A rating with the stored status and one that goes to core count as taken. A rating during the doubt does not (dod)."
  - "A5 [R8] CapturePageTest - the tests of the cards before this one pass with no change to an assertion. One of them covers a rating of the open note that failed and whose status no read shows (dod, and reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test, the new names and stubs: all counts as saved, no save counts as running, each rating counts as taken, a request to store goes to the screen like any other step, and Keep recorded status still opens the note. A1 to A4 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CapturePageTest passes - typed text can be stored without a step and after a rating that was given up, and the page tells the truth about what is saved. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the request to store takes the place of a step (A1); the request to store goes to the screen (A1); typed text counts as saved (A1); a request during a failure is lost (A2); a rating that was given up leaves the typed text unsaved (A2); it stores the text only for a request or a note that was asked for (A2); it starts a read by itself in the case of R8 (A5); the text goes to core with a status that can be old (A5); Try again drops the text (A2); the open note opens again and loses its text (A2); a failed rating counts as saved (A3); a note with an unclear stored answer counts as saved (A3); a rating that was given up opens its note (A3); a rating during the doubt counts as taken (A4); a read counts as a save (A4)
doc_sync: None after merge.
---

# T2-CAP2-UI-NOTE-STORE

## Deliverable
The rules that the page of a note needs, without a composable (issue #706, screen fix 3).
Changed: `CapturePage.kt` with `KeepNote`, `isStored`, `isSaving` and the result of `rate`, and `CapturePageTest`.

## Why
`context/DESIGN.md`, draft writes: `Saved on this device` is quiet, and `Saving…` shows only when a write exceeds 300 ms.
A text that the user typed while a rating ran would otherwise wait for the next step, and the end of the process would lose it.

## Design notes
- This card stands apart from T2-CAP2-UI-NOTE, because both together pass 120 lines.
- The screen asks for the note of an item right after an adverse rating. During the doubt `rate` only reads the draft, so the screen needs the result to open no note then.
- `isBusy` covers a read and a write. `isSaving` covers the write only, so a slow read does not show `Saving…`.
- After Keep editing a save by itself would soon fail again and take the focus out of the field. So the page waits for the next action of the user.

## Order
- T2-CAP2-UI-NOTE-RECOVERY merges before; both change the same two files.
- This card shares no file with T2-CAP2-UI-STATUS-BUTTONS, T2-CAP2-UI-SETUP and T2-CAP2-UI-CAPTURE-ROOMS, so it can run beside them.
- T2-CAP2-UI-NOTE follows and shows the note.

## Size estimate
A prototype changes 77 lines: `CapturePage.kt` 37, `CapturePageTest.kt` 40.
Checked by the drafter, 2026-12-24: five test classes of the inspection package pass on this version (CapturePageTest, CaptureStateTest, CapturePlaceTest, InspectionReviewTest, InspectionFinishTest). An earlier version of the stack of the prototypes also passed the inspection, property, navigation and composition tests in one Gradle run. After that run the failure text of a note, the place of the full stop before a phrase, a comment, some tests and two comparisons in the flow changed. The version with these changes has no Gradle run. In a run with TestNG and without Gradle each mutant of the hygiene line fails a test that it names, and the copy with the stubs of the RED fails the tests of each item that the RED names. Not run: the DoD and the RED on the branch of this card.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection package passes.
