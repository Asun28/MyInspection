---
id: T2-CAP2-UI-CAPTURE-ROOMS
title: A started or continued inspection opens its page with the room strip, the missing evidence and the items of one room
status: merged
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
