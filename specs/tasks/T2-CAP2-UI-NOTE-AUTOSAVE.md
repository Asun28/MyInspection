---
id: T2-CAP2-UI-NOTE-AUTOSAVE
title: The page stores a typed note after a pause of 2 s in the typing, and asks for it at most 10 s after the first unsaved change
status: todo
depends_on: [T2-CAP2-UI-NOTE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePage.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePageTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-NOTE-AUTOSAVE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'CapturePage(' on origin/master at a68f6ccd with the prototype of T2-CAP2-UI-NOTE (2026-12-25), android/app/src: the class, its one use in CaptureScreen.kt, and CapturePageTest.kt. The two new parameters come last and have defaults, so CaptureScreen.kt does not change."
requirements:
  - R1. WHEN the user has typed nothing for 2 s, the page shall store the text of the open note.
  - R2. WHEN the save of a note succeeds and no step waits, the page shall not read the whole draft again.
  - R3. WHEN the user asks for a step after a save without a new read, the page shall read the draft before it does the step.
  - R4. WHEN the user rates an item after a save without a new read, the rating shall carry the note that core has now.
  - R5. IF a save of R1 or R7 fails, THEN the page shall read the draft, keep the text and show the failure of T2-CAP2-UI-NOTE.
  - R6. WHEN the user chooses Keep editing, the page shall end the pause that runs without a save. The next change of the text, the next step or the next request shall store the text.
  - R7. WHEN 10 s have passed since the first unsaved change of the open note, the page shall request a save of its text, also without a pause. A later change shall not move that time.
  - R8. WHEN core has stored all text of the open note or the user chooses Keep editing, the page shall end the 10 s. The next change shall start them again.
  - R9. WHEN the user types during a save of R1 or R7, that text shall wait for its own pause or for the end of the 10 s, and not go to core right after that save.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A save for each typed character
  - A step that shows an older draft than core has
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The focus after a save of R1 or R7 that starts while a choice has it: the choice is disabled during the save and loses the focus. A tap on a choice during such a save is lost too, and the user taps again"
  - "A fixed limit for the loss when the process ends. The 10 s hold for the request and not for the end of the save: a save, a read, a second try or an open failure can delay it without a limit. Text after Keep editing waits for its next change. So all edits since the last confirmed save of the note can be lost"
  - "A new read of the draft after each pause. Until the next step the item can still read Note needed, and the count of its room can be too low"
  - "A save during the pause when the page loses its window: T2-CAP2-UI-NOTE stores the text then at once"
acceptance:
  - "A1 [R1] CapturePageTest - text typed again before the pause ends starts the pause again, and the end of the old pause stores nothing. After the pause the last text goes to core (dod)."
  - "A2 [R2][R3] CapturePageTest - after the save of a pause the page still has the draft from before it and counts as saved. The next step comes together with the new draft, also when the user asks for it during that save (dod)."
  - "A3 [R4][R5] CapturePageTest - a rating after a pause goes to core with the note that the pause stored, and the page then reads the draft. After a failed save of a pause the note is reported as failed, its text stays, the page has read the draft, and no step waits, so the message does not take the focus (dod)."
  - "A4 [R6] CapturePageTest - after Keep editing the end of the pause that ran stores nothing, and the text stays. The next change starts a new pause, and its end stores the text. A request after Keep editing stores it too (dod)."
  - "A5 [R7][R8] CapturePageTest - text typed on without a pause goes to core at the end of the longest time after its first unsaved change. A time ends when the text is again the stored one, when a step to another note has stored it, and after Keep editing. The next change after Keep editing starts the time again. The end of such an old time stores nothing in the next note (dod)."
  - "A6 [R1][R7] The default of the pause is delay(2_000) and the default of the longest time is delay(10_000), both in the scope of the page (reviewer-verified against the diff)."
  - "A7 [R1][R7] Attempt evidence holds part 4 of section Device check on the candidate APK, run directly after part 3 with the same APK: exit 0, every row Met. The flow reads the page at least 3 s after the last character: 2 s in Enter, 1 s after it, and the dumps of the screen. Then the page shows Saved on this device, and the database holds exactly the typed note while the page is still open. On a slow device the 10 s can store the note first, so this item shows a save without a step, and A1 and A6 show the 2 s (reviewer-verified against the diff)."
  - "A8 Attempt evidence holds the parts 1, 2 and 3 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A9 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test and the two new parameters without a use. A1 to A5 and A10 fail on their assertions."
  - "A10 [R5][R9] CapturePageTest - text typed during the save of a pause makes no second save when that save ends. Its own pause stores it, and without that pause the end of the 10 s does. After a failed save of a pause Try again stores the text (dod)."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CapturePageTest passes - typed text is stored after a pause without a new read, and each step and each rating after it works on what core has. Without a pause a request comes at the end of the longest time. After Keep editing neither stores it. The other tests of the package pass unchanged, except the constructor call in the test of a read that throws. The DoD drives no composable and waits no real time; A6 to A8 cover that.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - no save after a pause (A1); a save without a pause (A1); the end of an old pause stores (A1); each save after a pause reads the draft (A2); a step comes on the old draft (A2); a rating takes the note of the old draft (A3); a failed save after a pause reads no draft (A3); the pause runs on after Keep editing (A4); no request comes without a pause (A5); a later change moves the longest time (A5); the time runs on after core has all text (A5); it runs on after Keep editing (A5); it runs without an unsaved change (A5); text typed during a save goes to core right after it (A10); Try again after a failed save of a pause stores nothing (A10)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-NOTE-AUTOSAVE

## Deliverable
The save of a note after a pause in the typing, and during long typing (issue #706, screen fix 3).
Changed: `CapturePage.kt`, `CapturePageTest`, and the row `typed` in part 4 of the flow.

## Why
`context/DESIGN.md`, exit guards: capture uses the autosave barrier.
Before this card typed text goes to the device only with the next step or when the page loses its window. A crash loses it.

## Design notes
- `Enter` in `scripts/ui-verify-android.ps1` waits 2 s after the last character. The flow adds 1 s, so the row `typed` comes at least 3 s after that character. A longer wait would hide a pause that is too long.
- `Answers` of the flow takes the columns that it reads. The flow rates one item, so the note is one row.
- `isStored` is false while a save runs. So a change during a save also starts the 10 s, and the end of the save stops them when core then has all text.
- After Keep editing a save by itself would soon fail again and show the message again.
- A read of the draft loads every room. So the page reads it only when something on the page needs it.
- The choices of all items are disabled during a save, so they can look dimmed for a moment after each pause. The field stays enabled. The lane looks for this in the recording and reports it.
- A save of R1 or R7 stops no step. So when it fails, the message does not take the focus, the keyboard stays, and the user types on (T2-CAP2-UI-NOTE, R10). `SAVE_FAILED` of DESIGN.md asks for that. When the user asked for a step during that save, the step waits and the message takes the focus.
- The pause is a parameter, so the tests end it themselves.
- During long typing a save runs about every 10 s, so the choices of all items can look dimmed for a moment then too.
- The ruling of the owner on the 10 s: 2026-12-24 (New Zealand time), in the orchestrating session. The owner answered "yes to all" to the question whether to save at most 10 seconds after the first unsaved change, also without a pause.
- The prototype stands on origin/master at a68f6ccd with the prototype of T2-CAP2-UI-NOTE. IF a merged card names a type or a member differently, THEN this card takes the merged name.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command with `-Ready 'Add property'` and another new output directory. This is part 2.
5. After part 2, run it with `-Ready 'Open property'` and a third new output directory. This is part 3.
6. Directly after part 3, run it with `-Ready 'Draft inspection'` and one more new output directory. This is part 4. It opens the first draft of the list, which is the one that part 3 left.
7. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.

The drafter ran no emulator, so a changed row is untested. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
A recording ends after 180 s. This card adds 1 s and one database read to part 4. IF part 4 takes longer than 180 s, THEN the lane moves its last rows to a further part with its own `-Ready` text and says so in the skill.
The counts of part 4 are exact. So each further run of part 4 needs a new run of part 3 just before it.
A first tap can be lost while the computer is busy. The flow waits for the result and stops with an error without it. The lane then runs the parts again from part 3 on.
`Mark` stays before the last tap or key press of a part, because the driver ends with exit code 2 without it.

## Order
- T2-CAP2-UI-NOTE merges before, because it adds the save without a step.
- T2-CAP2-UI-PHRASE-RULES follows and changes the same class.
- This card changes the flow and the skill, so it runs beside no other card that changes one of them.

## Size estimate
A prototype changes 109 lines: `SKILL.md` 2, `CapturePage.kt` 40, `CapturePageTest.kt` 63, `ui-verify-main-screen.ps1` 4. It uses star imports where a file takes several names of a package, as `PropertiesScreen.kt` does.
Checked by the drafter, 2026-12-25: the DoD command ran on this version with Gradle and ended with exit code 0. In a run with TestNG and without Gradle CaptureStateTest, CapturePageTest and CapturePlaceTest pass on this version. Each mutant of the hygiene line fails a test that it names, and the copy with the stubs of the RED fails the tests of each item that the RED names. Part 4 of the flow ran against a small model of the page with the real check functions of the driver. The model shows the order and the texts of the rows, not the layout. Row `typed` is Not Met there without the save after the pause. Not run: the changed flow on a device, the RED run with Gradle and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection package passes.

## Attempt evidence
The RED commit is `4d8f2a8b`. The app code, the flow and the skill text are in `ce16acfb`, and `4c08958b` repairs the app code after the review, see below. `9b23ba18`, `bb820ef3`, `f7dea162` and `9e4b7b51` change only the test. Later commits change only this card file.
The size is 120 changed lines by `git diff --numstat`, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `CapturePageTest`: `typed text is stored after a pause without a new read, and the next step reads the draft first` | passed |
| A2 | `CapturePageTest`: the test of A1, and `a step during the save after a pause waits for the new draft` | passed |
| A3 | `CapturePageTest`: `a rating after a pause keeps the note that core has, and a failed save after a pause keeps the text` | passed |
| A4 | `CapturePageTest`: `after Keep editing no pause stores the text until the user changes it again` | passed |
| A5 | `CapturePageTest`: `typing without a pause is stored the longest time after its first unsaved change` | passed |
| A6 | The constructor of `CapturePage` in the diff | for the reviewer |
| A7 | Device check, part 4 below, directly after part 3 with the same APK | exit 0, every row Met |
| A8 | Device check, parts 1, 2 and 3 below | exit 0 each, every row Met |
| A9 | The RED run below | exit 1 |
| A10 | `CapturePageTest`: `text typed during the save after a pause waits for its own pause or for the longest time`, `a pause that ends during a save stores the text after that save, unless the user types on`, and the test of A3 for `Try again` | passed |

GREEN with the code of `4c08958b`, 2026-12-28T05:13Z: the tests of the DoD and the APK in one Gradle run, exit 0. `aidlc card attempt` runs the whole DoD on the committed candidate.
`scripts/selftest.ps1 -Only 1,7` on `9b23ba18`, ended 2026-12-28T05:05Z: exit 0, `[SELFTEST-ONLY-PASS] gates=1,7`. The later commits change no script and no skill.

### RED (A9)
The `dod_command` ran on `4d8f2a8b`, ended 2026-12-28T04:40Z: exit 1, 49 tests, 6 failures. That commit holds the changed test and the two new parameters without a use. Each failure is a `java.lang.AssertionError`:
- A1 and A2, `typed text is stored after a pause without a new read, and the next step reads the draft first`: the page is not stored after the pause, `expected [[true, …`.
- A2, `a step during the save after a pause waits for the new draft`: `expected [1] but found [0]`.
- A3 and A10, `a rating after a pause keeps the note that core has, and a failed save after a pause keeps the text`: `expected` the note `Gone`, `but found` the note `A crack`.
- A4, `after Keep editing no pause stores the text until the user changes it again`: `expected` the note `Gone again`, `but found` the note `Gone`.
- A5, `typing without a pause is stored the longest time after its first unsaved change`: `expected [1] but found [0]`.
- A10, `text typed during the save after a pause waits for its own pause or for the longest time`: `expected [1] but found [0]`.

### Mutants and guard sweep (R4)
Copies of the class and its test in one Gradle run on `9e4b7b51`. The unchanged copy passed its 30 tests. The third column names one failing test.

| Item | Mutant | Failing test |
|---|---|---|
| A1 | No save after a pause | `typed text is stored after a pause without a new read, and the next step reads the draft first` |
| A1 | A save without a pause | the same test |
| A1 | A new character ends the pause and starts none | the same test |
| A1 | The end of an old pause stores | the same test |
| A2 | Each save after a pause reads the draft | the same test |
| A2 | A step comes on the old draft | the same test |
| A2 | A request without new text reads the draft | the same test |
| A3 | A rating takes the note of the old draft | `a rating after a pause keeps the note that core has, and a failed save after a pause keeps the text` |
| A3 | A rating takes the note of the open item for another item | the same test |
| A3 | A rating takes the open note although the draft is newer | the same test |
| A3 | A failed save after a pause reads no draft | the same test |
| A3 | A save of a rating reads no draft | the same test |
| A10 | `Try again` after a failed save of a pause stores nothing | the same test |
| A4 | The pause runs on after `Keep editing` | `after Keep editing no pause stores the text until the user changes it again` |
| A5 | No request comes without a pause | `typing without a pause is stored the longest time after its first unsaved change` |
| A5 | A later change moves the longest time | the same test |
| A5 | The time runs on after core has all text | the same test |
| A5 | The time runs on after `Keep editing` | the same test |
| A5 | The time runs without an unsaved change | the same test |
| A10 | Text typed during a save goes to core right after it | `text typed during the save after a pause waits for its own pause or for the longest time` |
| A10 | A pause that ended during a save asks for a save although the user types on | `a pause that ends during a save stores the text after that save, unless the user types on` |
| A10 | A pause that ends during a save puts its request in the queue at once | the same test |
| A10 | A pause that ended during a save stores nothing | the same test |
| A4 | A pause that ended during a save asks again after a later read | the same test |
| A10 | The end of each read or save asks for a save | the same test |
| A2 | A pause that ended during a save drops the step that waits | `a step during the save after a pause waits for the new draft` |
| A2 | A save with a waiting step reads no draft | `typed text holds the page also when the draft or its item is gone, until the user gives it up` |
| R5 | A failed rating leaves a request behind | `text typed during a rating that fails is stored after the answer of the user to the failure` |
| R5 | A failed save drops the step that waits | `a failed note is stored by a second try, and the text can also be edited again` |
| R3 | The save of typed text drops the step that waits | the same test |

equivalent: `goOn(hasRead = true)` after a save without a read. The argument counts only while the stored answer of the open note is unclear. A save without a read has just succeeded for the open note, so its answer is clear.

### Review
R3 blocked two times, and both findings were right.
- Decision 1 on `fcbdccd2`: the test of A1 asked for a save before its assertions, so that request could hide a missing save after the pause. `bb820ef3` asserts the save, its text and the stored state first, and makes the request after that.
- Decision 2 on `cd89c155`, R9: a pause could end during a slow save. Its request then stayed also when the user typed on, and the new text went to core right after that save. `f7dea162` shows it: the DoD exits 1 with 50 tests and 1 failure, `expected [1] but found [2]`. `4c08958b` keeps the end of such a pause apart from the requests, and the next character clears it.

### Device check (A7, A8)
Serial `emulator-5580`, headless, API 35, locale en-US. The candidate APK has the sha256 `db9817041a612e715e5f370239e1147245309e206fbcc7af7b50daec834c6c66`, built from the code of `4c08958b`. The later commits change no file of the APK. I looked at each picture, and each one shows what its row says.
Part 4 ran directly after part 3. The last tap of part 3 came at 145.7 s of its recording and the one of part 4 at 133.8 s, so the flow needs no further part.
Row `typed`: the page shows `Saved on this device` while the field has the focus and the keyboard is open. The flow then found exactly `Crack near the door` in the database, else it stops with an error. The page was still open: the next line of the flow taps `Save and exit`.
The recording of part 4 shows the pause. The typing took less than 10 s. The last character came at 101.35 s and the first and only save of the note at 103.32 s.
The choices do look dimmed during that save: the circles of `OK` and `Needs attention` are grey in one frame, for about 30 ms (103.32 s to 103.35 s), and the labels keep their colour. The field keeps the focus, the text and the cursor, and no control moves.
`Note needed` and `1 note missing` stay on the page until the next step, as the non-goals say. Row `kept` shows them gone.
Not seen on a device: a save at the end of the 10 s, a failed save, `Saving…`, and what a screen reader says.

Part 1, `part1-2`, 2026-12-28T05:16:13Z to 2026-12-28T05:19:47Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `5c8c8f02793cf1c887575af932d9183c944d4d7531465d1ff2cedf6d1ec656fb` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `98f7d09bedd0115d9b3604b6b2a07e4836b37dbbcc05e99d9eee5cfe18905b1e` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `afbad50f6c2bce6e81fb862fb6320a5943e4febc564b0357c1f99dfed201a072` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `e25130339f435b4c9287d56143678bd7c38a424c70198359a9f0a1a50151726a` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `a17df6f1572a484b4f336f9958fada941bb65b6365bf42a5700e36dc8cf4b069` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `bce051ecac7cf90a88d16267422a9fb8b4709ddaaf8d3543f2e1d7a2c358181a` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `b21e577a4602f55d884aff192ed3b6676343bc77cdb8a979ad1074e19a2f461d` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `a6d34f0190c608d170218c6df9c47f102a85dc28d63e4eedaf453f6f60ccaf39` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `ad59577fb077ecca0347dec0328d672f9ce4f1ed277e263861a4cbb5ce68517d` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `a6d34f0190c608d170218c6df9c47f102a85dc28d63e4eedaf453f6f60ccaf39` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `a6d34f0190c608d170218c6df9c47f102a85dc28d63e4eedaf453f6f60ccaf39` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `95a356e2e003fa1229fdcee9db3d2cd13d21d1ac7d4f70a01db18d484fd2bfc2` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `95a356e2e003fa1229fdcee9db3d2cd13d21d1ac7d4f70a01db18d484fd2bfc2` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `b8440587f846d055e5d84c7b42674060a011bdb3b2b8e153087a2622a38d7022` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `0ee91ddbee37395f1220ddfda20bca21621a020c0925a974caf18bbaff06aaad` | Met |
| video | finished file that lasts to the step-3 tap (132.4 s) | 140.8 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `9189d3771960c993ca8761019719517a5a34760153a34293a92cb157d6818b82` | Met |

Part 2, `part2-2`, 2026-12-28T05:19:47Z to 2026-12-28T05:23:41Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `742185ee99246f327e3305cf3902dd9db68758667ddb7c821d248cb56eaf3224` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `cca3969341760a37745d791d20288589cfacc35d9830607c4067115e61c49633` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `a04834ba26d69815859231f4e1927ed8a6bdf77271bfeb8cea060d8e5c5a5173` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `742185ee99246f327e3305cf3902dd9db68758667ddb7c821d248cb56eaf3224` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `02db767bced6648c02999b380b0375a883c3ba6cf29e8e28c71e304dfb2313e3` | Met |
| large | seen:1 Rimu Road 349048378, seen:Cancel, seen:Save property | seen:1 Rimu Road 349048378=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `c58a288d224856a4c17d36a166e15970a92e3a7e8c2cf0595cf0c580956342d2` | Met |
| saved | once:1 Rimu Road 349048378, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349048378=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `adc8873e4411a02d8eb201c0508e594e794eada5a5575d54c902c3a48fe8d790` | Met |
| hub | above:Property|1 Rimu Road 349048378, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 349048378=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `7f0b02536d643177d3ce0ae18b76ce6a73e5ae9e9cca41c5952a7a45257628b0` | Met |
| list | seen:1 Rimu Road 349048378, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 349048378=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `58ff3d0de5a216573c165cb9da7d23561f6508f7242fc8cc9d57815f194e6689` | Met |
| schedule-row | seen:1 Rimu Road 349048378, no:Not available in this version, no:Open property | seen:1 Rimu Road 349048378=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `55a4369ca2440bd371074aaff033a5cc302fbdf111c43e14e474cdcf429aa3b3` | Met |
| opened | above:Property|1 Rimu Road 349048378, seen:Property, seen:1 Rimu Road 349048378, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 349048378=True, seen:Property=True, seen:1 Rimu Road 349048378=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `0baf109c23a8af582f830cfdf22c558222f2e7d779ac9383174510d1d3b9484c` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `04bdca980e48fc6d3b0c594bc20a2fc2425d4d4ad63da3348095c6e8244138fa` | Met |
| video | finished file that lasts to the returned tap (145.5 s) | 149.7 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `50f44ade21a7f79424f8669bfdf8095eec76b1c723bd05173423f3bf065f8bb4` | Met |

Part 3, `part3-2`, 2026-12-28T05:23:47Z to 2026-12-28T05:27:56Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 349048147, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 28, 2026, above:December 28, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 349048147=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 28, 2026=True, above:December 28, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `e34b1cb04e67b411d3609eddd0f1118ad2143e43316a89c9e9016dd51d0da2da` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `9def5ccb90ff2346e3fedea7e63c7c529c9f03745d221c7ff527b17ccd9d1706` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `7cf28795e434d4c790b3dc52d416ff7864f22bbd604c0131f0e2b3d6bd3f9557` | Met |
| draft | above:Property|1 Rimu Road 349048147, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349048147=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `68c354d36237d90a4cf4013d3cac330e370cb4b26a42feb380c4534d17e9a577` | Met |
| list | seen:1 Rimu Road 349048147, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 349048147=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `59a738375610adc2498082d9fbbb570ed6acf21ec5e983c7edb94cfd07e9b301` | Met |
| video | finished file that lasts to the list tap (145.7 s) | 174.1 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `3963009708bdb9a852005120c6cfb0a8bcab0f561b429fe78865a9bfc84a0be7` | Met |

Part 4, `part4-2`, 2026-12-28T05:27:56Z to 2026-12-28T05:31:34Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings · 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings · 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `9d5da7c9a018a6f96ba0072160d7b570cc5d8c1bcefa89199741792c043dd277` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `9c4f866d9dea53cbdfbc05520dce850618546545e42fcf0823914f659c7a67d7` | Met |
| ok | seen:91 ratings · 8 photos missing, seen:Lounge 1/10 | seen:91 ratings · 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `fc493671a58bdc352f35cf536aea4b9cecc275c4e292093835402720d32c8040` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `7c5a165c87bdba2d0908848885e861ef17f0dbdb3dfb923e7863368e20d7e84f` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `fc493671a58bdc352f35cf536aea4b9cecc275c4e292093835402720d32c8040` | Met |
| fair | seen:91 ratings · 9 photos · 1 note missing, seen:Lounge 0/10, seen:Fair · Photo needed · Note needed, seen:Saved on this device, no:Poor | seen:91 ratings · 9 photos · 1 note missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed · Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `e979a72d2e9778b9650cf74a56b355e4ec3554b150e342767cad8bc2c0367e16` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `bfba6060fae64907630447957da499dd3f57bf94ba6a36f2cedc2320c02bbcdc` | Met |
| kept | seen:91 ratings · 9 photos missing, seen:Lounge 0/10, seen:Fair · Photo needed, no:Fair · Photo needed · Note needed, seen:Crack near the door, seen:Edit note | seen:91 ratings · 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed=True, no:Fair · Photo needed · Note needed=True, seen:Crack near the door=True, seen:Edit note=True | kept.png sha256 `adfe6fb109363adc5e70048224a805d3d581db1d6ab33a6e5bc1bcca79931cea` | Met |
| left | above:Property|1 Rimu Road 349048147, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349048147=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `92fe0190f19e2b29c03cb555a5bd164931f61d7cc5df59ad069db32abb8eca15` | Met |
| video | finished file that lasts to the left tap (133.8 s) | 138.5 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `c230b3e075084381a121ce26d1fbd9f72b7bd1418f97e45fcbf48c00c169794c` | Met |
