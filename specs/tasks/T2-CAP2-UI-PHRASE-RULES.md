---
id: T2-CAP2-UI-PHRASE-RULES
title: CapturePage adds a phrase once behind the text of its own note, and can undo it for 6 s or until the user types
status: todo
depends_on: [T2-CAP2-UI-NOTE-AUTOSAVE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePage.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePageTest.kt
  - specs/tasks/T2-CAP2-UI-PHRASE-RULES.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'NoteEdit(\\|page\\.type(\\|::type\\|CapturePage(' on origin/master at 30dc7dee with the prototype of T2-CAP2-UI-NOTE-AUTOSAVE (2026-12-25), android/app/src: CapturePage.kt, CapturePageTest.kt, and the field and the one constructor call in CaptureScreen.kt, which stay as they are. The new part of NoteEdit and the new parameter come last and have defaults. The constructor call in the class Run of CapturePageTest.kt changes, because its last lambda now is the new parameter."
requirements:
  - R1. WHEN the screen inserts a phrase, CapturePage shall add it behind the typed text as a sentence of its own. A text that ends without one of the marks . ! ? shall get a full stop before the spaces at its end, and one space shall come only when none is there.
  - R2. IF another note or another text is open than the one that the screen names, THEN CapturePage shall add nothing.
  - R3. WHEN the screen asks to undo a phrase, CapturePage shall give back the exact text before it. It shall do so for 6 s after the phrase, and only until the user types, the note closes or another note opens.
  - R4. The time of an earlier phrase shall not end the undo of a later one.
  - R5. IF the text is blank or the white space at its end holds a line break, THEN CapturePage shall leave it as it is and add only the phrase.
  - R6. After the pause of T2-CAP2-UI-NOTE-AUTOSAVE, CapturePage shall store the text with its phrase.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - An Android view, activity or context type in CapturePage.kt
  - A phrase that replaces typed text or changes a status
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The button, the sheet, the snackbar and the headings of the phrases (T2-CAP2-UI-PHRASES)"
  - "The insertion at the cursor: the phrase goes to the end of the note, so it never splits a typed sentence"
  - "An undo of typed text"
acceptance:
  - "A1 [R1][R3][R4][R5] CapturePageTest - a phrase follows a text without an end mark after a full stop and a space, a text with a mark at its end after a space, also with ?, and an empty text alone. With one space, two spaces or a tab at the end, the full stop goes before them and no other space comes. White space alone and a text with a line break at its end stay as they are. The cases hold a text of two lines. After each of them Undo gives back the exact text before the phrase. It does nothing after the user typed again and after its time, and the end of an older time leaves it. (dod)."
  - "A2 [R2][R3][R6] CapturePageTest - a second tap with the text from before the phrase adds nothing. A late tap leaves the text that the user typed since, and a tap from the note of another room, or of another item of the same room with the same text, adds nothing. After a pause has stored the text, a tap still adds its phrase, and core gets the text with it. A new request for the same note keeps the undo. A note that opens after the phrase has no undo (dod)."
  - "A3 [R3] The default of the time is delay(6_000) in the scope of CapturePage (reviewer-verified against the diff)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed test, the new part undo of NoteEdit and the new parameter, both without a use, and stubs: insert replaces the text by the phrase, and undoPhrase does nothing. A1 and A2 fail on their assertions."
  - "A5 Attempt evidence holds the parts 1, 2, 3 and 4 of section Device check on the candidate APK, with the flow and the driver as T0-UI-VERIFY-LIST-TOP merged them and this card changes neither: exit 0, every row Met (reviewer-verified against the diff)."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CapturePageTest passes - a phrase joins its own note once as a sentence, and Undo takes it away until the user types or its time ends. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the phrase replaces the text (A1); the phrase follows without a full stop (A1); an end mark is doubled (A1); a question mark counts as no mark (A1); an empty note starts with a full stop (A1); the spaces at the end of the text go (A1); a full stop follows a line break (A1); a second space comes after a space (A1); no space comes after a text without one (A1); the full stop follows the space (A1); Undo gives a text without its spaces (A1); Undo works after the user typed (A1); Undo works after its time (A1); the time of an old phrase ends a new Undo (A1); the undo reaches the note that opens next (A2); a late tap replaces the text typed since (A2); a phrase goes to the note of another room (A2); a phrase goes to another item of the same room (A2); a stored text refuses its phrase (A2); a phrase is not stored after the pause (A2)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-PHRASE-RULES

## Deliverable
The rules of a suggested phrase, without a composable (issue #706, screen fix 3).
Changed: `CapturePage.kt` with `insert` and `undoPhrase`, and `CapturePageTest`.

## Why
`context/DESIGN.md`, notes: an insertion is immediate, reversible and never sets a rating.
`context/DESIGN.md` gives each undo 6000 ms.

## Design notes
- This card stands apart from T2-CAP2-UI-PHRASES, because both together pass 120 lines.
- A keyboard can leave a space after a word. The full stop goes before that space, so the note reads `door. ` and not `door . `. Undo keeps the text before it, so this change goes too.
- A phrase joins as a sentence and not as a new line by itself, because the summary of the HTML report prints a note behind the status of its item in one list entry.
- Only the marks . ! ? end a sentence. The report prints English only (ruling of the owner, 2026-12-24), and each phrase goes in with its English text. A note in another script that ends with its own mark gets a full stop too.
- Each phrase carries the note that the sheet showed. So a late tap cannot reach another room, another item or a newer text.
- The time runs in the scope of the page. So a rotation does not start it again.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command with `-Ready 'Add property'` and another new output directory. This is part 2.
5. After part 2, run it with `-Ready 'Open property'` and a third new output directory. This is part 3.
6. Directly after part 3, run it with `-Ready 'Draft inspection'` and one more new output directory. This is part 4. It opens the first draft of the list, which is the one that part 3 left.
7. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

This card changes neither the flow nor the skill, and verify-main-screen covers `CapturePage.kt`. So the parts run as T0-UI-VERIFY-LIST-TOP merged them. That card repaired the search in a long property list and the recording limit, which stopped part 3 on 2026-12-28.
The counts of part 4 are exact. So each further run of part 4 needs a new run of part 3 just before it.

## Order
- T2-CAP2-UI-NOTE-AUTOSAVE merges before; both change the same two files. IF a merged card names a type or a member differently, THEN this card takes the merged name.
- This card changes neither the page nor the flow, so it can run beside each card that leaves `CapturePage.kt`, the flow and the skill alone. Its closing commit moves the Sync commit of the skill.
- T2-CAP2-UI-PHRASES follows and shows the phrases.

## Size estimate
A prototype on origin/master at 30dc7dee with the prototype of T2-CAP2-UI-NOTE-AUTOSAVE changes 67 lines: `CapturePage.kt` 30, `CapturePageTest.kt` 37.
Checked by the drafter, 2026-12-25: the DoD command ran on this version with Gradle and ended with exit code 0. In a run with TestNG and without Gradle CaptureStateTest, CapturePageTest and CapturePlaceTest pass on this version. Each mutant of the hygiene line fails a test that it names, and the copy with the stubs of the RED fails the tests of each item that the RED names. Not run: the RED run with Gradle and the device check.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the inspection package passes.

## Attempt evidence
The RED commit is `1e715152`. The app code is in `e9c6391b`, and `31ffd4dd` repairs it after the review, see below. `6231737b` and `bc4d4516` change only the test. A merge of master brought in T0-UI-VERIFY-LIST-TOP. It changes no line of `CapturePage.kt` or `CapturePageTest.kt`, so the RED run stays valid. Later commits change only this card file.
The size is 79 changed lines by `git diff --numstat`, the card file not counted: `CapturePage.kt` 30, `CapturePageTest.kt` 49.

| Item | Proof | Result |
|---|---|---|
| A1 | `CapturePageTest`: `a phrase goes behind the typed text as a sentence, and Undo takes it away until the user types or its time ends` | passed |
| A2 | `CapturePageTest`: `a phrase for another text or another note is not added, and one for a stored text is` | passed |
| A3 | The constructor of `CapturePage` and `setText` in the diff | for the reviewer |
| A4 | The RED run below | exit 1 |
| A5 | Device check, parts 1, 2, 3 and 4 below | exit 0 each, every row Met |

A third test holds R1, R3 and R6 while a save runs: `a phrase and its Undo during a save change the text at once, and core gets it after that save and the next pause`. The requirements make no exception for a save, so the text changes at once, and core gets it after that save and the next pause.

GREEN with the code of `31ffd4dd`, 2026-12-28T09:25Z: the tests of the DoD and the APK in one Gradle run, exit 0. `aidlc card attempt` runs the whole DoD on the committed candidate.

### RED (A4)
The `dod_command` ran on `1e715152`, ended 2026-12-28T05:52Z: exit 1, 53 tests, 3 failures. That commit holds the changed test, `undo` and `undoTime` without a use, and the two stubs. Each failure is a `java.lang.AssertionError`:
- A1, `a phrase goes behind the typed text as a sentence, and Undo takes it away until the user types or its time ends`: `expected [[A crack. Monitor, A crack]] but found [[Monitor, Monitor]]`.
- A2, `a phrase for another text or another note is not added, and one for a stored text is`: `expected [A crack. Monitor] but found [Monitor]`.
- During a save, `a phrase and its Undo during a save change the text at once, and core gets it after that save and the next pause`: `expected [[true, Worn. Monitor]] but found [[true, Monitor]]`.

### Mutants and guard sweep (R4)
Copies of the class and its test in one Gradle run on `31ffd4dd`. The unchanged copy passed its 33 tests. The third column names one failing test.

| Item | Mutant | Failing test |
|---|---|---|
| A1 | The phrase replaces the text | `a phrase goes behind the typed text as a sentence, and Undo takes it away until the user types or its time ends` |
| A1 | The phrase follows without a full stop | the same test |
| A1 | An end mark is doubled | the same test |
| A1 | A question mark counts as no mark | the same test |
| A1 | An exclamation mark counts as no mark | the same test |
| A1 | A full stop counts as no mark | the same test |
| A1 | An empty note starts with a full stop | the same test |
| A1 | The spaces at the end of the text go | the same test |
| A1 | A full stop follows a line break | the same test |
| A1 | A line break counts only as the first character of the white space at the end | the same test |
| A1 | A line break anywhere in the text counts | the same test |
| A1 | A line feed counts as no line break | the same test |
| A1 | A vertical tab counts as no line break | the same test |
| A1 | A form feed counts as no line break | the same test |
| A1 | A carriage return counts as no line break | the same test |
| A1 | The character U+2028 counts as no line break | the same test |
| A1 | The character U+2029 counts as no line break | the same test |
| A1 | A second space comes after a space | the same test |
| A1 | No space comes after a text without one | the same test |
| A1 | The full stop follows the space | the same test |
| A1 | Undo gives a text without its spaces | the same test |
| A1 | Undo gives the text with its new full stop | the same test |
| A1 | Undo works after the user typed | the same test |
| A1 | Undo works after its time | the same test |
| A1 | The time of an old phrase ends a new Undo | the same test |
| A1 | Undo does nothing | the same test |
| A2 | The undo reaches the note that opens next | `a phrase for another text or another note is not added, and one for a stored text is` |
| A2 | A new request for the same note opens it again, so its undo goes | the same test |
| A2 | A late tap replaces the text typed since | the same test |
| A2 | A phrase goes to the note of another room | the same test |
| A2 | A phrase goes to another item of the same room | the same test |
| A2 | A stored text refuses its phrase | the same test |
| A2 | A phrase is not stored after the pause | the same test |
| A2 | A save of the note ends the undo | the same test |
| R1, R6 | A phrase during a save is lost | `a phrase and its Undo during a save change the text at once, and core gets it after that save and the next pause` |
| R3 | An undo during a save is lost | `a phrase and its Undo during a save change the text at once, and core gets it after that save and the next pause` |
| R3 | The text after an undo is not stored | the same test |

equivalent: `if (undo != null)` before the start of the undo time. Without it, the end of the time sets an undo to null that is null already, and the next change of the text cancels that time.

### Review
R3 blocked one time, and the finding was right.
Decision 1 on `de97b287`, R5: only a line feed counted as a line break. So a phrase after `door` and a carriage return put a full stop before that line break. `bc4d4516` shows it: the DoD exits 1 with 53 tests and 1 failure, in the test of A1. `31ffd4dd` counts the line feed, vertical tab, form feed, carriage return, U+2028 and U+2029. These are the line breaks that Kotlin on the JVM counts as white space.

### Device check (A5)
Serial `emulator-5580`, headless, API 35, locale en-US. The candidate APK has the sha256 `e14449b32d68633318ffd215c49338a526112766a81affbe16801436f3f0d1d1`, built from the code of `31ffd4dd`. The later commits change only this card file. The flow and the driver are the ones that T0-UI-VERIFY-LIST-TOP merged, and this card changes neither. I looked at each picture, and each one shows what its row says.
The counted runs, in this order: part 1 (`part1-4`), part 3 (`part3-4`), part 4 (`part4-4`), part 2 (`part2-4`). Part 4 ran directly after part 3. Part 2 ran last because of issue 892: at some lengths of the property list its row `saved` is Not Met. That did not happen in a run of this card.
Two earlier runs failed, both with the APK before the repair (`fa6a2fc4`), and neither failure lies in the app:
- `part3-1`, 2026-12-28T06:05:24Z to 06:10:58Z, exit 1 with the flow before T0-UI-VERIFY-LIST-TOP: `no card of 1 Rimu Road 349045649 shows Draft inspection`. Four swipes no longer reached the top of the long property list. T0-UI-VERIFY-LIST-TOP repaired that.
- `part4-2`, 2026-12-28T09:02:52Z to 09:05:59Z, exit 1 before its first row: `the page does not show Continue inspection`. The driver had to answer one system dialog after the boot, and the whole recording is black. The first tap, on `Open property`, had no effect, and the capture page never opened. So parts 3 and 4 ran again.
Every other run with that APK ended with exit 0. None of them is counted, because the repair changed the app code.
The last tap of part 3 came at 230 s of its recording and the one of part 4 at 178 s.
Not seen on a device: a phrase and its undo, because no screen calls them before T2-CAP2-UI-PHRASES.

Part 1, `part1-4`, 2026-12-28T09:27:05Z to 2026-12-28T09:30:26Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `e5d3650032a13c1c2a393d09bc9eb45d6b8cc59cc37ee2918a2630219ca0ef09` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `8a16095b0a1e45e8dca60e9bacac318d77d7b085fc4724d8e30ba85f090df394` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `49322e793497c41e4e76b4ad723d8a04bcc91e7a43ddbe28e7a715a65f4ac2c8` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `4a5dfa87557f71b1ad431ba223278038a59d7cddccfe6ea5197fb3b110b26f2b` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `49322e793497c41e4e76b4ad723d8a04bcc91e7a43ddbe28e7a715a65f4ac2c8` | Met |
| quality-Medium | above:Photo quality|New photo quality, seen:Medium, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Medium=True, no:Schedule=True, no:Settings=True | quality-Medium.png sha256 `00b281c6c3d1356865b0925edabb35f67a9b1fe0fe65a073bb46fb5b2e932db6` | Met |
| left-Medium | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Medium.png sha256 `8505ea85e33e3af4ebbcfb4ed5d91e21397e06c2ecfaf1fe1a829bf15e2f4463` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `966ce61e32c43065e703c704004df3e1bd72f24a10926606d9f2405b5dfe4cfd` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `2dd523c84f904b552baf7258d8152673031e24bc2e71acec190c85ac9a838727` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `966ce61e32c43065e703c704004df3e1bd72f24a10926606d9f2405b5dfe4cfd` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `966ce61e32c43065e703c704004df3e1bd72f24a10926606d9f2405b5dfe4cfd` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `eced0f4b63b90dcac786a5d77ac05726859c056d4f1df395f6b93b02627d7ac0` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `8c6400b6e23aacfeeeeabd5e95ad206ffd0cc2c68088bb18cd2a16e9ea52bf46` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `8ea137d20ba0a3210fb65b38f6c1f70ebcefef685f1dccac9afb80064314756b` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `d3ee9ee64ce4e4bc7e772c45b41e32a78ce23344738cf5302cd2bbb91ee2a4fb` | Met |
| video | finished file that lasts to the step-3 tap (125.6 s) | 134.1 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `345dce5c4c94f5d79bdead0bb118814f2f36c6341e100c05bc318bb3aa8568cb` | Met |

Part 3, `part3-4`, 2026-12-28T09:30:26Z to 2026-12-28T09:36:28Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 349033347, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 28, 2026, above:December 28, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 349033347=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 28, 2026=True, above:December 28, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `c632bb55984030466c08e5eb931542c507876e9b3a08e60eb3c6ec4f81b0be35` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `acd95e754f6bd9fc09af8d31ef4ab1d4e0a454f4cda90c9f76a1f4607a2e1e47` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `ba50ebfc3fcf38de5f260994c09a39e7ad536af584745454521f04fffc80d3cf` | Met |
| draft | above:Property|1 Rimu Road 349033347, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349033347=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `093c8b46c95af1c1370a1d6ef48db2ce6bc3b15453a065d2f0382461a6b05706` | Met |
| list | seen:1 Rimu Road 349033347, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 349033347=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `5b28e358a3b2c0bab4eb7e2b6ee159b6801cf0588f9cde6ed870e81ae90726b8` | Met |
| video | finished file that lasts to the list tap (230 s) | 284.8 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `24d9481de31a009005b0592e2f8856ded4a5bd6dc13f6b949d5841d53747565b` | Met |

Part 4, `part4-4`, 2026-12-28T09:36:29Z to 2026-12-28T09:41:56Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings · 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings · 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `5fe61f5a80441de176966ce5f50aeccde79348a908802ffdbea0a89b7802fa3b` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `974496887e993406cbb1847f3e71e62fe5ad67fab6d9735f88a7dfa79aa45247` | Met |
| ok | seen:91 ratings · 8 photos missing, seen:Lounge 1/10 | seen:91 ratings · 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `46cd007d33499605f9932f549b40c255a376c5084b13f4214185af56846e9dfe` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `463e918f83a97a15a32a24ebcdb1ee98fab96a8982c8e457e58a043b4c1dc026` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `46cd007d33499605f9932f549b40c255a376c5084b13f4214185af56846e9dfe` | Met |
| fair | seen:91 ratings · 9 photos · 1 note missing, seen:Lounge 0/10, seen:Fair · Photo needed · Note needed, seen:Saved on this device, no:Poor | seen:91 ratings · 9 photos · 1 note missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed · Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `35090c2d44c45b0a192fc12a90a4ca66064cf2f0cc9b593d92018709cd34532a` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `53c33ac70aa22d1d6ab7ed901b1d1cf9d8e5bf65bcd11f3a65757ed58a15665b` | Met |
| kept | seen:91 ratings · 9 photos missing, seen:Lounge 0/10, seen:Fair · Photo needed, no:Fair · Photo needed · Note needed, seen:Crack near the door, seen:Edit note | seen:91 ratings · 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed=True, no:Fair · Photo needed · Note needed=True, seen:Crack near the door=True, seen:Edit note=True | kept.png sha256 `0475a6f33929d093c09d6eb514db428debe58df4e507877218f9e40067487e31` | Met |
| left | above:Property|1 Rimu Road 349033347, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349033347=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `422fd7ead3554290cfa03ae851e4da1bb2a6bf0f67833b61e42e61066701d5f9` | Met |
| video | finished file that lasts to the left tap (178 s) | 184.2 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `bf32036e5f3739ec15e23700597cd2159bba8438fe380142be5540034495386d` | Met |

Part 2, `part2-4`, 2026-12-28T09:41:58Z to 2026-12-28T09:48:33Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `aa3315d353b2901dbe756399fc0ec4c779c9157719958334fd71183fb4cd6b39` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `7a38176d2377f4392bcb91e29cb7b544b3c4153f0dc52946c61f18fd6645c983` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `6a606e7bb01a63ab8c3fbe3c3601e23f8649fbf3c56397c7596b543c9751d3f9` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `74bbd625a41c64cf36dfb6d396b69c1b1a1065584bb796a83abfc922ff0c12e0` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `fe25d217e12a4cd8b9b163f7fc9a960653efba338e4f92c5a7c70bb4c15947a6` | Met |
| large | seen:1 Rimu Road 349032594, seen:Cancel, seen:Save property | seen:1 Rimu Road 349032594=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `5eefafad0a6d90bfc83ec918708cfaa8c2a6a07f7ceb4f0ae32ff37d4487cfc5` | Met |
| saved | once:1 Rimu Road 349032594, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349032594=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `ce6124dff32fd0e86c2224362b1e1e158245bf3cd4e30a92bdceb531a7d5cf73` | Met |
| hub | above:Property|1 Rimu Road 349032594, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 349032594=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `3d3ddb76506ac0836756b46662f03e1008faea389db4650890536c04e0f00c99` | Met |
| list | seen:1 Rimu Road 349032594, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 349032594=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `ce6124dff32fd0e86c2224362b1e1e158245bf3cd4e30a92bdceb531a7d5cf73` | Met |
| schedule-row | seen:1 Rimu Road 349032594, no:Not available in this version, no:Open property | seen:1 Rimu Road 349032594=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `17194d1904041a7b7e6011bce74b58932644a92e987712ad48522542fd9d5257` | Met |
| opened | above:Property|1 Rimu Road 349032594, seen:Property, seen:1 Rimu Road 349032594, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 349032594=True, seen:Property=True, seen:1 Rimu Road 349032594=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `e7e506fa4dc09cc268d166c95bcf142c03a8c8dfb5f0ec9780dea2e10f5348d2` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `b005a867b74e5b88b1d29b49df564ed4fdb9ee14d42b6082cba1ce68dd7b973c` | Met |
| video | finished file that lasts to the returned tap (248.6 s) | 253.7 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `fd7e4af9b28724d13c858ec5bf0989d6880c9b478d596fef9db0b9c2f332fcad` | Met |
