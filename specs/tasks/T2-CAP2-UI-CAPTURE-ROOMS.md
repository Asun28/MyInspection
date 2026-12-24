---
id: T2-CAP2-UI-CAPTURE-ROOMS
title: A started or continued inspection opens its page with the room strip, the missing evidence and the items of one room
status: todo
depends_on: [T2-CAP2-UI-SETUP, T2-CAP2-UI-CAPTURE-STATE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionSetupScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertyHubScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertiesState.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/PropertiesStateTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppCompositionTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/CommandSurfaceTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-CAPTURE-ROOMS.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'drafts' on the prototype of T2-CAP2-UI-SETUP (2026-12-23), feature/property and navigation: PropertiesState.kt, PropertiesScreen.kt, PropertyHubScreen.kt, AppHost.kt and PropertiesStateTest.kt. PropertiesScreen.kt asks only whether an id is in drafts, which a map answers as a set does."
requirements:
  - R1. WHEN a start gives a draft, AppHost shall replace the page New inspection by the page of that inspection.
  - R2. WHILE the property has an active draft, the property page shall show one primary button Continue inspection, which opens the page of that draft.
  - R3. The page shall open at the room that roomIndex gives, and keep the chosen room over a new activity.
  - R4. The page shall show each room in walk order with its name and its count of complete items, mark the current room, give each room the role tab, and offer Previous room and Next room where such a room exists.
  - R5. The page shall show the exact missing evidence as a text.
  - R6. The page shall show the name of the room as a heading, and each item with its text, its status and its missing evidence.
  - R7. WHEN the user taps Save and exit or goes Back, the page shall close to the property page, and the draft shall stay.
  - R8. IF the read fails or core gives no draft, THEN the page shall show the failure with Try again.
  - R9. AppServices shall hold CaptureReads, and no type that it names shall be a database, driver, file or path type.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A read on the main thread
  - A button that has no effect
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "OK and Needs attention (T2-CAP2-UI-STATUS-BUTTONS, after T2-CAP2-UI-PAGE-STEPS and this card), notes and phrases"
  - "The room photo, the photo tile, the photo viewer and the photo run (screen fixes 3 and 4)"
  - "Review inspection and Finish inspection (screen fix 8), compare mode (screen fix 6)"
  - "The evidence rail and the expanded item card (with the status and note cards)"
  - "The skeleton demo stays until the item card with its photo has merged"
  - "The tap on the missing evidence, which goes to the first gap and puts the focus on its exact missing control: T2-CAP2-UI-GAP-JUMP, a later card after the cards that add the two photo controls. The first gap is soon a missing photo, and this page has no control for it yet"
  - "The current room in the center of the strip: T2-CAP2-UI-STATUS-BUTTONS, a later card. Here the strip only scrolls the current room into view"
  - "The focus on the heading after a change of the room: the one later card for all pages that T2-CAP2-UI-HOST names"
  - "The return to the last item, its open state and the scroll position after a new process: the card for the exact restore that the plan names"
acceptance:
  - "A1 [R2] PropertiesStateTest - the state names the id of the draft of each property that has one (dod)."
  - "A2 [R1] FieldLedgerNavigationBarTest passes unchanged, so the page of an inspection has no navigation bar (dod)."
  - "A3 [R9] CommandSurfaceTest reaches CaptureReads and its results with no banned type, and AppCompositionTest reaches CaptureReads through compose without SQL (dod)."
  - "A4 [R1][R2][R7] AppHost pops the setup before it pushes the inspection, passes the id of the draft on, and closes the inspection with one pop. The property page shows Continue inspection or Start inspection, never both (reviewer-verified against the diff)."
  - "A5 [R3][R4][R5][R6][R8] The page keeps the id of the chosen room with rememberSaveable. The strip and the two room buttons change only that id. Each room has its own scroll position. Room names, status words and missing evidence come from CaptureState.kt. The read runs on Dispatchers.IO, and Try again runs it again. Each room segment uses roomInstanceId as its stable focus key and exposes Role.Tab (reviewer-verified against the diff)."
  - "A6 [R1][R2][R3][R4][R5][R6][R7] Attempt evidence holds part 3 of section Device check, and part 4 where the flow is split, on the candidate APK: each part exits 0, and the rows capture, room, draft, resume, left and list are Met in one of the two. The first departure uses Save and exit and the second one system Back. The flow also stops with an error when the heading does not name the expected room: after the start, after Next room, after the new font scale, after Previous room and after Continue inspection. Its picture of the row capture shows a count of missing ratings and photos (reviewer-verified against the diff)."
  - "A7 Attempt evidence holds part 1 and part 2 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A8 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed tests, the member of AppServices and a state that gives the id of the property in the place of the id of the draft. A1 fails on its assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" --continue :core:test --tests "nz.myinspection.core.application.CommandSurfaceTest" --tests "nz.myinspection.core.application.CaptureReadsTest" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.property.*" --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*" --tests "nz.myinspection.app.platform.composition.AppCompositionTest"
dod_exit: 0
dod_assert: PropertiesStateTest passes with the id of each draft, and the two surface tests reach CaptureReads with no banned type. The inspection, property and navigation tests pass. The DoD drives no composable; A4 to A7 cover the page.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the state names the property in the place of its draft (A1); the page of an inspection shows the navigation bar (A2); CaptureReads gives the database (A3)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-CAPTURE-ROOMS

## Deliverable
The page `INSPECTION_CAPTURE` with its rooms, and the resume of a draft (issue #706, second half of screen fix 2 and first part of screen fix 3).
New: `CaptureScreen.kt` and `AppServices.captureReads`. Changed: the property page, the setup page, `AppHost` and part 3 of the flow, with a part 4 where the rows do not fit into one recording.

## Why
The owner asked on 2026-12-12 to save an inspection as a draft. Issue #706, fix 2, asks to continue that draft, and fix 3 needs a page for its items.
`context/DESIGN.md`, navigation table: setup is replaced by capture, and `Continue inspection` pushes capture.

## Design notes
- The count of a room is `completedItems` of `RoomProgress`. It counts items. Core keeps the room photo apart in `hasRoomPanorama`, so a rated item can count while the room photo is missing; the missing text names that photo.
- `FilterChip` is the control that DESIGN.md names for `room-progress-segment`. Its selected state tells a screen reader the current room.
- DESIGN.md puts `Save and exit` on the page. Nothing waits to be stored here, because this card changes no answer.
- The member of `AppServices` and its two surface tests come with this first caller. T2-CAP2-SVC-CAPTURE-READ explains why.
- No release shows this page before Review has merged, because no inspection can be finished before that. The plan edit of this registration says so.
- The prototype stands on the lane candidates and the prototypes of the registered property cards. IF a merged card names a type or a member differently, THEN this card takes the merged name.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command with `-Ready 'Add property'` and another new output directory. This is part 2.
5. After part 2, run it with `-Ready 'Open property'` and a third new output directory. This is part 3.
6. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
A recording ends after 180 s. IF part 3 takes longer, THEN the lane moves its last rows to a further part with its own `-Ready` text and says so in the skill.
On 5616082f the last tap of part 3 comes at 131 s, before the rows of this card. So a part 4 is to be expected. Each run of part 3 also leaves one more draft at the top of the list.

## Order
- T2-CAP2-UI-SETUP merges before; both change `AppHost.kt`, `PropertiesState.kt`, `PropertyHubScreen.kt` and the flow.
- T2-CAP2-DB-JOURNAL-MODE also changes `AppComposition.kt`, and T2-CAP2-SVC-DRAFT-CLEANUP also changes `CommandSurfaceTest.kt`. T5-BACKUP-IO and T5-PROPERTY-RESTORE-INTEGRATION also change the two `AppComposition` files. This card does not run in parallel with these four. Either order merges, and the later card takes master first.

## Size estimate
A prototype changes 111 lines: `SKILL.md` 4, `CaptureScreen.kt` 64, `InspectionSetupScreen.kt` 4, `PropertiesState.kt` 6, `PropertyHubScreen.kt` 5, `AppHost.kt` 8, `AppNavigation.kt` 1, `AppComposition.kt` 2, `PropertiesStateTest.kt` 4, `AppCompositionTest.kt` 2, `CommandSurfaceTest.kt` 6, `ui-verify-main-screen.ps1` 5. It uses star imports where a file takes several names of a package, as `PropertiesScreen.kt` does.
The drafter ran the tests and the mutants of this card once on 2026-12-24, on a stack of all prototypes: green, and each mutant failed its test. The role of a room and the changed flow rows came later. A second Gradle run of the drafter on the same day compiled the page with these changes. The tests of `CaptureState.kt` passed in a run with TestNG and without Gradle. A third Gradle run passed the inspection, property, navigation and composition tests on the page of T2-CAP2-UI-STATUS-BUTTONS, which stands on this one. Not run: the changed flow, the RED run and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the named classes and packages passes.

## Attempt evidence
The RED commit is `7f918cbe`. The candidate code, the flow and the skill text are in `98449118`. Later commits change only this card file.
The size is 119 changed lines by `git diff --numstat`, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `PropertiesStateTest`, 6 tests: the state holds `draft of b` for `b` and `draft of c` for `c` | passed |
| A2 | `FieldLedgerNavigationBarTest`, unchanged, 4 tests | passed |
| A3 | `CommandSurfaceTest`, 2 tests, and `AppCompositionTest`, 5 tests | passed |
| A4, A5 | The diff of `AppHost.kt`, `PropertyHubScreen.kt` and `CaptureScreen.kt` | for the reviewer |
| A6 | Device check, part 3 and part 4 below | exit 0 and exit 0, every row Met |
| A7 | Device check, part 1 and part 2 below | exit 0 and exit 0, every row Met |
| A8 | The RED run below | exit 1 |

GREEN on `98449118`, 2026-12-24T11:53Z: the app tests of the DoD and the APK in one Gradle run, exit 0. `aidlc card attempt` ran the whole DoD on the committed candidate.
Selftest gates 1 and 7: `selftest.ps1 -Only 1,7` on `98449118`, exit 0.

### RED (A8)
The `dod_command` ran on `7f918cbe`, 2026-12-24T11:44Z to 11:46Z: exit 1, 80 tests, 2 failures, both in `PropertiesStateTest`. That commit holds the changed tests, the member of `AppServices` and a state that gives the id of the property in the place of the id of the draft.
- `a route reads its own property with its draft, and an unknown id or a failed read is a failure`: an `AssertionError`, `drafts={b=draft of b}` expected, `drafts={b=b}` found.
- `the properties with an active draft come first, and each group keeps the order of core`: an `AssertionError`, `drafts={c=draft of c, b=draft of b}` expected, the id of each property found.

### Mutants and guard sweep (R4)
On `98449118` in a scratch worktree. The first three are copies in one Gradle run, and the unchanged copy passed its 6 tests in that run. The last two changed the file itself, one Gradle run each.

| Mutant | Failing test |
|---|---|
| The state names the property in the place of its draft (A1) | both `PropertiesStateTest` tests of the RED run |
| The list is not sorted by draft | `the properties with an active draft come first, and each group keeps the order of core` |
| The properties with a draft come last | the same test |
| `INSPECTION_CAPTURE` shows the navigation bar (A2) | `the root pages and the page of a property show the bar, and Add property and the skeleton page do not` |
| `CaptureReads` gives the database (A3) | `the assembly and command surface names no database, driver, transacter, query, file or path` |

Guards in the composables, which no JVM test runs (the DoD drives no composable):
- `Continue inspection` or `Start inspection`: rows `hub` of part 2 and `draft` of part 3 show each side.
- `Previous room` only after the first room: row `capture` shows none, and row `room` shows it.
- `Next room` only before the last room, `Try again` after a failed read or a draft without a room, and the scroll position of each room: only the diff shows them.

### Device check (A6, A7)
Serial `emulator-5580`, headless, API 35, locale en-US. The candidate APK has the sha256 `0a8992d2cbd707dbb6f64decc08216ca4fef79663d2e6bc5299d41bd6312b658`, built from `98449118`. I looked at each picture.
The flow is split as the card allows. Part 3 holds the rows `capture`, `draft` and `list` with `Save and exit`. Part 4 holds `resume`, `room` and `left` with system Back.
The function `InRoom` stops the flow unless the heading is the exact room name and the selected tab names the same room. It ran after the start, after Next room, after the new font scale, after Previous room, after Continue inspection and after a tap on the strip. A node reports `selected` and not `checked` only with the role tab.

Part 1, `part1-1`, 2026-12-24T12:33:40Z to 2026-12-24T12:37:46Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `d3b213302ba5ad69335d03eb57ff8f747ff49a3020443c1aa2b151ba1db30e58` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `eeb1bd51691d8fb54e3371dddbf430f2550defee2b9b78f1f17555e7dbc43411` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `f5ee4243e3f49297892c26a446c25fb330827db202a687a847003a3dbf2aea3f` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `70bf60c0bbd7e1f6ac07ea2834e964fa5615a74bbdd8eb8da429504d3e0bd053` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `2cdab8efe6bffe89118a28dbefa340d1ed16838f9ad5e06db612cad93ad6c548` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `6e27e5ffd53a926e4a9195c01d5caa840ccc8fad7941a8ef8287325e9088ba0c` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `5d1e53270f69524c2e583d93c3a2d947ef746392dc6d0d39d1fb22c530d1dd42` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `f194df7c030279d12b0735c574b2c5f32fd8a30be29167ec08d85495c0e5351c` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `2b5a9154b82afbbe5958fd95b6a9afe5fa3096b3dd5fe2401b6f6f83e4ba868a` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `f194df7c030279d12b0735c574b2c5f32fd8a30be29167ec08d85495c0e5351c` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `f194df7c030279d12b0735c574b2c5f32fd8a30be29167ec08d85495c0e5351c` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `28ac14eee59da734c90ade59bcd7af8d2f47ddc52a648125d601bd3a5eb83394` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `b646b72bc49cb91a7e6e428405fb1ff195d95166f66bec0df989d09268407eea` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `e87edfb9083f33ade15f83bea38158495fd99b4f706049b2d5d49891d204792c` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `0b3abb4686eca86f14ae103e03424a98a086be504624eb6e26e995478efc1e77` | Met |
| video | finished file that lasts to the step-3 tap (145.5 s) | 155.4 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `4de19b64b94a687818c20798f13393c9c54bc6f1a8514893dabd98e204958454` | Met |

Part 2, `part2-1`, 2026-12-24T12:28:39Z to 2026-12-24T12:32:38Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `b2a136570e060c06a0b89978ed07742ac1c7b864636f9991dc77f75c8d1d5dc6` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `00f633522dbb932076114aaf05a78f844ca0ed7cfa8b1c5963e2e19cbfdf087c` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `14b3a7b444afe4c560062f477af121df4441b48ce13b0f85ca745218d6ff4d7e` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `b2a136570e060c06a0b89978ed07742ac1c7b864636f9991dc77f75c8d1d5dc6` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `f25f34cfb6b0b0244bb19b92f9ab0445d0a89d2cddd8c18257214050baa38434` | Met |
| large | seen:1 Rimu Road 349368246, seen:Cancel, seen:Save property | seen:1 Rimu Road 349368246=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `4ece3f61d0ea2a97bba4a0756f2d7b039f103ceae5e687c8e90e5fe2c0e2da5f` | Met |
| saved | once:1 Rimu Road 349368246, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349368246=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `182f0564e27ab6c9876dc58c9cf9be3fe4eeffb0df7e06c678ac30d52e4e7757` | Met |
| hub | above:Property|1 Rimu Road 349368246, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 349368246=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `f9d1a5c407986322f7901dd5f6b6b59b5c25f698fda6197e9e276ced57532aec` | Met |
| list | seen:1 Rimu Road 349368246, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 349368246=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `fc126810da2b4755be00005dfcba55f5869207fd7bbc38b592bbca4d689cee6c` | Met |
| schedule-row | seen:1 Rimu Road 349368246, no:Not available in this version, no:Open property | seen:1 Rimu Road 349368246=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `d5d380af661f93ea8891067cda39583255168276e66694897710c5f139ac2e26` | Met |
| opened | above:Property|1 Rimu Road 349368246, seen:Property, seen:1 Rimu Road 349368246, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 349368246=True, seen:Property=True, seen:1 Rimu Road 349368246=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `75bce7e13f36327ce87acbfb340bd4e3e240120a407fce763b1a67a991b20ca5` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `f5175fc22e02ee3345a61601798c233ac5fab4202e65d7bd2fd3babd2dbf22b2` | Met |
| video | finished file that lasts to the returned tap (147.3 s) | 151.8 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `d9e974489b91f03b78eda73b7a89e713fc97e03ef8b271a0fb188c7e96c7dde4` | Met |

Part 3, `part3-1`, 2026-12-24T11:54:26Z to 2026-12-24T11:58:40Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 349370300, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 25, 2026, above:December 25, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 349370300=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 25, 2026=True, above:December 25, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `6e3258cdf02f9d9a13b903bf7986ef3c6467302f5dc325252b4a1cdb8f03437b` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `205477c9f5fcb25cb008668b1a3a7da83c0073e1f856533eefa0e73677adee96` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `1c174f840d26fc68792c7e7ce4cf4ad7288d01b72ce3b39b9db05896b2715ebe` | Met |
| draft | above:Property|1 Rimu Road 349370300, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349370300=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `5358e3b9c77162001ae252d9ab710195688dc6e2c74399542d07683c5881b1d6` | Met |
| list | seen:1 Rimu Road 349370300, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 349370300=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `04822b71883f75d948c3bcdf185ea83fd98f0381f8a2a011e268dfcf5f0d7bdc` | Met |
| video | finished file that lasts to the list tap (150.3 s) | 171.1 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `99044cad0f50e76f523daf173311caa049259901e9f85507019f7d86360b9ecf` | Met |

Part 4, `part4-1`, 2026-12-24T12:24:54Z to 2026-12-24T12:27:36Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `05df0c6ed926e06035ae2c5013fee29a211f81b68c1c111d8554aadd0458ff59` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `ae9bce65bf4bdf862c1568a21a4c21910beb5a622cf71988d55ef30e4a5d0011` | Met |
| left | above:Property|1 Rimu Road 349370300, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349370300=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `9219ee1294d9dec7a716d83c35ba12a701b0356c659c6fd0d2fd8bc3d4cd4cb0` | Met |
| video | finished file that lasts to the left tap (59.4 s) | 64.6 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `373970cb7af3a73bae1d7483d6f4dd5a09437f64bcd535ee93520fc3c18b7897` | Met |
