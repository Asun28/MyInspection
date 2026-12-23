---
id: T2-CAP2-UI-PROPERTY-CREATE
title: Add property opens one form that stores a property once, survives a recreated activity and asks before it discards answers
status: todo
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

## Attempt evidence
The RED commit `a9204a18` holds only tests. The code commit is `6fc42e03`. The commit `138a92c8` adds one assertion to A8 and changes no app source. Later commits change only this card file.
The size is 115 changed lines by `git diff --numstat`, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `the root pages of Properties, Schedule and Settings show the bar, and Add property and the skeleton page do not` | passed |
| A2 to A5 | The diff of `PropertyCreateScreen.kt` and `AppHost.kt`; the device rows below | for the reviewer |
| A6 | Device check, part 2 | exit 0, every row Met |
| A7 | Device check, part 1 | exit 0, every row Met |
| A8 | `the first missing answer follows the order of the form` | passed |
| A9 | Device check, step 5 | exit 0, every row Met |
| A10 | The two RED runs below | exit 1 each |

GREEN with the files of `6fc42e03`, 2026-12-23T13:21Z, the `dod_command` plus `--rerun`: exit 0, 23 tests, 0 failures. `aidlc card attempt` ran the DoD again on the committed candidate.
Selftest gates 1 and 7 (`scripts/selftest.ps1 -Only 1,7`) on `138a92c8`: exit 0.

The code differs from the prototype in one place. The dialog shows only while `save.isLocked` is false, so a tap on Save property just before the dialog opens cannot let Discard answers close a running save (R6). No test or device row reaches this guard.

### RED (A10)
1. At `a9204a18`, 2026-12-23T13:15Z: exit 1. The compile gives `Unresolved reference 'firstMissing'` and `Unresolved reference 'PROPERTY_CREATE'`.
2. With `PROPERTY_CREATE` showing the bar, `firstMissing` always null and a placeholder branch in `AppHost`, 2026-12-23T13:19Z: exit 1, 23 tests, 2 failures, both on assertions.
   A1 expected `[PROPERTIES_ROOT, SCHEDULE_ROOT, SETTINGS_ROOT]` and found `PROPERTY_CREATE` as a fourth page. A8 expected `[0, 1, 2, null]` and found `[null, null, null, null]`.

### Mutants and guard sweep (R4)
The mutants of `PropertyForm.kt` ran in one Gradle run on `138a92c8`; the unchanged copy passed its 5 tests in that run. The mutant of `AppNavigation.kt` ran alone in a scratch clone of `6fc42e03`.

| Mutant | Failed item |
|---|---|
| PROPERTY_CREATE shows the bar | A1 |
| the kind comes before the address | A8 |
| an address needs only a character that is not blank | A8 |
| the letters are read as UTF-16 units | A8 |
| the boarding house status comes before the kind | A8 |
| a complete form names -1 | A8 |
| the address error asks only for a blank address | A8 |
| a form with an invisible address is complete | A8 |

The guards of the page have no JVM test. These are the state checks of the two effects, the dialog condition and the call of `start` only on a complete form.

### Device check (A6, A7, A9)
Serial `emulator-5580`, headless, API 35. Each part ran once. The candidate APK has the sha256 `2df28b41a77bb1f0651f788199b29dafd5e129e26f8f1e85e0934a72d2f819ea`.
It was built from `6fc42e03`. The app sources of the candidate are the same.
The scratch APK with the slow store has the sha256 `de7243fbcc9b925a24327f1d0afbb250849e34e2531a58215c5f453c8cd21c6e`. It was built in a scratch clone and its change was not committed.

Part 2, 2026-12-23T13:24Z, driver exit code 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property\|Cancel, above:Address\|Occupancy, above:Occupancy\|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property\|Cancel=True, above:Address\|Occupancy=True, above:Occupancy\|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `e7b6dc4a9b1195ba091de7e2de0f0822d819383f91c6b08f0d50e8c593d1faef` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `e7a2041bbbc3be18facf70de24237c9320f55a5c0dac0ae15caf2204f47a9a25` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `ec7406fb1262ac64305ba6d0a172466e91c904c662a18bc7719e3d2cc8d5818d` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `b732ba9200862a8c93e4f2c89a8ee0d54072d800554b6a46d02e85d62687ff22` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `efddf8faa753deb8a6312fa7793ff2c19ac8b30b07f8ba02b27734b9062fe6b6` | Met |
| large | seen:1 Rimu Road 349451277, seen:Cancel, seen:Save property | seen:1 Rimu Road 349451277=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `70c81b0fe049263bc84b7a418e2ee77e3cc7511d7715b100b84f9fc6249f0586` | Met |
| saved | once:1 Rimu Road 349451277, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349451277=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `1fc53029924e57808985bae93e29943ef557107653d97ddbab13db16b28475bc` | Met |
| video | finished file that lasts to the saved tap (105.1 s) | 112.7 s, recorder at saved alive, at the end gone, error:  | video.mp4 sha256 `9ec89112e884220d403fee8c4723e5c9a8e87129ecacb01eb630baa23e281d65` | Met |

Part 1, 2026-12-23T13:29Z, driver exit code 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `221140054b22d3ffe993ff484322f89e0dc066e959431ae30072b0eba07e3d24` | Met |
| schedule | seen:Not available in this version, once:Properties, once:Settings, no:Open the skeleton demo | seen:Not available in this version=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `07bd720acb327c11fc32173f91ad8a4d42fe8fe8b4e830ea84af44357ebcf0bb` | Met |
| settings | seen:Not available in this version, once:Properties, once:Schedule, no:Open the skeleton demo | seen:Not available in this version=True, once:Properties=True, once:Schedule=True, no:Open the skeleton demo=True | settings.png sha256 `58e3310411fa3f503e289eb77fa3d2dbfd2139e9bba8263d576056bafc697fd5` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `fd0ca1034e546a0526bd3d4f8f38067c0e818ba4a73de97fe50130ab7a28c824` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `221140054b22d3ffe993ff484322f89e0dc066e959431ae30072b0eba07e3d24` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `8077f071b7dcabbd571877dc49812b0fa2e83adee95f70cc387c52a42776ce55` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `8077f071b7dcabbd571877dc49812b0fa2e83adee95f70cc387c52a42776ce55` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `942f67a5bade6d4c8f72f7f975c00dac3fbb83d8d9e1d772684b01bc9693b20a` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `86ef9fe284cd9124d2c26b10afb30c28a4cbee37084eaf931665b37bd94280ed` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `ff92d0b9ab6ae54c951fe586ec2e6318634ba0727d2c246b9d2f0d89829622f3` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `9688b95232eed9fd29f991df8a20472f6709c71bcdb91700d93b5a0e144748a6` | Met |
| video | finished file that lasts to the step-3 tap (99.7 s) | 109.2 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `6302f3e9a3dc68d44b2343a4a1ff13adc06fb70c6099b47ccfce221b3347f987` | Met |

Step 5, the slow store, 2026-12-23T13:34Z, driver exit code 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| saving | seen:1 Rimu Road 349450683, seen:Save property | seen:1 Rimu Road 349450683=True, seen:Save property=True | saving.png sha256 `a606c3d1d0797cf336f748ffe7d7ebc9bb7410e09fb7747aa72be1c30a936d1d` | Met |
| locked | seen:1 Rimu Road 349450683, no:1 Rimu Road 349450683X, seen:Save property, no:Discard your answers? | seen:1 Rimu Road 349450683=True, no:1 Rimu Road 349450683X=True, seen:Save property=True, no:Discard your answers?=True | locked.png sha256 `69305e782d95ce86bac8d199cd7445a5c672f39f3d4040ae2caf84f4d02aac83` | Met |
| kept | once:1 Rimu Road 349450683, seen:Add property, no:Save property | once:1 Rimu Road 349450683=True, seen:Add property=True, no:Save property=True | kept.png sha256 `c5122257c62ec9f96d1b1a9b8a8d8efac8dfe37c3f6ba1e45032688e81e89aa8` | Met |
| video | finished file that lasts to the kept tap (108.7 s) | 123.2 s, recorder at kept alive, at the end gone, error:  | video.mp4 sha256 `fbfee9abda6d9d29763f16808b15128a3b4130704cfd3e1b545bd28534334b92` | Met |

Each picture was looked at. Each shows the page that its row names. No black screen appeared.
The emulator and the driver of each run had the Windows priority AboveNormal, as docs/LESSONS.md describes.
Not shown on a device: a failed save, TalkBack and the place of the focus after the dialog closes.
