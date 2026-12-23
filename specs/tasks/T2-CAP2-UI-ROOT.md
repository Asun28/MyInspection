---
id: T2-CAP2-UI-ROOT
title: MainActivity composes the app once for the process, off the main thread, and shows the host or the maintenance state with Try again
status: todo
depends_on: []
parallelizable_with: [T2-CAP2-UI-NAV, T2-CAP2-SVC-PROPERTIES, T2-CAP2-SVC-PHOTO-RUN, T2-CAP2-SVC-PHOTO-CLEANUP]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/AppRoot.kt
  - android/app/src/main/kotlin/nz/myinspection/app/MainActivity.kt
  - android/app/src/test/kotlin/nz/myinspection/app/AppRootTest.kt
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-ROOT.md
plan_ref: plans/capture-2.md
requirements:
  - R1. WHEN the composition returns Maintenance, the root shall show the maintenance state and no host.
  - R2. WHEN the composition returns Ready, the root shall show the host with the services of that composition.
  - R3. MainActivity shall compose through AppComposition.forProcess with the application context, off the main thread.
  - R4. WHEN the user taps Try again, the root shall compose again.
  - R5. The root shall draw its content inside FieldLedgerTheme and shall keep the inset padding of MainActivity.
  - R6. WHILE the maintenance state is taller than the window, it shall scroll, so that Try again stays reachable.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A change to AppComposition.kt, or a database, driver, file or path type in AppRoot.kt
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The navigation host and its pages (T2-CAP2-UI-NAV, T2-CAP2-UI-HOST). The host slot shows the skeleton."
  - "A state for an exception of the composition: it ends the app, as an exception of onCreate does today"
  - "An indicator while the app opens. The screen stays blank until the composition returns."
acceptance:
  - "A1 [R1] AppRootTest - rootStateOf maps Maintenance to the maintenance state (dod)."
  - "A2 [R2] AppRootTest - rootStateOf maps Ready to a host that holds the same AppServices (dod)."
  - "A3 [R1][R2][R4][R6] AppRoot draws only the maintenance screen for Maintenance, and only the host with the services of the state for Host. The onClick of Try again starts the next attempt. The maintenance screen scrolls (reviewer-verified against the diff)."
  - "A4 [R3][R5] MainActivity passes AppComposition.forProcess(applicationContext) to AppRoot inside FieldLedgerTheme and the inset padding. AppRoot calls it on Dispatchers.IO once per attempt (reviewer-verified against the diff)."
  - "A5 [R2][R5] Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0, every row Met (reviewer-verified against the diff)."
  - "A6 RED first - on the base of this card with the new test, two DoD runs exit 1, and Attempt evidence holds both. Without RootState the compile fails. With rootStateOf stubbed to Opening, A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.AppRootTest"
dod_exit: 0
dod_assert: AppRootTest passes - a pending recovery maps to the maintenance state, and a ready composition maps to a host with the same services. The main and debug sources of :app compile.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - Maintenance maps to Opening (A1); Ready maps to Maintenance (A2)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card.
---

# T2-CAP2-UI-ROOT

## Deliverable
`MainActivity` opens the app through `AppComposition.forProcess` and shows one of two states (issue #706, screen fix 1, first part).
New: `AppRoot.kt` with `RootState`, `rootStateOf`, `AppRoot` and the maintenance screen, and `AppRootTest`.

## Why
Issue #706: `MainActivity` shows only the walking skeleton and calls no service of `AppServices`.
`AppComposition.forProcess` has no caller in the main source set.

## Design notes
- `forProcess` keeps the first `Ready` for the life of the process, so a rotation gets the same services. It does not keep `Maintenance`, so `Try again` runs the recovery check again.
- `compose` runs the recovery tasks and builds the services, so it runs on `Dispatchers.IO`. The driver opens the database file at the first query.
- `AppRoot` takes a function and a host slot. A later card changes only the slot.
- The user text of the maintenance state: `Records are closed`; `A recovery step has not finished. Your inspection records stay closed until it does.`; `Try again`. `context/DESIGN.md` states no text for it. The text names no task id.
- `PhotoOrphanCleanupWorker` can open the same database at the first launch. The SQLite helper of androidx serializes the open of one database name in a process.
- No JVM test reaches a composable in this module, so A3 and A4 are read in the diff. The app registers no recovery task yet, so the device run cannot show the maintenance state.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Walking skeleton' -Flow scripts\ui-verify-main-screen.ps1`.
4. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step of the flow. It does not drop a row or weaken a check.

## Order
- T2-CAPTURE-UI (todo) allows `MainActivity.kt` and the skill. It cannot start: it waits on T1-SHARE-SCREEN-PRIVACY.
- No ready card of the Notice, Schedule or clear-contact sets changes a file of this card.

## Size estimate
A prototype on 82097f39 changes 114 lines: `AppRoot.kt` 63, `MainActivity.kt` 21, `AppRootTest.kt` 28 and `SKILL.md` 2.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `AppRootTest` passes.

## PR summary
### What
The app opens its services once for the process. It then shows the main screen, or a maintenance screen with `Try again`.

### Why / Intent
Issue #706 needs screens that use the real services. Before this change, no screen called `AppComposition.forProcess`.

### How / Behaviour
`AppRoot` composes the app on `Dispatchers.IO`. The screen stays blank until the result arrives. `Try again` composes again.

### System impact
The main screen now uses the Field Ledger theme. The host still shows the walking skeleton. No schema, service or dependency changes.

### Security
This change adds no permission, network access or user input. The maintenance text names no recovery task.

### Tests and review
Two unit tests cover the two results, and both failed on a stub first. The emulator flow passed on API 35. The full local selftest passed. No test or device run shows the maintenance screen.

### Risk
The app now opens its services at each first launch. An exception there ends the app, as one in `onCreate` does.

### Ownership
The plan `plans/capture-2.md` owns this screen work. Issue #706 stays open for the next screen cards.

### Docs
The Coverage list of the `verify-main-screen` skill now names `AppRoot.kt`.

## Attempt evidence
Each Gradle run below used the DoD command with `--rerun` on the test task, so no test result came from the cache.

| Item | Proof | Result |
|---|---|---|
| A1 | `a pending recovery shows the maintenance state` on 1c357010 | pass |
| A2 | `a ready composition shows the host with the services of that composition` on 1c357010 | pass |
| A3 | Diff of `AppRoot.kt`: the `when` over the three states, `onTryAgain = { attempt++ }`, `verticalScroll` | for the reviewer to read; no run shows the maintenance screen |
| A4 | Diff of `MainActivity.kt` and of `produceState` keyed on `attempt` with `withContext(Dispatchers.IO)` | for the reviewer to read |
| A5 | Driver run below on the APK of 1c357010 | exit 0, every row Met |
| A6 | RED runs below | both exit 1 |

RED 1, base 16a21de6 with the new test: exit 1 in 42 s, `Unresolved reference 'RootState'` and `Unresolved reference 'rootStateOf'`.
RED 2, eede351b with `rootStateOf` stubbed to `Opening`: exit 1, `2 tests completed, 2 failed`. A1: `expected [Maintenance] but found [Opening]`. A2: expected type `RootState$Host`, actual `RootState$Opening`.
GREEN, 1c357010: exit 0 in 38 s, tests 2, failures 0, errors 0, skipped 0.

Guard sweep (R4 mutants on 1c357010, each restored after its run):
| Mutant | Exit | Test that failed |
|---|---|---|
| Maintenance maps to `Opening` | 1 | A1 |
| Ready maps to `Maintenance` | 1 | A2 |

Device run of 2026-12-23, 02:58Z to 03:00Z: serial `emulator-5580`, headless Pixel_6, API 35. APK sha256 `6dd3c2c46ff245b57c11631e9afc9b033dd07c25e70fef9733a58caf41ea4c39`, built from 1c357010 with a clean tree. The one run, exit 0:
| Row | Observed | Capture sha256 | Verdict |
|---|---|---|---|
| base | title, Address and Start inspection shown, no Export PDF | `cc4c84b6c1429899332775c3858d45b8019b9a0b01f765ce12d912d126d96a9b` | Met |
| visible | title and Address clear of the bars | `585ad08f3bc0bed96c80a1152b851db90d705398d53cfc598c2bb3ad93f5bd0c` | Met |
| step-1 | address, Started, Item and Take photo shown, Export PDF off | `5e9c6defcb3f71d5325c01e26ee9bb6d8bd26820fc254d005e54d517ab67ea78` | Met |
| negative | `on:Export PDF` exits 1 | `5e9c6defcb3f71d5325c01e26ee9bb6d8bd26820fc254d005e54d517ab67ea78` | Met |
| step-2 | Sample wall shown, Export PDF off | `2123152b4ddb0dba38ddbdbd78c794c0d214b69f4a1fd4b45f7d05436b992c88` | Met |
| step-3 | Sample wall shown, Export PDF on | `1727d4b1066c81fe7c16dc4d253477e4895a12035937d97e27b59caae81f644b` | Met |
| video | 61.6 s, past the step-3 tap at 53.7 s | `386a6867e50bfd7706aa964440be2441dcea779ff8a0599778d9dc2507f045e2` | Met |

The pictures show the Field Ledger colours, and no bar covers the content. `job: 0 left`; no adb, emulator or qemu process and no listener on 5037, 5580 or 5581 stayed.

Full local selftest, which `CLAUDE.md` asks for because this card edits a file under `.claude/`: `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` in the card worktree on ec7542c9, clean before and after, 2026-12-23 03:11:59Z to 03:38:30Z.
Result: exit 0, `[GATE-TIME-TOTAL] 1585.7s (parallel wall)`, `selftest: PASS`. Each of the five shards prints `failed=none`.
The commits after ec7542c9 change only this card file. The device run used 1c357010, and no file that it covers changed after it.
