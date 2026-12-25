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
A recording ends after 180 s. IF a part takes longer than 180 s, THEN the lane moves its last rows to a further part with its own `-Ready` text and says so in the skill.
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
