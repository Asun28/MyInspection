---
id: T3-REPORT-PAGE-OPEN
title: The user opens the report PDF in another app, after the page said that a copy leaves this app
status: todo
depends_on: [T3-REPORT-PAGE, T1-REPORT-COPY-PROVIDER, T3-REPORT-HAND-OFF-STATE, T3-REPORT-MAKING-BACK]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportActions.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportMaking.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/report/ReportActionsTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T3-REPORT-PAGE-OPEN.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n -i 'Copy boundary\\|will leave MyInspection\\|LocalLifecycleOwner' on 66d62dc33: NoticeScreens.kt draws the callout inline for Copy notice, and context/DESIGN.md holds its sentence. No page reads its lifecycle."
requirements:
  - R1. WHEN a report is ready, the page shall show the boundary callout, and Open PDF directly after it.
  - R2. WHILE the user has not acknowledged the callout, Open PDF shall be disabled, and the callout shall say how to turn it on.
  - R3. WHILE the app prepares a copy, the page shall say so, disable Open PDF and keep the choice of the audience.
  - R4. IF the page is not in front when the copy is ready, THEN no other app shall open. After the return the user can tap again.
  - R5. IF core does not give the report again, THEN the page shall show the text for this case, call the report ready no more, and offer Generate PDF. It shall make no report without a tap.
  - R6. WHEN the user comes back from the other app to the same report, Open PDF shall have the focus. In a new process the page shall make the report ready again without a tap.
  - R7. The page shall ask for a new acknowledgement for the other audience, for a report that it makes again and in a new process.
forbid:
  - Share PDF or Save PDF on the page, also disabled, or a loop over HandOff.entries
  - A text that says or suggests that a report was saved, sent or delivered, or that names a cause that the app did not find
  - A file, a path or an artifact in a composable, or a change to core
  - A change to a frozen path or to context/DESIGN.md, a new dependency or a new permission
  - Any use of the physical phone, adb kill-server, an adb device call without -s, another installed app, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Share, Save, and the question of the owner whether the page may show all three actions"
  - "A way back to the report after the user left the page. The sheet of the finished inspection comes next"
acceptance:
  - "A1 [R5] ReportActionsTest, a report that core refuses is not ready any more, and the page makes it again only after a tap - the state of the other audience stays (dod)."
  - "A2 [R1][R2][R3][R6] Attempt evidence holds the parts 1 to 8 of the flow on the candidate APK, part 8 directly after part 7: exit 0, every row Met. The row open shows page 1 of the report in the other app (reviewer-verified against the diff)."
  - "A3 [R4][R5][R6][R7] Attempt evidence holds the rows of section Device check, each Met or named as not possible with its reason (reviewer-verified against the diff)."
  - "A4 [R1][R4][R7] The first sentence of the callout is the one of context/DESIGN.md, and its other sentences are true with a default app and with a choice. The page gives the state RESUMED to handOffInFront, holds one HandOffState for each audience, and launches a coroutine on the main thread for each hand-off. Only the callout sets the agreement (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test and a ReportMaking.forget that does nothing. The test fails on its assertion of the state."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*" --tests "nz.myinspection.app.navigation.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:assembleDebug
dod_exit: 0
dod_assert: The tests of the named packages pass, and the debug app is built. A2 to A4 cover the composables.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail ReportActionsTest - forget does nothing; it drops both reports; a refused report has no action; the page makes a refused report again without a tap
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit, after confirming that the skill describes the merged code.
---

# T3-REPORT-PAGE-OPEN

## Decisions
- Open alone is a temporary part of `context/DESIGN.md`, lines 860 and 1172. Both name Save and Share, which are missing here. The question of the owner stays open: one action on this page, or all three.
- The callout: `A copy will leave MyInspection and may be stored by another app. The other app gets permission to read this copy for a limited time. It can keep its own copy after that.` Android can open a default app without a choice, so the text names none.
- Until the user agreed, the callout ends with `Select I understand to turn on Open PDF.`

## Device check
The image of the emulator has one app for a PDF: `com.google.android.apps.docs`. Android opens it without a question.
1. Run the parts 1 to 8 of the flow as section Device check of T3-REPORT-PAGE describes. Part 8 stops unless that app shows `page 1`, is the only app with a right to the copy, can only read, and loses the right after Back. Open PDF then has the focus.
2. Then do these rows by hand on emulator-5580.

| Row | Steps | Met when |
|---|---|---|
| picture | Look at the picture of the row open | It shows the first page of the tenant report, and a file name without an address |
| none | `pm disable-user --user 0 com.google.android.apps.docs`, then Open PDF. Then `pm enable` it, also after a failure | The page says that Android found no app |
| home | Open PDF, and Home while the page says Preparing | No app opens. After the return Open PDF is enabled |
| refused | With `run-as`, rename the PDF of the tenant report, then Open PDF. Then Generate PDF. Rename it back at the end | The text of `handOff`, no Report ready, and Generate PDF. Then Report not created with its reason |
| new process | Open PDF, Home, `am kill nz.myinspection.app`, check with `pidof`, open the task from the recent apps, Back | Report ready without a tap, and I understand is there again |

IF the copy is ready before Home, THEN name that row as not possible. A choice between two apps is not possible on this image.

## Order
- It runs beside no card that changes `AppHost.kt`, the flow or the skill.
- IF the owner lets the page show all three actions before this lane starts, THEN T3-REPORT-PAGE-OPEN-SHARE is registered in its place.
- The flow steps did not run yet. The lane may correct a step or a wait. It drops no row and weakens no check.
- Only the skill and the flow are meta-layer changes, so the lane runs selftest gates 1 and 7.

## Drafting evidence
2026-12-30 on 9345aca70, with the Kotlin compiler and TestNG.
- GREEN: the test passes, and the `dod_command` ends with exit 0. RED: with the stub of A5 it failed on the state.
- Mutants: 4 of 4 failed, and the control passed.
- Emulator, a test PDF from Download: the app showed `page 1`, held a right with mode 0x1, not persistable, and lost it after Back. The pattern of the flow reads that output.

## Size estimate
A prototype changes 95 lines by `git diff --numstat`, without the card file. Above 120 the lane stops and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- The `dod_command`, run from the card worktree root, ends with exit code 0, and every named test passes.

## Attempt evidence
The RED commit is `f2c4f3abd`. The code, the flow and the skill are in `445ecb187`. `d49885228` merges master. `4d50bc980` repairs a fault that the first device run showed. The later commits change only this card.
The size is 104 changed lines by `git diff --numstat` against master, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `ReportActionsTest` in the `dod_command` on `4d50bc980`: exit 0, 30 tests in 11 classes, 0 failed, 0 skipped | pass |
| A2 | The parts 1 to 8 below, one after the other under one lock, with the APK of `4d50bc980` | each exit 0, every row Met |
| A3 | The table of the device rows below, on the same APK, directly after part 8 | every row Met |
| A4 | `ReportActions.kt` holds the callout, and only its button sets `isAgreed` to true. `ReportScreen.kt` gives `lifecycle.currentState.isAtLeast(RESUMED)` to `handOffInFront`, holds `retain(audience) { HandOffState() }`, and launches each hand-off in the scope of the page. The first sentence stands in `context/DESIGN.md`, line 1311. The other sentences name no choice of an app | pass |
| A5 | The `dod_command` on `f2c4f3abd`: exit 1, 29 tests, 1 failed: `expected [[null, Generate PDF]] but found [[Ready(details=PDF), null]]` | RED on the state |

Mutants of `ReportMaking.kt`, one Gradle run on `445ecb187`, control green. The file did not change after that. Each fails `ReportActionsTest`: forget does nothing; forget drops both reports; a refused report has no action; `back` makes a refused report again; `forget` makes it again at once; `forget` clears `hasRun`.
Selftest gates 1 and 7 pass on `4d50bc980`.

What the lane changed in the draft:
- The focus of Open PDF belongs to one audience. In the draft it stayed set for the other one. The new report then lost the focus, and I understand gave none to Open PDF.
- The title takes the focus only before the first run. In the draft it took the focus from the choice of the audience after a refused report.
- On the emulator, the text `Preparing a copy of the report…` began below the visible part of the page. The page now scrolls to it.
- The test also taps Generate PDF after the refusal.

Guards that no unit test covers, because they stand in composables: the disabled Open PDF, the choice during a hand-off, the state RESUMED and the reset before a run. The rows below cover the first, the third and the fourth. No row taps the other audience while the app prepares a copy.

Device rows, serial emulator-5580, API 35, APK sha256 `dd9fb7a764dc5d3d775ffa04ccf6380f4638c0e716fbcf00b0506de004faec48`, 2026-12-29T13:55:20Z to 2026-12-29T14:02:20Z, driver exit 0, last line `job: 0 left`. They ran directly after part 8. For a new report, the script first set the inspection of part 8 back to a draft in the database of the emulator and removed its receipt.

| Row | Observed | Capture | Result |
|---|---|---|---|
| picture | Part 8, row open: page 1 of the tenant report, and the name `Routine inspection 2026…` without an address | open.png, part 8 | Met |
| right | While the PDF app is open: `com.google.android.apps.docs 0x1 global=0x0 persistable=0x0`, the only right to a copy. 0x1 is read only. Part 8 stops with an error unless this right ends after Back | output of part 8 | Met |
| none | `Android found no app for this PDF. Install an app that opens PDFs, and then try again.` has the focus. The PDF app is enabled again, and `pm list packages -e` shows it | none.png sha256 `40c5bf7a3869b419f242c1089b0b92fe28aae161df8d3e60edc117959e2fdecf` | Met |
| home | The video shows the whole text `Preparing a copy of the report…` and then the home screen. The folder of the copies went from 7 to 8 files behind the home screen. No app opened, and no app had a right. After the return Open PDF is enabled, without Preparing | home.png sha256 `dae7769748b40a7e750b826cd1f93cd26337729f0a806173823d35504eb3ad09`, video.mp4 sha256 `0dd5913fb97c5bb4ec6075617eeca7dfad950d615eb6270dec0cf7648619308f` | Met |
| other audience | After the agreement for the tenant report, the new landlord report has the focus and asks for I understand. Then Open PDF has the focus | output of the script | Met |
| new process | The process 3402 ended behind the PDF. From the recent apps and Back, the process 7293 shows Report ready with the focus, without a tap. The landlord choice is kept, and I understand is there again | new-process-callout.png sha256 `51271239469077686602c1c6681107d5b3105f03bd2d41365ed6d26dac04d241` | Met |
| refused | `The app couldn’t verify the report again, so no other app opened.` has the focus, with Generate PDF and without Report ready and Open PDF. Five seconds later there is still no run. Generate PDF then gives `Report not created` with `No report was created, because the app can’t use its record of an earlier report.` The PDF is renamed back | output of the script | Met |

A first form of the row home, on the APK of `445ecb187`, pressed Home after a screenshot. The copy was ready before that, so the PDF app opened. The copy takes less than a second here.

Part 1, `part1-2a`, 2026-12-29T13:12:43Z to 2026-12-29T13:17:38Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `1125eee8d2d66e60af03db8c0216a49b8036dcf5fcd6e06d7125611a25f96f4f` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `1b94b56a583be83d29ac099fe3ffb8fbca8f9d16a12f877bdebc39f21e467de6` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `b03a012c1b191d11fe98392d9b63b9815ca6def45bcf8ca077499ace915bbfa1` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `9c2a7c5c35d7c2b075ad6ccf116d73df46f383dd9cfa807ee040a5391dc1e861` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `9de33f83c2732f49bd2390c5188cab7c4f206eb83fa8a63edf823ee888c7d3b0` | Met |
| quality-Medium | above:Photo quality|New photo quality, seen:Medium, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Medium=True, no:Schedule=True, no:Settings=True | quality-Medium.png sha256 `ab380bc325003b4024ef27805fdaa24bf93b41a6e822153521ee6831b9b6c15b` | Met |
| left-Medium | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Medium.png sha256 `9d9ff405d83bd1cf5af11c77259c65d9cc1bf999456ee4714bfa4f047317970f` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `a165c3c27abd80157b0b091bb16892451e50f12c3cc08ee792aedc36d42f0508` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `13b34c7bb17ca586831cb9bbc25fb795b52d58e8238651c01a4e690658854c8c` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `a165c3c27abd80157b0b091bb16892451e50f12c3cc08ee792aedc36d42f0508` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `a165c3c27abd80157b0b091bb16892451e50f12c3cc08ee792aedc36d42f0508` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `165f0fe60b201be767d31d63ec7673d885a6b530b300b79c049cdbfa59cfd8bd` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `f0f6379d9d71b134fe11ed9bf303b95e36246cff0631f8bb9b394577e9a58fd4` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `e2b17897a95bb0aa7a590991700aaed4daa461af44ada6b3911037b7822293ff` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `fbba7808f65055dafd586d39ac98ac4592e50d6a29800dc25b87395fe5f74257` | Met |
| video | finished file that lasts to the step-3 tap (157.1 s) | 167.6 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `07359eb9210fe40938b7730d72ffccf3af514f19e756d5badb001d4946bd8986` | Met |

Part 2, `part2-2a`, 2026-12-29T13:17:39Z to 2026-12-29T13:22:17Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `60c305a9acab93141e8698b89f36e01d68467261e504ec6ea219c67c52ac56a8` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `9e33609c94c47a3669ea97d9c66f224dd8179d4ee322d14d0e9689ddac5fd701` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `5d8c2a848ccbc3f6759353d3ae05cb586a1b6afa695cee8dcb4eff9d33cf1d67` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `366e6928e32ced12d746f8f41ba5804108b642e58b1b43bcb403ffb9a16572a4` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `151455d49b161d42663d597430093b9ad99c217733fd2504018e560d934afd17` | Met |
| large | seen:1 Rimu Road 348933285, seen:Cancel, seen:Save property | seen:1 Rimu Road 348933285=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `b3bf116953923b440de4339bd3829031c9f35c5b5c6bb09cc2324f4a3fae4e75` | Met |
| saved | once:1 Rimu Road 348933285, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 348933285=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `e9683c0a619bbaf76b4cbbbcb6d4c40803927f709e2bdbe1431bda9835844447` | Met |
| hub | above:Property|1 Rimu Road 348933285, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 348933285=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `6ab2feace5e0e74b9266e587335c1345619c21e579268dbc89ec22f9ae209969` | Met |
| list | seen:1 Rimu Road 348933285, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 348933285=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `c6b39b812ec386090090202b75c28448975f2967e581ceeb68e6cbb60c4641be` | Met |
| schedule-row | seen:1 Rimu Road 348933285, no:Not available in this version, no:Open property | seen:1 Rimu Road 348933285=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `c07a79d4739194bfb9bf274b4069d27d404b06d38059f05a7e3ec35d2de5fc6f` | Met |
| opened | above:Property|1 Rimu Road 348933285, seen:Property, seen:1 Rimu Road 348933285, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 348933285=True, seen:Property=True, seen:1 Rimu Road 348933285=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `1f13f63eb265d89542062d937219408313cdc0a94f96c24f7bbfee66a437c413` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `031f0b856c47b8cc49143f8b41c7ee7a7193e0e6c2f4915188d560c362e0e172` | Met |
| video | finished file that lasts to the returned tap (164.5 s) | 170.3 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `d73cf7b8218d53f1830e8fc6f249ab3e2ed733f5a5b75caa1077b92f463963f9` | Met |

Part 3, `part3-2a`, 2026-12-29T13:22:19Z to 2026-12-29T13:27:29Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 348932994, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 30, 2026, above:December 30, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 348932994=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 30, 2026=True, above:December 30, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `0ec6eec0b7f765b1e911cbbf438fb826a5431e5cc39a2a6c1b7ceb040abf8b60` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `bda2901e24224bce3831637a8adfc8ecc66df961a8ff8fbc27ab9a6d725ea460` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings � 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings � 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `ec6097ff9aa9535ec963b1d1814c314924b8bf48097b968052e81f8953954dbb` | Met |
| draft | above:Property|1 Rimu Road 348932994, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348932994=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `4e0fc1236802ea04e3bdd9e7ffcb15af44621a83b877327bef6db9f7d3e254d6` | Met |
| list | seen:1 Rimu Road 348932994, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 348932994=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `030fe34b96cf631a5f1c6ec6b4944317e30b3094971d964830a74b36f747412d` | Met |
| video | finished file that lasts to the list tap (177.7 s) | 193.8 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `3990f8729f81fb7a84e41efa909ecbafccd9a6d57c3a75ebcd321b44c649d091` | Met |

Part 4, `part4-2a`, 2026-12-29T13:27:30Z to 2026-12-29T13:31:33Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings � 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings � 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `dc79ea5209fff99eaa60f410759f994d043ede7a848125b9e24bce31fe2f7676` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `68c30d2c04985a34fe001cf91a649d517616c9e3f464c048b4dfd1c90fdd4baf` | Met |
| ok | seen:91 ratings � 8 photos missing, seen:Lounge 1/10 | seen:91 ratings � 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `b88c21efd86b374364efcb321d7b5b944de9705ac50a3aa6a91f11136d4bb7a1` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `4b99288e1e086b791887f4ad2f2a82ce7eecc49522ffe54c3c3eb69401bfebbb` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `214a2782fb5577110980e83cb0eed63f941430f66f7a7839c4c3724ab1c49a29` | Met |
| fair | seen:91 ratings � 9 photos � 1 note missing, seen:Lounge 0/10, seen:Fair � Photo needed � Note needed, seen:Saved on this device, no:Poor | seen:91 ratings � 9 photos � 1 note missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed � Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `250c0e08c558506d14a2b7ea254fd84bde73d127a94e25960b75d6fd34aa5f83` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `b5cf7b527200f9f8f7e0ed402d11e8e9927ce15f6d0158bc721a445cf6d8e67e` | Met |
| kept | seen:91 ratings � 9 photos missing, seen:Lounge 0/10, seen:Fair � Photo needed, no:Fair � Photo needed � Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings � 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed=True, no:Fair � Photo needed � Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `0fb0dd3afed5d139b986cd5884bc1e6d674e222d3ef471fd9e37984df1d02430` | Met |
| left | above:Property|1 Rimu Road 348932994, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348932994=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `6495317e837a383a06ce005bad0f6795a85171389b25685147316b5fe4d08195` | Met |
| video | finished file that lasts to the left tap (146.4 s) | 151.2 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `fb07cceb59f577292ff486c3d117f784ae08e538f776d7788b23de43e5dd9d20` | Met |

Part 5, `part5-2a`, 2026-12-29T13:31:34Z to 2026-12-29T13:36:09Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `fb8718743987eae0259308f789fffe92299d7f887a9d699e86fc75fa577459a1` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `09331ce4d2fb6da3d773d5e29f9536aadcee72ab515e1a9b04640eda61ee2692` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `b5818f2cdcfa1576537a39f67069e96ba2d9743e014b7253cbb11d636594d843` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair � , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair � =True, seen:Note=True | place.png sha256 `9f02b9e5ab28cca9b4532734470427a5c9252f8b6077e48ff20bf97b3055d39d` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair � , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair � =True, seen:Note=True | restored.png sha256 `c60090a69abef2eec75567bc86006b2865f9aef44bcda2ea05f158128155b5e8` | Met |
| end | above:Property|1 Rimu Road 348932994, seen:Continue inspection | above:Property|1 Rimu Road 348932994=True, seen:Continue inspection=True | end.png sha256 `99af2969ab486a9cd1765d086db241db5e25fb58b00e44759bc4b1c1a81cc912` | Met |
| video | finished file that lasts to the end tap (167.6 s) | 181 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `fbc850437ab34fd185407e4d388864e93719f5b864f47470fae5e833bc90a304` | Met |

Part 6, `part6-2a`, 2026-12-29T13:36:10Z to 2026-12-29T13:42:14Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| needed | seen:90 ratings � 10 photos � 1 note missing, seen:Import photo | seen:90 ratings � 10 photos � 1 note missing=True, seen:Import photo=True | needed.png sha256 `09d5196dfc3f8793ac00f18f55b88432a33993d4010b41d3928875ccf5228c28` | Met |
| room-photo | no:Import room photo, no:Couldn, seen:Saved on this device | no:Import room photo=True, no:Couldn=True, seen:Saved on this device=True | room-photo.png sha256 `2f53a11ce8b2e9047718b4d4fedff4d90ba4b9578dd1299045f6754cb5c1b986` | Met |
| used | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., seen:Try again | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, seen:Try again=True | used.png sha256 `da550fabf29ec16afb450e9c7395d6bd0a5050fdc3b2230be7c6b316342b2144` | Met |
| scrolled | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., no:Doors & door furniture condition, seen:Overall kitchen & dining photo record | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, no:Doors & door furniture condition=True, seen:Overall kitchen & dining photo record=True | scrolled.png sha256 `79c393829af2ed97bd1027d0b006d9d3a2f50386a72c82cbbeba0f9331ce6c32` | Met |
| given-up | no:Couldn, seen:Doors & door furniture condition, seen:Import photo, seen:90 ratings � 9 photos � 1 note missing | no:Couldn=True, seen:Doors & door furniture condition=True, seen:Import photo=True, seen:90 ratings � 9 photos � 1 note missing=True | given-up.png sha256 `688385f2f0bfd9398cb4ae9fb9a92d595bc87134fb752459d6b46283b5a2d1a5` | Met |
| item-photo | no:Import photo, no:Couldn, seen:Saved on this device | no:Import photo=True, no:Couldn=True, seen:Saved on this device=True | item-photo.png sha256 `5a45ef6d06bbf4c3f32e564eb5bdc4688cad2d48fa5e7493d3fcaa6cdafbead7` | Met |
| left | above:Property|1 Rimu Road 348932994, seen:Continue inspection | above:Property|1 Rimu Road 348932994=True, seen:Continue inspection=True | left.png sha256 `97695dcb131ce6a69c5b6f5af2635d939a12f2b07b76034842a2c90ed8ca2c15` | Met |
| video | finished file that lasts to the left tap (233.1 s) | 246.4 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `4cca7cd33580fd8cd787fd9c6bbe0dbb6bb1d71fd0deebdadce803209444a619` | Met |

Part 7, `part7-2a`, 2026-12-29T13:42:15Z to 2026-12-29T13:50:11Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| dock | seen:Review 92 missing items, seen:Previous room, no:Next room | seen:Review 92 missing items=True, seen:Previous room=True, no:Next room=True | dock.png sha256 `a31782e0a1b4bffc60bd3cc221d58e54f7e554b107a656a2cb9b2992e314141b` | Met |
| review | seen:Lounge, seen:Walls & ceiling condition, seen:Photo needed, seen:Fix, seen:Review 92 missing items, no:Finish inspection | seen:Lounge=True, seen:Walls & ceiling condition=True, seen:Photo needed=True, seen:Fix=True, seen:Review 92 missing items=True, no:Finish inspection=True | review.png sha256 `23910ee96a06ebfe3d662cd2f972f484b516518bd5d386729024736e1147c495` | Met |
| back | seen:Review 92 missing items | seen:Review 92 missing items=True | back.png sha256 `a31782e0a1b4bffc60bd3cc221d58e54f7e554b107a656a2cb9b2992e314141b` | Met |
| end | seen:Overall hallway photo record, no:Blinds and curtains, seen:Import room photo, seen:Review 92 missing items | seen:Overall hallway photo record=True, no:Blinds and curtains=True, seen:Import room photo=True, seen:Review 92 missing items=True | end.png sha256 `2f57a45cdea6c6f6a1d123cb1f124092cb0b099c0546f0684733c7f704af777e` | Met |
| far | seen:Sink & benchtops, no:Cupboards & drawers, seen:Previous room | seen:Sink & benchtops=True, no:Cupboards & drawers=True, seen:Previous room=True | far.png sha256 `13092299db7b29afab112f182262d6caac49654f4c3d882931ee24c70d4781f6` | Met |
| fix | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | fix.png sha256 `01edcf5ae6d6e51c77c35234183007567b2923c05916858fd41baf2d9d4eb19e` | Met |
| first | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | first.png sha256 `8ef59a467bf4f4e6b24530be77b88e855f54f0faad784fb083e19d28a9607de2` | Met |
| left | above:Property|1 Rimu Road 348932994, seen:Continue inspection | above:Property|1 Rimu Road 348932994=True, seen:Continue inspection=True | left.png sha256 `72bc50c9c2abc7b0fd630e2bc570bfea35bb8dabb1b7fde53cbeb3c0eb550903` | Met |
| video | finished file that lasts to the left tap (357.4 s) | 366.9 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `facc99bd577275281222d3e03ee25480827dad8978e154f0d66f52782feae259` | Met |

Part 8, `part8-2a`, 2026-12-29T13:50:12Z to 2026-12-29T13:55:20Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| ready | seen:92 of 92 items complete, seen:All required evidence captured, seen:Saved on this device, seen:1 item needs attention, no:Fix | seen:92 of 92 items complete=True, seen:All required evidence captured=True, seen:Saved on this device=True, seen:1 item needs attention=True, no:Fix=True | ready.png sha256 `1c911d61a8ea5d0060be2e276c923b16325694ce881f04fac0fd384f41bbf966` | Met |
| ask | seen:Make this inspection read-only?, seen:The routine inspection of 1 Rimu Road 348932994 becomes read-only, seen:Finish inspection | seen:Make this inspection read-only?=True, seen:The routine inspection of 1 Rimu Road 348932994 becomes read-only=True, seen:Finish inspection=True | ask.png sha256 `d2b8e54c2e71cc82fb6b5fe2d28c3658153646bb4254263c0275221719ab9795` | Met |
| cancelled | seen:Finish inspection, no:Cancel | seen:Finish inspection=True, no:Cancel=True | cancelled.png sha256 `e68752187c3c70a184078c32e0b57c931f5db2be12c3d1621ba1cd809bddcd3b` | Met |
| finished | seen:Open property, no:Couldn, no:Finish inspection | seen:Open property=True, no:Couldn=True, no:Finish inspection=True | finished.png sha256 `a22e3401e0372d7b6ccda56ecd56f3be27864ad40db7db03954daef858fb6069` | Met |
| report | seen:Report ready, seen:PDF, Medium quality, , no:Generate PDF, no:Couldn | seen:Report ready=True, seen:PDF, Medium quality, =True, no:Generate PDF=True, no:Couldn=True | report.png sha256 `e33ec69c50b617492f08f62972f729733c55691c28f04d73873b9c8e2627da92` | Met |
| boundary | seen:A copy will leave MyInspection, seen:Select I understand, off:Open PDF, no:Share, no:Save | seen:A copy will leave MyInspection=True, seen:Select I understand=True, off:Open PDF=True, no:Share=True, no:Save=True | boundary.png sha256 `cfe80ac8003f46f275b766c73424ad6c7430ab51a2ec7e6a008354c4aac00257` | Met |
| agreed | on:Open PDF, no:I understand, no:Select | on:Open PDF=True, no:I understand=True, no:Select=True | agreed.png sha256 `a6a8a105a01940d5c9cd33fb641d3d83d6509b4484f7d459c11801639e0e7975` | Met |
| open | seen:Routine inspection 2, no:1 Rimu Road 348932994, no:Report ready | seen:Routine inspection 2=True, no:1 Rimu Road 348932994=True, no:Report ready=True | open.png sha256 `b9db656ac50ab949ac60b66426536754a155f7cbf7ae65a554c55685376553f4` | Met |
| other | seen:Generate PDF, no:Report ready, no:A copy will leave | seen:Generate PDF=True, no:Report ready=True, no:A copy will leave=True | other.png sha256 `4b3235545cf7e91bff07e32b983b4408716c12800f3dd16451a860af965e4fbd` | Met |
| property | seen:1 Rimu Road 348932994, no:Continue inspection | seen:1 Rimu Road 348932994=True, no:Continue inspection=True | property.png sha256 `00f845766071cff3c1081b0a080ca400ef993201b27367eaba33a6557e340ad6` | Met |
| video | finished file that lasts to the property tap (191.2 s) | 202.8 s, recorder at property alive, at the end gone, error:  | video.mp4 sha256 `f9be8e4912530ff46ffd9ddc7346f6b8588540e306f16c15dc8ed54ba5522622` | Met |
