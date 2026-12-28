---
id: T2-CAP2-UI-NOTE
title: A rated item shows its note and a text field for it, the page stores typed text before it goes on, and tells whether all is saved
status: todo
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

## Attempt evidence
The RED commit is `17721024`. The app code, the flow and the skill text are in `079d8403`. `b2ef2816` adds one test assertion. Later commits change only this card file.
The size is 95 changed lines by `git diff --numstat`, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `CaptureStateTest`: `a failed save names its status or the note, its item and its room` | passed |
| A2, A3, A4, A5, A6, A7, A11 | The diff of `CaptureScreen.kt` | for the reviewer |
| A8 | Device check, part 4 below, directly after part 3 with the same APK | exit 0, every row Met |
| A9 | Device check, parts 1, 2 and 3 below | exit 0 each, every row Met |
| A10 | The RED run below | exit 1 |
| A12 | `CapturePageTest`: `a failed note is stored by a second try, and the text can also be edited again`; the focus and the live region in the diff | passed; for the reviewer |

GREEN on `079d8403`, 2026-12-28T03:32Z: the 43 tests of the DoD and the APK in one Gradle run, exit 0. `aidlc card attempt` runs the whole DoD on the committed candidate.
`scripts/selftest.ps1 -Only 1,7` on `079d8403`, ended 2026-12-28T03:37Z: exit 0, `[SELFTEST-ONLY-PASS] gates=1,7`.

### RED (A10)
The `dod_command` ran on `17721024`, 2026-12-28T03:27Z to 03:30Z: exit 1, 43 tests, 2 failures. That commit holds the changed tests, the new argument at the one caller of `failure`, and two stubs: `failure` ignores the argument, and `isStepAsked` is true for each request.
- A1, `a failed save names its status or the note, its item and its room`: `java.lang.AssertionError: expected [Couldn’t save the note for Item 1 in B. Keep recorded note closes the editor and discards any changes not already recorded.] but found [Couldn’t save Fair for Item 1 in B.]`.
- A12, `a failed note is stored by a second try, and the text can also be edited again`: `java.lang.AssertionError: expected [[false, true]] but found [[true, true]]`.

### Mutants and guard sweep (R4)
Copies in one Gradle run on `079d8403`, the last one in a run on `b2ef2816`. The unchanged copies passed in both runs: 8 tests of `CaptureStateTest`, 23 of `CapturePageTest`.

| Mutant | Failing test |
|---|---|
| The failure of a note names the status (A1) | `a failed save names its status or the note, its item and its room` |
| The failure of a status names the note (A1) | the same test |
| The failure of a note does not say what Keep recorded note does (A1) | the same test |
| `isStepAsked` counts `KeepNote` (A12) | `a failed note is stored by a second try, and the text can also be edited again` |
| `isStepAsked` is never true (A12) | the same test |
| `isStepAsked` is true without a request (A12) | the same test |

Guards in the composables, which no JVM test runs (the DoD drives no composable):
- Part 4 shows these: the field in place of the button while the note is open, no button for an item without a status, `Add note` or `Edit note` by the stored text, no `Saved on this device` with typed text, and the focus on the used choice after a save.
- Only the diff shows these: the check of the place in `type`, `canLeave` before a choice is remembered, the 300 ms before `Saving…`, the focus rule after a failed save, `Keep editing` only with a draft, and the three conditions before the list scrolls to an item.

### Device check (A8, A9)
Serial `emulator-5580`, headless, API 35, locale en-US. The candidate APK has the sha256 `d2d0888c6216318644a5257bb73a20b1bd0afef05e51344d2bac32435610b154`, built from `079d8403`. The later commits change no file of the APK. I looked at each picture, and each one shows what its row says.
Part 4 ran directly after part 3. Its last tap came at 125.2 s of the recording, so the flow needs no further part.
The pictures of part 4 show the field and the button below the choices, and the field above the keyboard. The controls above and below the save line stand at the same height with and without `Saved on this device`. The recording shows the same during the save of `Fair`, while the line is empty. `Kitchen-dining` stands in the middle of the strip.
Three earlier driver runs failed while the processor was at full load from other work, and no row of them counts. Part 3, first run: the system of the emulator ended before the app started. Part 4, first run: the emulator showed only `System UI isn't responding`, so the flow did not start. Part 3, second run: the recording reached its limit of 180 s on the page of the inspection, and later the flow did not find the draft in the property list, so it stopped with an error. The flow did not change after that. For the runs below, the machine-wide quiet file kept other builds from starting.
Not seen on a device: a failed save, `Saving…`, a rotation during a save, another app in front, and what a screen reader says.

Part 1, `part1-1`, 2026-12-28T04:10:27Z to 2026-12-28T04:14:10Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `8e816a80f075b8efe3fb759a6d16571282dfe2f60b0e8a19ed3d7ef5170a645f` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `8e19730ad8151cd84ecad0c0f302eb2bc9862c6639691b486478c74043747f3e` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `9c87649745fef460c4b8ff19a7b18735d5309ed91c427e92cbd73990ac34302a` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `6cf4564714d429e83c1a959b58f64da39b67679da485586faf6994ca98d6fea8` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `9c87649745fef460c4b8ff19a7b18735d5309ed91c427e92cbd73990ac34302a` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `a8edb331ca0e7a706902a294cf4d0302d320e655aadd9db1b5627060ff48930f` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `ca6b41ad81db1de415996612727980272f201571c69a70068fa1fff62b6670ed` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `a69087d68cec6f9f4e72353189312bfb69582fb1535e777b57d024b0ebc8b200` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `7e6fae5b611f2398a32a949f4a5cfd6b259529a095b3883ecf4454475ab954a9` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `a69087d68cec6f9f4e72353189312bfb69582fb1535e777b57d024b0ebc8b200` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `a69087d68cec6f9f4e72353189312bfb69582fb1535e777b57d024b0ebc8b200` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `4821fd877ec064597696d0896ae21d489a643eade707b03dcfff97faebb708d7` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `4821fd877ec064597696d0896ae21d489a643eade707b03dcfff97faebb708d7` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `3834505bc0d80716e3d73e92af02a1fa6013cbd702340b381a577ecd1360bf33` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `9529fccc56982fb631cc34f727e3b77454a2dbc6844c5d51528362427c072fd4` | Met |
| video | finished file that lasts to the step-3 tap (134.1 s) | 142.4 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `2d60cd4378be021f73761fdbed98bbb5245cad1eca010a76dc395ca3be50883c` | Met |

Part 2, `part2-1`, 2026-12-28T04:14:10Z to 2026-12-28T04:18:18Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `988f9eb76187dae21d9f59728e290d88d9f8977d493d4bb26999f6d7ec612adf` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `43b8b6dcc5a206f4650ca24ce488856a080d21065ab306397016a1c64e8e5bb9` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `2e703863de1d4df023a9f83fa274633ef12ce57b0dff9b1b17181fd5ac796e61` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `96fced910f826af4cbc873f17f22a8f5ec83abd6fe628124ce7c39c0fbc87258` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `fbae72b804205caf230298eef542d36c0aacd039955b2e98b090d72b552afda8` | Met |
| large | seen:1 Rimu Road 349052303, seen:Cancel, seen:Save property | seen:1 Rimu Road 349052303=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `2ecdee9886eb25b0bc7d7294aa751e34edc99b101ac0dced09ea049820d9054a` | Met |
| saved | once:1 Rimu Road 349052303, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349052303=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `5bdc8b739ad0e30330e1af01fa52eb6ba6d55d06c9ea80c354cc11b2934f803f` | Met |
| hub | above:Property|1 Rimu Road 349052303, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 349052303=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `92be42359109ef6d9dfa7b9504a18bbf1cb334c5599991dac315f8f17dc3bdd4` | Met |
| list | seen:1 Rimu Road 349052303, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 349052303=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `5bdc8b739ad0e30330e1af01fa52eb6ba6d55d06c9ea80c354cc11b2934f803f` | Met |
| schedule-row | seen:1 Rimu Road 349052303, no:Not available in this version, no:Open property | seen:1 Rimu Road 349052303=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `a461d229c3f74663667510f6ff08915bb4c0456195f69806fbc0b4e2d5e53e37` | Met |
| opened | above:Property|1 Rimu Road 349052303, seen:Property, seen:1 Rimu Road 349052303, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 349052303=True, seen:Property=True, seen:1 Rimu Road 349052303=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `41d6470378f25f7165e33d156ade8dd1fb1b580546540abd5d48deae114f3667` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `54f5bf063b48a4f1e06e06f17b09a18742b39fc3192dce13ac526f266927e79b` | Met |
| video | finished file that lasts to the returned tap (147.3 s) | 151.3 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `0985f02d8f9785052a27ee05f352609ce50dcfc7d6bfff643e6a07cc55b1a7a6` | Met |

Part 3, `part3-3`, 2026-12-28T03:59:47Z to 2026-12-28T04:04:05Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 349053181, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 28, 2026, above:December 28, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 349053181=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 28, 2026=True, above:December 28, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `cff757e7024de5a73d8e9680af09935a359c7dac5a01220d01b9b85398ef85ad` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `8062961b03fa1fcbb89a8cc7c5cf71bed5e12053f1c7237b81e33ae24fccc0e5` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `9e81365fdc153e948ccb9f6ff67e495e79a641b31c7d227ba6daab361aac3c1e` | Met |
| draft | above:Property|1 Rimu Road 349053181, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349053181=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `a051a9d494c2c1da56b94c30a1f72a0a4d935df99a98cdb46d636f1671415dd0` | Met |
| list | seen:1 Rimu Road 349053181, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 349053181=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `7805ed25371101f20c000b503e36353ac99ee7e546bb3119388fafd3969677ea` | Met |
| video | finished file that lasts to the list tap (148.5 s) | 177.2 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `fbe887cd20815a6b40aedd9a131a53df65908f5843523257b13366c51c1eddf3` | Met |

Part 4, `part4-3`, 2026-12-28T04:04:06Z to 2026-12-28T04:07:36Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings · 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings · 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `a2a0191a945614740e24d392d4c86d6a33b03bfee3a1c9627e655565507331e1` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `7c0f3b8fe9c1345d6dba205ceff194a8ed72fb8f08fc2686f654abe2f877dd03` | Met |
| ok | seen:91 ratings · 8 photos missing, seen:Lounge 1/10 | seen:91 ratings · 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `e7cb3ea866acf479a5be9c80fc4b8eb4aef047265bfa5b48a6ae7329b64c56a1` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `3999140231653055fd087403de7e89bc5502517b4603a5b7274225a0d0387630` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `e7cb3ea866acf479a5be9c80fc4b8eb4aef047265bfa5b48a6ae7329b64c56a1` | Met |
| fair | seen:91 ratings · 9 photos · 1 note missing, seen:Lounge 0/10, seen:Fair · Photo needed · Note needed, seen:Saved on this device, no:Poor | seen:91 ratings · 9 photos · 1 note missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed · Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `92955c49b7c99b1f0273940e6695b07106b614c33c71b9af98d3aa014e4cbbc3` | Met |
| typed | seen:Crack near the door, no:Saved on this device | seen:Crack near the door=True, no:Saved on this device=True | typed.png sha256 `714a04f3b2f2679016bdca8d93da944c9940f5850fcfbc02e9b37be2b7bac424` | Met |
| kept | seen:91 ratings · 9 photos missing, seen:Lounge 0/10, seen:Fair · Photo needed, no:Fair · Photo needed · Note needed, seen:Crack near the door, seen:Edit note | seen:91 ratings · 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed=True, no:Fair · Photo needed · Note needed=True, seen:Crack near the door=True, seen:Edit note=True | kept.png sha256 `0cffefdd29b345f8671b1ccfaeb98709277df83de3cbf5b049841bcffe628bb3` | Met |
| left | above:Property|1 Rimu Road 349053181, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349053181=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `41e1888f501b2810c2ddbe789ac5fbd1bcdbe31ac3762562c8300787e37291e2` | Met |
| video | finished file that lasts to the left tap (125.2 s) | 129.8 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `f4f5e123006f74c6ba788491ce7100dda9d3b87f5fd03f34285d8d11fee6c3c3` | Met |
