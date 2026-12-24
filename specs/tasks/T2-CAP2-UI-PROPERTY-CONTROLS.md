---
id: T2-CAP2-UI-PROPERTY-CONTROLS
title: The controls of the Add property page - the discard dialog, the labelled radio group and the rule for Cancel and Back
status: merged
depends_on: [T2-CAP2-UI-PROPERTY-SAVE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerAlertDialog.kt
  - android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerControls.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertyExit.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/PropertyExitTest.kt
  - specs/tasks/T2-CAP2-UI-PROPERTY-CONTROLS.md
plan_ref: plans/capture-2.md
requirements:
  - R1. WHILE no save runs, no property is stored and the form holds no answer, the exit rule shall be CLOSE.
  - R2. WHILE no save runs, no property is stored and the form holds an answer, the exit rule shall be ASK.
  - R3. WHILE a save runs, or after a stored property, the exit rule shall be STAY.
  - R4. FieldLedgerAlertDialog shall show a title, a consequence, Cancel and one destructive action, and ask for the first focus on Cancel.
  - R5. WHEN the user goes Back on the dialog, it shall cancel; a tap outside it shall do nothing.
  - R6. FieldLedgerRadioGroup shall show its label and its error as one focus stop above one row for each option, and its rows as one selectable group.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A property type or a user text of the property page in ui/theme
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The page that uses the three (T2-CAP2-UI-PROPERTY-CREATE)"
  - "The type-to-confirm dialog of the contact retention page, which keeps its own field"
  - "The CONFIRMING and ERROR states of the dialog: discarding a form writes nothing"
acceptance:
  - "A1 [R1][R2] PropertyExitTest - an empty form gives CLOSE, also after a refused save, and each single answer gives ASK (dod)."
  - "A2 [R3] PropertyExitTest - a running save gives STAY. After it stored the property the same form still gives STAY, and after it failed the form gives ASK (dod)."
  - "A3 [R4][R5] FieldLedgerAlertDialog has the pane title of its title, a heading title and a consequence that scrolls. The content of the Cancel button slot requests the focus of Cancel, so the request runs in the window of the dialog and after the button exists. Both actions are at least 56dp high, and the destructive one has the error colours. dismissOnClickOutside is false, and onDismissRequest is the cancel action (reviewer-verified against the diff)."
  - "A4 [R6] The label and the error of FieldLedgerRadioGroup merge into one focusable node with the given FocusRequester. Each option is one FieldLedgerRadioRow inside selectableGroup, and only the option equal to the selected value is selected (reviewer-verified against the diff)."
  - "A5 Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0, every row Met. It shows only that the app still starts and runs its flow (reviewer-verified against the diff)."
  - "A6 RED first - on the base of this card with the new test, two DoD runs exit 1, and Attempt evidence holds both. Without PropertyExit the compile fails. With exitOf always CLOSE, A1 and A2 fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.property.PropertyExitTest"
dod_exit: 0
dod_assert: PropertyExitTest passes - an empty form closes, each single answer asks, a running save and a stored property stay, and a failed save asks. The module compiles with the two shared controls.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - every form closes at once (A1); a refused save counts as an answer (A1); only the address counts as an answer (A1); a running save asks (A2); a stored property asks (A2)
doc_sync: None after merge.
---

# T2-CAP2-UI-PROPERTY-CONTROLS

## Deliverable
The parts of the Add property page that a test or a later page uses on their own (issue #706, screen fix 1a).
New: `FieldLedgerAlertDialog`, `PropertyExit` and `PropertyExitTest`. Changed: `FieldLedgerControls.kt` gains `FieldLedgerRadioGroup`.

## Why
Section 7 of the plan: Cancel and Back ask before they discard answers (DISCARD_CHANGES).
`context/DESIGN.md`, Toolbar commands, rule 2, and the rows `alert-dialog`, `button-destructive` and `radio-group` of the component tables.
The page with these parts exceeds 120 lines, so the plan splits it by control.

## Design notes
- `exitOf` compares the form with an empty one, so a new answer of the form counts without a change of the rule.
- `requestFocus` on a button works with a keyboard or a switch device. In touch mode Android gives a button no input focus, and TalkBack starts on the pane title.
- The label of a radio group is focusable also in touch mode. So a refused save can move TalkBack to the first missing answer, and the page scrolls to it.
- `Discard draft` of screen fix 5 can use the same dialog. It then adds a parameter for the cancel label `Keep draft`.
- The prototype uses the merged code of T2-CAP2-SVC-PROPERTIES and T2-CAP2-UI-HOST and the prototypes of the registered cards after it. IF a merged card names a type or a member differently, THEN this card takes the merged name.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`.
4. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.

## Order
- T2-CAP2-UI-PROPERTY-CREATE follows.
- T2-NOTICE-RECORDED-RESULT also adds a control to `FieldLedgerControls.kt`. The two cards run in either order, one after the other. The later one keeps both controls.

## Size estimate
A prototype on the prototype of T2-CAP2-UI-PROPERTY-SAVE changes 115 lines: `PropertyExit.kt` 11, `FieldLedgerAlertDialog.kt` 43, `FieldLedgerControls.kt` 27, `PropertyExitTest.kt` 34.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `PropertyExitTest` passes.
