---
id: T2-CAP2-UI-RESUME-PLACE
title: A continued inspection opens at the room, the position, the item and the open note where the user left it, also in a new process
status: todo
depends_on: [T2-CAP2-UI-PHRASES, T2-CAP2-UI-PLACE-RULES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePlace.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePlaceTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-RESUME-PLACE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'getSharedPreferences' on the prototype of T2-CAP2-UI-PHRASES (2026-12-24), android/app/src/main: ReminderReceiptStore.kt, CaptureDefaultsStore.kt and PhotoQualitySettings.kt, each with its own file. git grep -n 'CapturePlace' there: CapturePlace.kt only."
requirements:
  - R1. WHILE the page of an inspection is open, the app shall keep its place 100 ms after each change, and at once when a room or the page closes.
  - R2. WHEN the user continues the inspection, the page shall open at the kept room, scroll position and open note, also after the process ended.
  - R3. WHEN the page has opened at a kept place, the focus shall go to the item that the user touched last, if its name is on the screen. Otherwise it shall go to the first item whose name is, and without one to the first item on the screen. An open sheet of statuses and a choice that waits for its focus shall keep it.
  - R4. The last item and the open note shall count only in their own room.
  - R5. The app shall keep the place on the device, by the id of the inspection, and store no status, note, address or name with it.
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
  - "A3 [R1][R2][R5] The page shows no room before it has read the place on Dispatchers.IO and has a draft, so a failed first read does not lose the open note. It opens the note in the same frame as the room, so the scroll position fits. It keeps the place under the id of the inspection, in a preferences file of its own. It keeps the place at once when the list leaves the page. The text holds stable ids, a scroll offset and no typed text, status, address or name (reviewer-verified against the diff)."
  - "A4 [R3] A choice, a typed note, a phrase and the button of a note each set the last item. The focus goes to the name of the item, once for each time that the rooms appear. It does not go there while a failed save waits, the sheet of statuses is open, or the used choice takes the focus back. Each room and each list of items has its own focus targets, so a change of either cannot leave a request behind (reviewer-verified against the diff)."
  - "A5 [R1][R2][R3] Attempt evidence holds part 4 and part 5 of section Device check on the candidate APK, run one after the other directly after part 3 with the same APK: exit 0, every row Met. In row kept of part 4 the note is open again after Continue inspection. In part 5, with the rows place and restored, the flow rates the second item of the second room, scrolls and stops the app. After the new start each text of the page stands at the same position, the note is open, and the second item has the focus, or the flow stops with an error (reviewer-verified against the diff)."
  - "A6 Attempt evidence holds the parts 1, 2 and 3 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test and stubs: place takes the last item and the open note of any room, and focus gives the last item. A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*"
dod_exit: 0
dod_assert: CapturePlaceTest passes - the place of a room and the item that takes the focus. The other tests pass unchanged. The DoD drives no composable; A3 to A6 cover the page.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the place starts one item too late (A1); the last item of another room counts (A1); the open note of another room counts (A1); the focus goes to an item whose name is hidden (A2); the last item gets no focus (A2); no focus without a name on the screen (A2)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-RESUME-PLACE

## Deliverable
The return to the exact item (issue #706, last part of screen fix 3 before the photos).
Changed: `CaptureScreen.kt`, `CapturePlace.kt` with two rules, `AppHost` and the parts 4 and 5 of the flow.

## Why
`context/DESIGN.md`, `inspection-capture-scaffold`: restore returns to the exact item.
The plan asks for the return by `inspectionId`, `roomInstanceId` and `stableId`, with the open state and the scroll position.

## Design notes
- The place is state of the page and no evidence. So it stays out of the database, its backup and its hash.
- The app allows no system backup (`allowBackup="false"`), so the file stays on the device.
- A name counts as on the screen when the top of its item and the next 64 dp are there. That is the padding and two lines. Without such an item, for example in landscape, the focus moves the list to the first name.
- `getString` throws for a preference of another type. Such a preference counts as absent, so the page opens as without a kept place.
- The effects that keep the place and set the focus have the ids of the room and the item as their keys, and no index and no `Unit`. After each wait they look again whether another part of the page has asked for the focus.
- Rotation uses the same way, so the page needs no second rule for it.
- The rows for the new process stand at the end of part 5 of the flow. Part 4 has no room for them before the 180 s of a recording.
- A restored page can start below the heading of its room. So the flow reads the current room from the selected segment of the strip.
- The prototype stands on the lane candidates and the prototypes of the registered property cards. IF a merged card names a type or a member differently, THEN this card takes the merged name.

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
- T2-CAP2-UI-PHRASES merges before; both change `CaptureScreen.kt` and `AppHost.kt`. T2-CAP2-UI-PLACE-RULES merges before and gives the place.
- The photo cards follow on the same page.
- This card changes the page, the flow and the skill. No other card that changes `CaptureScreen.kt`, `AppHost.kt` or one of these two files runs at the same time, T2-CAP2-UI-SETTINGS and T4-SCHEDULE-PAGE included.

## Size estimate
A prototype changes 105 lines: `SKILL.md` 7, `CapturePlace.kt` 9, `CaptureScreen.kt` 57, `AppHost.kt` 8, `CapturePlaceTest.kt` 11, `ui-verify-main-screen.ps1` 13. It uses star imports where a file takes several names of a package, as `PropertiesScreen.kt` does.
Checked by the drafter, 2026-12-24: the page passes a type check with the Kotlin compiler and the Compose plugin. Five test classes of the inspection package pass on this version (CapturePageTest, CaptureStateTest, CapturePlaceTest, InspectionReviewTest, InspectionFinishTest). An earlier version of the stack of the prototypes also passed the inspection, property, navigation and composition tests in one Gradle run. After that run the failure text of a note, the place of the full stop before a phrase, a comment, some tests and two comparisons in the flow changed. The version with these changes has no Gradle run. In a run with TestNG and without Gradle each mutant of the hygiene line fails a test that it names, and the copy with the stubs of the RED fails the tests of each item that the RED names. Not run: the changed flow, the RED run and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection and navigation packages passes.
