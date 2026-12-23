---
id: T2-CAP2-UI-PROPERTY-SAVE
title: PropertySave stores a complete form once and takes no edit during the save, and AppRoot keeps its state so that a page can keep the save over a new activity
status: todo
depends_on: [T2-CAP2-UI-PROPERTY-FORM]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertySave.kt
  - android/app/src/main/kotlin/nz/myinspection/app/AppRoot.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/PropertySaveTest.kt
  - specs/tasks/T2-CAP2-UI-PROPERTY-SAVE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'RootState' 2b22f060 -- android (2026-12-23): AppRoot.kt and AppRootTest.kt. git grep -n 'retain' 2b22f060 -- 'android/app/src/main/*.kt': no use of runtime-retain yet; Compose UI 1.11.4 brings it and installs its store."
requirements:
  - R1. WHILE no save runs and no property is stored, WHEN start gets a complete form, PropertySave shall pass that form to its store once, in the scope that its caller gives, and be SAVING until the store answers.
  - R2. WHILE a save runs, or after a stored property, start shall store nothing.
  - R3. IF the form is incomplete, THEN start shall store nothing and PropertySave shall keep its state.
  - R4. WHEN the store answers, PropertySave shall be SAVED for true and FAILED for false, count each failure, and let a failed save run again.
  - R5. WHILE a save runs, or after a stored property, edit shall return the form without the edit.
  - R6. WHEN the activity is created again after the app was composed, AppRoot shall show the host in the first frame and not compose the app again.
  - R7. WHILE the app is not composed, or is in the maintenance state, AppRoot shall behave as before.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - An Android view, activity or context type in PropertySave.kt
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The page, which is the first caller (T2-CAP2-UI-PROPERTY-CREATE)"
  - "A process that ends during a save. The insert is one local write. The form comes back with its answers, and the list shows whether the property was stored"
  - "A progress indicator: the write is local, and DESIGN.md shows one only after 300 ms"
acceptance:
  - "A1 [R1][R2] PropertySaveTest - a second start during the save and one after the stored property leave one stored form, and the state goes from SAVING to SAVED (dod)."
  - "A2 [R4] PropertySaveTest - two saves that the store answers with false each give FAILED, and the count goes to 1 and 2. The next start stores the changed form and ends SAVED (dod)."
  - "A3 [R3] PropertySaveTest - an incomplete form stores nothing and the state stays EDITING (dod)."
  - "A4 [R5] PropertySaveTest - an edit counts before a save and after a failed one, and not from the start of the save to the stored property (dod)."
  - "A5 [R6][R7] AppRoot holds its state with retain. Its effect returns at once while the state is Host, and otherwise shows Opening and composes. Try again still runs the effect again. No other statement of the first composition delays the host. AppRootTest passes unchanged (dod; reviewer-verified against the diff)."
  - "A6 [R7] Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0, every row Met, so the app still composes and shows its root. No row of this card shows R6. The device evidence that a save outlives the activity is step 5 of the device check of T2-CAP2-UI-PROPERTY-CREATE (reviewer-verified against the diff)."
  - "A7 RED first - on the base of this card with the new test, two DoD runs exit 1, and Attempt evidence holds both. Without PropertySave the compile fails. With start and edit doing nothing, A1, A2 and A4 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.property.PropertySaveTest" --tests "nz.myinspection.app.AppRootTest"
dod_exit: 0
dod_assert: PropertySaveTest passes - one store call for each accepted save, a failed save runs again, an incomplete form stores nothing, and a locked form keeps its answers. AppRootTest passes unchanged. The DoD drives no composable; A5 and A6 cover AppRoot.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - start ignores the lock (A1); a stored property is not locked (A1, A4); false gives SAVED (A2); a failure is not counted (A2); the count stays at 1 (A2); start ignores a missing answer (A3); edit ignores the lock (A4). No JVM test reaches AppRoot
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-PROPERTY-SAVE

## Deliverable
The save state of the Add property page as one object that can outlive the activity (issue #706, screen fix 1a).
New: `PropertySave` and `PropertySaveTest`. Changed: `AppRoot` keeps its state over a new activity.

## Why
Section 7 of the plan: a save keeps its result when the activity is created again, and the form takes no edit while it saves.
Codex round 1 on issue #706: a save in the composition loses its result, and the restored form then allows a second insert.
`context/DESIGN.md`, component `task-scaffold`: committing rejects duplicate actions.

## Design notes
- The page keeps this object with `retain` of the Compose runtime, and the test drives it without a page. The state is Compose state, so the page redraws when it changes.
- Compose 1.11.4 drops a retained value that no content takes in the first frame of the new activity. The drafter read this in the class `LifecycleRetainedValuesStoreOwner` of `ui-android` 1.11.4.
- On the base, `AppRoot` starts each activity with an empty `Opening` frame. So the page comes back too late, and its save would be lost. With the kept state the host is in the first frame.
- The kept state holds `AppServices`, which `AppComposition.forProcess` keeps for the process anyway. It holds no activity.
- `edit` is one guard for the three answers, so no control needs its own check.
- `store` answers false for a refused or failed write, as `PropertyForm.saveTo` does.
- `failures` lets the page react to each failure. If a save fails again within one frame, the state that the page sees does not change.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`.
4. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.

## Order
- T2-CAP2-UI-PROPERTY-CONTROLS and T2-CAP2-UI-PROPERTY-CREATE follow. This card shares no file with T2-CAP2-UI-BAR or T2-CAP2-UI-PROPERTIES.

## Size estimate
A prototype on the prototype of T2-CAP2-UI-PROPERTY-FORM changes 116 lines: `AppRoot.kt` 13, `PropertySave.kt` 36, `PropertySaveTest.kt` 67.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `PropertySaveTest` and `AppRootTest` passes.

## Attempt evidence
RED commit `00fa1831` holds only the test. The code commit is `528fe4b2`. Merge `0bf9e503` brings in the base with PR #763 and PR #764. Later commits change only this card file.
Runs 1 and 2 of RED and the GREEN run are the `dod_command`. Each run with the class present also had `--rerun`, so that no result came from the build cache.

| Item | Proof | Result |
|---|---|---|
| A1 | `a running save and a stored property let no second save start` | passed |
| A2 | `each failed save is counted and can run again with a changed form` | passed |
| A3 | `an incomplete form stores nothing and keeps the state` | passed |
| A4 | `an edit counts before a save and after a failed one, and not from the start of a save to the stored property` | passed |
| A5 | The diff of `AppRoot.kt`; `AppRootTest` is unchanged and passes 2 tests; the probe below shows R6 on a device | passed |
| A6 | The last device run below, on the APK of `0bf9e503` | exit 0, every row Met |
| A7 | The two RED runs below | exit 1 each |

GREEN with the files of `528fe4b2`, 2026-12-23T09:39Z: exit 0, 6 tests, 0 failures. `aidlc card attempt` ran the DoD again on the merged candidate.

### RED (A7)
1. At `00fa1831`, without PropertySave: exit 1. The compile gives 19 errors, all in `PropertySaveTest.kt`, the first `Unresolved reference 'PropertySave'`.
2. With `start` storing nothing and `edit` returning the old form: exit 1, 6 tests, 3 failures. A3 and `AppRootTest` pass.

| Item | Failed assertion of run 2 |
|---|---|
| A1 | line 29: expected SAVING, found EDITING |
| A2 | line 40: expected SAVING, found EDITING |
| A4 | line 61: the edit before a save does not count |

### Mutants and guard sweep (R4)
One Gradle run on `0bf9e503`, exit 1. Each mutant and a copy of the test had their own package, removed after the run. The unchanged code passed its 4 tests in the same run.

| Mutant of PropertySave.kt | Failed test |
|---|---|
| `start` ignores the lock | A1, line 33 |
| a running save does not lock | A1, line 33; A4, line 64 |
| a stored property does not lock | A1, line 33; A4, line 66 |
| a failed save locks too | A2, line 40; A4, line 62 |
| the state does not become SAVING | A1, line 29; A2, line 40; A4, line 64 |
| false gives SAVED | A2, line 42; A4, line 62 |
| a failure is not counted | A2, line 43 |
| the count stays at 1 | A2, line 43 |
| `start` ignores a missing answer | A3, line 54 |
| `edit` ignores the lock | A4, line 64 |

The guard of the `AppRoot` effect, `if (state is RootState.Host) return`, has no JVM test, and no run removed it alone. The probe below compares the whole old and new `AppRoot`: the old one composes the app again, and the new one does not.

### Recreation probe (R6)
This probe goes beyond the acceptance items. Two throwaway APKs added log lines and one 8 s `PropertySave`, held with `retain`, to `AppRoot`. They were never committed. The driver ran each on `emulator-5580`, API 35. While the save ran, `cmd uimode night yes` made Android create the activity again in the same process.

| `AppRoot` | First composition of the new activity | App composed again | The save |
|---|---|---|---|
| this card | Host | no | the same object, SAVING, then SAVED |
| base `305bc465` | Opening | yes | the same object, SAVING, then SAVED |

The base kept the save in this run, because its host came back 0.1 s after the first composition. Compose 1.11.4 drops an untaken value in a callback at the end of a frame after the activity resumes. So on the base the result depends on timing. With this card the host is in the first composition.
A first probe of the base created no new activity, because the emulator still had night mode on. The probe flow now sets night mode off at its start and its end.

### Device check (A6)
Run 8, 2026-12-23T11:32Z: serial `emulator-5580`, headless, API 35, ready text `Properties`, the unchanged flow `scripts/ui-verify-main-screen.ps1` of the merged base.
APK sha256, built and installed: `5f0b1fe6b3ebecdf13541ed775c0f68d2a29a3d7023c572c13a564d66501c0c3`.

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `5d6feec698dbb7029c09aa576a8952e7d696ba5ea096e6ff01d4be67fa415897` | Met |
| schedule | seen:Not available in this version, once:Properties, once:Settings, no:Open the skeleton demo | seen:Not available in this version=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `f928bab052bd0cf6a42c905cb9bd234788b753d0f7a01033167a464815335ae6` | Met |
| settings | seen:Not available in this version, once:Properties, once:Schedule, no:Open the skeleton demo | seen:Not available in this version=True, once:Properties=True, once:Schedule=True, no:Open the skeleton demo=True | settings.png sha256 `13393b20fa691f127710f3a9c4c68b64c10c33d7736e20e05cb3c2fa11ba9d76` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `a48b61df978814fece9f168d98cae0c9d34a3902f61ca3994d9e7553f44dd5be` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `35cd33834ae7fb3d06ba40efed2abcec8303f2447091e0732921bb33a2cb5f68` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `36eda66c30221b24f4db97b5935508a36c72cc9615a143661e4c9877821ab210` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `36eda66c30221b24f4db97b5935508a36c72cc9615a143661e4c9877821ab210` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `d441f5405415cca37d5b1128a68f8ba50671cbcedf65b0bef15315cbc87e2c9d` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `d441f5405415cca37d5b1128a68f8ba50671cbcedf65b0bef15315cbc87e2c9d` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `802babd85cbee613bc4d03f968db96e912ea041500b250d757312d9eb0dd9d82` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `150a12ed34c2e8d340c6c653053e74220fff30e2437b690c8e120cf07143c506` | Met |
| video | finished file that lasts to the step-3 tap (97.8 s) | 108.7 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `e171c683ac99e3b54c800de644d457bf6b1f831c672efbdd92c203b8fe36e1c6` | Met |

Driver exit code: 0, last line `job: 0 left`. After the run no adb, emulator or qemu process was left, and nothing listened on 5037, 5580 or 5581.
Each picture was looked at. Each shows the page that its row names, with the app drawn in full.

The earlier runs used the same APK while other work kept the CPU at 100 %. None of them counts as A6.

| Run | Start (UTC) | Exit | What happened |
|---|---|---|---|
| 1 | 09:48 | 1 | `root` Met, `schedule` and `settings` Not Met, then the flow stopped. All three pictures are black. |
| 2 | 10:06 | 1 | No row ran. The driver answered 39 dialogs that a system app does not respond. |
| 3 | 10:30 | 1 | As run 1, with black pictures. |
| 4 | 10:50 | 2 | Every screen row Met. The video row was Unverified: the recorder ended before the last tap. |
| 5 | 10:59 | 1 | The app was not installed. The emulator had no activity service. |
| 6 | 11:06 | 2 | As run 4. The last tap came at 181.4 s, and the video ended at 178.8 s. |
| 7 | 11:22 | 2 | Every screen row Met. The video lasts to the last tap (179.7 s and 171.6 s), but the recorder had ended before that tap. |

Run 8 gave the emulator and the driver of this run a higher Windows priority. The APK, the driver and the flow were the same.
The cause of the black pictures in runs 1 and 3 is not proven. The display was awake in run 4, so a display that sleeps is not a proven cause.
The captures of all runs are outside every worktree, on the machine of the owner.
