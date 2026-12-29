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
The RED commit is `f2c4f3abd`. The first code, the flow and the skill are in `445ecb187`. `4d50bc980` repairs a text that the first device run showed cut off. R3 decision 1 found that the page lost the state of one audience when the user chose the other one. `c97d83229` keeps the state of both in `ReportPage`, which master already had. The later commits change only this card.
The size is 114 changed lines by `git diff --numstat` against master, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `ReportActionsTest` in the `dod_command` on `c97d83229`: exit 0, 31 tests in 11 classes, 0 failed, 0 skipped | pass |
| A2 | The parts 1 to 8 below, one after the other under one lock, with the APK of `c97d83229` | each exit 0, every row Met |
| A3 | The table of the device rows below, on the same APK, directly after part 8 | every row Met |
| A4 | `ReportActions.kt` holds the callout, and only its button sets `isAgreed` to true. `ReportScreen.kt` gives `lifecycle.currentState.isAtLeast(RESUMED)` to `handOffInFront`, retains one `ReportPage` with one `HandOffState` for each audience, and launches each hand-off in the scope of the page. The first sentence stands in `context/DESIGN.md`, line 1311. The other sentences name no choice of an app | pass |
| A5 | The `dod_command` on `f2c4f3abd`: exit 1, 29 tests, 1 failed: `expected [[null, Generate PDF]] but found [[Ready(details=PDF), null]]` | RED on the state |

The second test of `ReportActionsTest` came with the repair. It holds that the choice of the other audience and back keeps the agreement and the message. It drives `ReportPage`, not the composable. The row other audience shows the page itself.

Mutants, each run with a green control. Each fails `ReportActionsTest`.
- `ReportMaking.kt`, run on `445ecb187`, and the file and its test did not change after that: forget does nothing; forget drops both reports; a refused report has no action; `back` makes a refused report again; `forget` makes it again at once; `forget` clears `hasRun`.
- `ReportPages.kt`, run on `c97d83229`: a new state at each choice, which is the fault of R3 decision 1; one state for both audiences.

Selftest gates 1 and 7 pass on `4d50bc980`. The flow and the skill did not change after that.

What the lane changed in the draft:
- The focus of Open PDF belongs to one audience. In the draft it stayed set for the other one. The new report then lost the focus, and I understand gave none to Open PDF.
- The title takes the focus only before the first run. In the draft it took the focus from the choice of the audience after a refused report.
- On the emulator, the text `Preparing a copy of the report…` began below the visible part of the page. The page now scrolls to it.

A tap on the other audience while the app prepares a copy does nothing, as during Generate PDF. The choice, the copy and the hand-off stay with the first audience. The row tap while preparing shows it.
Guards in composables have no unit test: the disabled Open PDF, the choice during a hand-off, the state RESUMED and the reset before a run. The device rows cover them.

Device rows, serial emulator-5580, API 35, APK sha256 `c5123c9d0b7a768672bfe5b0039d0b877ca3d673f2bb9f9c480915cf4b1b7d6f`, 2026-12-29T15:28:24Z to 2026-12-29T15:36:57Z, driver exit 0, last line `job: 0 left`. They ran directly after part 8. For a new report, the script first set the inspection of part 8 back to a draft in the database of the emulator and removed its receipt.

| Row | Observed | Capture | Result |
|---|---|---|---|
| picture | Part 8, row open: page 1 of the tenant report, and the name `Routine inspection 2026…` without an address | open.png, part 8 | Met |
| right | While the PDF app is open: `com.google.android.apps.docs 0x1 global=0x0 persistable=0x0`, the only right to a copy. 0x1 is read only. Part 8 stops with an error unless this right ends after Back | output of the row new process | Met |
| none | `Android found no app for this PDF. Install an app that opens PDFs, and then try again.` has the focus. The PDF app is enabled again, and `pm list packages -e` shows it | none.png sha256 `6a857af63d1ad9e6b4ba7336a79ae69c4fa1cde852127dbc7ff1c6105187fbf5` | Met |
| home | The video shows the whole text `Preparing a copy of the report…` and then the home screen. The folder of the copies went from 11 to 12 files behind the home screen. No app opened, and no app had a right. After the return Open PDF is enabled, without Preparing | home.png sha256 `19b853e204943491a12be2f1b5d7a9948d5abad60906f39511b1866608b66aff`, video.mp4 sha256 `8bbf7b6ffc05f2733a82c2174bf67509e56f92f47ed8d2f6414552a1554f4d31` | Met |
| tap while preparing | The script taps Open PDF and then Landlord report. In the video the mark of the second touch begins while `Preparing a copy of the report…` shows. The choice stays Tenant report, and the PDF app opens `Routine inspection 2026-12-30, tenant report.pdf`. After Back the choice is still Tenant report | the same video, second 162 to 164 | Met |
| other audience | After the agreement for the tenant report, the new landlord report has the focus and asks for I understand. Then Open PDF has the focus. Back at the tenant report, its agreement and its message are there without a tap. At the landlord report the agreement is there too | kept-agreement.png sha256 `accada7750c9c14dcf033abc9351559eb0b11e6982fbb9de25228367e10cf4cd` | Met |
| new process | The process 3407 ended behind the PDF. From the recent apps and Back, the process 8566 shows Report ready with the focus, without a tap. The landlord choice is kept, and I understand is there again | new-process-callout.png sha256 `0ab5448964918f4f1f21bad331cde4395e1151509a10a05b3980f19e8bb6b44b` | Met |
| refused | `The app couldn’t verify the report again, so no other app opened.` has the focus, with Generate PDF and without Report ready and Open PDF. Five seconds later there is still no run. Generate PDF then gives `Report not created` with `No report was created, because the app can’t use its record of an earlier report.` The PDF is renamed back | output of the script | Met |

A first form of the row home, on the APK of `445ecb187`, pressed Home after a screenshot. The copy was ready before that, so the PDF app opened. The copy takes less than a second here.

Part 1, `part1-4a`, 2026-12-29T14:48:33Z to 2026-12-29T14:53:12Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `9fa4444ae8af03150ffa5bc3c43a768a58735553a7901a038e697ec586a5e85a` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `330d420a0edc34a22f68ee9dbad8b0453a0ba724bf8d9f88aab0cf1cde5d6562` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `48113887246732050c3720031f73d5b935e48a1e2fce34cbd77d5b66b271293f` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `9041fe5045b241b4bdcf1711cebf10c4aa9bd8caa6600f14fb66779b08c6361f` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `8ea681110c757f6bb8407d4866f76881ca720f25522d9d7a7c825144ceb9c615` | Met |
| quality-Medium | above:Photo quality|New photo quality, seen:Medium, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Medium=True, no:Schedule=True, no:Settings=True | quality-Medium.png sha256 `828e37046e9581e596f7afe46b945fa1b9a59f5fac6440ccdcf3b0a5c4348b8d` | Met |
| left-Medium | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Medium.png sha256 `8ea681110c757f6bb8407d4866f76881ca720f25522d9d7a7c825144ceb9c615` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `96e3bffc56d49231f63b1501c4aba0125d879c196e8c19a168740c08d13e0d09` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `48f82eb2258197717f07ee68cdbec12157fcb8b6c2c921516563518a78b638e3` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `e87c51c542772b4a36084e21c3c8f68c574abab7b43399b7bf14176d8f9afd14` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `e87c51c542772b4a36084e21c3c8f68c574abab7b43399b7bf14176d8f9afd14` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `6190828f8cbdd470116f2b8a635bc3088d7e63110899c4aee7991c301d4d992a` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `5d93cf46066c459be0b6c5affaaed2439275f50873965b7e951a2df32d28eeb3` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `5c238a15277abf270df607d187e3b698d019f8d14bd60b3dfd2de7b541047e36` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `feac406690e9b68b7e3f183b8f89bc7ad591b6ee1c0d7cca4ef48057827651f4` | Met |
| video | finished file that lasts to the step-3 tap (160.9 s) | 170.9 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `d543374a8da1f3dc07b237d51924c84b03102195466fb3d8da689dc7def273d4` | Met |

Part 2, `part2-4a`, 2026-12-29T14:53:13Z to 2026-12-29T14:57:35Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `608cea92b3a4dbb3454509710780daa368b7845ccb46d7d6549ce0c8deb4bad1` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `6eea6054a1a946af1b54a7d6acc52a5c04c62b347e3f15e5b25eb4d4417c5339` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `c20687dc379215dbf975ab853639b8c92f1290b6696e154573cf8f5e12a5e0c5` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `29737b9003103e0ddc70426dcfd6f82149237f38afd1a404d2f8cfc6d9304a2a` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `2e31db2cfb346ce028cb54ffb4800536a179229c1dc27068ab136f47abc7199f` | Met |
| large | seen:1 Rimu Road 348927556, seen:Cancel, seen:Save property | seen:1 Rimu Road 348927556=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `28f8d841bb047f029ae016d4986a19ae86f7b59d573a2c551f499282647b5491` | Met |
| saved | once:1 Rimu Road 348927556, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 348927556=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `54b23c842427fcc67c43d103b993fbeeee0ba4345d8cdae2e24923f023c7e72f` | Met |
| hub | above:Property|1 Rimu Road 348927556, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 348927556=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `f9d6e01ff20ba9e06bf43ec5788232804321b1b9a66b014b94fb84e9a0e3b132` | Met |
| list | seen:1 Rimu Road 348927556, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 348927556=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `dc038fb5ee8348b664842b10ca89976112af86ef1396eb20fb89aa178d74e5ff` | Met |
| schedule-row | seen:1 Rimu Road 348927556, no:Not available in this version, no:Open property | seen:1 Rimu Road 348927556=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `018af2398905d351428874e5b2c86f105eb9492cbdfe0999a7b9878aec63347b` | Met |
| opened | above:Property|1 Rimu Road 348927556, seen:Property, seen:1 Rimu Road 348927556, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 348927556=True, seen:Property=True, seen:1 Rimu Road 348927556=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `23e9c09e414e4c5f8d4578fc37a59891927cdaaea14a4eb7c00c9000d56b65ce` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `dc038fb5ee8348b664842b10ca89976112af86ef1396eb20fb89aa178d74e5ff` | Met |
| video | finished file that lasts to the returned tap (154.4 s) | 159.8 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `4f649181a63aa4ebaf4e9390fd3f3ec772f555f4c6b982f7f563d9173cefb257` | Met |

Part 3, `part3-4a`, 2026-12-29T14:57:37Z to 2026-12-29T15:01:52Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 348927299, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 30, 2026, above:December 30, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 348927299=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 30, 2026=True, above:December 30, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `463574cc0d5111051e64cfd6f895df75d611f18f97394be7bf66db7a8985fc27` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `038e5865d593c460360693a9ee809e8ea8a8026e7b7836a6156619826fd5ecde` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings � 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings � 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `d49c2a8eff59849ff8ca070b4f5acdd5358444cae39979953f997cd6ce4a979f` | Met |
| draft | above:Property|1 Rimu Road 348927299, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348927299=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `1f534a6bdfa645c6a230d6a85ad7b864d952ea9b6dea97942d180ac68f383591` | Met |
| list | seen:1 Rimu Road 348927299, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 348927299=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `c16d957f23bc9ff4134d917d208abd2a4edc9a44f9ef337b1d7cf0524c10d83a` | Met |
| video | finished file that lasts to the list tap (146.3 s) | 161.9 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `d24010d35f41555ffd8c77208e43cbd24acf89ad2784c0cbe23d9dab8ae4b49e` | Met |

Part 4, `part4-4a`, 2026-12-29T15:01:53Z to 2026-12-29T15:06:25Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings � 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings � 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `01218c51e457a638ba17dfaa192562292e1861c03c3698231217953394b9b3aa` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `f4690f1e0b28915a14eb70dd5e5498a0008eff91027ecc9d0381d54a0cfec37c` | Met |
| ok | seen:91 ratings � 8 photos missing, seen:Lounge 1/10 | seen:91 ratings � 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `9914be92faea6265e0857d71522b3442f7aff13d9e986dd4996718ae44c26b6f` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `6cd685f14a0dbb5006fdaa66c36f61be140f21f850832e31797d6579865c166e` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `9914be92faea6265e0857d71522b3442f7aff13d9e986dd4996718ae44c26b6f` | Met |
| fair | seen:91 ratings � 9 photos � 1 note missing, seen:Lounge 0/10, seen:Fair � Photo needed � Note needed, seen:Saved on this device, no:Poor | seen:91 ratings � 9 photos � 1 note missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed � Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `e25cdae58b42b29e7fd3c1755238668779f86582cce79b659785f23fa53b5719` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `cfe40373a232747dfccbbbcfe85efc42bb5cb0cde4bc1994ae1f9aae8fc0d8fa` | Met |
| kept | seen:91 ratings � 9 photos missing, seen:Lounge 0/10, seen:Fair � Photo needed, no:Fair � Photo needed � Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings � 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair � Photo needed=True, no:Fair � Photo needed � Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `2d8c7b786e6c584d20e705be9ec23cb952976fe36d968659744acb37df3d22b3` | Met |
| left | above:Property|1 Rimu Road 348927299, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348927299=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `e27664796f9d0dcfe5bbfd5e3e8c696986ed5fca6c2a1c7281232675aa86225a` | Met |
| video | finished file that lasts to the left tap (156.3 s) | 166 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `21d6ff30293bdc8159c5269a2eba194b37f7a34331265c678dbca1f583a8fedb` | Met |

Part 5, `part5-4a`, 2026-12-29T15:06:26Z to 2026-12-29T15:10:44Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `354bcb0a3fd8bab111cc0a1e6cc187e63cb9322df6822d16581840c05a25bf89` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `919e07dce482dc4a1f7563687d9bcf6e1cb1bf25fbf113854c4e19c2d51765c1` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `d67041255e98bd902566dbf2b24a6f9df4a64a1497254e19f425c2adee1e1b4d` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair � , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair � =True, seen:Note=True | place.png sha256 `9a6c8bdc846d32f914e161bcf01c33e39446bbd9d1bd3ca0bd73d916e95f402d` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair � , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair � =True, seen:Note=True | restored.png sha256 `03ef372416a6658647db913c4931043d876caa96fb5efe305da126d22bb03bb4` | Met |
| end | above:Property|1 Rimu Road 348927299, seen:Continue inspection | above:Property|1 Rimu Road 348927299=True, seen:Continue inspection=True | end.png sha256 `e20a9ac901ee061b505ebeaacb8e6c209fc3a6c99358be28ae1c47d70794cd4b` | Met |
| video | finished file that lasts to the end tap (151.7 s) | 161.3 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `da6ac953062164350a3b52833739e3dd0ddcb535bed82d7e35a09bbd32066db6` | Met |

Part 6, `part6-4a`, 2026-12-29T15:10:45Z to 2026-12-29T15:15:49Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| needed | seen:90 ratings � 10 photos � 1 note missing, seen:Import photo | seen:90 ratings � 10 photos � 1 note missing=True, seen:Import photo=True | needed.png sha256 `f76abdce09a8f936cd11fac38fca6b92ae5a3c997aa692211aaa9de147ab9631` | Met |
| room-photo | no:Import room photo, no:Couldn, seen:Saved on this device | no:Import room photo=True, no:Couldn=True, seen:Saved on this device=True | room-photo.png sha256 `1716a461877f410c4f67c4b07ba36339260c9e8b08ddf5701323d529e2f0d31b` | Met |
| used | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., seen:Try again | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, seen:Try again=True | used.png sha256 `56257d38e384accbc78772af85bed8b2e0b34556c1e351743685e8cedbd7061a` | Met |
| scrolled | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., no:Doors & door furniture condition, seen:Overall kitchen & dining photo record | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, no:Doors & door furniture condition=True, seen:Overall kitchen & dining photo record=True | scrolled.png sha256 `6ef94fd7a0e69008cfeced0dda15d2daa9b4eb98754ea6ddf8a3bb975d85a198` | Met |
| given-up | no:Couldn, seen:Doors & door furniture condition, seen:Import photo, seen:90 ratings � 9 photos � 1 note missing | no:Couldn=True, seen:Doors & door furniture condition=True, seen:Import photo=True, seen:90 ratings � 9 photos � 1 note missing=True | given-up.png sha256 `5d534273289e6ad12137944ec885ed38d19fba063d6ea4433302f34b801979c7` | Met |
| item-photo | no:Import photo, no:Couldn, seen:Saved on this device | no:Import photo=True, no:Couldn=True, seen:Saved on this device=True | item-photo.png sha256 `6362bf208e044aa15ad51139e6758bc0283d535265255c012bb7196e18c520bf` | Met |
| left | above:Property|1 Rimu Road 348927299, seen:Continue inspection | above:Property|1 Rimu Road 348927299=True, seen:Continue inspection=True | left.png sha256 `5a98d8d9d2dc404b86b1579e71d2ca12db81377c23b0d9329011f8409611afa9` | Met |
| video | finished file that lasts to the left tap (205 s) | 215.5 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `ec5f23ef5dd09c6d32a63192635c0081819592d5652072376e700dd5fe4fddd7` | Met |

Part 7, `part7-4a`, 2026-12-29T15:15:50Z to 2026-12-29T15:23:01Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| dock | seen:Review 92 missing items, seen:Previous room, no:Next room | seen:Review 92 missing items=True, seen:Previous room=True, no:Next room=True | dock.png sha256 `b588026f22f641d5fa65fbd6948c19e44fa5583577a3a95e1c45072a53d0535d` | Met |
| review | seen:Lounge, seen:Walls & ceiling condition, seen:Photo needed, seen:Fix, seen:Review 92 missing items, no:Finish inspection | seen:Lounge=True, seen:Walls & ceiling condition=True, seen:Photo needed=True, seen:Fix=True, seen:Review 92 missing items=True, no:Finish inspection=True | review.png sha256 `3ebde2e9dcdec39a585c99aeda1640ad464c42c781071726333fd19c781ed14a` | Met |
| back | seen:Review 92 missing items | seen:Review 92 missing items=True | back.png sha256 `ddbe94de0f8b0338927b3a47de7c4dc9112cbd66646beebd6c09f3acdff0dc21` | Met |
| end | seen:Overall hallway photo record, no:Blinds and curtains, seen:Import room photo, seen:Review 92 missing items | seen:Overall hallway photo record=True, no:Blinds and curtains=True, seen:Import room photo=True, seen:Review 92 missing items=True | end.png sha256 `cf5032ab34580dd51cf24eb45639c3269186bcf5dd39885cde4cf6b2cfd74dc8` | Met |
| far | seen:Sink & benchtops, no:Cupboards & drawers, seen:Previous room | seen:Sink & benchtops=True, no:Cupboards & drawers=True, seen:Previous room=True | far.png sha256 `ee74549c078772408d5c5cbb261a68d16a151a32529b567b2d0236d0129c6949` | Met |
| fix | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | fix.png sha256 `30914a56aaa7af550322fac471f18ead4e78b0cd48cef5a824ac1b473ef9ee2c` | Met |
| first | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | first.png sha256 `88256017731ebd1712d1ef1961247701b70de9a7ae5ec43f7f3526d51e680aa0` | Met |
| left | above:Property|1 Rimu Road 348927299, seen:Continue inspection | above:Property|1 Rimu Road 348927299=True, seen:Continue inspection=True | left.png sha256 `8350dc39a8e7372a608615ed6869af7294959091db1a25866362152a5c6da844` | Met |
| video | finished file that lasts to the left tap (317.3 s) | 327.4 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `3b023cecc021cba0e16a577bb5f8f4659ce47bc55ff6308871f06d298c5d826b` | Met |

Part 8, `part8-4a`, 2026-12-29T15:23:02Z to 2026-12-29T15:28:23Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| ready | seen:92 of 92 items complete, seen:All required evidence captured, seen:Saved on this device, seen:1 item needs attention, no:Fix | seen:92 of 92 items complete=True, seen:All required evidence captured=True, seen:Saved on this device=True, seen:1 item needs attention=True, no:Fix=True | ready.png sha256 `785fc2823b86b39f724960ee4d9e47f493b39592f38d5c122077bd3f5841ed13` | Met |
| ask | seen:Make this inspection read-only?, seen:The routine inspection of 1 Rimu Road 348927299 becomes read-only, seen:Finish inspection | seen:Make this inspection read-only?=True, seen:The routine inspection of 1 Rimu Road 348927299 becomes read-only=True, seen:Finish inspection=True | ask.png sha256 `1a672925d580c062371ec40cd06ef59671e9078564d537da37de9b037ebdf95c` | Met |
| cancelled | seen:Finish inspection, no:Cancel | seen:Finish inspection=True, no:Cancel=True | cancelled.png sha256 `5661d6111e80351dc409c219f4bd9d845c914b7d09ebd00e399cdeffbf5f29b4` | Met |
| finished | seen:Open property, no:Couldn, no:Finish inspection | seen:Open property=True, no:Couldn=True, no:Finish inspection=True | finished.png sha256 `36a540fe3d1bf6ef3504fd1309a5efa40147a1ff2c8a22297ecf369507859a30` | Met |
| report | seen:Report ready, seen:PDF, Medium quality, , no:Generate PDF, no:Couldn | seen:Report ready=True, seen:PDF, Medium quality, =True, no:Generate PDF=True, no:Couldn=True | report.png sha256 `8c60fc8642cfdf824a4e912c1fad62cb8394c7b990be679ef76839f4f4f05fb9` | Met |
| boundary | seen:A copy will leave MyInspection, seen:Select I understand, off:Open PDF, no:Share, no:Save | seen:A copy will leave MyInspection=True, seen:Select I understand=True, off:Open PDF=True, no:Share=True, no:Save=True | boundary.png sha256 `004d4f78ca55a50d7e34bc4fd7f7f1708bfd44b68982456226584817939d85bb` | Met |
| agreed | on:Open PDF, no:I understand, no:Select | on:Open PDF=True, no:I understand=True, no:Select=True | agreed.png sha256 `888f8f5bcabd7e5fa584c725fc2751e8007df8846d8ed1f786ca1b6c3935f128` | Met |
| open | seen:Routine inspection 2, no:1 Rimu Road 348927299, no:Report ready | seen:Routine inspection 2=True, no:1 Rimu Road 348927299=True, no:Report ready=True | open.png sha256 `39114946227ec2562573581f9a7e6828bfeaebb21912133e84312c9b98dcce8b` | Met |
| other | seen:Generate PDF, no:Report ready, no:A copy will leave | seen:Generate PDF=True, no:Report ready=True, no:A copy will leave=True | other.png sha256 `2b648ba219ff0cddfd612245a8eb78b50ae7fb47e18aec177aa58e74f61408ed` | Met |
| property | seen:1 Rimu Road 348927299, no:Continue inspection | seen:1 Rimu Road 348927299=True, no:Continue inspection=True | property.png sha256 `42313b8cd4979754b470212392ebd1ab74e7ae2cbcba5e547419c64b73b13535` | Met |
| video | finished file that lasts to the property tap (203.1 s) | 213.7 s, recorder at property alive, at the end gone, error:  | video.mp4 sha256 `cae53fa6cb737723ea7f66728283ad10b82a8cfd3e458298ba7850f70ad8354a` | Met |
