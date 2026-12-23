---
id: T2-CAP2-UI-PROPERTY-SAVE
title: PropertySave stores a complete form once and takes no edit during the save, and AppRoot keeps its state so that a page can keep the save over a new activity
status: merged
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
