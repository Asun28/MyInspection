---
id: T3-REPORT-PAGE
title: After the finish the app opens the report page, where the user chooses who the report is for and one action makes its PDF
status: todo
depends_on: [T2-CAP2-UI-REVIEW-FINISH, T3-REPORT-PAGE-STATE, T3-REPORT-PDF-HEADINGS, T3-REPORT-PDF-ROOM-CONTINUED]
parallelizable_with: [T1-VERIFIED-REPORT-STAGING]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/ReportScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/report/FinishedInspection.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionReviewScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/report/FinishedInspectionTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T3-REPORT-PAGE.md
plan_ref: plans/report-export-core.md
sweep: "git grep -n 'Inspection finished\\|onFinished\\|REPORT_EXPORT' on 1768c87ad with the waiting photo and Review cards: InspectionReviewScreen.kt shows the text and calls onFinished, AppHost.kt gives it, and part 8 of the flow reads the text. REPORT_EXPORT stands only in context/DESIGN.md and in cards."
requirements:
  - R1. WHEN core has finished the inspection, the app shall replace the inspection and its review with the page REPORT_EXPORT of that inspection. Back and Open property shall then lead to the page of the property.
  - R2. The page shall show Inspection finished with the focus, the type of the inspection, the address of its property, its time, and the words that its ratings, notes and photos are read-only on this device.
  - R3. The page shall offer Landlord report and Tenant report, and shall say in one sentence what the chosen report holds.
  - R4. WHEN the user chooses the action, the page shall make the report of the chosen audience and show Generating report… with the focus, then Report ready or the text of the failure with the focus.
  - R5. While a report is made, the choice shall stay as it is. A new activity shall show the same run or its result.
  - R6. WHEN the app opens the page again in a new process, the page shall find its inspection by the id of its route.
  - R7. IF the page finds no inspection, THEN it shall say so with the focus, offer Try again and Open property, and offer no report.
forbid:
  - A text that says that a report was sent, delivered, backed up or stored outside of this app
  - A file, a path or an artifact in a composable, or a change to core
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Open, Save and Share of the report (after T1-VERIFIED-REPORT-STAGING)"
  - "A way back to this page after the user left it (T3-REPORT-PAGE-AGAIN, the Past inspections of the property page)"
  - "The quality, HTML, private photos, and a service that keeps a run alive when Android ends the process"
acceptance:
  - "A1 [R2][R6][R7] FinishedInspectionTest - of two properties with two inspections each, the page gets the type, the address and the time of its own one. An unknown id, no id and a failed read give nothing (dod)."
  - "A2 [R1][R2][R3][R4] Attempt evidence holds the parts 1 to 8 of section Device check on the candidate APK, part 8 directly after part 7: exit 0, every row Met. The database then holds one receipt, of a tenant report in Medium quality (reviewer-verified against the diff)."
  - "A3 [R3][R4][R5] The page retains ReportMaking in a scope that outlives the activity, and passes no choice on during a run. It shows the action only when ReportMaking.actionFor gives a label. The state of the report takes the focus when it comes, a failure too, and the title takes it only before the first run (reviewer-verified against the diff)."
  - "A4 [R1] Review shows no Inspection finished any more, holds Back only while it finishes, and calls onFinished once core has finished. AppNavigationTest and the tests of the inspection package pass unchanged (dod, reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and a readFinished that gives nothing. The new test fails on its first assertion."
  - "A6 [R1][R2][R3][R6][R7] The route holds the id of the inspection and stands on the page of the property, so Back leads there. The diff holds the words of R2, one sentence for each audience, and the page of R7 (reviewer-verified against the diff)."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.report.*" --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*" :app:assembleDebug
dod_exit: 0
dod_assert: FinishedInspectionTest passes, the tests of the three packages pass, and the debug app is built. The DoD drives no composable; A2, A3 and A6 cover that.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail FinishedInspectionTest - the first inspection of the first property for every id; the address of another property; the type as a code name; a failed read goes on
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T3-REPORT-PAGE

## Deliverable
The page `REPORT_EXPORT` of `context/DESIGN.md` in its smallest form. After this card a user can make a PDF report. It stays in the app until the card for Open, Save and Share.

## Design notes
- The page looks for the id in the past inspections of each active property, so it needs no new read in core.
- A run goes on when the user leaves the page. Its report is stored, and the next request for it gives the stored one.
- A failure with `Try again` has the error colour. A failure without an action has not, because `context/DESIGN.md` gives each Error exactly one recovery action.
- The text of a failure can name 90 photos. So it is body text below a short heading, and it scrolls.
- The finish starts from an active property, and no page of the app can archive one. The card that adds such a page decides what this one shows.

## Device check
1. Nothing listens on 5037, 5580 or 5581 (`Get-NetTCPConnection`). If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Run the parts 1 to 8 of the flow with the APK of the `dod_command`, as section Device check of T2-CAP2-UI-REVIEW-FINISH describes, each with a new output directory.
3. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

Part 8 looks for the report until five minutes have passed. The drafter ran no emulator, so its new steps are untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
The meta-layer changes are the skill and the flow script only. By the exemption in `CLAUDE.md` the lane runs selftest gates 1 and 7, not the full selftest.

## Order
- T2-CAP2-UI-REVIEW-FINISH merges before. This card changes `AppHost.kt`, the flow and the skill, so it runs beside no other card that changes one of them.
- The look cards and T3-REPORT-PHOTO-CHANGED merge before, because a stored PDF does not change.

## Drafting evidence
2026-12-28, Kotlin 2.4.10 and TestNG on e7e898f3c with the prototypes of the cards before it: the 74 tests of the three packages pass. Each of the four mutants fails FinishedInspectionTest. No part of the flow ran.

## Size estimate
A prototype changes 115 lines by `git diff --numstat`.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.

## Attempt evidence
The RED commit is `c9da39fe8`. The code, the flow and the skill are in `c1f6dab89`. `462437573` merges master and changes no file of this card. `d50a9ae13` repairs the skill after R3 decision 1: the first form had brought back an older text for parts 6 and 7. The other later commits change only this card file.
The size is 118 changed lines by `git diff --numstat` against master, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `FinishedInspectionTest` | passed |
| A2 | Device check, parts 1 to 8 below, one APK | exit 0 each, every row Met |
| A3 | The probes below, and by reading: the page keeps `ReportMaking` with `retain`, and nothing cancels its scope | shown on the device |
| A4 | The GREEN run, the row `finished` of part 8, and by reading | passed |
| A5 | The RED run below | exit 1 |
| A6 | The probes below, and by reading | shown on the device |

GREEN: the `dod_command` on `462437573`, 2026-12-29T08:44Z: exit 0, 81 tests in 12 classes, 0 failures. The XML reports have the time of this run.
Selftest gates 1 and 7 on `d50a9ae13`: `[SELFTEST-ONLY-PASS] gates=1,7`. `scripts/ui-verify-main-screen-checks.ps1`: `[UI-FLOW-CHECKS-PASS] 7 cases`.

### RED (A5)
The `dod_command` ran on `c9da39fe8`, ended 2026-12-29T08:04Z: exit 1, 79 tests, 1 failure. That commit holds the new test and a `readFinished` that gives nothing. The new test failed on its first assertion: `did not expect to find [FinishedInspection(title=Routine inspection, address=2 Kauri Street, scheduledAt=3)] but found [null]`.

### Mutants
They ran on `c1f6dab89`, each on its own copy of `FinishedInspection.kt` in one Gradle run, with the control green. `FinishedInspectionTest` failed for each.

| Mutant | What failed |
|---|---|
| The first inspection of the first property for every id | the inspection of the id |
| The address of another property | the address |
| The type as a code name | the type |
| A failed read goes on | `IllegalStateException: disk` |

No unit test drives a composable, so these guards have only a device probe or reading:
- `if (!reports.isRunning)` on the choice: the probe tapped the other choice during a run, and the choice stayed. The loosened form was not run.
- `key(audience, runs)`: the second failure took the focus from the button `Try again`. The loosened form was not run.
- `canRetry` for the colour: a picture of each kind.
- `navigation.top.page == page` on `Open property`: two taps at once led to the property. The loosened form was not run.
- `reads == tries`: the message took the focus again after a second failed read. The loosened form was not run.

### Probes on the emulator (A3, A6, R3 to R7)
They used the scripts of the lane folder and the inspection of an earlier part 8. SQL made it a draft again, and the user steps finished it again.

| Probe | Seen |
|---|---|
| Before the first run | `Inspection finished` has the focus |
| A new process before a run (`am kill`) | another pid, the same inspection, the choice kept, the title has the focus |
| A new activity during a run of 240 more photos | `Generating report…` has the focus, no action, a tap on the other choice changes nothing. Then `Report ready` has the focus, and the database has one receipt |
| A new process during a run | the title has the focus, `Generate PDF` is offered, and the next run ends with a report |
| 90 photos without a file | `Report not created` has the focus, body text, no error colour, no `Try again`. The text scrolls at 200 % and 320 dp |
| No folder for the report | error colour and `Try again`. A second failure takes the focus from the button. The next try makes the report |
| No inspection | the message has the focus, also after a second failed try. `Try again` and `Open property`, no report |
| Back during a run | the page of the property. The run went on, and the database got its receipt |
| Two taps on `Open property` at once | the page of the property |

The pictures were looked at in light and dark, at 200 % text and at 320 dp. No text is cut off or covered.

### Device check
Serial `emulator-5580`, API 35, APK sha256 `c2b6f0c44d12ed02d4a0425fabcaa73cb43a41390f4f00394f7a5b6c85cd7d2e`, built by the GREEN run.
The parts ran one after the other with new output directories. Another lane used the emulator between part 2 and part 3. Parts 3 to 8 ran directly after each other. All pictures were looked at.

Part 1, `part1-1a`, 2026-12-29T09:07:32Z to 2026-12-29T09:11:55Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `181a8bcda48db5828b8f98910e8695bde2a625fb16c223b98872936ed22f7d95` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `cac74f73eee829bfa5dbce5d97ef17773ed3d5c229314d7c69b13fb4bc0eb7b6` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `42436d79c8e69efffe379204edd24186898f6c34d6ef8faf7632ea1bd086a66a` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `efd31f4c346faae69442cafc3605ef097623c5b3c86abf60cb13761fa73850a8` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `5a49fa00c95ac4686b55307bda62f47e51e9b62af4fa212e50455979c9f94cea` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `e322d514237345461238f5200b791347e966ac36fca0c1ee39852a5983e17bda` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `5a49fa00c95ac4686b55307bda62f47e51e9b62af4fa212e50455979c9f94cea` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `52fab8b2360b40325d3fd3225de68649cbedd7209ebda21f7d2d95377e5a0690` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `7fd38771ae72db09e16e7bea2d50b3912194659c98ce857eb962e8585d85d0f0` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `a57a6be708eefa428a16a7b07199c01b352a6f1737ac45bdde7b95d1c5dbed49` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `a57a6be708eefa428a16a7b07199c01b352a6f1737ac45bdde7b95d1c5dbed49` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `9952b898a9acf466f5c820ba12771d579ae7ba05c89b56ec1ddbd633d169f686` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `ea9d62813f759d064894377bf6da28626718af27be0ddba23128f7c6dd10996b` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `13ae579a641fcf627cbdd171f66710de62620420de7139c838605ebd4e23c4d0` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `02691be7b0d878295dd9f9f0dc5e66818449da365c72188668f608da4d3a08e6` | Met |
| video | finished file that lasts to the step-3 tap (143.4 s) | 151.8 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `918b58c41d2694e498109499af4071880304e47e2267c890409f1542ef0db43f` | Met |

Part 2, `part2-1a`, 2026-12-29T09:11:56Z to 2026-12-29T09:18:07Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `86932984c628a0b8e3c5b00aaabc3a1aa3502a8773f246f304021f709c2098d9` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `24b80dce18cbe9eeaa44c455d3d1d1493cc20732f13ca5db9efdd16c11f2e61a` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `9be9d01c186401ae9c015ab7f244b9fa1b2d35ceafcd10effa6528373d829562` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `50735c00dfe8e9230ecaef52b69cf8e7f3d0ee46abeeaca8cb8e5e8ad6dd3997` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `c1d252f5dc57be1f29366c9773fcbb61ceb28db7d97b94bd25b5e1ad96d1eaad` | Met |
| large | seen:1 Rimu Road 348948026, seen:Cancel, seen:Save property | seen:1 Rimu Road 348948026=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `208f199177bc7bda77bcfe92270a3dca0dadda0dd41b27b43229104e7d0f53a6` | Met |
| saved | once:1 Rimu Road 348948026, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 348948026=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `9ca57429ceb5adbb84ece31d441da814bff4c47fe38664f7e704e4c42a5c134b` | Met |
| hub | above:Property|1 Rimu Road 348948026, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 348948026=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `d8819de4b1f8696481c97e723ec706364c3bc819604ce04cf9d1f0e7db9753c3` | Met |
| list | seen:1 Rimu Road 348948026, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 348948026=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `9ca57429ceb5adbb84ece31d441da814bff4c47fe38664f7e704e4c42a5c134b` | Met |
| schedule-row | seen:1 Rimu Road 348948026, no:Not available in this version, no:Open property | seen:1 Rimu Road 348948026=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `eb8dcd45d18688330ed2dc61941025f28f3b49f44d20ed24ffc6f3f05c956407` | Met |
| opened | above:Property|1 Rimu Road 348948026, seen:Property, seen:1 Rimu Road 348948026, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 348948026=True, seen:Property=True, seen:1 Rimu Road 348948026=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `d8819de4b1f8696481c97e723ec706364c3bc819604ce04cf9d1f0e7db9753c3` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `9ca57429ceb5adbb84ece31d441da814bff4c47fe38664f7e704e4c42a5c134b` | Met |
| video | finished file that lasts to the returned tap (255.4 s) | 263.1 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `efea86f4401146b73998e7a9aefbf0c8d1aa4dd9c2617c484bb97205fa840b19` | Met |

Part 3, `part3-1a`, 2026-12-29T09:20:39Z to 2026-12-29T09:30:35Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 348947449, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 29, 2026, above:December 29, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 348947449=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 29, 2026=True, above:December 29, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `d4eb9a04eacb09bb2add873fe111847420bd3c49ba6bf734fec10e30437a3be8` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `b223f4ebad71ad28652d3f20545206edbc0be38ac1607dcad516c3f1c75b9592` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `d4aca2a4b32e561e40b96a0a1b510eed11a867997a77f89d39c143bfcba3df18` | Met |
| draft | above:Property|1 Rimu Road 348947449, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348947449=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `6a7e08f537e4040fb4a114b469cc90b0a34e496a8f2f69b0cdd0e96222f5791b` | Met |
| list | seen:1 Rimu Road 348947449, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 348947449=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `70bfa77f70ab3bd3cde16a770368419c90a63750add73100b5ef788c3d366fd2` | Met |
| video | finished file that lasts to the list tap (320.3 s) | 433.6 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `16f2ad3f121bddaca947af8e0fe6798740e3a92a045e1a5435b352cb97fc4cf5` | Met |

Part 4, `part4-1a`, 2026-12-29T09:30:39Z to 2026-12-29T09:38:41Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings · 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings · 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `98bbb4a47b08f63c08d5c5a252b9c943182472d5d65343d0e364a19b6ee042a6` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `f141c6ca76917d0262fa96aa68123d7a9d5b581f967167ecbe636f08d6232d8c` | Met |
| ok | seen:91 ratings · 8 photos missing, seen:Lounge 1/10 | seen:91 ratings · 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `70ac33e6a94162c6f4844c5033a4ec02d1c2b5719cf736e85b6e3b8b44da4b08` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `0e45e4355657c6a344a82a41a509eb00a571d87bb355b24479b2b1dddb53e890` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `8c0bc9e12aa051cc87092e55f729f13df4b43069d0164312c065023f8f1c1446` | Met |
| fair | seen:91 ratings · 9 photos · 1 note missing, seen:Lounge 0/10, seen:Fair · Photo needed · Note needed, seen:Saved on this device, no:Poor | seen:91 ratings · 9 photos · 1 note missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed · Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `93d5b12343a71a82bca878a3476d8df05c4f7af7279d249845d0d2ffb2be3077` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `c312116db1cbab44bb0e2060bfe402b991973b1f20cefa2a0e99e6aee76948d5` | Met |
| kept | seen:91 ratings · 9 photos missing, seen:Lounge 0/10, seen:Fair · Photo needed, no:Fair · Photo needed · Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings · 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed=True, no:Fair · Photo needed · Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `3e255caa107f4c3be412d426329d9dca987016463c5eb457df64f4bf06b91db1` | Met |
| left | above:Property|1 Rimu Road 348947449, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348947449=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `21f07eab26fbe4808995ee1bc8009003468407ae60e0f4c55d3f2a0e2c66e1a2` | Met |
| video | finished file that lasts to the left tap (326.8 s) | 334.7 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `1a911d4ed00ad84ab5946fc093283082ee93808d3818e21bb8da8c5869b16d7e` | Met |

Part 5, `part5-1a`, 2026-12-29T09:38:43Z to 2026-12-29T09:44:01Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `0d0a234c56388be630ea14ad47c26431fc7613d3901a28a66763187cad8ef889` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `c93899c9b9ce15f45e999688ee53ef1edf48e25c2b7ae17d000c33f39c65602a` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `d1149ae2dcba71f3b0f89b729386c33a5071d064c7de51e76366403190c7f4c5` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair · , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair · =True, seen:Note=True | place.png sha256 `bec6bbcc5f410c9f59d1ec399dfd43d4321ec15076e258abeb28b222f157e69e` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair · , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair · =True, seen:Note=True | restored.png sha256 `bec6bbcc5f410c9f59d1ec399dfd43d4321ec15076e258abeb28b222f157e69e` | Met |
| end | above:Property|1 Rimu Road 348947449, seen:Continue inspection | above:Property|1 Rimu Road 348947449=True, seen:Continue inspection=True | end.png sha256 `ecdef04daf6e48ee40c821c84921f4503986f1acb97ea024248c00b0ffa3743d` | Met |
| video | finished file that lasts to the end tap (192.9 s) | 203.7 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `ef87e86028991bf5884dfeec23ca0eec8f9efb4176eab2af684a16bc68d76696` | Met |

Part 6, `part6-1a`, 2026-12-29T09:44:03Z to 2026-12-29T09:49:44Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| needed | seen:90 ratings · 10 photos · 1 note missing, seen:Import photo | seen:90 ratings · 10 photos · 1 note missing=True, seen:Import photo=True | needed.png sha256 `dbb1ee5ad72c3c7ab67c13723838984eefc3c5a5701e78d0d51607d96873f198` | Met |
| room-photo | no:Import room photo, no:Couldn, seen:Saved on this device | no:Import room photo=True, no:Couldn=True, seen:Saved on this device=True | room-photo.png sha256 `776710b7713a5e8c410f897e31ae013f5d2f54aab25f47b6511d942eebd74098` | Met |
| used | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., seen:Try again | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, seen:Try again=True | used.png sha256 `11f93ebd5262f5626b60fd9a899b7c2bc94ea583919aa1f1d57cc3a3fc4e6a63` | Met |
| scrolled | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., no:Doors & door furniture condition, seen:Overall kitchen & dining photo record | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, no:Doors & door furniture condition=True, seen:Overall kitchen & dining photo record=True | scrolled.png sha256 `5ededc116a2eb267d3554660ac5e557f24caae7190e878eaf20f083679ef24b3` | Met |
| given-up | no:Couldn, seen:Doors & door furniture condition, seen:Import photo, seen:90 ratings · 9 photos · 1 note missing | no:Couldn=True, seen:Doors & door furniture condition=True, seen:Import photo=True, seen:90 ratings · 9 photos · 1 note missing=True | given-up.png sha256 `69a6023762bc7d974a9ac59cea59c2215d54f4b5385cd2a5dfe8cc788ba2be18` | Met |
| item-photo | no:Import photo, no:Couldn, seen:Saved on this device | no:Import photo=True, no:Couldn=True, seen:Saved on this device=True | item-photo.png sha256 `d490ad9f226f41c544bf2663f7e695aaa3ea7a1313ca9884b0eacc1a9bcf01cd` | Met |
| left | above:Property|1 Rimu Road 348947449, seen:Continue inspection | above:Property|1 Rimu Road 348947449=True, seen:Continue inspection=True | left.png sha256 `00e7587160abdc4a55abeff9e2a80c09658f799e18e7f31b3dab9a0040013fb2` | Met |
| video | finished file that lasts to the left tap (226.8 s) | 236.7 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `44d5a29ab0117048be90bc2d37a4c24058572b7be611e66e9ee6bece4468bc55` | Met |

Part 7, `part7-1a`, 2026-12-29T09:51:23Z to 2026-12-29T09:58:08Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| dock | seen:Review 92 missing items, seen:Previous room, no:Next room | seen:Review 92 missing items=True, seen:Previous room=True, no:Next room=True | dock.png sha256 `6bae5fb9a74f6ac70e3fda47b806e01bdd38f348e3d8cf5f288ea6876a6510fa` | Met |
| review | seen:Lounge, seen:Walls & ceiling condition, seen:Photo needed, seen:Fix, seen:Review 92 missing items, no:Finish inspection | seen:Lounge=True, seen:Walls & ceiling condition=True, seen:Photo needed=True, seen:Fix=True, seen:Review 92 missing items=True, no:Finish inspection=True | review.png sha256 `e7d26530e820b93bbed626e1b215f03b46ffa0d6f9d920d37f9a373517268adb` | Met |
| back | seen:Review 92 missing items | seen:Review 92 missing items=True | back.png sha256 `6bae5fb9a74f6ac70e3fda47b806e01bdd38f348e3d8cf5f288ea6876a6510fa` | Met |
| end | seen:Overall hallway photo record, no:Blinds and curtains, seen:Import room photo, seen:Review 92 missing items | seen:Overall hallway photo record=True, no:Blinds and curtains=True, seen:Import room photo=True, seen:Review 92 missing items=True | end.png sha256 `f3f6f1286d7d6bc5a48d9f44624b1bada1a7d843b64ccc83c3042afa4bb6647a` | Met |
| far | seen:Sink & benchtops, no:Cupboards & drawers, seen:Previous room | seen:Sink & benchtops=True, no:Cupboards & drawers=True, seen:Previous room=True | far.png sha256 `b8c0fd9595e144b374442bf888137d080c5480dfe1a92cbe87b0d5ba198b9c14` | Met |
| fix | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | fix.png sha256 `9db00350cf8a95b979f1c77f215507785b781b2698f56f90c7427161bb8f7469` | Met |
| first | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | first.png sha256 `069e15ba553a616f5288f281cabfa6311f8e8899ff4914928e3b2786840b643f` | Met |
| left | above:Property|1 Rimu Road 348947449, seen:Continue inspection | above:Property|1 Rimu Road 348947449=True, seen:Continue inspection=True | left.png sha256 `7f3892d0f820d03b10dc8c0384209021025901c1dbf56d070020f1ad10e049fe` | Met |
| video | finished file that lasts to the left tap (308.4 s) | 317.7 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `81b974410866073f9a27e472a0bb99acf2ce073152f5edde5c31c6b221db5f24` | Met |

Part 8, `part8-1a`, 2026-12-29T09:58:08Z to 2026-12-29T10:02:07Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| ready | seen:92 of 92 items complete, seen:All required evidence captured, seen:Saved on this device, seen:1 item needs attention, no:Fix | seen:92 of 92 items complete=True, seen:All required evidence captured=True, seen:Saved on this device=True, seen:1 item needs attention=True, no:Fix=True | ready.png sha256 `a74470e6b72a9062d5e43559ad914c2b7f799a5b8750372904270d690f133a72` | Met |
| ask | seen:Make this inspection read-only?, seen:The routine inspection of 1 Rimu Road 348947449 becomes read-only, seen:Finish inspection | seen:Make this inspection read-only?=True, seen:The routine inspection of 1 Rimu Road 348947449 becomes read-only=True, seen:Finish inspection=True | ask.png sha256 `c3435f90c18e23d6460a9a7cd892a88b32a781c75567a1026dce14742fd70f77` | Met |
| cancelled | seen:Finish inspection, no:Cancel | seen:Finish inspection=True, no:Cancel=True | cancelled.png sha256 `c9f20d80a62498ce890c781a7fd8abcff0b3072977963383f466c37d434fec37` | Met |
| finished | seen:Open property, no:Couldn, no:Finish inspection | seen:Open property=True, no:Couldn=True, no:Finish inspection=True | finished.png sha256 `10a83d504bdfdd24263ad1dc10a85ea5bb51fcc3dc92c2d50cc7e68984ea744d` | Met |
| report | seen:Report ready, seen:PDF, Medium quality, , no:Generate PDF, no:Couldn | seen:Report ready=True, seen:PDF, Medium quality, =True, no:Generate PDF=True, no:Couldn=True | report.png sha256 `885ae841cc829c0a3f1e35c98db22d07aa4c208db76e9b68515461b228b57525` | Met |
| other | seen:Generate PDF, no:Report ready | seen:Generate PDF=True, no:Report ready=True | other.png sha256 `3e41308016e47d3405aef8e255b560f2f6a7d17e4cb2910d20b093b88bd94ede` | Met |
| property | seen:1 Rimu Road 348947449, no:Continue inspection | seen:1 Rimu Road 348947449=True, no:Continue inspection=True | property.png sha256 `c39e538d6ede66ee4921f3de4b8cdf29f7a1aa17e360c68d5fae85f240caa80d` | Met |
| video | finished file that lasts to the property tap (146.8 s) | 155.6 s, recorder at property alive, at the end gone, error:  | video.mp4 sha256 `c8e25a0c677cf839fc3135276c004993c4d3b15a42deeaabb79a70b66bc5e2d5` | Met |
