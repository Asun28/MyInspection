---
id: T2-CAP2-UI-STATUS-BUTTONS
title: Each item of an inspection has OK and Needs attention, stores a tap at once, and a failed save holds the page until the user answers it
status: todo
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

## Attempt evidence
The RED commit is `a291df45`. The candidate code, the flow and the skill text are in `cf721947`. Later commits change only this card file.
The size is 114 changed lines by `git diff --numstat`, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `CaptureStateTest`, 8 tests: an item that allows GOOD, POOR, FAIR and NOT_APPLICABLE offers POOR and then FAIR | passed |
| A2, A3, A4 | The diff of `CaptureScreen.kt` and `AppHost.kt` | for the reviewer |
| A5, A6 | Device check, part 4 below, directly after part 3 with the same APK | exit 0, every row Met |
| A7 | Device check, parts 1, 2 and 3 below | exit 0 each, every row Met |
| A8 | The RED run below | exit 1 |

GREEN on `cf721947`, 2026-12-25T02:09Z: the 55 tests of the DoD and the APK in one Gradle run, exit 0. `aidlc card attempt` runs the whole DoD on the committed candidate.
`scripts/selftest.ps1 -Only 1,7` on `cf721947`, 2026-12-25T02:03Z to 02:08Z: exit 0, `[SELFTEST-ONLY-PASS] gates=1,7`.

### RED (A8)
The `dod_command` ran on `a291df45`, 2026-12-25T02:01Z to 02:03Z: exit 1, 55 tests, 1 failure. That commit holds the changed test and one stub: `adverse` gives every allowed status.
- `Needs attention offers only the adverse statuses that the item allows`: `java.lang.AssertionError: expected [[POOR, FAIR]] but found [[GOOD, POOR, FAIR, NOT_APPLICABLE]]`.

### Mutants and guard sweep (R4)
Copies in one Gradle run on `cf721947`. The unchanged copy passed its 8 tests in that run.

| Mutant | Failing test |
|---|---|
| The sheet offers every allowed status (A1) | `Needs attention offers only the adverse statuses that the item allows` |
| The adverse statuses are sorted (A1) | the same test |

Guards in the composables, which no JVM test runs (the DoD drives no composable):
- The two choices stack below 328 dp times the font scale: part 4 shows both forms, and its flow stops when they do not stack at 1.3.
- Which choice is chosen: `Rated` of part 4 stops the flow unless exactly the expected one is.
- The checks for a failed save before a tap, the focus after a failed save, the room only after a rating that the page takes, the disabled state while `isBusy` is true, and the read failure only without a failed save: only the diff shows them.

### Device check (A5, A6, A7)
Serial `emulator-5580`, headless, API 35, locale en-US. The candidate APK has the sha256 `5dc36a8951060bb389129926d7017ccd23c435eec6f1273cf8b9938b76dde377`, built from `cf721947`. I looked at each picture, and each one shows what its row says.
Part 4 ran directly after part 3. Its last tap came at 103.2 s of the recording, so the flow needs no further part.
The flow stopped at no check of A6: the two choices stack at the font scale 1.3, exactly the expected choice is chosen after `OK`, after Back, after `Fair` and after `Continue inspection`, and the closed sheet changed no status and no time of change in the database.
Dimmed radio buttons: the recording shows the choices of the other items dimmed for about 0.1 s after each of the two ratings (47.27 s to 47.35 s and 76.00 s to 76.08 s).
Not seen on a device: a failed save, a rotation during a save, and what a screen reader says.

Part 1, `part1-1`, 2026-12-25T02:18:50Z to 2026-12-25T02:21:57Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `5f00eb8b4787d1f01555c1794213584fbd12681d76e10de2b8bf745ced49f09f` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `40044644d71367c6300899540b805ae430177e541107bfcb511ba2cf4d1d4a5c` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `1c5a7b453d6cdc976ca3fa8f50347394604e3d310ba92124359ebe30c9a418e7` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `04e5553c5a06f1d4828e83fc1686c9649e488da2b484dd562e373305218f5ec7` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `e7d3e89802e05c948d6b32100a6f62cd6e32a1b50aefa65321e3244625acf2d6` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `fc42ba906cc80db575c7d12a3f8e7824d9b3100eda1f1c1cd3ac93f48d206ea4` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `e7d3e89802e05c948d6b32100a6f62cd6e32a1b50aefa65321e3244625acf2d6` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `1f0f725962b8781cd2acefe09d851556d2714852a61845d5b4897bd33d630f9d` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `1c9f6e72cd7152095518f6192e08d822d23f5ec051061a3850bb0a5fb3084d9f` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `1f0f725962b8781cd2acefe09d851556d2714852a61845d5b4897bd33d630f9d` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `1f0f725962b8781cd2acefe09d851556d2714852a61845d5b4897bd33d630f9d` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `ea9adcba1e7b09c46b3ffd33e43b80da35661306ce20f1136305de1388e076dc` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `ea9adcba1e7b09c46b3ffd33e43b80da35661306ce20f1136305de1388e076dc` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `73312e16f462281da8b1b4848329825610798c56988a7c8eb1ffca392cf51331` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `0384a1722224c73641fd47e3bc69449963af060b2d3517cf45f5e74ca4cec982` | Met |
| video | finished file that lasts to the step-3 tap (117.8 s) | 125.7 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `218354f808c38dcc43a434d813d625f97ea07e8fc4dacdedcd8a0364be17763f` | Met |

Part 2, `part2-1`, 2026-12-25T02:21:59Z to 2026-12-25T02:25:20Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `e2ed2e0779d178bd3b2f881635dde6d98be70993946a962c35c92723373535d7` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `e11fe3c118f09fa9eb6aaaf752b746ccfbf1b487f812f8a6835608afcabd936d` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `d432cc9137bc04d3678f32d45b4b33eb9cfb8a9b6de779f4be1973a0bf9e38ea` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `1c027b0cc8b27b455bf5cda7305c591f60f19ef930a1883f8c7c1d56b54c8f0e` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `df981cdc16ce506cbef367d7697d3f0e9c6b7565e8d7b59286a15cdc7de65270` | Met |
| large | seen:1 Rimu Road 349318268, seen:Cancel, seen:Save property | seen:1 Rimu Road 349318268=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `5055f188474f3275613cc41ca11f1147e1236f4f22ca12d02b9bf2f76320ed8e` | Met |
| saved | once:1 Rimu Road 349318268, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349318268=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `368e4c84104d61d6c7ec3909af7022feb14af665f7afa3845d41734f206dd852` | Met |
| hub | above:Property|1 Rimu Road 349318268, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 349318268=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `fba91f1b5ea18901646ddac04521d94d5df25adef0636e39e616e62110f2791d` | Met |
| list | seen:1 Rimu Road 349318268, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 349318268=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `368e4c84104d61d6c7ec3909af7022feb14af665f7afa3845d41734f206dd852` | Met |
| schedule-row | seen:1 Rimu Road 349318268, no:Not available in this version, no:Open property | seen:1 Rimu Road 349318268=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `8f557a3d66cf911acfd7b7b2b44c372271c974d60999645524e87981be92cab7` | Met |
| opened | above:Property|1 Rimu Road 349318268, seen:Property, seen:1 Rimu Road 349318268, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 349318268=True, seen:Property=True, seen:1 Rimu Road 349318268=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `9f4e057d8fac6ef5f13c2eb1b7d3da8ad2345cbe0bbf6512741fbdda5012be94` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `382c94361796df710e9179081a4205940c19111726cd3803e7fa22719dac2744` | Met |
| video | finished file that lasts to the returned tap (135.2 s) | 139.5 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `782566f4d6fe3905d5f9d240e7cbb6e208b31813777a357e89ad349b5c21b9bd` | Met |

Part 3, `part3-1`, 2026-12-25T02:11:09Z to 2026-12-25T02:15:16Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 349318897, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 25, 2026, above:December 25, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 349318897=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 25, 2026=True, above:December 25, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `f9beb6d79fd637a199340c53b2aa8081901071b878bff29bf02169dd906256b5` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `20ec2ecced99ffc1ebe83c2193e8117be4e741291a9007af032adfab7c1aafb3` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `e4dd0b6739f76f71fd038cf4dd7d8ce08fc9ea5f34989478dd306dfe1034d678` | Met |
| draft | above:Property|1 Rimu Road 349318897, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349318897=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `4cd782e6da5fe95d4920fd9b88ff34d4bb9a610ea79b28c28f66794b8df9dec6` | Met |
| list | seen:1 Rimu Road 349318897, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 349318897=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `ed260c0a733f4e991658fa124aca42ced983bc2057beaa470897f93819a25736` | Met |
| video | finished file that lasts to the list tap (140.5 s) | 164.4 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `58313545bf29efda8f3653b497de46d9ebf5368eb0c2ca951824cafc9e066b4d` | Met |

Part 4, `part4-1`, 2026-12-25T02:15:19Z to 2026-12-25T02:18:10Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings · 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings · 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `c5eabbd4f890005910d7f6dcef8565793b0b32b6b7603c788eb9b3015d88d8f9` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `6e06ee2436d9bbcb92a143bfa31bf159fd42d8ccd0e725baaf6a6343441412a0` | Met |
| ok | seen:91 ratings · 8 photos missing, seen:Lounge 1/10 | seen:91 ratings · 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `efc8d2df76ce1a8d7f681807252ff243aa01cdf87100b314b296b31233ac41d7` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `0b222cf9b408a21e0030a6e739a2bf7e566724af4c49f8f42270f10801a21f9a` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `b96fae6268c39a5c44d1e63f355e31e31def772fc66895567233e3472544eb07` | Met |
| fair | seen:91 ratings · 9 photos · 1 note missing, seen:Lounge 0/10, seen:Fair · Photo needed · Note needed, no:Poor | seen:91 ratings · 9 photos · 1 note missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed · Note needed=True, no:Poor=True | fair.png sha256 `c29984bc1ac6fbf000e6abd1bbbe5c1af86d9e16800c6a32b4901f41c96183ae` | Met |
| kept | seen:91 ratings · 9 photos · 1 note missing, seen:Lounge 0/10, seen:Fair · Photo needed · Note needed | seen:91 ratings · 9 photos · 1 note missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed · Note needed=True | kept.png sha256 `c29984bc1ac6fbf000e6abd1bbbe5c1af86d9e16800c6a32b4901f41c96183ae` | Met |
| left | above:Property|1 Rimu Road 349318897, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349318897=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `6c754e0f05de6b93a28e54ff631414b6cb23d7f370720e297061d8b28c0cd4a4` | Met |
| video | finished file that lasts to the left tap (103.2 s) | 107.7 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `56dde568ee34225a4d62396d2cc2bea50786e67c942cc5a24c768b42eecb2d24` | Met |
