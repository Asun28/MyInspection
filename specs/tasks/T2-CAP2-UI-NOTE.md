---
id: T2-CAP2-UI-NOTE
title: A rated item shows its note and a text field for it, the page stores typed text before it goes on, and tells whether all is saved
status: todo
depends_on: [T2-CAP2-UI-NOTE-STORE, T2-CAP2-UI-STATUS-BUTTONS]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureState.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CaptureStateTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-NOTE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'failure(' on the prototype of T2-CAP2-UI-STATUS-BUTTONS (2026-12-24), feature/inspection of android/app/src: CaptureState.kt, CaptureScreen.kt and CaptureStateTest.kt, all changed here. git grep -n 'isWindowFocused' there: none."
requirements:
  - R1. WHILE an item has a status, the item shall show its stored note and one button, Add note or Edit note. WHILE its note is open, it shall show the text field in their place.
  - R2. WHEN core has stored an adverse status, the note of that item shall open, also when a second try stored it. A rating that core did not get shall open no note.
  - R3. WHEN the user changes the room, opens the sheet of statuses, opens another note, taps Save and exit or goes Back, the page shall first store typed text.
  - R4. WHEN another app, the lock screen or a sheet comes in front, the page shall store typed text, or do so right after a running save. A step that waits shall keep its place.
  - R5. IF the save of a note fails, THEN the page shall name the note, the item and the room, say what Keep recorded note does, and offer Try again, Keep editing and Keep recorded note. Keep editing needs a draft.
  - R6. WHEN a save takes longer than 300 ms, the page shall show Saving…. WHILE isStored of CapturePage is true and no such text shows, it shall show Saved on this device.
  - R7. WHEN the page opens or the room changes, the strip shall show the current room in its middle, as far as the ends of the strip allow.
  - R8. WHEN a save ends or the sheet of statuses closes, the focus shall return to the choice that the user took.
  - R9. IF the list was gone during a failed read, or a new activity shows the page, THEN the list shall come back at the item with the open sheet or with the used choice, before that choice takes the focus.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A save or a read on the main thread
  - A dialog for unsaved changes
  - A button that has no effect
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The save after a pause in the typing (T2-CAP2-UI-NOTE-AUTOSAVE). Until that card merges, all edits since the last confirmed save of the note can be lost when the process ends while the page is in front, for example in a crash"
  - "The suggested phrases (T2-CAP2-UI-PHRASES)"
  - "Voice input, which DESIGN.md gives to product V2"
  - "The evidence rail and the photo tile (the photo cards)"
  - "A failed save on a device: the driver cannot cause one, so A5 covers it by review"
acceptance:
  - "A1 [R5] CaptureStateTest - the failure text names the status after a failed rating and the note after a failed note, each with the item and the room. After a failed note it ends with the sentence: Keep recorded note closes the editor and discards any changes not already recorded. (dod)"
  - "A2 [R1][R3][R4] The field takes its text from the open note of its own room and item, and a late key press does not reach the note of another item. Each way in R3 is a step of ask (reviewer-verified against the diff)."
  - "A3 [R2] The screen asks for the note only when rate tells that core gets or has the adverse status (reviewer-verified against the diff)."
  - "A4 [R4] The page asks for KeepNote when its window loses the focus. It collects the state of the window and needs no new frame for it (reviewer-verified against the diff)."
  - "A5 [R5] Keep editing shows only after a failed note and with a draft, and the last button then reads Keep recorded note. It closes the editor and drops each change that core does not hold, also text typed after the failure. The failure of a status keeps its two buttons. All of them are disabled during a second try (reviewer-verified against the diff)."
  - "A6 [R6] Saving… appears 300 ms after isSaving starts and goes with its end, and a slow read does not show it. The line keeps its height without a text, so no control moves (reviewer-verified against the diff)."
  - "A7 [R7] The strip first shows the current room and then scrolls it to the middle. The list stops at its own ends (reviewer-verified against the diff)."
  - "A8 [R1][R2][R3][R6][R8] Attempt evidence holds part 4 of section Device check on the candidate APK, run directly after part 3 with the same APK: exit 0, with the rows resume, room, ok, sheet, closed, fair, typed, kept and left Met. The flow chooses Fair with the arrow and Enter keys and stops with an error when Needs attention does not have the focus after the save. Row fair: 91 ratings · 9 photos · 1 note missing, Lounge 0/10 and Saved on this device. Row typed: the text, without Saved on this device. Row kept, after Save and exit and Continue inspection: 91 ratings · 9 photos missing, Fair · Photo needed without Note needed, the text and the button Edit note (reviewer-verified against the diff)."
  - "A9 Attempt evidence holds the parts 1, 2 and 3 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A10 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test, the new argument at the one caller of failure, and one stub: failure ignores it. A1 fails on its assertion."
  - "A11 [R8][R9] The page keeps the used choice with its room and its item with rememberSaveable outside the list. The choice takes the focus back when canLeave is true again, and when the sheet closes without a choice. A change of the room forgets it. A tap on a choice during a save, or on another item during a failed save, does not change it. After a failed save the message keeps the focus until the user answers it. The list scrolls to the item with the open sheet or with the used choice only when that item is not on the screen (reviewer-verified against the diff)."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CaptureStateTest passes - the failure text names the status or the note. The other tests of the package pass unchanged. The DoD drives no composable; A2 to A9 and A11 cover the page.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the failure of a note names the status (A1); the failure of a status names the note (A1); the failure of a note does not say what Keep recorded note does (A1)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-NOTE

## Deliverable
The note of an item on the page of an inspection (issue #706, screen fix 3).
Changed: `CaptureScreen.kt`, the failure text in `CaptureState.kt`, and part 4 of the flow.

## Why
Core asks for a note on each item with an adverse status. Without a field for it, no such item can be complete.
`context/DESIGN.md`, `ATTENTION_EXPANDED`: the detailed status, the required evidence and the note show together.
`context/DESIGN.md`, draft writes: `Saved on this device` is quiet, and `Saving…` shows only when a write exceeds 300 ms.

## Design notes
- T2-CAP2-UI-NOTE-RULES, T2-CAP2-UI-NOTE-RECOVERY and T2-CAP2-UI-NOTE-STORE hold the rules of a note. This card shows it.
- Android can stop the drawing of a page in the background. So the page asks for the save once, and `CapturePage` waits for a running save.
- A save under 300 ms changes no text, as DESIGN.md asks. `Saved on this device` can then stay up during that short save.
- A save can reach core and still be reported as failed. So the failure text speaks of changes that are not already recorded, and not of the whole text.
- The root of the app already pads for the keyboard, so the list and the field stay above it.
- T2-CAP2-UI-STATUS-BUTTONS leaves the middle of the strip to this card, because both together pass 120 lines there.
- The field has the label `Note`. The button changes its verb with the stored note, so its name says what it does.
- The prototype stands on the lane candidates and the prototypes of the registered property cards. IF a merged card names a type or a member differently, THEN this card takes the merged name.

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
A recording ends after 180 s. The drafter expects the last tap of part 4 at about 140 s. IF part 4 takes longer than 180 s, THEN the lane moves its last rows to a further part with its own `-Ready` text and says so in the skill.
The counts of part 4 are exact. So each further run of part 4 needs a new run of part 3 just before it.
A first tap can be lost while the computer is busy. The flow waits for the result and stops with an error without it. The lane then runs the parts again from part 3 on.
`Mark` stays before the last tap or key press of a part, because the driver ends with exit code 2 without it.

## Order
- T2-CAP2-UI-NOTE-STORE and T2-CAP2-UI-STATUS-BUTTONS merge before.
- T2-CAP2-UI-NOTE-AUTOSAVE follows at once, because it closes the limit in the non-goals. T2-CAP2-UI-PHRASES and T2-CAP2-UI-RESUME-PLACE follow after it.
- This card changes the page, the flow and the skill. No other card that changes `CaptureScreen.kt`, `AppHost.kt` or one of these two files runs at the same time, T2-CAP2-UI-SETTINGS and T4-SCHEDULE-PAGE included.

## Size estimate
A prototype changes 58 lines: `SKILL.md` 2, `CaptureScreen.kt` 40, `CaptureState.kt` 6, `CaptureStateTest.kt` 5, `ui-verify-main-screen.ps1` 5. It uses star imports where a file takes several names of a package, as `PropertiesScreen.kt` does.
Checked by the drafter, 2026-12-24: the page passes a type check with the Kotlin compiler and the Compose plugin. Five test classes of the inspection package pass on this version (CapturePageTest, CaptureStateTest, CapturePlaceTest, InspectionReviewTest, InspectionFinishTest). An earlier version of the stack of the prototypes also passed the inspection, property, navigation and composition tests in one Gradle run. After that run the failure text of a note, the place of the full stop before a phrase, a comment, some tests and two comparisons in the flow changed. The version with these changes has no Gradle run. In a run with TestNG and without Gradle each mutant of the hygiene line fails a test that it names, and the copy with the stubs of the RED fails the tests of each item that the RED names. Not run: the changed flow, the RED run and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection package passes.
