---
id: T4-SCHEDULE-PAGE
title: The Schedule tab lists the next inspection of each property, and a row opens the page of its property
status: merged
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
