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
The RED commit is `1e715152`. The app code is in `e9c6391b`. `6231737b` adds one case to the test. A merge of master brought in T0-UI-VERIFY-LIST-TOP. `git diff 6231737b6 HEAD` over `CapturePage.kt` and `CapturePageTest.kt` is empty, so RED, GREEN and the mutants stay valid. Later commits change only this card file.
The size is 79 changed lines by `git diff --numstat`, the card file not counted: `CapturePage.kt` 30, `CapturePageTest.kt` 49.

| Item | Proof | Result |
|---|---|---|
| A1 | `CapturePageTest`: `a phrase goes behind the typed text as a sentence, and Undo takes it away until the user types or its time ends` | passed |
| A2 | `CapturePageTest`: `a phrase for another text or another note is not added, and one for a stored text is` | passed |
| A3 | The constructor of `CapturePage` and `setText` in the diff | for the reviewer |
| A4 | The RED run below | exit 1 |
| A5 | Device check, parts 1, 2, 3 and 4 below | exit 0 each, every row Met |

A third test holds R1, R3 and R6 while a save runs: `a phrase and its Undo during a save change the text at once, and core gets it after that save and the next pause`. The requirements make no exception for a save, so the text changes at once, and core gets it after that save and the next pause.

GREEN with the code of `e9c6391b`, 2026-12-28T05:53Z: the tests of the DoD and the APK in one Gradle run, exit 0. `aidlc card attempt` runs the whole DoD on the committed candidate.

### RED (A4)
The `dod_command` ran on `1e715152`, ended 2026-12-28T05:52Z: exit 1, 53 tests, 3 failures. That commit holds the changed test, `undo` and `undoTime` without a use, and the two stubs. Each failure is a `java.lang.AssertionError`:
- A1, `a phrase goes behind the typed text as a sentence, and Undo takes it away until the user types or its time ends`: `expected [[A crack. Monitor, A crack]] but found [[Monitor, Monitor]]`.
- A2, `a phrase for another text or another note is not added, and one for a stored text is`: `expected [A crack. Monitor] but found [Monitor]`.
- During a save, `a phrase and its Undo during a save change the text at once, and core gets it after that save and the next pause`: `expected [[true, Worn. Monitor]] but found [[true, Monitor]]`.

### Mutants and guard sweep (R4)
Copies of the class and its test in Gradle runs of their own. The unchanged copy passed its 33 tests in each run. The third column names one failing test.
In the first run, on `e9c6391b`, the mutant "A line break counts only as the first character" passed. `6231737b` adds the text `door`, space, line break. The second run, on that commit, repeated the three mutants of the line break, and each one failed.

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

### Device check (A5)
Serial `emulator-5580`, headless, API 35, locale en-US. The candidate APK has the sha256 `fa6a2fc44df36e242e0510ff2ec00af46bf09e361e7f7d2089ad3bd2b73bb593`, built from the code of `e9c6391b`. The later commits change no file of the APK: the build after the merge gives the same bytes. The flow and the driver are the ones that T0-UI-VERIFY-LIST-TOP merged, and this card changes neither. I looked at each picture, and each one shows what its row says.
The counted runs, in this order: part 1 (`part1-2`), part 3 (`part3-3`), part 4 (`part4-3`), part 2 (`part2-3`). Part 4 ran directly after part 3. Part 2 ran last because of issue 892: at some lengths of the property list its row `saved` is Not Met. It did not fail in that way here.
Two earlier runs failed, and neither failure lies in the app:
- `part3-1`, 2026-12-28T06:05:24Z to 06:10:58Z, exit 1 with the flow before T0-UI-VERIFY-LIST-TOP: `no card of 1 Rimu Road 349045649 shows Draft inspection`. Four swipes no longer reached the top of the long property list. T0-UI-VERIFY-LIST-TOP repaired that.
- `part4-2`, 2026-12-28T09:02:52Z to 09:05:59Z, exit 1 before its first row: `the page does not show Continue inspection`. The driver had to answer one system dialog after the boot, and the whole recording is black. The first tap, on `Open property`, had no effect, and the capture page never opened. So parts 3 and 4 ran again.
Other runs before the merge of master (`part1-1`, `part2-1`, and part 4 after the failed part 3) ended with exit 0 and are not counted. `part3-2`, after the merge, also ended with exit 0. It is not counted, because `part4-2` failed after it.
The last tap of part 3 came at 161.4 s of its recording and the one of part 4 at 123.4 s.
Not seen on a device: a phrase and its undo, because no screen calls them before T2-CAP2-UI-PHRASES.

Part 1, `part1-2`, 2026-12-28T08:52:33Z to 2026-12-28T08:56:39Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `056b558395db272a6693dfbb500d25992bb225d9a7d53eb63ed414386a86c612` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `4702590563e3fcd84d053fd4eecf4ad49631203e04cfd47b7a60446127bc7eeb` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `b1e81649e7aed77f29c8893b72fd18d8d8a64fecf7a6b4217affc6772e3cc7ab` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `f1c649b679988ce13558051886a62de0c5fd361b3cbf3a53de4d0576a9c018c1` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `603950faa672def08dadddd0d88e4869ad94b75d9d2bad57dbb58bfef041beb8` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `a9d7b8eb599dafe77d3d6a142428dd4e9db39ac00f9f5e18e1c47c7ab360af85` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `ca23a43547c895c0c3ba14116264a1ae6ee5883cec6a6702e8c26e0b94aa1852` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `2d2ab189e6427f4a1822607437baabecc805090d8768a79b4f5d9adead71e85d` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `3f54e833ccb3e653300f440485f4d25b73b6b9089f35caca57eb597c347e46f2` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `2d2ab189e6427f4a1822607437baabecc805090d8768a79b4f5d9adead71e85d` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `2d2ab189e6427f4a1822607437baabecc805090d8768a79b4f5d9adead71e85d` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `9d1de97bc5d57e2c20a37b5b408604fc86aec0a110c7ace6f8b4f552909eadaa` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `9d1de97bc5d57e2c20a37b5b408604fc86aec0a110c7ace6f8b4f552909eadaa` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `f4a7315b1fe83fcffd0e96bc9b6462aa723a84e6e3b0c1e2b3a428cf3d1de3a1` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `8e1824dfb33270e19ad6afe713bde063b235bd1c83760b66510b9243478e6db4` | Met |
| video | finished file that lasts to the step-3 tap (146.4 s) | 156 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `89de4f26b9ddf7227d0f062f5c61ef76950c02020af5c20e12c69f489d2f1331` | Met |

Part 3, `part3-3`, 2026-12-28T09:08:10Z to 2026-12-28T09:13:07Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 349034673, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 28, 2026, above:December 28, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 349034673=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 28, 2026=True, above:December 28, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `80b5baefeee577cf1931bc5aec021f87ef5b0ba440d5c315a844292c8c891d63` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `56348eaf9af06a87978dd09908470ffda04c07ed311ea427de6665455a4b4fd2` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `dc31beba18fb66088236b29ddadd532910c0a97b669decd982a9aa45b2ed8e59` | Met |
| draft | above:Property|1 Rimu Road 349034673, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349034673=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `4286408d87b5684b7663fd17daca71db6d2fb2a1bf856f5c5a3d890de02c60ea` | Met |
| list | seen:1 Rimu Road 349034673, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 349034673=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `7a60b0cada057f153b01322c4e7192501bc274423216866f7f0d6ddb79cf994a` | Met |
| video | finished file that lasts to the list tap (161.4 s) | 211.2 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `28c5fbc51174a7e5503c4c7e3ee9e5f01601d599872b228da38e85acfa689454` | Met |

Part 4, `part4-3`, 2026-12-28T09:13:08Z to 2026-12-28T09:16:39Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings · 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings · 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `1718cae83954f092b442696d2c5b70e1f037e4a26a4d62ce60286ba8eea13053` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `14c0c5c3e6b8da0404933247e2819c3ede766fb921dc9ff589a670597aca7263` | Met |
| ok | seen:91 ratings · 8 photos missing, seen:Lounge 1/10 | seen:91 ratings · 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `89d769c7f9132f6b9c7e072a523e7c3865d18651fc079c2ca51b68e25fa036ce` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `89a23c4671903474e644a0f9dc68d909a5da40cbe00de21ac8486c8bca32788f` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `89d769c7f9132f6b9c7e072a523e7c3865d18651fc079c2ca51b68e25fa036ce` | Met |
| fair | seen:91 ratings · 9 photos · 1 note missing, seen:Lounge 0/10, seen:Fair · Photo needed · Note needed, seen:Saved on this device, no:Poor | seen:91 ratings · 9 photos · 1 note missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed · Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `f52c422de29535f112df176ee68c0fa4a98c94febcdac6fde2da0a5169aaa4a9` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `04d3a538492bdae5b004e83d48a67d445d52945c72559761b7471d1d7a7d42d9` | Met |
| kept | seen:91 ratings · 9 photos missing, seen:Lounge 0/10, seen:Fair · Photo needed, no:Fair · Photo needed · Note needed, seen:Crack near the door, seen:Edit note | seen:91 ratings · 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed=True, no:Fair · Photo needed · Note needed=True, seen:Crack near the door=True, seen:Edit note=True | kept.png sha256 `18dbb702a48c6081fd68af39fa7b717ea0fd15ad5dbf780a0d2e40626f18f768` | Met |
| left | above:Property|1 Rimu Road 349034673, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 349034673=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `507d6f8a14df9022e01ac4600fafba7635dedb9350263e7d75ecf171c34692de` | Met |
| video | finished file that lasts to the left tap (123.4 s) | 127.9 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `3dc9510a8d1a1dda85368f04fbd1a5f1c22f67ceb910b90cd1ebc8722273aa4b` | Met |

Part 2, `part2-3`, 2026-12-28T09:16:39Z to 2026-12-28T09:20:26Z, driver exit 0, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `984193c8399813bbde1c6cf0364c5b773edad09698bc1f2eb77a2f6faa4bd16d` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `67de986b17f5ced10abb8eb1c269c9f9e040107a511b6688955e3e916527d523` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `f8e0909dd00a71873d90574a88e1ec421248dffdf8f2ca94c3df9ecee90ee4b4` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `7ed82ecb9ec64b03ce9c7ba9ec2897ae0af26d1afc5539a514fe4ff5d62532b5` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `181e3c4b4538b512ecd8bfe2bbc8ea713c89fe9fa0f4819f72b156b84ae811e2` | Met |
| large | seen:1 Rimu Road 349034182, seen:Cancel, seen:Save property | seen:1 Rimu Road 349034182=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `712b57b56d7d08e7f535e23eb1132172947ca533136f91899ca2be6359ed89fe` | Met |
| saved | once:1 Rimu Road 349034182, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 349034182=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `3f9317086b6d7478bc9f25ae5185eefb3a4a1838a5675459dc01f2f8582a654f` | Met |
| hub | above:Property|1 Rimu Road 349034182, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 349034182=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `10a13ffe35af3ac686e133a38b67fc51f0841a45f419abeded84103d632c0b09` | Met |
| list | seen:1 Rimu Road 349034182, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 349034182=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `3df77aeb67f3123238ed8ea0abb72091ce6dc5019cd84e15d81392cae8cbb0fe` | Met |
| schedule-row | seen:1 Rimu Road 349034182, no:Not available in this version, no:Open property | seen:1 Rimu Road 349034182=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `958d177713c5c3aef76f5b38b06fc8da676ba817e020658b7545230f7c1b7e1e` | Met |
| opened | above:Property|1 Rimu Road 349034182, seen:Property, seen:1 Rimu Road 349034182, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 349034182=True, seen:Property=True, seen:1 Rimu Road 349034182=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `4d8b41a20deeef95d9af5b61ff7dc4c50655d18db4c5400d5eb907254b5ca262` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `6ec36a9b68f8b8fc7d8eb2ba1d7cd5e27302dc5ca8d9a027a85c428ff2c5a0db` | Met |
| video | finished file that lasts to the returned tap (155.2 s) | 159.4 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `45fc90aed96a2af1ab7585004d47354c47dced3f56673d2a49464c8be79d0486` | Met |
