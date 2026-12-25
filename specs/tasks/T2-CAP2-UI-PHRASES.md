---
id: T2-CAP2-UI-PHRASES
title: The open note offers the suggested phrases that fit the status in a sheet, and Undo for the last one
status: todo
depends_on: [T2-CAP2-UI-PHRASE-RULES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureState.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CaptureStateTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-PHRASES.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'suggestFor\\|phrasesFor' on the prototype of T2-CAP2-UI-PHRASE-RULES (2026-12-24), android/app/src/main: none, so no screen reads the phrase library yet. git grep -n 'SnackbarHost' there: none."
requirements:
  - R1. WHILE a note is open and the library has phrases for the status of its item, the item shall offer the button Suggested phrases.
  - R2. WHEN the user taps that button, the page shall open a sheet with exactly the phrases that suggestFor gives, under one heading for each category, with a filter by category and Close. A change of the status shall reset the filter.
  - R3. WHEN the user taps a phrase, the page shall add it to the note of that sheet and then close the sheet.
  - R4. WHILE CapturePage holds a text to go back to, the page shall show Phrase added with the action Undo.
  - R5. WHEN the sheet closes, the focus shall return to the note. After a phrase or its undo, the cursor shall stand at the end of the text.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A phrase that replaces typed text or changes a status
  - A list of phrases in :app
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The way in which a phrase joins the text, and the 6 s of Undo (T2-CAP2-UI-PHRASE-RULES)"
  - "The shortcuts of the phrase library, and its Chinese texts: V1 shows English"
  - "Phrases that fit the kind of an item: suggestFor filters by status only"
  - "An open sheet of phrases after a rotation: it can close when its item is not on the screen. No typed text is lost, and one tap opens it again"
acceptance:
  - "A1 [R2] CaptureStateTest - each category of PhraseDomains has its heading in words, so a new category fails the test (dod)."
  - "A2 [R1][R2] AppHost passes suggestFor of the Ready template catalog. The sheet has the pane title Suggested phrases and takes the focus to its heading. An item without a status asks for no phrases. The filter belongs to one list of phrases, so another status resets it, and the chips wrap (reviewer-verified against the diff)."
  - "A3 [R3][R5] A tap adds the phrase first and then closes the sheet. It names the note that the sheet belongs to. The sheet gives the focus to the text field. The field sets the cursor to the end when its text changes from outside, and keeps the cursor of the user over a rotation. It compares a change with its own last text, so two changes before the next frame both count (reviewer-verified against the diff)."
  - "A4 [R4] The snackbar goes when CapturePage drops the text to go back to. The page itself measures no time, so a new activity does not start the 6 s again (reviewer-verified against the diff)."
  - "A5 [R1][R2][R3][R4] Attempt evidence holds part 5 of section Device check on the candidate APK, run directly after part 4 with the same APK: exit 0, with the rows phrases, wear, undone and end Met. The sheet for Fair shows Action needed and Wear, and no Damage. The filter Wear hides the phrases of Action needed. The flow taps a phrase and at once Undo, and stops with an error when the whole phrase did not stand behind the note in between. The database then holds exactly the text from before the phrase (reviewer-verified against the diff)."
  - "A6 Attempt evidence holds the parts 1, 2, 3 and 4 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test and one stub: phraseGroup gives the key. A1 fails on its assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*"
dod_exit: 0
dod_assert: CaptureStateTest passes - each category of the phrase library has a heading in words. The other tests pass unchanged. The DoD drives no composable; A2 to A6 cover the page.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a category shows its key (A1); condition-general has no word of its own (A1); hhc has no word of its own (A1)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-PHRASES

## Deliverable
The suggested phrases of a note (issue #706, screen fix 3).
Changed: `CaptureScreen.kt` with the sheet, the snackbar and the field, `CaptureState.kt` with the headings, `AppHost` and the flow, which gets a part 5.

## Why
`context/DESIGN.md`, notes: V1 input is preset phrases first and the keyboard for specific descriptions. An insertion is immediate, reversible and never sets a rating.
`context/DESIGN.md`, `PHRASE_SHEET`: insert and dismiss give the focus back to the note field.

## Design notes
- The headings are `General`, `Wear`, `Damage`, `Cleaning`, `Action needed` and `Healthy homes`. The library holds only keys, and DESIGN.md gives no words for them.
- `showSnackbar` has fixed lengths of 4 s and 10 s. DESIGN.md asks for 6000 ms, so `CapturePage` ends it.
- A field that takes a plain text keeps its old cursor when a phrase comes. The user would then type in front of the phrase, so the field holds the cursor itself.
- The prototype stands on the lane candidates and the prototypes of the registered property cards. IF a merged card names a type or a member differently, THEN this card takes the merged name.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command with `-Ready 'Add property'` and another new output directory. This is part 2.
5. After part 2, run it with `-Ready 'Open property'` and a third new output directory. This is part 3.
6. Directly after part 3, run it with `-Ready 'Draft inspection'` and one more new output directory. This is part 4. It opens the first draft of the list, which is the one that part 3 left.
7. Directly after part 4, run it with `-Ready 'Draft'` and one more new output directory. This is part 5. It opens the same draft, which part 4 left with the note.
8. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
A recording ends after 180 s. IF a part takes longer than 180 s, THEN the lane moves its last rows to a further part with its own `-Ready` text and says so in the skill.
The counts of part 4 are exact. So each further run of part 4 needs a new run of part 3 just before it, and part 5 needs the note that part 4 leaves.
A first tap can be lost while the computer is busy. The flow waits for the result and stops with an error without it. The lane then runs the parts again from part 3 on.
`Mark` stays before the last tap or key press of a part, because the driver ends with exit code 2 without it.

## Order
- T2-CAP2-UI-PHRASE-RULES merges before and gives `insert` and `undoPhrase`.
- T2-CAP2-UI-RESUME-PLACE follows on the same page.
- This card changes the page, the flow and the skill. No other card that changes `CaptureScreen.kt`, `AppHost.kt` or one of these two files runs at the same time, T2-CAP2-UI-SETTINGS and T4-SCHEDULE-PAGE included.

## Size estimate
A prototype changes 79 lines: `SKILL.md` 2, `CaptureScreen.kt` 59, `CaptureState.kt` 7, `AppHost.kt` 3, `CaptureStateTest.kt` 5, `ui-verify-main-screen.ps1` 3. It uses star imports where a file takes several names of a package, as `PropertiesScreen.kt` does.
Checked by the drafter, 2026-12-24: the page passes a type check with the Kotlin compiler and the Compose plugin. Five test classes of the inspection package pass on this version (CapturePageTest, CaptureStateTest, CapturePlaceTest, InspectionReviewTest, InspectionFinishTest). An earlier version of the stack of the prototypes also passed the inspection, property, navigation and composition tests in one Gradle run. After that run the failure text of a note, the place of the full stop before a phrase, a comment, some tests and two comparisons in the flow changed. The version with these changes has no Gradle run. In a run with TestNG and without Gradle each mutant of the hygiene line fails a test that it names, and the copy with the stubs of the RED fails the tests of each item that the RED names. Not run: the changed flow, the RED run and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection and navigation packages passes.
