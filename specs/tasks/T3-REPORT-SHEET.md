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
The RED commit is `b86da1496`. The code, the flow and the skill are in `81052e764`. The later commits change only this card.
The size is 103 changed lines by `git diff --numstat` against master, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `PropertiesStateTest` in the `dod_command` on `81052e764`: exit 0, 50 tests in 15 classes, 0 failed, 0 skipped | pass |
| A2 | The parts 1 to 8 below, one after the other under one lock, with the APK of `81052e764` | each exit 0, every row Met |
| A3 | The table of the device rows below, on the same APK and the inspection of this part 8 | every row Met |
| A4 | `AppHost.kt` holds one `ReportPages` and one function `report`, which calls `ReportScreen` for the page and for the sheet. `PropertyHubScreen.kt` saves the id of the open sheet with the ids of its rows, and only `focusedRow` chooses the row. In `ReportScreen.kt` the title Report actions stands before the texts that need the read | pass |
| A5 | The `dod_command` on `b86da1496`: exit 1, 50 tests, 1 failed: `expected [[b, d, null]] but found [[b, null, null]]`, the first assertion | RED |

Mutants of `focusedRow`, with a green control. Each of the three forms of the field hygiene fails `PropertiesStateTest`.

What the lane changed in the draft:
- After Back or a swipe the sheet still moves for a moment, and its content is still there. A copy that is ready in that moment opened the other app in the draft. `ReportSheet` now gives its content a function that is false from the begin of the close, and the hand-off asks it.
- A second call of the close, such as a tap on Close during that movement, lost the row that gets the focus. The close now keeps the sheet that it closes.

Guards in composables have no unit test. The device rows show the title, the focus and the restore. The row closed with Back shows a Back while the app prepares a copy. No run hit the exact moment in which the copy is ready while the sheet still moves, and none made a second call of the close. Both are proven by reading only.

Device rows, serial emulator-5580, API 35, APK sha256 `bdeca86b213166ecfa1c8dafb65cc6fb3298d0cd1498515ad047f762b802b607`, run `rowsca`, driver exit 0 at 2027-01-01T03:17:21Z, last line `job: 0 left`. The video is video.mp4 sha256 `985752bb9241e3b541164f648aa2f2c2134720bfabf30a8c2bc8b66da9ab418d`. The PNG hashes stand in the output of the run.

| Row | Observed | Capture | Result |
|---|---|---|---|
| empty | `No finalized inspections yet` under Past inspections, and no row | empty.png | Met |
| run | Close directly after Generate PDF: the row has the focus. The sheet opened again shows Report ready without a tap, and the title has the focus. The run had ended before the sheet opened again, so Generating did not show | run.png, run-ready.png | Met |
| Back | After system Back and after the swipe down, the row has the focus | back.png, swipe.png | Met |
| closed | The video shows `Preparing a copy of the report…` at 216.68 s and the page with the focused row at 216.71 s. The folder of the copies went from 9 to 10 files. Six seconds later the app is on top, and no app has a right to a copy | closed.png, video | Met |
| closed with Back, added by the lane | The same with system Back, at 279.85 s and 280.24 s, from 11 to 12 files | closed-back.png, video | Met |
| new process | Process 3388 ended behind the PDF. After the recent apps and Back, process 9643 shows the sheet with Report ready, without a tap. I understand is there, and Open PDF is off. After Close the row has the focus | new-process.png, new-process-callout.png | Met |
| unread | The title, the error, Try again and Close stand in this order, and the title has the focus. After Try again the sheet shows the inspection, and the title has the focus | unread.png, unread-again.png | Met |
| gone | Process 10967 shows the open sheet with the error, and the title has the focus. After Close, Past inspections has the focus, and no row is there | gone.png, gone-closed.png | Met |
| home | The copy came behind the home screen, from 7 to 8 files. No app opened, and no app has a right. After the return the sheet is there with Open PDF enabled | home.png, video | Met |

For closed, closed with Back and home, a first try without load showed nothing: the copy was ready before the tap or key had an effect, so the PDF app opened. The video shows that the sheet had not begun to close. The counted tries keep the processor of the emulator busy.
Two earlier runs of the row script stopped. In `rows1a` the script tapped the choice that was already chosen, which takes no tap. In `rowsba` it took a try with an open PDF app as a closed sheet. The script now checks that the sheet is gone, and `rowsca` ran all rows from the start. `rowsba` made the first landlord report. There too the run had ended before the sheet opened again.

Part 1, `part1-1a`, 2027-01-01T02:26:09Z to 2027-01-01T02:30:18Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `806ef6975796ed13e762b2d0a8d1164fa934913750b476bc110d6abe5da05364` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `159d328c103753b4b539d26fd0760b5e1ae236e4cf27387d5b729173ec6c8730` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `7b9f5f57330b1c4959e04f50667032c4815217bd176c71d45e0fb537dee9acbb` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `a129bcfa1b3e35646b332e7427fd2e6fa71680ca6b5d317e6bd7d234bc692448` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `26a3861a85ade0ddc338513315d63229fc1f77dc612c030179d0851ad1579f85` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `79ad61d99d509cda4dbf9397dad6d2eb760f6accdd2adb61930cf5f0ce305742` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `26a3861a85ade0ddc338513315d63229fc1f77dc612c030179d0851ad1579f85` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `79dde97319fd5c4dfa6af2b716c5bde857239971d62be4e962273adec4e2b0f1` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `f1533a95b961e997e282687f4370cec2f3e209a7df6cb0d8b78e56a7b5ddecaf` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `a8438248fd15deeee0468c8e625df26bf2cb3a07a601119505239dac90de6013` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `a8438248fd15deeee0468c8e625df26bf2cb3a07a601119505239dac90de6013` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `435107cc4004216dbcac2dfaf2fec25d2f70aa83ea1902eeea24868894d812bb` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `384a8ab583b205feca9493aeb5c1bb93459cc1f4bc3597ddea0fb7d1d185a9fb` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `d4d735823b04e73acb538c17cce3b048d62e4457e52dcb0d5a05d5a1a37c6cf9` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `db0748310bd18e1caee73227061418c0e5eefe1c9c25cc2147e66fc91ccc6cc5` | Met |
| video | finished file that lasts to the step-3 tap (155.6 s) | 163.8 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `4030d5ef9906b409f3d12d29bdac8ba3dea3f8345bd6d320219b21d5c1407686` | Met |

Part 2, `part2-1a`, 2027-01-01T02:30:18Z to 2027-01-01T02:33:51Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `11e6011b0bbac933b0bf6354d87ca6895c95b1b115ea6728a38a4187a0d3dd82` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `ed635df8c9ce95d21b89facdd284626d800884218df358b1fab7eb3efdfffd0d` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `57ed93148606105ec9190d199c03aa0a1b3df6699bf771b08f662aac0ce5cf7b` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `8860d86be6ef6d8dac56ab95dfc26c17cb765c11adc48c07e552271e37e91a06` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `271fa801eff56ae434af2ea6b63c0a060faa85d56ea5ff07f164aef1c194541c` | Met |
| large | seen:1 Rimu Road 348712966, seen:Cancel, seen:Save property | seen:1 Rimu Road 348712966=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `695a7018950d12160df53583b7e748c91da37891bae15db5eb6d22127dd55c06` | Met |
| saved | once:1 Rimu Road 348712966, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 348712966=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `76812dcce8e6f522dfc3244f272e3db2aa5c00d21ea3599ea0ab55a19a984133` | Met |
| hub | above:Property|1 Rimu Road 348712966, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 348712966=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `3ca24dc9cecda637937830c1e8ce61f512f94101cb4d2a09208a5b0531ad0325` | Met |
| list | seen:1 Rimu Road 348712966, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 348712966=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `8fb6393ce851db6428befa62ec722358bec04147a1e9547e8e934017fbd2d121` | Met |
| schedule-row | seen:1 Rimu Road 348712966, no:Not available in this version, no:Open property | seen:1 Rimu Road 348712966=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `9be89a3d9007e9ff9db47b523f578e617146cd106f962c60e96a8ee1a308b579` | Met |
| opened | above:Property|1 Rimu Road 348712966, seen:Property, seen:1 Rimu Road 348712966, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 348712966=True, seen:Property=True, seen:1 Rimu Road 348712966=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `3ca24dc9cecda637937830c1e8ce61f512f94101cb4d2a09208a5b0531ad0325` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `8fb6393ce851db6428befa62ec722358bec04147a1e9547e8e934017fbd2d121` | Met |
| video | finished file that lasts to the returned tap (141.5 s) | 146 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `0bd22acba30e51a88548b72fc209eff8196197932e04945c68f0ed4098d48384` | Met |

Part 3, `part3-1a`, 2027-01-01T02:33:53Z to 2027-01-01T02:38:05Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 348712745, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|January 1, 2027, above:January 1, 2027|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 348712745=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|January 1, 2027=True, above:January 1, 2027|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `086c629ba6d525f7ad3e9d385a431cb7dd468994b05f822cfa3c99e70e7f4c14` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `0f253130acae9cc81a31399a38f881c3034ca8fbe929297d86908629362ab7b2` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings � 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings � 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `497317e1e9fa416dbfdcea137f3336811c763b718b48d9b69d8b12a27287f75d` | Met |
| draft | above:Property|1 Rimu Road 348712745, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348712745=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `bd895c29868e43a289799cf0b75a293030e177c74681aae94044b495ca7b2080` | Met |
| list | seen:1 Rimu Road 348712745, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 348712745=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `55d89558a498f308b6635c9cd8be7a0cf7969b41c3f5dae008c40877cec814e0` | Met |
| video | finished file that lasts to the list tap (163.5 s) | 180.4 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `a6103e52bedb4f0ae6424a3620c064904fcce657efd9d9548cb94e61bdf4828f` | Met |

Part 4, `part4-1a`, 2027-01-01T02:38:08Z to 2027-01-01T02:41:30Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings � 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings � 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `e7d268da58ec36f9b3179cdb0666258c97607d1e712d3da62704e0a45866259d` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `31e1c3995d62b5c18b020556c436aeeb82fd939abb24a97a3411cc56905e483c` | Met |
| ok | seen:91 ratings � 8 photos missing, seen:Lounge 1/10 | seen:91 ratings � 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `8ad7428bb6b4fe2f39ba5ed8876894675788888f586c7e98ca5d46227eb1061f` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `1adc3941b2be5f5d0bbcd91c783f879dc1cfe53736b6011b48709814eebd447a` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `8ad7428bb6b4fe2f39ba5ed8876894675788888f586c7e98ca5d46227eb1061f` | Met |
| fair | seen:91 ratings � 9 photos � 1 note missing, seen:Lounge 0/10, seen:Fair � Photo needed � Note needed, seen:Saved on this device, no:Poor | seen:91 ratings � 9 photos � 1 note missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed � Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `fcb3c90a9a7fa27839d0d9d81b0aa7b391901eb6a9f991d67dc0b2190c80556d` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `a9409658ad3dc08059028db917951c28e91e284357d901b4c445e89003ddcce7` | Met |
| kept | seen:91 ratings � 9 photos missing, seen:Lounge 0/10, seen:Fair � Photo needed, no:Fair � Photo needed � Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings � 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed=True, no:Fair � Photo needed � Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `6b249f53069c644ae3ed38be8402e34467fb52023b5d1f434fe1f0bfb1f27518` | Met |
| left | above:Property|1 Rimu Road 348712745, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348712745=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `afa3707b4d1b7c8df7615263f141f17707654f05a66879a396090a39daaa70fd` | Met |
| video | finished file that lasts to the left tap (128.5 s) | 133.2 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `abf648a70d81ca63d1b46905ebe845cc2a0d31ee177a6a7a79fc74216e36985e` | Met |

Part 5, `part5-1a`, 2027-01-01T02:41:30Z to 2027-01-01T02:44:57Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `2f5fb3010d6ce4ed99daec9eed28761e7f4e8a2303bb70761f31ef0b1f1358de` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `54e9679bc4307a6d050e610b39ce59346a9cb63770445da16c155bdbf9735e0a` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `e95d94036fd80dbb8669ba6c02b729878b8b8450eec9d61bead77436c835b763` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair � , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair � =True, seen:Note=True | place.png sha256 `79763b9bed83b5f5290f1fd0189c9f116d9869cb3f099c781c6893937d453f9e` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair � , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair � =True, seen:Note=True | restored.png sha256 `79763b9bed83b5f5290f1fd0189c9f116d9869cb3f099c781c6893937d453f9e` | Met |
| end | above:Property|1 Rimu Road 348712745, seen:Continue inspection | above:Property|1 Rimu Road 348712745=True, seen:Continue inspection=True | end.png sha256 `daf20116b9c575f319f2e306705d43c2fd225926df1926e0d60839add8b9ba6a` | Met |
| video | finished file that lasts to the end tap (131.6 s) | 140.5 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `3169f3a9cbb2364fa34f32d5150bf6e53ac419e5ac1f25176a6ff1609417c71c` | Met |

Part 6, `part6-1a`, 2027-01-01T02:44:58Z to 2027-01-01T02:49:10Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| needed | seen:90 ratings � 10 photos � 1 note missing, seen:Import photo | seen:90 ratings � 10 photos � 1 note missing=True, seen:Import photo=True | needed.png sha256 `0c2a9b502bd923cfce67d7fe49381f7cc68bfbadb466ee7ddccd30346b632738` | Met |
| room-photo | no:Import room photo, no:Couldn, seen:Saved on this device | no:Import room photo=True, no:Couldn=True, seen:Saved on this device=True | room-photo.png sha256 `1a016b67ab0f367539dd9c2e5f8e8ece823ec34c6ab973d4bbcf5a754019f3cc` | Met |
| used | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., seen:Try again | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, seen:Try again=True | used.png sha256 `a8a4878dc1562037a860703c1a924360ae95e8417f9e4c54dcb3943403d3ce5f` | Met |
| scrolled | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., no:Doors & door furniture condition, seen:Overall kitchen & dining photo record | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, no:Doors & door furniture condition=True, seen:Overall kitchen & dining photo record=True | scrolled.png sha256 `f5ca07f8ce9d7c9ec54e68b28c56e3a5c992ffba2240c7af624ba143f10544c8` | Met |
| given-up | no:Couldn, seen:Doors & door furniture condition, seen:Import photo, seen:90 ratings � 9 photos � 1 note missing | no:Couldn=True, seen:Doors & door furniture condition=True, seen:Import photo=True, seen:90 ratings � 9 photos � 1 note missing=True | given-up.png sha256 `ed7cebf68890d54b077ac93b023105cff31e45c18eaf033a1f55db791c4a9e32` | Met |
| item-photo | no:Import photo, no:Couldn, seen:Saved on this device | no:Import photo=True, no:Couldn=True, seen:Saved on this device=True | item-photo.png sha256 `7f9e14ef2530d1bb9fee610564499c26d5883fa334356150924a312ce8c6af09` | Met |
| left | above:Property|1 Rimu Road 348712745, seen:Continue inspection | above:Property|1 Rimu Road 348712745=True, seen:Continue inspection=True | left.png sha256 `b484eee51eec64b85b1c571aebcd3c889d6c316295f0e0558ff2a304e417f5e1` | Met |
| video | finished file that lasts to the left tap (166.8 s) | 175.3 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `4e271e89f58ad998d742be3d93882d30ebde1221d255b01fb634bc3c1a460e22` | Met |

Part 7, `part7-1a`, 2027-01-01T02:49:10Z to 2027-01-01T02:55:05Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| dock | seen:Review 92 missing items, seen:Previous room, no:Next room | seen:Review 92 missing items=True, seen:Previous room=True, no:Next room=True | dock.png sha256 `f1d67e096f7abc1f134751d340afc24d7085c64ac0051dfe26be19fc150f88f3` | Met |
| review | seen:Lounge, seen:Walls & ceiling condition, seen:Photo needed, seen:Fix, seen:Review 92 missing items, no:Finish inspection | seen:Lounge=True, seen:Walls & ceiling condition=True, seen:Photo needed=True, seen:Fix=True, seen:Review 92 missing items=True, no:Finish inspection=True | review.png sha256 `09229c4f9753c4f0a51bed30a29856b90fba75921989a0b8bfc9e605e043471c` | Met |
| back | seen:Review 92 missing items | seen:Review 92 missing items=True | back.png sha256 `f1d67e096f7abc1f134751d340afc24d7085c64ac0051dfe26be19fc150f88f3` | Met |
| end | seen:Overall hallway photo record, no:Blinds and curtains, seen:Import room photo, seen:Review 92 missing items | seen:Overall hallway photo record=True, no:Blinds and curtains=True, seen:Import room photo=True, seen:Review 92 missing items=True | end.png sha256 `f86a605dbae8f1fc1f188241b4c252bc197fd3fddbf5c9299be59770debbfb4d` | Met |
| far | seen:Sink & benchtops, no:Cupboards & drawers, seen:Previous room | seen:Sink & benchtops=True, no:Cupboards & drawers=True, seen:Previous room=True | far.png sha256 `c1967f13053d00b0e859953c9de37088df3073878b185ba03d56b86f8e84ea25` | Met |
| fix | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | fix.png sha256 `262994790f5106f936535e92904c1fc0569bd16428ff70ceb52924b162d17516` | Met |
| first | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | first.png sha256 `e4595f244e7a5c2bce0dc35f819dc89d6b39dbcfb0bdf3727e2bc9d4de74faf9` | Met |
| left | above:Property|1 Rimu Road 348712745, seen:Continue inspection | above:Property|1 Rimu Road 348712745=True, seen:Continue inspection=True | left.png sha256 `3a2fdfa6388e0dc6fa421142c763123ad66bf9a448c7dbb14eba7ee39e9fa5c5` | Met |
| video | finished file that lasts to the left tap (278.2 s) | 286.9 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `a60af2db0c2263b120b025b033ea2c622ff581398084acf0a550af429fabefa3` | Met |

Part 8, `part8-1a`, 2027-01-01T02:55:05Z to 2027-01-01T02:59:30Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| ready | seen:92 of 92 items complete, seen:All required evidence captured, seen:Saved on this device, seen:1 item needs attention, no:Fix | seen:92 of 92 items complete=True, seen:All required evidence captured=True, seen:Saved on this device=True, seen:1 item needs attention=True, no:Fix=True | ready.png sha256 `a0619f2582add8cac9ca22c86fa5a5b17de73a6857c22f235d6ef6e75dae9109` | Met |
| ask | seen:Make this inspection read-only?, seen:The routine inspection of 1 Rimu Road 348712745 becomes read-only, seen:Finish inspection | seen:Make this inspection read-only?=True, seen:The routine inspection of 1 Rimu Road 348712745 becomes read-only=True, seen:Finish inspection=True | ask.png sha256 `849f5a6661b52fe127c264afd946982f4e0df18603e9cd16bedd697c88378bab` | Met |
| cancelled | seen:Finish inspection, no:Cancel | seen:Finish inspection=True, no:Cancel=True | cancelled.png sha256 `082cd3af3b0b0d7c6622d985d2df48e56031d7cb8373d68398f0918176ff8a6a` | Met |
| finished | seen:Open property, no:Couldn, no:Finish inspection | seen:Open property=True, no:Couldn=True, no:Finish inspection=True | finished.png sha256 `14ba15f5b8eb06fd871aa34112ffb12a77e81165a3ecee9e2db30f542385d45d` | Met |
| report | seen:Report ready, seen:PDF, Medium quality, , no:Generate PDF, no:Couldn | seen:Report ready=True, seen:PDF, Medium quality, =True, no:Generate PDF=True, no:Couldn=True | report.png sha256 `5fe4ab47bbb0f4076843a6743196fbadb852d70e30619ec68dddf163fbcb6d10` | Met |
| boundary | seen:A copy will leave MyInspection, seen:Select I understand, off:Open PDF, no:Share, no:Save | seen:A copy will leave MyInspection=True, seen:Select I understand=True, off:Open PDF=True, no:Share=True, no:Save=True | boundary.png sha256 `e5255e303db4e8b4315e94e9e204723e4a13f8ffd5726fe8fa53d968649d013c` | Met |
| agreed | on:Open PDF, no:I understand, no:Select | on:Open PDF=True, no:I understand=True, no:Select=True | agreed.png sha256 `2e6041ab67cb669e22849ef5586f2de2aad1a565d993bbe368cbd458c97dd780` | Met |
| open | seen:Routine inspection 2, no:1 Rimu Road 348712745, no:Report ready | seen:Routine inspection 2=True, no:1 Rimu Road 348712745=True, no:Report ready=True | open.png sha256 `8ba313363b1474254b30443c9793fda33b4e08117c33c588ece7e96fffd78a9c` | Met |
| other | seen:Generate PDF, no:Report ready, no:A copy will leave | seen:Generate PDF=True, no:Report ready=True, no:A copy will leave=True | other.png sha256 `91fe517bbd67e9fb9c4d0a2ca949d958070cafb74cf3b880bfa5fda294d7d0d7` | Met |
| property | seen:1 Rimu Road 348712745, seen:Start inspection, no:Continue inspection, once:Routine inspection | seen:1 Rimu Road 348712745=True, seen:Start inspection=True, no:Continue inspection=True, once:Routine inspection=True | property.png sha256 `043d7bf0ca30a02af0a57af8f736a1caf2938b8dffec6d5991da23b461e8af64` | Met |
| sheet | seen:Generate PDF, seen:Close, no:Report ready | seen:Generate PDF=True, seen:Close=True, no:Report ready=True | sheet.png sha256 `7d2459a0f1f27725d83e3b644f437eeb45ad1dfbda4ca01a61fdb19d37151be4` | Met |
| kept | seen:Report ready, no:Generate PDF | seen:Report ready=True, no:Generate PDF=True | kept.png sha256 `41f328c8f8312187926fdbf3160b677cd51d93a87d91a0d02c9c57141f9d29f4` | Met |
| closed | seen:Routine inspection, no:Report actions | seen:Routine inspection=True, no:Report actions=True | closed.png sha256 `7eb674ecfb352daf4e2b2f443879f31148129830dd22aa7e6245609308ee9001` | Met |
| video | finished file that lasts to the closed tap (189.7 s) | 198.3 s, recorder at closed alive, at the end gone, error:  | video.mp4 sha256 `c94d27e1230c8437bff786f11ad5932b2e6ebcedffd57a023c772dbe20217117` | Met |
