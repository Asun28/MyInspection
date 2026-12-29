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
The RED commit is `8f92754bc`. The code, the flow and the skill are in `de292a9dd`. The later commits change only this card file.
The size is 91 changed lines by `git diff --numstat`, the card file not counted.

`InspectionReviewTest` has the new test `the last room offers the review, and Fix opens the room of the row at its item, which takes the focus`.

| Item | Proof | Result |
|---|---|---|
| A1 | `InspectionReviewTest` | passed |
| A2 | Device check, part 7 below | exit 0, every row Met |
| A3 | By reading: `CaptureScreen.kt` asks for the step `OpenReview` and calls `onReview` only when the page gives that step. The unchanged `CapturePageTest` covers a waiting step during a save, with typed text, and after a failed save or photo. The primary action and the rows call `onFix`. The probe below shows the failed read | read |
| A4 | Device check, parts 1 to 6 below | exit 0 each, every row Met |
| A5 | The GREEN run below | passed |
| A6 | The RED run below | exit 1 |

GREEN: the `dod_command` with `--rerun` on `de292a9dd`, 2026-12-29T00:35Z: exit 0, 74 tests, 0 failures.
Selftest gates 1 and 7 on `de292a9dd`: `[SELFTEST-ONLY-PASS] gates=1,7`. `scripts/ui-verify-main-screen-checks.ps1`: `[UI-FLOW-CHECKS-PASS] 7 cases`.

### RED (A6)
The `dod_command` ran on `8f92754bc`, ended 2026-12-29T00:22Z: exit 1, 74 tests, 1 failure. That commit holds the new test, a label that always reads Review inspection, and a place without an item. The new test failed on its first assertion: `java.lang.AssertionError: expected [[Review 1 missing item, Review inspection]] but found [[Review inspection, Review inspection]]`.

### Mutants
Each one ran on its own copy of `InspectionReview.kt` in one Gradle run, with the control green. The new test failed for each.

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
- Part 7 also opens an item far down in the second room (`far`) and uses the primary action (`first`). It scrolls the last room further before Review opens.

### Probes before the device check
Own scripts on the emulator with the APK sha256 `fbddd83604f7f087b01ea1cd505c778c246d301ae3e2f9fac8874eff8e6c62e1`, 2026-12-29T00:24Z to 00:34Z. They are no counted runs.
- `probe1-a`: the name of the item had the focus after the primary action, after a row far down in another room, and after the last row of the last room, which was also the room on the screen. That last item cannot be the first on the screen, because the room ends there. After Back the item that was used last had the focus, and every text stood where it stood before.
- `probe3-a`: with the table of the answers renamed, Review showed its message with `Try again`. After Enter on `Try again` the second read failed too, and the button kept the focus. With the table back, `Try again` showed the list. Then Android ended the process behind Review: the app opened at Review again, and a row gave its item the focus.
- `probe2-a` stopped before its first step, because its script named the wrong room.

### Device check (A2, A4)
Serial `emulator-5580`, API 35, headless. No other listener held port 5037, 5580 or 5581 before the first run. The physical phone was not used.
The emulator ran from a copy of its data on D: (`ANDROID_AVD_HOME=D:\k\avd-d\avd`), because C: is nearly full.
The APK is the build of `de292a9dd`, sha256 `fbddd83604f7f087b01ea1cd505c778c246d301ae3e2f9fac8874eff8e6c62e1`. The counted runs, and none of them failed: `part3-1a`, `part4-1a`, `part5-1a`, `part6-1a` and `part7-1a` directly after each other, and then `part1-1a` and `part2-1a`.
I looked at each picture. They show the pages that the rows name. In part 7 the rows `dock` and `back` show the same place, and the rows `far`, `fix` and `first` show the chosen item as the first one.

Part 1, `part1-1a`, 2026-12-29T00:58:30Z to 2026-12-29T01:01:34Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `b2bd72b5920c018d8d5cb37f1d77058c5fbe8c314e45edac46058ddb042f5fb5` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `58f363b347d14fa8e2150f4dde0400fe764135202151b7e07379c65f0faca2b4` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `b145f9c9af4ae2378640add1d2b7f2cec7fed8ec6ed36f95ca9d5dc43859a767` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `50a6435e19c8c56294ccc034897997a70c46921a775acfbd74132e1b73449c3e` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `8767b4a394e4fa954d6f2db265ec4ace2bb0058f20320ddc1f2f2f9929914066` | Met |
| quality-Medium | above:Photo quality|New photo quality, seen:Medium, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Medium=True, no:Schedule=True, no:Settings=True | quality-Medium.png sha256 `cabf5698355a0e8ebb7797a4fc3c844d75a2a069bbd645dfa9c6f1928b1a7818` | Met |
| left-Medium | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Medium.png sha256 `8767b4a394e4fa954d6f2db265ec4ace2bb0058f20320ddc1f2f2f9929914066` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `ca3703b8a03389e8adedb70b19218899899483c85f9211b715ffed90a9b671fa` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `0467fa32ffbfec250dbbf95fe534ff8080bdbdc925d2e65235fc57b4681fa293` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `ca3703b8a03389e8adedb70b19218899899483c85f9211b715ffed90a9b671fa` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `ca3703b8a03389e8adedb70b19218899899483c85f9211b715ffed90a9b671fa` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `6e90af6ba6588da5203be9f4e3e6f1ef955086f7b5670d3371ce87a5add6d2dc` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `6e90af6ba6588da5203be9f4e3e6f1ef955086f7b5670d3371ce87a5add6d2dc` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `5ce62696335be2dc4623f4688d740e8aea88f43a566845cd3c4c4d19bbb71da7` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `c7633b11117b9d59a013c56023a784d94ad9777793b6accfd2323be4aeba5ff8` | Met |
| video | finished file that lasts to the step-3 tap (117.2 s) | 125.1 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `ed7a846fe5eb4a34c9d94bb3c82c85c0c9d8f09259fd0229a0d6428e65cfc700` | Met |

Part 2, `part2-1a`, 2026-12-29T01:01:34Z to 2026-12-29T01:05:30Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `29d4dc0cd385f75054fa55c24d0cc5364b53bc53ac9e826be94e0e44b75c8f7b` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `fa7380051792b7d7c3516dd870811ee75824a5fa92cdecdf78b85441a40f179e` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `e2aad146446c6fc3027d068946660a5c745f1a81514be12c9649f949152ae81a` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `8de3c96b544b1e16730e3c42bf8d22c17b9ecf7023a943e986b8f23b64c4f5c8` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `9d2da8f091b4984a3dd0750e4e662d79a5993fb378de3d8159fa61d70bd4763e` | Met |
| large | seen:1 Rimu Road 348977490, seen:Cancel, seen:Save property | seen:1 Rimu Road 348977490=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `30f48241d1814fe41b1b6b710cb7187f92514e84cf212d8f518c64be5a9b36cc` | Met |
| saved | once:1 Rimu Road 348977490, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 348977490=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `4b1079012a8deefc1760740297f9dcc61e4fee667483fcfdf3440d01054eb7d6` | Met |
| hub | above:Property|1 Rimu Road 348977490, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 348977490=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `f1a280db2d3d12a0e20c6be908febb4405192f5bc43f99b07889480589776ea4` | Met |
| list | seen:1 Rimu Road 348977490, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 348977490=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `6efdddf218a3ed0c23f495b73f53f50d18d864ac116d90c371a3d75ed83c6b0c` | Met |
| schedule-row | seen:1 Rimu Road 348977490, no:Not available in this version, no:Open property | seen:1 Rimu Road 348977490=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `615b08fcaf97e0240f96a412efb19405dc2f702297b1aec1c8200511cb5cd17a` | Met |
| opened | above:Property|1 Rimu Road 348977490, seen:Property, seen:1 Rimu Road 348977490, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 348977490=True, seen:Property=True, seen:1 Rimu Road 348977490=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `1425c0d6841dbd67e17c53cb0296114c865d7ab60882d27422a93692e208b7f6` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `6efdddf218a3ed0c23f495b73f53f50d18d864ac116d90c371a3d75ed83c6b0c` | Met |
| video | finished file that lasts to the returned tap (167.2 s) | 171.5 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `d213193309d7e6aaa89cf402d7fb395ef2af244348dca86efd3d59aa79fb557e` | Met |

Part 3, `part3-1a`, 2026-12-29T00:38:25Z to 2026-12-29T00:43:14Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 348978885, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 29, 2026, above:December 29, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 348978885=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 29, 2026=True, above:December 29, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `f118c162ce70b6f36e43be9a07272f5e04e5313ea2b018a96baf9f9729e43183` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `56fa348504c986776796598e1ab3533a86191e3df32196c502d55bdede9b7182` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `74ef95896975ae02ed66250ab59cb611d2121ffe30129a1d2691545fd37f86f0` | Met |
| draft | above:Property|1 Rimu Road 348978885, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348978885=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `194508cfcab432e9ab5e1fb26257aa843955fa09bd6e8136dd7caf122bbf3d56` | Met |
| list | seen:1 Rimu Road 348978885, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 348978885=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `c8f7c2e4339d9533dbbb1458ee0a1b20f25dfd2c7b32f3dfe9d3ee43073910fa` | Met |
| video | finished file that lasts to the list tap (165.7 s) | 230.4 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `2392bd1851e104f93a7fb752240d35378f3f3781f6e331d7bc8fd673640038ee` | Met |

Part 4, `part4-1a`, 2026-12-29T00:43:14Z to 2026-12-29T00:46:14Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings · 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings · 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `516f2f8ad2fd4fe5131c889c29bcdfbff8fed1a3b53bae6f383e573eab16a1e3` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `2d1f6829356f0b624f5edb0ffd834f322a2831c69bae31aec60d425a42bd9306` | Met |
| ok | seen:91 ratings · 8 photos missing, seen:Lounge 1/10 | seen:91 ratings · 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `34dc5362de508594650b0789d8f8252618d042aea43092794b4c306d277f1cf2` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `52b4e1cdc8376b13512d814ee3871f1fee5716b6752105786f6b31a7e5b46688` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `d6f57bc17c11432c81525722295bb907782bf046c286b3f8cfdfd714aeba9019` | Met |
| fair | seen:91 ratings · 9 photos · 1 note missing, seen:Lounge 0/10, seen:Fair · Photo needed · Note needed, seen:Saved on this device, no:Poor | seen:91 ratings · 9 photos · 1 note missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed · Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `705981dc4358fc2da34f9b88fe63ae1b3a5d28a66a84197b74419e6daa2f5617` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `9ef4b342d28b40c5038666866f756fd7dda681c71d29a0772801da5305e2b76f` | Met |
| kept | seen:91 ratings · 9 photos missing, seen:Lounge 0/10, seen:Fair · Photo needed, no:Fair · Photo needed · Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings · 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed=True, no:Fair · Photo needed · Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `5294d4bde164c14b385fc8d8b3335aab24708af118687c9b0abe954b3b15233b` | Met |
| left | above:Property|1 Rimu Road 348978885, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348978885=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `00ef4e9b8827cf6c46a828f41ec77cb350e45e44d80d65d745599f2aec5ae2e4` | Met |
| video | finished file that lasts to the left tap (114.7 s) | 119.2 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `51f4dd87f823823f1486015a601c8fedcfdaa79fa33accdf8fb75ab1de79d0be` | Met |

Part 5, `part5-1a`, 2026-12-29T00:46:14Z to 2026-12-29T00:49:25Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `7cebb5ea9fc00b29354c23af954e46123488e279c4496bcf19902844234915b0` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `e73d7dd9d36578d123c7222e88dcc803cc65f76261c3c871272906953d5706d6` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `f8f31d0a3d99ff63176da0c171720a5feea5f244f2fd63e898128f18bf8bc474` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair · , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair · =True, seen:Note=True | place.png sha256 `9a4ced07c08134ce0055aa55aaf9471640cacdc221810c8cb0db0bd55d0d0f58` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair · , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair · =True, seen:Note=True | restored.png sha256 `1a18e92bc3f9341105d0f0dfaa343a6afcdaf3b82b9e25dd4f2b0c5f46785d00` | Met |
| end | above:Property|1 Rimu Road 348978885, seen:Continue inspection | above:Property|1 Rimu Road 348978885=True, seen:Continue inspection=True | end.png sha256 `8b4a2ceba15d1ac1bd0ac1e9a44a2bad16da8b14e50c90bd9ae65af9f8d1462d` | Met |
| video | finished file that lasts to the end tap (123.5 s) | 132 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `9e08be76baed536a9c46c7d1745e65a6ae2ec40d58919baacef2cd6b3d14e9b2` | Met |

Part 6, `part6-1a`, 2026-12-29T00:49:25Z to 2026-12-29T00:53:20Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| needed | seen:90 ratings · 10 photos · 1 note missing, seen:Import photo | seen:90 ratings · 10 photos · 1 note missing=True, seen:Import photo=True | needed.png sha256 `00b0c9148af946b96558d0e41945464f3f7b688ca1e7a7a405dd78e63964b4bd` | Met |
| room-photo | no:Import room photo, no:Couldn, seen:Saved on this device | no:Import room photo=True, no:Couldn=True, seen:Saved on this device=True | room-photo.png sha256 `d6c1a99a73b615813e7861f8285bc4aa4bd8285007f6b8745d8b63ed504c84f7` | Met |
| used | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., seen:Try again | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, seen:Try again=True | used.png sha256 `e37af69c3ea537383e06886b459a675598670c8c3a97d963f4a880084f424c38` | Met |
| scrolled | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., no:Doors & door furniture condition, seen:Overall kitchen & dining photo record | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, no:Doors & door furniture condition=True, seen:Overall kitchen & dining photo record=True | scrolled.png sha256 `45ce488c28affb865913e956f6959e417e95c1690aaa78442d19de547bb7d0c7` | Met |
| given-up | no:Couldn, seen:Doors & door furniture condition, seen:Import photo, seen:90 ratings · 9 photos · 1 note missing | no:Couldn=True, seen:Doors & door furniture condition=True, seen:Import photo=True, seen:90 ratings · 9 photos · 1 note missing=True | given-up.png sha256 `ffb6ee75664d1996f3378d0ca236b16f9a149a4ca9cd87a3bf172722a152f026` | Met |
| item-photo | no:Import photo, no:Couldn, seen:Saved on this device | no:Import photo=True, no:Couldn=True, seen:Saved on this device=True | item-photo.png sha256 `c25c52a3a2434f85e6a14803f19f4b8d5415fc033b37839296f76cbde40dac11` | Met |
| left | above:Property|1 Rimu Road 348978885, seen:Continue inspection | above:Property|1 Rimu Road 348978885=True, seen:Continue inspection=True | left.png sha256 `e153882531ca2157cb2023cfc55d838abc4845efa3de12c280e5be22ba773550` | Met |
| video | finished file that lasts to the left tap (160.9 s) | 169.6 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `3983ab280ddcfd0f0cb4b3c148d078b97d63b35a177b420919ad6210fc504781` | Met |

Part 7, `part7-1a`, 2026-12-29T00:53:20Z to 2026-12-29T00:58:30Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| dock | seen:Review 92 missing items, seen:Previous room, no:Next room | seen:Review 92 missing items=True, seen:Previous room=True, no:Next room=True | dock.png sha256 `7cabf836ae1c2a121470acf6bebee6db1885f9a7849e47db33c25e2eeeb509e6` | Met |
| review | seen:Lounge, seen:Walls & ceiling condition, seen:Photo needed, seen:Fix, seen:Review 92 missing items, no:Finish inspection | seen:Lounge=True, seen:Walls & ceiling condition=True, seen:Photo needed=True, seen:Fix=True, seen:Review 92 missing items=True, no:Finish inspection=True | review.png sha256 `24f3e550702603af5664d258b809dbf12ee274092a8efb9e08dbcacad95d0595` | Met |
| back | seen:Review 92 missing items | seen:Review 92 missing items=True | back.png sha256 `7cabf836ae1c2a121470acf6bebee6db1885f9a7849e47db33c25e2eeeb509e6` | Met |
| far | seen:Sink & benchtops, no:Cupboards & drawers, seen:Previous room | seen:Sink & benchtops=True, no:Cupboards & drawers=True, seen:Previous room=True | far.png sha256 `6cc78d5187009add2ec74205e0b2feeb42583984a90ed43a3f76bb55cf9348fa` | Met |
| fix | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | fix.png sha256 `81f3224d4215ba83bbeef8514e3495ae530b16e21dfdbab35fcf709a08e37f02` | Met |
| first | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | first.png sha256 `4bd9d56292fe7e261b75e9d243105df229c1a3a6cca42b2d607ac948fe502f1a` | Met |
| left | above:Property|1 Rimu Road 348978885, seen:Continue inspection | above:Property|1 Rimu Road 348978885=True, seen:Continue inspection=True | left.png sha256 `c1ef2f23ce845daca3b053f51e9452a3f903c13a7eeed093534f3ca941eb484c` | Met |
| video | finished file that lasts to the left tap (236.1 s) | 244.6 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `84b636aa6e05e22604631af897a4362af775ef2a63b9fde4232e414849bcc4ac` | Met |
