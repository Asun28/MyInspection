---
id: T2-CAP2-UI-PROPERTY-HUB
title: Open property on a card of the list opens the page of that property with its address, occupancy and boarding house status
status: merged
depends_on: [T2-CAP2-UI-PROPERTY-CREATE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertyHubScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertiesScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertiesState.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/PropertiesStateTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/navigation/FieldLedgerNavigationBarTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-PROPERTY-HUB.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'PropertiesScreen' on the prototype of T2-CAP2-UI-PROPERTY-CREATE (2026-12-23): AppHost.kt is the one caller. git grep -n 'readProperties(' there: AppHost.kt and PropertiesStateTest.kt. git grep -n 'navigation.top' there: AppHost.kt reads the page alone, and this card reads the id of the route with it."
requirements:
  - R1. Each card of the property list shall be a group labelled with the address and hold one full-width button Open property, and the card itself shall take no tap.
  - R2. WHEN the user taps Open property, AppHost shall open the page of that property with the navigation bar.
  - R3. The page shall show the address as a heading, then Rental or Owner-occupied, then Boarding house or Not a boarding house.
  - R4. WHILE no screen starts an inspection, the page shall say Inspections are not available in this version.
  - R5. IF the read fails or core does not list the id of the route, THEN the page shall show the failure with Try again.
  - R6. WHEN the user taps Properties or goes Back on the page, AppHost shall show the list again.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A click on a property card (DESIGN.md: the card is not clickable)
  - A database, driver, file or path type in feature/property
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Start inspection, Continue inspection and Discard draft (screen fixes 2 and 5)"
  - "The facts group and Past inspections (screen fix 5), notices, Healthy Homes and compliance blocks: their services and pages come later"
  - "The property with an active draft first in the list (T2-CAP2-UI-PROPERTY-DRAFT-FIRST)"
  - "The top bar with Back and the short address, the focus on the heading after a push and on Open property after a pop: the one later card for all pages that T2-CAP2-UI-HOST names"
  - "Search and filter: DESIGN.md asks for them only above eight properties"
acceptance:
  - "A1 [R3][R5] PropertiesStateTest - the read of a route gives its own property out of two; an id that core does not list and a read that throws both give Failed (dod)."
  - "A2 [R2] FieldLedgerNavigationBarTest - PROPERTY_HUB is a page with the navigation bar; AppHost already draws the bar from this value (dod)."
  - "A3 [R3] PropertiesStateTest - kindLabel gives Rental and Owner-occupied for the two kinds (dod)."
  - "A4 [R1][R2] Each card draws one tonal button Open property, as wide as the card content and at least 56dp high, which passes the id of its own property. The card has no click, and its surface is a group with the address as its label. AppHost pushes PROPERTY_HUB with that id (reviewer-verified against the diff)."
  - "A5 [R3][R4][R5] The page scrolls, shows the texts of R3 and R4 in this order, and reads the kind through kindLabel, as the list does. It reads on Dispatchers.IO with the id of the route on top. The list and the page share one failure state with one Try again (reviewer-verified against the diff)."
  - "A6 [R1][R2][R3][R4][R6] Attempt evidence holds part 2 of section Device check on the candidate APK: exit 0, with the rows saved, hub and list Met. The row hub shows the address that this run typed, and the navigation bar. System Back leads from the page to the list, where the flow opens the property again, and Properties in the bar leads to the list (reviewer-verified against the diff)."
  - "A7 Attempt evidence holds part 1 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A8 RED first - on the base of this card with the changed tests, two DoD runs exit 1, and Attempt evidence holds both. Without readProperty, kindLabel and PROPERTY_HUB the compile fails. With readProperty giving the whole list, one label for both kinds and PROPERTY_HUB hiding the bar, A1, A2 and A3 fail on their assertions. The second run also needs a placeholder branch for the page in the when of AppHost."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.property.*" --tests "nz.myinspection.app.navigation.*"
dod_exit: 0
dod_assert: PropertiesStateTest passes - a route reads its own property, an unknown id and a failed read are failures, and each kind has its word. FieldLedgerNavigationBarTest passes with the page of a property, which shows the bar. The other property and navigation tests pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the page reads the first property (A1); an unknown id gives an empty page (A1); the page hides the bar (A2); both kinds read Rental (A3)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-PROPERTY-HUB

## Deliverable
The page `PROPERTY_HUB` of one property, and the button of the list that opens it (issue #706, screen fix 1a).
New: `PropertyHubScreen.kt` and `readProperty`. Changed: the card of the list, `AppHost`, `AppPage` and part 2 of the flow.

## Why
`context/DESIGN.md`, below the page contracts: one labelled full-width `Open property` action owns navigation, and the card is structural.
Issue #706, screen fix 1a: a user chooses the property of an inspection.

## Design notes
- `Properties` has no read of one property, so `readProperty` picks it from the list. A list of one owner is short, and the read runs off the main thread.
- `button-secondary` of DESIGN.md is a `FilledTonalButton` of at least 56dp. T2-NOTICE-RECORDED-RESULT adds it as `FieldLedgerSecondaryButton`. IF that card has merged, THEN this card uses that control and builds no second one.
- `Add property` stays the one primary button of the root.
- The page shows the boarding house status, because it sets the legal hours of an inspection and no other page shows the saved answer.
- The line of R4 follows `Not available in this version` of T2-CAP2-UI-BAR. Screen fix 2 replaces it with `Start inspection` or `Continue inspection`. The plan keeps the page out of a release until then.
- `AppHost` shows the title `Property`; the later card for all pages puts the short address there.
- SaveableStateProvider keeps the scroll position of the list while the page covers it.
- The prototype uses the merged code of T2-CAP2-SVC-PROPERTIES and T2-CAP2-UI-HOST and the prototypes of the registered cards after it. IF a merged card names a type or a member differently, THEN this card takes the merged name.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command with `-Ready 'Add property'` and another new output directory. This is part 2.
5. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.

## Order
- T2-CAP2-UI-PROPERTY-DRAFT-FIRST follows and changes the list again.

## Size estimate
A prototype on the prototype of T2-CAP2-UI-PROPERTY-CREATE changes 102 lines: `SKILL.md` 4, `PropertiesScreen.kt` 33, `PropertiesState.kt` 9, `PropertyHubScreen.kt` 25, `AppHost.kt` 7, `AppNavigation.kt` 1, `PropertiesStateTest.kt` 14, `FieldLedgerNavigationBarTest.kt` 3, `ui-verify-main-screen.ps1` 6.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the property and navigation packages passes.
