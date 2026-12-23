---
id: T2-CAP2-UI-NAV
title: AppNavigation keeps one page stack for each of the three destinations, by the stack rules of DESIGN.md
status: todo
depends_on: []
parallelizable_with: [T2-CAP2-UI-ROOT, T2-CAP2-SVC-PROPERTIES, T2-CAP2-SVC-PHOTO-RUN, T2-CAP2-SVC-PHOTO-CLEANUP]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/test/kotlin/nz/myinspection/app/navigation/AppNavigationTest.kt
  - specs/tasks/T2-CAP2-UI-NAV.md
plan_ref: plans/capture-2.md
requirements:
  - R1. AppNavigation shall start at the root of Properties.
  - R2. WHILE the selected destination shows its root page, canPop shall be false.
  - R3. WHEN an inactive destination is selected, AppNavigation shall show the page on top of the stack of that destination and shall keep every other stack.
  - R4. WHEN the active destination is selected, AppNavigation shall return it to its root page.
  - R5. WHEN the entry on top is pushed again, AppNavigation shall not change.
  - R6. WHEN pop is called, AppNavigation shall show the page below.
  - R7. IF a root page is pushed, THEN AppNavigation shall refuse it with an exception.
  - R8. pageKeys shall give one key for each open page of a stack, so that a covered page keeps its key and a closed page loses it.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - An Android or Compose import in AppNavigation.kt
  - A caller of AppNavigation in the main source set
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The composable host, the saved form and system Back (T2-CAP2-UI-HOST)"
  - "The navigation bar (T2-CAP2-UI-BAR)"
  - "REPLACE and RETURN_TO routes: no page of this set uses one"
acceptance:
  - "A1 [R1][R2] AppNavigationTest - a new AppNavigation shows PROPERTIES_ROOT and cannot pop (dod)."
  - "A2 [R2][R3] AppNavigationTest - each of the three destinations gets its own page. Each shows its root first and cannot pop there. Each is then left and selected again, shows its own page and can pop (dod)."
  - "A3 [R4][R6] AppNavigationTest - with two pages open, a pop shows the first one, and the active destination returns to its root (dod)."
  - "A4 [R5][R7] AppNavigationTest - after two pushes of one entry it is on top, and one pop shows the root; a push of a root page throws (dod)."
  - "A5 [R8] AppNavigationTest - three open pages have three different keys, a second page leaves the keys below it, the keys of Properties stay the same while Settings is selected, and a pop or a return to the root drops the keys of the closed pages (dod)."
  - "A6 Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0, every row Met. It shows only that the app still starts and runs its flow (reviewer-verified against the diff)."
  - "A7 RED first - on the base of this card with the new test, two DoD runs exit 1, and Attempt evidence holds both. Without AppNavigation the compile fails. With select, push and pop stubbed to return this, A2 to A5 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.navigation.AppNavigationTest"
dod_exit: 0
dod_assert: AppNavigationTest passes - three independent stacks, a second selection of the active destination returns to its root, a repeated push opens one page, a root page cannot pop or be pushed, and only a closed page loses its key.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - canPop is always true (A1); canPop is always false (A2); a selection drops the other stacks (A2); a selection of the active destination changes nothing (A3); a repeated push opens a second page (A4); a root page can be pushed (A4); pageKeys gives only the page on top (A5); pageKeys reads the stack of the selected destination (A5)
doc_sync: None after merge.
---

# T2-CAP2-UI-NAV

## Deliverable
The navigation state of the app as plain Kotlin (issue #706, screen fix 1, second part).
New: `AppPage`, `TopLevelDestination`, `RouteEntry` and `AppNavigation` in `app/navigation/`, and `AppNavigationTest`.

## Why
`context/DESIGN.md`, Bottom navigation and independent stacks: the app owns exactly three stacks, and a switch never pushes a tab onto another stack.
The host and its rules together exceed 120 lines, so the rules come first. T2-CAP2-UI-HOST is their first caller.

## Design notes
- `AppPage` names a page as `PageId` of DESIGN.md does. It holds only the pages that the host can open. Each later screen card adds its own page.
- `SKELETON` is no page of DESIGN.md. It keeps the walking skeleton reachable until screen fix 3 deletes it (section 7 of the plan).
- `RouteEntry.id` is the id of the property or inspection of a route. No page of this set needs a second argument.
- The app uses no navigation library. A new dependency needs a license check, and these rules take 49 lines.
- `pageKeys` names the kept state of each open page. T2-CAP2-UI-HOST keeps a state for as long as its key exists.
- No caller shows these rules on a screen yet, so the device check covers only the start of the app and its old flow.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Walking skeleton' -Flow scripts\ui-verify-main-screen.ps1`.
4. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step of the flow. It does not drop a row or weaken a check.

## Order
- The debug host `UiVerificationActivity` stays a list of fixtures. Issue #656 adds the Schedule page to this host later, so the app gets one navigation host.

## Size estimate
A prototype changes 114 lines: `AppNavigation.kt` 49 and `AppNavigationTest.kt` 65.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `AppNavigationTest` passes.

## Attempt evidence
RED commit `9ed6327b` holds only the test. The code commit is `199283e1`; later commits change only this card file.
Each run below is the `dod_command`. Each run with the class present also had `--rerun`, so that no result came from the build cache.

| Item | Proof | Result |
|---|---|---|
| A1 | `the app starts at the root of Properties, where Back leaves the app` | passed |
| A2 | `each destination keeps its own stack while another one is selected` | passed |
| A3 | `the active destination returns to its root, and a pop shows the page below` | passed |
| A4 | `a second activation of the same page opens it once, and a root page is never pushed`, with the root page of each destination | passed |
| A5 | `a covered page keeps its key and a closed page loses it`; also one page open twice, and one page open in two stacks | passed |
| A6 | The driver run below, on the APK of `199283e1` | exit 0, every row Met |
| A7 | The two RED runs below | exit 1 each |

GREEN at `199283e1`, 2026-12-23: exit 0, 5 tests, 0 failures.

### RED (A7)
1. At `9ed6327b`, without AppNavigation: exit 1. The compile gives 89 errors, all in `AppNavigationTest.kt`, the first `Unresolved reference 'TopLevelDestination'`.
2. With `select`, `push` and `pop` stubbed to return this: exit 1, 5 tests, 4 failures. A1 passes.

| Item | Failed assertion of run 2 |
|---|---|
| A2 | line 28: expected page SCHEDULE_ROOT, found PROPERTIES_ROOT |
| A3 | line 42: expected page SKELETON, found PROPERTIES_ROOT |
| A4 | line 50: expected page SKELETON, found PROPERTIES_ROOT |
| A5 | line 59: expected the key `PROPERTIES 0 PROPERTIES_ROOT null`, found an empty list |

### Mutants and guard sweep (R4)
Each mutant ran alone: exit 1, 5 tests, and a failed assertion in the test of each named item.

| Mutant of AppNavigation.kt | Failed tests |
|---|---|
| canPop is always true | A1, A2, A3 |
| canPop is always false | A2 |
| a selection drops the other stacks | A2, A5 |
| a selection of the active destination changes nothing | A3, A5 |
| a repeated push opens a second page | A4 |
| a root page can be pushed | A4 |
| only the root page of the selected destination is refused | A4 |
| pageKeys gives only the page on top | A5 |
| pageKeys reads the stack of the selected destination | A5 |
| a key leaves out the position in the stack | A5 |
| a key leaves out the destination | A5 |

### Device check (A6)
The only run, 2026-12-23T03:21Z: serial `emulator-5580`, headless Pixel_6, API 35, the unchanged flow `scripts/ui-verify-main-screen.ps1`.
APK sha256, built and installed: `8ac6009e9dca457f078cf5c949a25b0e9806d392f8f2987b44c66190f816fe54`. No code of the app calls AppNavigation, so the run shows only that the app still starts and runs its flow.

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `7c098a4da58c3d9b67bf8e98648d314a4f7490f0882c3456e3814d2412ed6d50` | Met |
| visible | seen:Walking skeleton, seen:Address | seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `7c098a4da58c3d9b67bf8e98648d314a4f7490f0882c3456e3814d2412ed6d50` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `fec083f7a2ac2fa143a3157817cc430ace701a9b395e45bd4a5af41429e729a3` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `87f7573f33afcdc02a8c35fc745b0d41b9563fc97f3f7bd8c63f9fbfb64e8dd7` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `325439d81ef26f1fee563455499cd37ef3fd31de3641ac64caffd75944aab15e` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `2ecb8ac3bea755ac4045c21ed6ab7475d1b2c6f913aac65a7bfdd4c285612d86` | Met |
| video | finished file that lasts to the step-3 tap (48.7 s) | 59.1 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `ac9537a7c42309399c4ec43fe797a833a9dc28bf9177784400d206c4f3b805f1` | Met |

Driver exit code: 0, last line `job: 0 left`. After the run no adb, emulator or qemu process was left, and nothing listened on 5037, 5580 or 5581.
Each picture was looked at. `base` and `visible` are the same picture: the empty form below the status bar. `step-1` and `negative` show the started inspection, `step-2` the item text, and `step-3` the selected condition with `Export PDF` enabled.
The captures are outside every worktree, on the machine of the owner.
