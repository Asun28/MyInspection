---
id: T2-CAP2-UI-BAR
title: FieldLedgerNavigationBar shows Properties, Schedule and Settings on a root page, with a filled symbol for the selected one
status: todo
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

## Attempt evidence
Run of 2026-12-23 by the orch lane (session 03bae268, goal g-20261223080126-e9de9f), on base 13cfa45d. Each step is one run of the `dod_command`. Every step except RED 1 adds `--rerun`, so no test result comes from the build cache.

| Step | Result |
| --- | --- |
| RED 1 (A6) at 885613d8: the new test without `isBottomBarVisible` and `symbol` | DoD exit 1 in 89 s, the test compile fails: `Unresolved reference` for `isBottomBarVisible` and `symbol` |
| RED 2 (A6) at 406b30f5: every page shows the bar, every symbol is filled | DoD exit 1 in 90 s, 10 tests, 2 failed on their assertions: A1 found `SKELETON` among the pages with a bar, A2 found a fill in the outline |
| GREEN, the code of 923a5cf1 | DoD exit 0 in 78 s, 10 tests, 0 failed, 0 skipped |

| Item | Proof | Result |
| --- | --- | --- |
| A1 | FieldLedgerNavigationBarTest `the root pages of Properties, Schedule and Settings show the bar, and the skeleton page does not` | pass |
| A2 | FieldLedgerNavigationBarTest `the selected symbol is filled, and the other form is the outline of the same path` | pass |
| A3 | FieldLedgerNavigationBarTest `the three destinations have three different symbols` | pass |
| A4 | `FieldLedgerNavigationBar.kt`: the loop over `TopLevelDestination.entries`, `isFilled = isSelected`, `onSelect(destination)`, `contentDescription = null`. `AppHost.kt`: the last line of the outer `Column` | ready for the reviewer |
| A5 | The driver run below | exit 0, every row Met |
| A6 | The rows RED 1 and RED 2 | exit 1 each time |
| Selftest | `scripts/selftest.ps1 -Only 1,7` on 923a5cf1, as CLAUDE.md asks for a change of this skill and flow script | exit 0, `[SELFTEST-ONLY-PASS] gates=1,7` |
| Size | 100 added and 16 deleted lines outside this card file, of 120 | pass |

Driver run of section Device check on the APK of 923a5cf1: serial emulator-5580, API 35, night mode off, font scale 1.0, APK sha256 `43c4907970da67f2d5f33285b841d6070c52dd4dda32aed82b328a55463c60f3`, exit 0. The captures are in `_local/lanes/T2-CAP2-UI-BAR/cap/923a5cf1/card-1` of the main checkout.

| Row | Observed | Capture | Result |
| --- | --- | --- | --- |
| root | has:Properties=True, has:Open the skeleton demo=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `6227fcd32710c76a5f068c4d17e80ac58921cf98836b3ceddf6d61f254e56507` | Met |
| schedule | seen:Not available in this version=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `9c57321f3a4e2d7f9a62897dc4afef3ea0793685940f852f9fb51a27c9b71510` | Met |
| settings | seen:Not available in this version=True, once:Properties=True, once:Schedule=True, no:Open the skeleton demo=True | settings.png sha256 `5051faff1be1e2255ae5d6c7801104fc277b2d031d1026adb0657e7ff3981c3e` | Met |
| demo | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `f4360d7648e83696f26076e1e409547eed359ee261fdbbe0e66759e7eefcf3b6` | Met |
| back | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `18a4e767a6c26d4784272a367f9a767e335deecdebf6a3ba7a78a1b74d320079` | Met |
| base | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `f4360d7648e83696f26076e1e409547eed359ee261fdbbe0e66759e7eefcf3b6` | Met |
| visible | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `f4360d7648e83696f26076e1e409547eed359ee261fdbbe0e66759e7eefcf3b6` | Met |
| step-1 | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `cd8b7ffdc7d531dbc3e66a35d88aeb8ff8d5c9204dd8f0e926c63f2165cf384f` | Met |
| negative | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `c3fe78156ac34d283a94d1b71344cf248e7d087516c704fa12e82dc11f02fcd9` | Met |
| step-2 | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `8affc2c14c6b11b808f49e3a3dbbb67b753ad5bd288e5abcf23e0212bffe5b45` | Met |
| step-3 | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `7e58bbc4635fbbfac818f4c096a62b3c7e88e947bc081d40c31844b62994f197` | Met |
| video | 95.8 s, recorder at step-3 alive, at the end gone, error: | video.mp4 sha256 `bbb207d9bba2034fcdce2cc5b8d88d949d4269fc4f7d79e68274458d00ce8867` | Met |

I looked at each picture. The filled symbol is on the open destination, the other two are outlines, and no label is cut. The skeleton page has no bar.

Mutants on 923a5cf1, each alone with `--rerun`, then the file restored and compared with the commit. The unchanged code passed the same runner first. No mutant had a compile error.

| Mutant | Failing item |
| --- | --- |
| M1 the skeleton page shows the bar | A1 |
| M2 Settings comes before Schedule | A1 |
| M3 the filled form is the outline | A2 |
| M4 Schedule uses the symbol of Properties | A3 |
| M5 the Settings page shows no bar | A1 |
| M6 the filled form also has a stroke | A2 |

M5 and M6 are additions of this run. Guard sweep: `isBottomBarVisible` is M1 and M5, and `takeIf` and `takeUnless` in `symbol` are M3 and M6. `if (page.isBottomBarVisible)` in `AppHost` and `isSelected` in the bar have no JVM test, because the module has no Compose test runner. The rows `root` and `demo` check the first one on the device. A4 and the pictures cover the second one.
