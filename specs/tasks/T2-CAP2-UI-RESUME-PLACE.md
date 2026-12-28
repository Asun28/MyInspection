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
The RED commit is `3d40da73`. The code, the flow and the skill are in `2c981c54`, the repair after the first R3 decision is in `bb2044b6`, and the corrections of the flow are in `fa5274ec`, `b96b4f7a` and `f9f35bfe`, and their text in the skill is in `8ab336d3`. The other commits change only this card file.
The size is 104 changed lines by `git diff --numstat`, the card file not counted: `SKILL.md` 6, `CapturePlace.kt` 9, `CaptureScreen.kt` 49, `AppHost.kt` 7, `CapturePlaceTest.kt` 11, `StoragePlacesTest.kt` 1, `ui-verify-main-screen.ps1` 21.

| Item | Proof | Result |
|---|---|---|
| A1 | `CapturePlaceTest`: `the place of a room starts at its first item on the screen, and takes the last item and the open note only of that room` | passed |
| A2 | `CapturePlaceTest`: `the focus goes to the last item when its name is on the screen, else to the first item that can take it` | passed |
| A3, A4 | the effect after `val name` in `CaptureScreen`, the two effects at the top of `CaptureRooms`, and `places` with its two uses in `AppHost.kt` | for the reviewer |
| A5 | Device check, parts 4 and 5 below | exit 0 each, every row Met |
| A6 | Device check, parts 1, 2 and 3 below | exit 0 each, every row Met |
| A7 | The RED run below | exit 1 |
| A8 | `StoragePlacesTest`: `each class that asks Android for a place to keep data has a line in the inventory` | passed |

GREEN with the code of `bb2044b6`, 2026-12-28T13:44Z: the tests of the DoD and the APK in one Gradle run, exit 0. Before the repair, with `2c981c54`, 12:30Z: the 69 tests of the DoD passed in one Gradle run that also built the APK. That earlier run itself ended with exit 1, because it also held the mutant of A8 below. `aidlc card attempt` runs the whole DoD on the committed candidate.
Selftest gates 1 and 7 on `8ab336d3`: `[SELFTEST-ONLY-PASS] gates=1,7`. `scripts/ui-verify-main-screen-checks.ps1` ran on `f9f35bfe`: `[UI-FLOW-CHECKS-PASS] 7 cases`.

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

### Repair of F1, R3 decision 1
F1: the page took a name as on the screen when the top of its card and the next 64 dp were there. So the focus skipped the last item when only the padding of its card was scrolled away.
The page now measures each name. A name counts when no part of its height is cut off. R3 and A4 ask for this. Difference from the card: this measured place replaces the estimate of 64 dp in the design notes, whose text stays as it was registered.
A flow of this lane that is not committed made `Walls & ceiling condition` the last item, scrolled 31 to 34 pixels of its card away and continued the inspection. It stops unless the stored text names that item as the last one and as the first one on the screen.

| APK | Run | Focus after Continue inspection | Exit |
|---|---|---|---|
| Before the repair, sha256 `2c41849162f0727a1f8d07879320fc3205326adcaa849e8ea124e4313e134a17` | `padding-old` | `Doors & door furniture condition` | 1, by the check of the flow |
| After the repair, the candidate APK | `padding-new` | `Walls & ceiling condition` | 0 |

Two more runs read the page of the candidate APK. In both the last item was `Doors & door furniture condition`:
- `place-new`, font scale 2.0, three scroll positions: the page came back at the same position each time. The focus was on this name, which had two lines and stood in full on the screen.
- `place-trace`: 63 pixels of its card were scrolled away, so its name was cut. The focus went to `Light fittings & switches`, the first name in full.

`place-new`, and `place-old` with the same flow on the old APK, ended with exit 1 at a check of that flow that was wrong: it expected the focus on another item than the last one. They prove nothing about F1.

### Device check (A5, A6)
Serial `emulator-5580`, headless, API 35, locale en-US. The candidate APK has the sha256 `de3e3d80773d42f30629d3447934e61b422b19aad87c96bf97762e1a669f82cc`, built from the code of `bb2044b6`. The later commits change no file of the APK.
I looked at each picture, and each one shows what its row says.
The counted runs, in this order: part 1 (`part1-5`), part 2 (`part2-5`), part 3 (`part3-11`), part 4 (`part4-11`), part 5 (`part5-11`), all with this APK. Part 4 ran directly after part 3, and part 5 directly after part 4. No tap was made by hand.
The five parts had also passed on the APK from before the repair (`part1-2`, `part2-2`, `part3-4`, `part4-4`, `part5-4`).
Six runs with this APK failed, each at a step that came before this card. After each one the parts ran again from part 3 on:
- `part5-5`, 2026-12-28T14:34:40Z to 14:38:18Z, exit 1, `the stored note is not the text from before the phrase`. The video shows why: the keyboard opened between the dump and the tap on Undo, so the tap typed a full stop on the key that then stood there, and Undo was never pressed. It ran after `part3-5` and `part4-5`, which ended with exit 0 and are not counted.
- `part3-6`, 2026-12-28T14:38:34Z to 14:48:21Z, exit 1, `no card of 1 Rimu Road 349014767 shows Draft inspection`: during the search in the property list the page of that property opened.
- `part5-7`, 2026-12-28T15:04:48Z to 15:09:23Z, exit 1, the same message as `part5-5`: the keyboard moved Undo, and the tap missed it before the 6 s of Undo ended. It ran after `part3-7` and `part4-7`, which ended with exit 0 and are not counted.
- `part3-8`, 2026-12-28T15:17:40Z to 15:27:13Z, exit 1, the same step as `part3-6`. The video shows the list at its top, and then the page of the first card. The quick swipes of the search started on the button Open property of that card, so one of them had counted as a tap.
- `part3-9`, 2026-12-28T15:28:35Z to 15:39:29Z, exit 1, `the device does not settle`: 40 taps on Wait, and the dialog of System UI came back.
- `part5-10`, 2026-12-28T15:56:19Z to 16:02:11Z, exit 1, the same message as `part5-5`, with the soft keyboard closed. The input bar still opened about 3 s after the message and moved Undo by 63 px, between the dump and the tap. It ran after `part3-10` and `part4-10`, which ended with exit 0 and are not counted.

Part 5 failed three times at Undo, so I measured the step (`undo-time`, exit 0). One dump took 3.6 to 4.7 s on a still page, and a dump and a tap ended 4.0 to 6.4 s after the phrase. Undo ends after 6 s, so a step with a dump before the tap passes only by chance.
The flow now has two corrections. In `b96b4f7a` the quick swipes start left of the buttons of the list. In `f9f35bfe` the Undo step has no dump before its last tap. Two passes check the message, the text and the focus and read the place of Undo, and each deletes the phrase again. The last pass adds the phrase, waits until the database holds it, and taps that place. Each earlier check stays, and the stored phrase is a new one. `f9f35bfe` replaces `fa5274ec`, which only kept the soft keyboard closed. In `undo-step4` (exit 0) the step passed twice, each time in a new process, and the tap ended 2.3 s after the phrase. Three trials of this step before it failed on faults of the trial: `undo-step` tapped Wear a second time, `undo-step2` deleted a note that was already reset, and `undo-step3` waited less than the 2 s after which the app stores a note.
Parts 1 and 2 ran before these corrections. The changed steps run only in parts 3 and 5. After the counted runs, one short run (`setting`) should only read whether the keyboard setting is back at 1. It ended with exit 1, `the device does not settle`, before the read. The step itself sets it back to 1 and ended without an error; the read at the end of `undo-time` gave 1.

Three runs with that earlier APK failed, none of them on the page of this card:
- `part1-1`, 2026-12-28T12:37:27Z to 12:37:33Z, exit 1: an adb server already ran. The lane had started it itself with a picture command, and stopped it by its pid.
- `part3-2`, 2026-12-28T12:55:06Z to 13:06:06Z, exit 1, `the device does not settle`: Android showed `System UI isn't responding` again after each of 39 taps on Wait.
- `part3-3`, 2026-12-28T13:06:31Z to 13:10:16Z, exit 1, `not typed: 1 Rimu Road 349020315`: the page Add property held only `3490215`, so key presses were lost. No property was saved.

Part 1, `part1-5`, 2026-12-28T14:10:11Z to 2026-12-28T14:15:17Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `97a407d671c47692cd1be92b0ea5b07c9cc7a78359d6521f9ee82b29f3fce51b` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `480acae3ceaa6024bf5b22912f9da000ac8e589a3e0b03ff44e1e88869433205` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `2b251c83126583065531da362b61f315ef81f1b63e9c973af751d201edc07c46` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `772b2f3a824a3cd2bb159fbc451735aeb54d931ae494b7b434866df04da77640` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `f13f7068a7c413f7b66964fc12899b1ab7c06193c270a2a47934bc100c1ecce2` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `0ff5c87cada7a9b6bc25d94b33667a83a4c74541658d942509eec2228f4070af` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `f13f7068a7c413f7b66964fc12899b1ab7c06193c270a2a47934bc100c1ecce2` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `5a3dc83677fc71e7467524abd18bd04c225aba5636df84fd01e188686400de9e` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `12d8012a62ff645122e755441d59dda0cb340880a2d6e277dc19817047155181` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `573726a3f88a250d18e7e56ae6a671a41f5853eded9c40ad6e59528fe6d39084` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `573726a3f88a250d18e7e56ae6a671a41f5853eded9c40ad6e59528fe6d39084` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `9e33a09d1b2d82f5a87ca77ae96ab302e2c573c92bc70204a272efb7cfdc4d08` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `9e33a09d1b2d82f5a87ca77ae96ab302e2c573c92bc70204a272efb7cfdc4d08` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `3ca9cd3ec8672cbec56120e85d1ff620a2aa739354b880823166d66718877856` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `08ad8871473c9eed3c04825b8ff41da3f2a0dc2c037be41a151bf0d380f25eb0` | Met |
| video | finished file that lasts to the step-3 tap (162.2 s) | 173.1 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `bbd7649bd12c31a24381e33b6c40f48cf15022ff1cc40d36f58e945d1ffa6ab7` | Met |

Part 2, `part2-5`, 2026-12-28T14:15:18Z to 2026-12-28T14:22:07Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `10b8ddbb1e7a111e8bc088a63e5ccdbb78a4a120aa62eb232ec01b3d9795eb6f` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `1a6f2325dd1364c6c18db0753ee17a805a77521804f090294ef6528a96d50826` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `d76afa9826cc898a0890c2a0a52038d75428fd014d66ac8e2adc2d03ede90230` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `0a773a20e393fc5aeabb39b1168c0abf75801c07e9aa87927b310826d2abbca6` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `aa6112fafcd9d79b067b772be47b1a834a9d41e764fd01364c0631af769cf6b7` | Met |
| large | seen:1 Rimu Road 349016201, seen:Cancel, seen:Save property | seen:1 Rimu Road 349016201=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `b91bf6055684f9173c5daa42484675b76ba851308fba78ab720d23b449417ea6` | Met |
| saved | once:1 Rimu Road 349016201, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349016201=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `23016562c4de47221cb1f57ab87b8e6efc7364fce1dead108f5f42f010a2de82` | Met |
| hub | above:Property|1 Rimu Road 349016201, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 349016201=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `6f2e00c67eae1540e6c7cbb0cc38ee3d7cfaa9a430645f4960a0c8d7c185dee1` | Met |
| list | seen:1 Rimu Road 349016201, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 349016201=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `fabe735a3426b26f4151a4fe344bde4f344c5805e9046abc193d53714d693cff` | Met |
| schedule-row | seen:1 Rimu Road 349016201, no:Not available in this version, no:Open property | seen:1 Rimu Road 349016201=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `d4acd633561b74f87d0a271a3265df9d80c61a040c6f6e7e051c8ea4235a6f27` | Met |
| opened | above:Property|1 Rimu Road 349016201, seen:Property, seen:1 Rimu Road 349016201, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 349016201=True, seen:Property=True, seen:1 Rimu Road 349016201=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `c5ab630d98527525a4186564cab1fd284e53adde43dffea5f3905183b1cabeda` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `f866f14369e240c0b8c8b5c6fb83938642a9722530dd6f5b9ebb0129208a91df` | Met |
| video | finished file that lasts to the returned tap (268.8 s) | 276.6 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `804caf2556cabde5067c453e2569aa27104fad76f7cb928e1053a4a9954f0c59` | Met |

Part 3, `part3-11`, 2026-12-28T16:56:39Z to 2026-12-28T17:05:26Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 349006508, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 29, 2026, above:December 29, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 349006508=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 29, 2026=True, above:December 29, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `8a24ec1f471164f7673a0533a654be25b467ecadcb3863fb192ec1d1e2e64333` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `6ccd5ce6a606c32b3ea350391386a9d7f629e0133e833cf407e0389913e850eb` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `1ad0e3c0438a25a64df5304dc8ad3ed5a34a2f6bb1b982d10c31220fadcc57d3` | Met |
| draft | above:Property|1 Rimu Road 349006508, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349006508=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `e45443ba5b98981aba94cf8c79ec6422dd2dc2724621173676be8d37fbce660b` | Met |
| list | seen:1 Rimu Road 349006508, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 349006508=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `fc3ef1f235d9d3912d9bad91acffd829743d1a57b8d5c9cd48bc2f92458eadff` | Met |
| video | finished file that lasts to the list tap (263.7 s) | 382.3 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `020a604740187586e7e4df19e7fbc7c57d3dad61e6e8af357b47c3d43a34191e` | Met |

Part 4, `part4-11`, 2026-12-28T17:05:26Z to 2026-12-28T17:10:45Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings · 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings · 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `7625072ea0a252024b2205e1998b089dbfa56261226a0648ceb54c7963ecd32f` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `289c89b8dff13c2767490cf021a1ee6bf7318bf3bce6c5c8a3ce074d28ac2f37` | Met |
| ok | seen:91 ratings · 8 photos missing, seen:Lounge 1/10 | seen:91 ratings · 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `426374385430a315aae2cab0b3320e3cd53ad82c7b5de52818b190305b94ad69` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `c1d36711d849e027a700f57744350acdb8604fa7173d972704b69724568acdcf` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `c87f67c505bfbe6b207a24872f0689b45d0da7ae066cf5a673abc989d44be7ac` | Met |
| fair | seen:91 ratings · 9 photos · 1 note missing, seen:Lounge 0/10, seen:Fair · Photo needed · Note needed, seen:Saved on this device, no:Poor | seen:91 ratings · 9 photos · 1 note missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed · Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `bb304a74580d5f8c71d5e8a951cc65415a57845c171f48c17c434fa17cbf29e1` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `e22025a8b6d5426d064e9c6161824dc611df124d5e5c3310291551d38ab00a98` | Met |
| kept | seen:91 ratings · 9 photos missing, seen:Lounge 0/10, seen:Fair · Photo needed, no:Fair · Photo needed · Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings · 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed=True, no:Fair · Photo needed · Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `fdcfe32a17fb38e1d39ad94b1d3eb302529f08a51617e52e60db3f4c72dce238` | Met |
| left | above:Property|1 Rimu Road 349006508, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349006508=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `b54e3d5bdb51b60135883ed843e0fba2748cfa48fe6edf686e6ef94fb9155721` | Met |
| video | finished file that lasts to the left tap (166.6 s) | 172.7 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `f24f4309a1098f999600e468bc0238d0d013fcf3a94f21e8ebb816b2a19a0f53` | Met |

Part 5, `part5-11`, 2026-12-28T17:10:46Z to 2026-12-28T17:16:55Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `a2491a7363c978d5546ba55b83fbd188782813dd4b340e508ab5d63025743221` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `f1c68413b7df38b963e67558eb11004e714247632512b137deeb927adc1ba1df` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `44f6adfc3a31dfba466a7729043f64831955dd60612566d683e4a22c524f82b0` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair · , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair · =True, seen:Note=True | place.png sha256 `2fad492c3da7c047a9fa93554e2b4f4a19927591b8ee253dc2eaaa3be5b1fb33` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair · , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair · =True, seen:Note=True | restored.png sha256 `23f09116ad73ee97c7bdbb46868c4fb433464c9d0fe1517c2e243a8d98123292` | Met |
| end | above:Property|1 Rimu Road 349006508, seen:Continue inspection | above:Property|1 Rimu Road 349006508=True, seen:Continue inspection=True | end.png sha256 `7286a0454edcda3493923b394ed25976b5625f3ed7c1d4d01be3e88296b12082` | Met |
| video | finished file that lasts to the end tap (199.2 s) | 209.9 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `7238db7a1ceb51b1f70abf648d9728d644af1613eefa49b523f48c9830734c5b` | Met |

### Extra run, not part of the acceptance
`probe-1`, 2026-12-28, a flow of this lane that is not committed, ran after `part5-4` with the APK from before the repair of F1: driver exit 0, last line `job: 0 left`.
- The stored text of the inspection was `01a2bcce-527f-7404-bed6-3f9d54b953bf||71|KIT-DOOR-01|KIT-DOOR-01`: the id of the room, no first item because the heading was first, 71 pixels, the last item and the open note.
- The night mode was switched on, which creates the activity again. Each text stood at the same position, and `Doors & door furniture condition` had the focus again.
- With the sheet of `Walls & ceiling condition` open, the night mode was switched off. The sheet stayed open, and its title had the focus.
- After that sheet closed, no node with a text had the focus. The run used taps only, and Android gives a choice no focus in touch mode. Part 4 proves the return of the focus with keys.
- Continue inspection and then system Back at once led back to the page of the property, and the kept text was unchanged.
