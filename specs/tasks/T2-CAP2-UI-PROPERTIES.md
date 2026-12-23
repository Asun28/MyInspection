---
id: T2-CAP2-UI-PROPERTIES
title: The Properties root lists the active properties, and shows an empty state and a failed read as different states
status: todo
depends_on: [T2-CAP2-UI-BAR, T2-CAP2-SVC-PROPERTIES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertiesScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertiesState.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/MainActivity.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/PropertiesStateTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-PROPERTIES.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'AppHost(' on the prototype of T2-CAP2-UI-BAR (2026-12-23): MainActivity.kt is the one caller, and it now passes the services. git ls-files android/app/src/main/kotlin/nz/myinspection/app/feature/property at 82097f39: no file yet."
requirements:
  - R1. WHEN the Properties root opens, it shall read the properties through AppServices.properties off the main thread.
  - R2. WHILE at least one property exists, the root shall show one card for each property with its address and Rental or Owner-occupied, in the order of core.
  - R3. WHILE no property exists, the root shall show No properties yet with the reason that an inspection needs one.
  - R4. IF the read fails, THEN the root shall show the failure with Try again, and not the empty state.
  - R5. WHEN the user taps Try again, the root shall read again.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A click on a property card (DESIGN.md: the card is not clickable)
  - A database, driver, file or path type in feature/property
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "Add property (T2-CAP2-UI-PROPERTY-CREATE, named in the plan and not registered). It merges before a release shows the empty state."
  - "The result action, the active draft first, the next inspection and the last finalized date of a card: T2-CAP2-UI-PROPERTY-HUB, named in the plan, adds the first two, so the choice of a property stays open until it merges. The last two, and the sort by due date before address, need a service"
  - "An indicator while the list loads: the read is local"
acceptance:
  - "A1 [R2][R3] PropertiesStateTest - the state keeps the order of core, and no property gives a loaded empty list (dod)."
  - "A2 [R4] PropertiesStateTest - a read that throws gives Failed, not an empty list (dod)."
  - "A3 [R1][R2][R3][R5] AppHost runs the read on Dispatchers.IO. The screen starts it when it opens and once for each Try again. A loaded list draws one card for each returned property, in the order of core. Each card shows the address of that property and its own label, Rental or Owner-occupied, and has no click (reviewer-verified against the diff)."
  - "A4 [R3][R4][R5] Loaded without a property draws No properties yet and An inspection needs a property. Failed draws the failure text and Try again, and never the empty state. The onClick of Try again starts one new read (reviewer-verified against the diff)."
  - "A5 [R3] Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0, and the row root sees No properties yet and An inspection needs a property. (reviewer-verified against the diff)."
  - "A6 RED first - on the base of this card with the new test, two DoD runs exit 1, and Attempt evidence holds both. Without readProperties the compile fails. With readProperties stubbed to a loaded empty list, A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.property.PropertiesStateTest" --tests "nz.myinspection.app.navigation.*"
dod_exit: 0
dod_assert: PropertiesStateTest passes - the list keeps the order of core, an empty list is loaded, and a failed read is Failed. The navigation tests pass unchanged, and :app compiles with the list in AppHost.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the state sorts the list again (A1); a failed read gives an empty list (A2)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card.
---

# T2-CAP2-UI-PROPERTIES

## Deliverable
The property list of `PROPERTIES_ROOT` (issue #706, screen fix 1a, first part).
New: `PropertiesScreen.kt`, `PropertiesState.kt` and `PropertiesStateTest`. Changed: `AppHost` takes the `AppServices` of `AppRoot`.

## Why
`context/DESIGN.md`, page contract of `PROPERTIES_ROOT`: `property-summary-card` surfaces, and `No properties yet` with the reason that an inspection needs a property.
Issue #706, screen fix 1a: a user chooses the property of an inspection.

## Design notes
- The screen gets a function, not `Properties`. The host chooses the dispatcher.
- The page leaves the composition when another page covers it, so a return reads the list again. `AppHost` keeps the scroll position of the list. A saved property then shows without an event.
- A failed read keeps its own text, `Couldn’t read the properties on this device.`, because an empty state would tell the user that the records are gone.
- The skeleton button stays above the list until screen fix 3.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`.
4. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step of the flow. It does not drop a row or weaken a check.

## Size estimate
A prototype on the prototypes of T2-CAP2-UI-BAR and T2-CAP2-SVC-PROPERTIES changes 119 lines: `PropertiesScreen.kt` 56, `PropertiesState.kt` 18, `PropertiesStateTest.kt` 27, `AppHost.kt` 12, `MainActivity.kt` 2, the flow 2 and `SKILL.md` 2.
It leaves one line for a repair. IF the repair needs more, THEN the lane first folds the imports or the KDoc of its own new files, and then stops at 120.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `PropertiesStateTest` and the navigation tests passes.

## Attempt evidence
Run of 2026-12-23 by the orch lane (session 03bae268, goal g-20261223095704-075f16), on base 5ab15e5f. Each step is one run of the `dod_command` with `--rerun` added, so no test result comes from the build cache.

| Step | Result |
| --- | --- |
| RED 1 (A6) at 3dcf4beb: the new test without `PropertiesState` and `readProperties` | DoD exit 1 in 161 s, the test compile fails: `Unresolved reference` for `PropertiesState` and `readProperties` |
| RED 2 (A6) at b948d97a: `readProperties` gives a loaded empty list | DoD exit 1 in 339 s, 12 tests, 2 failed on their assertions: A1 and A2 each found `Loaded(properties=[])` |
| GREEN, the code of aefa65c3 | DoD exit 0, 12 tests, 0 failed, 0 skipped |
| Final code bd2bf07d: the layout imports of `PropertiesScreen.kt` folded to stay within the budget | DoD exit 0 in 49 s, 12 tests, 0 failed, 0 skipped |

| Item | Proof | Result |
| --- | --- | --- |
| A1 | PropertiesStateTest `the list keeps the order of core, and no property is a loaded empty list` | pass |
| A2 | PropertiesStateTest `a failed read is not an empty list` | pass |
| A3 | `AppHost.kt`: `withContext(Dispatchers.IO)`. `PropertiesScreen.kt`: `produceState` with the key `attempt`, `items(shown.properties)` and `PropertySummaryCard`. The rows `list` and `kept` below | ready for the reviewer |
| A4 | `PropertiesScreen.kt`: the branches `Failed` and `Loaded`. The rows of the failed read below | ready for the reviewer |
| A5 | The driver run of section Device check below | exit 0, every row Met |
| A6 | The rows RED 1 and RED 2 | exit 1 each time |
| Selftest | `scripts/selftest.ps1 -Only 1,7` on bd2bf07d, as CLAUDE.md asks for a change of this skill and flow script | exit 0, `[SELFTEST-ONLY-PASS] gates=1,7` |
| Size | 112 added and 6 deleted lines outside this card file, of 120 | pass |

Driver run of section Device check on the APK of bd2bf07d: serial emulator-5580, API 35, night mode off, font scale 1.0, APK sha256 `636e56959a62bcd449c2f74b82e7ea2b19feeae7023de55077d786c94cddb6de`, exit 0. The captures of the three runs are in `_local/lanes/T2-CAP2-UI-PROPERTIES/cap/bd2bf07d` of the main checkout.

| Row | Observed | Capture | Result |
| --- | --- | --- | --- |
| root | has:Properties=True, has:Open the skeleton demo=True, seen:No properties yet=True, seen:An inspection needs a property.=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `db4a66dc97e10183e87d1c20633241cfe296f4245ddb4ccbb4037a8a7f119e6c` | Met |
| schedule | seen:Not available in this version=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `4893878f55cfce336270757afb6e90aaa2c6c2bdce9d092c56c7b176726d0a1c` | Met |
| settings | seen:Not available in this version=True, once:Properties=True, once:Schedule=True, no:Open the skeleton demo=True | settings.png sha256 `3e2cd6c0844904a4f3af7c64b2f4d984b2b273fd73b76d40e46c492bc7fe4b5b` | Met |
| demo | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `025d4300a30f796dffd5be86e236401dc3d9f53671faec1ad19a36f3b46d866b` | Met |
| back | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `4433d140b75d163463e7bc8847cac3a9f86f926f85d79209c3764ee03ece18be` | Met |
| base | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `025d4300a30f796dffd5be86e236401dc3d9f53671faec1ad19a36f3b46d866b` | Met |
| visible | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `025d4300a30f796dffd5be86e236401dc3d9f53671faec1ad19a36f3b46d866b` | Met |
| step-1 | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `cc02540e1a16566c655a062ffa7f567758f7e15d086744307bd6a24e3189344c` | Met |
| negative | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `cc02540e1a16566c655a062ffa7f567758f7e15d086744307bd6a24e3189344c` | Met |
| step-2 | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `f9a1e0ab4cc1da87c52131d12623d4a79a356ec1d48030123b7233fd896c1b3c` | Met |
| step-3 | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `49f3245c274db906c8ff6d308cd772073ddcb2b24b09a47b6648dfc0c2ed2dbe` | Met |
| video | 133.1 s, recorder at step-3 alive, at the end gone, error: | video.mp4 sha256 `660b0569d2010c94c7e71094931763fd7bcb9402eaf47742d0bdc5c5ef706a5d` | Met |

I looked at each picture. The empty state starts at the 16dp margin of the title, and no text is cut.

Two added runs on the same APK, each with its own flow outside the repository. A flow writes rows into the app database of the emulator with `sqlite3`, because no screen creates a property yet, and removes them at its end: 0 rows left each time.

The list, with 12 rows, exit 0. The row `kept` is after a visit to Schedule, and the row `dark` is in night mode.

| Row | Observed | Capture | Result |
| --- | --- | --- | --- |
| list | seen:Alpha Street 1=True, above:Alpha Street 1\|beta Road 2=True, above:beta Road 2\|Charlie Avenue=True, once:Owner-occupied=True, seen:Rental=True, no:No properties yet=True, no:Try again=True | list.png sha256 `e1b65b83d8fe5b62103eb2c3e63f69a60c538f121906bb755b818cf5a169b885` | Met |
| scrolled | seen:Zulu Lane 9=True, no:Alpha Street 1=True | scrolled.png sha256 `a259c91da3001c00c639cae7c2507f90a924f42026eb5e7008ad86b0ea382304` | Met |
| kept | seen:Zulu Lane 9=True, no:Alpha Street 1=True | kept.png sha256 `afc9658b40fe0811bf01caa37bb539c74fb0ba67c5042baeac979d9da86723f8` | Met |
| dark | seen:Alpha Street 1=True, seen:Rental=True, once:Owner-occupied=True | dark.png sha256 `42c1b61a60e4095a950702308108f04710c697609ba6eb75088aed9458fc5c8a` | Met |
| video | 80.2 s, recorder at dark alive, at the end gone, error: | video.mp4 sha256 `997413748614b8b1d4cc3e712e77eeb8810ec4ffc22e210d96d0b776585d0c03` | Met |

The address nodes of the first two cards have no clickable ancestor. In the pictures, in light and in dark mode, each card has the 16dp side margin and a gap to the next card, a long address wraps, and the last card ends above the bar.

The failed read, exit 0. The driver log prints a straight apostrophe for the typographic one of the check and the screen. One row with an unknown kind makes the read of core throw. The row `failed-again` is after a tap on `Try again` with that row still there. The row `no-read-alone` is after its removal and before the next tap.

| Row | Observed | Capture | Result |
| --- | --- | --- | --- |
| failed | seen:Couldn't read the properties on this device.=True, seen:Try again=True, no:No properties yet=True, no:Alpha Street 1=True | failed.png sha256 `b4a209f6fd8daec7d8f2ed2ab6f7a78e264b8b8461187e2c314a4824813ae5df` | Met |
| failed-again | seen:Couldn't read the properties on this device.=True, seen:Try again=True, no:No properties yet=True | failed-again.png sha256 `b4a209f6fd8daec7d8f2ed2ab6f7a78e264b8b8461187e2c314a4824813ae5df` | Met |
| no-read-alone | seen:Couldn't read the properties on this device.=True | no-read-alone.png sha256 `0633f827a24087bde1914278d84a4e24a54e71245914c3ce9cac15b3813f8e89` | Met |
| repaired | seen:Alpha Street 1=True, seen:Rental=True, no:Try again=True | repaired.png sha256 `5ee488652d819d09e95f63655d7b22c57c8e7fcd92a6658fcb24262cdf3a6ee9` | Met |
| video | 41.6 s, recorder at repaired alive, at the end gone, error: | video.mp4 sha256 `cc2e44ed5bec2c4366040bace5c4b2af1191b1c7fdb5d441bef300a86d135024` | Met |

Mutants on bd2bf07d, each alone with `--rerun`, then the file restored and compared with the commit. The unchanged code passed the same runner first. No mutant had a compile error.

| Mutant | Failing item |
| --- | --- |
| M1 the state sorts the list again | A1 |
| M2 a failed read gives an empty list | A2 |
| M3 an empty list gives a failure | A1 |

M3 is an addition of this run. Guard sweep: the `catch` of `readProperties` is M2. The branches of `PropertiesScreen` have no JVM test, because the module has no Compose test runner. The rows `root`, `list`, `failed` and `repaired` show each branch on the device, and `list` shows both labels.
