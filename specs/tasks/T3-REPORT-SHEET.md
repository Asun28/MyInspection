---
id: T3-REPORT-SHEET
title: The page of a property lists its finished inspections, and a tap opens the sheet with the reports and Open PDF
status: todo
depends_on: [T3-REPORT-PAGE-OPEN, T3-REPORT-SHEET-STATE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertyHubScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/FinishedInspection.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/PropertiesStateTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T3-REPORT-SHEET.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n 'ReportScreen(\\|PropertyHubScreen(\\|ModalBottomSheet(' on 9465a1abc, android/app/src/main: AppHost.kt is the one caller of both screens. CaptureScreen.kt has the two sheets of the app."
requirements:
  - R1. The page of a property shall show the section Past inspections with one row for each finished inspection, the newest first, with its type, date and time. IF there is none, THEN it shall say No finalized inspections yet.
  - R2. WHEN the user taps a row, the app shall open the sheet REPORT_ACTION_SHEET over the page. The title Report actions shall have the first focus, also when a report or a result is there already.
  - R3. The sheet shall show the same inspection, audiences, states, callout and Open PDF as the report page, by the same code.
  - R4. WHEN the sheet closes, its row shall have the focus. IF that row is gone, THEN the next row that is there shall have it, else the nearest one before it, else the heading Past inspections.
  - R5. WHEN the user opens the sheet of an inspection again in the same process, it shall show a run that goes on, or how a run or hand-off ended.
  - R6. IF the sheet closes while the app prepares a copy, THEN no other app shall open.
  - R7. In a new process the sheet that was open shall be open again, and the return from the other app shall reach it.
  - R8. IF the sheet cannot read the inspection, THEN the title shall stand and have the first focus, and the error, Try again and Close shall follow it.
forbid:
  - A report page that a row opens, or a second form of the report page or of its state
  - Past inspections from a read other than readHub: the others leave the list empty
  - Share PDF, Save PDF or Export another, also disabled
  - A text that says that a report was saved, sent or delivered
  - A change to core, to a frozen path or to context/DESIGN.md, a new dependency or a new permission
  - Any use of the physical phone, adb kill-server, an adb device call without -s, another installed app, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Share (T3-REPORT-SHEET-SHARE), Save (T3-REPORT-SHEET-SAVE), Export another, HTML and another quality"
  - "A label that tells a stored report from a new one. Core has no read for it"
  - "The focus after the report page closes (T3-REPORT-PAGE-ROW)"
acceptance:
  - "A1 [R4] PropertiesStateTest, the order of the focus after the sheet closes (dod)."
  - "A2 [R1][R2][R3][R4][R5] Attempt evidence holds the parts 1 to 8 of the flow on the candidate APK, part 8 directly after part 7: exit 0, every row Met (reviewer-verified against the diff)."
  - "A3 [R4][R5][R6][R7][R8] Attempt evidence holds the rows of section Device check, each Met or named as not possible with its reason (reviewer-verified against the diff)."
  - "A4 [R3][R4][R7][R8] The page and the sheet call one ReportScreen. ReportPages stands in AppHost, above both. The page saves the id of the open sheet and its rows for a new process. Only focusedRow chooses the row. The title of the sheet stands outside of the read (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test and a focusedRow that gives only the closed row. The test fails on its first assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*" --tests "nz.myinspection.app.feature.property.*" --tests "nz.myinspection.app.navigation.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:assembleDebug
dod_exit: 0
dod_assert: The tests of the named packages pass, and the debug app is built. A2 to A4 cover the composables.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail PropertiesStateTest - a row that is gone gets the focus; the first row before and not the nearest; the rows before come first
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit.
---

# T3-REPORT-SHEET

## Decisions
- `context/DESIGN.md`, lines 826 and 1039: a finalized row opens the sheet, not a report page. Lines 1089 and 1160 give the first focus and the order of R4.
- `isSheet` of `ReportScreen` changes the title, its place, the first focus and the last button, `Close`.
- No path of the app deletes a finished inspection today. Only `discardDraft` of `Inspection.sq` sets `deleted_at` of an inspection, and it needs the status DRAFT. No statement deletes a property. `RestoreSwap` replaces the database only at the start of a process, and no code asks for it yet. So A1 proves the order of R4. The page reads its rows when it opens.
- Without a known report the sheet has Generate PDF. Core then gives a stored one again.

## Device check
Run the parts 1 to 8 of the flow as section Device check of T3-REPORT-PAGE describes. It also covers T3-REPORT-SHEET-STATE, which merged without it. Then do these rows by hand on emulator-5580.

| Row | Steps | Met when |
|---|---|---|
| empty | Open a property without a finished inspection | No finalized inspections yet |
| run | On the sheet, choose the landlord report, Generate PDF, close the sheet, open it again | Generating report or Report ready, without a tap, and the title has the focus |
| Back | Close the sheet with system Back, and with a swipe down | The row has the focus both times |
| closed | I understand, Open PDF, and Close while the sheet says Preparing | No other app opens |
| new process | Open PDF on the sheet, Home, `am kill nz.myinspection.app`, check with `pidof`, open the task from the recent apps, Back | The sheet is open, with Report ready without a tap and I understand |
| unread | On the page of a property with one finished inspection, run the statement with `1`, tap the row, run it with `NULL`, Try again | First R8. Then the sheet shows the inspection, and the title has the focus |
| gone | Run it with `1`, tap the row, make a new process as above, Close, and run it with `NULL` | In the new process R8. After Close, Past inspections has the focus, and no row is there |
| home | Open PDF on the sheet, and Home while it says Preparing | No other app opens |

The statement runs with `run-as nz.myinspection.app sqlite3 databases/myinspection.db`, as in the flow: `UPDATE inspection SET deleted_at = 1 WHERE id = '<its id>'`. IF the copy is ready too soon for closed and home, THEN name them as not possible.

## Order
- It runs beside no card that changes `AppHost.kt`, the flow or the skill. T5-BACKUP-PAGE runs after the report cards (decision of 2027-01-01).
- No flow step or hand row ran yet. The lane may correct a step or a wait, but drops no row and weakens no check. It runs selftest gates 1 and 7.

## Drafting evidence
2026-12-30 on 60d667d75.
- GREEN: the `dod_command` ends with exit 0 on all four drafts, after T5-BACKUP-PAGE. RED: with the stub of A5 the test failed. Mutants: 3 of 3 failed.

## Size estimate
A prototype changes 97 lines, without the card file. Above 120 the lane stops.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- The `dod_command`, run from the card worktree root, ends with exit code 0, and every named test passes.

## Attempt evidence
The RED commit is `b86da1496`. The code, the flow and the skill are in `81052e764`. R3 decision 1 found that the PDF app could still open between the tap on Close and the next frame. `4f834d2e4` repairs it. `b2a9c33c0` corrects one step of part 8. The other commits change only this card.
The size is 105 changed lines by `git diff --numstat` against master, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `PropertiesStateTest` in the `dod_command` on `4f834d2e4`: exit 0, 50 tests in 15 classes, 0 failed, 0 skipped | pass |
| A2 | The parts 1 to 8 below, with the APK of `4f834d2e4`, 1 and 2 in the first chain, and 3 to 8 without a break in the last one | each exit 0, every row Met |
| A3 | The table of the device rows below, on the same APK, directly after this part 8 | every row Met |
| A4 | `AppHost.kt` holds one `ReportPages` and one function `report`, which calls `ReportScreen` for the page and for the sheet. `PropertyHubScreen.kt` saves the id of the open sheet with the ids of its rows, and only `focusedRow` chooses the row. In `ReportScreen.kt` the title Report actions stands before the texts that need the read | pass |
| A5 | The `dod_command` on `b86da1496`: exit 1, 50 tests, 1 failed: `expected [[b, d, null]] but found [[b, null, null]]`, the first assertion | RED |

Mutants of `focusedRow`, with a green control. Each of the three forms of the field hygiene fails `PropertiesStateTest`. They ran on `81052e764`, and the file and its test did not change after that.

What the lane changed in the draft:
- After Back or a swipe the sheet still moves for a moment, and its content is still there. A copy that is ready in that moment opened the other app in the draft. `ReportSheet` now gives its content a function that is false from the begin of the close, and the hand-off asks it.
- A second call of the close, such as a tap on Close during that movement, lost the row that gets the focus. The close now keeps the sheet that it closes.
- Close now cancels the scope of the hand-off before it asks the page to remove the sheet (R3 decision 1). `ReportHandOffTest` already proves that a hand-off with a cancelled scope starts no app, also when the copy is ready.

Guards in composables have no unit test. The device rows show the title, the focus and the restore. The row closed with Back shows a Back while the app prepares a copy. No run hit the exact moment in which the copy is ready while the sheet still moves, and none made a second call of the close. Both are proven by reading only.

Device rows, serial emulator-5580, API 35, APK sha256 `1202f93f02f498977c3484bd468c43305ef36cbc01263e1f75f90072a4874918`, run `rowsr5a`, driver exit 0 at 2027-01-01T05:28:25Z, last line `job: 0 left`. The video is video.mp4 sha256 `e186cf60d73aee5460a4df23715c44eb5b75bac3abf8db1e76986f39eecc04cf`. The PNG hashes stand in the output of the run.

| Row | Observed | Capture | Result |
|---|---|---|---|
| empty | `No finalized inspections yet` under Past inspections, and no row | empty.png | Met |
| run | Close directly after Generate PDF: the row has the focus. The sheet opened again shows Report ready without a tap, and the title has the focus. The run took about a second, so Generating did not show | run.png, run-ready.png | Met |
| Back | After system Back and after the swipe down, the row has the focus | back.png, swipe.png | Met |
| closed | The video shows `Preparing a copy of the report…` at 246.63 s and the page with the focused row at 246.83 s. The folder of the copies went from 18 to 19 files. Six seconds later the app is on top, and no app has a right to a copy | closed.png, video | Met |
| closed with Back, added by the lane | The same with system Back, at 313.46 s and 313.66 s, from 20 to 21 files | closed-back.png, video | Met |
| new process | Process 3438 ended behind the PDF. After the recent apps and Back, process 9808 shows the sheet with Report ready, without a tap. I understand is there, and Open PDF is off. After Close the row has the focus | new-process.png, new-process-callout.png | Met |
| unread | The title, the error, Try again and Close stand in this order, and the title has the focus. After Try again the sheet shows the inspection, and the title has the focus | unread.png, unread-again.png | Met |
| gone | Process 11155 shows the open sheet with the error, and the title has the focus. After Close, Past inspections has the focus, and no row is there | gone.png, gone-closed.png | Met |
| home | The copy came behind the home screen, from 16 to 17 files. No app opened, and no app has a right. After the return the sheet is there with Open PDF enabled | home.png, video | Met |

For closed, closed with Back and home, a first try without load showed nothing: the copy was ready before the tap or key had an effect, so the PDF app opened. The video shows that the sheet had not begun to close. The counted tries keep the processor of the emulator busy.
All rows also passed before the repair, on the APK of `81052e764`, in the run `rowsca`.

Runs that did not end with exit 0:

| Run | Why | After it |
|---|---|---|
| `rows1a`, before the repair | The row script tapped the choice that was already chosen, which takes no tap | The script reads the choice |
| `rowsba`, before the repair | The row script took a try with an open PDF app as a closed sheet | The script checks that the sheet is gone |
| `part8-2a` | `the other app does not show page 1`, but its picture shows page 1. The PDF app first names that node `page 1`, and then gives it the text of the page. The first dump came after that | `b2a9c33c0`: the step takes both names, and the text must hold ` · 1/`, the printed number of page 1. On the dump of the failed run it finds exactly one node, of the PDF app |
| `part6-3a` | The photo picker was not there after the tap on Import photo. The dump shows the page of the room. This card does not change that page | A new chain from part 3 |
| `part8-4a` | The page did not show Continue inspection. The video is black, so the display was off | The start script of the lane wakes the display until the flow begins, and a new chain ran from part 3 |

Selftest gates 1 and 7 pass on `b2a9c33c0`.

Part 1, `part1-2a`, 2027-01-01T03:23:17Z to 2027-01-01T03:26:25Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `7e2ce5725a75e6b2d6af484d61c2df64e01c748f5677ff65c6ed0f28a2eaa173` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `3dc82ca35cd2117c34c2ded09d4408e8d13317b3b000374dde9c8a769940d675` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `83b1cf477a160e45d543ef54f6b8a1052bde50d819a58e4035bb7a2b756cff4a` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `c8a71082ea59ae746f8a840bf1a958108e1b6b27c1b4b81251ef8008bf733c6d` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `4ba5a47a98b6d364f819d66589ddcc1a4883f917803e10a61ec338853f9b2655` | Met |
| quality-Medium | above:Photo quality|New photo quality, seen:Medium, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Medium=True, no:Schedule=True, no:Settings=True | quality-Medium.png sha256 `8e3da83c9f83618df01b6f27ef9604e83bbb5a5afaecf19a3058c244453cf99f` | Met |
| left-Medium | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Medium.png sha256 `affc7c6e2ac48fe65122f4200f692dd61a60c7b97f3df2287b74b99428b5bfd8` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `f2964a2de346747e6fb7c0442031ead75d7baf4cb667566a42ac88db07570e4c` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `c56dcf055c58d361d64f5ca21d4907a3d715094ec8a2a759898bbbd8224a4194` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `f2964a2de346747e6fb7c0442031ead75d7baf4cb667566a42ac88db07570e4c` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `f2964a2de346747e6fb7c0442031ead75d7baf4cb667566a42ac88db07570e4c` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `925dcd8bb32278f37d5097e3d50915f54ba3b3efd266c246735b03a9ed660e6e` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `925dcd8bb32278f37d5097e3d50915f54ba3b3efd266c246735b03a9ed660e6e` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `7ac5b08f91102ba75429cb85319a54ec9272d60dab594978632f97e5189e0c29` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `8f0c22f350c0ade8b894138c7c14a11da0798edbce3661c0f7922eb047734b19` | Met |
| video | finished file that lasts to the step-3 tap (119.3 s) | 127.7 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `98b0089ba5346fa55ed8f164182604c3fa0fdf00aa21921d375bea93b1954895` | Met |

Part 2, `part2-2a`, 2027-01-01T03:26:25Z to 2027-01-01T03:29:39Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `a2b8e41ba87172de9c43708438830478ef06c74c1ef8f383f664efb27b6311a5` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `ac8670f8a94760a05201e853b456b8b294dcf67f1b455418a1f0e8c1ca1bc4f4` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `a002b690b5f2e038c7f612675706468f892e5fcfff320053cc30061aa4d9d145` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `ec7160e12b279fa2532e2ffe86f405dfb159d98c99dbd732d74af51835484ea2` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `ddf9a890cf74452f586e3e99fad525cb8eee876cc387612933cb68e936355dc0` | Met |
| large | seen:1 Rimu Road 348709601, seen:Cancel, seen:Save property | seen:1 Rimu Road 348709601=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `0b89b4754e1d57b3c7b8eecbb7a5111c826e6e61581f2f889f28991de36524b5` | Met |
| saved | once:1 Rimu Road 348709601, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 348709601=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `5d7f77a5aaace2904b866aacb4ff5cc7068861a4539354653886c731ce86a326` | Met |
| hub | above:Property|1 Rimu Road 348709601, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 348709601=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `0486b415f14c3acbaf8bc580869f82d5e81898bf1d359e2942474d3f0cd921da` | Met |
| list | seen:1 Rimu Road 348709601, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 348709601=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `992dd55287abc0115f8595ba5f465f2e4697bd45a712b3a5da99d6c75b34ac06` | Met |
| schedule-row | seen:1 Rimu Road 348709601, no:Not available in this version, no:Open property | seen:1 Rimu Road 348709601=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `f5c13fd094a79b27df402e61d1fed64c2352cb4363b8f34c3e6d78d93bd7a7e9` | Met |
| opened | above:Property|1 Rimu Road 348709601, seen:Property, seen:1 Rimu Road 348709601, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 348709601=True, seen:Property=True, seen:1 Rimu Road 348709601=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `0486b415f14c3acbaf8bc580869f82d5e81898bf1d359e2942474d3f0cd921da` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `992dd55287abc0115f8595ba5f465f2e4697bd45a712b3a5da99d6c75b34ac06` | Met |
| video | finished file that lasts to the returned tap (126.8 s) | 131.1 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `7ec7fe6729f4ebd14649a65bc6f4bba00dd93082187869b25b9a2a7188521673` | Met |

Part 3, `part3-5a`, 2027-01-01T04:48:23Z to 2027-01-01T04:52:51Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 348704647, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|January 1, 2027, above:January 1, 2027|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 348704647=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|January 1, 2027=True, above:January 1, 2027|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `a0b2cccf49dd2baecbc36daa32e3490ea766e5ad09dcf444fcae61a61604403e` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `7a294ff1c7438a1cf2afe2b5c2fa78ca3b429ff7703798db368f0d8f75476461` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings � 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings � 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `b509aaa2584dbb6feb7660a9ff2b9f2c06822a1ae0504330cfce184a4323c6ca` | Met |
| draft | above:Property|1 Rimu Road 348704647, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348704647=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `937cdc9b77bc9f8289dafb6e00a276818314dd748ea9fc95ce6fa049ad41b7a5` | Met |
| list | seen:1 Rimu Road 348704647, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 348704647=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `68ce3d4ac3651d6c6328bd824ab5aa7ff3c4491add2022f3db52245fc845f8b3` | Met |
| video | finished file that lasts to the list tap (147.6 s) | 169.4 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `813c1afb6007b7862c98e79f1755b43b3aacd86a14ae68d3afa33b179d8f97b8` | Met |

Part 4, `part4-5a`, 2027-01-01T04:52:52Z to 2027-01-01T04:56:50Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings � 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings � 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `0d3bf5d82795040dd2be268d1d38e72a8106f05f952581375b9ebb5f98e1677b` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `c164cefb2e79b71dacaca1acb82e7eb0d706e466be21a8b5ebdb1085f9ef5622` | Met |
| ok | seen:91 ratings � 8 photos missing, seen:Lounge 1/10 | seen:91 ratings � 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `b1ffdd18ddbdc874ed46ec9ff14031a83e7ce3fb0fa80a6b0dca08239a6cdb0c` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `9e625883df2b76481b2cdcb41d78315e9a137096a893130dab1d0c76bf7ef36b` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `b1ffdd18ddbdc874ed46ec9ff14031a83e7ce3fb0fa80a6b0dca08239a6cdb0c` | Met |
| fair | seen:91 ratings � 9 photos � 1 note missing, seen:Lounge 0/10, seen:Fair � Photo needed � Note needed, seen:Saved on this device, no:Poor | seen:91 ratings � 9 photos � 1 note missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed � Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `6d410257619a1e2221d22aaf5b15cba71b78956ffe0086cfed91ab7e49f0318a` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `662e079bb08ebac35ecb78c5ba6b61f182a1a764f24acf6ffa87a4ff589e5edf` | Met |
| kept | seen:91 ratings � 9 photos missing, seen:Lounge 0/10, seen:Fair � Photo needed, no:Fair � Photo needed � Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings � 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed=True, no:Fair � Photo needed � Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `55e86edbfda05697f3e4c50200deef77971af44b11603bb881d95f54d96df995` | Met |
| left | above:Property|1 Rimu Road 348704647, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348704647=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `523240e9d6c1497223bdad79ae75488e68b5c6bd1b31aa0d0e025a15536d28df` | Met |
| video | finished file that lasts to the left tap (145.4 s) | 149.8 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `51b373bbe945a8dcadf4683fa94bc04e506c4128f0b0b911d452b5a243478a19` | Met |

Part 5, `part5-5a`, 2027-01-01T04:56:51Z to 2027-01-01T05:01:32Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `767de77866be1e9319d431b3c2300d08bfb38d8d642fbcce42e9e9093e43217d` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `880ddfa81760ae22c0f72771da2c90c2dd6af5becf1caa29994aad4e878b7dff` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `f3ab603fd182d2cbd7cc51ab36b3ee69141f68e1b722fc420f1b77f1c555f91c` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair � , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair � =True, seen:Note=True | place.png sha256 `c64400ccfe7b62bdf6ae000f57ae0c3b58f3f3addd09e723b9e52e64e57bb5c3` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair � , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair � =True, seen:Note=True | restored.png sha256 `737f1b1959216cb673ce915a6eaac168ee46c3b60d8f611a74bf98ab1d0e02d0` | Met |
| end | above:Property|1 Rimu Road 348704647, seen:Continue inspection | above:Property|1 Rimu Road 348704647=True, seen:Continue inspection=True | end.png sha256 `e096752671f63696ddce59024b9c24056cf41f96a9493af07c92a71cdba0dda6` | Met |
| video | finished file that lasts to the end tap (163.8 s) | 173.2 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `f9ec0be5b60c07f961185cb4b353a3eb447f7ebb7a4e40759c3ccc09fdf266c6` | Met |

Part 6, `part6-5a`, 2027-01-01T05:01:33Z to 2027-01-01T05:06:24Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| needed | seen:90 ratings � 10 photos � 1 note missing, seen:Import photo | seen:90 ratings � 10 photos � 1 note missing=True, seen:Import photo=True | needed.png sha256 `5f988c10ebfe0836338a9569fdc73eb1e8e76bb1fa11f84a06745e9263f79015` | Met |
| room-photo | no:Import room photo, no:Couldn, seen:Saved on this device | no:Import room photo=True, no:Couldn=True, seen:Saved on this device=True | room-photo.png sha256 `e33a9a54e9506b18746840ef4ab456dd5c102ff9122975eb111164aaa84460f0` | Met |
| used | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., seen:Try again | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, seen:Try again=True | used.png sha256 `698102fecfe329cac5a7946b566875a43a4ac9d8e156739126051def52dac697` | Met |
| scrolled | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., no:Doors & door furniture condition, seen:Overall kitchen & dining photo record | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, no:Doors & door furniture condition=True, seen:Overall kitchen & dining photo record=True | scrolled.png sha256 `20b81867f00448c1b181ea65b253e1f3d8bcbdde2fa74411d9b1ee9c61c64bca` | Met |
| given-up | no:Couldn, seen:Doors & door furniture condition, seen:Import photo, seen:90 ratings � 9 photos � 1 note missing | no:Couldn=True, seen:Doors & door furniture condition=True, seen:Import photo=True, seen:90 ratings � 9 photos � 1 note missing=True | given-up.png sha256 `1ebce9f2c7ec5cf63abde95c45012f4a3a49f586302ca0bde4419812da84658d` | Met |
| item-photo | no:Import photo, no:Couldn, seen:Saved on this device | no:Import photo=True, no:Couldn=True, seen:Saved on this device=True | item-photo.png sha256 `5aeee11c4608e604c149b4ac37eaefb868c04fa5631ccc80f761b05e287f12dd` | Met |
| left | above:Property|1 Rimu Road 348704647, seen:Continue inspection | above:Property|1 Rimu Road 348704647=True, seen:Continue inspection=True | left.png sha256 `2caba6c1ff0fc9cc308409db29536b2e8ab8ffcf147f8f7016dcd1bc83ce2539` | Met |
| video | finished file that lasts to the left tap (194 s) | 203.5 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `1219b4d2379de5aa1cbd7bffe9d6ee63fd0a5ac4583abbd842386270ca4251c9` | Met |

Part 7, `part7-5a`, 2027-01-01T05:06:25Z to 2027-01-01T05:12:59Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| dock | seen:Review 92 missing items, seen:Previous room, no:Next room | seen:Review 92 missing items=True, seen:Previous room=True, no:Next room=True | dock.png sha256 `b2bf89bbfcfd160d06899face45ac6c810c3a17ab9f32438636db8f8d0c11bcf` | Met |
| review | seen:Lounge, seen:Walls & ceiling condition, seen:Photo needed, seen:Fix, seen:Review 92 missing items, no:Finish inspection | seen:Lounge=True, seen:Walls & ceiling condition=True, seen:Photo needed=True, seen:Fix=True, seen:Review 92 missing items=True, no:Finish inspection=True | review.png sha256 `8b814a81222478b44f30f886d45c0ad3ab8c105498236aaee64bf8d6269d59e9` | Met |
| back | seen:Review 92 missing items | seen:Review 92 missing items=True | back.png sha256 `6c84f18bc56790277d3b3df677b351eb7d20902e2367e9b7ea2f2fb6978a47db` | Met |
| end | seen:Overall hallway photo record, no:Blinds and curtains, seen:Import room photo, seen:Review 92 missing items | seen:Overall hallway photo record=True, no:Blinds and curtains=True, seen:Import room photo=True, seen:Review 92 missing items=True | end.png sha256 `3ca86e60844eb89b6306e08ec1e573eabcb27bb25f944508b3203f4595a761a7` | Met |
| far | seen:Sink & benchtops, no:Cupboards & drawers, seen:Previous room | seen:Sink & benchtops=True, no:Cupboards & drawers=True, seen:Previous room=True | far.png sha256 `94e1effe24e7fc5f69cf3e3908304bf0230790a90cd35cde68023127c8e8bf53` | Met |
| fix | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | fix.png sha256 `5f2f46f319946597b5ae91f71482e7ea8443edf7efdfb4b95d41499eadf8cac9` | Met |
| first | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | first.png sha256 `c3c4f914141ee169c62cb908198c16d351c1384f74b78152893b1f4ef0100d50` | Met |
| left | above:Property|1 Rimu Road 348704647, seen:Continue inspection | above:Property|1 Rimu Road 348704647=True, seen:Continue inspection=True | left.png sha256 `3df30ee83683c503a20d6378328d3def431bf4e93261706b73262b6bce4011fa` | Met |
| video | finished file that lasts to the left tap (299.9 s) | 309.6 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `f028b42c55030306f9b014fd65653091d8102b87ec180ffba07a37aeeb9d51d2` | Met |

Part 8, `part8-5a`, 2027-01-01T05:13:00Z to 2027-01-01T05:18:55Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| ready | seen:92 of 92 items complete, seen:All required evidence captured, seen:Saved on this device, seen:1 item needs attention, no:Fix | seen:92 of 92 items complete=True, seen:All required evidence captured=True, seen:Saved on this device=True, seen:1 item needs attention=True, no:Fix=True | ready.png sha256 `4bb7aa295b60953c2f6f31cbbd39bcade175d7ce3b1483ff09dfb06f532afefa` | Met |
| ask | seen:Make this inspection read-only?, seen:The routine inspection of 1 Rimu Road 348704647 becomes read-only, seen:Finish inspection | seen:Make this inspection read-only?=True, seen:The routine inspection of 1 Rimu Road 348704647 becomes read-only=True, seen:Finish inspection=True | ask.png sha256 `524da73287f1d551dbbcdc30b0d55831ea0d8b8ea402622e941fdeadfde19665` | Met |
| cancelled | seen:Finish inspection, no:Cancel | seen:Finish inspection=True, no:Cancel=True | cancelled.png sha256 `fc80740e8a92d9d3b1f243897e4df40c1514ca06b6c0fe724e3a688f68e15044` | Met |
| finished | seen:Open property, no:Couldn, no:Finish inspection | seen:Open property=True, no:Couldn=True, no:Finish inspection=True | finished.png sha256 `f754790a484c06135fedff54cb0e5b62d576261ba7c5f2c7c42c6581d0609d24` | Met |
| report | seen:Report ready, seen:PDF, Medium quality, , no:Generate PDF, no:Couldn | seen:Report ready=True, seen:PDF, Medium quality, =True, no:Generate PDF=True, no:Couldn=True | report.png sha256 `a96e94900809c35ea7f80b924f2195a76e545bbe2ccbcd435416c21656c2ad0b` | Met |
| boundary | seen:A copy will leave MyInspection, seen:Select I understand, off:Open PDF, no:Share, no:Save | seen:A copy will leave MyInspection=True, seen:Select I understand=True, off:Open PDF=True, no:Share=True, no:Save=True | boundary.png sha256 `6669e6afd252c81ea9d9cca80fda6bbb2eec751815ebe9d5debbc8b384730883` | Met |
| agreed | on:Open PDF, no:I understand, no:Select | on:Open PDF=True, no:I understand=True, no:Select=True | agreed.png sha256 `639e8cbda8b4844b7bf03731233556e741683615aca46196d46b3a1fad6cae02` | Met |
| open | seen:Routine inspection 2, no:1 Rimu Road 348704647, no:Report ready | seen:Routine inspection 2=True, no:1 Rimu Road 348704647=True, no:Report ready=True | open.png sha256 `3d3f53ea19fc85dfd0d3513ef0515cb096522a8df12411960b339cf0be02771a` | Met |
| other | seen:Generate PDF, no:Report ready, no:A copy will leave | seen:Generate PDF=True, no:Report ready=True, no:A copy will leave=True | other.png sha256 `9e72fe3be9e2add6a8b89ce9830152be29b1ea8d79f636b046cb288dc5d49c0a` | Met |
| property | seen:1 Rimu Road 348704647, seen:Start inspection, no:Continue inspection, once:Routine inspection | seen:1 Rimu Road 348704647=True, seen:Start inspection=True, no:Continue inspection=True, once:Routine inspection=True | property.png sha256 `13d4f13945b2ce15625bdf725de3435b112c62b9ddae470f914fdbdd2e6787b1` | Met |
| sheet | seen:Generate PDF, seen:Close, no:Report ready | seen:Generate PDF=True, seen:Close=True, no:Report ready=True | sheet.png sha256 `bdbcd4280cb68d0be2ca87fced99fe9599c26a694e4521311514b9ff2a24db05` | Met |
| kept | seen:Report ready, no:Generate PDF | seen:Report ready=True, no:Generate PDF=True | kept.png sha256 `16557da14c524868794fbd7ac23d7ec558b80acaf9fec69e2cc86ba1d24f6b1a` | Met |
| closed | seen:Routine inspection, no:Report actions | seen:Routine inspection=True, no:Report actions=True | closed.png sha256 `41dcf6627eaa6859d22439ccfff1638486acc955e9849ddfe616bff7dec67068` | Met |
| video | finished file that lasts to the closed tap (244.8 s) | 254.3 s, recorder at closed alive, at the end gone, error:  | video.mp4 sha256 `cd5e6bde9195903dae634e01e203fc0524900f0a8d1a8e29512cc6bc1c1ffcc1` | Met |
