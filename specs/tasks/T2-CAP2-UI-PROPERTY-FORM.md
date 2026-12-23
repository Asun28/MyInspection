---
id: T2-CAP2-UI-PROPERTY-FORM
title: PropertyForm holds the three answers of Add property, their inline errors and the save through Properties
status: todo
depends_on: [T2-CAP2-SVC-PROPERTIES]
parallelizable_with: [T2-CAP2-UI-BAR, T2-CAP2-UI-PROPERTIES]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertyForm.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/PropertyFormTest.kt
  - specs/tasks/T2-CAP2-UI-PROPERTY-FORM.md
plan_ref: plans/capture-2.md
requirements:
  - R1. PropertyForm shall be complete only with a visible character in the address, a kind and a boarding house status.
  - R2. WHILE no save was tried, PropertyForm shall show no error.
  - R3. WHILE a save was tried, PropertyForm shall show one error for each missing answer and none for a given one.
  - R4. WHEN saveTo runs on a complete form, it shall pass the three answers to Properties.create once and return true for Created.
  - R5. IF Properties refuses the write or throws, THEN saveTo shall return false.
  - R6. PropertyForm shall read back equal from its serialized form.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A preselected kind or boarding house status
  - An Android or Compose import in PropertyForm.kt
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The screen (T2-CAP2-UI-PROPERTY-CREATE, named in the plan and not registered), which is the first caller"
  - "A save that runs while the activity is created again: the screen card owns it"
  - "A warning for two properties with one address"
acceptance:
  - "A1 [R2][R3] PropertyFormTest - no error before a save attempt; after it, each missing answer shows its own error alone (dod)."
  - "A2 [R1] PropertyFormTest - a form without an address, a kind or a status is not complete (dod)."
  - "A3 [R4][R5] PropertyFormTest - two forms with different answers each pass their own answers in one call and return true; Unavailable and an exception return false (dod)."
  - "A4 [R6] PropertyFormTest - the form reads back equal after serialization (dod)."
  - "A5 Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0, every row Met. It shows only that the app still starts and runs its flow (reviewer-verified against the diff)."
  - "A6 RED first - on the base of this card with the new test, two DoD runs exit 1, and Attempt evidence holds both. Without PropertyForm the compile fails. With every form complete, no error text and saveTo returning true, A1, A2 and A3 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.property.PropertyFormTest"
dod_exit: 0
dod_assert: PropertyFormTest passes - the errors appear only after a save attempt, each for its own missing answer, a save passes the three answers once, and a refused or failed write returns false.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the errors show at once (A1); a missing kind counts as complete (A2); a refused write returns true (A3); the kind is fixed (A3); a failed write throws (A3); the form is not serializable (A4)
doc_sync: None after merge.
---

# T2-CAP2-UI-PROPERTY-FORM

## Deliverable
The state of the Add property form as plain Kotlin (issue #706, screen fix 1a, second part).
New: `PropertyForm` in `app/feature/property/` and `PropertyFormTest`.

## Why
`context/DESIGN.md`, page contract of `PROPERTY_CREATE`: address, then occupancy, then boarding house status, with inline validation.
No JVM test reaches a composable in this module, so the rules of the form stay outside the screen.

## Design notes
- The boarding house status sets the legal hours of an inspection. The form therefore asks for it and preselects nothing.
- The user text of the errors: `Enter the address of the property.`, `Choose who lives in the property.` and `Choose whether the property is a boarding house.`
- `rememberSaveable` stores a `Serializable` value, so the answers stay after a recreation.
- `saveTo` blocks. The screen calls it off the main thread.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`.
4. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step of the flow. It does not drop a row or weaken a check.
IF T2-CAP2-UI-HOST has not merged yet, THEN the ready text is `Walking skeleton`.

## Order
- Every other file belongs to a later card, so this card can run beside T2-CAP2-UI-BAR and T2-CAP2-UI-PROPERTIES.

## Size estimate
A prototype on the prototype of T2-CAP2-SVC-PROPERTIES changes 91 lines: `PropertyForm.kt` 29 and `PropertyFormTest.kt` 62.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `PropertyFormTest` passes.
