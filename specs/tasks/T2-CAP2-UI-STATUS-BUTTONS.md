---
id: T2-CAP2-UI-STATUS-BUTTONS
title: Each item of an inspection has OK and Needs attention, stores a tap at once, and a failed save holds the page until the user answers it
status: merged
depends_on: [T2-CAP2-UI-PAGE-STEPS, T2-CAP2-UI-NOTE-STORE, T2-CAP2-UI-CAPTURE-ROOMS]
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
sweep: "git grep -n 'CaptureScreen(\\|CapturePage(\\|roomSaver' on origin/master at dc7a1815 (2026-12-25), android/app/src/main: AppHost.kt is the one caller of CaptureScreen, no screen makes a CapturePage, and AppServices already holds roomSaver. git grep -n 'ModalBottomSheet' there: none, so this is the first sheet. git grep -n 'BackHandler' there: the page has none, and the one of AppHost leaves the page at once."
requirements:
  - R1. Each item shall show two choices, OK and Needs attention, and mark the one that fits its stored status. WHILE a save or a read runs, both choices shall be disabled.
  - R2. WHEN the user taps OK, the page shall store the OK status of the inspection type for that item.
  - R3. WHEN the user taps Needs attention, the page shall open a sheet with exactly the adverse statuses that the item allows, in template order. A tap on one shall start the save of that status and then close the sheet, without a wait for the end of the save. The header of the sheet shall have the button Close before the name of the item. A sheet closed without a choice shall store nothing.
  - R4. WHEN a save ends, the item shall show in one text its stored status and the evidence that core still needs, and a screen reader shall announce that text.
  - R5. IF a save fails, THEN the page shall name the status, the item and the room, take the focus to that message, and offer Try again and Keep recorded status. It shall do so also when the draft cannot be read.
  - R6. WHILE a failed save has no answer or its second try runs, a tap on an enabled choice, a room or Save and exit, and system Back, shall store and open nothing and take the focus to the message.
  - R7. WHEN the user leaves or changes the room during a read, or during a save that is no second try, the page shall do it after that ends, also when a rotation makes a new activity in between.
  - R8. WHEN the user rates an item, the page shall stay in the room of that item, also when no gap is left there.
  - R9. WHILE the page is shown and no sheet is open, a BackHandler of the page itself shall take system Back before the one of AppHost, and ask for the same step as Save and exit.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A save or a read on the main thread
  - A completeness rule in :app: the item shows only the status and the gaps that core gives
  - A callback of the activity in what the page retains
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The focus back on the used choice after a save and after the sheet, and the list at its item after a failed read or in a new activity (T2-CAP2-UI-NOTE R8 and R9)"
  - "The change from one adverse status to another through an accessibility service that uses only the click action: a chosen radio button has no such action, so the user of that service takes OK first"
  - "The note and its phrases (T2-CAP2-UI-NOTE and T2-CAP2-UI-PHRASES)"
  - "The tap on the missing evidence (T2-CAP2-UI-GAP-JUMP)"
  - "The texts Saved on this device and Saving… (T2-CAP2-UI-NOTE)"
  - "Not applicable and Not present at this property: DESIGN.md puts them in an overflow menu, and Not present also changes the property. A later card adds the menu"
  - "The current room in the middle of the strip (T2-CAP2-UI-NOTE)"
  - "Mark remaining items OK, the photo tile and the photo run (screen fixes 3 and 4), and the evidence rail"
  - "A failed save and a rotation during a save on a device: the driver cannot cause them, so A3 and A4 cover them by review"
acceptance:
  - "A1 [R3] CaptureStateTest - an item that allows GOOD, POOR, FAIR and NOT_APPLICABLE offers POOR and then FAIR (dod)."
  - "A2 [R1][R2][R3][R4] The two choices form one selectable group of radio buttons. They stand side by side with equal width, and one below the other where the full labels do not fit. They have 8 dp between them in both forms, and so have the header and the rows of the sheet. Both, and the statuses of the sheet, are disabled while isBusy is true. The sheet starts with one row that holds Close and then the name of the item. It has the item as its pane title and heading and takes the focus to that heading. A tap on a choice or a status that comes while a save runs does not change the room, also when it comes before the next frame shows the choices as disabled. The page keeps the chosen room and the item with the open sheet with rememberSaveable, and the sheet stands outside the list. So the sheet stays open after a rotation. The status text is one polite live region (reviewer-verified against the diff)."
  - "A3 [R5][R6][R9] CaptureScreen holds its own BackHandler. It is always enabled and only calls ask with the step of Save and exit, so system Back waits for a save too. Both choices, the rooms, Save and exit and system Back go through ask or check failed first. During a failed save each that is enabled takes the focus to the message. The message takes its names from lastDraft. It and its two buttons also show when the draft cannot be read, and then in the place of the read failure. They stand above the rooms and scroll by themselves, so the user can reach both also in landscape and can always leave. The two buttons are disabled during a second try (reviewer-verified against the diff)."
  - "A4 [R2][R7][R8] The page keeps CapturePage with retain, together with its scope, which nothing cancels. The retained lambdas reach only AppServices and the id, and run on Dispatchers.IO. The read is readCapture and the save is RoomSaver.stores, so neither throws. Leaving, a room and the sheet are steps as data, and the present composition does them. The effect takes its step from page.step when it runs, and never from a value of the composition. It is a SideEffect without a key, so it also does a step that the user asked for twice before one frame. A rating that the page takes also sets the chosen room (reviewer-verified against the diff)."
  - "A5 [R1][R2][R3][R4] Attempt evidence holds part 4 of section Device check on the candidate APK, run directly after part 3 with the same APK: exit 0, with the rows resume, room, ok, sheet, closed, fair, kept and left Met. Row sheet shows Close above Fair, and Poor, and not Not applicable. The rows hold exact counts. Row resume: 92 ratings · 8 photos missing and Lounge 0/10. Row room: Kitchen-dining 0/14. Row ok: 91 ratings · 8 photos missing and Lounge 1/10. Row fair: 91 ratings · 9 photos · 1 note missing, Lounge 0/10 and Fair · Photo needed · Note needed. Row kept, after Save and exit and Continue inspection: the three texts of row fair again (reviewer-verified against the diff)."
  - "A6 [R1][R3] The same run of part 4 stops with an error when the two choices do not stack at the font scale 1.3. It stops when not exactly one of the two choices of the first item is chosen, or another one than expected: OK after the tap on OK and after Back closes the sheet, and Needs attention after Fair and again after Continue inspection. It also stops when the closed sheet changed a status or a time of change in the database (reviewer-verified against the diff)."
  - "A7 Attempt evidence holds the parts 1, 2 and 3 of section Device check: exit 0, every row Met. Part 3 rates nothing, so its row capture still holds 92 ratings · 8 photos missing (reviewer-verified against the diff)."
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
Changed: `CaptureScreen.kt`, which now runs on `CapturePage` and has its own `BackHandler`, `CaptureState.kt` with the statuses of the sheet, `AppHost` and part 4 of the flow.

## Why
`context/DESIGN.md`, `status-choice`: two equal-width primary choices show `OK` and `Needs attention`, and detailed states open a visible sheet.
`context/DESIGN.md`, `inspection-capture-scaffold`: room changes cross a save barrier, and a failure retains the edits and exposes Retry.

## Design notes
- T2-CAP2-UI-STATUS-SAVE and T2-CAP2-UI-PAGE-STEPS hold the rules of a save and of a step, with their tests. This card shows them.
- The focus on the failure message cannot stop the app. In ui-android 1.11.4 `FocusRequester.requestFocus` without a node prints a warning and returns, and it throws only for the markers `Default` and `Cancel` (read in the classes of that library, 2026-12-24). `SAVE_FAILED` in `context/DESIGN.md` keeps the focus. A disabled choice has already lost the focus, so the message takes it after each failed save.
- `AdverseStatuses.isAdverse` of core decides what is adverse for the type of the inspection.
- `CapturePage` takes a step back when a save starts. A copy of `step` from an earlier composition would still leave the page during that save. So the screen reads `page.step` at the moment that it acts, and calls `stepDone` in the same turn of the main thread. A `LaunchedEffect` with the step as its key does not run again when the user asks for the same step twice before one frame. The second request would then wait until after the next save. No test reaches this effect, so A4 covers it by review.
- The merged page reads the draft itself and leaves through the `BackHandler` of `AppHost`. Both would go past a running save. So `CapturePage` replaces that read, and the page adds its own `BackHandler`. Compose gives system Back to the enabled handler that was added last, and that is the one of the page.
- After a save with an unclear end, `rate` of `CapturePage` only reads the draft and returns false. The user then taps again. The page sets the room only when `rate` returns true.
- In landscape the Pixel 6 has 411 dp of height. The title, the rooms and the failure need more than that together. So the failure stands above the rooms, and the list gives up its height first.
- The tap starts the save first and the sheet closes then, as the interaction table of DESIGN.md says. The sheet does not wait for the end of the save, because it would then cover the message of a failed one.
- A failed save hides the message of a failed read, so the page never shows two buttons `Try again`. The retry of the save reads the draft again.
- Without a chosen room, `roomIndex` follows the first room with a gap. A rating can close the last gap of a room, and the page would then jump to the next room. So a rating chooses its room.
- T2-CAP2-UI-STATUS-SAVE sets three conditions for the caller. `read` and `save` do not throw, or the page stays busy. Both leave the main thread, because `readCapture` and `stores` block. The scope outlives the page.
- `roomIndex` gives 0 for a draft without rooms. So the page checks for rooms first and shows the read failure without them.
- A disabled choice cannot hold the focus. So a user with a keyboard loses the focus with each save until T2-CAP2-UI-NOTE has merged. Until then the page does not meet the focus return of `context/DESIGN.md` after a save: a choice in `STATUS_SHEET(itemId)` gives the focus back to the status field of the item. With that part this card passes 120 lines, so T2-CAP2-UI-NOTE adds it (R8, R9 and A11).
- `context/DESIGN.md` gives a `MODAL_SHEET` a header with Close as its leading action. So Close stands before the name of the item, and the first focus goes to the name.
- `context/DESIGN.md` asks for at least 8 dp between adjacent targets. So the choices and the rows of the sheet have that space. The rows of the merged `FieldLedgerRadioGroup` have none, and this card does not change it.
- The sheet stands beside the list and not in an item of it. A new activity shows the list from its top, and an item that is not on the screen is not composed.
- Both choices of each item are disabled during each save, so their radio buttons can look dimmed for a moment. The lane looks for this in the recording and reports it.
- The choices have 8 dp between them and stack below 328 dp times the font scale. At that width each half holds a radio button of 24 dp, a space of 8 dp and the label `Needs attention` of about 127 dp.
- A screen reader announces a live region when its text changes. So the status and the gaps are one text.
- The prototype stands on origin/master at c947137c, with T2-CAP2-UI-CAPTURE-ROOMS and T2-CAP2-UI-NOTE-STORE merged.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command with `-Ready 'Add property'` and another new output directory. This is part 2.
5. After part 2, run it with `-Ready 'Open property'` and a third new output directory. This is part 3.
6. Directly after part 3, run it with `-Ready 'Draft inspection'` and a fourth new output directory. This is part 4. It opens the first draft of the list, which is the one that part 3 left.
7. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
A recording ends after 180 s. The lane of T2-CAP2-UI-CAPTURE-ROOMS reported the last tap of part 4 at 59 s, and the drafter expects it at about 112 s now. IF part 4 takes longer than 180 s, THEN the lane moves its last rows to a further part with its own `-Ready` text and says so in the skill.
Part 4 rates an item of the draft, and its counts are exact. So each further run of part 4 needs a new run of part 3 just before it. Without one, row `resume` is Not Met.
A first tap can be lost while the computer is busy. The flow waits for the result of each rating and stops with an error without it. The lane then runs part 3 and part 4 again.
`Mark 'left'` stays before the last key press, because the driver ends with exit code 2 without a `Mark`.

## Order
- T2-CAP2-UI-PAGE-STEPS, T2-CAP2-UI-NOTE-STORE and T2-CAP2-UI-CAPTURE-ROOMS have merged. This card changes the page of the last one. It needs the Boolean that `rate` returns since T2-CAP2-UI-NOTE-STORE.
- T2-CAP2-UI-NOTE, T2-CAP2-UI-PHRASES, T2-CAP2-UI-GAP-JUMP and T2-CAP2-UI-RESUME-PLACE follow and change the same page.
- This card changes `AppHost.kt`, the flow and the skill. No other card that changes one of these files runs at the same time, T2-CAP2-UI-SETTINGS and T4-SCHEDULE-PAGE included.

## Size estimate
A prototype on c947137c changes 114 lines: `SKILL.md` 4, `CaptureScreen.kt` 87, `CaptureState.kt` 4, `AppHost.kt` 2, `CaptureStateTest.kt` 6, `ui-verify-main-screen.ps1` 11. It uses star imports where a file takes several names of a package, as `PropertiesScreen.kt` does.
Checked by the drafter, 2026-12-25: the DoD command ran on this version with Gradle and ended with exit code 0. In a run with TestNG and without Gradle each mutant of the hygiene line fails A1, and the copy with the stub of the RED fails A1 on its assertion. Part 4 of the flow ran against a small model of the page with the real check functions of the driver. There it stops, or a row is Not Met, for each fault of A6, for a sheet without Close or with Close below Fair, for a draft that is rated already, and for a status that is gone after Continue inspection. Not run: the flow on a device, the RED run and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection and navigation packages passes.
