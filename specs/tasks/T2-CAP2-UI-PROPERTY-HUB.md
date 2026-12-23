---
id: T2-CAP2-UI-PROPERTY-HUB
title: Open property on a card of the list opens the page of that property with its address, occupancy and boarding house status
status: todo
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

## Attempt evidence
The RED commit `0d844490` holds only tests. The app code is in `49a0ae1c`. The commit `25b7984a` corrects two steps of the flow script and changes no app source. Later commits change only this card file.
The size is 108 changed lines by `git diff --numstat`, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `a route reads its own property, and an unknown id or a failed read is a failure` | passed |
| A2 | `the root pages and the page of a property show the bar, and Add property and the skeleton page do not` | passed |
| A3 | `each kind has its own word` | passed |
| A4, A5 | The diff of `PropertiesScreen.kt`, `PropertyHubScreen.kt` and `AppHost.kt`; the device rows below | for the reviewer |
| A6 | Device check, part 2 | exit 0, every row Met |
| A7 | Device check, part 1 | exit 0, every row Met |
| A8 | The two RED runs below | exit 1 each |

GREEN with the files of `49a0ae1c`, 2026-12-23T14:24Z, the `dod_command`: exit 0, 25 tests, 0 failures.
On `7f5956d5`, 2026-12-23T14:45Z, the `dod_command` with `--rerun` after the task name: exit 0, 25 tests, 0 failures. `aidlc card attempt` runs the plain `dod_command`; Gradle may then reuse the results of an earlier run of the same sources.
Selftest gates 1 and 7 (`scripts/selftest.ps1 -Only 1,7`) on `25b7984a`: exit 0.
A search of the tests found no test outside `allow_paths` that pins `PropertiesScreen`, `readProperties` or `navigation.top`.

### RED (A8)
1. At `0d844490`, 2026-12-23T14:19Z: exit 1. The compile gives `Unresolved reference` for `readProperty`, `kindLabel` and `PROPERTY_HUB`.
2. With `readProperty` giving the whole list, `Rental` for both kinds, `PROPERTY_HUB` without the bar and a placeholder branch in `AppHost`, 2026-12-23T14:22Z: exit 1, 25 tests, 3 failures, all on assertions.
   A1 expected the property `b` alone and found `a` and `b`. A2 expected `PROPERTY_HUB` as the fourth page with the bar and found three pages. A3 expected `[Rental, Owner-occupied]` and found `[Rental, Rental]`.

### Mutants and guard sweep (R4)
The mutants of `PropertiesState.kt` ran in one Gradle run on `25b7984a`; the unchanged copy passed its 4 tests in that run. The mutant of `AppNavigation.kt` ran alone on the same commit: 25 tests, 1 failure.

| Mutant | Failed item |
|---|---|
| the page reads the first property | A1 |
| an unknown id gives an empty page | A1 |
| a failed read throws in `readProperty` | A1 |
| both kinds read Rental | A3 |
| the page hides the bar | A2 |

The words `Boarding house` and `Not a boarding house` have no JVM test. The device rows show the second one.

### Device check (A6, A7)
Serial `emulator-5580`, headless, API 35. The candidate APK has the sha256 `d8ab1790f43867998c71a1d4abcd4af48e6a43d77af728de549fcf15c71d0bf3`.
It was built from `49a0ae1c`. The app sources of the candidate are the same.
The flow taps the `Open property` below the address of its own run, so another property in the list cannot take the tap. It opens the page, goes Back, opens it again and then checks the row `hub`. If Back left the app, the second tap would find no button and the driver would fail.

A first run of part 2, 2026-12-23T14:28Z, ended with exit code 1 after the row `hub` was Met. The step `Tap 'Properties'` stopped: Android reports the selected item of the bar as not clickable, and `Tap` needs a clickable node. The flow now presses the middle of the text. The APK stayed the same.

Part 2, 2026-12-23T14:33Z, driver exit code 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property\|Cancel, above:Address\|Occupancy, above:Occupancy\|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property\|Cancel=True, above:Address\|Occupancy=True, above:Occupancy\|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `c516eaf65fa7b96e5844eb7a8bd8b6af14725e448f7d2cadbf5ba0b6fe9840a6` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `e92da74230c1cdafb90dab77275107f9712142cebd5f03da0acefab7146777d2` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `993ec8e325029cb6d85f2af69d69a0d017065cde651a7a83532d1ef91f2f7353` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `07990efc1a61c07fa0b3bccc74cf6e491f9c4ff58a00b9640764f0ce8384800a` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `1eeb394131d2fd9d80bbd1f44f6fe9c351b943787f49275ddf545034e8ebd4ab` | Met |
| large | seen:1 Rimu Road 349447165, seen:Cancel, seen:Save property | seen:1 Rimu Road 349447165=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `09f119acf4fdbeaaad3801b18f3b95fc71389fa7354a7f6e622d36a9a5b3ce2f` | Met |
| saved | once:1 Rimu Road 349447165, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349447165=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `ece7fbc21617d70ef339e6450ae4b739855ad15b04e0d1c3ad61653f2f635282` | Met |
| hub | above:Property\|1 Rimu Road 349447165, seen:Rental, seen:Not a boarding house, seen:Inspections are not available in this version., seen:Schedule, no:Open property | above:Property\|1 Rimu Road 349447165=True, seen:Rental=True, seen:Not a boarding house=True, seen:Inspections are not available in this version.=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `a75bd22cb4491975d152fe35a8e3ab29265244ba4083edfd3021f1f8b376fbe7` | Met |
| list | seen:1 Rimu Road 349447165, seen:Open property, seen:Add property, no:Inspections are not | seen:1 Rimu Road 349447165=True, seen:Open property=True, seen:Add property=True, no:Inspections are not=True | list.png sha256 `ece7fbc21617d70ef339e6450ae4b739855ad15b04e0d1c3ad61653f2f635282` | Met |
| video | finished file that lasts to the list tap (112.4 s) | 119.3 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `5e75023dd819052a08765f64369101142eb297231c9cebdbcc1edae820dc7e12` | Met |

Part 1, 2026-12-23T14:40Z, driver exit code 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `cc0238eec0fa7e53e568084f1b655f3a8ed197583207b1445f81685d62dd3e3b` | Met |
| schedule | seen:Not available in this version, once:Properties, once:Settings, no:Open the skeleton demo | seen:Not available in this version=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `b0f491148c6ce454526c7cdbe921adc760997cf46360c3da30d51a9ed2389d23` | Met |
| settings | seen:Not available in this version, once:Properties, once:Schedule, no:Open the skeleton demo | seen:Not available in this version=True, once:Properties=True, once:Schedule=True, no:Open the skeleton demo=True | settings.png sha256 `91a718b8c5547cde0a4834aa2873cc709355b0c433ddd2b0e64f6efff41a232e` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `778d21d07290d3b57a6c4588c2f31a4faac86e3200973e5b720e3af0c87e9e2b` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `afc5f6a2cb855fc2d97c4e06de6b64b68c9679ad29105d732ac230455895383e` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `778d21d07290d3b57a6c4588c2f31a4faac86e3200973e5b720e3af0c87e9e2b` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `f201e5e0908e2d92dd0b49b1269a61517df681d3466a0f2120ed24e32d9fd8e1` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `07ef8540af51ef6d00509e534686aabdf3b4801f3806416a0e45b828dc6b438c` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `2f48c433f7804f8e9106aa87ef73f9b38addf61a4c823d6745cef501f5bf97fd` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `a0a9196060ea111c584ef73632605e4f105ee87430a629e1f7beb2be983fd174` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `802dc6cc50db30e989a134c94783ddbb3285e6ac9e76a2dbc04bd4fa20d33312` | Met |
| video | finished file that lasts to the step-3 tap (83.5 s) | 93.1 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `6390cd0f181a717e5a4ff5f89507b551b89a7f009b629135782b2139221d6103` | Met |

Each picture was looked at. Each shows the page that its row names. No black screen appeared.
The emulator and the driver of each run had the Windows priority AboveNormal, as docs/LESSONS.md describes.
Not shown on a device: the failure state with `Try again`, a boarding house, an owner-occupied property, and TalkBack.
