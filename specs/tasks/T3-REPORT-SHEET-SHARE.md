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
The RED commit is `d2e40e160`. `d7a1d296e` holds the prototype: the code, the flow and the skill. `0e3404c20` repairs the new process behind the share sheet. `d1c6fa712` repairs the focus after a new activity (R3 decision 1). `cfdd4f4d6` merges master with T5-BACKUP-PAGE. The later commits change only this card.
The size is 46 changed lines by `git diff --numstat` against master, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `ReportActionsTest` in the `dod_command` on `cfdd4f4d6`: exit 0, 33 tests in 11 classes, 0 failed, 0 skipped | pass |
| A2 | The parts 1 to 8 below, part 8 directly after part 7 | each exit 0, every row Met |
| A3 | The table of the device rows below, on the same APK, after this part 8 | every row Met |
| A4 | `ReportScreen.kt`: one `handOff` for both actions, and one `page.launch` with the one `handOffInFront`, which asks `isOpen()` and RESUMED once. `last = way` stands directly before `otherApp.launch`. `ReportActions.kt`: only `HandOff.OPEN` is the primary button, and both buttons ask `isAgreed` and `isBusy`. `ReportHandOff.kt` has no change | pass |
| A5 | The `dod_command` on `d2e40e160`: exit 1, 32 tests, 1 failed: `expected [[OPEN, SHARE]] but found [[OPEN]]`, the assertion for the sheet | RED |

**The APK of the device runs.** It was built from a trial merge of `d1c6fa712` and the candidate of T5-BACKUP-PAGE, commit `3cff8fffb`, before that card was merged. The trial commit is not in this branch. Two comparisons of it with `cfdd4f4d6` show that the app, its packed data, the driver and the flow are the same:
- `git diff --quiet 3cff8fffb cfdd4f4d6 -- android data configs scripts/ui-verify-android.ps1 scripts/ui-verify-main-screen.ps1`: exit 0.
- `git diff --name-only 3cff8fffb cfdd4f4d6 -- scripts`: `scripts/ui-verify-backup.ps1`, which these runs do not use.

Trial APK sha256 `7a1931b5729f670299749949c5ba0341f7d311a9f3c2aeee912cf6bd25dac111`. Candidate APK sha256 `13be1a2d55594a39cca29673c25de32e175f6af9c8e982d64a54415769ff9fbd`. The 558 files in the two APKs have the same names and the same CRC-32 values by `unzip -v`.

Guard sweep of `waysOut`, one Gradle run on `d7a1d296e` with a green control. `ReportActions.kt` and its test did not change after that. They are the three forms of the field hygiene.

| Changed form | `ReportActionsTest` |
|---|---|
| The sheet has Open only | fails |
| The page has every way out | fails |
| Open is not first | fails |

**What the device rows found in the prototype, and the repair.** Home makes Android finish its share sheet and give the return to the process and the activity that still live.
- New process: it got no return and showed `Generate PDF` in place of the ready report. The screen now keeps the used action empty until another app opens. A new process that finds it takes the same step as after a return.
- New activity in the same process, found by R3: the title of the sheet took the focus from the used action. The action now keeps it.

No JVM test can hold the saved value and the effects of a composable. The device rows hold them. The three cases of the effect that gives the title the focus:

| Case | Focus | Without the line |
|---|---|---|
| First opening | The title | An APK without the effect fails the check `on the first opening the title has the focus` and the row read fails, run `mut-titlea` |
| Return with a used action, new activity | Share PDF | The APK of `ae9527f59`, without the condition, fails the row new activity, 2 of 2 rounds, run `red-1a`. `d1c6fa712` passes it, 2 of 2, run `green-1a` |
| The read fails, with a used action | The title, above the message | An APK without the part `inspection == null` of the condition fails the row read fails, and no other check, run `mut-unreada` |

**Shown by reading only:**
- `last = way` stands directly before the launch of the other app, not at the tap. No test and no device row shows that a second tap beside a running action leaves the focus of R4 alone. The reviewer checks it in the code (A4).
- R7 for Share runs the same lines as Open. The rows closed and home of T3-REPORT-SHEET show them for Open. This card has no row for them.

Device rows, serial emulator-5580, API 35, the APK above, run `rows-7a`, driver exit 0 at 2027-01-01T13:18:51Z, last line `job: 0 left`.

| Row | Observed | Capture | Result |
|---|---|---|---|
| app | While the share sheet of Android is open, `com.android.intentresolver` has the one right to the copy: `0x1 global=0x0 persistable=0x0`. After the choice of Print, `com.android.bips` has the one right, with the same values. The print page says Select a printer, and none was chosen. After Back the print job has the state 7, cancelled, Share PDF has the focus, and no app has a right | app-share.png sha256 `233b9d53efbe22d6bd6c8fd85d38f5b44fb8aaa451ac131f0bb21d9a1b73fdc4`, app.png sha256 `bc9032b7c364ce5e1b97ac8c21ce3dd592aca06ef9e54f4a8847023a82281995`, app-back.png sha256 `2972eb1dfd78c1ce1ac51f3b6678e44be49d36c8b5cf78100018786b2b2dc87f` | Met |
| new process | Process 3425 ended, and process 5892 shows the sheet with Report ready, without a tap. I understand is there, and Open PDF and Share PDF are off. Home had closed the share sheet of Android, so Back was not pressed. A second round, 5892 to 7152, gave the same | new-process-1.png sha256 `d7b4957987c0ba93739f956ac55cdf59cfdebd4ba3ca53e282631b8ab98e89e0`, new-process-callout-1.png sha256 `ed30df51e48107481a5d9284fa45d43b5ac32c6803b907870a82d0c1f1842044`, new-process-2.png sha256 `5ee7adf36125422a5fd5a7b1fd0eced986b46c1bf5759876693e4bcb2040bd15`, new-process-callout-2.png sha256 `5e1c7ccf85adf1fa2e204354d293341aeabadbc940a800a2cd2f090b3f54956e` | Met |
| new activity, added by the lane | Share PDF, Home, a change to the dark mode and back to the app: the same process, a new activity, and Share PDF is on and has the focus. The change back to the light mode gave the same | new-activity-yes.png sha256 `473de03a092bdb683e11d45c6dd90199ce2fcc2b8d7c915faa55a66789328873`, new-activity-no.png sha256 `da1fa7d05346e3f4b45f23f292ab823fb5fa91f9efe2248b1a930bfbfde8c8c9` | Met |
| read fails, added by the lane | The same path, with an inspection that the lane marked as deleted in the database, and restored after the row: the title has the focus, above the message and Try again | read-fails.png sha256 `c6b36186ab4b417bc45ecd9ee4ff62817e51c2ad502ef99605e0346a8e20e86e` | Met |

In the row share the share sheet of Android shows only the file name. The dimmed page of the app behind it still shows the address. That is the screen of the user, and the other app does not get it.

Runs that did not end with exit 0:

| Run | App or check | What shows it | After it |
|---|---|---|---|
| `rows-2a`, `after Back the sheet shows, and Share PDF has the focus` | The check was wrong | The dump of that moment shows the focus on Share PDF, and Close. The check also looked for the title Report actions, which was scrolled off the screen | The lane script now knows the sheet by Close and by no Open property. The check of the focus did not change. It passed in each later run of the rows |
| `rows-2a` and `rows-3a`, no Report ready in the new process, 3 of 3 rounds | The app was wrong | The event log of `rows-3a`: `wm_finish_activity` of the share sheet with `homekey`, then `wm_on_activity_result_called` in the old process 3372, then `am_kill` of 3372. The new process 5685 got no result | The repair `0e3404c20`. Every later round passed with it. The script now does the row two times, prints the event log and waits about 30 dumps in place of 300 s. It asks for the same state |
| `part5-2a`, `the page does not show Fair wear and tear` | **Open** | The video shows that the keyboard closed and the list of phrases did not open after the tap on Suggested phrases. It does not show whether the app dropped the tap or the movement of the page spoiled it | This card does not change that page or part 5. The part failed 1 time and passed 3 times in this lane, without a change |

One more chain stopped in part 3, `part3-1a`: the lane ended it by hand to merge the camera permission of master.
The parts also ran green on earlier APKs of this card: 1 to 4 and 3 to 8 on `5b218ab4f`, 3 to 8 on `ae9527f59`, 3 on `d1c6fa712`.
The row script is a file of the lane, not of the repository. The flow `scripts/ui-verify-main-screen.ps1` is as in the prototype, and no step or wait of it changed.

Selftest gates 1 and 7 pass on `cfdd4f4d6`.
Not proven: a physical phone, a release build, a screen reader, an API level other than 35 and a real transmission.

Part 1, `part1-7a`, 2027-01-01T12:23:57Z to 2027-01-01T12:27:36Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `198df0cebe63636f3d1ae9bcaac234104593c0a2c6009d6e59bebf7f25546e53` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `17f662c6acf209a44c27723fcc659b08e3eb71a3570eb4b4dffe09ab195423ef` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `ad383fd5fdb07ed93918210c00a84eef25c5a2ad86d80d569a7869a8f5bc568f` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `7a7be4864106431d7d0377e8bc905e473f2947d50ecd626395efd2020f631edd` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `0ee572ff237dfe42e04695ecc9e50cdf9a8bb0ac294f16c406a30fed34069565` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `28570c02fd62ef9c4ae8fc8ccd8f9ea756d6c81bdb0dff56b4e6fc7e63e4d624` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `910f846def5ed8e9bddda44e520c55b9e7885d0b3573dfafd879355f382afa9e` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `d02e04c744cfaef7436a83cc051f70871a96eddbff4625f16892639bd65d8ed8` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `cea9b0f3aedf4c53f8c1a167d9b90b6c3be6e671b39ab33f239dfd3f3897369f` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `d02e04c744cfaef7436a83cc051f70871a96eddbff4625f16892639bd65d8ed8` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `d02e04c744cfaef7436a83cc051f70871a96eddbff4625f16892639bd65d8ed8` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `d3fda991c89575de689b6dc12b9620324e5ce03f48950e392a35a51ea46694c4` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `d3fda991c89575de689b6dc12b9620324e5ce03f48950e392a35a51ea46694c4` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `dc07cd8777efc8769a9c08e8bb13fc216d700729ff1c5e611d5d3189a61b6751` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `f7dc1aa99d64be00b14d2b82c0ffb134e5c5e2caebee5baf3bb29a5f112e1998` | Met |
| video | finished file that lasts to the step-3 tap (135.3 s) | 143.7 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `d9c557482e422b04566653d9418349fb7fcf6e8019be0da2582466d301c8efff` | Met |

Part 2, `part2-7a`, 2027-01-01T12:27:36Z to 2027-01-01T12:31:41Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `54cb80da0d8b7cb4027c402dd80e20d93801ddec6079841a838304895baba2cd` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `55c8739911d50b438b98aa1440ac1ceff7b5b59182657b9e97911c4db0c9c187` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `ea7f3d68eb0462a56af803582616f98de44e3c4263e227bf28d5621b85dbfcb2` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `15b73439d200a86b84f86630a2731613eabcb86560df8f120740823ce7cdfd17` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `52e03199e17e20f7657d0cd2ee805bca8eb3d36720a1d96a9318b871656a817b` | Met |
| large | seen:1 Rimu Road 348677100, seen:Cancel, seen:Save property | seen:1 Rimu Road 348677100=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `a68e0480b7c676165c35b5d7aabeab7fd88ac26a0180d14b74d01c9013662ab2` | Met |
| saved | once:1 Rimu Road 348677100, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 348677100=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `2dbcdbc088a073b8da52a517ab62269de0684442becb73d986d470d1ed852e7a` | Met |
| hub | above:Property|1 Rimu Road 348677100, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 348677100=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `3d55397fccb321755b649ab2c5d9775dcb461503904f98f0293e2f4c132a09bd` | Met |
| list | seen:1 Rimu Road 348677100, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 348677100=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `36ef8280dd6e4023e9805f2978dbf6ee62f332b702a9841a0dbbfb1863a7dcb0` | Met |
| schedule-row | seen:1 Rimu Road 348677100, no:Not available in this version, no:Open property | seen:1 Rimu Road 348677100=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `90de80f2af5cc2d62576f7e7fb8bc75571d58694bc02928882c168a175e368cc` | Met |
| opened | above:Property|1 Rimu Road 348677100, seen:Property, seen:1 Rimu Road 348677100, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 348677100=True, seen:Property=True, seen:1 Rimu Road 348677100=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `c0a1c1f64b22fb401281313c6df0b78a313d0e171ffceaa587d9748362553838` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `bb94aa14ebf2bb0c1455954352a382e5972b3a33b1cbc7164510e9f03ebd245f` | Met |
| video | finished file that lasts to the returned tap (147.7 s) | 152.2 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `9e239b6a8979a40476b854f81ee6630f7faac7b98d7a0e3cfa6a5a6d418738c3` | Met |

Part 3, `part3-7a`, 2027-01-01T12:42:20Z to 2027-01-01T12:47:21Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 348676221, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|January 2, 2027, above:January 2, 2027|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 348676221=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|January 2, 2027=True, above:January 2, 2027|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `1d2e56cc51958f9dbed7b5afeeb3a3f6a13b707e72b55b7db98b1863e6d7149a` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `641c7296609b1925d98ca6bca2576cf2393c26679f6607993854359f09ff40ec` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings � 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings � 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `fd592a8ac846e0c219c028d66ae5cd2acf43ac7aa9ec1970469134370112d948` | Met |
| draft | above:Property|1 Rimu Road 348676221, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348676221=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `eb021df54ac9476d8599b6414fb1e347c416374ac50060e880a3492ff65e931e` | Met |
| list | seen:1 Rimu Road 348676221, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 348676221=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `d088694be859bbfd63da3e5e76ca0fa147f6a8e5e7d3d9f6a8dd8700f61852ac` | Met |
| video | finished file that lasts to the list tap (174.6 s) | 212.5 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `d7ca94b9ef7ede14deb364485541abc0c629539f6002967116387a9f7db90251` | Met |

Part 4, `part4-7a`, 2027-01-01T12:47:22Z to 2027-01-01T12:51:34Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings � 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings � 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `05259ae23114a0866bab3c16418bdbe49cbe386aa941cc90447c05a46bad119e` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `e44c32c0e0d386e0b51419671e01896e1d1c2567f74215debd114536182c9123` | Met |
| ok | seen:91 ratings � 8 photos missing, seen:Lounge 1/10 | seen:91 ratings � 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `2d1915ae164c3357bd032bb913e318959d6bec6637022c8d67fb43b20c3b610e` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `c6f925d44f16129c9b2e7322b5fe81e33831840e7e07eba60c74bf740c71be61` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `fe2b09c93fd3bc1339488a07150f45be42d641778333a60b4014925e84b58031` | Met |
| fair | seen:91 ratings � 9 photos � 1 note missing, seen:Lounge 0/10, seen:Fair � Photo needed � Note needed, seen:Saved on this device, no:Poor | seen:91 ratings � 9 photos � 1 note missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed � Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `0f7eb5c99088b9b0e64462e861974cc4c0bfa345a42f1ac8a0d23819d1f2ba38` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `0014ea59c1c700bd7f5d780694a9ee02dd3aaf4d77b8598a598e5b488f029118` | Met |
| kept | seen:91 ratings � 9 photos missing, seen:Lounge 0/10, seen:Fair � Photo needed, no:Fair � Photo needed � Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings � 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed=True, no:Fair � Photo needed � Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `d55b576cd52983523278082cf0007facecd8fe2aad379af89eb5bf3599501b14` | Met |
| left | above:Property|1 Rimu Road 348676221, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348676221=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `26f17577fee47afd3ceea06d394df2fa96b99426d5cfea9d45b21c9ef216d316` | Met |
| video | finished file that lasts to the left tap (150.6 s) | 155.5 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `cfbd6ac4e9c78bd24ff08544d95da5f5392c9d708c7ed20ddc0cd6222eca4af8` | Met |

Part 5, `part5-7a`, 2027-01-01T12:51:34Z to 2027-01-01T12:56:04Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `35b92fb92b24d7b18d825d4e2f2a9dd3e9a909221235691d48c8196f966bf12e` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `433909608664ecfb820ef88452402e396cd4af609c48f7ce7d74c40763dcc93e` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `1d9faee12097d8fb81017d786511cf6cc06de8ed0abb811d87a779d9fa13741d` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair � , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair � =True, seen:Note=True | place.png sha256 `897a0530ba820afea46b5cdeab0b8c79e9de86f37a1afce32a074ebdd7e13765` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair � , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair � =True, seen:Note=True | restored.png sha256 `3977e249c8fb52f4ab5b1820b27198ad33e3f593c54325fc85291ab2b3c2d535` | Met |
| end | above:Property|1 Rimu Road 348676221, seen:Continue inspection | above:Property|1 Rimu Road 348676221=True, seen:Continue inspection=True | end.png sha256 `37817ac15f8b8b03d2b41d6c6d7609dd619fceb1b22a730540741bb164eb0a7b` | Met |
| video | finished file that lasts to the end tap (156.1 s) | 167 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `bbaa1639292630a92adc3b40c83b3432aabd1b4f49f195df1bb94c6777c9ce03` | Met |

Part 6, `part6-7a`, 2027-01-01T12:56:05Z to 2027-01-01T13:01:15Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| needed | seen:90 ratings � 10 photos � 1 note missing, seen:Import photo | seen:90 ratings � 10 photos � 1 note missing=True, seen:Import photo=True | needed.png sha256 `d46bd507c430714a35bce1285796e5e9107b8e4693ea29bdea87f3d8be896e91` | Met |
| room-photo | no:Import room photo, no:Couldn, seen:Saved on this device | no:Import room photo=True, no:Couldn=True, seen:Saved on this device=True | room-photo.png sha256 `d136e012a43a5f99699403f942de77cd3b2ef9702345e549be4d7385a7f2f53c` | Met |
| used | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., seen:Try again | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, seen:Try again=True | used.png sha256 `a874cf439497ac15c901f0261fbf05f0f3f6ec6f1225e82394d61ebaa81dba11` | Met |
| scrolled | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., no:Doors & door furniture condition, seen:Overall kitchen & dining photo record | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, no:Doors & door furniture condition=True, seen:Overall kitchen & dining photo record=True | scrolled.png sha256 `bd7fb93c40c01e70a20f64bbe62d979dba95c22f19f9f752cb2ad60ad6b18fd0` | Met |
| given-up | no:Couldn, seen:Doors & door furniture condition, seen:Import photo, seen:90 ratings � 9 photos � 1 note missing | no:Couldn=True, seen:Doors & door furniture condition=True, seen:Import photo=True, seen:90 ratings � 9 photos � 1 note missing=True | given-up.png sha256 `610b742c180a1615559ae9a2adcab183ae69e7613c1963ec930de90930be3b56` | Met |
| item-photo | no:Import photo, no:Couldn, seen:Saved on this device | no:Import photo=True, no:Couldn=True, seen:Saved on this device=True | item-photo.png sha256 `6a2d66b3d46f5ddce2995734e686497040d84c77df76661347cba6ca377dc6d4` | Met |
| left | above:Property|1 Rimu Road 348676221, seen:Continue inspection | above:Property|1 Rimu Road 348676221=True, seen:Continue inspection=True | left.png sha256 `675b14a4d192191e9e755414bf8f467ff5ae4d7dff605c7bc9655c048c877a2f` | Met |
| video | finished file that lasts to the left tap (199 s) | 207.6 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `c6f6a42cdef75f3e83163d2466e6370f7c84609948800e1730464d8cbb60aba8` | Met |

Part 7, `part7-7a`, 2027-01-01T13:01:16Z to 2027-01-01T13:07:30Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| dock | seen:Review 92 missing items, seen:Previous room, no:Next room | seen:Review 92 missing items=True, seen:Previous room=True, no:Next room=True | dock.png sha256 `d793a2412a785419f44ce29d001151bd52df7f7419d6030876944c00be6a2791` | Met |
| review | seen:Lounge, seen:Walls & ceiling condition, seen:Photo needed, seen:Fix, seen:Review 92 missing items, no:Finish inspection | seen:Lounge=True, seen:Walls & ceiling condition=True, seen:Photo needed=True, seen:Fix=True, seen:Review 92 missing items=True, no:Finish inspection=True | review.png sha256 `aa04cffc894fa131d11a6a0f23598c5b19ec2cb9eb7e05bc47ddd6e3f08ce544` | Met |
| back | seen:Review 92 missing items | seen:Review 92 missing items=True | back.png sha256 `d793a2412a785419f44ce29d001151bd52df7f7419d6030876944c00be6a2791` | Met |
| end | seen:Overall hallway photo record, no:Blinds and curtains, seen:Import room photo, seen:Review 92 missing items | seen:Overall hallway photo record=True, no:Blinds and curtains=True, seen:Import room photo=True, seen:Review 92 missing items=True | end.png sha256 `e3ee3022b98a7abe07486357d4d2f475e18fec9091e991b6dbd9c69067be5944` | Met |
| far | seen:Sink & benchtops, no:Cupboards & drawers, seen:Previous room | seen:Sink & benchtops=True, no:Cupboards & drawers=True, seen:Previous room=True | far.png sha256 `87e65aee57d290a8a0fe069c3fd066b5e72dafbdc2f70665446b0ae96712886f` | Met |
| fix | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | fix.png sha256 `473b23e9b34b883377a391b3bf49bde705e9094193c71d31a4f3e4f6d4ee2462` | Met |
| first | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | first.png sha256 `ef0d29a1b165d35afb6f85a76a5222d4904e45620207e737aec40b6646cdf3d4` | Met |
| left | above:Property|1 Rimu Road 348676221, seen:Continue inspection | above:Property|1 Rimu Road 348676221=True, seen:Continue inspection=True | left.png sha256 `153dc153a0a84b28b51b9599bb637f32f0ff94696fc0b4ac225dae65abbe9a77` | Met |
| video | finished file that lasts to the left tap (284.6 s) | 293.8 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `90a53d5852d7506a89e7647d3748f39f08401d0ca90ab241b4659a16a891899a` | Met |

Part 8, `part8-7a`, 2027-01-01T13:07:30Z to 2027-01-01T13:12:22Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| ready | seen:92 of 92 items complete, seen:All required evidence captured, seen:Saved on this device, seen:1 item needs attention, no:Fix | seen:92 of 92 items complete=True, seen:All required evidence captured=True, seen:Saved on this device=True, seen:1 item needs attention=True, no:Fix=True | ready.png sha256 `987dc60b4bef092d69dd13f3071c7bef85f9722f61aeead197e33561103f9deb` | Met |
| ask | seen:Make this inspection read-only?, seen:The routine inspection of 1 Rimu Road 348676221 becomes read-only, seen:Finish inspection | seen:Make this inspection read-only?=True, seen:The routine inspection of 1 Rimu Road 348676221 becomes read-only=True, seen:Finish inspection=True | ask.png sha256 `9ddae68f1f6d743de7807752d112444fab053e2e4b58fcd308d7de454472a542` | Met |
| cancelled | seen:Finish inspection, no:Cancel | seen:Finish inspection=True, no:Cancel=True | cancelled.png sha256 `bf703056064ab671b4059c74825d36019ea0d96fc7440ed24406eba33685a4ed` | Met |
| finished | seen:Open property, no:Couldn, no:Finish inspection | seen:Open property=True, no:Couldn=True, no:Finish inspection=True | finished.png sha256 `ea0403a50476d38ada4700eac71067e22781777b3e5981e1421ad194b7db096b` | Met |
| report | seen:Report ready, seen:PDF, Medium quality, , no:Generate PDF, no:Couldn | seen:Report ready=True, seen:PDF, Medium quality, =True, no:Generate PDF=True, no:Couldn=True | report.png sha256 `77c0a42d4bc2bf708fd931d27239041878033ddba06f5f17439c88c16c27f67c` | Met |
| boundary | seen:A copy will leave MyInspection, seen:Select I understand, off:Open PDF, no:Share, no:Save | seen:A copy will leave MyInspection=True, seen:Select I understand=True, off:Open PDF=True, no:Share=True, no:Save=True | boundary.png sha256 `f58e5e6cef7d4331465247a1d8856087e46c948b94378cc1352d18cb9728e8b6` | Met |
| agreed | on:Open PDF, no:I understand, no:Select | on:Open PDF=True, no:I understand=True, no:Select=True | agreed.png sha256 `9ba4d76f5d0f01197bff3d723adde3dac53612ac157dcbf6ded3b68ee822821a` | Met |
| open | seen:Routine inspection 2, no:1 Rimu Road 348676221, no:Report ready | seen:Routine inspection 2=True, no:1 Rimu Road 348676221=True, no:Report ready=True | open.png sha256 `b8fab852b942a1f5c524a83f4cef9bb45d2378e5906ac9cad9941674a6b7c555` | Met |
| other | seen:Generate PDF, no:Report ready, no:A copy will leave | seen:Generate PDF=True, no:Report ready=True, no:A copy will leave=True | other.png sha256 `5fa31950ae666a94699a43ea6a84dcbd6edf6482c3370c4b5b335d1bb5db4383` | Met |
| property | seen:1 Rimu Road 348676221, seen:Start inspection, no:Continue inspection, once:Routine inspection | seen:1 Rimu Road 348676221=True, seen:Start inspection=True, no:Continue inspection=True, once:Routine inspection=True | property.png sha256 `8b297fd7bf98bb906fb896db8e73767b96a30d3bd2e6f2f8bb2d1ac6845f853f` | Met |
| sheet | seen:Generate PDF, seen:Close, no:Report ready | seen:Generate PDF=True, seen:Close=True, no:Report ready=True | sheet.png sha256 `59f3c824c45755cda800d5960f93c87be90a8ea1fd241a6fcf172a123a538df1` | Met |
| kept | seen:Report ready, no:Generate PDF | seen:Report ready=True, no:Generate PDF=True | kept.png sha256 `745d32c3a6fe32e8565cf66beb41a9827154110511017923b09b09f70dfe94af` | Met |
| ways | on:Open PDF, on:Share PDF, no:I understand | on:Open PDF=True, on:Share PDF=True, no:I understand=True | ways.png sha256 `797ee51e1368164e02cc71b1c74b189b36c848dd80087ed59fd1981e38de53b3` | Met |
| share | no:1 Rimu Road 348676221, no:Report actions | no:1 Rimu Road 348676221=True, no:Report actions=True | share.png sha256 `c073271b005489a55e108174d7197555e05a43f0bd731fc1d56c1e4a08eeb301` | Met |
| closed | seen:Routine inspection, no:Report actions | seen:Routine inspection=True, no:Report actions=True | closed.png sha256 `7e02f8c9896715c1e1f2d8062b6a71ee84dc104be14638b7b9e649d5534f1ace` | Met |
| video | finished file that lasts to the closed tap (203.6 s) | 212 s, recorder at closed alive, at the end gone, error:  | video.mp4 sha256 `d147263b8cdeb651bb6ddd66b670c5c137e628e323c71491199f397766113608` | Met |
