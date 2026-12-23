---
id: T2-CAP2-UI-PROPERTY-CONTROLS
title: The controls of the Add property page - the discard dialog, the labelled radio group and the rule for Cancel and Back
status: todo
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

## Attempt evidence
RED commit `35af8ad7` holds only the test. The code commit is `ed0bf49b`. Merge `0c78a9ba` brings in the base with PR #772. Later commits change only this card file.
Each run with the class present had the `dod_command` plus `--rerun`, so that no result came from the build cache.

| Item | Proof | Result |
|---|---|---|
| A1 | `an empty form closes, and each single answer asks first, also after a refused save` | passed |
| A2 | `a running save and a stored property stay, and a failed save asks again` | passed |
| A3 | The diff of `FieldLedgerAlertDialog.kt`; the probe below | passed |
| A4 | The diff of `FieldLedgerControls.kt`; the probe below | passed |
| A5 | The device check below, on the APK of `0c78a9ba` | exit 0, every row Met |
| A6 | The two RED runs below | exit 1 each |

GREEN with the files of `ed0bf49b`, 2026-12-23T12:00Z: exit 0, 2 tests, 0 failures. `aidlc card attempt` ran the DoD again on the merged candidate.

### RED (A6)
1. At `35af8ad7`, without PropertyExit: exit 1. The compile gives 18 errors, all in `PropertyExitTest.kt`, among them `Unresolved reference 'PropertyExit'` and `Unresolved reference 'exitOf'`.
2. With `exitOf` always CLOSE: exit 1, 2 tests, 2 failures. A1 fails on line 20: expected ASK, found CLOSE. A2 fails on line 30: expected STAY, found CLOSE.

### Mutants and guard sweep (R4)
One Gradle run on `ed0bf49b`. Each mutant and a copy of the test had their own package, removed after the run. The unchanged code passed its 2 tests in the same run.

| Mutant of PropertyExit.kt | Failed test |
|---|---|
| every form closes at once | A1, A2 |
| a refused save counts as an answer | A1 |
| a refused save hides the answers | A1 |
| only the address counts | A1 |
| the kind does not count | A1 |
| the boarding house answer does not count | A1 |
| an empty form asks | A1 |
| a running save asks | A2 |
| a stored property asks | A2 |
| a failed save stays | A2 |

The guard `if (error != null)` of `FieldLedgerRadioGroup` has no JVM test. The probe shows the error with a missing answer and no error after an answer.

### Device check (A5)
Run at 2026-12-23T12:12Z, the only run of the candidate: serial `emulator-5580`, headless, API 35, ready text `Properties`, the unchanged flow `scripts/ui-verify-main-screen.ps1`.
This is the first run of the flow on a tree with PR #769 and PR #770 together.
APK sha256, built and installed: `050601f814d15ae90846377ac1c82397ec0c088ea0576ccd61df2ab106a71d8b`.

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:No properties yet, seen:An inspection needs a property., seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:No properties yet=True, seen:An inspection needs a property.=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `30491ca8d6dd8752eb2a371780ff2b3155e454198097a9ad6d1da34511c4ce21` | Met |
| schedule | seen:Not available in this version, once:Properties, once:Settings, no:Open the skeleton demo | seen:Not available in this version=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `a135884109c42913220276ed41750149b800ae28498d8a12e0e6dbf638a6a393` | Met |
| settings | seen:Not available in this version, once:Properties, once:Schedule, no:Open the skeleton demo | seen:Not available in this version=True, once:Properties=True, once:Schedule=True, no:Open the skeleton demo=True | settings.png sha256 `a5658b1afea99eeed8e2467fc53c85c32c78f7c2d36e87a146d17e9ca29f84d7` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `3eace07782d7ae2dc4e637f187d0516ff39ac73d6b944f3f3ed4c65d3c761051` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `9462eaafebc86064bc07ec6e1f9666d38892f40f76ce61b4c729238fb68e416e` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `3eace07782d7ae2dc4e637f187d0516ff39ac73d6b944f3f3ed4c65d3c761051` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `3eace07782d7ae2dc4e637f187d0516ff39ac73d6b944f3f3ed4c65d3c761051` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `14c468a2250651d5bfd77aa7799ac4737db43e27939bd4331359fc1411ea7480` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `14c468a2250651d5bfd77aa7799ac4737db43e27939bd4331359fc1411ea7480` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `3d4c6659c939d7c5e9cb9b2407170578e67117d57fddabf2a29eca53dcd55b83` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `8c33a937d92137b35ffea6fe7d6f01cf36203ed3eaff0efc1613a5e3656bf4d2` | Met |
| video | finished file that lasts to the step-3 tap (90.7 s) | 99.5 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `a8f038ad38b6832a6ca6738dc6c0ace3686d55a91d7fc51cb98419864d2f549a` | Met |

Driver exit code: 0, last line `job: 0 left`. After the run no adb, emulator or qemu process was left, and nothing listened on 5037, 5580 or 5581.
Each picture was looked at. Each shows the page that its row names, with the app drawn in full. The black screen of the previous card did not appear.
The emulator and the driver of the run had the Windows priority AboveNormal, as docs/LESSONS.md describes.

### Probe of the two controls (A3, A4)
This probe goes beyond the acceptance items. A throwaway APK showed the two controls on one screen and logged their accessibility nodes. Its code was never committed. The driver ran it once at 2026-12-23T12:16Z on `emulator-5580`, API 35: exit 0, every row Met.

| Step | Observed |
|---|---|
| Open the dialog with the keyboard | Cancel has the focus. The pane title is the title, and the title is a heading. |
| Press Enter on the dialog | The dialog closes, one cancel, no confirm |
| Tap outside the dialog | The dialog stays |
| Go Back on the dialog | The dialog closes, one cancel, no confirm |
| Tap the destructive action | One confirm, no cancel |
| Open it with 80 lines of consequence | Both actions stay visible. The text was not scrolled in this run. |
| Measure the actions and the option rows | 56dp each |
| Open the dialog by touch | Cancel has no input focus, as the design notes say |
| Request the focus of the group by touch | The node that merges the label and the error has the focus |
| Tap one option, then the other | Only the last one is checked, and the error is gone |

No screen reader ran, so what TalkBack says is not tested.
