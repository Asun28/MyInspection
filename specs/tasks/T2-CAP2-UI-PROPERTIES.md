---
id: T2-CAP2-UI-PROPERTIES
title: The Properties root lists the active properties, and shows an empty state and a failed read as different states
status: todo
depends_on: [T2-CAP2-UI-BAR, T2-CAP2-SVC-PROPERTIES]
parallelizable_with: [T2-CAP2-UI-PROPERTY-FORM]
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
