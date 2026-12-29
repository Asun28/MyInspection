---
id: T2-CAP2-UI-REVIEW-PAGE
title: The last room of an inspection opens Review, which lists each item with missing evidence and goes back to the item that the user chooses
status: todo
depends_on: [T2-CAP2-UI-PHOTO-ADD, T2-CAP2-UI-REVIEW-RULES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionReviewScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionReview.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/InspectionReviewTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-REVIEW-PAGE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'InspectionReview\\|INSPECTION_REVIEW\\|CaptureScreen(' on eac29685a with the prototypes of the waiting cards (2026-12-28), android/app/src: InspectionReview.kt and its test, and no screen. CaptureScreen has one caller, AppHost.kt. AppPage has no Review."
requirements:
  - R1. In the last room, the page of an inspection shall show Review N missing items in the place of Next room, and Review inspection when core reports no gap.
  - R2. WHEN the user chooses that action, the page shall store each answer and photo first and then open Review.
  - R3. Review shall show how many of all items are complete. Under the name of each room it shall list each item with a gap, with the exact missing evidence and Fix.
  - R4. WHEN the user chooses a row, the app shall go back to the inspection, show the room of that row with its item first, and give the name of the item the focus.
  - R5. While an item has a gap, the primary action of Review shall read Review N missing items and do the same for the first row.
  - R6. WHEN the user goes Back from Review, the inspection shall show the place that the user left.
  - R7. IF the draft cannot be read, THEN Review shall say so and offer Try again.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A gap that the page finds by itself, or a write to the inspection
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Finish inspection: T2-CAP2-UI-REVIEW-FINISH. Until then a complete inspection shows its count and All required evidence captured, and no action"
  - "The tap on the missing evidence above the rooms: T2-CAP2-UI-GAP-JUMP"
  - "Focus on the exact button of a gap: the row gives the focus to the name of the item, and its buttons follow it (context/DESIGN.md, Missing-item jump)"
acceptance:
  - "A1 [R1][R4] InspectionReviewTest - the label of the action counts the items with a gap, and reads Review inspection without one. The place of a row is its room with its item first, and the capture page gives that item the focus (dod)."
  - "A2 [R1][R3][R4][R6] Attempt evidence holds part 7 of section Device check on the candidate APK, run directly after part 6 with the same APK: exit 0, every row Met. After Back each text of the inspection stands where it stood before (reviewer-verified against the diff)."
  - "A3 [R2][R5][R7] The action asks CapturePage for a step, and only that step opens Review. CapturePageTest covers a waiting step during a save, with typed text, and after a failed save or photo. The primary action calls the same function as the first row, and a failed read shows its message with Try again (reviewer-verified against the diff)."
  - "A4 Attempt evidence holds the parts 1 to 6 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A5 The other tests of the inspection and navigation packages pass with their assertions unchanged (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test, a label that always reads Review inspection, and a place without an item. The new test fails on its first assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*"
dod_exit: 0
dod_assert: InspectionReviewTest passes - the last room offers the review with the number of items that still need evidence, and a row opens its room at its item. The other tests of both packages pass unchanged. The DoD drives no composable; A2 to A4 cover that.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a complete draft reads Finish inspection in the last room (A1); a draft with gaps reads Review inspection (A1); the place names no item for the focus (A1); the item is not the first on the screen (A1)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-REVIEW-PAGE

## Deliverable
The page `INSPECTION_REVIEW` of `context/DESIGN.md` for a draft with missing evidence (issue #771, screen fix 8).
New: `InspectionReviewScreen.kt`. Changed: the action of the last room, the route, part 7 of the flow and the skill.

## Why
T2-CAP2-UI-REVIEW-RULES made the texts of Review, and no page shows them. With the photo control each gap can be closed, and Review is the only way to `Finish inspection`.

## Design notes
- The page of the inspection asks its own step for Review. So a running save, typed text and a failed save hold it, as they hold Save and exit.
- `Fix` writes the kept place of the inspection (T2-CAP2-UI-RESUME-PLACE) and goes back. That page then opens at the row and gives its item the focus, with the code that it has. So this card does not wait for T2-CAP2-UI-GAP-JUMP.
- `AppHost` drops the saved state of the covered page before that. Otherwise the room that the user left comes before the kept place.
- Back drops no state, so the page returns to its place.
- Review reads the draft itself each time it opens. A change in the inspection is then on it.
- The dock has one primary action (`context/DESIGN.md`), so only the last room offers Review.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command, one after the other, with `-Ready 'Add property'`, `'Open property'`, `'Draft inspection'`, `'Draft'`, `'Draft ins'` and `'Draft i'`, each with a new output directory. These are parts 2 to 7.
5. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.
The drafter ran no emulator, so part 7 is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
The counts of parts 4 to 7 are exact. So each further run of part 7 needs new runs of parts 3 to 6 just before it.

## Order
- T2-CAP2-UI-PHOTO-ADD merges before: it changes the same files, and without it no photo gap can be closed.
- This card changes `CaptureScreen.kt`, `AppHost.kt`, the flow and the skill, so it runs beside no other card that changes one of them.
- T2-CAP2-UI-REVIEW-FINISH follows.

## Size estimate
A prototype changes 86 lines: `InspectionReviewScreen.kt` 34, `InspectionReview.kt` 8, `CaptureScreen.kt` 9, `AppHost.kt` 7, `AppNavigation.kt` 1, `InspectionReviewTest.kt` 16, the flow 5, the skill 6.
Checked by the drafter, 2026-12-28, with TestNG: all sources of `:app` compile, the tests of the inspection package pass, the new test fails on the stub of the RED, and each mutant of the hygiene line fails it. The flow script parses. The DoD command also passed with Gradle, on the tree that ends with this card. Not run: the flow.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.

## Attempt evidence
The RED commit is `8f92754bc`. The code, the flow and the skill are in `de292a9dd`. The review found that a row for the last item of a room does not put that item first. `2f7f12d6e` adds the step of part 7 that shows it, and `df41d021d` is the repair. The other commits change only this card file.
The size is 97 changed lines by `git diff --numstat`, the card file not counted.

`InspectionReviewTest` has the new test `the last room offers the review, and Fix opens the room of the row at its item, which takes the focus`.

| Item | Proof | Result |
|---|---|---|
| A1 | `InspectionReviewTest` | passed |
| A2 | Device check, part 7 below | exit 0, every row Met |
| A3 | By reading: `CaptureScreen.kt` asks for the step `OpenReview` and calls `onReview` only when the page gives that step. The unchanged `CapturePageTest` covers a waiting step during a save, with typed text, and after a failed save or photo. The primary action and the rows call `onFix`. The probe below shows the failed read | read |
| A4 | Device check, parts 1 to 6 below | exit 0 each, every row Met |
| A5 | The GREEN run below | passed |
| A6 | The RED run below | exit 1 |

GREEN: the `dod_command` with `--rerun` on `df41d021d`, 2026-12-29T01:17Z: exit 0, 74 tests, 0 failures.
Selftest gates 1 and 7 on `df41d021d`: `[SELFTEST-ONLY-PASS] gates=1,7`. `scripts/ui-verify-main-screen-checks.ps1`: `[UI-FLOW-CHECKS-PASS] 7 cases`.

### RED (A6)
The `dod_command` ran on `8f92754bc`, ended 2026-12-29T00:22Z: exit 1, 74 tests, 1 failure. That commit holds the new test, a label that always reads Review inspection, and a place without an item. The new test failed on its first assertion: `java.lang.AssertionError: expected [[Review 1 missing item, Review inspection]] but found [[Review inspection, Review inspection]]`.

### RED of the repair (R4)
Part 7 on the APK from before the repair (sha256 `fbddd83604f7f087b01ea1cd505c778c246d301ae3e2f9fac8874eff8e6c62e1`), `red7-a`, 2026-12-29T01:10Z to 01:16Z: driver exit 2. After the row of the last item, the row `end` was Not Met: `Blinds and curtains`, the item before it, was still on the screen. Every other row was Met. This run started from the inspection that part 7 had left in Lounge, so its copy of the flow resumes there and not in Kitchen-dining.
The last entry of a room is now at least as high as the list, so each item can be the first on the screen. A user can scroll a room until only its last item shows.

### Mutants
They ran on `de292a9dd`. `InspectionReview.kt` and its test have not changed since. Each one ran on its own copy of `InspectionReview.kt` in one Gradle run, with the control green. The new test failed for each.

| Mutant | Assertion that failed |
|---|---|
| A complete draft reads Finish inspection | the label |
| A draft with gaps reads Review inspection | the label |
| A draft with one gap counts as complete | the label |
| The place names no item for the focus | the place |
| The item is not the first on the screen | the place |

No unit test reaches the conditions of the composables. By reading: without the check `review.missing == 0`, `All required evidence captured` would show with gaps. Without `isRead`, the message of a failed read would show during the first read. Without `used = null` at the step, a choice whose item was scrolled away before its save ended would move the page after Back.

### Changes to the prototype
- Review keeps its message and `Try again` on the page during a second read, so the button keeps the focus when that read fails too.
- The step to Review drops a waiting choice, as the step to another room does.
- Part 7 also opens an item far down in the second room (`far`), the last item of the last room (`end`), and uses the primary action (`first`). It scrolls the last room further before Review opens.

### Probes before the device check
Own scripts on the emulator with the APK sha256 `fbddd83604f7f087b01ea1cd505c778c246d301ae3e2f9fac8874eff8e6c62e1`, 2026-12-29T00:24Z to 00:34Z. They are no counted runs.
- `probe1-a`: the name of the item had the focus after the primary action, after a row far down in another room, and after the last row of the last room, which was also the room on the screen. That last item was not the first on the screen, which the repair corrects. After Back the item that was used last had the focus, and every text stood where it stood before.
- `probe3-a`: with the table of the answers renamed, Review showed its message with `Try again`. After Enter on `Try again` the second read failed too, and the button kept the focus. With the table back, `Try again` showed the list. Then Android ended the process behind Review: the app opened at Review again, and a row gave its item the focus.
- `probe2-a` stopped before its first step, because its script named the wrong room.

### Device check (A2, A4)
Serial `emulator-5580`, API 35, headless. No other listener held port 5037, 5580 or 5581 before the first run. The physical phone was not used.
The emulator ran from a copy of its data on D: (`ANDROID_AVD_HOME=D:\k\avd-d\avd`), because C: is nearly full.
The APK is the build of `df41d021d`, sha256 `0596f98347e0ae29a76a7b1c8fac647ec9e641b19f0d4336786959f795401ed1`. The counted runs, and none of them failed: `part3-3a`, `part4-3a`, `part5-3a`, `part6-3a` and `part7-3a` directly after each other, and then `part1-3a` and `part2-3a`.
The same seven parts had also passed on the APK from before the repair; those runs are not counted. I looked at each picture. They show the pages that the rows name. In part 7 the rows `dock` and `back` show the same place, and the rows `end`, `far`, `fix` and `first` show the chosen item as the first one.

Part 1, `part1-3a`, 2026-12-29T01:40:48Z to 2026-12-29T01:44:01Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `8a2275205a444b8dcf67b8f1cc32e40862678359125e5ecfc10bbe6d3ce98ac9` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `881ea107bed99bfe3d6bb8cbf112de5b5ce643a83c1c0c1ceba0fd7411924d3e` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `ade5b2cb74d285bb8be2a2e5faf8d7502fb5a05e9963e98ebd4043ae41f1a85d` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `823884acaaed6f37127f34760f75476c360a9e9e8eb97d60221fa65a3acf60a2` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `ade5b2cb74d285bb8be2a2e5faf8d7502fb5a05e9963e98ebd4043ae41f1a85d` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `2f65b30811b8bdad8adcf27c1363fec120ae39a5b0dbc21f390648e576654258` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `d2e67dc21dc53e35c118375be81e7f20522aa2935424422fad8f1da95de60fc3` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `45da5e2bd77c91b228278f7d7f20ba49a016dde3937d5627b6050f1fb36e423e` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `9389dbf73fe18f1168e2afa6694286430931a9c13e452170a9f708b3299b7cd2` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `45da5e2bd77c91b228278f7d7f20ba49a016dde3937d5627b6050f1fb36e423e` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `45da5e2bd77c91b228278f7d7f20ba49a016dde3937d5627b6050f1fb36e423e` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `88cc7473875aaf153f0fbf73d01e16b727c91d83793886e1aeba53327d8a17de` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `88cc7473875aaf153f0fbf73d01e16b727c91d83793886e1aeba53327d8a17de` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `1c714e7b4cc0a238af8451dcbe4f8dda5084e0b0095d4a53eb59e62ef229b57c` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `3e76c9dd9aa7bcad044b1edfc4832a79dd3ffbfbe6a24f9e794e7fe08130169f` | Met |
| video | finished file that lasts to the step-3 tap (119.5 s) | 127.3 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `b99316a11ee3651480d1bd04eab51c34939a93364c0039d3e6e98e9b4780ca24` | Met |

Part 2, `part2-3a`, 2026-12-29T01:44:02Z to 2026-12-29T01:48:06Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `4199709587af4505a60390b58f70e9cd4c62e329e67802210df25f31d70070b8` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `67e41f9385f46eadc97e0e68de121b67b91932a6d6171741d2829596dc8c3d20` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `76b7823f726de79dfcbedfb537b709950028551a80b75db29eb0204aab48595d` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `ccaef815854e4209f3cf3d6430d9e8e45cda860910de737dc80e8cbfc97413e5` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `ec161176b8b7891f5c1b2f8e85df3f388d29607614842f3b59f71c604ca03ef1` | Met |
| large | seen:1 Rimu Road 348974941, seen:Cancel, seen:Save property | seen:1 Rimu Road 348974941=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `7f7a387b248dcba031823df8ca7ece81e463ecd27bc55e7ace771e2c00a67e1d` | Met |
| saved | once:1 Rimu Road 348974941, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 348974941=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `e4e355868f05999f7f0fbc2b4f306286b6cca54a2b0c7557156b8932f0c53727` | Met |
| hub | above:Property|1 Rimu Road 348974941, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 348974941=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `895f72c4adb9e51d00877dff3831e1cf522da404c8962cd04f5c4d82b066f337` | Met |
| list | seen:1 Rimu Road 348974941, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 348974941=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `0b36aa028bde44e8f50a0f80bb5bf494c29d2b5358bdb56bf4dbb90799b4118f` | Met |
| schedule-row | seen:1 Rimu Road 348974941, no:Not available in this version, no:Open property | seen:1 Rimu Road 348974941=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `2a9edcb16e4060b12eeb057e8bf711713657317b45bd830c21ff782bac84381c` | Met |
| opened | above:Property|1 Rimu Road 348974941, seen:Property, seen:1 Rimu Road 348974941, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 348974941=True, seen:Property=True, seen:1 Rimu Road 348974941=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `895f72c4adb9e51d00877dff3831e1cf522da404c8962cd04f5c4d82b066f337` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `e207fdbb4fa0060094c649d64b620cffdfa3ef07b8987366e89f869bb88ec792` | Met |
| video | finished file that lasts to the returned tap (174 s) | 178.3 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `f00dccdd61b0194c94dea30cbfd3877e5e95d6df117a9fbdd45e207c125a4d10` | Met |

Part 3, `part3-3a`, 2026-12-29T01:19:28Z to 2026-12-29T01:24:38Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 348976415, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 29, 2026, above:December 29, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 348976415=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 29, 2026=True, above:December 29, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `c23a17a59dde38cd6666ff524e14e1339ec5078227e4e1a28cf7d1ff252b13df` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `a8a94972ac2dbb920022c1c63fbaf5714b01c8e8495119972567075420a4d5d6` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings Â· 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings Â· 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `91d46a45f608202dce609d103cea9a32fa7c063bdf1dfdcf90b142df63365485` | Met |
| draft | above:Property|1 Rimu Road 348976415, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348976415=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `fb07805d1f5b3a4e4ed758988d1345402bb7fa6a78290c919cbf239acc57949a` | Met |
| list | seen:1 Rimu Road 348976415, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 348976415=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `9644476b84a24c24916ccda4b7f65a079aa2c4bb96e6eb77614528e588ba6ad8` | Met |
| video | finished file that lasts to the list tap (172.1 s) | 244.9 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `228446d64e76226b24c3928e9e976e0f288a957fd18f98b40fd83dcb5ec79017` | Met |

Part 4, `part4-3a`, 2026-12-29T01:24:39Z to 2026-12-29T01:27:37Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings Â· 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings Â· 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `296999bca5a1cc34c6c9267d2f0485d64e38e4ddcdeb7306403ddf59399455e6` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `0059c20c9e728b7258678dca919ff2e6e98ad59118968a5fd4545269ce071b00` | Met |
| ok | seen:91 ratings Â· 8 photos missing, seen:Lounge 1/10 | seen:91 ratings Â· 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `83a9059955d945a78abeeeafec309158b1fe1435de6d78b29474fd53fb9a82bd` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `e66181a7c783f702da435ee06c5317759daaf03aeb95501952e4c3541f65d714` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `48ceae02cf9e90c553c5a9f1283bddae1f331f525e8302b74b1aa4b966122359` | Met |
| fair | seen:91 ratings Â· 9 photos Â· 1 note missing, seen:Lounge 0/10, seen:Fair Â· Photo needed Â· Note needed, seen:Saved on this device, no:Poor | seen:91 ratings Â· 9 photos Â· 1 note missing=True, seen:Lounge 0/10=True, seen:Fair Â· Photo needed Â· Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `b5a450a89b6534b035c6f69eb16c51132d561173c97cb7790a14af5d610bdb80` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `51ed286232bf81552ff5583d6c9eef5db0a8fa9a1641ab9fa710fc810a0e60dd` | Met |
| kept | seen:91 ratings Â· 9 photos missing, seen:Lounge 0/10, seen:Fair Â· Photo needed, no:Fair Â· Photo needed Â· Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings Â· 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair Â· Photo needed=True, no:Fair Â· Photo needed Â· Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `68fdba882dabf02a55901be2bdabf71bbcee3d3c585a8609e5c128b32e219c74` | Met |
| left | above:Property|1 Rimu Road 348976415, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348976415=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `fc06431582a4a66539ae9b981a154051884a0265f5fc20b2fc71a74e4dd3afb2` | Met |
| video | finished file that lasts to the left tap (114.8 s) | 119.2 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `b8a264087413dc5200404b50a937d4c8cb8ef94dc8bd8a5161de240773b38766` | Met |

Part 5, `part5-3a`, 2026-12-29T01:27:37Z to 2026-12-29T01:31:01Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `68b13727813d9bec4d3ed933368347fe24aff45d0a38d49ae1f0bc547e7d05c8` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `af448cfee084615eb2cb90a61ed7ac7f41e752c5731fb97139c1d10079ccb565` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `580dd0c497e7cf13228491335c929a11a26cd3a0817ced5fbb36d03fbb439e63` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair Â· , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair Â· =True, seen:Note=True | place.png sha256 `927bae78b178b9e7e14ff5459abfd5129dee9911ee20eebdac7b2a8a63a52d37` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair Â· , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair Â· =True, seen:Note=True | restored.png sha256 `927bae78b178b9e7e14ff5459abfd5129dee9911ee20eebdac7b2a8a63a52d37` | Met |
| end | above:Property|1 Rimu Road 348976415, seen:Continue inspection | above:Property|1 Rimu Road 348976415=True, seen:Continue inspection=True | end.png sha256 `5eb5bcd6e2d62845e2c4687ee4fcd9b8c9a3337a22cb9b74ab567e2e2adb03c3` | Met |
| video | finished file that lasts to the end tap (127.3 s) | 135.8 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `fa0e1a46213ba3a3e670750f40701f27b28db600658c9fd0dc855e815569ba2a` | Met |

Part 6, `part6-3a`, 2026-12-29T01:31:01Z to 2026-12-29T01:35:05Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| needed | seen:90 ratings Â· 10 photos Â· 1 note missing, seen:Import photo | seen:90 ratings Â· 10 photos Â· 1 note missing=True, seen:Import photo=True | needed.png sha256 `0a95b38fce8abb78fe2e0529c9266a97fc2d0a028c26edd80e1727e8e4af8816` | Met |
| room-photo | no:Import room photo, no:Couldn, seen:Saved on this device | no:Import room photo=True, no:Couldn=True, seen:Saved on this device=True | room-photo.png sha256 `f148f932a10e658340c0b6edc9ef76e7ca83eac005d54dc6e0dabca731bfebc6` | Met |
| used | seen:Couldnât save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., seen:Try again | seen:Couldnât save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, seen:Try again=True | used.png sha256 `c55fc7e9c3ca5d1d161019a0c1c7e303544b056a11c3401b71ed1a5fd7504a5f` | Met |
| scrolled | seen:Couldnât save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., no:Doors & door furniture condition, seen:Overall kitchen & dining photo record | seen:Couldnât save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, no:Doors & door furniture condition=True, seen:Overall kitchen & dining photo record=True | scrolled.png sha256 `da5661f0d36fb7b23249850d1640e2c73e3969a7a373d16be4191a185da1451b` | Met |
| given-up | no:Couldn, seen:Doors & door furniture condition, seen:Import photo, seen:90 ratings Â· 9 photos Â· 1 note missing | no:Couldn=True, seen:Doors & door furniture condition=True, seen:Import photo=True, seen:90 ratings Â· 9 photos Â· 1 note missing=True | given-up.png sha256 `163953f434c27cb71d6f99291e41f0da84472190a1cb268baae115ad183adabf` | Met |
| item-photo | no:Import photo, no:Couldn, seen:Saved on this device | no:Import photo=True, no:Couldn=True, seen:Saved on this device=True | item-photo.png sha256 `dffb4fb6b617e5ac222400951957379e69768333e60fbfd203a3e97a8cf667f0` | Met |
| left | above:Property|1 Rimu Road 348976415, seen:Continue inspection | above:Property|1 Rimu Road 348976415=True, seen:Continue inspection=True | left.png sha256 `507241bb244bdd9361212a21e5ac53d13334eaab2f0746e55366e07dbe07f17d` | Met |
| video | finished file that lasts to the left tap (170.9 s) | 179.5 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `524ee6f9a7289c0f9c5a6623d0485e9c2d2d75b856877b540ed76aae7f4f6915` | Met |

Part 7, `part7-3a`, 2026-12-29T01:35:06Z to 2026-12-29T01:40:48Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| dock | seen:Review 92 missing items, seen:Previous room, no:Next room | seen:Review 92 missing items=True, seen:Previous room=True, no:Next room=True | dock.png sha256 `01c0562781cc7df60c93fb6e89ab17cd279308a27b8ba1789d90cae0b8b5b255` | Met |
| review | seen:Lounge, seen:Walls & ceiling condition, seen:Photo needed, seen:Fix, seen:Review 92 missing items, no:Finish inspection | seen:Lounge=True, seen:Walls & ceiling condition=True, seen:Photo needed=True, seen:Fix=True, seen:Review 92 missing items=True, no:Finish inspection=True | review.png sha256 `d9bd6066f41d61009ecaf9d53078506845e6a9e0dafe7ac6501925b2ee943147` | Met |
| back | seen:Review 92 missing items | seen:Review 92 missing items=True | back.png sha256 `01c0562781cc7df60c93fb6e89ab17cd279308a27b8ba1789d90cae0b8b5b255` | Met |
| end | seen:Overall hallway photo record, no:Blinds and curtains, seen:Import room photo, seen:Review 92 missing items | seen:Overall hallway photo record=True, no:Blinds and curtains=True, seen:Import room photo=True, seen:Review 92 missing items=True | end.png sha256 `9ef210bb9d169e404ebb632b61b0644e03ef8b99099f3acbfa9e3d1e67c8c327` | Met |
| far | seen:Sink & benchtops, no:Cupboards & drawers, seen:Previous room | seen:Sink & benchtops=True, no:Cupboards & drawers=True, seen:Previous room=True | far.png sha256 `e9e131b460a13d17e2e0a0bc0db8ca910f09cca00b8c553aa881b5bfb4ba2fe4` | Met |
| fix | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | fix.png sha256 `5e98fcf9cfa1aab2d270454fa21a3da897919a6d7d0c9df32c1123c81a14ed5f` | Met |
| first | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | first.png sha256 `df10f9165f3b01e4bfefb11e06ca4d297bb2fe9ff4221829659294f01a73b69c` | Met |
| left | above:Property|1 Rimu Road 348976415, seen:Continue inspection | above:Property|1 Rimu Road 348976415=True, seen:Continue inspection=True | left.png sha256 `5fb927ae5b55afe44da4bdb05bff199a7005b942cfe0544cd03e152834b07c79` | Met |
| video | finished file that lasts to the left tap (268.7 s) | 277.2 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `1a7db6fbbab04aeabee90ad196cde3c0cbbca4f55ffc9cd37738972215a05739` | Met |
