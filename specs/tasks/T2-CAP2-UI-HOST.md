---
id: T2-CAP2-UI-HOST
title: AppHost shows the page on top of the stack, keeps the stacks over a process restart, and opens the skeleton from the Properties root
status: todo
depends_on: [T2-CAP2-UI-ROOT, T2-CAP2-UI-NAV]
parallelizable_with: [T2-CAP2-SVC-PROPERTIES]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/main/kotlin/nz/myinspection/app/MainActivity.kt
  - android/app/src/test/kotlin/nz/myinspection/app/navigation/AppNavigationTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-HOST.md
plan_ref: plans/capture-2.md
sweep: "git grep -nE 'ui-verify-main-screen|Walking skeleton' 82097f39 -- scripts .claude android (2026-12-23): the flow script and SKILL.md of verify-main-screen name the ready text, and SkeletonScreen.kt draws it. The driver takes the ready text as an argument. git grep -n 'SkeletonScreen(' 82097f39 -- android/app/src: MainActivity.kt is the one caller, and it moves to AppHost.kt."
requirements:
  - R1. AppHost shall show the title of the page on top as a heading, with the content of that page below it.
  - R2. WHEN the user goes Back on a page above a root, AppHost shall show the page below.
  - R3. WHEN the activity is created again from its saved state, AppHost shall show the same destination and the same stacks.
  - R4. WHILE a page is covered, by a page above it or by another destination, AppHost shall keep its saveable state until that page is closed.
  - R5. IF the saved form names a page that no longer exists, THEN restore shall drop that page and every page above it in its stack only.
  - R6. The Properties root shall open the walking skeleton with one tap.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A second navigation host, or a change to UiVerificationActivity.kt
  - A change to the skeleton package
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The navigation bar, and so a way to Schedule and Settings (T2-CAP2-UI-BAR)"
  - "The property list (T2-CAP2-UI-PROPERTIES)"
  - "The top app bar with a Back button, page transitions, and the focus on the heading after a push: one later card for all pages"
  - "The scroll to the top when the active destination is selected at its root: no page of this card scrolls"
acceptance:
  - "A1 [R3] AppNavigationTest - save and restore keep the selected destination, both open stacks and the id of a route (dod)."
  - "A2 [R5] AppNavigationTest - a stack with an unknown page keeps the page below it only, and the other stack stays whole (dod)."
  - "A3 [R1][R2][R3] AppHost holds the navigation in rememberSaveable through save and restore, enables BackHandler only while canPop, and draws the title with heading semantics (reviewer-verified against the diff)."
  - "A4 [R4] Each page is drawn in a SaveableStateProvider under its key of pageKeys. Each navigation change goes through go, which removes the state of each key that is gone and of no other (reviewer-verified against the diff)."
  - "A5 [R1][R2][R6] Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0, with the rows root, demo and back Met (reviewer-verified against the diff)."
  - "A6 RED first - on the base of this card with the new tests, two DoD runs exit 1, and Attempt evidence holds both. Without save and restore the compile fails. With restore stubbed to a new AppNavigation, A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.navigation.AppNavigationTest" --tests "nz.myinspection.app.AppRootTest"
dod_exit: 0
dod_assert: AppNavigationTest passes - the saved form restores each stack, and an unknown page drops with the pages above it. AppRootTest passes unchanged, and :app compiles with AppHost in MainActivity.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the saved form drops the id of a route (A1); restore skips an unknown page and keeps the pages above it (A2)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card.
---

# T2-CAP2-UI-HOST

## Deliverable
The one navigation host of the app (issue #706, screen fix 1, third part).
New: `AppHost.kt`. Changed: `MainActivity` passes it to `AppRoot`; `AppNavigation` gains `save` and `restore`; the flow of verify-main-screen starts at the Properties root.

## Why
Section 7 of the plan, screen fix 1: `MainActivity` shows `Maintenance` or a navigation host.
`context/DESIGN.md`, Bottom navigation and independent stacks: a recreation restores the stacks and drops the invalid entries.

## Design notes
- The saved form is a list of strings: the destination, then `destination page id` for each open page. An id is a UUID, so it holds no space.
- `Open the skeleton demo` is a temporary text button. Screen fix 3 deletes it with the skeleton.
- `AppHost` draws nothing for Schedule and Settings, because no control opens them yet.
- The driver now waits for `Properties`. The row `demo` proves that the skeleton page is open before Back. The flow then opens it again and runs its old rows.
- DESIGN.md keeps the state of each tab and of a covered page, so `AppHost` uses `rememberSaveableStateHolder`. A form that the user closed opens empty the next time.
- The skeleton keeps its state in `remember`, so it opens empty after Back. This card does not change it.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`.
4. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step of the flow. It does not drop a row or weaken a check.

## Order
- This card, T2-CAP2-UI-BAR, T2-CAP2-UI-PROPERTIES and the later T2-CAP2-UI-PROPERTY-CREATE change `AppHost.kt` and the skill. depends_on puts them in that order.

## Size estimate
A prototype on the prototypes of T2-CAP2-UI-ROOT and T2-CAP2-UI-NAV changes 104 lines: `AppHost.kt` 50, `AppNavigation.kt` 18, `MainActivity.kt` 5, `AppNavigationTest.kt` 18, the flow 5 and `SKILL.md` 8.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `AppNavigationTest` and `AppRootTest` passes.

## Attempt evidence
Run of 2026-12-23 by the orch lane (session 03bae268, goal g-20261223052435-2b2394), on base 079ba36d. Each step is one run of the `dod_command`. Every step except RED 1 adds `--rerun`, so no test result comes from the build cache.

| Step | Result |
| --- | --- |
| RED 1 (A6) at 57345f9e: the new tests without `save` and `restore` | DoD exit 1 in 52 s, the test compile fails: `Unresolved reference` for `save` and `restore` |
| RED 2 (A6) at c3c6f54a: `save` is complete, `restore` returns a new `AppNavigation` | DoD exit 1 in 85 s, 9 tests, 2 failed on their assertions: A1 expected `SCHEDULE` and got `PROPERTIES`, A2 expected the page `0190-b` and got the Properties root |
| GREEN, the code of 0941fa62 | DoD exit 0 in 33 s, 9 tests, 0 failed, 0 skipped |

| Item | Proof | Result |
| --- | --- | --- |
| A1 | AppNavigationTest `save and restore keep the selected destination, both open stacks and the id of a route` | pass |
| A2 | AppNavigationTest `an unknown page drops with every page above it, and the other stack stays whole` | pass |
| A3 | `AppHost.kt`: `rememberSaveable` with `navigationSaver`, `BackHandler(enabled = navigation.canPop)`, the title with `heading()`. Device runs below | ready for the reviewer |
| A4 | `AppHost.kt`: `SaveableStateProvider` with the last key of `pageKeys`, and `go`, the one place that sets `navigation` | ready for the reviewer |
| A5 | The driver run below | exit 0, every row Met |
| A6 | The rows RED 1 and RED 2 | exit 1 each time |
| Selftest | `scripts/selftest.ps1 -Only 1,7` on 0941fa62, as CLAUDE.md asks for a change of this skill and flow script | exit 0, `[SELFTEST-ONLY-PASS] gates=1,7` |
| Size | 95 added and 10 deleted lines outside this card file, of 120 | pass |

Driver run of section Device check on the APK of 0941fa62: serial emulator-5580, API 35, APK sha256 `2fe6aa731ea8d7f5e1b15dd600c2681a3b026b8e1d4403428068b456d13ebc81`, exit 0. The captures are in `D:/k/ui-host/0941fa62/card-1`.

| Row | Observed | Capture | Result |
| --- | --- | --- | --- |
| root | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | root.png sha256 `811df5a461902611d36c8e4770800b0f14b1382b33070a4e5edd5732900c45ff` | Met |
| demo | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True | demo.png sha256 `edc8259b72633229f17258a85230fded7116f96c9b8a6ceb195647664f78e7b0` | Met |
| back | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `811df5a461902611d36c8e4770800b0f14b1382b33070a4e5edd5732900c45ff` | Met |
| base | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `edc8259b72633229f17258a85230fded7116f96c9b8a6ceb195647664f78e7b0` | Met |
| visible | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `42748d0659fcab48241103f3d6026cc60e9b1a9bd8fe6ec8a13448c431b24357` | Met |
| step-1 | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `6941f11da586a16b78edf17da6ef9ee8272cb551e1244d1fd92a93fb5537a96e` | Met |
| negative | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `6389a51f0b510e92c213ec79d1d00e9faba3e8b7aac63c7df421e1a3119261ca` | Met |
| step-2 | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `8d6c4e99c22070490034c5c8a9df0ab81cd21f34eb7cdb2326db41e12a05b99a` | Met |
| step-3 | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `198a4edf7096a398a2d4bf15ae01715c08ff97bb0755fb3c9abd11dedb84dd9c` | Met |
| video | 98 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `3452f0ad0779dca0cbc440bc5681958ad6ffdcecb2cc78cbabe178e4e49c781a` | Met |

I looked at the pictures: no bar covers a title, and every control of the flow is visible above the keyboard.

R3 on the device: a second driver run of the same APK with a flow outside the repository, exit 0, captures in `D:/k/ui-host/0941fa62/recreate-4`. The skeleton keeps its text in `remember`, so an empty Address field proves the recreation.

| Row | Step before it | Observed | Result |
| --- | --- | --- | --- |
| recreated | `abcdef` typed on the skeleton page, then the night mode changed | the page `Skeleton demo`, the typed text gone, the same process id 1975 | Met |
| restarted | Home, `am kill`, no process left, then a start | the page `Skeleton demo`, the new process id 4232 | Met |
| back | system Back | the Properties root | Met |

Three earlier runs of that flow did not end with exit 0. In run 1 the process still ran after one `am kill`. In run 2 the emulator did not settle on the busy host. In run 3 the night mode was already on from run 1, so nothing recreated the activity. Its rows `restarted` and `back` were Met. Run 4 switched the night mode off again.

Mutants on 0941fa62, each alone with `--rerun`, then the file restored and compared with the commit. The unchanged file passed the same runner first. No mutant had a compile error.

| Mutant | Failing item |
| --- | --- |
| M1 the saved form drops the id of a route | A1 |
| M2 `restore` skips an unknown page and keeps the pages above it | A2 |
| M3 `restore` drops the id of a route | A1 and A2 |
| M4 `restore` always selects Properties | A1 and A2 |

M3 and M4 are additions of this run. Guard sweep: `takeWhile` in `restore` is M2. `BackHandler(enabled = navigation.canPop)` and the removal of closed keys in `go` have no JVM test, because the module has no Compose test runner. A3 and A4 give them to the reviewer.
