---
id: T2-CAP2-UI-SETUP
title: Start inspection on the property page opens the page New inspection, which starts a Routine draft with the chosen photo policy
status: todo
depends_on: [T2-CAP2-UI-PROPERTY-DRAFT-FIRST, T2-CAP2-UI-SETUP-FORM]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionSetupScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertyHubScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertiesState.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/PropertiesStateTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-SETUP.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'readProperty(' on the prototype of T2-CAP2-UI-PROPERTY-DRAFT-FIRST (2026-12-23): AppHost.kt and PropertiesStateTest.kt. git grep -n 'PropertyHubScreen' there: AppHost.kt is the one caller. The flow taps the first Open property of the list, which is wrong once a run leaves a draft; this card changes that step."
requirements:
  - R1. WHILE the property has no active draft, the property page shall show one primary button Start inspection, which opens the page New inspection without the navigation bar.
  - R2. WHILE the property has an active draft, the property page shall say so and offer no start.
  - R3. The page New inspection shall show in this order: the address, Routine inspection, the missing tenancy of a rental, the date and time, the checklist and the choice Photo for with Every item and Issues only. It shall end with the summary Ready to inspect, which repeats these facts and the chosen value.
  - R4. WHEN the user taps Start inspection on the page, the page shall start the draft with the shown choice and then close to the property page.
  - R5. IF the setup cannot be read, THEN the page shall show the failure with Try again. IF the start fails, THEN it shall show the failure, keep the choice and let the user start again.
  - R6. WHEN the user cancels or goes Back, the page shall close, but ask first after a changed choice, and stay while a start runs.
  - R7. The property page shall read the draft of its own property, and a failed draft read shall be a failed read.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A read or a start on the main thread
  - A button or a field that has no effect
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Continue inspection and the page of the inspection (T2-CAP2-UI-CAPTURE-ROOMS)"
  - "Discard draft (screen fix 5), the choice of a date, a time or a tenancy, and the other inspection types"
  - "The top bar, the page transitions and the focus after a push or a pop: the one later card for all pages that T2-CAP2-UI-HOST names"
  - "The date below 320 dp on a device, because the emulator of the driver is wider (reviewer-verified in A4)"
  - "The segmented control for Photo for: DESIGN.md lets it become a radio group at 200% text, and the radio group exists and serves both sizes"
acceptance:
  - "A1 [R7] PropertiesStateTest - the read of a route gives its own property with its draft; an unknown id and a read that throws give Failed (dod)."
  - "A2 [R1] FieldLedgerNavigationBarTest passes unchanged, so the new page has no navigation bar (dod)."
  - "A3 [R1][R2] The property page shows either the button or the text about the draft, never both and never two buttons (reviewer-verified against the diff)."
  - "A4 [R3][R5] The page shows the texts of R3 in this order. It formats the time with the locale of the device, with the full month name from 320 dp of width and the short name below. The tenancy line stands only for a rental. Both failures keep the page open, and the failed start is a polite live region (reviewer-verified against the diff)."
  - "A5 [R4][R6] The page keeps InspectionStart with retain and the setup with rememberSaveable. The button passes the setup that the page shows, so a changed choice reaches startIn; InspectionSetupTest proves only what startIn does with it. The page closes when a draft was found. Cancel and system Back run the same function: it does nothing during a start, asks after a changed choice, and otherwise closes. The setup and the start run on Dispatchers.IO (reviewer-verified against the diff)."
  - "A6 [R1][R2][R3][R4][R6] Attempt evidence holds part 3 of section Device check on the candidate APK: exit 0, with the rows setup, leave, draft and list Met. The draft row shows the property page after the start. Before the list row, the flow finds Draft inspection on the card with the address of this run. Verify the device locale is en-US, start with Issues only and verify the stored policy, and verify this property's draft precedes a property without a draft (reviewer-verified against the diff)."
  - "A7 Attempt evidence holds part 1 and part 2 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A8 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test and a readProperty that takes the draft read and ignores it. A1 fails on its assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.property.*" --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*"
dod_exit: 0
dod_assert: PropertiesStateTest passes - a route reads its own property with its draft, and an unknown id and a failed read are failures. The inspection, property and navigation tests pass. The DoD drives no composable; A3 to A7 cover the page.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the page ignores the draft (A1); an unknown id gives an empty page (A1); the page New inspection shows the navigation bar (A2)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-SETUP

## Deliverable
The way from a property to a new draft (issue #706, screen fix 2, first half).
New: `InspectionSetupScreen.kt` and the page `INSPECTION_SETUP`. Changed: the property page, `AppHost` and the flow, which gets a part 3.

## Why
`context/DESIGN.md`, navigation table: `Start inspection` without an active draft pushes `INSPECTION_SETUP`; the hub shows exactly one of `Start inspection` and `Continue inspection`.
Issue #706, fix 2, asks for the start of the draft of a property.

## Design notes
- DESIGN.md calls a missing way to record a tenancy a blocking gap and forbids a fake value. The page therefore states the gap in one sentence. The owner decides in question 1 of this set whether a rental may start this way. This card starts after that answer. It assumes the recommended one, so `AppHost` passes null as the tenancy ID to `startIn`.
- IF the owner wants the tenancy first, THEN the tenancy service and its page come before this card, and the card gets them in depends_on.
- The dialog text follows `DISCARD_CHANGES` and the dialog of T2-CAP2-UI-PROPERTY-CREATE.
- The flow reads the date from the device, not from the host, and stops when the device is not in en-US. It reads the stored photo policy from the database with `run-as` and `sqlite3`, which the emulator image of the driver has.
- A failed start does not hold the page. So DESIGN.md asks for the polite live region of `feedback-banner`, and not for the focus move of `Save failure blocks exit`.
- The title of the page is `New inspection`, so the text `Start inspection` names one control on the page. DESIGN.md gives no title.
- The text about the draft on the property page is short-lived: T2-CAP2-UI-CAPTURE-ROOMS replaces it with `Continue inspection`. The plan keeps both pages out of a release until Review has merged.
- The flow gets the function `Card`, because the properties with a draft of earlier runs stand before the new one. It searches the list from the top for the card of one address.
- The inspection rows are a part of their own, because a recording ends after 180 s. Part 3 adds two properties. By address the one without a draft comes first, so the row list can prove the order.
- The prototype stands on the lane candidates and the prototypes of the registered property cards. IF a merged card names a type or a member differently, THEN this card takes the merged name.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command with `-Ready 'Add property'` and another new output directory. This is part 2.
5. After part 2, run it with `-Ready 'Open property'` and a third new output directory. This is part 3.
6. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
A recording ends after 180 s. IF part 3 takes longer, THEN the lane moves its last rows to a further part with its own `-Ready` text and says so in the skill.

## Order
- T2-CAP2-UI-PROPERTY-DRAFT-FIRST merges before, as the last card of screen fix 1a. Both change `PropertiesState.kt` and `AppHost.kt`.
- T2-CAP2-UI-CAPTURE-ROOMS follows and changes the same files.

## Size estimate
A prototype changes 119 lines: `SKILL.md` 7, `InspectionSetupScreen.kt` 60, `PropertiesState.kt` 8, `PropertyHubScreen.kt` 8, `AppHost.kt` 11, `AppNavigation.kt` 1, `PropertiesStateTest.kt` 6, `ui-verify-main-screen.ps1` 18. It uses star imports where a file takes several names of a package, as `PropertiesScreen.kt` does.
The drafter ran the tests and the mutants of this card once on 2026-12-24, on a stack of all prototypes: green, and each mutant failed its test. The summary, the short month, the live region and the new flow came later. The logic of the flow ran with stand-ins for the driver functions, and its query ran on the tables of the schema. Not run, not even compiled: the changes in Kotlin. Not run: the RED run and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the property, inspection and navigation packages passes.

## Attempt evidence
Owner answer to question 1 of the set, 2026-12-24: yes. A Routine inspection of a rental may start without a recorded tenancy, the page says so in one sentence, and such an inspection is never the baseline of an Exit inspection.
The page says: `No tenancy is recorded for this property, so this inspection cannot be the baseline of an exit inspection.` In core, `Tenancy.sq` accepts a baseline only from an inspection of the same tenancy, so a draft without a tenancy cannot become one.

The RED commit is `ff088ceb`. The app code is in `9908d894`, and `36b7a60d`, `ae3e314f` and `46349eee` change only the flow. Later commits change only this card file.
The size is 119 changed lines by `git diff --numstat`, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `a route reads its own property with its draft, and an unknown id or a failed read is a failure`. It also covers a failed read of the draft. | passed |
| A2 | `FieldLedgerNavigationBarTest`, unchanged, 4 tests | passed |
| A3, A4, A5 | The diff of `PropertyHubScreen.kt`, `InspectionSetupScreen.kt` and `AppHost.kt` | for the reviewer |
| A6 | Device check, part 3 below | exit 0, every row Met |
| A7 | Device check, part 1 and part 2 below | exit 0 and exit 0, every row Met |
| A8 | The RED run below | exit 1 |

GREEN on `9908d894`, 2026-12-24T10:31Z, the tests of the DoD and the APK in one Gradle run: exit 0, 71 tests, 0 failures. `aidlc card attempt` ran the DoD again on the committed candidate.
Selftest gates 1 and 7: `selftest.ps1 -Only 1,7` on `46349eee`, exit 0.

### RED (A8)
The `dod_command` ran on `ff088ceb`, 2026-12-24T10:26Z: exit 1, 71 tests, 1 failure. That commit holds the changed test and a `readProperty` that takes the draft read and ignores it.
A1 failed on its first assertion, an `AssertionError`: `expected [Loaded(properties=[PropertySummary(id=b, ...)], drafts=[b])] but found [Loaded(properties=[PropertySummary(id=b, ...)], drafts=[])]`.

### Mutants and guard sweep (R4)
One Gradle run in a scratch worktree on `9908d894`. The unchanged copy passed its 6 tests in the same run.

| Mutant | Failing test | Message |
|---|---|---|
| The page ignores the draft: `readProperty` passes `{ null }` | the A1 test | `drafts=[b]` expected, `drafts=[]` found |
| An unknown id gives an empty page: `filter` in place of `single` | the A1 test | `[Failed]` expected, `Loaded(properties=[], drafts=[])` found |
| The first property in place of the one of the route | the A1 test | id `b` expected, id `a` found |
| `INSPECTION_SETUP` shows the navigation bar | `the root pages and the page of a property show the bar, and Add property and the skeleton page do not` | the found list also holds `INSPECTION_SETUP` |

Guards in the composables, which no JVM test runs (the DoD drives no composable):
- The choice between the button and the draft text on the property page: rows `setup` and `draft` of part 3 show each side.
- The question after a changed choice: row `leave` shows it. No device row closes the page without a change.
- `isRental` for the tenancy line: row `setup` shows it for a rental. No device row opens the page of an owner-occupied property.
- No leaving and no change of the choice during a start, the two failure texts, and the short month below 320 dp: only the diff shows them.

### Device check (A6, A7)
Serial `emulator-5580`, headless, API 35, locale en-US. The candidate APK has the sha256 `2bfddaff46ac7bc5e1509f376b2658cfcadb505be2e5c0fdfb77c02cd4d87c5c`, built from `9908d894`. I looked at each picture.
Three earlier runs used earlier forms of the flow, while the machine was at 100% CPU load. No check was dropped or loosened after them.
- `part3-1`: rows `setup`, `leave`, `draft` and `list` Met, but the flow ran past the 180 s of the recorder, so the video row was Unverified and the driver ended with exit 2. The flow then lost two waits, and it now reads the list once and not twice.
- `part2-1`: every row Met, but the last tap came at 174.8 s and the recorder ended before the flow, exit 2. The flow then lost two screen reads that repeated the last one.
- `part3-2`: exit 0, every row Met. The final flow gives the second property another number, so it is not the counted run.

Part 1 ran before `46349eee`, which changes no line that part 1 runs. Parts 2 and 3 ran with the flow of `46349eee`. The lane corrected the flow of the prototype for the merged one: the selected item `Properties` takes no `Tap`, and the list now holds drafts before the property of a run.
Each run of part 3 leaves one draft at the top of the list, so parts 2 and 3 become slower with each run on the same emulator data.


Part 1, `part1-1`, 2026-12-24T10:51:22Z to 2026-12-24T10:55:31Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `36dadc18fe88ca76d9e65a615f623beb60a654d84d3ab7cabc0f6beb4c3b3034` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `d8fcdfb4b7fbaee98f2650fd944dd8d5c551215b24957de13398490347c21d94` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `29d2779222d9186557bb72280df88d97a61ad9b98c620bbb4125e8c3f86f4bc6` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `7336a1b5cdde923092f07ffd4ffcb73476dc37e560f3ba2470efb7ddc87362d6` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `fa9a9b7f37b075c82939009fbca3706c1e7315f6d3da6a226573a58e42952dba` | Met |
| quality-Medium | above:Photo quality|New photo quality, seen:Medium, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Medium=True, no:Schedule=True, no:Settings=True | quality-Medium.png sha256 `6d5fae09396c53d6db31c5078a7c5fb22b7bb067873359dc518b40734726a3d9` | Met |
| left-Medium | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Medium.png sha256 `fa9a9b7f37b075c82939009fbca3706c1e7315f6d3da6a226573a58e42952dba` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `35d15b216eb9091f37319c998f84602b60a7b09045775eb0cdfdb7ad1f1ff931` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `f04bf7b3679d3a43f56a89b885c59133de05e9a0db90268d62ee3a30ca090fe6` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `35d15b216eb9091f37319c998f84602b60a7b09045775eb0cdfdb7ad1f1ff931` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `35d15b216eb9091f37319c998f84602b60a7b09045775eb0cdfdb7ad1f1ff931` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `fefa5bcd5c7f8bc9e64c92007aeb919a10917e4e8d5b6fd154ca6f7a6c275482` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `f8acd467ca3ab98cb12ea24d4506e57d822007228b2cc863eb4e9a9abf9bb8c8` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `5020e075687458940bbf7fd178b132d48f5fa7c84b81adcb84a095f2c0dbc0c0` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `984baaed8092428df532879c645266c88578caaa7f3ed6b4947f8546c688c9a6` | Met |
| video | finished file that lasts to the step-3 tap (152.4 s) | 161.6 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `a5e0e6bbe7768ab1cfe29fd90ef2562325db7a013e4a40b75a9f4d69e769f5fb` | Met |

Part 2, `part2-2`, 2026-12-24T10:56:36Z to 2026-12-24T11:00:37Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `60f81b9bcc19b35d9de9ea92ff567305d61287c997aa5d6a6e6ae75c651a8ee1` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `94f5ee0604e39cab611f921d6a9304766e3afe2416e440154f888fdebfd3e990` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `9365ef50f1050a1f9f079569464c4db1675d1456dcfc4a584f8cc00792da5bea` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `60f81b9bcc19b35d9de9ea92ff567305d61287c997aa5d6a6e6ae75c651a8ee1` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `0b940abe679fa9715f41fdb0d7848f80cf01fe3abc1d431dbf67be6c2d99af59` | Met |
| large | seen:1 Rimu Road 349373768, seen:Cancel, seen:Save property | seen:1 Rimu Road 349373768=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `68197139ca728c6c55ee31bd56351d39d180a47b696ed968e7e0666d594ba471` | Met |
| saved | once:1 Rimu Road 349373768, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349373768=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `0e74b120784b279788093b0516cca9f125cb6e66afbdd6ca99e2c8a1002c2458` | Met |
| hub | above:Property|1 Rimu Road 349373768, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 349373768=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `6dd063768246241d6008d5211800abe829504526b1c6c40e062fad637d5cc3ee` | Met |
| list | seen:1 Rimu Road 349373768, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 349373768=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `12d3125d67453ff04484b4fde7f8a56c60c9e183dec90b81a32ab346588cc841` | Met |
| schedule-row | seen:1 Rimu Road 349373768, no:Not available in this version, no:Open property | seen:1 Rimu Road 349373768=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `b306b523f247dfa28a8b7e9bf92b79663f1f079f84cbcbeb087c41c2260a5e3e` | Met |
| opened | above:Property|1 Rimu Road 349373768, seen:Property, seen:1 Rimu Road 349373768, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 349373768=True, seen:Property=True, seen:1 Rimu Road 349373768=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `1a26137623e36b7ee8ecc950af26408034fa81d5d56eed584209009af831623e` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `ee8be004fd75ab3b042440d95124503a5f4e1b4355147cf2f1472ebf233f54f5` | Met |
| video | finished file that lasts to the returned tap (150.6 s) | 154.8 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `9deae8a8593ebe390df307f36eb3922ec2dbd7d0337a0269cc518b23ec90bb77` | Met |

Part 3, `part3-3`, 2026-12-24T11:01:34Z to 2026-12-24T11:05:28Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 349373474, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 25, 2026, above:December 25, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 349373474=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 25, 2026=True, above:December 25, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `faed8d6509ed664657820c49e7f6aaba1063a906c3c8b2b9a41e02d7d8eed762` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `c6e294e468097a9dcf417b377c74db3e79949d7e7fa8726aae426dd89659898c` | Met |
| draft | above:Property|1 Rimu Road 349373474, seen:Draft inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349373474=True, seen:Draft inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `eb643f92b87fdc5cd072eb95167524698ff987eda696f09639de9f884cf05a2d` | Met |
| list | seen:1 Rimu Road 349373474, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 349373474=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `df8f4216eb0841a57d5df4d0db1f83395a0b3c7aed31437d8fbad8c88c391bb7` | Met |
| video | finished file that lasts to the list tap (131.4 s) | 150.9 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `042d5eb5e818beab8587889365d4ebe5cc1f172e156aee1ef685557d33c60169` | Met |

Part 3 ended without a thrown error. So the device was in en-US, the summary repeated the facts and `Photo for: Issues only`, the database held `ADVERSE_ONLY` for the draft of this run, and the property with the draft stood before the one without, which comes first by address.
