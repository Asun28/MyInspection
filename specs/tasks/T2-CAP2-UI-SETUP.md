---
id: T2-CAP2-UI-SETUP
title: Start inspection on the property page opens the page New inspection, which starts a Routine draft with the chosen photo policy
status: merged
depends_on: [T2-CAP2-UI-PROPERTY-DRAFT-FIRST, T2-CAP2-UI-SETUP-FORM]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/InspectionSetupScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertyHubScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertiesState.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/PropertiesStateTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-SETUP.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'readProperty(' on the prototype of T2-CAP2-UI-PROPERTY-DRAFT-FIRST (2026-12-23): AppHost.kt and PropertiesStateTest.kt. git grep -n 'PropertyHubScreen' there: AppHost.kt is the one caller. The flow taps the first Open property of the list, which is wrong once a run leaves a draft; this card changes that step."
requirements:
  - R1. WHILE the property has no active draft, the property page shall show one primary button Start inspection, which opens the page New inspection without the navigation bar.
  - R2. WHILE the property has an active draft, the property page shall say so and offer no start.
  - R3. The page New inspection shall show in this order: the address, Routine inspection, the missing tenancy of a rental, the date and time, the checklist and the choice Photo for with Every item and Issues only. It shall end with the summary Ready to inspect, which repeats these facts and the chosen value.
  - R4. WHEN the user taps Start inspection on the page, the page shall start the draft with the shown choice and then close to the property page.
  - R5. IF the setup cannot be read, THEN the page shall show the failure with Try again. IF the start fails, THEN it shall show the failure, keep the choice and let the user start again.
  - R6. WHEN the user cancels or goes Back, the page shall close, but ask first after a changed choice, and stay while a start runs.
  - R7. The property page shall read the draft of its own property, and a failed draft read shall be a failed read.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A read or a start on the main thread
  - A button or a field that has no effect
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Continue inspection and the page of the inspection (T2-CAP2-UI-CAPTURE-ROOMS)"
  - "Discard draft (screen fix 5), the choice of a date, a time or a tenancy, and the other inspection types"
  - "The top bar, the page transitions and the focus after a push or a pop: the one later card for all pages that T2-CAP2-UI-HOST names"
  - "The date below 320 dp on a device, because the emulator of the driver is wider (reviewer-verified in A4)"
  - "The segmented control for Photo for: DESIGN.md lets it become a radio group at 200% text, and the radio group exists and serves both sizes"
acceptance:
  - "A1 [R7] PropertiesStateTest - the read of a route gives its own property with its draft; an unknown id and a read that throws give Failed (dod)."
  - "A2 [R1] FieldLedgerNavigationBarTest passes unchanged, so the new page has no navigation bar (dod)."
  - "A3 [R1][R2] The property page shows either the button or the text about the draft, never both and never two buttons (reviewer-verified against the diff)."
  - "A4 [R3][R5] The page shows the texts of R3 in this order. It formats the time with the locale of the device, with the full month name from 320 dp of width and the short name below. The tenancy line stands only for a rental. Both failures keep the page open, and the failed start is a polite live region (reviewer-verified against the diff)."
  - "A5 [R4][R6] The page keeps InspectionStart with retain and the setup with rememberSaveable. The button passes the setup that the page shows, so a changed choice reaches startIn; InspectionSetupTest proves only what startIn does with it. The page closes when a draft was found. Cancel and system Back run the same function: it does nothing during a start, asks after a changed choice, and otherwise closes. The setup and the start run on Dispatchers.IO (reviewer-verified against the diff)."
  - "A6 [R1][R2][R3][R4][R6] Attempt evidence holds part 3 of section Device check on the candidate APK: exit 0, with the rows setup, leave, draft and list Met. The draft row shows the property page after the start. Before the list row, the flow finds Draft inspection on the card with the address of this run. Verify the device locale is en-US, start with Issues only and verify the stored policy, and verify this property's draft precedes a property without a draft (reviewer-verified against the diff)."
  - "A7 Attempt evidence holds part 1 and part 2 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A8 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test and a readProperty that takes the draft read and ignores it. A1 fails on its assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.property.*" --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*"
dod_exit: 0
dod_assert: PropertiesStateTest passes - a route reads its own property with its draft, and an unknown id and a failed read are failures. The inspection, property and navigation tests pass. The DoD drives no composable; A3 to A7 cover the page.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the page ignores the draft (A1); an unknown id gives an empty page (A1); the page New inspection shows the navigation bar (A2)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-SETUP

## Deliverable
The way from a property to a new draft (issue #706, screen fix 2, first half).
New: `InspectionSetupScreen.kt` and the page `INSPECTION_SETUP`. Changed: the property page, `AppHost` and the flow, which gets a part 3.

## Why
`context/DESIGN.md`, navigation table: `Start inspection` without an active draft pushes `INSPECTION_SETUP`; the hub shows exactly one of `Start inspection` and `Continue inspection`.
Issue #706, fix 2, asks for the start of the draft of a property.

## Design notes
- DESIGN.md calls a missing way to record a tenancy a blocking gap and forbids a fake value. The page therefore states the gap in one sentence. The owner decides in question 1 of this set whether a rental may start this way. This card starts after that answer. It assumes the recommended one, so `AppHost` passes null as the tenancy ID to `startIn`.
- IF the owner wants the tenancy first, THEN the tenancy service and its page come before this card, and the card gets them in depends_on.
- The dialog text follows `DISCARD_CHANGES` and the dialog of T2-CAP2-UI-PROPERTY-CREATE.
- The flow reads the date from the device, not from the host, and stops when the device is not in en-US. It reads the stored photo policy from the database with `run-as` and `sqlite3`, which the emulator image of the driver has.
- A failed start does not hold the page. So DESIGN.md asks for the polite live region of `feedback-banner`, and not for the focus move of `Save failure blocks exit`.
- The title of the page is `New inspection`, so the text `Start inspection` names one control on the page. DESIGN.md gives no title.
- The text about the draft on the property page is short-lived: T2-CAP2-UI-CAPTURE-ROOMS replaces it with `Continue inspection`. The plan keeps both pages out of a release until Review has merged.
- The flow gets the function `Card`, because the properties with a draft of earlier runs stand before the new one. It searches the list from the top for the card of one address.
- The inspection rows are a part of their own, because a recording ends after 180 s. Part 3 adds two properties. By address the one without a draft comes first, so the row list can prove the order.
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

## Order
- T2-CAP2-UI-PROPERTY-DRAFT-FIRST merges before, as the last card of screen fix 1a. Both change `PropertiesState.kt` and `AppHost.kt`.
- T2-CAP2-UI-CAPTURE-ROOMS follows and changes the same files.

## Size estimate
A prototype changes 119 lines: `SKILL.md` 7, `InspectionSetupScreen.kt` 60, `PropertiesState.kt` 8, `PropertyHubScreen.kt` 8, `AppHost.kt` 11, `AppNavigation.kt` 1, `PropertiesStateTest.kt` 6, `ui-verify-main-screen.ps1` 18. It uses star imports where a file takes several names of a package, as `PropertiesScreen.kt` does.
The drafter ran the tests and the mutants of this card once on 2026-12-24, on a stack of all prototypes: green, and each mutant failed its test. The summary, the short month, the live region and the new flow came later. The logic of the flow ran with stand-ins for the driver functions, and its query ran on the tables of the schema. Not run, not even compiled: the changes in Kotlin. Not run: the RED run and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the property, inspection and navigation packages passes.
