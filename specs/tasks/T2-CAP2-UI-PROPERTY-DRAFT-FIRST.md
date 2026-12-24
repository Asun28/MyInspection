---
id: T2-CAP2-UI-PROPERTY-DRAFT-FIRST
title: The property list puts each property with an active draft first and marks its card with Draft inspection
status: merged
depends_on: [T2-CAP2-UI-PROPERTY-HUB]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertiesScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertiesState.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertyHubScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/PropertiesStateTest.kt
  - specs/tasks/T2-CAP2-UI-PROPERTY-DRAFT-FIRST.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'activeDraft' 718a58fb -- android (2026-12-23): Drafts.kt and its tests; no screen calls it yet. git grep -n 'readProperties(' on the prototype of T2-CAP2-UI-PROPERTY-HUB: AppHost.kt, PropertiesState.kt and PropertiesStateTest.kt."
requirements:
  - R1. The list shall show the properties with an active draft before the others, and keep the order of core inside each group.
  - R2. The card of a property with an active draft shall show Draft inspection below the occupancy.
  - R3. IF the read of a draft fails, THEN the list shall show the failure with Try again.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A read of the drafts on the main thread
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The order by due date, and the next inspection and last finalized date of a card: they need a service"
  - "Continue inspection (screen fix 2)"
acceptance:
  - "A1 [R1] PropertiesStateTest - of three properties the second and the third have a draft; they come first, in the order of core, and the state names exactly their ids (dod)."
  - "A2 [R3] PropertiesStateTest - a draft read that throws gives Failed (dod)."
  - "A3 [R1][R2][R3] AppHost passes activeDraft of AppServices.drafts to the read, inside Dispatchers.IO. A card shows Draft inspection directly below the occupancy, and only when the state names its id. A failed draft read gives the state Failed, which PropertyRead shows with Try again, and Try again runs the whole read again (reviewer-verified against the diff)."
  - "A4 Attempt evidence holds part 1 and part 2 of section Device check on the candidate APK: exit 0, every row Met. No screen starts a draft yet, so the runs show only that the list without a draft did not change (reviewer-verified against the diff)."
  - "A5 RED first - on the base of this card with the changed test, two DoD runs exit 1, and Attempt evidence holds both. Without the parameter for the drafts the compile fails. With the parameter ignored, A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.property.PropertiesStateTest"
dod_exit: 0
dod_assert: PropertiesStateTest passes - the properties with a draft come first in the order of core and are named, a failed draft read is a failure, and the tests of the list and of one property pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the drafts come last (A1); the drafts are in the reverse order (A1); the state names no draft (A1); a failed draft read counts as no draft (A2)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-PROPERTY-DRAFT-FIRST

## Deliverable
The property list starts with the inspections in progress (issue #706, last part of screen fix 1a).
Changed: `readProperties` takes the draft read, and the card of the list gets one line of text.

## Why
`context/DESIGN.md`, page contract of `PROPERTIES_ROOT`: an active draft comes first, before the due date and the address.

## Design notes
- `Drafts.activeDraft` answers for one property. A list of one owner is short, so one read for each property is enough.
- The order needs a visible reason. DESIGN.md allows a status fact on the card and gives no words; `Draft inspection` is the proposal.
- The prototype uses the merged code of T2-CAP2-SVC-PROPERTIES and T2-CAP2-UI-HOST and the prototypes of the registered cards after it. IF a merged card names a type or a member differently, THEN this card takes the merged name.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command with `-Ready 'Add property'` and another new output directory. This is part 2.
5. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
The first device proof of the order is screen fix 2, which starts a draft.

## Order
- This card completes screen fix 1a. The cards of screen fix 2 depend on fix 1a, so this card merges before them.

## Size estimate
A prototype on the prototype of T2-CAP2-UI-PROPERTY-HUB changes 43 lines: `PropertiesScreen.kt` 11, `PropertiesState.kt` 13, `PropertyHubScreen.kt` 2, `AppHost.kt` 2, `PropertiesStateTest.kt` 15.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `PropertiesStateTest` passes.
