---
id: T2-CAP2-UI-PHRASES
title: The open note offers the suggested phrases that fit the status in a sheet, and Undo for the last one
status: todo
depends_on: [T2-CAP2-UI-PHRASE-RULES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureState.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CaptureStateTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-PHRASES.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'suggestFor\\|phrasesFor' on origin/master at 30dc7dee with the prototype of T2-CAP2-UI-PHRASE-RULES (2026-12-25), android/app/src/main: none, so no screen reads the phrase library yet. git grep -n 'SnackbarHost' there: none."
requirements:
  - R1. WHILE a note is open and the library has phrases for the status of its item, the item shall offer the button Suggested phrases.
  - R2. WHEN the user taps that button, the page shall open a sheet with exactly the phrases that suggestFor gives, under one heading for each category, with a filter by category. The header of the sheet shall have the button Close before the title Suggested phrases. A change to a status with other phrases shall reset the filter.
  - R3. WHEN the user taps a phrase, the page shall add it to the note of that sheet and then close the sheet.
  - R4. WHILE CapturePage holds a text to go back to, the page shall show Phrase added with the action Undo.
  - R5. WHEN the sheet closes, the focus shall return to the note. After a phrase or its undo, the cursor shall stand at the end of the text.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A phrase that replaces typed text or changes a status
  - A list of phrases in :app
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The way in which a phrase joins the text, and the 6 s of Undo (T2-CAP2-UI-PHRASE-RULES)"
  - "The shortcuts of the phrase library, and its Chinese texts: V1 shows English"
  - "Phrases that fit the kind of an item: suggestFor filters by status only"
  - "An open sheet of phrases after a rotation or a failed read of the draft: it closes, and the focus does not return to the note. No typed text is lost, and one tap opens it again"
acceptance:
  - "A1 [R2] CaptureStateTest - each category of PhraseDomains has its heading in words, so a new category fails the test (dod)."
  - "A2 [R1][R2] AppHost passes suggestFor of the Ready template catalog. The sheet starts with one row that holds Close and then the heading Suggested phrases. It has that text as its pane title too and takes the focus to the heading. An item without a status asks for no phrases. The filter belongs to one list of phrases, so a status with other phrases resets it, and the chips wrap. The button, the header, the chips and the phrases have 8 dp between them. The page saves neither the open sheet nor the filter, so only a tap opens the sheet and no old filter comes back with other phrases (reviewer-verified against the diff)."
  - "A3 [R3][R5] A tap adds the phrase first and then closes the sheet. It names the note that the sheet belongs to. The sheet gives the focus to the text field. The field sets the cursor to the end when its text changes from outside, and keeps the cursor of the user over a rotation. It compares a change with its own last text, so two changes before the next frame both count (reviewer-verified against the diff)."
  - "A4 [R4] The snackbar goes when CapturePage drops the text to go back to. The page itself measures no time, so a new activity does not start the 6 s again (reviewer-verified against the diff)."
  - "A5 [R1][R2][R3][R4][R5] Attempt evidence holds part 5 of section Device check on the candidate APK, run directly after part 4 with the same APK: exit 0, with the rows phrases, wear, undone and end Met. The sheet for Fair shows Close above the first phrase, Action needed and Wear, and no Damage. The filter Wear hides the phrases of Action needed. The flow taps a phrase and at once Undo, and stops with an error when Phrase added did not show, the note did not have the focus, or the whole phrase did not stand behind the note in between. The database then holds exactly the text from before the phrase (reviewer-verified against the diff)."
  - "A6 Attempt evidence holds the parts 1, 2, 3 and 4 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test and one stub: phraseGroup gives the key. A1 fails on its assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*"
dod_exit: 0
dod_assert: CaptureStateTest passes - each category of the phrase library has a heading in words. The other tests pass unchanged. The DoD drives no composable; A2 to A6 cover the page.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a category shows its key (A1); condition-general has no word of its own (A1); hhc has no word of its own (A1)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-PHRASES

## Deliverable
The suggested phrases of a note (issue #706, screen fix 3).
Changed: `CaptureScreen.kt` with the sheet, the snackbar and the field, `CaptureState.kt` with the headings, `AppHost` and the flow, which gets a part 5.

## Why
`context/DESIGN.md`, notes: V1 input is preset phrases first and the keyboard for specific descriptions. An insertion is immediate, reversible and never sets a rating.
`context/DESIGN.md`, `PHRASE_SHEET`: insert and dismiss give the focus back to the note field.

## Design notes
- Part 4 comes near the 180 s of a recording. So the rows of the phrases are part 5. Its `-Ready` text is `Draft`, the start of `Draft inspection`, because the driver waits for a text that starts so and the flow needs its own value for each part.
- The headings are `General`, `Wear`, `Damage`, `Cleaning`, `Action needed` and `Healthy homes`. The library holds only keys, and DESIGN.md gives no words for them.
- `context/DESIGN.md` gives a `MODAL_SHEET` a header with Close as its leading action, and asks for at least 8 dp between adjacent targets. So the sheet has the same header as the sheet of statuses, and each new target has that space.
- `context/DESIGN.md` names two places for the focus after the sheet: the trigger (`phrase-sheet`) and the insertion point of the field (`PHRASE_SHEET(fieldId)`). This card takes the field, because the user goes on to type there.
- `showSnackbar` has fixed lengths of 4 s and 10 s. DESIGN.md asks for 6000 ms, so `CapturePage` ends it.
- A field that takes a plain text keeps its old cursor when a phrase comes. The user would then type in front of the phrase, so the field holds the cursor itself.
- The prototype stands on origin/master at 30dc7dee with the prototype of T2-CAP2-UI-PHRASE-RULES. IF a merged card names a type or a member differently, THEN this card takes the merged name.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command with `-Ready 'Add property'` and another new output directory. This is part 2.
5. After part 2, run it with `-Ready 'Open property'` and a third new output directory. This is part 3.
6. Directly after part 3, run it with `-Ready 'Draft inspection'` and one more new output directory. This is part 4. It opens the first draft of the list, which is the one that part 3 left.
7. Directly after part 4, run it with `-Ready 'Draft'` and one more new output directory. This is part 5. It opens the same draft, which part 4 left with the note.
8. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
A recording has no time limit since T0-UI-VERIFY-LIST-TOP, so a part may take longer than 180 s.
The counts of part 4 are exact. So each further run of part 4 needs a new run of part 3 just before it, and part 5 needs the note that part 4 leaves.
A first tap can be lost while the computer is busy. The flow waits for the result and stops with an error without it. The lane then runs the parts again from part 3 on.
`Mark` stays before the last tap or key press of a part, because the driver ends with exit code 2 without it.

## Order
- T2-CAP2-UI-PHRASE-RULES merges before and gives `insert` and `undoPhrase`.
- T2-CAP2-UI-RESUME-PLACE follows on the same page.
- This card changes the page, the flow and the skill. No other card that changes `CaptureScreen.kt`, `AppHost.kt` or one of these two files runs at the same time, T2-CAP2-UI-SETTINGS and T4-SCHEDULE-PAGE included.

## Size estimate
A prototype changes 88 lines: `SKILL.md` 4, `CaptureScreen.kt` 61, `CaptureState.kt` 7, `AppHost.kt` 3, `CaptureStateTest.kt` 5, `ui-verify-main-screen.ps1` 8. It uses star imports where a file takes several names of a package, as `PropertiesScreen.kt` does.
Checked by the drafter, 2026-12-25: the DoD command ran on this version with Gradle and ended with exit code 0. In a run with TestNG and without Gradle CaptureStateTest, CapturePageTest and CapturePlaceTest pass on this version. Each mutant of the hygiene line fails a test that it names, and the copy with the stubs of the RED fails the tests of each item that the RED names. Part 5 of the flow ran against a small model of the page with the real check functions of the driver. The model shows the order and the texts of the rows, not the layout. Not run: the changed flow on a device, the RED run with Gradle and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection and navigation packages passes.

## Attempt evidence
The RED commit is `35e2df4b`. The code, the flow and the skill are in `20e7009f`. Later commits change only this card file.
The size is 90 changed lines by `git diff --numstat`, the card file not counted: `SKILL.md` 4, `CaptureScreen.kt` 61, `CaptureState.kt` 7, `AppHost.kt` 3, `CaptureStateTest.kt` 5, `ui-verify-main-screen.ps1` 10.

| Item | Proof | Result |
|---|---|---|
| A1 | `CaptureStateTest`: `each phrase category has a heading in words` | passed |
| A2, A3, A4 | `AppHost.kt`, and `ItemNote`, `NoteField`, `PhraseChoice` and the effect of the snackbar in `CaptureScreen.kt` | for the reviewer |
| A5 | Device check, part 5 below | exit 0, every row Met |
| A6 | Device check, parts 1, 2, 3 and 4 below | exit 0 each, every row Met |
| A7 | The RED run below | exit 1 |

GREEN with the code of `20e7009f`, 2026-12-28T10:22Z: the tests of the DoD and the APK in one Gradle run, exit 0. `aidlc card attempt` runs the whole DoD on the committed candidate.
Selftest gates 1 and 7: `[SELFTEST-ONLY-PASS] gates=1,7`. `scripts/ui-verify-main-screen-checks.ps1`: `[UI-FLOW-CHECKS-PASS] 7 cases`.

### RED (A7)
The `dod_command` ran on the content of `35e2df4b`, ended 2026-12-28T10:19Z: exit 1, 66 tests, 1 failure. That commit holds the changed test and the stub: `phraseGroup` gives the key. The failure of A1, `each phrase category has a heading in words`, is a `java.lang.AssertionError`: `expected [[General, Wear, Damage, Cleaning, Action needed, Healthy homes]] but found [[condition-general, wear, damage, cleaning, action-needed, hhc]]`.

### Mutants and guard sweep (R4)
Copies of `CaptureState.kt` and its test in one Gradle run on `20e7009f`. The unchanged copy passed its 9 tests.

| Item | Mutant | Failing test |
|---|---|---|
| A1 | A category shows its key | `each phrase category has a heading in words` |
| A1 | `condition-general` has no word of its own | the same test |
| A1 | `hhc` has no word of its own | the same test |
| A1 | The hyphen of a key stays in its heading | the same test |

No unit test drives a composable, so the guards of `CaptureScreen.kt` have no mutant. The device check and the review cover them.

### Repair of the flow (issue 892)
`Card` returned when the button of a card was seen, also with the address of that card above the edge of the list. It now also moves the address into view.
A simulated page that can cut the upper card, not committed, runs `Card` in 8 cases. The old flow fails "a card whose address is above the edge of the page", and the new flow passes all 8. That case does not stand in `ui-verify-main-screen-checks.ps1`, because this card does not own that file.

### Device check (A5, A6)
Serial `emulator-5580`, headless, API 35, locale en-US. The candidate APK has the sha256 `c2146383d67352fac74add8fc3e016ca5d0aa907c2063f93b31461af1db4461b`, built from the code of `20e7009f`. The later commits change no file of the APK. I looked at each picture, and each one shows what its row says.
The counted runs, in this order: part 1 (`part1-1`), part 2 (`part2-1`), part 3 (`part3-4`), part 4 (`part4-4`), part 5 (`part5-4`), all with the same APK. Part 4 ran directly after part 3, and part 5 directly after part 4.
Two runs of part 3 and one of part 4 failed before the flow started, each with `the device does not settle`. So the parts ran again from part 3 on:
- `part3-1`, 2026-12-28T10:42:49Z to 10:53:46Z, and `part3-2`, to 11:05:20Z, exit 1: Android showed `System UI isn't responding` again after each Wait.
- `part4-3`, 2026-12-28T11:17:18Z to 11:24:15Z, exit 1: Android showed `Messages isn't responding`, which the driver does not answer. It ran after `part3-3`, which ended with exit 0 and is not counted.
One step was done by hand in a counted run. In `part4-4` the same dialog of System UI came back after each Wait, 26 times. At 11:38:03Z the lane tapped its button Close app once, which starts System UI again. The driver then saw the page three times in a row and started the recording and the flow. No tap by hand came after that.

Part 1, `part1-1`, 2026-12-28T10:26:52Z to 2026-12-28T10:35:25Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `a81ae2c440e9c4be971416e5661d33ba87f106116d4627986e4243d45c2565ce` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `af3908b524739140951ca2ccca1782cfeb556621cda0f879d87ea61741db4490` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `300ad2e2b1be0fa28ce9b2b1067305dd3abf9eb35bd258b31bfa16521c3f9dc0` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `f2383d6e9a013ebc5b18559adba89b80fba4ef70c42bea32ee79b58ece365697` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `fbd3af805a3104b0681e121dc16359e007c9ab7f7ba8e26dc04d60103faa7ff8` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `643d91723dd3576f42e0b374a5e0cb67ac0f3b46550424e4c202743593a0d19e` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `a3764f25a2c5921262d70d0cf129a83e7b82737d305bcf56407a00e9a3f31d0e` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `15f42b33d2023a2b538212eb32d1d89ca2c81550ee6f952c2d5dd05105204716` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `aa6bc7a6efe5f1ec8f722fa140847d129382c0531bafac26bcee4c31e50220b9` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `15f42b33d2023a2b538212eb32d1d89ca2c81550ee6f952c2d5dd05105204716` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `15f42b33d2023a2b538212eb32d1d89ca2c81550ee6f952c2d5dd05105204716` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `e0b5c23cdefcc5d287bc501ec490866de4c5a28ee8896bba322a0da9f63b39ae` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `e0b5c23cdefcc5d287bc501ec490866de4c5a28ee8896bba322a0da9f63b39ae` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `a04f46f32a0b45a10e6be604791b0f54efc9adbd9bbb805a522e0045d7129e42` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `67ee0f2c6c164b0a50594cdc375fff522707936577a26f7c630cab0ad97462ad` | Met |
| video | finished file that lasts to the step-3 tap (257.8 s) | 269.7 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `433139c1b1c68fc9b3e743179f7319698278d66c8a145c16506a41d8c464b37d` | Met |

Part 2, `part2-1`, 2026-12-28T10:35:26Z to 2026-12-28T10:42:48Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `1c3914c46979500a7be8278a25814ef7b9786521bb2e67e4a1a860f3b68eebf8` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `99d99b1ce129a34a0b8fdc7049bbad2a5465a9e0d2ed3a527d2f5682c1384c62` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `85a765e9ce58c515a6a91a3b0bd3cba7618a9636813df3dbc49ca5a5e30e8b44` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `a18c3480190a2e5271e0fce645f7ed32da8d01b0d76c24963536e378771d9916` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `25876673b7e4d683acf75125ddec0a439e4ed286dc2ae35395d50ba9594a537e` | Met |
| large | seen:1 Rimu Road 349029337, seen:Cancel, seen:Save property | seen:1 Rimu Road 349029337=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `a20fd2ca04eb40da0f0d790fc667cf08893561e9fb7665aaba0223e959dc5f75` | Met |
| saved | once:1 Rimu Road 349029337, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349029337=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `a5ced7b14fcd7a5c1f1779983daa7ab313ba398a32693c5f09a762d922d1e99c` | Met |
| hub | above:Property|1 Rimu Road 349029337, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 349029337=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `1659df4998c15fd8fd82cb66e934d5282328efccaefb1b3f643cbdcc89f5928d` | Met |
| list | seen:1 Rimu Road 349029337, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 349029337=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `8e90010b919e90b5d50653d67ad09b31f04a93bf0709940ca2ffa879bb23e266` | Met |
| schedule-row | seen:1 Rimu Road 349029337, no:Not available in this version, no:Open property | seen:1 Rimu Road 349029337=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `fdfd18d3689811f0696a16ddb3d97b1eb6fe0ef060f1a51e907863426aa38851` | Met |
| opened | above:Property|1 Rimu Road 349029337, seen:Property, seen:1 Rimu Road 349029337, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 349029337=True, seen:Property=True, seen:1 Rimu Road 349029337=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `8822c9f8164c8447f57bed672079cd519094d5767f14982107b672b8bb3af309` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `3a2a498d220be741c7fb7cf5e3200ec79c33bcf9f5a26eb17614022b761eba7d` | Met |
| video | finished file that lasts to the returned tap (248.3 s) | 253.2 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `4a1541cc206b0ecec3fb0f2c21ad0c67988cafa6ba2408800904a8071cdf5a24` | Met |

Part 3, `part3-4`, 2026-12-28T11:24:28Z to 2026-12-28T11:31:38Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 349026440, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 29, 2026, above:December 29, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 349026440=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 29, 2026=True, above:December 29, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `9be015ab7badbf94ee66e19bf9388c0fa85eceb42721adf490f8841818346004` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `e2fef16f08427e6a06563c96a36f696602aa28a081929fa2487324105dd67b46` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `9cae25ece937c9dd02f098bef04580c863f8a45235f682c5369dbd6084c1a2da` | Met |
| draft | above:Property|1 Rimu Road 349026440, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349026440=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `d48dbfe1eaacedfe10bc1e185550ebb9634e4ca6ae98de33aa8ba29dbc2c15ff` | Met |
| list | seen:1 Rimu Road 349026440, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 349026440=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `7ee83b725abe585a2587e18bf9a5904e30d9a62f9e7a0e7bf4ec064616dc24ad` | Met |
| video | finished file that lasts to the list tap (207.4 s) | 287.8 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `98c0c6bed0c23e5579a0e5c68d32e29f62c5f2fef52364e61d28593f08ca7a4c` | Met |

Part 4, `part4-4`, 2026-12-28T11:31:39Z to 2026-12-28T11:41:02Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings · 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings · 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `38dced45d4ae6caf14bfc094b18c23097c959f63db679eb440422c3edb3547b5` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `0dbdcf896a9740060b8cf6f45f5521fec5c4ee356d5ea0431868f10d32c3964b` | Met |
| ok | seen:91 ratings · 8 photos missing, seen:Lounge 1/10 | seen:91 ratings · 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `e8b525f3c00099f93ade375e41d6a1bafe7327f8e082ec6c1030097f380f463a` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `0ea37915adcb5177a6913dc8a7a57d1510753825cc64857aa9b42ef3eac052ac` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `e8b525f3c00099f93ade375e41d6a1bafe7327f8e082ec6c1030097f380f463a` | Met |
| fair | seen:91 ratings · 9 photos · 1 note missing, seen:Lounge 0/10, seen:Fair · Photo needed · Note needed, seen:Saved on this device, no:Poor | seen:91 ratings · 9 photos · 1 note missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed · Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `d81f4055b24dcb12ae54eaac64e3230237ea510ed1f1c95b86afd5b5d72c9ac2` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `223d6d1bfdd80b7eb5f326be24d8eb4b8c780906f5dd5d58779b5671c79dd279` | Met |
| kept | seen:91 ratings · 9 photos missing, seen:Lounge 0/10, seen:Fair · Photo needed, no:Fair · Photo needed · Note needed, seen:Crack near the door, seen:Edit note | seen:91 ratings · 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed=True, no:Fair · Photo needed · Note needed=True, seen:Crack near the door=True, seen:Edit note=True | kept.png sha256 `fbc2c71d63e9f905a3d9c9333d84bd08eae9293b0bd5efa8a15154ab315d2c28` | Met |
| left | above:Property|1 Rimu Road 349026440, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349026440=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `37351c680496b57f2e33ad191e8d6cbf791bd5593a17bc65b837a47c8d02cafd` | Met |
| video | finished file that lasts to the left tap (145.1 s) | 150.3 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `faf1f53d333a3911cbdb04d2b5be8806efd4a74ccfa1c7b20f254d47ab98f267` | Met |

Part 5, `part5-4`, 2026-12-28T11:41:02Z to 2026-12-28T11:44:35Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `e7ba2f139f1d9349c935bc242e596fcb8b154f174e4352f346db72b535cdaa81` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `99ac6c2a8a352743d6f4ee21cfc4b0adba29b0e224503cf39f1db04c053fb7fb` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `6bbf756b0eee45c948cf024b6a0de8deb53d0d23f2621423fb2efeefbc97ccc1` | Met |
| end | above:Property|1 Rimu Road 349026440, seen:Continue inspection | above:Property|1 Rimu Road 349026440=True, seen:Continue inspection=True | end.png sha256 `1e8dbe6b8d2271dc00c27b67d8040af31cfdebfa8189f0546be1434bbc741d26` | Met |
| video | finished file that lasts to the end tap (71.5 s) | 80.6 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `ad1821cff34b5ffc136196df7ef1a54e9b9627356cc7231a1ab2b66163debf01` | Met |

### Extra run, not part of the acceptance
`probe-1`, a flow of this lane that is not committed, ran after part 5 with the same APK. It read the text field from the dump:
- After system Back and after Close, the sheet was gone and the note had the focus with its text unchanged.
- With the cursor at the start of the text, a phrase was added and then `X` typed. The field read `ZCrack near the door. Recommend monitoring at the next inspectionX`. So the cursor stood at the end, and typing ended the undo.

The run then ended with exit 1, because the open keyboard left the button Suggested phrases below the visible part of the list, and that flow did not scroll. Before its flow started, the lane tapped Close app on the dialog of System UI twice.
The video of part 5 shows Phrase added with Undo below Next room, and the note with the focus and the whole phrase.
