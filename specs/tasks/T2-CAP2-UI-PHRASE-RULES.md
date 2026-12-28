---
id: T2-CAP2-UI-PHRASE-RULES
title: CapturePage adds a phrase once behind the text of its own note, and can undo it for 6 s or until the user types
status: merged
depends_on: [T2-CAP2-UI-NOTE-AUTOSAVE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePage.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePageTest.kt
  - specs/tasks/T2-CAP2-UI-PHRASE-RULES.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'NoteEdit(\\|page\\.type(\\|::type\\|CapturePage(' on origin/master at 30dc7dee with the prototype of T2-CAP2-UI-NOTE-AUTOSAVE (2026-12-25), android/app/src: CapturePage.kt, CapturePageTest.kt, and the field and the one constructor call in CaptureScreen.kt, which stay as they are. The new part of NoteEdit and the new parameter come last and have defaults. The constructor call in the class Run of CapturePageTest.kt changes, because its last lambda now is the new parameter."
requirements:
  - R1. WHEN the screen inserts a phrase, CapturePage shall add it behind the typed text as a sentence of its own. A text that ends without one of the marks . ! ? shall get a full stop before the spaces at its end, and one space shall come only when none is there.
  - R2. IF another note or another text is open than the one that the screen names, THEN CapturePage shall add nothing.
  - R3. WHEN the screen asks to undo a phrase, CapturePage shall give back the exact text before it. It shall do so for 6 s after the phrase, and only until the user types, the note closes or another note opens.
  - R4. The time of an earlier phrase shall not end the undo of a later one.
  - R5. IF the text is blank or the white space at its end holds a line break, THEN CapturePage shall leave it as it is and add only the phrase.
  - R6. After the pause of T2-CAP2-UI-NOTE-AUTOSAVE, CapturePage shall store the text with its phrase.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - An Android view, activity or context type in CapturePage.kt
  - A phrase that replaces typed text or changes a status
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The button, the sheet, the snackbar and the headings of the phrases (T2-CAP2-UI-PHRASES)"
  - "The insertion at the cursor: the phrase goes to the end of the note, so it never splits a typed sentence"
  - "An undo of typed text"
acceptance:
  - "A1 [R1][R3][R4][R5] CapturePageTest - a phrase follows a text without an end mark after a full stop and a space, a text with a mark at its end after a space, also with ?, and an empty text alone. With one space, two spaces or a tab at the end, the full stop goes before them and no other space comes. White space alone and a text with a line break at its end stay as they are. The cases hold a text of two lines. After each of them Undo gives back the exact text before the phrase. It does nothing after the user typed again and after its time, and the end of an older time leaves it. (dod)."
  - "A2 [R2][R3][R6] CapturePageTest - a second tap with the text from before the phrase adds nothing. A late tap leaves the text that the user typed since, and a tap from the note of another room, or of another item of the same room with the same text, adds nothing. After a pause has stored the text, a tap still adds its phrase, and core gets the text with it. A new request for the same note keeps the undo. A note that opens after the phrase has no undo (dod)."
  - "A3 [R3] The default of the time is delay(6_000) in the scope of CapturePage (reviewer-verified against the diff)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test, the new part undo of NoteEdit and the new parameter, both without a use, and stubs: insert replaces the text by the phrase, and undoPhrase does nothing. A1 and A2 fail on their assertions."
  - "A5 Attempt evidence holds the parts 1, 2, 3 and 4 of section Device check on the candidate APK, with the flow and the driver as T0-UI-VERIFY-LIST-TOP merged them and this card changes neither: exit 0, every row Met (reviewer-verified against the diff)."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CapturePageTest passes - a phrase joins its own note once as a sentence, and Undo takes it away until the user types or its time ends. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the phrase replaces the text (A1); the phrase follows without a full stop (A1); an end mark is doubled (A1); a question mark counts as no mark (A1); an empty note starts with a full stop (A1); the spaces at the end of the text go (A1); a full stop follows a line break (A1); a second space comes after a space (A1); no space comes after a text without one (A1); the full stop follows the space (A1); Undo gives a text without its spaces (A1); Undo works after the user typed (A1); Undo works after its time (A1); the time of an old phrase ends a new Undo (A1); the undo reaches the note that opens next (A2); a late tap replaces the text typed since (A2); a phrase goes to the note of another room (A2); a phrase goes to another item of the same room (A2); a stored text refuses its phrase (A2); a phrase is not stored after the pause (A2)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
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
- Only the marks . ! ? end a sentence. The report prints English only (ruling of the owner, 2026-12-24), and each phrase goes in with its English text. A note in another script that ends with its own mark gets a full stop too.
- Each phrase carries the note that the sheet showed. So a late tap cannot reach another room, another item or a newer text.
- The time runs in the scope of the page. So a rotation does not start it again.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command with `-Ready 'Add property'` and another new output directory. This is part 2.
5. After part 2, run it with `-Ready 'Open property'` and a third new output directory. This is part 3.
6. Directly after part 3, run it with `-Ready 'Draft inspection'` and one more new output directory. This is part 4. It opens the first draft of the list, which is the one that part 3 left.
7. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

This card changes neither the flow nor the skill, and verify-main-screen covers `CapturePage.kt`. So the parts run as T0-UI-VERIFY-LIST-TOP merged them. That card repaired the search in a long property list and the recording limit, which stopped part 3 on 2026-12-28.
The counts of part 4 are exact. So each further run of part 4 needs a new run of part 3 just before it.

## Order
- T2-CAP2-UI-NOTE-AUTOSAVE merges before; both change the same two files. IF a merged card names a type or a member differently, THEN this card takes the merged name.
- This card changes neither the page nor the flow, so it can run beside each card that leaves `CapturePage.kt`, the flow and the skill alone. Its closing commit moves the Sync commit of the skill.
- T2-CAP2-UI-PHRASES follows and shows the phrases.

## Size estimate
A prototype on origin/master at 30dc7dee with the prototype of T2-CAP2-UI-NOTE-AUTOSAVE changes 67 lines: `CapturePage.kt` 30, `CapturePageTest.kt` 37.
Checked by the drafter, 2026-12-25: the DoD command ran on this version with Gradle and ended with exit code 0. In a run with TestNG and without Gradle CaptureStateTest, CapturePageTest and CapturePlaceTest pass on this version. Each mutant of the hygiene line fails a test that it names, and the copy with the stubs of the RED fails the tests of each item that the RED names. Not run: the RED run with Gradle and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection package passes.
