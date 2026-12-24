---
id: T2-CAP2-UI-STATUS-BUTTONS
title: Each item of an inspection has OK and Needs attention, stores a tap at once, and a failed save holds the page until the user answers it
status: todo
depends_on: [T2-CAP2-UI-PAGE-STEPS, T2-CAP2-UI-CAPTURE-ROOMS]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureState.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CaptureStateTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-STATUS-BUTTONS.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'CaptureScreen(\\|CapturePage(\\|roomSaver' on the stack of the prototypes with T2-CAP2-UI-CAPTURE-ROOMS (2026-12-24), android/app/src/main: AppHost.kt is the one caller of CaptureScreen, no screen makes a CapturePage, and AppServices already holds roomSaver. git grep -n 'ModalBottomSheet' there: none, so this is the first sheet."
requirements:
  - R1. Each item shall show two choices, OK and Needs attention, and mark the one that fits its stored status. WHILE a save or a read runs, both choices shall be disabled.
  - R2. WHEN the user taps OK, the page shall store the OK status of the inspection type for that item.
  - R3. WHEN the user taps Needs attention, the page shall open a sheet with exactly the adverse statuses that the item allows, in template order. A tap on one shall store that status and then close the sheet. A sheet closed without a choice shall store nothing.
  - R4. WHEN a save ends, the item shall show in one text its stored status and the evidence that core still needs, and a screen reader shall announce that text. The focus shall return to the choice that the user took.
  - R5. IF a save fails, THEN the page shall name the status, the item and the room, take the focus to that message, and offer Try again and Keep recorded status. It shall do so also when the draft cannot be read.
  - R6. WHILE a failed save has no answer, a tap on a choice, a room or Save and exit, and system Back, shall store and open nothing and take the focus to the message.
  - R7. WHEN the user leaves or changes the room during a save, the page shall do it after the save, also when a rotation makes a new activity in between.
  - R8. WHEN the user rates an item, the page shall stay in the room of that item, also when no gap is left there.
  - R9. IF the list was gone during a failed read, or a new activity shows the page, THEN the list shall come back at the item with the open sheet or with the used choice, before that choice takes the focus.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A save or a read on the main thread
  - A completeness rule in :app: the item shows only the status and the gaps that core gives
  - A callback of the activity in what the page retains
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The note and its phrases (T2-CAP2-UI-NOTE and T2-CAP2-UI-PHRASES)"
  - "The tap on the missing evidence (T2-CAP2-UI-GAP-JUMP)"
  - "The texts Saved on this device and Saving… (T2-CAP2-UI-NOTE)"
  - "Not applicable and Not present at this property: DESIGN.md puts them in an overflow menu, and Not present also changes the property. A later card adds the menu"
  - "The current room in the middle of the strip (T2-CAP2-UI-NOTE)"
  - "Mark remaining items OK, the photo tile and the photo run (screen fixes 3 and 4), and the evidence rail"
  - "A failed save and a rotation during a save on a device: the driver cannot cause them, so A3 and A4 cover them by review"
acceptance:
  - "A1 [R3] CaptureStateTest - an item that allows GOOD, POOR, FAIR and NOT_APPLICABLE offers POOR and then FAIR (dod)."
  - "A2 [R1][R2][R3][R4] The two choices form one selectable group of radio buttons. They stand side by side with equal width, and one below the other where the full labels do not fit. Both, and the statuses of the sheet, are disabled while isBusy is true. The sheet has the item as its pane title and heading and takes the focus to that heading. The used choice takes the focus back when canLeave is true again. A tap that comes while a save runs changes neither the used choice nor the room, also when it comes before the next frame shows the choices as disabled. The page keeps its room, item and choice with rememberSaveable outside the list. So this also works after a read that failed and removed the list, after a rotation and after the item was scrolled away. The status text is one polite live region (reviewer-verified against the diff)."
  - "A3 [R5][R6] Both choices, the rooms, Save and exit and system Back go through ask or check failed first. During a failed save each takes the focus to the message. The message takes its names from lastDraft. It and its two buttons also show when the draft cannot be read, and then in the place of the read failure, so the user can always leave. The two buttons are disabled during a second try (reviewer-verified against the diff)."
  - "A4 [R2][R7][R8][R9] The page keeps CapturePage with retain, together with its scope, which nothing cancels. The retained lambdas reach only AppServices and the id, and run on Dispatchers.IO. The read is readCapture and the save is RoomSaver.stores, so neither throws. Leaving, a room and the sheet are steps as data, and the present composition does them. The effect takes its step from page.step when it runs, and never from a value of the composition. A rating also sets the chosen room. The list scrolls to the item with the open sheet or with the used choice only when that item is not on the screen (reviewer-verified against the diff)."
  - "A5 [R1][R2][R3][R4] Attempt evidence holds part 3 of section Device check on the candidate APK: exit 0, with the rows ok, sheet, closed, fair and resume Met. OK raises the count of the room to 1. Fair lowers it to 0 and shows the photo and the note that core needs. After Save and exit and Continue inspection the item still reads Fair (reviewer-verified against the diff)."
  - "A6 [R1][R3] The same run of part 3 stops with an error when the two choices do not stack at the font scale 1.3. It stops when not exactly one of the two choices of the first item is chosen, or another one than expected: OK after the tap on OK and after Back closes the sheet, and Needs attention after Fair. It also stops when the closed sheet changed a status or a time of change in the database (reviewer-verified against the diff)."
  - "A7 Attempt evidence holds part 1 and part 2 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A8 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test and one stub: adverse gives every allowed status. A1 fails on its assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*"
dod_exit: 0
dod_assert: CaptureStateTest passes - the adverse statuses of an item. The other inspection tests and the navigation tests pass unchanged. The DoD drives no composable; A2 to A7 cover the page.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the sheet offers every allowed status (A1); the adverse statuses are sorted (A1)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-STATUS-BUTTONS

## Deliverable
The status buttons of an item (issue #706, screen fix 3).
Changed: `CaptureScreen.kt`, which now runs on `CapturePage`, `CaptureState.kt` with the statuses of the sheet, `AppHost` and part 3 of the flow.

## Why
`context/DESIGN.md`, `status-choice`: two equal-width primary choices show `OK` and `Needs attention`, and detailed states open a visible sheet.
`context/DESIGN.md`, `inspection-capture-scaffold`: room changes cross a save barrier, and a failure retains the edits and exposes Retry.

## Design notes
- T2-CAP2-UI-STATUS-SAVE and T2-CAP2-UI-PAGE-STEPS hold the rules of a save and of a step, with their tests. This card shows them.
- The focus on the failure message cannot stop the app. In ui-android 1.11.4 `FocusRequester.requestFocus` without a node prints a warning and returns, and it throws only for the markers `Default` and `Cancel` (read in the classes of that library, 2026-12-24).
- `AdverseStatuses.isAdverse` of core decides what is adverse for the type of the inspection.
- `CapturePage` takes a step back when a save starts. A copy of `step` from an earlier composition would still leave the page during that save. So the screen reads `page.step` at the moment that it acts, and calls `stepDone` in the same turn of the main thread. No test reaches this effect, so A4 covers it by review.
- A choice is remembered for the focus only when the page takes the rating. During a running save the page ignores a tap. During a failed save a tap on another item goes to the message. In both cases the focus later returns to the item of that save.
- The choice commits first and the sheet closes then, as the interaction table of DESIGN.md says.
- A failed save hides the message of a failed read, so the page never shows two buttons `Try again`. The retry of the save reads the draft again.
- Without a chosen room, `roomIndex` follows the first room with a gap. A rating can close the last gap of a room, and the page would then jump to the next room. So a rating chooses its room.
- T2-CAP2-UI-STATUS-SAVE sets three conditions for the caller. `read` and `save` do not throw, or the page stays busy. Both leave the main thread, because `readCapture` and `stores` block. The scope outlives the page.
- `roomIndex` gives 0 for a draft without rooms. So the page checks for rooms first and shows the read failure without them.
- A disabled choice cannot hold the focus. So the page remembers the used choice and gives the focus back after the save. After a failed save the message keeps the focus until the user answers it. A change of the room forgets the choice.
- Both choices of each item are disabled during each save, so their radio buttons can look dimmed for a moment. The lane looks for this in the recording and reports it.
- The choices stack below 300 dp times the font scale. That width holds two radio buttons with the label `Needs attention`.
- A screen reader announces a live region when its text changes. So the status and the gaps are one text.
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
- T2-CAP2-UI-PAGE-STEPS and T2-CAP2-UI-CAPTURE-ROOMS merge before. This card changes the page of the second one.
- T2-CAP2-UI-NOTE, T2-CAP2-UI-PHRASES, T2-CAP2-UI-GAP-JUMP and T2-CAP2-UI-RESUME-PLACE follow and change the same page.
- This card changes `AppHost.kt`, the flow and the skill. No other card that changes one of these files runs at the same time, T2-CAP2-UI-SETTINGS and T4-SCHEDULE-PAGE included.

## Size estimate
A prototype changes 115 lines: `SKILL.md` 2, `CaptureScreen.kt` 88, `CaptureState.kt` 4, `AppHost.kt` 3, `CaptureStateTest.kt` 6, `ui-verify-main-screen.ps1` 12. It uses star imports where a file takes several names of a package, as `PropertiesScreen.kt` does.
Checked by the drafter, 2026-12-24: the page passes a type check with the Kotlin compiler and the Compose plugin. In a run with TestNG and without Gradle five test classes of the inspection package pass on this version (CapturePageTest, CaptureStateTest, CapturePlaceTest, InspectionReviewTest, InspectionFinishTest), each mutant of the hygiene line fails the test that it names, and the copy with the stub of the RED fails A1. This version also passed the inspection, property, navigation and composition tests in one Gradle run on the stack of the prototypes up to T2-CAP2-UI-RESUME-PLACE. Not run: the changed flow, the RED run and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection and navigation packages passes.
