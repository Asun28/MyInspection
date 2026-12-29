---
id: T2-CAP2-UI-REVIEW-FINISH
title: A complete inspection is finished from Review after one question, and the page then says that it is read-only
status: todo
depends_on: [T2-CAP2-UI-REVIEW-PAGE, T2-CAP2-UI-FINISH-RULES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionReviewScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionReview.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionFinish.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/InspectionReviewTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-REVIEW-FINISH.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'InspectionFinish\\|FinishResult\\|finalizer' on eac29685a with the prototypes of the waiting cards (2026-12-28), android/app/src: InspectionFinish.kt and its test, and AppComposition.kt, which gives services.finalizer. No screen uses one of them."
requirements:
  - R1. While core reports no gap, Review shall show All required evidence captured, Saved on this device and how many items need attention, and its one action shall read Finish inspection.
  - R2. WHEN the user chooses Finish inspection, Review shall ask with the type of the inspection, its address and the effect. Cancel shall change nothing and give the action the focus.
  - R3. WHEN the user confirms, Review shall finish the inspection once, also after a second tap or a new activity. Until core answers it shall show Finishing inspection… with the focus and hold Back.
  - R4. WHEN core has finished the inspection, Review shall show Inspection finished with the focus. Open property and Back shall then lead to the page of the property.
  - R5. IF core refuses the draft as incomplete, THEN Review shall say so with the focus, read the draft again and stay usable.
  - R6. IF the finish has no clear result, THEN Review shall say so with the focus, and the user shall be able to try again, also when a new activity finds no draft.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A finish without the question, or a disabled Finish inspection before it runs
  - The words Backed up, Report ready or Notice sent
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The report after the finish: T3-REPORT-EXPORT-UI builds the page REPORT_EXPORT and puts it in the place of Inspection finished. Until its merge, Inspection finished is a temporary exception from the row Finalize succeeds of context/DESIGN.md"
  - "The finished inspection on the page of its property (Past inspections, screen fix 5)"
  - "A read that gives the same answer as finalize (plans/capture-2.md). Core stays the authority, and R5 shows its refusal"
  - "The end of the process after core has finished the inspection: Review and the inspection then say that they cannot open the draft, and Back leads over both to the property"
acceptance:
  - "A1 [R1][R2] InspectionReviewTest - the facts count each adverse item of a complete draft, for none, one and two. The question names the type, the address and the effect, and reads this property without an address (dod)."
  - "A2 [R1][R2][R3][R4] Attempt evidence holds part 8 of section Device check on the candidate APK, run directly after part 7 with the same APK: exit 0, every row Met. The database then holds one finished inspection with its hash (reviewer-verified against the diff)."
  - "A3 [R3][R5][R6] The page retains InspectionFinish, holds Back while it runs, reads the draft again after INCOMPLETE, and shows the text of each result that is no finish. The progress, the finish and each such text take the focus when they come. After FAILED without a readable draft, Try again finishes again. Back after the finish leads to the property. InspectionFinishTest passes unchanged and covers one run at a time and the second try (reviewer-verified against the diff)."
  - "A4 Attempt evidence holds the parts 1 to 7 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A5 The other tests of the inspection and navigation packages pass with their assertions unchanged (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test, facts that always read No items need attention, and an empty question. The new test fails on its first assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*"
dod_exit: 0
dod_assert: InspectionReviewTest passes - a complete draft tells its facts, and the question names the inspection, its property and the effect. The other tests of both packages pass unchanged, with InspectionFinishTest for one finish at a time. The DoD drives no composable; A2 to A4 cover that.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the facts do not count an adverse item (A1); they count each rated item (A1); one item reads as several (A1); the question names no address (A1); it does not name the effect (A1)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code. Close issue 771 when its three acceptance items hold.
---

# T2-CAP2-UI-REVIEW-FINISH

## Deliverable
`Finish inspection` with its question and its answer (issue #771, screen fix 8). After this card a user can finish an inspection.
Changed: `InspectionReviewScreen.kt`, the texts in `InspectionReview.kt` and `InspectionFinish.kt`, `AppHost.kt`, part 8 of the flow and the skill.

## Why
The finalizer of core and `InspectionFinish` are merged, and no screen calls them. A report needs a finished inspection.

## Design notes
- `InspectionFinish` holds one run at a time. The page retains it, so a new activity shows the run or its result and starts no second one.
- Core can finish the inspection and then fail to answer. The draft is gone then, so a new activity reads nothing. Its Try again runs the finish again, and core answers that the inspection is finished.
- Review can list no gap, and finalize can still refuse. Finalize also checks for a room without its record and for a status that the item does not allow. No page of the app writes such a draft. So R5 is a message and no dead end that a user meets in normal work.
- `context/DESIGN.md` replaces the inspection with `REPORT_EXPORT` after the finish. T3-REPORT-EXPORT-UI builds that page later. Until then Review says Inspection finished, and the user leaves it for the property.
- The confirm button repeats the verb of the action (`context/DESIGN.md`). The title is another text, so a screen reader does not say the same words twice.
- The kept place of the inspection goes after the finish, because nobody opens the draft again.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command, one after the other, with `-Ready 'Add property'`, `'Open property'`, `'Draft inspection'`, `'Draft'`, `'Draft ins'`, `'Draft i'` and `'Draf'`, each with a new output directory. These are parts 2 to 8.
5. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

Part 8 writes the other 90 ratings and the room photos of the test inspection into the database of the emulator, because 90 ratings by hand take longer than a recording. It changes only the inspection of this run. The page then reads them through core.
The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.
The drafter ran no emulator, so part 8 is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
The counts of parts 4 to 8 are exact. So each further run of part 8 needs new runs of parts 3 to 7 just before it.

## Order
- T2-CAP2-UI-REVIEW-PAGE merges before.
- This card changes `AppHost.kt`, the flow and the skill, so it runs beside no other card that changes one of them.
- The report page can follow: `AppServices.reportExports` exists since T3-REPORT-EXPORT-WIRING.

## Size estimate
A prototype changes 95 lines: `InspectionReviewScreen.kt` 50, `InspectionReview.kt` 11, `InspectionFinish.kt` 5, `AppHost.kt` 6, `InspectionReviewTest.kt` 9, the flow 8, the skill 6.
Checked by the drafter, 2026-12-28, with TestNG: all sources of `:app` compile, the tests of the inspection package pass, the new test fails on the stub of the RED, and each mutant of the hygiene line fails it. The flow script parses. The DoD command also passed with Gradle, on the tree that ends with this card. Not run: the flow.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.

## Attempt evidence
The RED commit is `48ec8cfa5`. The code, the flow and the skill are in `17d8cad87`. The later commits change only this card file.
The size is 111 changed lines by `git diff --numstat`, the card file not counted.

`InspectionReviewTest` has the new test `a complete draft tells how many items need attention, and the question names the inspection, its property and the effect`.

| Item | Proof | Result |
|---|---|---|
| A1 | `InspectionReviewTest` | passed |
| A2 | Device check, part 8 below, directly after part 7 with the same APK | exit 0, every row Met |
| A3 | The probes below for the focus, Back, the refusal, the second try and the new activity. By reading: the page keeps `InspectionFinish` with `retain`. The unchanged `InspectionFinishTest` passes | shown on the device |
| A4 | Device check, parts 1 to 7 below | exit 0 each, every row Met |
| A5 | The GREEN run below | passed |
| A6 | The RED run below | exit 1 |

GREEN: the `dod_command` on the code of `17d8cad87`, 2026-12-29T02:27Z: exit 0, 76 tests, 0 failures.
Selftest gates 1 and 7 on `17d8cad87`: `[SELFTEST-ONLY-PASS] gates=1,7`. `scripts/ui-verify-main-screen-checks.ps1`: `[UI-FLOW-CHECKS-PASS] 7 cases`.

### RED (A6)
The `dod_command` ran on `48ec8cfa5`, ended 2026-12-29T02:04Z: exit 1, 75 tests, 1 failure. That commit holds the new test, facts that always read No items need attention, and an empty question. The new test failed on its first assertion: `java.lang.AssertionError: expected [[No items need attention, 1 item needs attention, 2 items need attention]] but found [[No items need attention, No items need attention, No items need attention]]`.

### Mutants
They ran on `17d8cad87`, each on its own copy of `InspectionReview.kt` in one Gradle run, with the control green. The new test failed for each.

| Mutant | Assertion that failed |
|---|---|
| The facts do not count an adverse item | the three counts |
| The facts count each rated item | the three counts |
| One item reads as several | the three counts |
| The question names no address | the question |
| The question does not name the effect | the question |

The guard `catch (e: Throwable)` of `finish`: with `Exception` the test `a finish that ends in a throwable of the database library, which is no Exception, has no clear result` failed with `java.lang.Throwable: rollback`, 2026-12-29T02:27Z.
No unit test reaches the conditions of the composables. By reading: without `first == null` a question that a new activity restores could stand over a draft with gaps. Without `!finish.isRunning` a new activity could show `Couldn’t open the inspection` beside the progress. Without the check of the page in `AppHost.kt` a second tap in the same frame would also close the property.

### Changes to the prototype
- After a touch, Android gives a button no focus, so Cancel left `Finish inspection` without it (`probe1a`). The button now can have it.
- `InspectionFinish` counts the runs that ended. A finish can end within one frame, and the page would then miss a refusal and read no draft again.
- The page reads the address before it shows the draft, so the question always has it.
- A finish that ends in a throwable that is no `Exception` counts as no clear result. In `probe3a` and `probe5a` the app ended there: SQLDelight sets its transaction for the thread before it starts one. When the start fails, the next refusal on that thread throws `RollbackException`, which is a `Throwable`.
- A second read that fails after a refusal also says that the inspection could not be opened.
- `Open property` and Back leave Review one time.
- Part 8 compares counts of the ratings, notes, photos and finishes of all other inspections before its writes and at its end.

### Saves that still run
By reading `CapturePage.kt` and `CaptureScreen.kt`: the step `OpenReview` waits until no read or save runs and until typed text is stored. A chosen photo is stored first. A failed save or photo holds the step until the user answers. So Review opens with nothing left to store, and a pause that ends later finds no changed text. Core refuses each write to a finished inspection. I found no way to lose a rating, a note or a photo there.

### Probes before the device check
Own scripts on the emulator, 2026-12-29T02:07Z to 02:35Z. They are no counted runs. `probe3a` ran on an APK from before the change of the catch, `probe6a` on the APK of the counted runs. Another process held the database lock, so core could not start its write and answered only after a few seconds. The app has no added delay.
- The progress (`probe3a`): a dump just after the confirm showed `Finishing inspection…` with the focus and a disabled button. Back in that time changed nothing.
- No clear result (`probe3a`): the message had the focus, also after a second failure. The inspection was still a draft.
- A new activity during the run (`probe6a`): a picture shows only the progress. Then the message had the focus, and `Try again` stood there because the draft could not be read. A second try failed the same way.
- A lost answer (`probe6a`): with the inspection set to finished in the database, `Try again` showed `Inspection finished` with the focus, and the stored hash stayed.
- A refusal (`probe6a`): with a note removed behind the open page, core refused. The message had the focus, Review listed the item, and its row led to it with the focus.
- The question (`probe6a`): by keyboard, Cancel had the focus. After a touch, no node of the dialog has it, as in each dialog of the app. Cancel by touch, by keyboard, by Back and after a new activity gave `Finish inspection` the focus, and the inspection was still a draft.
- Two quick taps on the confirm button, two quick taps on `Open property` and two quick Backs after the finish (`probe6a`): one finished inspection, and the page of the property.

### Device check (A2, A4)
Serial `emulator-5580`, API 35, headless. No other listener held port 5037, 5580 or 5581 before the first run. The physical phone was not used.
The emulator ran from a copy of its data on D: (`ANDROID_AVD_HOME=D:\k\avd-d\avd`), because C: is nearly full.
The APK is the build of the code of `17d8cad87`, sha256 `6df916b71ce9773c9371687df89d6e2a381653bbf723b600b5cc713bb09ce4d8`. The counted runs, and none of them failed: `part3-1a` to `part8-1a` directly after each other, and then `part1-1a` and `part2-1a`.
I looked at each picture. They show the pages that the rows name. In part 8 the picture `cancelled` shows the button lighter, because it has the focus.
Part 8 ends with no error, so the database held one finished inspection with its hash for this address, and the counts of the other inspections were the same as before its writes. It wrote the other ratings, two corrections and the room photos into the database for this inspection only. The finish itself ran through the page and core.

Part 1, `part1-1a`, 2026-12-29T03:07:24Z to 2026-12-29T03:11:08Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `25b62ca3cd006b3a466a8c782bb310ea3d8ebb6fb5eb66c8e0958cfbd697ff88` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `07aa722a71b039c44a24f23c0556694f36c7129b13e59d14587144229159df4e` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `9142080105be8099ac5d680bd1f7ed6a990c6195728337c5e6eea488856069f9` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `30bd2f649cc36bb9b183684569f000da1699615dd7be94c46ac649fb80e5b46c` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `9142080105be8099ac5d680bd1f7ed6a990c6195728337c5e6eea488856069f9` | Met |
| quality-Medium | above:Photo quality|New photo quality, seen:Medium, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Medium=True, no:Schedule=True, no:Settings=True | quality-Medium.png sha256 `6f0a744ee3d6b0fe3b0d08dfb8c9c280b2368b106b464ab30965f663a555ce59` | Met |
| left-Medium | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Medium.png sha256 `b60ed045f3cb4f1bf3557a0d92dd067caa93c3f14cf8b4021e207a55d2e55cb2` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `a1279433e7512007f96ba4a379896ae6fe87441dd9261a91c85e343216aae6d4` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `771a1b5eeb78d3ef1e5c950ec8957608e665d7169f335f3be80f57b19093e61c` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `a1279433e7512007f96ba4a379896ae6fe87441dd9261a91c85e343216aae6d4` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `a1279433e7512007f96ba4a379896ae6fe87441dd9261a91c85e343216aae6d4` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `043dd2680201ed20f2093509f5a15bee6a233d33e7b3e989ce61e60fd3fdc1b9` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `162d181a9c612bcaf139984b89cf07632d302f155ca9aa985ab59cc01f5a6672` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `a62ea526c5b53b970c67be83e0f4f41b985d0c57df64f2473066bf5a5300eb56` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `5c430abb1a82116ff5437175606aae8afcacb412598a8707fc78be751488c177` | Met |
| video | finished file that lasts to the step-3 tap (131.2 s) | 141 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `117837ccbcd4c9fcb6de50a646e66c0a46dd2ccdecd3b3183a355f8d9490c64a` | Met |

Part 2, `part2-1a`, 2026-12-29T03:11:09Z to 2026-12-29T03:16:33Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `cbb17169c4970da72a97b6266c9050e992dd2310c64739c03079cf0827cac3f8` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `a6daedb14f2100e4d9ac7d9505a6655124ce5940eee78fada68db49f536dab4a` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `48c07bce2fe0736093154b5632d6b3b5dc2369215663bd5df54878c47b7e706c` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `15e9f7ae3eb00beba8463b396710370f0b1837f3f13696b7aa1ccadae4978ea5` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `99c1bb324e6ca3bdb89be300ff34123520a45face3afc7b6f7bafb3ddbc7bcd7` | Met |
| large | seen:1 Rimu Road 348969667, seen:Cancel, seen:Save property | seen:1 Rimu Road 348969667=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `066f1554dfbb463dc809fb6df1f16e1d13aaaf8264b23f9fd8cf7faf8b6c4596` | Met |
| saved | once:1 Rimu Road 348969667, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 348969667=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `abcd2110c3e84c11d7dcf4c4044d3d706d25c755e237b04c4e5462e2ed113e49` | Met |
| hub | above:Property|1 Rimu Road 348969667, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 348969667=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `d9f597333e05a15cf6d4937305bb838c884bf450861cce8289774f510d147326` | Met |
| list | seen:1 Rimu Road 348969667, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 348969667=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `c3579db1e97651d9ea9425cfd18427c9502393dd528ef1bcf2cb74a79a5a9e98` | Met |
| schedule-row | seen:1 Rimu Road 348969667, no:Not available in this version, no:Open property | seen:1 Rimu Road 348969667=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `a1b94c384804dee26582b19485f9e65ab94b7e4afb528952ed26f0400026dbd7` | Met |
| opened | above:Property|1 Rimu Road 348969667, seen:Property, seen:1 Rimu Road 348969667, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 348969667=True, seen:Property=True, seen:1 Rimu Road 348969667=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `d9f597333e05a15cf6d4937305bb838c884bf450861cce8289774f510d147326` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `c3579db1e97651d9ea9425cfd18427c9502393dd528ef1bcf2cb74a79a5a9e98` | Met |
| video | finished file that lasts to the returned tap (205 s) | 209.5 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `dffa14f4212235fbb558f039c2ca68eed210220fcfb3c6a0832c242e35597dd6` | Met |

Part 3, `part3-1a`, 2026-12-29T02:39:52Z to 2026-12-29T02:45:37Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 348971571, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 29, 2026, above:December 29, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 348971571=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 29, 2026=True, above:December 29, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `135d8e3fde4ce0cf3fce72cfaa0d61904c3b26f5f2dfb3bd0a93df11261ce9e6` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `80b2fb9d693e6734b6e5ae7c750ee0009477c873926fd265f71de666ca7ce58f` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings Â· 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings Â· 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `ab75fa282a1b3b4e0bfa4ac250eb6d7c7f794d9afe50b261fc73a5ec4ca3bbc6` | Met |
| draft | above:Property|1 Rimu Road 348971571, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348971571=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `d1ce3e0e6fc1a5eca75623020f5340e1a3da8a8873097b7675ff01fdcfa0118e` | Met |
| list | seen:1 Rimu Road 348971571, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 348971571=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `4efb7dbd43a63a460c88e6eb7f126372f3059352ab1aa8cce2fe90e9203ee2ee` | Met |
| video | finished file that lasts to the list tap (189.3 s) | 259.3 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `320a20703b17ec2c8a44a6ba5bedde74e6e2fe1630ae4f1cf61162bf92cdeb6b` | Met |

Part 4, `part4-1a`, 2026-12-29T02:45:38Z to 2026-12-29T02:48:41Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings Â· 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings Â· 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `40f0d33e68bb5c517e3918d2e40575e2839cdcf7a7bc11af7af6d41ea7c36841` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `d717f9be65a51d258fddeb9eed5cea8bed684b0b7fc3eb740a80caa1200e72af` | Met |
| ok | seen:91 ratings Â· 8 photos missing, seen:Lounge 1/10 | seen:91 ratings Â· 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `3aaf5264e07a9c9485608f465b11f76b3320f5c5cd4a6f1dc66c0a850bfd3a5a` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `ad0d30b8f30e98c1ab2d7dd37210130a4803cfbc72b070289e1f14a2b4b0111c` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `ff39d538c5f3de61ad3cf9020b44786c7ec78d07d775d37a354d46a3855e4e01` | Met |
| fair | seen:91 ratings Â· 9 photos Â· 1 note missing, seen:Lounge 0/10, seen:Fair Â· Photo needed Â· Note needed, seen:Saved on this device, no:Poor | seen:91 ratings Â· 9 photos Â· 1 note missing=True, seen:Lounge 0/10=True, seen:Fair Â· Photo needed Â· Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `9f771bf246cedbe607e03ed0a3e6feac44a3bf3ab479cb06416851e381fa194b` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `5b3295e1d4029ebb2673b3b990c4cf50a67e02b257e2d7f34f6d37d79d180a26` | Met |
| kept | seen:91 ratings Â· 9 photos missing, seen:Lounge 0/10, seen:Fair Â· Photo needed, no:Fair Â· Photo needed Â· Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings Â· 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair Â· Photo needed=True, no:Fair Â· Photo needed Â· Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `120131995cc9f41126ab686bfbde9d3545651662224bf6b43c2c85c5b49ec438` | Met |
| left | above:Property|1 Rimu Road 348971571, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348971571=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `104f0d24da82e30d6347a5f1afdef14aa3db958554af549e8a351e8bd0455e64` | Met |
| video | finished file that lasts to the left tap (116.7 s) | 121.2 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `2b587092d7a1b735380e044e94eb9cfe525044f4def853b9508d85550bb95af0` | Met |

Part 5, `part5-1a`, 2026-12-29T02:48:42Z to 2026-12-29T02:52:12Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `bd1b18c5034f7e05f78adebb0995601223bf5e8d7d28a9653fe11dda51d6cd63` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `70b9bffd95a87db255cacb88127ccee80f0394c63fb383719eebbd8b8e612766` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `5d3223c7db4d67eea2077bde82918ecdf13bb9fa780e93f0a935140751e82f94` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair Â· , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair Â· =True, seen:Note=True | place.png sha256 `93cfec2553f67b0e8a15120399f01693b1fe4a820c92504af296a3594b1d9a97` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair Â· , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair Â· =True, seen:Note=True | restored.png sha256 `93cfec2553f67b0e8a15120399f01693b1fe4a820c92504af296a3594b1d9a97` | Met |
| end | above:Property|1 Rimu Road 348971571, seen:Continue inspection | above:Property|1 Rimu Road 348971571=True, seen:Continue inspection=True | end.png sha256 `a954d0c560abd56f374319c1c09a94b4ebbb6ba4df533ee694c1f67bd87e1026` | Met |
| video | finished file that lasts to the end tap (134 s) | 143.4 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `1e1a666313dab3b88c4223e22c71196c911ae4166dd63540d96e47482a96398c` | Met |

Part 6, `part6-1a`, 2026-12-29T02:52:12Z to 2026-12-29T02:57:25Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| needed | seen:90 ratings Â· 10 photos Â· 1 note missing, seen:Import photo | seen:90 ratings Â· 10 photos Â· 1 note missing=True, seen:Import photo=True | needed.png sha256 `cec7dcc16a36e4e2a7c9d2fb0a1fc393ad721eebceca2444c20e87bd41d8dca7` | Met |
| room-photo | no:Import room photo, no:Couldn, seen:Saved on this device | no:Import room photo=True, no:Couldn=True, seen:Saved on this device=True | room-photo.png sha256 `b8ebaebf86828b0af2abe49dc02b058a2b5cfb1670d7b3444f5b6f26f2888c87` | Met |
| used | seen:Couldnât save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., seen:Try again | seen:Couldnât save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, seen:Try again=True | used.png sha256 `1dd890d775e6d8553ac404faaa4fd4642ab23ed3882dd918947b35c29aca05cc` | Met |
| scrolled | seen:Couldnât save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., no:Doors & door furniture condition, seen:Overall kitchen & dining photo record | seen:Couldnât save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, no:Doors & door furniture condition=True, seen:Overall kitchen & dining photo record=True | scrolled.png sha256 `d5a9af9618e4219da90597d800bca2bb02239efc47222606dfc046c5ac2d4312` | Met |
| given-up | no:Couldn, seen:Doors & door furniture condition, seen:Import photo, seen:90 ratings Â· 9 photos Â· 1 note missing | no:Couldn=True, seen:Doors & door furniture condition=True, seen:Import photo=True, seen:90 ratings Â· 9 photos Â· 1 note missing=True | given-up.png sha256 `ed48f60d7c20724d2d5253f2ecd8f036c5bbcf3e7049b3884e6c33d3f137b39d` | Met |
| item-photo | no:Import photo, no:Couldn, seen:Saved on this device | no:Import photo=True, no:Couldn=True, seen:Saved on this device=True | item-photo.png sha256 `0940d4798b577d65672260d17423c0debf354d689919ad34e0461d25a871edae` | Met |
| left | above:Property|1 Rimu Road 348971571, seen:Continue inspection | above:Property|1 Rimu Road 348971571=True, seen:Continue inspection=True | left.png sha256 `07910afacafe2e4b140213af050130f493cb50dbba368f3fa5a4e09dea4c41fa` | Met |
| video | finished file that lasts to the left tap (220.7 s) | 230.2 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `0fb4b6020e30e6d5aae0a2561a5216c6e9b8e1ec70de1afd8da3d9f00875a970` | Met |

Part 7, `part7-1a`, 2026-12-29T02:57:26Z to 2026-12-29T03:03:40Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| dock | seen:Review 92 missing items, seen:Previous room, no:Next room | seen:Review 92 missing items=True, seen:Previous room=True, no:Next room=True | dock.png sha256 `f2c85b5c65453dcf3d9b5b8818ed448d4e2dff5edc728d59d64d57a3884a65e9` | Met |
| review | seen:Lounge, seen:Walls & ceiling condition, seen:Photo needed, seen:Fix, seen:Review 92 missing items, no:Finish inspection | seen:Lounge=True, seen:Walls & ceiling condition=True, seen:Photo needed=True, seen:Fix=True, seen:Review 92 missing items=True, no:Finish inspection=True | review.png sha256 `a73bcbe58e6ccbeb3a6e79cfb2e4defd6613214c12ff4875a3c96688e60eb6b1` | Met |
| back | seen:Review 92 missing items | seen:Review 92 missing items=True | back.png sha256 `87f333e26f8f71d0f2962aa5169b3ba27b4fdb3f47a6969b65c1b16af32f1364` | Met |
| end | seen:Overall hallway photo record, no:Blinds and curtains, seen:Import room photo, seen:Review 92 missing items | seen:Overall hallway photo record=True, no:Blinds and curtains=True, seen:Import room photo=True, seen:Review 92 missing items=True | end.png sha256 `f293bb825bfaa0d7f6204d116f646db7b3b5e71531665855418f64ccf20a9d59` | Met |
| far | seen:Sink & benchtops, no:Cupboards & drawers, seen:Previous room | seen:Sink & benchtops=True, no:Cupboards & drawers=True, seen:Previous room=True | far.png sha256 `5f8b63f8bc245006d79b4a7d7c8d2e3d38f533b7aab28e4b08281f908fde5206` | Met |
| fix | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | fix.png sha256 `96dc05562634bb7c57e61a16adb39941e3bcf8d1e72d3f6392d3889c04c42b39` | Met |
| first | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | first.png sha256 `5cd21469921eae009e9525cd651049a4c3b5c1f319dacd6950620a2ff3cd51f5` | Met |
| left | above:Property|1 Rimu Road 348971571, seen:Continue inspection | above:Property|1 Rimu Road 348971571=True, seen:Continue inspection=True | left.png sha256 `e81895088bfe891d62c1b5f9c55ab4978626348ba4a277d21dde39a1b6ba1482` | Met |
| video | finished file that lasts to the left tap (281.2 s) | 290.1 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `83f371a4c69687f62f6ebe7ba31935a14427717905330fd4749868ee02a001dd` | Met |

Part 8, `part8-1a`, 2026-12-29T03:03:40Z to 2026-12-29T03:07:23Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| ready | seen:92 of 92 items complete, seen:All required evidence captured, seen:Saved on this device, seen:1 item needs attention, no:Fix | seen:92 of 92 items complete=True, seen:All required evidence captured=True, seen:Saved on this device=True, seen:1 item needs attention=True, no:Fix=True | ready.png sha256 `bba0173837e1f7658cecdef6350be7e28cd87cfcf47b9f94d2b8f0da9874a1ef` | Met |
| ask | seen:Make this inspection read-only?, seen:The routine inspection of 1 Rimu Road 348971571 becomes read-only, seen:Finish inspection | seen:Make this inspection read-only?=True, seen:The routine inspection of 1 Rimu Road 348971571 becomes read-only=True, seen:Finish inspection=True | ask.png sha256 `12ec2d20b0fdcb53f898d13c42e6a0ad96f56ba732f360ca22fcf978d3285076` | Met |
| cancelled | seen:Finish inspection, no:Cancel | seen:Finish inspection=True, no:Cancel=True | cancelled.png sha256 `e3fd24114a2d6351824b2ee462b0623bafdff875f76f56beb91eb3d0f7efd6c1` | Met |
| finished | seen:Open property, no:Couldn, no:Finish inspection | seen:Open property=True, no:Couldn=True, no:Finish inspection=True | finished.png sha256 `c6f1f01c8d2086b497b905f5e630101cb70596ef33c2dd1d667f7fecfc6290e4` | Met |
| property | seen:1 Rimu Road 348971571, no:Continue inspection | seen:1 Rimu Road 348971571=True, no:Continue inspection=True | property.png sha256 `c13027c66cb3d1aa28660ca1f1a26d0252a77aad727d43372545541d756bda07` | Met |
| video | finished file that lasts to the property tap (120.4 s) | 129.5 s, recorder at property alive, at the end gone, error:  | video.mp4 sha256 `1005829fb9b143cca6586847a4e421e2e62606218790a643fdf0088dce646d9b` | Met |
