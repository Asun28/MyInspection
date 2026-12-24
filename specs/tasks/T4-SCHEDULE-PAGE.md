---
id: T4-SCHEDULE-PAGE
title: The Schedule tab lists the next inspection of each property, and a row opens the page of its property
status: todo
depends_on: [T4-SCHEDULE-READ, T2-CAP2-UI-PROPERTY-HUB]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/SchedulePage.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/test/kotlin/nz/myinspection/app/navigation/AppNavigationTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T4-SCHEDULE-PAGE.md
plan_ref: plans/schedule-notice-ui-verification.md
sweep: "git grep on 059d8eae under android/app/src (2026-12-24): only the debug host calls ScheduleScreen, and nothing in the main sources builds a SchedulePresenter. AppNavigation.kt declares SCHEDULE_ROOT, and AppHost.kt alone draws it. The text Not available in this version stands in AppHost.kt and in the flow, in the row schedule and, until T2-CAP2-UI-SETTINGS merges, in the row settings."
requirements:
  - R1. WHEN Schedule opens, its page shall run readSchedule off the main thread and show the result through ScheduleScreen, with the dates in the zone Pacific/Auckland.
  - R2. WHILE the first read runs, AppHost shall show the title and the navigation bar, and the page shall draw nothing between them.
  - R3. IF the read fails, THEN the page shall show Couldn’t read the schedule on this device and one button Try again, which reads again and stays disabled until that read ends.
  - R4. WHEN the user taps a row, AppHost shall select Properties with the page of that property as the one page over the property list.
  - R5. WHEN the user taps Add a property, AppHost shall select Properties with the page Add property as the one page over the property list.
  - R6. WHEN Schedule opens a page in Properties, the stack of Schedule shall stay as it is.
forbid:
  - A change to ScheduleScreen.kt, ScheduleModels.kt, ScheduleRead.kt, a frozen path or context/DESIGN.md, or a new dependency
  - A request for the notification permission, a reminder, or a call of ReminderScheduler or SchedulePresenter
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The step from the page of the property to its draft or to New inspection, which completes the route of DESIGN.md: a card after T2-CAP2-UI-SETUP and T2-CAP2-UI-CAPTURE-ROOMS. For an Annual row it also needs the template of T6-TEMPLATES-REST"
  - "Reminders and the tap on a notification: section Requirements for the card that connects the reminders, in the plan"
  - "The filter control, the count badge on the tab and the badge of a row: T4-SCHEDULE-UI-SYMBOL-CHROME and later cards"
  - "The button role of a row: T4-SCHEDULE-RETRYABLE-RETRY"
  - "A new read when the app comes back to the foreground with Schedule on top"
acceptance:
  - "A1 [R4][R5][R6] AppNavigationTest - with a page open in Properties and one in Schedule, openInProperties selects Properties with the new page on top and the list below it. Schedule still has its page, and a second call changes nothing (dod)."
  - "A2 [R1][R2][R3] The page runs the read on Dispatchers.IO when it opens and again on Try again. It draws nothing before the first result. A failure shows the text and the one button of R3, which is enabled only when the result of the latest read is there. A loaded result goes through ScheduleReducer into ScheduleScreen, with Pacific/Auckland as its zone (reviewer-verified against the diff)."
  - "A3 [R4][R5] AppHost passes the property id of the row to openInProperties with PROPERTY_HUB, and Add a property calls it with PROPERTY_CREATE (reviewer-verified against the diff)."
  - "A4 [R1][R4] Attempt evidence holds part 2 of section Device check on the candidate APK: exit 0, with the rows schedule-row, opened and returned Met. The flow stops with an error unless one visible row holds the address that this run typed and Routine. Back from the page of the property shows the property list (reviewer-verified against the diff)."
  - "A5 [R1] Attempt evidence holds part 1 of section Device check: exit 0, every row Met. The flow stops with an error unless Schedule shows its exact count phrase, or its empty text with Add a property. The row schedule holds neither the old text nor the failure text (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and an openInProperties with its final signature that returns the navigation unchanged. A1 fails on its assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.navigation.*" --tests "nz.myinspection.app.feature.schedule.ScheduleReadTest" --tests "nz.myinspection.app.feature.schedule.ScheduleUiTest"
dod_exit: 0
dod_assert: AppNavigationTest passes - a page that Schedule opens in Properties stands alone over the property list, and Schedule keeps its own stack. The other navigation tests, ScheduleReadTest and ScheduleUiTest pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - openInProperties keeps the pages that were open in Properties (A1); it does not select Properties (A1); it clears the stack of Schedule (A1)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card.
---

# T4-SCHEDULE-PAGE

## Deliverable
The content of the Schedule tab (issue #656, first wish for Schedule).
New: `SchedulePage.kt` and `AppNavigation.openInProperties`. Changed: one branch of `AppHost`, the flow and its skill.
Replaced: the text `Not available in this version` on Schedule.

## Why
The tab shows a placeholder, and the merged `ScheduleScreen` opens only in the debug host.
T2-CAPTURE-UI was to connect it. The cards of issue #706 replace that card for the capture pages, and none of them holds Schedule.

## Rules of context/DESIGN.md
| Rule | This card |
|---|---|
| Route table, `Schedule due-property card`: select Properties and replace its stack with the list and the page of the property | R4 is the first part of that route. The step to the draft or to the setup is a later card, and no release shows this page before it (section Order) |
| First run: ask for the notification permission only at an action in Schedule | The page has no such action, so it asks for nothing |

## Design notes
- The page uses `ScheduleReducer` for the state of `ScheduleScreen` and no `SchedulePresenter`. The presenter holds the reminder ports, and no control asks for a reminder yet. The card for the reminders brings it.
- So the permission stays `UNKNOWN`, no banner can show, and the callbacks for Retry and for the settings do nothing.
- A row without a due date shows the address and the type. The words for a first inspection are the badge that T4-SCHEDULE-UI-SYMBOL-CHROME draws.
- The navigation bar is hidden on each task page. So only the list or the page of a property can be open in Properties when the user taps a row, and no unsaved answer is lost.
- `openInProperties` ends in `push`, which refuses a root page. A second tap gives the same stack, so the page needs no guard against it.
- The failure text stays while `Try again` reads. The button is off until the result of that read is there, as the state `LOADING` of `context/DESIGN.md` asks. The property list has no such guard yet.
- SaveableStateProvider keeps the scroll position while another page or tab is open. The list is read again each time the page opens, so a new property appears.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Part 1: run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`.
4. Part 2: run the same command with `-Ready 'Add property'` and another new output directory.
5. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

- Part 1, before the row `schedule`: the flow waits for the whole phrase `1 inspection listed` or `<n> inspections listed`, or for `No inspections are scheduled yet` with `Add a property`. It stops with an error when neither comes. The emulator keeps its data, so both are right. The row then shows that the old text and the failure text are gone.
- Part 2, after the row `list`: tap `Schedule`, wait as in part 1, and then scroll to the address of this run. `schedule-row`: one visible row holds this address and `Routine`. Tap the address. `opened`: the title `Property` stands above the address, and the bar is there. System Back. `returned`: the property list shows its two buttons, and neither a row of Schedule nor the page of the property. This is the last tap of part 2, so its `Mark` stands before it.

The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.

The drafter ran no emulator, so the changed rows are untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
A recording ends after 180 s. IF part 2 takes longer, THEN the lane moves the rows `schedule-row`, `opened` and `returned` to a further part and says so in the skill. Each part has its own `-Ready` text that the start screen shows and a `Mark` before its last tap. The new part first adds a property of its own, because a new process does not know the address of the earlier part.

## Order
- It comes after T2-CAP2-UI-PROPERTY-CREATE and T2-CAP2-UI-PROPERTY-HUB, which change the same files.
- T2-CAP2-UI-SETTINGS, T2-CAP2-UI-SETUP and T2-CAP2-UI-CAPTURE-ROOMS change `AppHost.kt`, `AppNavigation.kt`, the flow and the skill. T2-CAP2-UI-PROPERTY-DRAFT-FIRST changes `AppHost.kt`. This card runs beside none of these four, in either order.
- It shares no file with T4-SCHEDULE-RETRYABLE-RETRY or T4-SCHEDULE-NO-RETRY-BANNER. But from this card on the skill verify-main-screen covers `ScheduleScreen.kt`, which both change, as T4-SCHEDULE-UI-SYMBOL-CHROME does. Each card that changes `ScheduleScreen.kt` after this one runs both parts on its candidate and sets the Sync commit of verify-main-screen in its closing commit.
- T2-CAPTURE-UI and T7-SMOKE-POLISH list folders that hold these files. This card runs beside neither.
- No release shows this page before two things have merged: Review with `Finish inspection` (`plans/capture-2.md`), because no property can have a due date before it, and the card for the rest of the route.

## Size estimate
A prototype changes 77 lines: `SchedulePage.kt` 43, `AppHost.kt` 5, `AppNavigation.kt` 4, `AppNavigationTest.kt` 10, `ui-verify-main-screen.ps1` 11, `SKILL.md` 4.
The budget is the owner limit of 2026-12-22: 120 lines by `git diff --numstat`, the card file not counted.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
2026-12-24, on 1b6bc52e with the prototypes of T2-CAP2-UI-SETTINGS, T4-SCHEDULE-READ and T4-SCHEDULE-RETRYABLE-RETRY, and with empty pages in the place of PROPERTY_CREATE and PROPERTY_HUB: `:app` compiles, and the navigation tests and ScheduleReadTest pass, the new test included. Each of the three mutants of `hygiene` fails the new test, and so does the unchanged navigation of A6. The three new functions of the flow give the right answer on made-up dumps, with the lookup functions of the driver. No emulator run and no RED run.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test class passes.

## Attempt evidence
The RED commit is `1e9e56c9`. The app code and the skill are in `fce6cc66`. The repair of R3 decision 1 is `4f1ae92a`, which changes only the flow. Later commits change only this card file.
The size is 85 changed lines by `git diff --numstat`, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `a page that Schedule opens in Properties is alone over the list, and Schedule keeps its own stack` | passed |
| A2 | The diff of `SchedulePage.kt` and `AppHost.kt`; the run with slow and failed reads below | for the reviewer |
| A3 | The diff of `AppHost.kt`; the row `opened` below | for the reviewer |
| A4 | Device check, part 2 | exit 0, every row Met |
| A5 | Device check, part 1 | exit 0, every row Met |
| A6 | The RED run below | exit 1 |

GREEN with the files of `fce6cc66`, 2026-12-24T01:37Z, the tests of the DoD and the APK in one Gradle run: exit 0, 95 tests, 0 failures. `aidlc card attempt` ran the DoD again on the committed candidate.
On `4f1ae92a`, `scripts/selftest.ps1 -Only 1,7` ended with exit 0: `[SELFTEST-ONLY-PASS] gates=1,7`.
A search of the test folders found no test outside `allow_paths` that reads `AppHost.kt` or the old text of Schedule.

### RED (A6)
At `1e9e56c9`, 2026-12-24T01:33Z, the DoD: exit 1, 95 tests, 1 failure. A1 failed on its assertion: `expected [PROPERTIES] but found [SCHEDULE]`.

### Mutants and guard sweep (R4)
One Gradle run on `fce6cc66`. The unchanged copy passed its 8 tests, and each mutant failed 1 of 8, the test of A1:

| Mutant of `openInProperties` | Failed assertion |
|---|---|
| keeps the pages that were open in Properties | the page below is `SKELETON`, not `PROPERTIES_ROOT` |
| does not select Properties | `expected [PROPERTIES] but found [SCHEDULE]` |
| clears the stack of Schedule | the top of Schedule is `SCHEDULE_ROOT`, not `SKELETON` |

The page adds one guard, `enabled = result?.index == attempt`. No JVM test runs Compose here, so the run with slow reads below is its proof.
The flow adds `Seen`, `Counted`, `WaitSchedule` and `OwnRow`. A script of the lane ran them on 56 made-up dumps, with the lookup functions of the driver, and all 56 answers were right.
Then it loosened 23 parts of them, one at a time. In 21 cases an answer was wrong. Without the check for a missing row or for a missing type, the script stops with an error, so the flow cannot pass either.

### Repair of R3 decision 1
Both findings were right. `Counted` took a count that was hidden, and `OwnRow` took a type or a row outside the window. On the 56 dumps, the flow of `fce6cc66` gave 20 wrong answers.
Now the count, the row, its address and its type must each pass `Seen`, which holds the rules of the driver check `seen` for one node. The row `opened` also checks that the title and the address are seen.
Both parts of the device check ran again with the repaired flow. The rows below are those of the new runs. The first runs, 01:38Z and 01:44Z, also ended with exit 0.

### Device check (A4, A5)
Serial `emulator-5580`, headless, API 35. The candidate APK has the sha256 `598dee0d20f9b1c879ba27a867433ddc702fc4da6318f616f62a1a34a23460e2`. It was built from the files of `fce6cc66`, and the repair changes no app code.

Part 1, 2026-12-24T02:10Z, driver exit code 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `d8f371678c247f8399aa155f6e9ec2e2843832de221067ffd2dc1d77acf5e1c6` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `6bef5b6c37200a61f492b2b00ef5fa02eb39eb756602998bb71d0c13927a3bf8` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `73fea15fe79a8f0de8ee853fc7482c8857288afcc3ba9edba72b902f5fcc2f6d` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `ffc0514fed42f224c7a77c4ce747cf6fa90ecc87e0e1c7148d7e08eeedc0af3b` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `f13f7068a7c413f7b66964fc12899b1ab7c06193c270a2a47934bc100c1ecce2` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `0ff5c87cada7a9b6bc25d94b33667a83a4c74541658d942509eec2228f4070af` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `f13f7068a7c413f7b66964fc12899b1ab7c06193c270a2a47934bc100c1ecce2` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `573726a3f88a250d18e7e56ae6a671a41f5853eded9c40ad6e59528fe6d39084` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `8d1cf41abb2fee5125edeb69a4d3fa65eacf8a4d78d165650667f492dfc20647` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `573726a3f88a250d18e7e56ae6a671a41f5853eded9c40ad6e59528fe6d39084` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `573726a3f88a250d18e7e56ae6a671a41f5853eded9c40ad6e59528fe6d39084` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `69fa19002359291b0899c7e5de78fe7df601279f43f3fc2a4b80bba8c2653f22` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `2b53efaff17c590884d0fdaddcebe71fad27a855a4ba254e604c602964318586` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `ba13c6ef6187b973cecdea28b64bfdb1e097e2065b7becdc61e6e12f767a8718` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `c7e4c8d7ff1550be11267c7ebd4f049afc2be517349ec1b8522c18042471a09d` | Met |
| video | finished file that lasts to the step-3 tap (138.9 s) | 147.7 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `78787f04d7a99a7fbc0b5657e0543b4b941b09d20e563f37901c3e2297c2be05` | Met |

Part 2, 2026-12-24T02:16Z, driver exit code 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `825f47169914f94acbad17b2744b20ffc7b24a53d5628472f13d66fb889e4fbf` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `5e156237b401e6c06de1dfb19e3e60bbf226d775dc1ddf9ecb0fdcb4013b40f3` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `e2fb9ff68b484203f2295b85cdbfe0353254a222bf1c7a3cd712c1dcf1e53015` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `061e0f7a303ecb0c048419542a9d0e790abfe60f7d9c748e6f9ec0ce4770a17a` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `9a2384b829d04b0e62e891f9863158ec9eb22b8a8efa4f816d9cf36b750c20a5` | Met |
| large | seen:1 Rimu Road 349404971, seen:Cancel, seen:Save property | seen:1 Rimu Road 349404971=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `9408e6acdf968d2e1be82ea75541c980df1c14c9565eecd18c5f6ad8f9ae0ca4` | Met |
| saved | once:1 Rimu Road 349404971, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349404971=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `501db8b1574f37bcfcef0f51f45d4a0cad96927bc1264ef439ac759e1570c06e` | Met |
| hub | above:Property|1 Rimu Road 349404971, seen:Rental, seen:Not a boarding house, seen:Inspections are not available in this version., seen:Schedule, no:Open property | above:Property|1 Rimu Road 349404971=True, seen:Rental=True, seen:Not a boarding house=True, seen:Inspections are not available in this version.=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `a453c0b487beeba45d67ce7acec03945b66b7c87fc143a787bb7331e3040f00b` | Met |
| list | seen:1 Rimu Road 349404971, seen:Open property, seen:Add property, no:Inspections are not | seen:1 Rimu Road 349404971=True, seen:Open property=True, seen:Add property=True, no:Inspections are not=True | list.png sha256 `3fbb3bfa6bed59725a5c4f5003408d4f588658b8518b5542fb76ca8cc792760d` | Met |
| schedule-row | seen:1 Rimu Road 349404971, no:Not available in this version, no:Open property | seen:1 Rimu Road 349404971=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `88a00cf5990cccd88f47361b7dbbaa6e1048e86701326f8dc1c4928933382357` | Met |
| opened | above:Property|1 Rimu Road 349404971, seen:Property, seen:1 Rimu Road 349404971, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 349404971=True, seen:Property=True, seen:1 Rimu Road 349404971=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `c1f9d71e048265278067814200a7fdc5413a60e79ebefa05f67b65c16fa839c0` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `3fbb3bfa6bed59725a5c4f5003408d4f588658b8518b5542fb76ca8cc792760d` | Met |
| video | finished file that lasts to the returned tap (156.7 s) | 165.2 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `c0cb66b43e9bb3c1c3ea741db4d84e168829bca52defcf3013851f15cf3ed707` | Met |

Both recordings end before the 180 s limit, so every row stays in its part.
Each picture was looked at. Each shows the page that its row names. Schedule showed `4 inspections listed` in part 1 and `5 inspections listed` in part 2, after that part added its property.

### Further device runs, with flows of the lane that are not in this change
- Slow and failed reads (R2, R3), 01:53Z, exit 0. A throwaway APK made each read take 12 s and the first two reads fail. The first read showed only the title and the bar. The failure showed its text and `Try again`, 56dp high. During the second read the text stayed and the button was disabled. The third read showed the list.
- The candidate APK, 01:57Z, exit 2. Each row is 72dp high and as wide as the screen, with 8dp between rows, and the text starts at 16dp. A font scale of 2 created the activity again on Schedule and on the opened property, and each page stayed. In landscape the list scrolls, and it kept its place while Settings was open.
  Two rows of this run are Not Met: `seen:Schedule` in landscape. The driver compares with the bar frames that it reads once, in portrait. The two pictures show the title clear of the bars.
- Two runs ended with exit 1 because the first tap of the flow had no effect, and Properties stayed. At 01:50Z it was the tap on Schedule in the lane flow, and at 02:08Z the tap on Add property in part 2, a step that this card does not change.
  Each recording holds no change of the screen. The lane ran a Gradle build or the selftest beside both runs. The cause is not proven. In the six other runs the first tap worked. Part 2 then ran again alone, and its rows are above.

Not shown on a device: the empty schedule, because the emulator keeps its properties, a row with a due date, TalkBack, a restart of the process, and a physical phone.
