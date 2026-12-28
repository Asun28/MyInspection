---
id: T2-CAP2-UI-NOTE-AUTOSAVE
title: The page stores a typed note after a pause of 2 s in the typing, and asks for it at most 10 s after the first unsaved change
status: merged
depends_on: [T2-CAP2-UI-NOTE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePage.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePageTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-NOTE-AUTOSAVE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'CapturePage(' on origin/master at a68f6ccd with the prototype of T2-CAP2-UI-NOTE (2026-12-25), android/app/src: the class, its one use in CaptureScreen.kt, and CapturePageTest.kt. The two new parameters come last and have defaults, so CaptureScreen.kt does not change."
requirements:
  - R1. WHEN the user has typed nothing for 2 s, the page shall store the text of the open note.
  - R2. WHEN the save of a note succeeds and no step waits, the page shall not read the whole draft again.
  - R3. WHEN the user asks for a step after a save without a new read, the page shall read the draft before it does the step.
  - R4. WHEN the user rates an item after a save without a new read, the rating shall carry the note that core has now.
  - R5. IF a save of R1 or R7 fails, THEN the page shall read the draft, keep the text and show the failure of T2-CAP2-UI-NOTE.
  - R6. WHEN the user chooses Keep editing, the page shall end the pause that runs without a save. The next change of the text, the next step or the next request shall store the text.
  - R7. WHEN 10 s have passed since the first unsaved change of the open note, the page shall request a save of its text, also without a pause. A later change shall not move that time.
  - R8. WHEN core has stored all text of the open note or the user chooses Keep editing, the page shall end the 10 s. The next change shall start them again.
  - R9. WHEN the user types during a save of R1 or R7, that text shall wait for its own pause or for the end of the 10 s, and not go to core right after that save.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A save for each typed character
  - A step that shows an older draft than core has
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The focus after a save of R1 or R7 that starts while a choice has it: the choice is disabled during the save and loses the focus. A tap on a choice during such a save is lost too, and the user taps again"
  - "A fixed limit for the loss when the process ends. The 10 s hold for the request and not for the end of the save: a save, a read, a second try or an open failure can delay it without a limit. Text after Keep editing waits for its next change. So all edits since the last confirmed save of the note can be lost"
  - "A new read of the draft after each pause. Until the next step the item can still read Note needed, and the count of its room can be too low"
  - "A save during the pause when the page loses its window: T2-CAP2-UI-NOTE stores the text then at once"
acceptance:
  - "A1 [R1] CapturePageTest - text typed again before the pause ends starts the pause again, and the end of the old pause stores nothing. After the pause the last text goes to core (dod)."
  - "A2 [R2][R3] CapturePageTest - after the save of a pause the page still has the draft from before it and counts as saved. The next step comes together with the new draft, also when the user asks for it during that save (dod)."
  - "A3 [R4][R5] CapturePageTest - a rating after a pause goes to core with the note that the pause stored, and the page then reads the draft. After a failed save of a pause the note is reported as failed, its text stays, the page has read the draft, and no step waits, so the message does not take the focus (dod)."
  - "A4 [R6] CapturePageTest - after Keep editing the end of the pause that ran stores nothing, and the text stays. The next change starts a new pause, and its end stores the text. A request after Keep editing stores it too (dod)."
  - "A5 [R7][R8] CapturePageTest - text typed on without a pause goes to core at the end of the longest time after its first unsaved change. A time ends when the text is again the stored one, when a step to another note has stored it, and after Keep editing. The next change after Keep editing starts the time again. The end of such an old time stores nothing in the next note (dod)."
  - "A6 [R1][R7] The default of the pause is delay(2_000) and the default of the longest time is delay(10_000), both in the scope of the page (reviewer-verified against the diff)."
  - "A7 [R1][R7] Attempt evidence holds part 4 of section Device check on the candidate APK, run directly after part 3 with the same APK: exit 0, every row Met. The flow reads the page at least 3 s after the last character: 2 s in Enter, 1 s after it, and the dumps of the screen. Then the page shows Saved on this device, and the database holds exactly the typed note while the page is still open. On a slow device the 10 s can store the note first, so this item shows a save without a step, and A1 and A6 show the 2 s (reviewer-verified against the diff)."
  - "A8 Attempt evidence holds the parts 1, 2 and 3 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A9 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test and the two new parameters without a use. A1 to A5 and A10 fail on their assertions."
  - "A10 [R5][R9] CapturePageTest - text typed during the save of a pause makes no second save when that save ends. Its own pause stores it, and without that pause the end of the 10 s does. After a failed save of a pause Try again stores the text (dod)."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CapturePageTest passes - typed text is stored after a pause without a new read, and each step and each rating after it works on what core has. Without a pause a request comes at the end of the longest time. After Keep editing neither stores it. The other tests of the package pass unchanged, except the constructor call in the test of a read that throws. The DoD drives no composable and waits no real time; A6 to A8 cover that.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - no save after a pause (A1); a save without a pause (A1); the end of an old pause stores (A1); each save after a pause reads the draft (A2); a step comes on the old draft (A2); a rating takes the note of the old draft (A3); a failed save after a pause reads no draft (A3); the pause runs on after Keep editing (A4); no request comes without a pause (A5); a later change moves the longest time (A5); the time runs on after core has all text (A5); it runs on after Keep editing (A5); it runs without an unsaved change (A5); text typed during a save goes to core right after it (A10); Try again after a failed save of a pause stores nothing (A10)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-NOTE-AUTOSAVE

## Deliverable
The save of a note after a pause in the typing, and during long typing (issue #706, screen fix 3).
Changed: `CapturePage.kt`, `CapturePageTest`, and the row `typed` in part 4 of the flow.

## Why
`context/DESIGN.md`, exit guards: capture uses the autosave barrier.
Before this card typed text goes to the device only with the next step or when the page loses its window. A crash loses it.

## Design notes
- `Enter` in `scripts/ui-verify-android.ps1` waits 2 s after the last character. The flow adds 1 s, so the row `typed` comes at least 3 s after that character. A longer wait would hide a pause that is too long.
- `Answers` of the flow takes the columns that it reads. The flow rates one item, so the note is one row.
- `isStored` is false while a save runs. So a change during a save also starts the 10 s, and the end of the save stops them when core then has all text.
- After Keep editing a save by itself would soon fail again and show the message again.
- A read of the draft loads every room. So the page reads it only when something on the page needs it.
- The choices of all items are disabled during a save, so they can look dimmed for a moment after each pause. The field stays enabled. The lane looks for this in the recording and reports it.
- A save of R1 or R7 stops no step. So when it fails, the message does not take the focus, the keyboard stays, and the user types on (T2-CAP2-UI-NOTE, R10). `SAVE_FAILED` of DESIGN.md asks for that. When the user asked for a step during that save, the step waits and the message takes the focus.
- The pause is a parameter, so the tests end it themselves.
- During long typing a save runs about every 10 s, so the choices of all items can look dimmed for a moment then too.
- The ruling of the owner on the 10 s: 2026-12-24 (New Zealand time), in the orchestrating session. The owner answered "yes to all" to the question whether to save at most 10 seconds after the first unsaved change, also without a pause.
- The prototype stands on origin/master at a68f6ccd with the prototype of T2-CAP2-UI-NOTE. IF a merged card names a type or a member differently, THEN this card takes the merged name.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command with `-Ready 'Add property'` and another new output directory. This is part 2.
5. After part 2, run it with `-Ready 'Open property'` and a third new output directory. This is part 3.
6. Directly after part 3, run it with `-Ready 'Draft inspection'` and one more new output directory. This is part 4. It opens the first draft of the list, which is the one that part 3 left.
7. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
A recording ends after 180 s. This card adds 1 s and one database read to part 4. IF part 4 takes longer than 180 s, THEN the lane moves its last rows to a further part with its own `-Ready` text and says so in the skill.
The counts of part 4 are exact. So each further run of part 4 needs a new run of part 3 just before it.
A first tap can be lost while the computer is busy. The flow waits for the result and stops with an error without it. The lane then runs the parts again from part 3 on.
`Mark` stays before the last tap or key press of a part, because the driver ends with exit code 2 without it.

## Order
- T2-CAP2-UI-NOTE merges before, because it adds the save without a step.
- T2-CAP2-UI-PHRASE-RULES follows and changes the same class.
- This card changes the flow and the skill, so it runs beside no other card that changes one of them.

## Size estimate
A prototype changes 109 lines: `SKILL.md` 2, `CapturePage.kt` 40, `CapturePageTest.kt` 63, `ui-verify-main-screen.ps1` 4. It uses star imports where a file takes several names of a package, as `PropertiesScreen.kt` does.
Checked by the drafter, 2026-12-25: the DoD command ran on this version with Gradle and ended with exit code 0. In a run with TestNG and without Gradle CaptureStateTest, CapturePageTest and CapturePlaceTest pass on this version. Each mutant of the hygiene line fails a test that it names, and the copy with the stubs of the RED fails the tests of each item that the RED names. Part 4 of the flow ran against a small model of the page with the real check functions of the driver. The model shows the order and the texts of the rows, not the layout. Row `typed` is Not Met there without the save after the pause. Not run: the changed flow on a device, the RED run with Gradle and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection package passes.
