---
id: T2-CAP2-UI-PHRASE-RULES
title: CapturePage adds a phrase once behind the text of its own note, and can undo it for 6 s or until the user types
status: todo
depends_on: [T2-CAP2-UI-NOTE-AUTOSAVE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePage.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePageTest.kt
  - specs/tasks/T2-CAP2-UI-PHRASE-RULES.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'NoteEdit(\\|\\.type\\|::type' on the prototype of T2-CAP2-UI-NOTE-AUTOSAVE (2026-12-24), android/app/src: CapturePage.kt, CapturePageTest.kt and the field in CaptureScreen.kt, which keeps its call. The new part of NoteEdit and the new parameter come last and have defaults."
requirements:
  - R1. WHEN the screen inserts a phrase, CapturePage shall add it behind the typed text as a sentence of its own. A missing full stop shall go before the spaces at the end, and one space shall come only when none is there.
  - R2. IF another note or another text is open than the one that the screen names, THEN CapturePage shall add nothing.
  - R3. WHEN the screen asks to undo a phrase, CapturePage shall give back the exact text before it. It shall do so for 6 s after the phrase, and only until the user types or another note opens.
  - R4. The time of an earlier phrase shall not end the undo of a later one.
  - R5. IF the text is blank or has a line break at its end, THEN CapturePage shall leave it as it is and add only the phrase.
  - R6. After the pause of T2-CAP2-UI-NOTE-AUTOSAVE, CapturePage shall store the text with its phrase.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - An Android view, activity or context type in CapturePage.kt
  - A phrase that replaces typed text or changes a status
non_goals:
  - "The button, the sheet, the snackbar and the headings of the phrases (T2-CAP2-UI-PHRASES)"
  - "The insertion at the cursor: the phrase goes to the end of the note, so it never splits a typed sentence"
  - "An undo of typed text"
acceptance:
  - "A1 [R1][R3][R4][R5] CapturePageTest - a phrase follows a text without an end mark after a full stop and a space, a text with an end mark after a space, and an empty text alone. With one space, two spaces or a tab at the end, the full stop goes before them and no other space comes. White space alone and a text with a line break at its end stay as they are. The cases hold a text of two lines. After each of them Undo gives back the exact text before the phrase. It does nothing after the user typed again and after its time, and the end of an older time leaves it (dod)."
  - "A2 [R2][R6] CapturePageTest - a second tap with the text from before the phrase adds nothing. A late tap leaves the text that the user typed since, and a tap from the note of another room adds nothing. After a pause has stored the text, a tap still adds its phrase, and core gets the text with it. A new request for the same note keeps the undo (dod)."
  - "A3 [R3] The default of the time is delay(6_000) in the scope of CapturePage (reviewer-verified against the diff)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test and stubs: insert replaces the text by the phrase, and undoPhrase does nothing. A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CapturePageTest passes - a phrase joins its own note once as a sentence, and Undo takes it away until the user types or its time ends. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the phrase replaces the text (A1); the phrase follows without a full stop (A1); an end mark is doubled (A1); an empty note starts with a full stop (A1); the spaces at the end of the text go (A1); a full stop follows a line break (A1); a second space comes after a space (A1); no space comes after a text without one (A1); the full stop follows the space (A1); Undo gives a text without its spaces (A1); Undo works after the user typed (A1); Undo works after its time (A1); the time of an old phrase ends a new Undo (A1); a late tap replaces the text typed since (A2); a phrase goes to the note of another room (A2); a stored text refuses its phrase (A2); a phrase is not stored after the pause (A2)
doc_sync: None after merge.
---

# T2-CAP2-UI-PHRASE-RULES

## Deliverable
The rules of a suggested phrase, without a composable (issue #706, screen fix 3).
Changed: `CapturePage.kt` with `insert` and `undoPhrase`, and `CapturePageTest`.

## Why
`context/DESIGN.md`, notes: an insertion is immediate, reversible and never sets a rating.
`context/DESIGN.md` gives each undo 6000 ms.

## Design notes
- This card stands apart from T2-CAP2-UI-PHRASES, because both together pass 120 lines.
- A keyboard can leave a space after a word. The full stop goes before that space, so the note reads `door. ` and not `door . `. Undo keeps the text before it, so this change goes too.
- A phrase joins as a sentence and not as a new line by itself, because the summary of the HTML report prints a note behind the status of its item in one list entry.
- Each phrase carries the note that the sheet showed. So a late tap cannot reach another room, another item or a newer text.
- The time runs in the scope of the page. So a rotation does not start it again.

## Order
- T2-CAP2-UI-NOTE-AUTOSAVE merges before; both change the same two files.
- This card changes neither the page nor the flow, so it can run beside each card that leaves `CapturePage.kt` alone.
- T2-CAP2-UI-PHRASES follows and shows the phrases.

## Size estimate
A prototype changes 64 lines: `CapturePage.kt` 31, `CapturePageTest.kt` 33.
Checked by the drafter, 2026-12-24: five test classes of the inspection package pass on this version (CapturePageTest, CaptureStateTest, CapturePlaceTest, InspectionReviewTest, InspectionFinishTest). An earlier version of the stack of the prototypes also passed the inspection, property, navigation and composition tests in one Gradle run. After that run the failure text of a note, the place of the full stop before a phrase, a comment, some tests and two comparisons in the flow changed. The version with these changes has no Gradle run. In a run with TestNG and without Gradle each mutant of the hygiene line fails a test that it names, and the copy with the stubs of the RED fails the tests of each item that the RED names. Not run: the DoD and the RED on the branch of this card.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection package passes.
