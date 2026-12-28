---
id: T2-CAP2-UI-NOTE
title: A rated item shows its note and a text field for it, the page stores typed text before it goes on, and tells whether all is saved
status: merged
depends_on: [T2-CAP2-UI-NOTE-STORE, T2-CAP2-UI-STATUS-BUTTONS]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePage.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureState.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CaptureStateTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePageTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-NOTE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'failure(' on origin/master at a68f6ccd with the prototype of T2-CAP2-UI-STATUS-BUTTONS (2026-12-25), feature/inspection of android/app/src: CaptureState.kt, CaptureScreen.kt and CaptureStateTest.kt, all changed here. git grep -n 'isStepAsked' there: none. git grep -n 'isWindowFocused' there: none."
requirements:
  - R1. WHILE an item has a status, the item shall show its stored note and one button, Add note or Edit note. WHILE its note is open, it shall show the text field in their place.
  - R2. WHEN core has stored an adverse status, the note of that item shall open, also when a second try stored it. A rating that core did not get shall open no note. A step that the user asks for during the save takes the place of the opening. IF the read after that save fails, THEN no note opens, and the item shows its button after the next read.
  - R3. WHEN the user changes the room, opens the sheet of statuses, opens another note, taps Save and exit or goes Back, the page shall first store typed text.
  - R4. WHEN another app, the lock screen or a sheet comes in front, the page shall store typed text, or do so right after a running save, and after a failed save once the user has answered it with Try again or Keep recorded status. Keep editing drops the request. A step that waits shall keep its place.
  - R5. IF the save of a note fails, THEN the page shall name the note, the item and the room, say what Keep recorded note does, and offer Try again, Keep editing and Keep recorded note. Keep editing needs a draft.
  - R6. WHEN a save takes longer than 300 ms, the page shall show Saving…. WHILE a draft shows, isStored of CapturePage is true and no such text shows, it shall show Saved on this device.
  - R7. WHEN the page opens or the room changes, the strip shall show the current room in its middle, as far as the ends of the strip allow.
  - R8. WHEN a save succeeds, its failure gets an answer or the sheet of statuses closes, the focus shall return to the choice that the user took. In touch mode a choice takes no focus, so this holds for a keyboard.
  - R9. IF the list was gone during a failed read, or a new activity shows the page, THEN the list shall come back at the item with the open sheet or with a used choice that has not taken the focus back yet, before that choice takes it.
  - R10. WHEN the save of a rating fails, or the save of a note fails while a step waits, the message shall take the focus. WHEN the save of a note fails without such a step, the focus shall stay where it is, so the user can type on.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A save or a read on the main thread
  - A dialog for unsaved changes
  - A button that has no effect
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The save after a pause in the typing (T2-CAP2-UI-NOTE-AUTOSAVE). Until that card merges, all edits since the last confirmed save of the note can be lost when the process ends while the page is in front, for example in a crash, or while a failed save waits for an answer"
  - "The suggested phrases (T2-CAP2-UI-PHRASES)"
  - "Voice input, which DESIGN.md gives to product V2"
  - "The evidence rail and the photo tile (the photo cards)"
  - "A failed save on a device: the driver cannot cause one, so A5 covers it by review"
acceptance:
  - "A1 [R5] CaptureStateTest - the failure text names the status after a failed rating and the note after a failed note, each with the item and the room. After a failed note it ends with the sentence: Keep recorded note closes the editor and discards any changes not already recorded. (dod)"
  - "A2 [R1][R3][R4] The field takes its text from the open note of its own room and item, and a late key press does not reach the note of another item. The field and the button stand 8 dp below the choices. Each way in R3 is a step of ask (reviewer-verified against the diff)."
  - "A3 [R2] The screen asks for the note only when rate tells that core gets or has the adverse status. After a failed save whose read also failed, or showed no status for the item, the first tap only reads the draft again, rate returns false, and no note opens (reviewer-verified against the diff)."
  - "A4 [R4] The page asks for KeepNote when its window loses the focus. It collects the state of the window and needs no new frame for it (reviewer-verified against the diff)."
  - "A5 [R5] Keep editing shows only after a failed note and with a draft, and the last button then reads Keep recorded note. It closes the editor and drops each change that core does not hold, also text typed after the failure. The failure of a status keeps its two buttons. During a second try the buttons of a failed status are disabled. The message and the buttons of a failed note go, and come back when it fails again (reviewer-verified against the diff)."
  - "A6 [R6] Saving… appears 300 ms after isSaving starts and goes with its end, and a slow read does not show it. isStored is false while a save runs, so the line is empty before Saving… comes. The line keeps its height without a text, so no control moves (reviewer-verified against the diff)."
  - "A7 [R7] The strip first shows the current room and then scrolls it to the middle. The list stops at its own ends (reviewer-verified against the diff)."
  - "A8 [R1][R2][R3][R6][R8] Attempt evidence holds part 4 of section Device check on the candidate APK, run directly after part 3 with the same APK: exit 0, with the rows resume, room, ok, sheet, closed, fair, typed, kept and left Met. The flow chooses Fair with the arrow and Enter keys and stops with an error when Needs attention does not have the focus after the save. Row fair: 91 ratings · 9 photos · 1 note missing, Lounge 0/10 and Saved on this device. Row typed: the text, without Saved on this device. Row kept, after Save and exit and Continue inspection: 91 ratings · 9 photos missing, Fair · Photo needed without Note needed, the text and the button Edit note (reviewer-verified against the diff)."
  - "A9 Attempt evidence holds the parts 1, 2 and 3 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A10 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test, the new argument at the one caller of failure, and two stubs: failure ignores it, and isStepAsked is true for each request. A1 and A12 fail on their assertions."
  - "A11 [R8][R9] The page keeps the used choice with its room and its item with rememberSaveable outside the list. The choice takes the focus back when canLeave is true again, and when the sheet closes without a choice. A change of the room and the return of the focus forget it. A tap on a choice during a save, or on another item during a failed save, does not change it. While a failed save has no answer, the choice does not take the focus. The list scrolls to the item with the open sheet or with the used choice only when the list stands at its top and that item is not on the screen. So a save does not move a list that the user has scrolled (reviewer-verified against the diff)."
  - "A12 [R10] CapturePageTest - isStepAsked is true after the failed save of a note for a step, and false after one for KeepNote alone (dod). The message takes the focus only as R10 says, and it is a polite live region (reviewer-verified against the diff)."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CaptureStateTest and CapturePageTest pass - the failure text names the status or the note, and the page tells whether a step waits. The other tests of the package pass unchanged. The DoD drives no composable; A2 to A9, A11 and A12 cover the page.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the failure of a note names the status (A1); the failure of a status names the note (A1); the failure of a note does not say what Keep recorded note does (A1); isStepAsked counts KeepNote (A12); isStepAsked is never true (A12)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-NOTE

## Deliverable
The note of an item on the page of an inspection (issue #706, screen fix 3).
Changed: `CaptureScreen.kt`, the failure text in `CaptureState.kt`, `isStepAsked` in `CapturePage.kt`, and part 4 of the flow. The focus on the used choice comes with it, because T2-CAP2-UI-STATUS-BUTTONS has no room for it.

## Why
Core asks for a note on each item with an adverse status. Without a field for it, no such item can be complete.
`context/DESIGN.md`, `ATTENTION_EXPANDED`: the detailed status, the required evidence and the note show together.
`context/DESIGN.md`, draft writes: `Saved on this device` is quiet, and `Saving…` shows only when a write exceeds 300 ms.

## Design notes
- T2-CAP2-UI-NOTE-RULES, T2-CAP2-UI-NOTE-RECOVERY and T2-CAP2-UI-NOTE-STORE hold the rules of a note. This card shows it.
- Android can stop the drawing of a page in the background. So the page asks for the save once, and `CapturePage` waits for a running save.
- `isStored` is false while a save runs. So `Saved on this device` goes for the short time of each save, and `Saving…` comes only after 300 ms, as DESIGN.md asks. The page never says that an answer is saved before core has it.
- A disabled choice cannot hold the focus. So the page remembers the used choice and gives the focus back after the save. It remembers it also when the page only reads the draft again.
- After a failed rating the message keeps the focus. A tap during a running save changes neither the used choice nor the room.
- A save can reach core and still be reported as failed. So the failure text speaks of changes that are not already recorded, and not of the whole text.
- DESIGN.md gives the focus to the message when a failed save stops a step (exit guards), and lets `SAVE_FAILED` keep the focus. A save for `KeepNote` stops no step. So its failure does not close the keyboard, and the message is a live region.
- The root of the app already pads for the keyboard, so the list and the field stay above it.
- T2-CAP2-UI-STATUS-BUTTONS leaves the middle of the strip to this card, because both together pass 120 lines there.
- `context/DESIGN.md` asks for at least 8 dp between adjacent targets. So the note has that space above it.
- The field has the label `Note`. The button changes its verb with the stored note, so its name says what it does.
- The prototype stands on origin/master at a68f6ccd with the prototype of T2-CAP2-UI-STATUS-BUTTONS. IF a merged card names a type or a member differently, THEN this card takes the merged name.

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
A prototype changes 94 lines: `SKILL.md` 2, `CapturePage.kt` 2, `CaptureScreen.kt` 71, `CaptureState.kt` 6, `CapturePageTest.kt` 1, `CaptureStateTest.kt` 5, `ui-verify-main-screen.ps1` 7. It uses star imports where a file takes several names of a package, as `PropertiesScreen.kt` does.
Checked by the drafter, 2026-12-25: the DoD command ran on this version with Gradle and ended with exit code 0. In a run with TestNG and without Gradle CaptureStateTest, CapturePageTest and CapturePlaceTest pass on this version. Each mutant of the hygiene line fails a test that it names, and the copy with the stubs of the RED fails the tests of each item that the RED names. Part 4 of the flow ran against a small model of the page with the real check functions of the driver. The model shows the order and the texts of the rows, not the layout. It stops, or a row is Not Met, when the focus does not come back, when no note opens and when the note is lost after Continue inspection. Not run: the changed flow on a device, the RED run with Gradle and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection package passes.
