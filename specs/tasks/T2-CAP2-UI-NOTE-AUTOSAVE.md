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
The RED commit is `4d8f2a8b`. The app code, the flow and the skill text are in `ce16acfb`. `9b23ba18` adds three test assertions. `bb820ef3` moves one of them after the review, see below. Later commits change only this card file.
The size is 111 changed lines by `git diff --numstat`, the card file not counted.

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
| A10 | `CapturePageTest`: `text typed during the save after a pause waits for its own pause or for the longest time`, and the test of A3 for `Try again` | passed |

GREEN with the code of `ce16acfb`, 2026-12-28T04:44Z: the tests of the DoD and the APK in one Gradle run, exit 0. `aidlc card attempt` runs the whole DoD on the committed candidate.
`scripts/selftest.ps1 -Only 1,7` on `9b23ba18`, ended 2026-12-28T05:05Z: exit 0, `[SELFTEST-ONLY-PASS] gates=1,7`.

### RED (A9)
The `dod_command` ran on `4d8f2a8b`, ended 2026-12-28T04:40Z: exit 1, 49 tests, 6 failures. That commit holds the changed test and the two new parameters without a use. Each failure is a `java.lang.AssertionError`:
- A1 and A2, `typed text is stored after a pause without a new read, and the next step reads the draft first`: the page is not stored after the pause, `expected [[true, …`.
- A2, `a step during the save after a pause waits for the new draft`: `expected [1] but found [0]`.
- A3 and A10, `a rating after a pause keeps the note that core has, and a failed save after a pause keeps the text`: `expected` the note `Gone`, `but found` the note `A crack`.
- A4, `after Keep editing no pause stores the text until the user changes it again`: `expected` the note `Gone again`, `but found` the note `Gone`.
- A5, `typing without a pause is stored the longest time after its first unsaved change`: `expected [1] but found [0]`.
- A10, `text typed during the save after a pause waits for its own pause or for the longest time`: `expected [1] but found [0]`.

### Mutants and guard sweep (R4)
Copies of the class and its test in one Gradle run on `ce16acfb`. A second run on `9b23ba18` holds the three mutants that the first run did not kill and one more. A third run on `bb820ef3` holds the mutants of the test that this commit changes. The unchanged copy passed its 29 tests in each run. The third column names one failing test.

| Item | Mutant | Failing test |
|---|---|---|
| A1 | No save after a pause | `typed text is stored after a pause without a new read, and the next step reads the draft first` |
| A1 | A save without a pause | the same test |
| A1 | A new character ends the pause and starts none | the same test |
| A1 | The end of an old pause stores | the same test |
| A2 | Each save after a pause reads the draft | the same test |
| A2 | A step comes on the old draft | the same test |
| A2 | A request without new text reads the draft | the same test, with an assertion of `bb820ef3` |
| A3 | A rating takes the note of the old draft | `a rating after a pause keeps the note that core has, and a failed save after a pause keeps the text` |
| A3 | A rating takes the note of the open item for another item | the same test, with an assertion of `9b23ba18` |
| A3 | A rating takes the open note although the draft is newer | the same test, with an assertion of `9b23ba18` |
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
| A2 | A save with a waiting step reads no draft | `typed text holds the page also when the draft or its item is gone, until the user gives it up` |
| R5 | A failed rating leaves a request behind | `text typed during a rating that fails is stored after the answer of the user to the failure` |
| R5 | A failed save drops the step that waits | `a failed note is stored by a second try, and the text can also be edited again` |
| R3 | The save of typed text drops the step that waits | the same test |

equivalent: `goOn(hasRead = true)` after a save without a read. The argument counts only while the stored answer of the open note is unclear. A save without a read has just succeeded for the open note, so its answer is clear.

### Review
R3 decision 1 on `fcbdccd2` blocked: `9b23ba18` asked for a save before the assertions of A1, so that request could hide a missing save after the pause. `bb820ef3` asserts the save, its text and the stored state first, and makes the request after that.

### Device check (A7, A8)
Serial `emulator-5580`, headless, API 35, locale en-US. The candidate APK has the sha256 `3b0125acb1e25c92ca9f58d2460774bf63c8cbdc018eb7b96d49bac6abebfb41`, built from the code of `ce16acfb`. The later commits change no file of the APK. I looked at each picture, and each one shows what its row says.
Part 4 ran directly after part 3. The last tap of part 3 came at 144 s of its recording and the one of part 4 at 126.3 s, so the flow needs no further part.
Row `typed`: the page shows `Saved on this device` while the field has the focus and the keyboard is open. The flow then found exactly `Crack near the door` in the database, else it stops with an error. The page was still open: the next line of the flow taps `Save and exit`.
The recording of part 4 shows the pause. The typing took less than 10 s. The first and only save came about 2 s after the last character.
The choices do look dimmed during that save: the circles of `OK` and `Needs attention` are grey in one frame, for about 33 ms (96.18 s to 96.21 s), and the labels keep their colour. The field keeps the focus, the text and the cursor, and no control moves.
`Note needed` and `1 note missing` stay on the page until the next step, as the non-goals say. Row `kept` shows them gone.
Not seen on a device: a save at the end of the 10 s, a failed save, `Saving…`, and what a screen reader says.

Part 1, `part1-1`, 2026-12-28T04:47:11Z to 2026-12-28T04:50:41Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `f1adbd3e06566b2981bbc790a06429cceece1fc1402861c2c89ce5f89e119b07` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `f65d14400f5a93ca49c247899f18da443c7eddca46631c0e9f0c9b0b9c791981` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `583c943e274c69e61c48694e2c701dc8a5d6e52588341837554d35f030a9a54d` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `31f4117383b42b74716a65f948b36bffa4da13d0767c60d569fcfaebaada312e` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `688150b41a11e5a84063d611715126cba57ba43a8a229203c5e0f7c6d97faaf0` | Met |
| quality-Medium | above:Photo quality|New photo quality, seen:Medium, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Medium=True, no:Schedule=True, no:Settings=True | quality-Medium.png sha256 `35bdb7676aee4dbd18e087e3184f16c83d85eceb3c6f9f3e835cd8d6530542a0` | Met |
| left-Medium | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Medium.png sha256 `3cafc894af245a821c52ac1e81640fdf6d59e83a15d577786c71a1613e69f930` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `c266569b22668d82f247f1ab4e298f81d08589c1ad6e4acf6419b036f7ad0a1e` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `614c0e98d97e06584be28ee0668c4ca1e7942c7d5918908db049305f08d5bfc1` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `c266569b22668d82f247f1ab4e298f81d08589c1ad6e4acf6419b036f7ad0a1e` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `c266569b22668d82f247f1ab4e298f81d08589c1ad6e4acf6419b036f7ad0a1e` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `3739bfce90a683e94567ac6db61c4d992a9b99b9cebf44d91a6e90ad64a26a92` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `3739bfce90a683e94567ac6db61c4d992a9b99b9cebf44d91a6e90ad64a26a92` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `237fb52c8e59e4d26c279f2ffba01bb4347c966aaac6fc961de39c403aeb271e` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `e701729aa4b3154ba3469fdfbd3a52f03b906982bd550d58b899a27f004e8d72` | Met |
| video | finished file that lasts to the step-3 tap (128.2 s) | 136.7 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `8f60ed3bc2d958b88aa8abf00fa6252d13108cea40d0b9f8ca3fad7923ec0e4f` | Met |

Part 2, `part2-1`, 2026-12-28T04:50:41Z to 2026-12-28T04:54:17Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `a093f41a7e4eb5d83d429395e0c6908ce9665ea53a827573f242ca9f1eede7b6` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `a8ed45e144f57d4f2ad8a6ec0debbe2b1b895993effc6afcfd148b3820fe2ca6` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `31534d5f32b7871767a52386b1acbf0e890f89dcd377db7ce7450f4013fb1848` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `0ee757e0b8c41f1a3ccf3aa373168702ad27c7fffafd609eac17e7650eaf11de` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `3c6f6830b2d34bc1b227bb7c5efba6b31ad279901930eadd0e50dc816b0f197d` | Met |
| large | seen:1 Rimu Road 349050139, seen:Cancel, seen:Save property | seen:1 Rimu Road 349050139=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `ea0144695cc36b95690444205e8d2a639cc3d7d3330730b70adc0edd11caa2ed` | Met |
| saved | once:1 Rimu Road 349050139, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349050139=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `2a2aed36050a5b992c0add9269d4e397e31fdb815049691452123e0e1503528f` | Met |
| hub | above:Property|1 Rimu Road 349050139, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 349050139=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `1ba36bd2eea673cbcfe8eb3ff7adcbb9ceb79dc8fcd4baeafec62eba3b91716e` | Met |
| list | seen:1 Rimu Road 349050139, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 349050139=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `2a2aed36050a5b992c0add9269d4e397e31fdb815049691452123e0e1503528f` | Met |
| schedule-row | seen:1 Rimu Road 349050139, no:Not available in this version, no:Open property | seen:1 Rimu Road 349050139=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `cdcf7e4ee28b608aa8051746033860dba6a5f48fa00c833b4af284f8198dec96` | Met |
| opened | above:Property|1 Rimu Road 349050139, seen:Property, seen:1 Rimu Road 349050139, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 349050139=True, seen:Property=True, seen:1 Rimu Road 349050139=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `d296cad4d897c688016c2de9e41b348df715e0aa77101e74686491e6af11d3d7` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `34f894b7dd5d7332eecd4753b861059b1b8ac44612b56792f2ca187526da5b22` | Met |
| video | finished file that lasts to the returned tap (142.5 s) | 148.7 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `f262f6cf84c192e1a2787107c4ef56df3f82b8fe960ee4ab01ea0c0f633bd936` | Met |

Part 3, `part3-1`, 2026-12-28T04:54:25Z to 2026-12-28T04:58:28Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 349049915, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 28, 2026, above:December 28, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 349049915=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 28, 2026=True, above:December 28, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `b5c3e67f1e7affbb94884c2d751fcc7604fe187ef1b58291e87cb1aeee5cc720` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `91dccb981ff457d80f3ae2d16b1eb5a3caa81140d97bea44c60d448aa541d299` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `7761a68d25e63bd4b3f544db65957efc00cad0ba3a7551bbd1403a940f5cd528` | Met |
| draft | above:Property|1 Rimu Road 349049915, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349049915=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `f0cede3c54763357c7d731ef17557758983a1dc1ed5f9ed6a9c2b3f97fa78b26` | Met |
| list | seen:1 Rimu Road 349049915, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 349049915=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `4b0b4a08ac1c7aadadd548d8fc37d01f9fc58b79f69276bfbbd63c37d0d31639` | Met |
| video | finished file that lasts to the list tap (144 s) | 173.5 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `9f6cfc116f244782e95ba0fa4fa6dfda38d55933961f71d80433a5986a8ac71f` | Met |

Part 4, `part4-1`, 2026-12-28T04:58:28Z to 2026-12-28T05:02:07Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings · 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings · 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `a0f3507834624319db43c548aada5b6df3c94b45f14f5b11765ecbe599e7e88f` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `914c301e8c40bb6b403a21d102d1be816547be289a72e8aa1bea7569365f788e` | Met |
| ok | seen:91 ratings · 8 photos missing, seen:Lounge 1/10 | seen:91 ratings · 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `778ff4ea1915eb3370227b91dae0a2fa45feccc8be70cef7d6cd49ee3b8c96cf` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `72a1acd810566122d002b17d620a272054b9db322e151fea0146b541cea9e075` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `3fa5fe206ad05669aa6702509ecfabafa268758e5f392065b8725cc52c88c853` | Met |
| fair | seen:91 ratings · 9 photos · 1 note missing, seen:Lounge 0/10, seen:Fair · Photo needed · Note needed, seen:Saved on this device, no:Poor | seen:91 ratings · 9 photos · 1 note missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed · Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `529ba772911382ff789867864480c74b9c1cce412b2abca782008a95b5a26174` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `d69dfb82326a5e9577cb922804c7057efc5582e62429eeb3d2671e8f84eb36d4` | Met |
| kept | seen:91 ratings · 9 photos missing, seen:Lounge 0/10, seen:Fair · Photo needed, no:Fair · Photo needed · Note needed, seen:Crack near the door, seen:Edit note | seen:91 ratings · 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed=True, no:Fair · Photo needed · Note needed=True, seen:Crack near the door=True, seen:Edit note=True | kept.png sha256 `b0524b8dd2c1f7286fc425f1f40ab244ec7faaf28afa3164cc97ca6301990905` | Met |
| left | above:Property|1 Rimu Road 349049915, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349049915=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `74c42fc92feb98fc47d86861a90a649f7230ea9d76bdec9a4fcadf91133b14f8` | Met |
| video | finished file that lasts to the left tap (126.3 s) | 131.1 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `d97db2480a1081bdfa3d7af02d1bd91d1eca5b87f07da3405eb87634f3bd6ca2` | Met |
