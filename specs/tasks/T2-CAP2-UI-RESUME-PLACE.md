---
id: T2-CAP2-UI-RESUME-PLACE
title: A continued inspection opens at the room, the position, the item and the open note where the user left it, also in a new process
status: todo
depends_on: [T2-CAP2-UI-PHRASES, T2-CAP2-UI-PLACE-RULES, T5-ERASURE-RULES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePlace.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePlaceTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/StoragePlacesTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-RESUME-PLACE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'getSharedPreferences' on origin/master at 30dc7dee with the prototype of T2-CAP2-UI-PHRASES (2026-12-25), android/app/src/main: ReminderReceiptStore.kt, CaptureDefaultsStore.kt, PhotoQualitySettings.kt and BackupDetails.kt, each with its own file. git grep -n 'CapturePlace' there: CapturePlace.kt only."
requirements:
  - R1. WHILE the rooms of an inspection show, the app shall keep its place 100 ms after each change, and at once when a room closes or the rooms go.
  - R2. WHEN the user continues the inspection, the page shall open at the kept room, scroll position and open note, also after the process ended. IF a sheet of statuses is open or a choice waits for its focus, THEN it shall open at that item, as R9 of T2-CAP2-UI-NOTE asks.
  - R3. WHEN the page has opened at a kept place, the focus shall go once to the item that the user touched last, if its name is on the screen. Otherwise it shall go to the first item whose name is, and without one to the first item on the screen. An open sheet of statuses and a choice that waits for its focus shall keep it.
  - R4. The last item and the open note shall count only in their own room.
  - R5. The app shall keep the place on the device, by the id of the inspection, and store no status, note, address or name with it.
  - R6. The table PLACES of StoragePlacesTest shall hold one line for AppHostKt, in the group that Android deletes with the data of the app. No other line of that file shall change.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A new table, or a write to the app database
  - A read of the place on the main thread
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The tap on the missing evidence and its focus (T2-CAP2-UI-GAP-JUMP)"
  - "The one message after a new process that names the property and the room: the page does not know the address before the top bar card of T2-CAP2-UI-HOST"
  - "The removal of the place of a finished inspection: it is one short text, and the page card of issue #771 can remove it"
acceptance:
  - "A1 [R1][R4] CapturePlaceTest - the place of a room has the item of its first entry, the hidden part, the last item and the open note. A last item and an open note of another room do not count, and the heading gives no item (dod)."
  - "A2 [R3] CapturePlaceTest - the focus goes to the last item among the names on the screen, else to the first name, else to the first item, and to none on an empty screen (dod)."
  - "A3 [R1][R2][R5] The page shows no room before it has read the place on Dispatchers.IO and has a draft, so a failed first read does not lose the open note. Back or Save and exit during the first read still leaves, and the kept place stays as it was. It opens the note in the same frame as the room, so the scroll position fits. It keeps the place under the id of the inspection, in a preferences file of its own. It keeps the place at once when the list leaves the page. The text holds stable ids, a scroll offset and no typed text, status, address or name (reviewer-verified against the diff)."
  - "A4 [R3] A choice, a typed note, a phrase and the button of a note each set the last item. So does the button Needs attention, also when its sheet closes without a choice. The focus goes to the name of the item once for each time that the page opens, a new activity included, and not when the rooms come back after a failed read or the user comes back to the kept room later. It does not go there while a failed save waits, the sheet of statuses is open, or the used choice takes the focus back. The name that takes the focus belongs to its room and its item (reviewer-verified against the diff)."
  - "A5 [R1][R2][R3] Attempt evidence holds part 4 and part 5 of section Device check on the candidate APK, run one after the other directly after part 3 with the same APK: exit 0, every row Met. In row kept of part 4 the note is open again after Continue inspection. In part 5, with the rows place and restored, the flow rates the second item of the second room, scrolls and stops the app. It stops with an error when the page did not scroll. After the new start each text of the page stands at the same position, the note is open, and the second item has the focus, or the flow stops with an error (reviewer-verified against the diff)."
  - "A6 Attempt evidence holds the parts 1, 2 and 3 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the two changed tests and stubs: place takes the last item and the open note of any room, and focus gives the last item. A1 and A2 fail on their assertions, and A8 fails with line without a place in the code."
  - "A8 [R6] StoragePlacesTest passes with one new line in PLACES, for AppHostKt (dod)."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*" --tests "nz.myinspection.app.platform.StoragePlacesTest"
dod_exit: 0
dod_assert: CapturePlaceTest passes - the place of a room and the item that takes the focus. StoragePlacesTest passes with the new line. The other tests pass unchanged. The DoD drives no composable; A3 to A6 cover the page.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the place starts one item too late (A1); the last item of another room counts (A1); the open note of another room counts (A1); the focus goes to an item whose name is hidden (A2); the last item gets no focus (A2); no focus without a name on the screen (A2); PLACES has no line for AppHostKt (A8)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-RESUME-PLACE

## Deliverable
The return to the exact item (issue #706, last part of screen fix 3 before the photos).
Changed: `CaptureScreen.kt`, `CapturePlace.kt` with two rules, `AppHost`, one line of `StoragePlacesTest.kt`, and the parts 4 and 5 of the flow.

## Why
`context/DESIGN.md`, `inspection-capture-scaffold`: restore returns to the exact item.
The plan asks for the return by `inspectionId`, `roomInstanceId` and `stableId`, with the open state and the scroll position.

## Design notes
- The place is state of the page and no evidence. So it stays out of the database, its backup and its hash.
- The app allows no system backup (`allowBackup="false"`), and `data_extraction_rules.xml` also excludes the preferences from the transfer to another device, so the file stays on the device. It is a preferences file, `capture_places`, so `Delete all local data` removes it with the data of the app. `plans/local-data-erasure.md` names it.
- A name counts as on the screen when the top of its item and the next 64 dp are there. That is the padding and two lines. Without such an item, for example in landscape, the focus moves the list to the first name.
- `getString` throws for a preference of another type. The page reads the value through `all`, so such a preference counts as absent and the page opens as without a kept place.
- The effects that keep the place have the ids of the room and of its items as their key, and no index. The effect that opens the page at its place looks before its last wait and after it whether another part of the page has asked for the focus. A used choice takes its focus during that wait and is then no longer known.
- The page keeps the list states of all rooms itself. So after a failed read, which hides the rooms, each list comes back where the user left it. R9 of T2-CAP2-UI-NOTE brings it back at the item with the used choice, because it started at its top there. The difference shows only when the user scrolled that item away during the save, and it is the same then as after a save without a failure.
- Rotation uses the same way, so the page needs no second rule for it.
- The rows for the new process stand at the end of part 5 of the flow. Part 4 has no room for them before the 180 s of a recording.
- A restored page can start below the heading of its room. So the flow reads the current room from the selected segment of the strip.
- The prototype stands on origin/master at 30dc7dee with the prototypes of the capture cards from T2-CAP2-UI-STATUS-BUTTONS to T2-CAP2-UI-PHRASES. IF one of them merges with another text than its prototype, THEN the merged text wins, and the lane makes the changes of this card in it.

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
A recording has no time limit since T0-UI-VERIFY-LIST-TOP, so a part may take longer than 180 s.
The counts of part 4 are exact. So each further run of part 4 needs a new run of part 3 just before it, and part 5 needs the note that part 4 leaves.
A first tap can be lost while the computer is busy. The flow waits for the result and stops with an error without it. The lane then runs the parts again from part 3 on.
`Mark` stays before the last tap or key press of a part, because the driver ends with exit code 2 without it.

## Order
- T2-CAP2-UI-PHRASES merges before; both change `CaptureScreen.kt` and `AppHost.kt`. T2-CAP2-UI-PLACE-RULES has merged and gives the place.
- T5-ERASURE-RULES has merged (f3c123f0c). This card uses no code of it and changes no text of it. The kept place falls under the first line of `ErasureTexts.removed` in `ErasureRules.kt`: `Properties, tenancies, inspections, notices and the schedule`.
- T3-REPORT-EXPORT-WIRING, T5-BACKUP-ATTEMPT, T5-ERASURE-RUN and T5-RESTORE-SWAP also change `StoragePlacesTest.kt`. This card runs beside none of them. Each order works, because each card adds its own line.
- The photo cards follow on the same page.
- This card changes the page, the flow and the skill. No other card that changes `CaptureScreen.kt`, `AppHost.kt` or one of these two files runs at the same time. On 2026-12-25 the open ones are T2-CAP2-UI-BACK-ARROW, T4-SCHEDULE-FIRST-INSPECTION, T5-LOCAL-DATA-ERASURE, T2-CAPTURE-UI and the capture cards before this one.

## Size estimate
A prototype changes 95 lines: `SKILL.md` 6, `CapturePlace.kt` 9, `CaptureScreen.kt` 48, `AppHost.kt` 7, `CapturePlaceTest.kt` 11, `StoragePlacesTest.kt` 1, `ui-verify-main-screen.ps1` 13. It uses star imports where a file takes several names of a package, as `PropertiesScreen.kt` does.
Checked by the drafter, 2026-12-25: the DoD command ran on this version with Gradle and ended with exit code 0. In a run with TestNG and without Gradle CaptureStateTest, CapturePageTest and CapturePlaceTest pass on this version. Each mutant of the hygiene line fails a test that it names, and the DoD command on the copy with the stubs of the RED ends with exit code 1 and fails the tests of each item that the RED names. The parts 4 and 5 of the flow ran against a small model of the page with the real check functions of the driver. The model shows the order and the texts of the rows, not the layout. Not run: the changed flow on a device and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection and navigation packages and StoragePlacesTest pass.

## Attempt evidence
The RED commit is `3d40da73`. The code, the flow and the skill are in `2c981c54`. Later commits change only this card file.
The size is 95 changed lines by `git diff --numstat`, the card file not counted: `SKILL.md` 6, `CapturePlace.kt` 9, `CaptureScreen.kt` 48, `AppHost.kt` 7, `CapturePlaceTest.kt` 11, `StoragePlacesTest.kt` 1, `ui-verify-main-screen.ps1` 13.

| Item | Proof | Result |
|---|---|---|
| A1 | `CapturePlaceTest`: `the place of a room starts at its first item on the screen, and takes the last item and the open note only of that room` | passed |
| A2 | `CapturePlaceTest`: `the focus goes to the last item when its name is on the screen, else to the first item that can take it` | passed |
| A3, A4 | the effect after `val name` in `CaptureScreen`, the two effects at the top of `CaptureRooms`, and `places` with its two uses in `AppHost.kt` | for the reviewer |
| A5 | Device check, parts 4 and 5 below | exit 0 each, every row Met |
| A6 | Device check, parts 1, 2 and 3 below | exit 0 each, every row Met |
| A7 | The RED run below | exit 1 |
| A8 | `StoragePlacesTest`: `each class that asks Android for a place to keep data has a line in the inventory` | passed |

GREEN with the code of `2c981c54`, 2026-12-28T12:30Z: the 69 tests of the DoD passed in one Gradle run that also built the APK. The run itself ended with exit 1, because it also held the mutant of A8 below. `aidlc card attempt` runs the whole DoD on the committed candidate.
Selftest gates 1 and 7: `[SELFTEST-ONLY-PASS] gates=1,7`. `scripts/ui-verify-main-screen-checks.ps1` ran on `2c981c54` too: `[UI-FLOW-CHECKS-PASS] 7 cases`.

### RED (A7)
The `dod_command` ran on `3d40da73`, ended 2026-12-28T12:27Z: exit 1, 69 tests, 3 failures. That commit holds the two changed tests and the stubs: `place` takes the last item and the open note of any room, and `focus` gives the last item. Each failure is a `java.lang.AssertionError`:
- A1, `the place of a room starts at its first item on the screen, and takes the last item and the open note only of that room`: the second place holds `last=wall, openNote=door` in place of `last=null, openNote=null`.
- A2, `the focus goes to the last item when its name is on the screen, else to the first item that can take it`: `expected [[wall, door, floor, null]] but found [[wall, wall, wall, wall]]`.
- A8, `each class that asks Android for a place to keep data has a line in the inventory`: `line without a place in the code: app/navigation/AppHostKt getSharedPreferences`.

### Mutants and guard sweep (R4)
Copies of `CapturePlace.kt` and its test in one Gradle run on `2c981c54`. The unchanged copy passed its 6 tests. For A8, a copy of `StoragePlacesTest.kt` without the new line ran in the GREEN run.

| Item | Mutant | Failing test |
|---|---|---|
| A1 | The place starts one item too late | `the place of a room starts at its first item on the screen, and takes the last item and the open note only of that room` |
| A1 | The last item of another room counts | the same test |
| A1 | The open note of another room counts | the same test |
| A2 | The focus goes to an item whose name is hidden | `the focus goes to the last item when its name is on the screen, else to the first item that can take it` |
| A2 | The last item gets no focus | the same test |
| A2 | The first name on the screen gets no focus | the same test |
| A2 | No focus without a name on the screen | the same test |
| A8 | `PLACES` has no line for `AppHostKt` | `each class that asks Android for a place to keep data has a line in the inventory`: `new place, add its line` |

No unit test drives a composable, so the guards of `CaptureScreen.kt` have no mutant. The device check and the review cover them.

### Device check (A5, A6)
Serial `emulator-5580`, headless, API 35, locale en-US. The candidate APK has the sha256 `2c41849162f0727a1f8d07879320fc3205326adcaa849e8ea124e4313e134a17`, built from the code of `2c981c54`. The later commits change no file of the APK.
I looked at each picture, and each one shows what its row says.
The counted runs, in this order: part 1 (`part1-2`), part 2 (`part2-2`), part 3 (`part3-4`), part 4 (`part4-4`), part 5 (`part5-4`), all with the same APK. Part 4 ran directly after part 3, and part 5 directly after part 4. No tap was made by hand.
Three runs failed, none of them on the page of this card:
- `part1-1`, 2026-12-28T12:37:27Z to 12:37:33Z, exit 1: an adb server already ran. The lane had started it itself with a picture command 2 s before the server start, and stopped it by its pid.
- `part3-2`, 2026-12-28T12:55Z to 13:06:06Z, exit 1, `the device does not settle`: Android showed `System UI isn't responding` again after each of 39 taps on Wait.
- `part3-3`, 2026-12-28T13:06Z to 13:10:16Z, exit 1, `not typed: 1 Rimu Road 349020315`: the page Add property held only `3490215`, so key presses were lost. No property was saved.
After each failure of part 3 the parts ran again from part 3 on.

Part 1, `part1-2`, 2026-12-28T12:41:03Z to 2026-12-28T12:48:09Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `651f3f1dba9da054a4259f6f6cbfa7de0c6503052a772763b78e69bab709b474` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `c9665c49a035973f4394e4f86ac725b9f34b286d6a015863269e775eb232f541` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `760c0bc72c855fae53c7eaac64138aef5165450be7f5bf912f44751f8eb151c2` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `902429baf3df61cecb4044729c861167c64ad6e8d9d0a75ba0d1d48bcd65520e` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `760c0bc72c855fae53c7eaac64138aef5165450be7f5bf912f44751f8eb151c2` | Met |
| quality-Medium | above:Photo quality|New photo quality, seen:Medium, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Medium=True, no:Schedule=True, no:Settings=True | quality-Medium.png sha256 `72c80db25e8f63a60f86af27a7035bb59c0cb1d0bfbf3058c232f25d4877ec74` | Met |
| left-Medium | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Medium.png sha256 `d1127c0e3e9e23c7f9c3dd4d96517e426b0323d27c91bbc62aca3d7cf99e578b` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `405fda68c7448c227ae3d68863a47c8304604ad55f9d79a8a71627e5824938ad` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `295add3c885b655d1fc2f5d6588d179f76ddf243110748ab7018975ddca040c8` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `405fda68c7448c227ae3d68863a47c8304604ad55f9d79a8a71627e5824938ad` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `405fda68c7448c227ae3d68863a47c8304604ad55f9d79a8a71627e5824938ad` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `b3abb5de8ce0c2c89a116f86353134cdb4548e1adfbf59362f29a6b627bccd37` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `9cc7d246aed3a7c76257ec0292ea763ba7f384e33470c3e471d8a99fcd80e145` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `fe950374b1b00e1a1b1238c2c9ced1d667772a767d6948de99a3715078a4b2d2` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `b1d9a6eca36b15b89ac389249ebde6ecf8d14079fc820f14cc1ab48e7ed4c310` | Met |
| video | finished file that lasts to the step-3 tap (191.7 s) | 202.6 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `a9da142fbbb7c6b0992a9cdcfb71224f81ddda63d98a66c6777a0b0303d42e38` | Met |

Part 2, `part2-2`, 2026-12-28T12:48:10Z to 2026-12-28T12:55:05Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `c22f38db7729a7b41a0d1b7464864b8b1f42485d20af321fbfa9cf03a1d077af` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `1c4b368355ff9907e6f8595277ace53b789fc7f60235932234019a884af92566` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `eaea3d184d8017443c9f27992098619da207c77a57e32081224fb5320235b84c` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `dcb5ce094179503f59e953d8a6a2220e1d373446d082768a865a96a2b4ec9a4b` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `3b56e1f2622d9f08f1b24efbcb5ce5805c0eb80aec464265f020e52f104435df` | Met |
| large | seen:1 Rimu Road 349021399, seen:Cancel, seen:Save property | seen:1 Rimu Road 349021399=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `4ceda6a214c4c3c1e54ba4794ce0febd96e21f4e7671de1fb9939897c259cc2a` | Met |
| saved | once:1 Rimu Road 349021399, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349021399=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `66e146a7b87d2d24cce3f8bc178337495c96df70701a98213b89dd2b84772542` | Met |
| hub | above:Property|1 Rimu Road 349021399, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 349021399=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `eb2d004f9f51bb4a23e7ba45c14f03489e79e3dec032628af5df5012033ca68f` | Met |
| list | seen:1 Rimu Road 349021399, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 349021399=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `66e146a7b87d2d24cce3f8bc178337495c96df70701a98213b89dd2b84772542` | Met |
| schedule-row | seen:1 Rimu Road 349021399, no:Not available in this version, no:Open property | seen:1 Rimu Road 349021399=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `cdc149362756b50ba8c7c9d13f310d92bcb4755eb9079b141b627c91aa7e15c0` | Met |
| opened | above:Property|1 Rimu Road 349021399, seen:Property, seen:1 Rimu Road 349021399, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 349021399=True, seen:Property=True, seen:1 Rimu Road 349021399=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `526edcdbc1b32ddbda8f4e93634bcdb8d4a47b3b9b79f3e0f8c93243e7b11602` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `b1f01729154953a32faca418addece99b4b237e820170ac41cde97ac0ee4a46b` | Met |
| video | finished file that lasts to the returned tap (247.9 s) | 254.9 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `00e6f59580181e1529f0f5a72b7487e2004d0934c248acb8cac91a47037672c5` | Met |

Part 3, `part3-4`, 2026-12-28T13:13:55Z to 2026-12-28T13:21:08Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 349019869, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 29, 2026, above:December 29, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 349019869=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 29, 2026=True, above:December 29, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `3008a07cc9fcda3983d9119c0998d43f6927c6ad8b4f259f5478195c0087c1ca` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `c703853dbafbfb06912fa7cd7fb251f5801014878f8b753061e750749104234c` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `40a9ede678f12701cfb02a9afbe75bab6755cedc2ec01a72a219f656660c703c` | Met |
| draft | above:Property|1 Rimu Road 349019869, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349019869=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `85845b2b86dfc9e2bb67fe917b270715b5ca5075427f07c5728162f467dc2f19` | Met |
| list | seen:1 Rimu Road 349019869, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 349019869=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `f7e2cd765f3efcecc55741a47bad4419d616695bb97f4993c518af246b85c29c` | Met |
| video | finished file that lasts to the list tap (208.4 s) | 286 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `2f341192df00ef120e6a5d4717519b84d4b7dabe92bbdb14be7677fda4a9f877` | Met |

Part 4, `part4-4`, 2026-12-28T13:21:09Z to 2026-12-28T13:26:10Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings · 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings · 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `19271d5160a263e5840f90e9c67aa98cea0e3dadb32406b91a06529c342f3139` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `8271ad76172df4126368f09fe1f39c27ea718adbbc9ecaf15921c3f5b20e281f` | Met |
| ok | seen:91 ratings · 8 photos missing, seen:Lounge 1/10 | seen:91 ratings · 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `8edb1b5ada12ec189b674ce2b921fa87fe3b6134174d5b5860ddcf79a801911a` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `41ac1cb449937254808cee8825990a7ee4db5388c2fe8a9cf44e3ec6ba373774` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `8edb1b5ada12ec189b674ce2b921fa87fe3b6134174d5b5860ddcf79a801911a` | Met |
| fair | seen:91 ratings · 9 photos · 1 note missing, seen:Lounge 0/10, seen:Fair · Photo needed · Note needed, seen:Saved on this device, no:Poor | seen:91 ratings · 9 photos · 1 note missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed · Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `92836dead07e4800f1892c80f04b55527ee9768a8e2b333eb0d7c1ed01d7b6d3` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `da2e6741233a4f30b443a84cdfda72e05b1b7769eefee5ad764388877f2bafb3` | Met |
| kept | seen:91 ratings · 9 photos missing, seen:Lounge 0/10, seen:Fair · Photo needed, no:Fair · Photo needed · Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings · 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed=True, no:Fair · Photo needed · Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `0c4c2b4a3ee414096f476c160acf4b5c93a512ee00632aa319764c4a6c532b5c` | Met |
| left | above:Property|1 Rimu Road 349019869, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349019869=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `f501919dfc06b5e97ba817eafb58c2f90b0b3e19030afb6df07a0495cc49b9d5` | Met |
| video | finished file that lasts to the left tap (157.9 s) | 162.9 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `2b7409bd96e6074108179364694d97ba5e6c308737eb4627afedf2adadc12cf6` | Met |

Part 5, `part5-4`, 2026-12-28T13:26:11Z to 2026-12-28T13:31:02Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `0491883dc4621f4880621475120e4aac525707622a2f52c2c270cd7130e77923` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `185f3c53fa8e4e0b31b970b413852a935bf95447432f6a91196d9422b2542203` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `327d09b7431502e72c14b619237be99bbb87d893815093758b3fedbb159eb245` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair · , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair · =True, seen:Note=True | place.png sha256 `06497637261e8a87e6b78fe625da18fccb317e51609f662aa16a33f49e977136` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair · , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair · =True, seen:Note=True | restored.png sha256 `80f4f52e69af63b00a1ad738ad87bbbe389710d6dab1e943ce87f4ad6ccd4a22` | Met |
| end | above:Property|1 Rimu Road 349019869, seen:Continue inspection | above:Property|1 Rimu Road 349019869=True, seen:Continue inspection=True | end.png sha256 `04874931814718c99a78293dde4217d1625ebfc6d6cf40f11e235f154feeb778` | Met |
| video | finished file that lasts to the end tap (145.9 s) | 155.5 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `7b0b56d4ff7b49910480f577067fbf7e4220fd690e912f0d78960c67693c19db` | Met |

### Extra run, not part of the acceptance
`probe-1`, 2026-12-28, a flow of this lane that is not committed, ran after part 5 with the same APK: driver exit 0, last line `job: 0 left`.
- The stored text of the inspection was `01a2bcce-527f-7404-bed6-3f9d54b953bf||71|KIT-DOOR-01|KIT-DOOR-01`: the id of the room, no first item because the heading was first, 71 pixels, the last item and the open note.
- The night mode was switched on, which creates the activity again. Each text stood at the same position, and `Doors & door furniture condition` had the focus again.
- With the sheet of `Walls & ceiling condition` open, the night mode was switched off. The sheet stayed open, and its title had the focus.
- After that sheet closed, no node with a text had the focus. The run used taps only, and Android gives a choice no focus in touch mode. Part 4 proves the return of the focus with keys.
- Continue inspection and then system Back at once led back to the page of the property, and the kept text was unchanged.
