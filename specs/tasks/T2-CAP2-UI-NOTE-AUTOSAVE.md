---
id: T2-CAP2-UI-NOTE-AUTOSAVE
title: The page stores a typed note after a pause of 2 s in the typing
status: todo
depends_on: [T2-CAP2-UI-NOTE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePage.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePageTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-NOTE-AUTOSAVE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'CapturePage(' on the prototype of T2-CAP2-UI-NOTE (2026-12-24), android/app/src: the class, its one use in CaptureScreen.kt, and CapturePageTest.kt. The new parameter comes last and has a default, so CaptureScreen.kt does not change."
requirements:
  - R1. WHEN the user has typed nothing for 2 s, the page shall store the text of the open note.
  - R2. WHEN such a save succeeds, the page shall not read the whole draft again.
  - R3. WHEN the user asks for a step after such a save, the page shall read the draft before it does the step.
  - R4. WHEN the user rates an item after such a save, the rating shall carry the note that core has now.
  - R5. IF such a save fails, THEN the page shall read the draft, keep the text and show the failure of T2-CAP2-UI-NOTE.
  - R6. WHEN the user chooses Keep editing, the page shall end the pause that runs without a save. The next change of the text, the next step or the next request shall store the text.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A save for each typed character
  - A step that shows an older draft than core has
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "A limit for the loss when the process ends. All edits since the last confirmed save of the note can then be lost. That includes long typing without a pause of 2 s, text typed while a save, a read, a second try or an open failure blocks the storage, and text after Keep editing that the user does not change again"
  - "A save at a fixed longest time after the first unsaved edit, which would limit the loss during long typing. It is an open question for the owner"
  - "A new read of the draft after each pause. Until the next step the item can still read Note needed, and the count of its room can be too low"
  - "A save during the pause when the page loses its window: T2-CAP2-UI-NOTE stores the text then at once"
acceptance:
  - "A1 [R1] CapturePageTest - text typed again before the pause ends starts the pause again, and the end of the old pause stores nothing. After the pause the last text goes to core (dod)."
  - "A2 [R2][R3] CapturePageTest - after the save of a pause the page still has the draft from before it and counts as saved. The next step comes together with the new draft, also when the user asks for it during that save (dod)."
  - "A3 [R4][R5] CapturePageTest - a rating after a pause goes to core with the note that the pause stored, and the page then reads the draft. After a failed save of a pause the note is reported as failed, its text stays, and the page has read the draft (dod)."
  - "A4 [R6] CapturePageTest - after Keep editing the end of the pause that ran stores nothing, and the text stays. The next change starts a new pause, and its end stores the text (dod)."
  - "A5 [R1] The default of the pause is delay(2_000) in the scope of the page (reviewer-verified against the diff)."
  - "A6 [R1] Attempt evidence holds part 3 of section Device check on the candidate APK: exit 0, with the rows typed and resume Met. The flow waits 3 s after the last character: 2 s in Enter and 1 s after it. Then the page shows Saved on this device, and the database holds exactly the typed note while the page is still open (reviewer-verified against the diff)."
  - "A7 Attempt evidence holds part 1 and part 2 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A8 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test and the new parameter without a use. A1 to A4 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CapturePageTest passes - typed text is stored after a pause without a new read, and each step and each rating after it works on what core has. After Keep editing no pause stores it. The other tests of the package pass unchanged. The DoD drives no composable and waits no real time; A5 to A7 cover that.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - no save after a pause (A1); a save without a pause (A1); the end of an old pause stores (A1); each save after a pause reads the draft (A2); a step comes on the old draft (A2); a rating takes the note of the old draft (A3); a failed save after a pause reads no draft (A3); the pause runs on after Keep editing (A4)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-NOTE-AUTOSAVE

## Deliverable
The save of a note after a pause in the typing (issue #706, screen fix 3).
Changed: `CapturePage.kt`, `CapturePageTest`, and two rows in part 3 of the flow.

## Why
`context/DESIGN.md`, exit guards: capture uses the autosave barrier.
Before this card typed text goes to the device only with the next step or when the page loses its window. A crash loses it.

## Design notes
- `Enter` in `scripts/ui-verify-android.ps1` waits 2 s after the last character. The flow adds 1 s, so the row `typed` comes 3 s after that character. A longer wait would hide a pause that is too long.
- PowerShell knows a function only after its line has run. So `StoredNote` stands before part 3, which calls it first.
- After Keep editing a save by itself would soon fail again and take the focus out of the field.
- A read of the draft loads every room. So the page reads it only when something on the page needs it.
- The choices of all items are disabled during a save, so they can look dimmed for a moment after each pause. The field stays enabled. The lane looks for this in the recording and reports it.
- After a failed save the message takes the focus, so the keyboard closes. That is the rule of DESIGN.md for a failed save.
- The pause is a parameter, so the tests end it themselves.
- The prototype stands on the lane candidates and the prototypes of the registered property cards. IF a merged card names a type or a member differently, THEN this card takes the merged name.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command with `-Ready 'Add property'` and another new output directory. This is part 2.
5. After part 2, run it with `-Ready 'Open property'` and a third new output directory. This is part 3.
6. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
A recording ends after 180 s. IF part 3 takes longer, THEN the lane moves its last rows to a further part with its own `-Ready` text and says so in the skill.

## Order
- T2-CAP2-UI-NOTE merges before, because it adds the save without a step.
- T2-CAP2-UI-PHRASE-RULES follows and changes the same class.
- This card changes the flow and the skill, so it runs beside no other card that changes one of them.

## Size estimate
A prototype changes 80 lines: `SKILL.md` 2, `CapturePage.kt` 33, `CapturePageTest.kt` 41, `ui-verify-main-screen.ps1` 4. It uses star imports where a file takes several names of a package, as `PropertiesScreen.kt` does.
Checked by the drafter, 2026-12-24: the page passes a type check with the Kotlin compiler and the Compose plugin. Five test classes of the inspection package pass on this version (CapturePageTest, CaptureStateTest, CapturePlaceTest, InspectionReviewTest, InspectionFinishTest). An earlier version of the stack of the prototypes also passed the inspection, property, navigation and composition tests in one Gradle run. After that run the failure text of a note, the place of the full stop before a phrase, a comment, some tests and two comparisons in the flow changed. The version with these changes has no Gradle run. In a run with TestNG and without Gradle each mutant of the hygiene line fails a test that it names, and the copy with the stubs of the RED fails the tests of each item that the RED names. Not run: the changed flow, the RED run and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection package passes.
