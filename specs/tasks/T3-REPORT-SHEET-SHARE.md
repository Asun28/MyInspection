---
id: T3-REPORT-SHEET-SHARE
title: The user shares the report PDF of a finished inspection from its sheet
status: todo
depends_on: [T3-REPORT-SHEET]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportActions.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportScreen.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/report/ReportActionsTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T3-REPORT-SHEET-SHARE.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n 'ReportActions(\\|HandOff.OPEN\\|HandOff.SHARE' f825a9727 -- android/app/src (2027-01-01): ReportScreen.kt is the one caller of ReportActions, for the page and for the sheet, and no screen offers SHARE. AppHost.kt calls ReportScreen in one place and does not change."
requirements:
  - R1. WHEN a report is ready on the sheet, the sheet shall show Open PDF and then Share PDF after the callout. Both shall be disabled until the user acknowledged it.
  - R2. The report page shall show Open PDF only.
  - R3. WHEN the user chooses Share PDF, the app shall verify the report again, make a copy and open the share sheet of Android with it.
  - R4. WHEN the user comes back to the same report in the same process, the action that they used shall have the focus.
  - R5. WHILE one action runs, both shall be disabled.
  - R6. The file name, the extras of the intent and the texts that the app gives to the share sheet shall hold no address and no name of a person. R6 does not cover the content of the PDF.
  - R7. IF the sheet has begun to close or the app is not in front when the copy for Share PDF is ready, THEN the share sheet of Android shall not open.
forbid:
  - A text that says that a report was sent, delivered or shared, or that promises what the other app does with it or that the PDF names nobody
  - A subject or a text for the other app
  - Share PDF or Save PDF on the report page, or a disabled Save PDF on the sheet
  - A hand-off outside of the scope page of ReportScreen, or a second condition beside isOpen() with RESUMED
  - A change to ReportHandOff.kt, AppHost.kt, core, a frozen path or context/DESIGN.md, a new dependency or a new permission
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or the installation of another app. The PDF app and the share targets that the emulator image has are allowed
  - A real transmission: no printer, device, contact or account is chosen
  - A capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "T1-SHARE-SCREEN-PRIVACY. This card changes nothing in it and claims none of its points"
  - "Save (T3-REPORT-SHEET-SAVE), and Save and Share on the report page (T3-REPORT-PAGE-ACTIONS, after Save)"
acceptance:
  - "A1 [R1][R2] ReportActionsTest, the page has Open as its one action, and the sheet has every way out with Open first (dod)."
  - "A2 [R1][R2][R3][R4][R6] Attempt evidence holds the parts 1 to 8 of the flow on the candidate APK, part 8 directly after part 7: exit 0, every row Met. The row share shows the file name, and no text or description of the share sheet contains the address. The row boundary still proves that the page shows no Share and no Save (reviewer-verified against the diff)."
  - "A3 [R1][R3] Attempt evidence holds the rows of section Device check, each Met or named as not possible with its reason (reviewer-verified against the diff)."
  - "A4 [R4][R5][R6][R7] One HandOffState holds both actions, and Open PDF is the one primary action. Both start in the scope page through the one handOffInFront of ReportScreen, which asks isOpen() and RESUMED once, when the copy is ready. The screen keeps the used action only directly before it opens the other app. ReportHandOff.kt is unchanged: the intent has the link and its clip data, no subject, no text and no title (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test and a waysOut that gives Open only. The test fails on its assertion for the sheet."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*" --tests "nz.myinspection.app.navigation.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: The tests of the named packages pass, lint reports no error and the debug app is built. A2 to A4 cover the composables.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail ReportActionsTest - the sheet has Open only; the page has every way out; Open is not first
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit.
---

# T3-REPORT-SHEET-SHARE

## Deliverable
The sheet of a finished inspection has Share PDF.

## Decisions
- `waysOut` holds the difference between the page and the sheet in one place. Decision of 2027-01-01: the report page gets Save and Share beside Open later, in T3-REPORT-PAGE-ACTIONS. Only this function, its test and line 860 of `context/DESIGN.md` change then.
- **Share takes the way of Open.** AppHost gives `report` to the page and to the sheet, and both call `ReportScreen`. So Share needs no change in AppHost. Share starts in the scope `page`, which Close cancels, and asks `isOpen()` and RESUMED once, when the copy is ready. T3-REPORT-SHEET repaired both after the first draft. The device rows closed and home of that card show it for Open. The moment in which the sheet still moves is proven there by reading only. Share runs the same lines, so this card has no row for them.
- **The used action is kept when its app opens, not at the tap.** A second tap can come before the buttons turn off. It starts nothing, so it must not move the focus of R4. The value lives in the composable, so no JVM test shows this, and adb is too slow for a second tap within one frame. The row `share` of part 8 shows R4 for one tap. The reviewer checks the second tap in the code (A4).
- The other app gets the whole PDF and can keep it. The PDF holds the address of the property, the notes and the photos that the report shows. The app prints no stored name of a tenant or landlord, but a note or a photo can hold a name. The callout tells the user that a copy leaves and that the other app can keep it. It promises nothing about the content.
- New text: with more than one action the callout ends with `Select I understand to turn on the actions below.` Decision D2, 2.7, of 2027-01-01 approved it. The label `Share PDF` is already in `ReportHandOff.kt`.

## The checks of part 8
- The row `boundary` is on the report page. It keeps `no:Share` and `no:Save`, because R2 keeps the page at Open PDF. T3-REPORT-PAGE-ACTIONS changes it.
- Two new rows come between `kept` and `closed`, on the sheet: `ways` (both actions are on) and `share` (the share sheet with the file name and no address). After them, Share PDF has the focus.

## Device check
Hold the emulator lock `D:/k/emulator.lock` from the install to the last row.
1. Run the parts 1 to 8 of the flow as section Device check of T3-REPORT-PAGE describes. Part 9, the camera, shows no report and is not needed.
2. Then do these rows by hand on emulator-5580.

| Row | Steps | Met when |
|---|---|---|
| app | Share PDF, choose the print app of the image (`com.android.bips`), read `dumpsys activity permissions`, choose no printer, and leave with Back | Nothing is printed. Only that app and the share sheet of Android have a right to the copy, with mode 0x1 and persistable 0x0 |
| new process | Share PDF, Home, `am kill nz.myinspection.app`, check with `pidof`, open the task from the recent apps, and press Back only if the share sheet of Android is still open | The sheet of the inspection is open, with Report ready without a tap and I understand. Open PDF and Share PDF are both off |

## Order
- It runs after T2-CAP2-UI-CAMERA-TAKE, which changes the flow and the skill, and beside no card that changes `ReportScreen.kt`, the flow or the skill.
- The new flow steps did not run yet. The lane may correct a step or a wait. It drops no row and weakens no check.
- Only the skill and the flow are meta-layer changes, so the lane runs selftest gates 1 and 7.

## Drafting evidence
2027-01-01 on e87f25935, the candidate of T2-CAP2-UI-CAMERA-TAKE, which holds the merge of T3-REPORT-SHEET. The prototype is renewed for it. Without Gradle and without a device: both files of the report compile, and the three tests of ReportActionsTest pass. RED: with the stub of A5 the test fails on the sheet. Mutants: 3 of 3 fail. The changed flow parses.

## Size estimate
A prototype changes 43 lines by `git diff --numstat`, added/deleted: `ReportActions.kt` 15/8, `ReportScreen.kt` 5/4, `ReportActionsTest.kt` 7/0, the flow 2/0, the skill 1/1.
The card file does not count. Above 120 the lane stops and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- The `dod_command`, run from the card worktree root, ends with exit code 0, and every named test passes.

## Attempt evidence
The RED commit is `d2e40e160`. `d7a1d296e` holds the prototype: the code, the flow and the skill. `0e3404c20` repairs the new process behind the share sheet. `5b218ab4f` and `ae9527f59` merge master: the camera permission, and card files only. The later commits change only this card.
The size is 44 changed lines by `git diff --numstat` against master, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `ReportActionsTest` in the `dod_command` on `ae9527f59`: exit 0, 32 tests in 11 classes, 0 failed, 0 skipped | pass |
| A2 | The parts below. Parts 3 to 8 ran in one chain on the APK of `ae9527f59`, part 8 directly after part 7. Parts 1 and 2 ran on the APK of `5b218ab4f` | each exit 0, every row Met |
| A3 | The table of the device rows below, on the APK of `ae9527f59`, directly after this part 8 | both rows Met |
| A4 | `ReportScreen.kt`: one `handOff` for both actions, and one `page.launch` with the one `handOffInFront`, which asks `isOpen()` and RESUMED once. `last = way` stands directly before `otherApp.launch`. `ReportActions.kt`: only `HandOff.OPEN` is the primary button, and both buttons ask `isAgreed` and `isBusy`. `ReportHandOff.kt` has no change | pass |
| A5 | The `dod_command` on `d2e40e160`: exit 1, 32 tests, 1 failed: `expected [[OPEN, SHARE]] but found [[OPEN]]`, the assertion for the sheet | RED |

**Parts 1 and 2 ran before the repair.** Between the two APKs only `ReportScreen.kt` changed: `git diff 5b218ab4f ae9527f59 -- android scripts .claude`. Parts 1 and 2 show the property list, the forms, the schedule, the settings and the skeleton demo. They open no report, so the source of every page that they show is the same.

Guard sweep of `waysOut`, one Gradle run on `d7a1d296e` with a green control. `ReportActions.kt` and its test did not change after that. They are the three forms of the field hygiene.

| Changed form | `ReportActionsTest` |
|---|---|
| The sheet has Open only | fails |
| The page has every way out | fails |
| Open is not first | fails |

The repair: Home makes Android finish its share sheet and give the return to the process that still lives. When that process ends, the new one gets no return. It showed `Generate PDF` in place of the ready report. The screen now keeps the used action empty until another app opens. A new process that finds it takes the same step as after a return.
No JVM test can hold the saved value and the effect of a composable. The device row new process holds them: runs `rows-2a` and `rows-3a` failed without the repair, `rows-4a` and the run below passed with it. `ReportMakingTest` proves what `back` does in a new process.

**Shown by reading only:**
- `last = way` stands directly before the launch of the other app, not at the tap. No test and no device row shows that a second tap beside a running action leaves the focus of R4 alone. The reviewer checks it in the code (A4).
- R7 for Share runs the same lines as Open. The rows closed and home of T3-REPORT-SHEET show them for Open. This card has no row for them.
- The composables have no unit test.
Device rows, serial emulator-5580, API 35, APK sha256 `f826062220bf05497ef3042b733f08a5e790c5921f6e8e9fc8d938508a39e1c6`, run `rows-5a`, driver exit 0 at 2027-01-01T11:29:03Z, last line `job: 0 left`.

| Row | Observed | Capture | Result |
|---|---|---|---|
| app | While the share sheet of Android is open, `com.android.intentresolver` has the one right to the copy: `0x1 global=0x0 persistable=0x0`. After the choice of Print, `com.android.bips` has the one right, with the same values. The print page says Select a printer, and none was chosen. After Back the print job has the state 7, cancelled, Share PDF has the focus, and no app has a right | app-share.png sha256 `226c514a67eee045403de9ef5ff41fad5080aa768622a094e0fa8a2feb5b376f`, app.png sha256 `0e34051c9b5413ef81cc691009ecd7e78ff808b12ca7888478f05ae1db90ccee`, app-back.png sha256 `11e6d004a16aa639eeb1c9004bd23a041261243b67c170066cabf240622d0bf0` | Met |
| new process | Process 3444 ended, and process 5817 shows the sheet with Report ready, without a tap. I understand is there, and Open PDF and Share PDF are off. Home had closed the share sheet of Android, so Back was not pressed. A second round, 5817 to 7217, gave the same | new-process-1.png sha256 `77e4785a3c4f53ba6147e4508d13c488c9a91034e382d1969b673f3422a61e98`, new-process-callout-1.png sha256 `3a18f992f0d65d0374360a37981ada139cfb64df4c092cbd8806a6c224cc6a4c`, new-process-2.png sha256 `c71c6479406c3b78e8d392af58b089e3adacc2a0d648621364df818de7fa60c0`, new-process-callout-2.png sha256 `babdadf68aea5aaccde01571f59aa500ebecb3c5362c07983515ecf9af41ba7e` | Met |

In the row share the share sheet of Android shows only the file name. The dimmed page of the app behind it still shows the address. That is the screen of the user, and the other app does not get it.

Runs that did not end with exit 0:

| Run | App or check | What shows it | After it |
|---|---|---|---|
| `rows-2a`, `after Back the sheet shows, and Share PDF has the focus` | The check was wrong | The dump of that moment shows the focus on Share PDF, and Close. The check also looked for the title Report actions, which was scrolled off the screen | The lane script now knows the sheet by Close and by no Open property. The check of the focus did not change. It passed in `rows-3a`, `rows-4a` and `rows-5a` |
| `rows-2a` and `rows-3a`, no Report ready in the new process, 3 of 3 rounds | The app was wrong | The event log of `rows-3a`: `wm_finish_activity` of the share sheet with `homekey`, then `wm_on_activity_result_called` in the old process 3372, then `am_kill` of 3372. The new process 5685 got no result | The repair `0e3404c20`. 4 of 4 rounds passed with it. The script now does the row two times, prints the event log and waits about 30 dumps in place of 300 s. It asks for the same state |
| `part5-2a`, `the page does not show Fair wear and tear` | **Open** | The video shows that the keyboard closed and the list of phrases did not open after the tap on Suggested phrases. It does not show whether the app dropped the tap or the movement of the page spoiled it | This card does not change that page or part 5. The part failed 1 time and passed 2 times in this lane, `part5-3a` and `part5-5a`, without a change |

One more chain stopped in part 3, `part3-1a`: the lane ended it by hand to merge the camera permission of master.
The row script is a file of the lane, not of the repository. The flow `scripts/ui-verify-main-screen.ps1` is as in the prototype, and no step or wait of it changed.

Selftest gates 1 and 7 pass on `d7a1d296e`. The flow and the skill did not change after that.
Not proven: a physical phone, a release build, a screen reader, an API level other than 35 and a real transmission.

Parts 1 and 2: APK sha256 `65ad797228c50f817b306a142e8dd37c6f3f098b40a25d33519ba7928d5f5e90`. Parts 3 to 8: the APK of the device rows.

Part 1, `part1-2a`, 2027-01-01T09:29:04Z to 2027-01-01T09:33:21Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `66aa4ddf11465680d8e2998f1714ce8774a5ebf0bf43db25568e3ef44abdba31` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `95b4f86ca44a5758cf6327444ae94e8c41076bef90830537168d3fac950c5b37` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `277c72df0a3001d1e9d5f94509e16b1499bec645fa08a627d5dfa0fccc3d249b` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `1045b9d310c72a15d4cb4150d5c5e12535eba23b808caeadfed60825ab5c26ec` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `795e974ea4248423063fee7ba1d47d785711f4183349cb6a3b63114342a72cd0` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `aad0fe8f285f1417c233999521c7735a2a6fecfd7c8a895683d322c0ab46dc67` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `56aaaf95783409d8d96d8d539b96ee1e553437f9d4cb154be3d039a1c2c16b54` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `aae3664d3b1eb8b0f28e0c4bc8790b6cfcc7ee3ef39870a1920bcb7e5446b64d` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `f73bf9a30e0101944b7b26f3fde5bc2181afcc8b5ec471628cbf97e40acdfaac` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `ead310315489e0e2367bcf7beef1844c9b1d193227677d99f92b763925031364` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `ead310315489e0e2367bcf7beef1844c9b1d193227677d99f92b763925031364` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `8e0d28a1d6dea952f3286c29336f4ccce3e13f3ff0ce10084273bfa8476c7542` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `a59ad3113b3d4df38168e5f505a6ea9422f6b847909ddc161cc7c09fa9ed51cf` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `1f35679ade0f932b1fd7b372490c96f8c8b51972a4422fc214fed27a427724a6` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `be665f1ac0301dea8994590d097f4b6bcea49cea52ca22778328b3b0b8029a42` | Met |
| video | finished file that lasts to the step-3 tap (165.3 s) | 175.2 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `87c578db64cbe3702d853e0ebc3abeb6b01a01e6910519d35d743b1396cf50b2` | Met |

Part 2, `part2-2a`, 2027-01-01T09:33:23Z to 2027-01-01T09:38:10Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `75fb5e4db6553d6cf5ab00fef5f183b076bf131d8eefbd73821a2ece6c9b900d` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `a264ee5f845f5e3df5610418de82f2511a4169d692da88aa52c9ed21071f1375` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `f539c730daa6c87f0290c080b3c15836299e775a0893f06e4a325da696901b99` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `68747318cdf2030f03dff2e3e1e9b98e94903829dfb57f766b79c17e5732f918` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `d27bdbd2c8e093ec18a3687f99eb303e7e1da86d370bbbe9ce6306e5ed47fe33` | Met |
| large | seen:1 Rimu Road 348687526, seen:Cancel, seen:Save property | seen:1 Rimu Road 348687526=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `3c69c9771eac9b9903cbab73c44bec53441d9d96ffd44ddf20f8700352ff6ca0` | Met |
| saved | once:1 Rimu Road 348687526, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 348687526=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `a9b922909a7447569ee108e58c9501a81b2ca08a11cf4785f2f1645185dc79fc` | Met |
| hub | above:Property|1 Rimu Road 348687526, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 348687526=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `19052c4b8a3d6b5d82a94b7e5dfaadd84af2a8a7a6218e3bdb0064ca2fa0b1c5` | Met |
| list | seen:1 Rimu Road 348687526, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 348687526=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `da83e4479329a03068a46cd3db97579720faf6c1bab8c6de57ba9f478262d86e` | Met |
| schedule-row | seen:1 Rimu Road 348687526, no:Not available in this version, no:Open property | seen:1 Rimu Road 348687526=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `1acd730e301725d745201a0fc6cd75465f4232eaff4d389debf726b41cd47bab` | Met |
| opened | above:Property|1 Rimu Road 348687526, seen:Property, seen:1 Rimu Road 348687526, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 348687526=True, seen:Property=True, seen:1 Rimu Road 348687526=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `7d8037850014c2b0997a6da82b76afe47dcd7be1e50b05340d14be063f53e2e9` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `6e7e1d07e5487aa2592222cf0d4a086579d14a45d2ab7326535694297a4c020b` | Met |
| video | finished file that lasts to the returned tap (161.9 s) | 166.3 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `6d4e16a561835adc86fecd4280073e100d6313b95ebb2e4bb039a21fdbb41e42` | Met |

Part 3, `part3-5a`, 2027-01-01T10:57:05Z to 2027-01-01T11:02:08Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 348682489, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|January 2, 2027, above:January 2, 2027|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 348682489=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|January 2, 2027=True, above:January 2, 2027|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `4bbe2b5d847d61e24f01b1b2f06b6575ce31c5a6884124f542ab2703c3f74c3d` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `1e90a5e1685a8cd770950bb7f52bbc213041e96a35dee07600629484cf2e28b2` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings � 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings � 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `05daf40313813ea529ab6ac415477a6b41be7aa222aed8f5d8593244ca12e433` | Met |
| draft | above:Property|1 Rimu Road 348682489, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348682489=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `7dbf101cc95f657fa5137aad78a2a9df6df698a113631cf749e801d2df1c7591` | Met |
| list | seen:1 Rimu Road 348682489, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 348682489=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `7fdfcab16d1d1b1d8e1000233e671a336977e1807721f2d84f7106b32a6202ce` | Met |
| video | finished file that lasts to the list tap (138.4 s) | 168.1 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `fc528ed9482f80492fecf63b2b9f20f594d6f3a597ef01ee492eb4a0d3276494` | Met |

Part 4, `part4-5a`, 2027-01-01T11:02:09Z to 2027-01-01T11:05:56Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings � 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings � 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `baf9a33015c076024d69a2584ca03306fb1ac54d051d0650cee89cf36db39ca2` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `e101920acf96612f65cd1c1ec5a1631a2375752e42a62438e6e9272d1bea0442` | Met |
| ok | seen:91 ratings � 8 photos missing, seen:Lounge 1/10 | seen:91 ratings � 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `207cbb50ad0f1b34736d9ddaa1536bf13acfc39f4db48091403a039625887ccf` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `6b46050ae8743c1c9d7833fe18d751bec9f349429b09f4f10363aef627dd7489` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `207cbb50ad0f1b34736d9ddaa1536bf13acfc39f4db48091403a039625887ccf` | Met |
| fair | seen:91 ratings � 9 photos � 1 note missing, seen:Lounge 0/10, seen:Fair � Photo needed � Note needed, seen:Saved on this device, no:Poor | seen:91 ratings � 9 photos � 1 note missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed � Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `eadf6718f1acd6f2c9bb92a38d58422960487b2cb8d2719a3ddce63241d7300c` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `28a9e6ea14ef81ce66c05130e261fda07df950b6d7883a9c76ef7550c686b9a0` | Met |
| kept | seen:91 ratings � 9 photos missing, seen:Lounge 0/10, seen:Fair � Photo needed, no:Fair � Photo needed � Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings � 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed=True, no:Fair � Photo needed � Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `353f80a8dd3a3003093c97e71aef7a705f8664afe7acd24a9ed9c26e9a6d6c92` | Met |
| left | above:Property|1 Rimu Road 348682489, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348682489=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `4765e3095f2f2903a4d63c3a2400d333695f59f00ab9f29e0d771cc186bb262f` | Met |
| video | finished file that lasts to the left tap (126.8 s) | 130 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `d5f13d67fd128137ded19d9b4eed2bc78422fd31e19f6d9cb78e6e94e9103c45` | Met |

Part 5, `part5-5a`, 2027-01-01T11:05:57Z to 2027-01-01T11:09:51Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `ab9877000d4d0c7b5afb4e6c889c7292373a7f6fa7dc2d0c4f1245392d98546a` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `b1c5ec33160b5f599053fcd0f4e12b28d6994c2e5fe5f3a540abdbce17b3adfe` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `b06f1eb941476fe47ccdc26ccf54365f860c52ab11f2b8ed1a818b75834da78e` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair � , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair � =True, seen:Note=True | place.png sha256 `de9cc9e57926234e8c879698361f678806e677e63428a0eaca408274c48fca04` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair � , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair � =True, seen:Note=True | restored.png sha256 `6b0e6c36f0212367b1bfdc46964d937779cee331fcd476d47ce9f1d4de424564` | Met |
| end | above:Property|1 Rimu Road 348682489, seen:Continue inspection | above:Property|1 Rimu Road 348682489=True, seen:Continue inspection=True | end.png sha256 `6317396f11bb1ed8d7c9bd98d088f51f8e0759d63d6bb40cc07807d5608e4c50` | Met |
| video | finished file that lasts to the end tap (146 s) | 154.8 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `121ce7476cfb595ba32edb910454de82c3695ed83711c6fc912e2d5fc5094ef1` | Met |

Part 6, `part6-5a`, 2027-01-01T11:09:51Z to 2027-01-01T11:14:17Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| needed | seen:90 ratings � 10 photos � 1 note missing, seen:Import photo | seen:90 ratings � 10 photos � 1 note missing=True, seen:Import photo=True | needed.png sha256 `8be11bd044bf85124ebfbaf747bdb9c15e0276cf3534675c0230e69f3d5944c2` | Met |
| room-photo | no:Import room photo, no:Couldn, seen:Saved on this device | no:Import room photo=True, no:Couldn=True, seen:Saved on this device=True | room-photo.png sha256 `08e3241adb2f750f90d91cf469fcbe28431aa4f5ade60b5f609c8bed5e1fa067` | Met |
| used | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., seen:Try again | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, seen:Try again=True | used.png sha256 `9da3aeae2eaeb396fab2f7fb372d1df5776dd9b21e4945b0c3c3b6d72fb1532c` | Met |
| scrolled | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., no:Doors & door furniture condition, seen:Overall kitchen & dining photo record | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, no:Doors & door furniture condition=True, seen:Overall kitchen & dining photo record=True | scrolled.png sha256 `272971080b7235d9e67f3f667383a455995133fc626bc5e0c9ef896b63433ade` | Met |
| given-up | no:Couldn, seen:Doors & door furniture condition, seen:Import photo, seen:90 ratings � 9 photos � 1 note missing | no:Couldn=True, seen:Doors & door furniture condition=True, seen:Import photo=True, seen:90 ratings � 9 photos � 1 note missing=True | given-up.png sha256 `abd0e89420b70529d43621608bc0ef74c9137651c3d5125f309823c32b6ef0a7` | Met |
| item-photo | no:Import photo, no:Couldn, seen:Saved on this device | no:Import photo=True, no:Couldn=True, seen:Saved on this device=True | item-photo.png sha256 `8931dcafcd96d8d60ec0bf519aa4ef2ac86d0e76df9f64138a45b34bdb334404` | Met |
| left | above:Property|1 Rimu Road 348682489, seen:Continue inspection | above:Property|1 Rimu Road 348682489=True, seen:Continue inspection=True | left.png sha256 `8a4709fc20135e6ffd8df5dbbbaeadb54396e826a9d74df951611cfa6d9134b0` | Met |
| video | finished file that lasts to the left tap (178.5 s) | 187.5 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `b1a68b797d444937ae49368ed4e2d598567a6d33bfbe0ea2df76b05e548b6fba` | Met |

Part 7, `part7-5a`, 2027-01-01T11:14:17Z to 2027-01-01T11:20:15Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| dock | seen:Review 92 missing items, seen:Previous room, no:Next room | seen:Review 92 missing items=True, seen:Previous room=True, no:Next room=True | dock.png sha256 `23164b6e3d96888e3efc33f4dc019c420dfed34fce70b6a2bf911dfbcffb8b10` | Met |
| review | seen:Lounge, seen:Walls & ceiling condition, seen:Photo needed, seen:Fix, seen:Review 92 missing items, no:Finish inspection | seen:Lounge=True, seen:Walls & ceiling condition=True, seen:Photo needed=True, seen:Fix=True, seen:Review 92 missing items=True, no:Finish inspection=True | review.png sha256 `d5baf0d594be9a0f949f10b707758220221dcc51d046ab1d07afa3fdb4d9485c` | Met |
| back | seen:Review 92 missing items | seen:Review 92 missing items=True | back.png sha256 `23164b6e3d96888e3efc33f4dc019c420dfed34fce70b6a2bf911dfbcffb8b10` | Met |
| end | seen:Overall hallway photo record, no:Blinds and curtains, seen:Import room photo, seen:Review 92 missing items | seen:Overall hallway photo record=True, no:Blinds and curtains=True, seen:Import room photo=True, seen:Review 92 missing items=True | end.png sha256 `e1b220fc236191a815428daf09344e63fae02e7bacc2ceaf4b89338fb1ccb57b` | Met |
| far | seen:Sink & benchtops, no:Cupboards & drawers, seen:Previous room | seen:Sink & benchtops=True, no:Cupboards & drawers=True, seen:Previous room=True | far.png sha256 `2d0a92c0476ac092bb82a8313e0e5ebf37c1f27522b2b71e0fd41cf053e3cbff` | Met |
| fix | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | fix.png sha256 `fde5df809e2d8b698a675299c20dd5279e48d55d448606b0602fccfa3557f08f` | Met |
| first | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | first.png sha256 `86a030cfe46485463063b07dd58643a0cca6b87e0d120543b691c8611e590c38` | Met |
| left | above:Property|1 Rimu Road 348682489, seen:Continue inspection | above:Property|1 Rimu Road 348682489=True, seen:Continue inspection=True | left.png sha256 `1de46f46bd9a1f059b18609fa0c8b29aeebdb7d82163cb64e50c34038a14bc0e` | Met |
| video | finished file that lasts to the left tap (273 s) | 281.5 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `10e3a96b81e0230e9c629ee25a4d6df9ed0c4207a4afe49d9fc59954279cb7a5` | Met |

Part 8, `part8-5a`, 2027-01-01T11:20:18Z to 2027-01-01T11:24:59Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| ready | seen:92 of 92 items complete, seen:All required evidence captured, seen:Saved on this device, seen:1 item needs attention, no:Fix | seen:92 of 92 items complete=True, seen:All required evidence captured=True, seen:Saved on this device=True, seen:1 item needs attention=True, no:Fix=True | ready.png sha256 `95132edbc69a919f77792c0ca6c61838548530666c6e0d7c50d1f2a2bfd552a6` | Met |
| ask | seen:Make this inspection read-only?, seen:The routine inspection of 1 Rimu Road 348682489 becomes read-only, seen:Finish inspection | seen:Make this inspection read-only?=True, seen:The routine inspection of 1 Rimu Road 348682489 becomes read-only=True, seen:Finish inspection=True | ask.png sha256 `021b5c52c034df13008aa2a216054a55d6c5905c04f37e83204d2bf3221a8360` | Met |
| cancelled | seen:Finish inspection, no:Cancel | seen:Finish inspection=True, no:Cancel=True | cancelled.png sha256 `cc627340cde57092a818dc9eff0dca9e38a237e9c209517547f69c8143fe6a00` | Met |
| finished | seen:Open property, no:Couldn, no:Finish inspection | seen:Open property=True, no:Couldn=True, no:Finish inspection=True | finished.png sha256 `3c8c6473179a9040bf28090a291c3fb53aa300e66eaaccbb869bd8438e56a6fd` | Met |
| report | seen:Report ready, seen:PDF, Medium quality, , no:Generate PDF, no:Couldn | seen:Report ready=True, seen:PDF, Medium quality, =True, no:Generate PDF=True, no:Couldn=True | report.png sha256 `dd40344aee66a324638f3bef0a5dc70ecf7ac4bb5f2ab40bd065c30f56b8535b` | Met |
| boundary | seen:A copy will leave MyInspection, seen:Select I understand, off:Open PDF, no:Share, no:Save | seen:A copy will leave MyInspection=True, seen:Select I understand=True, off:Open PDF=True, no:Share=True, no:Save=True | boundary.png sha256 `d65ede800de009d581bedec7c79dec5352e5dcba47bc963d6219275480b9a4dc` | Met |
| agreed | on:Open PDF, no:I understand, no:Select | on:Open PDF=True, no:I understand=True, no:Select=True | agreed.png sha256 `8b2f1c0311a2394e3c2248b42e4800dab3b34250b233df4e8aaa32acc9a0cf13` | Met |
| open | seen:Routine inspection 2, no:1 Rimu Road 348682489, no:Report ready | seen:Routine inspection 2=True, no:1 Rimu Road 348682489=True, no:Report ready=True | open.png sha256 `6d0b23cbbc5e06d4b8fcc6034059354e4c070b82bc5c46a7c15ecda5414f9427` | Met |
| other | seen:Generate PDF, no:Report ready, no:A copy will leave | seen:Generate PDF=True, no:Report ready=True, no:A copy will leave=True | other.png sha256 `6e838a7a236bbea052559e37bbc2a96466b6fb0e23d911fcd7bde5ebe0839137` | Met |
| property | seen:1 Rimu Road 348682489, seen:Start inspection, no:Continue inspection, once:Routine inspection | seen:1 Rimu Road 348682489=True, seen:Start inspection=True, no:Continue inspection=True, once:Routine inspection=True | property.png sha256 `14e00e93ad58d07db132caa4ebc88c9133637c72c15d93e914558f1fb612e12c` | Met |
| sheet | seen:Generate PDF, seen:Close, no:Report ready | seen:Generate PDF=True, seen:Close=True, no:Report ready=True | sheet.png sha256 `5b08e7629860b06e2c2dc129bf1dd9159546224bf6eb009cac923f28be66f144` | Met |
| kept | seen:Report ready, no:Generate PDF | seen:Report ready=True, no:Generate PDF=True | kept.png sha256 `ea4f1e568c0e7c193c398de118133e34e91c0c143347e367a92a3ae8764aab74` | Met |
| ways | on:Open PDF, on:Share PDF, no:I understand | on:Open PDF=True, on:Share PDF=True, no:I understand=True | ways.png sha256 `74efd84bf1f837faee1cd41e5266683702b7c043cc65242f82e686121387dd3a` | Met |
| share | no:1 Rimu Road 348682489, no:Report actions | no:1 Rimu Road 348682489=True, no:Report actions=True | share.png sha256 `b46ad0b49f6f6a1a5eb467954b430d95fe0edaa7184f441940bcaa1a37d02c61` | Met |
| closed | seen:Routine inspection, no:Report actions | seen:Routine inspection=True, no:Report actions=True | closed.png sha256 `b70e0110e4b0dc09b0e24865b50e7770b600c3e909bc5d5dea55331eb439fdcb` | Met |
| video | finished file that lasts to the closed tap (199.9 s) | 208.4 s, recorder at closed alive, at the end gone, error:  | video.mp4 sha256 `7353b40b6112c50c7b3967788b59c3147a463e75aa30e81545c254a45aa2a96d` | Met |
