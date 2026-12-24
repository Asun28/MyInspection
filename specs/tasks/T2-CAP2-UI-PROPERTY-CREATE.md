---
id: T2-CAP2-UI-PROPERTY-CREATE
title: Add property opens one form that stores a property once, survives a recreated activity and asks before it discards answers
status: merged
depends_on: [T2-CAP2-UI-PROPERTIES, T2-CAP2-UI-PROPERTY-CONTROLS]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertyCreateScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/property/PropertyForm.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/property/PropertyFormTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/navigation/FieldLedgerNavigationBarTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-PROPERTY-CREATE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'ui-verify-main-screen' 718a58fb -- scripts .claude CLAUDE.md (2026-12-23): the flow, its skill and the selftest exemption in CLAUDE.md. git grep -n 'No properties yet' on the prototype of T2-CAP2-UI-PROPERTIES: the list, and the row root of the flow, which this card changes. git grep -n 'AppPage[.]' on that prototype: AppHost.kt has the one when over all pages."
requirements:
  - R1. WHEN the user taps Add property on the Properties root, AppHost shall open the page Add property without the navigation bar.
  - R2. The page shall show Cancel, then the address, the occupancy and the boarding house status in one scrolling form, and Save property below the form at every scroll position.
  - R3. WHEN the user taps Save property with a missing answer, the page shall show the error of each missing answer, move the focus to the first one and store nothing.
  - R4. WHEN the user taps Save property on a complete form, the page shall store it once off the main thread and then show the Properties root with the new property.
  - R5. WHEN the activity is created again, the page shall keep the answers, an open dialog, a running save and the result of that save.
  - R6. WHILE a save runs, the page shall take no edit, and Cancel and Back shall not close it.
  - R7. IF the save fails, THEN the page shall keep the answers, show the failure text above Save property and move the focus to that text.
  - R8. WHILE no save runs and no property is stored, WHEN the user taps Cancel or goes Back with an answer in the form, the page shall ask Discard your answers? and close only on Discard answers.
  - R9. WHEN the user taps Cancel or goes Back on an empty form, the page shall close at once and store nothing.
  - R10. PropertyForm shall name its first missing answer in the order address, kind, boarding house status, and count an address without a letter or a digit as missing.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A change to PropertySave.kt, PropertyExit.kt or the shared controls
  - A database, driver, file or path type in feature/property
  - A flow step that clears the data of the app or of the emulator
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The task bar with Cancel beside the title, page transitions, the focus on the title after a push and the focus on Add property after a pop: the one later card for all pages that T2-CAP2-UI-HOST names"
  - "A list of errors above the form (validation-summary): the page contract keeps validation inline"
  - "A process that ends during a save (T2-CAP2-UI-PROPERTY-SAVE names it)"
  - "The restore action of the first run"
acceptance:
  - "A1 [R1] FieldLedgerNavigationBarTest - PROPERTY_CREATE is a page without the navigation bar. A6 shows the drawn page (dod)."
  - "A2 [R2][R3] The form shows its fields in the order of R2, and only the form scrolls. Save property sets areErrorsShown, then requests the focus of the field that firstMissing names, and calls start only when it names none (reviewer-verified against the diff)."
  - "A3 [R4][R5][R6] The page keeps PropertySave with retain, gives it a scope that is not the scope of the composition, and a store that captures no activity. The form and the open dialog are rememberSaveable. The store runs saveTo on Dispatchers.IO. Each of the three answers changes only through PropertySave.edit. The state SAVED closes the page (reviewer-verified against the diff)."
  - "A4 [R7] FAILED draws Couldn’t save the property. Try again or keep editing. between the form and Save property. An effect with the key failures requests the focus of that text, so each failure moves the focus, also a second one within one frame (reviewer-verified against the diff)."
  - "A5 [R6][R8][R9] Cancel and BackHandler call one function that follows exitOf. Only Discard answers in the dialog closes a page with answers. Cancel and Back of the dialog close it and request the focus of Cancel on the page, also when the activity was created again under the dialog (reviewer-verified against the diff)."
  - "A6 [R1][R2][R3][R4][R5][R8] Attempt evidence holds part 2 of section Device check on the candidate APK: exit 0, with the rows form, invalid, ask, again, dialog, large and saved Met. The row form has no Schedule, so the bar is not drawn. The change of the font scale creates the activity again under the open dialog. The row dialog then shows the dialog, and the row large shows the typed address (reviewer-verified against the diff)."
  - "A7 Attempt evidence holds part 1 of section Device check: exit 0, every row Met, so the skeleton stays reachable (reviewer-verified against the diff)."
  - "A8 [R10] PropertyFormTest - four forms name the address, the kind, the boarding house status and nothing. The address of the first form holds only a zero-width character, a space and a hyphen. The address of the second holds only a letter outside the Basic Multilingual Plane, and it counts as given (dod)."
  - "A9 [R5][R6] Attempt evidence holds step 5 of section Device check, the scratch APK with a slow store: exit 0, with the rows saving, locked and kept Met (reviewer-verified against the diff)."
  - "A10 RED first - on the base of this card with the changed tests, two DoD runs exit 1, and Attempt evidence holds both. Without PROPERTY_CREATE and firstMissing the compile fails. With PROPERTY_CREATE showing the bar and firstMissing always null, A1 and A8 fail on their assertions. The second run also needs a placeholder branch for the page in the when of AppHost."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.property.*" --tests "nz.myinspection.app.navigation.*"
dod_exit: 0
dod_assert: FieldLedgerNavigationBarTest passes with the page Add property, which shows no bar. PropertyFormTest passes with the first missing answer. The other property and navigation tests pass unchanged. The DoD drives no page; A2 to A7 and A9 cover that.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - PROPERTY_CREATE shows the bar (A1); the kind comes before the address (A8); an address needs only a character that is not blank (A8); the letters are read as UTF-16 units (A8). The rules of the page have their mutants in T2-CAP2-UI-PROPERTY-SAVE and T2-CAP2-UI-PROPERTY-CONTROLS. No JVM test reaches the wiring; section Wiring names the row that each wrong wire turns Not Met
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-PROPERTY-CREATE

## Deliverable
The page `PROPERTY_CREATE`: a user can add a property on a phone (issue #706, screen fix 1a).
New: `PropertyCreateScreen.kt`. Changed: `AppHost` gets one button and one page, `AppPage` one entry, and the flow of verify-main-screen a second part.

## Why
`context/DESIGN.md`, page contract of `PROPERTY_CREATE`: address, occupancy, boarding house status, `Save property` at the bottom, inline validation, and Cancel without a partial property.
Section 7 of the plan names the kept save result, the locked form and the discard question.

## Design notes
- `retain` keeps `PropertySave` while the page is open, also when the activity is created again. It needs the page in the first frame of the new activity; T2-CAP2-UI-PROPERTY-SAVE makes that true. The next `Add property` starts empty.
- `Properties.create` refuses only white space, so it would store an address of zero-width characters. The form asks for one letter or digit, in any script.
- IF the merged `PropertyForm` already refuses such an address, THEN `firstMissing` uses that rule, so the form has one rule for a missing address.
- The answers and the open dialog use `rememberSaveable`, so they also survive a restart of the process.
- After the dialog closes, the focus request on Cancel works with a keyboard or a switch device. In touch mode Android gives a button no input focus.
- DESIGN.md gives no text for the choices or the dialog. The form uses the words of the list and of the page contract: `Occupancy` with `Rental` and `Owner-occupied`, `Boarding house status` with `Boarding house` and `Not a boarding house`. Each option is clear when a screen reader reads it alone.
- The dialog reads `Discard your answers?`, `This property is not saved. Its answers on this page will be lost.`, `Cancel` and `Discard answers`.
- The prototype uses the merged code of T2-CAP2-SVC-PROPERTIES and T2-CAP2-UI-HOST and the prototypes of the registered cards after it. IF a merged card names a type or a member differently, THEN this card takes the merged name.

## Wiring
Each wrong wire below turns a row of part 2 Not Met or stops the flow. The drafter ran none of them.
- Save property on an empty form shows no error or closes the page: `invalid`.
- Cancel closes a page with answers at once: `ask`.
- Discard answers keeps the answers or the errors: `again`.
- The dialog is not saveable state: `dialog`. The answers are not saveable state: `large`.
- The save is lost with the old activity: `kept` of step 5, because the form then stays open.
- The page takes a typed character during the save, or Back or Cancel closes it: `locked` of step 5. The two choices pass through the same `edit`, which A3 reads in the diff.
- The Cancel of the dialog discards: `large`, which looks for the address.
- The page stays open after the save: `saved`. That row also sees one card with the address. `PropertySaveTest` proves that a second tap stores nothing.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command with `-Ready 'Add property'` and another new output directory. This is part 2.
5. Prove the kept save with a scratch APK. In a copy of the candidate, add `kotlinx.coroutines.delay(60_000)` before `it.saveTo` in `AppHost.kt`, build, and do not commit it.
   Run the driver on that APK with `-Ready 'Add property'` and this flow, saved outside every worktree:
   ```powershell
   $road = "1 Rimu Road $([int]::MaxValue - [int][DateTimeOffset]::UtcNow.ToUnixTimeSeconds())"
   Tap 'Add property'; Tap 'Address'; Enter $road; Tap 'Rental'; Tap 'Not a boarding house'; Tap 'Save property'
   try {
     Dev shell settings put system font_scale 2.0; Start-Sleep 4; Row 'saving' "seen:$road", 'seen:Save property'
     Dev shell input keyevent 4; Start-Sleep 1; Dev shell input keyevent 4; Start-Sleep 1 # the first Back may only close the keyboard
     Tap 'Cancel'; Tap 'Address'; Dev shell input text X; Start-Sleep 1
     Row 'locked' "seen:$road", "no:${road}X", 'seen:Save property', 'no:Discard your answers?'; Start-Sleep 40
   } finally { Dev shell settings put system font_scale 1.0; Start-Sleep 4 }
   Mark 'kept'; Tap 'Schedule'; Tap 'Properties'; Row 'kept' "once:$road", 'seen:Add property', 'no:Save property'
   ```
6. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

A part is chosen by `-Ready`, because one recording ends after 180 s and part 1 takes about half of it.
Part 2 gives the property a number that falls with the time. So the list shows the property of this run above those of earlier runs, and no run needs to clear data.
The row `root` of part 1 no longer looks for `No properties yet`, because the emulator keeps the property of part 2. T2-CAP2-UI-PROPERTIES holds the evidence of the empty state.
The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
Not shown on a device: a failed save and TalkBack. A4 reads the failed save in the diff, and T3-FIELD-UX-ACCEPTANCE owns TalkBack.
IF the driver is killed in a row with the large font, THEN the emulator keeps that font. The lane sets `settings put system font_scale 1.0` before it releases the emulator.

## Order
- T2-CAP2-UI-PROPERTY-HUB follows and changes `AppHost.kt`, the flow and the skill too.
- Fix 1a stays open until T2-CAP2-UI-PROPERTY-HUB and T2-CAP2-UI-PROPERTY-DRAFT-FIRST have merged.

## Size estimate
A prototype on the prototypes of T2-CAP2-UI-PROPERTIES and T2-CAP2-UI-PROPERTY-CONTROLS changes 112 lines: `SKILL.md` 7, `PropertyCreateScreen.kt` 72, `PropertyForm.kt` 6, `AppHost.kt` 4, `AppNavigation.kt` 1, `PropertyFormTest.kt` 6, `FieldLedgerNavigationBarTest.kt` 3, `ui-verify-main-screen.ps1` 13.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the property and navigation packages passes.
