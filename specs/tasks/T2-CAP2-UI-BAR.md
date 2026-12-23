---
id: T2-CAP2-UI-BAR
title: FieldLedgerNavigationBar shows Properties, Schedule and Settings on a root page, with a filled symbol for the selected one
status: merged
depends_on: [T2-CAP2-UI-HOST]
parallelizable_with: [T2-CAP2-SVC-PROPERTIES, T2-CAP2-UI-PROPERTY-FORM]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/FieldLedgerNavigationBar.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/test/kotlin/nz/myinspection/app/navigation/FieldLedgerNavigationBarTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-BAR.md
plan_ref: plans/capture-2.md
sweep: "git grep -nE 'ImageVector|material-icons' 82097f39 -- android (2026-12-23): no icon library is a dependency, and ruling OD-2 asks for in-file ImageVector symbols. git grep -n 'NavigationBar(' 82097f39 -- android/app/src: no caller yet."
requirements:
  - R1. WHILE a root page is on top, AppHost shall show the navigation bar with Properties, Schedule and Settings in this order.
  - R2. WHILE the skeleton page is on top, AppHost shall show no navigation bar.
  - R3. WHEN the user taps a destination, AppHost shall select it by the rules of AppNavigation.
  - R4. The bar shall draw the selected destination with a filled symbol and each other one with the outline of its own symbol.
  - R5. WHILE Schedule or Settings has no content, its root shall show the text Not available in this version.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A drawable resource for a symbol (ruling OD-2)
  - A fourth destination, or a badge
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The Schedule page (issue #656) and the Settings page with its Defaults row (screen fix 7)"
  - "The bar on the property hub, which DESIGN.md requires for a HUB_STATIC page: the hub card sets it for its own page"
  - "The scroll to the top when the active destination is selected at its root: the card of the first long list"
  - "The focus on the heading after a switch, and page transitions: one later card for all pages"
acceptance:
  - "A1 [R1][R2] FieldLedgerNavigationBarTest - the destinations are Properties, Schedule and Settings in this order, their root pages show the bar, and the skeleton page does not (dod)."
  - "A2 [R4] FieldLedgerNavigationBarTest - each filled symbol has a fill and no stroke, and each outline has the same path with a stroke and no fill (dod)."
  - "A3 [R4] FieldLedgerNavigationBarTest - the three destinations have three different symbols (dod)."
  - "A4 [R1][R3][R4] The bar lists TopLevelDestination.entries with their page titles as labels. The filled form goes to the selected item only, and a tap passes the tapped destination to select. No symbol has a content description, because its label names it. AppHost draws the bar only while isBottomBarVisible (reviewer-verified against the diff)."
  - "A5 [R1][R2][R3][R5] Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0, with the rows schedule, settings and demo Met. The title and the label of the open destination both show its name, so once:Schedule fails when the tap on Settings does nothing (reviewer-verified against the diff)."
  - "A6 RED first - on the base of this card with the new test, two DoD runs exit 1, and Attempt evidence holds both. Without isBottomBarVisible and symbol the compile fails. With the skeleton page showing the bar and every symbol filled, A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.navigation.FieldLedgerNavigationBarTest" --tests "nz.myinspection.app.navigation.AppNavigationTest"
dod_exit: 0
dod_assert: FieldLedgerNavigationBarTest passes - the three destinations have their order and show the bar, the skeleton page shows none, and each destination has its own symbol in a filled and an outlined form. AppNavigationTest passes unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the skeleton page shows the bar (A1); Settings comes before Schedule (A1); inside symbol the filled form is the outline (A2); Schedule uses the symbol of Properties (A3)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card.
---

# T2-CAP2-UI-BAR

## Deliverable
The bottom navigation of the app (issue #706, screen fix 1, last part).
New: `FieldLedgerNavigationBar.kt` and its test. Changed: `AppPage.isBottomBarVisible`, and one line of `AppHost`.

## Why
`context/DESIGN.md`, Bottom navigation and independent stacks: exactly three destinations, visible only on `ROOT_STATIC` and `HUB_STATIC` pages.
Iconography of DESIGN.md: Material Symbols, outlined by default and filled when selected, in a box of 24.

## Design notes
- The bar is the Material `NavigationBar`. Its items are at least 48dp and carry the role and the selected state for TalkBack.
- The outline is the stroke of the same path, so one path per destination is enough.
- `Not available in this version` is a fact, not a promise of a later version. The Defaults page and the Schedule page of #656 replace it.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`.
4. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step of the flow. It does not drop a row or weaken a check.

## Order
- The Schedule set of issue #656 changes the Schedule screens, not this host. No card for the production Schedule page is registered. The card that adds it shall depend on this card. T4-SCHEDULE-UI-VERIFY still names T2-CAPTURE-UI for production navigation, and this card does not change that sentence.

## Size estimate
A prototype on the prototype of T2-CAP2-UI-HOST changes 103 lines: `FieldLedgerNavigationBar.kt` 45, `FieldLedgerNavigationBarTest.kt` 35, `AppNavigation.kt` 10, `AppHost.kt` 3, the flow 6 and `SKILL.md` 4.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `FieldLedgerNavigationBarTest` and `AppNavigationTest` passes.
