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
The RED commit is `1e9e56c9`. The app code, the flow and the skill are in `fce6cc66`. Later commits change only this card file.
The size is 84 changed lines by `git diff --numstat`, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `a page that Schedule opens in Properties is alone over the list, and Schedule keeps its own stack` | passed |
| A2 | The diff of `SchedulePage.kt` and `AppHost.kt`; the run with slow and failed reads below | for the reviewer |
| A3 | The diff of `AppHost.kt`; the row `opened` below | for the reviewer |
| A4 | Device check, part 2 | exit 0, every row Met |
| A5 | Device check, part 1 | exit 0, every row Met |
| A6 | The RED run below | exit 1 |

GREEN with the files of `fce6cc66`, 2026-12-24T01:37Z, the tests of the DoD and the APK in one Gradle run: exit 0, 95 tests, 0 failures. `aidlc card attempt` ran the DoD again on the committed candidate.
On `fce6cc66`, `scripts/selftest.ps1 -Only 1,7` ended with exit 0: `[SELFTEST-ONLY-PASS] gates=1,7`.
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
The flow adds `Counted`, `WaitSchedule` and `OwnRow`. A script of the lane ran them on 22 made-up dumps, with the lookup functions of the driver, and all 22 answers were right.
Then it loosened 15 parts of them, one at a time. Fourteen gave a wrong answer. Without the address check, `Control` stops the script with an error for a dump without the address, so the flow cannot pass either.

### Device check (A4, A5)
Serial `emulator-5580`, headless, API 35. The candidate APK has the sha256 `598dee0d20f9b1c879ba27a867433ddc702fc4da6318f616f62a1a34a23460e2`. It was built from the files of `fce6cc66`.

Part 1, 2026-12-24T01:44Z, driver exit code 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `72ad764d92f7f11e0999900f3c663e04a99658c51650979317cabf0e66b0a23e` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `82cc49b0f62fa1b2f311e293539420b004ad75aaa32bd58722acf40e528f1ca7` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `2fd16aec29884167db9cebd20500da775f5fc33953a1f2019f4e346b047e5267` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `8078b386fc8268827cf0c61020403804873134fe38fe7182742dc953502c0661` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `2fd16aec29884167db9cebd20500da775f5fc33953a1f2019f4e346b047e5267` | Met |
| quality-Medium | above:Photo quality|New photo quality, seen:Medium, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Medium=True, no:Schedule=True, no:Settings=True | quality-Medium.png sha256 `56c54d5f9c4d185aef3aba4e7e38b040c827d35f70b461b32b92db6e3f48269a` | Met |
| left-Medium | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Medium.png sha256 `2fd16aec29884167db9cebd20500da775f5fc33953a1f2019f4e346b047e5267` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `c22f360a34094105c0a154859583267810333841338a47f66da08ce99ae4c4f0` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `527ebcfc17275de118d7de96fc8900b786a98c088249dadc9a701a0fb2b53c36` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `c22f360a34094105c0a154859583267810333841338a47f66da08ce99ae4c4f0` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `c22f360a34094105c0a154859583267810333841338a47f66da08ce99ae4c4f0` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `d6d04ea4eea1da85e3a11550ee2b52422bd534da23707edbbff4187ac3b023c5` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `d6d04ea4eea1da85e3a11550ee2b52422bd534da23707edbbff4187ac3b023c5` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `2f5c3e402bf626828d344f496dada8cfe5a3b894fe276ee26b1d17f782b47aae` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `95ac32f77f50a314df83ce06551aa98b3e250954af8d133cdc2fba1f6caf84cc` | Met |
| video | finished file that lasts to the step-3 tap (151.9 s) | 159.9 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `851ac2b778e33fd0f8522d067239da78b34d9ec46ea880ed16bf5c19f5048558` | Met |

Part 2, 2026-12-24T01:38Z, driver exit code 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `963349bf36a52e086370beaa6dae3c696d93b2a2f6fa06381cd4ac3f614c17d3` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `ff5f4043fb5aa720e2308e2af08e93254177841be6803ba8cf806dc84dcc2356` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `d98419a7f77d2245604f9812e475be07e5592c59909ff5ec64d4e2c0cc138c20` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `785848499eea32e41643a4c7342170b7d7e42946d778e566e3b3643b28deb5f5` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `75116fbaa83f367525100f2c030c513c56857032cfcba2525c3dd62d66278efe` | Met |
| large | seen:1 Rimu Road 349407197, seen:Cancel, seen:Save property | seen:1 Rimu Road 349407197=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `a00fb05bd278e3cd6cb50338410a2d47756638cb7407ff31d472672d4521efb0` | Met |
| saved | once:1 Rimu Road 349407197, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349407197=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `488551e2b5c603508420af70311c1521555c563bf93628e013b63166b6e3d1ee` | Met |
| hub | above:Property|1 Rimu Road 349407197, seen:Rental, seen:Not a boarding house, seen:Inspections are not available in this version., seen:Schedule, no:Open property | above:Property|1 Rimu Road 349407197=True, seen:Rental=True, seen:Not a boarding house=True, seen:Inspections are not available in this version.=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `ac562d99baf0e1d5d6843937f7e73c5d7623f9fc488ba9d829798833c38a299c` | Met |
| list | seen:1 Rimu Road 349407197, seen:Open property, seen:Add property, no:Inspections are not | seen:1 Rimu Road 349407197=True, seen:Open property=True, seen:Add property=True, no:Inspections are not=True | list.png sha256 `bd8c929863f94ad3d9bfe5137d0d3c867de23d65149f39387f2222d63cb1c0c8` | Met |
| schedule-row | seen:1 Rimu Road 349407197, no:Not available in this version, no:Open property | seen:1 Rimu Road 349407197=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `9f2c356c5633d3664984d7bb78619231e2478eb185da09b1362d12121f524ec3` | Met |
| opened | above:Property|1 Rimu Road 349407197, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 349407197=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `e927d3fcb0708986e6b54b39823c505f43ea7364778b9223931fde5ccaa87f8a` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `73830ce908198447c8daf1b4f5fbf08fa47727222b45bc49cd101593500e2d6b` | Met |
| video | finished file that lasts to the returned tap (143.8 s) | 147.6 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `6282688fd98cf610c5b2d4e12e3be5e8147657964cfa963f809c8d4ef958e6ad` | Met |

Both recordings end before the 180 s limit, so every row stays in its part.
Each picture was looked at. Each shows the page that its row names. Schedule showed `4 inspections listed`.

### Further device runs, with flows of the lane that are not in this change
- Slow and failed reads (R2, R3), 01:53Z, exit 0. A throwaway APK made each read take 12 s and the first two reads fail. The first read showed only the title and the bar. The failure showed its text and `Try again`, 56dp high. During the second read the text stayed and the button was disabled. The third read showed the list.
- The candidate APK, 01:57Z, exit 2. Each row is 72dp high and as wide as the screen, with 8dp between rows, and the text starts at 16dp. A font scale of 2 created the activity again on Schedule and on the opened property, and each page stayed. In landscape the list scrolls, and it kept its place while Settings was open.
  Two rows of this run are Not Met: `seen:Schedule` in landscape. The driver compares with the bar frames that it reads once, in portrait. The two pictures show the title clear of the bars.
- The same flow at 01:50Z, exit 1. After its first tap, on Schedule, the page Properties stayed for ten dumps. The emulator had just shown a system dialog that did not respond, on a host at 85% CPU load. The cause is not proven. The same tap worked in the four other runs.

Not shown on a device: the empty schedule, because the emulator keeps its properties, a row with a due date, TalkBack, a restart of the process, and a physical phone.
