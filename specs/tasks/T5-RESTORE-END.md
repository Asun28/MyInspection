---
id: T5-RESTORE-END
title: After a restore the app says once which data it has now, before it shows a page
status: todo
depends_on: [T5-RESTORE-COMPOSITION]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/MainActivity.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestoreNotice.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestoreTexts.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/RestoreComposition.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/RestoreSwapTask.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/restore/RestoreTextsTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/RestoreSwapTaskTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/StoragePlacesTest.kt
  - specs/tasks/T5-RESTORE-END.md
plan_ref: plans/backup-restore.md
sweep: "On 9fde53400 with the branch of T5-BACKUP-ACTION (e18141201), git grep finds the constructor of AppServices only in AppComposition.compose. RestoreSwap.end and RestoreSwap.filesStay have no reader outside core, and RestoreSwap.forgetEnd has no caller outside core and its tests. AppRoot has one caller, MainActivity. The callers of AppComposition.compose in tests and probes stay as they are, because the new parameter has a default. StoragePlacesTest is the only test that lists the preferences files. PhotoOrphanCleanupWiringTest of core reads the source text of AppComposition.kt and MainActivity.kt, and the prototype keeps each string that it looks for."
requirements:
  - R1. WHEN a start of the app finds the end of a restore, the app shall say which data it has now, before it shows a page. RESTORED reads "Backup restored", and NOT_RESTORED and LOW_STORAGE read "Current data restored safely".
  - R2. IF the mark says that the app ended its process for a restore, and a start finds no end, THEN the app shall say "Nothing was restored".
  - R3. IF the app shows a text of R1 or R2 and the swap says that files stay, THEN the app shall add the line UNUSED_FILES_STAY.
  - R4. The text shall stay until the user closes it, also in a later start of the app.
  - R5. WHEN the user closes the text, the app shall show its first page at once. Off the main thread it shall delete the mark and then, only IF that worked, the end.
  - R6. IF no restore ended and none was asked for, THEN the app shall say nothing.
forbid:
  - A change to AppRoot.kt, to AppHost.kt, to core, to a file under scripts/ or .claude/, to context/DESIGN.md or to a frozen path, a new dependency or a new permission
  - A deletion of anything but the mark and what RestoreSwap.forgetEnd deletes
  - A notification
  - Any use of a physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The restore itself on a device: T5-RESTORE-PAGE-CONFIRM"
  - "The screen when the records are closed: T5-RECORDS-CLOSED-WARNING-2"
acceptance:
  - "A1 [R1][R2][R4][R5][R6] RestoreSwapTaskTest, the start that ended a restore says how, until the user has seen it, and a start without an end says so only after a request. Its last three lines show that the end goes only after the mark is deleted (dod)."
  - "A2 [R3] The same test - restoreNotice gives one more line if the swap of that start says that files stay (dod)."
  - "A3 [R1][R2][R3] RestoreTextsTest, each end of a restore says which data the app has now, with the text of UNUSED_FILES_STAY (dod)."
  - "A4 StoragePlacesTest names the new preferences file (dod)."
  - "A5 [R1][R2][R4][R5] Attempt evidence holds the five rows of section Device check, each Met, with their pictures, and the state before and after them (reviewer-verified against the diff)."
  - "A6 [R6] MainActivity.kt is under verify-main-screen. Attempt evidence holds one run of the parts 1 to 8 of its flow on the candidate APK, each with exit 0 (reviewer-verified against the diff)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and the final signatures. restoreNotice gives null, and RestoreTexts.end gives the texts of null for each end. The tests of A1 and A3 fail on an assertion."
  - "A8 [R2] The restore run sets the mark before it asks Android to open the app again, and a mark that is not written does not keep the process alive (reviewer-verified against the diff)."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoOrphanCleanupWiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.AppRootTest" --tests "nz.myinspection.app.feature.restore.*" --tests "nz.myinspection.app.platform.composition.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: The named tests pass, lint reports no error and the debug app is built. The run starts no device. With the test commit of A7 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the task keeps no swap, no end is silent after a request or talks without one, the text stays open, the close forgets nothing, forgets on the thread of the caller, or leaves the mark or the end, and the end goes before the mark, or although the mark stays (A1); files that stay are silent or always named, and restoreNotice drops the answer of the swap (A2); the reason of LOW_STORAGE is lost, no end reads as "restored safely" (A3)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code. IF the lane ran fewer than the parts 1 to 8, THEN it leaves that line alone and says so.
---

# T5-RESTORE-END

## Deliverable
`RestoreNotice.kt` and one line in `MainActivity.kt`. After the start that ended a restore, the app shows a heading, the text and the button `OK` in the place of its pages.
No page can start a restore before T5-RESTORE-PAGE-CONFIRM, so until then no user sees the text.

## The texts
The first four were decided on 2026-12-29 under the delegation of the owner, who gets the list. `context/DESIGN.md` has the three headings (section Restore as a guarded task).
- `Backup restored`: "The app now has the data of the backup. Settings are not in a backup, so they are as before"
- `Current data restored safely`: "The backup was not restored. The app has the same data as before. You can start the restore again"
- `Current data restored safely`, too little space: "The backup was not restored, because this device did not have enough free space. Free up space, then start the restore again"
- `Nothing was restored`: "The app has the same data as before. You can start the restore again"
- One more line if files stay (`UNUSED_FILES_STAY`): "Private files that the app no longer uses may still be in it. The app tries to delete them when it starts again". **The owner has not seen this text.** It is new on 2027-01-01, from the judge of this card. `context/DESIGN.md` has no text for this case and no rule that it breaks. It is the line `FILES_STAY` of the page Restore with another beginning. That line names "files of a backup", and after a restore it is the old data that can stay. IF the owner changes a word later, THEN a small card changes `RestoreTexts.kt`.

## The data of the user when a step fails
The swap is over before this card does anything. This card reads its result, shows it, and then deletes the mark and the end. It changes no record and no photo.

| What fails | The present data | Test |
|---|---|---|
| The swap, at any operation | Wholly the new data or wholly the old data. The text names which | RestoreSwapTest, `the data is wholly new or wholly old, wherever the process ends or an operation fails`; A1 and A3 for the text |
| The swap cannot finish, so the database stays closed | Nobody can tell yet, so the app says nothing about an end. It shows `Records are closed` as before | AppRootTest, `a pending recovery shows the maintenance state` |
| The mark cannot be written, or its file is lost or damaged | The process still ends, and the next start does the restore or finds none. IF it finds none, THEN the app says nothing | RestoreSwapTaskTest, `the process ends after the app asked Android to open it again, also when Android refuses or does not answer`, for the end of the process. The mark before the request: A8, by reading |
| The mark cannot be deleted | Unchanged. The end stays too, so the next start says the same again | A1, its last three lines |
| The process ends before the user taps OK | Unchanged. The next start says the same again | A1 |
| The process ends between the two deletions, or the end cannot be deleted | Unchanged. The mark goes first, so the next start still names the end | A1, its last three lines, for the order. RestoreRequestTest, `a second restore waits until the first one has ended`, for a failed deletion, which keeps the end |

`RestoreSwap.forgetEnd` deletes only the folders `RESTORED`, `NOT_RESTORED` and `LOW_STORAGE` of the restore journal. What is in them counts as waste since T5-RESTORE-SWAP, and the start that ended the restore has already tried to empty them. It never deletes `ready` or `run`, which hold data that can still count. So this card adds no new rule for the deletion of user data.

## Decisions
- **The text takes the place of the pages, and is no dialog over them.** So nobody works on the data before the user knows which data it is.
- **It is not in `AppRoot.kt`.** `AppRoot` shows it as its host, so the text appears only when the records are open.
- **A mark in the preferences `restore`** says that the app ended its process for a restore. Without it, a start that finds no end could not tell a lost request from no request. The mark is written before the app asks Android to open it again. IF that write fails, THEN the process still ends.
- **A process that Android or the user ends before the mark gives no text** if the next start finds no end. Nothing was restored then, and the data is as before.
- **A restore keeps the mark**, because it replaces the database and the photos only.
- **The end and the mark go after the user has seen the text.** So a process that ends before that shows the text again.
- **The end goes only after the mark is off the disk.** The answer of `commit` tells it. `isSet` does not, because Android clears the preferences in the memory also when the write fails. Without this rule a later start would find the mark and no end, and would say `Nothing was restored` after a restore that worked.
- **Two answers are not read, and no wrong text follows.** IF `set` fails, THEN a start without an end is silent. IF `forgetEnd` fails, THEN the next start names the same end again.
- **Two rare cases stay.** First: The mark cannot be deleted, and in the same process the user asks for another restore, which deletes the first end and then does not stand. The next start says `Nothing was restored`. That is true for the second restore, and the app has the data as before it. Second: the mark or the first end cannot be deleted, and the second restore is refused while the first end is still there (too little space, or the end cannot be deleted). The next start names the first end again. That is true for the first restore, and the page already said why the second one did not start.
- **A start without a page shows nothing and deletes nothing.** Android can start the process for a reminder or the daily photo cleanup, and that start can end the restore. The text then waits for the user.
- **`compose` gets the notice as a parameter with a default**, so the tests that compose an app without a restore stay as they are.

## Device check
On the emulator only, with the test data that the flow makes. No real backup and no real record is used.
1. Hold the emulator lock `D:/k/emulator.lock` from the install to the last row. The driver starts an adb server and an emulator of its own, and it stops while something listens on 5037, 5580 or 5581 (`Get-NetTCPConnection`). IF a server or an emulator of the orchestrating session listens there, THEN the lane checks its command line, ends it by its pid and names it in the report. IF it belongs to anything else, THEN the lane stops and reports. Do not run `adb devices` before the driver: it starts a server.
2. Run the parts 1 to 8 of the main-screen flow with the APK of the `dod_command`, as `.claude/skills/verify-main-screen/SKILL.md` describes, each with a new output directory. Each part starts the app without an end, so they show R6. They took about 50 minutes on this computer. Part 9, the camera, shows nothing of a restore and is not needed.
3. The driver ends its emulator with each part. Start the same emulator again on port 5580, and do the rows of the table by hand, with `-s emulator-5580` in each adb call and the captures outside every checkout. **No file of the app changes while the app runs.** "Stop the app" means here: `am force-stop nz.myinspection.app`, then repeat `pidof nz.myinspection.app || echo none` until it gives `none`, as `Halt` in the backup flow does. IF the app still runs after 10 seconds, THEN change no file, and report. Android can start the app by itself after a boot, and a running app can write its preferences over the file of the lane.
4. Before the first row, stop the app and record `settings get system font_scale`, `cmd uimode night`, and with `run-as nz.myinspection.app` the lists of `no_backup/restore-journal` and `shared_prefs`. IF the journal holds any entry, or `shared_prefs/restore.xml` is there, THEN stop and report: a start could then replace data.
5. After the last row, also after an error, stop the app, delete `no_backup/restore-journal/RESTORED` and `shared_prefs/restore.xml` with `run-as` if they are still there, remove an empty `no_backup/restore-journal` with `rmdir` if it was not there before, put the font scale and the dark mode back (a font scale of `null` means: delete the setting), and record the same four values again.

| Row | Steps | Met when |
|---|---|---|
| restored | Stop the app. `run-as nz.myinspection.app mkdir -p no_backup/restore-journal/RESTORED`, then start the app | `Backup restored`, its text and OK show. No page and no navigation bar shows |
| dark-large | Dark mode and font scale 2.0 | The heading, the whole text and OK can be reached. No text is cut: in two pictures, one at the top and one after scrolling to the end, each line of the text and the whole button can be read. A dump is no proof of this, because it also holds a text that the edge of the screen cuts. The same picture at font scale 1.0 in light and in dark mode |
| again | Stop the app, and start it | The same text shows |
| closed | Tap OK. Wait until the journal is empty. Stop the app, and start it | Properties shows at once after OK, with the properties of the flow. After the second start it shows again without the text |
| nothing | Stop the app. Push a preferences file with `<map><string name="asked"></string></map>` to `/data/local/tmp`, copy it to `shared_prefs/restore.xml` with `run-as`, and delete the pushed file. Start the app and tap OK. Wait until `shared_prefs/restore.xml` has no `asked`. Stop the app, and start it | `Nothing was restored` and its text show. After OK Properties shows, and after the second start the text does not come back |

What the lane does when a row fails:
- The cause is in the code of this card: repair it within `allow_paths` and the budget, commit, do step 5, and then do step 2 and all rows again on the new APK. A part of the flow does not find `Properties` while an end or the mark is there.
- The cause is a step by hand or a system dialog of the emulator: that is no pass. Do the row again, and name it in the evidence.
- A part of the flow fails on a line that has nothing to do with this card, or the cause is in another file: stop and report. This card changes no flow.

No row is dropped and no check is made weaker.

## Not proven
- Nothing here is shown for a physical phone.
- No run of this card does a restore. The rows make the folder and the file by hand, so they do not show that the app writes the mark or that a real swap leaves the end. T5-RESTORE-PAGE-CONFIRM shows both.
- What TalkBack says. The heading is a polite live region.
- The text about files that stay, on a device.
- The texts of NOT_RESTORED and LOW_STORAGE on a device, and a start by a worker before the first page.
- A failed write of the preferences on Android. The test uses the fake of CaptureDefaultsStoreTest.
- A power cut just after OK. Nothing forces the order of the two deletions on the disk.

## Order
It starts after T5-RESTORE-COMPOSITION, whose `RestoreComposition.kt` it changes. T5-RESTORE-FORM is merged. T5-RESTORE-PAGE-CONFIRM waits for this card.
It also comes after T5-BACKUP-ACTION (decision D23 of 2027-01-01, section 5), because both change `StoragePlacesTest.kt`. It uses nothing of that card, so `depends_on` does not name it. IF T5-BACKUP-ACTION is parked, THEN this card can start without it, and the prototype applies there too.
It does not run beside T5-BACKUP-ACTION and T5-ERASURE-RUN (`StoragePlacesTest.kt`), or T5-ERASURE-RESUME (`AppComposition.kt`).
It can run beside T5-RESTORE-PREFLIGHT, T2-CAP2-DB-BEGIN-GUARD and T5-RESTORE-PAGE-CHOOSE, which share no file with it. T5-RESTORE-PREFLIGHT keeps its texts in its own file since decision D29 of 2027-01-01. The emulator takes one card at a time.

## Drafting evidence
The prototype of 2027-01-02 stands on c955be365, which holds T5-BACKUP-PAGE, with the prototypes of T5-BACKUP-ENTRY-FORM, T5-RESTORE-COMPOSITION and T5-BACKUP-ACTION. Its changed lines are the same as those of 2027-01-01 after the judge. It also applies after the prototypes of T5-RESTORE-FORM-PICKER and T2-CAP2-DB-BEGIN-GUARD, and without the one of T5-BACKUP-ACTION (`git apply`).
Runs of 2027-01-02 on that base, each with Gradle:
- RED, the test commit of A7, with the tests of the `dod_command`: exit code 1. Of 46 tests in 12 classes exactly two failed on an assertion: the test of A1 and the test of A3.
- GREEN, the whole `dod_command` with lint and the debug app: exit code 0, 46 tests in 12 classes. Lint has no error. It gives three warnings for `RestoreNotice.kt`: UseKtx twice, as for the other stores of the app, and ApplySharedPref for `set`. Do not follow the last one: `apply` writes later, and the app ends its process just after `set`, so the mark could be lost.
- Mutants: each of the 15 of the front matter failed a named test, and the unchanged control passed. `D:/k/mutants-one-run.mjs` copies one source for each mutant, and the test of A1 reaches `RestoreNotice.kt` only through `RestoreComposition.kt`. So each copy needs the four files `RestoreNotice.kt`, `RestoreTexts.kt`, `RestoreComposition.kt` and `RestoreSwapTask.kt`.

The lane starts from `proto-2.diff` of 2027-01-01, which judge 2 made on 9fde53400 with the branch of T5-BACKUP-ACTION (e18141201). It has the same 113 changed lines. Only the place in `RestoreSwapTaskTest.kt` is new, because T5-RESTORE-COMPOSITION made the test before it longer.
Runs of judge 2 on that base, with the Kotlin 2.4.10 compiler and the Compose plugin and without Gradle (`ev/judge-2.txt`):
- All 148 main and debug files and 110 test files of the app compiled. The 51 tests of the `dod_command` and of CaptureDefaultsStoreTest passed.
- Each of the 15 mutants failed the test that `hygiene` names, and the unchanged control passed.
- A test outside the card (`ev/EndMatrixTest.kt`) passed in 80 cases: each end and none, with and without the mark, a deletion of the mark that works or fails, and five courses after the start. No case gave a false text, and only the mark and the end folders were deleted.
- Lint and the emulator did not run.

The judge of this card ran `RestoreNotice.of`, `restoreNotice`, the mark and the texts with the Kotlin 2.4.10 compiler over older base classes, without Gradle. By the report of the judge, the draft deleted the end although the mark stayed, the last three lines of A1 failed on it, and they passed with the guard. The new line of A2 failed when `restoreNotice` dropped the answer of the swap. No output of these runs is on file.
Runs of 2026-12-30 on cfd35fbc0 with the prototypes of T5-RESTORE-COMMIT, T5-RESTORE-COMPOSITION and the later restore cards:
- Gradle, with the prototype before the judge and every test of the `dod_command`: exit code 0 after 745 s, with 110 tests in 29 classes, and the debug app was built. Lint was not in that run.
- RED, the stub of `restoreNotice` only, with the Kotlin 2.4.10 compiler and TestNG: the test of A1 failed on an assertion.

Without a run on file: the composable `AfterRestore`, the real preferences of Android and a device. The lane takes RED and every mutant of the front matter again on its own base, and a mutant that survives is a finding.
The prototype differs from the one of 2026-12-30 in its place in `RestoreTexts.kt`, in the guard of the end, in the text about files that stay, and in the tests of both.

## Size estimate
The prototype changes 113 lines by `git diff --numstat`, added/deleted.
- Main source, 87: `RestoreNotice.kt` 45/0, `RestoreTexts.kt` 13/1, `AppComposition.kt` 8/5, `RestoreComposition.kt` 6/2, `RestoreSwapTask.kt` 3/1, `MainActivity.kt` 2/1.
- Tests, 26: `RestoreSwapTaskTest.kt` 15/0, `RestoreTextsTest.kt` 10/0, `StoragePlacesTest.kt` 1/0.

The budget of 120 is the stop limit of the owner. The card file does not count. 7 lines are left for a review repair.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports. The split is then: the composable `AfterRestore` with its imports, `MainActivity.kt` and `AppComposition.kt`, about 33 lines, go into a card of their own with A5 and A6. The rest, about 80 lines, merges first and shows nothing. T5-RESTORE-PAGE-CONFIRM waits for both.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, the named tests pass, lint reports no error and the debug app is built.

## Attempt evidence
Run commit `576a1f36c722febbdb9ede02a4df1a8209c2303c`. It holds the code. Emulator Pixel_6, serial emulator-5580, API 35. APK of the `dod_command` on that commit: sha256 `a1dbd15b1910a86fa8f0ecf94a9a0c4fc704afec34c1250c172e84ee2c2ed7f2`.

| Item | Proof | Result |
|---|---|---|
| A1 | RestoreSwapTaskTest in the DoD; ten mutants of A1 each fail it | pass |
| A2 | The same test; three mutants of A2 each fail it | pass |
| A3 | RestoreTextsTest in the DoD; two mutants of A3 each fail it | pass |
| A4 | StoragePlacesTest in the DoD | pass |
| A5 | Rows by hand below, and the state before and after them | each Met, state equal |
| A6 | Parts 1 to 8 below | exit 0, every row Met |
| A7 | DoD on the test commit `849c7cfbdea90211c0bdd4635d27fc316972f2f8` | exit 1, 47 tests, 2 failed |
| A8 | `restoreRun` in `RestoreComposition.kt`: `set` comes before `startActivity`, and nobody reads its result. `startAgain` ends the process in each case | for the reviewer |

### RED (A7)
Two tests failed on an assertion, and the other 45 passed.
- The test of A1: `did not expect to find [Nothing was restored] but found [null]`.
- The test of A3: the map of the four texts differed.

### DoD on the run commit
Exit 0, 47 tests in 12 classes, no failure and no skip. Lint has no error. It gives three warnings for `RestoreNotice.kt`: UseKtx twice, and ApplySharedPref for `set`. Section Drafting evidence says why `set` keeps `commit`.

### Mutants and guards
One Gradle run on the run commit. The unchanged copy passed, and each of the 15 mutants of the front matter failed the test that `hygiene` names.

| Guard of the change | Loosened form | Shown by |
|---|---|---|
| `end == null && !mark.isSet` | Each half removed | A1, two mutants |
| `if (mark.clear())` before `forget()` | Removed, or the order changed | A1, three mutants |
| `takeIf { filesStay }` | Always, or never | A2, two mutants |
| `notice == null \|\| !notice.isOpen` in `AfterRestore` | No JVM test drives a composable | Rows restored and closed-1 |
| The swap that did not run (`ran` is null) gives no text | Equivalent: a start that shows a page ran its swap | By reading |

### What is on the disk after a step that fails
The present database and photos are the same in each line. A test outside the card (`EndMatrixTest` of judge 2, 80 cases) passed beside the unchanged copy in the same Gradle run. It compares every file outside the journal before and after.

| What fails | On the disk afterwards | The next start | Shown by |
|---|---|---|---|
| The swap, at any operation | Wholly the new data or wholly the old data, and the folder of the end | Names that end | RestoreSwapTest; A1 and A3 for the text |
| The swap cannot finish | The folder `ready` or `run`, with its data | `Records are closed`, no text of an end, nothing deleted | AppRootTest |
| The mark is not written | The request, without a mark | Does the restore and names its end, or says nothing | The 40 cases without a mark |
| The process ends before OK | The mark and the end | The same text | A1; row again |
| The mark is not deleted | The mark and the end | The same text | A1, its last three lines; the cases with a failed deletion |
| The process ends between the two deletions | The end | The same end | The cases `between` |
| The end is not deleted | The end | The same end | The cases `end-stays`; RestoreRequestTest |
| Nothing fails | No mark and no end | No text | A1; rows closed-2 and nothing-3 |

A second request can stand while the deletion runs. Its folder `ready` stayed in each case.
RestoreSwapTest and RestoreRequestTest of core are not in the `dod_command`. One more Gradle run on the run commit gave exit 0 with their 8 tests.

### Rows by hand (A5)
2027-01-01T18:09:07Z to 2027-01-01T18:11:14Z. Each picture was read. `dark-1` is the picture of row dark-large at font scale 1.0, and `restored` is the one in light mode.

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| restored | once:Backup restored, seen:Backup restored, has:The app now has the data of the backup. Settings are not in a backup, so they are as before, once:OK, no:Schedule, no:Settings, no:Properties, no:Add property | once:Backup restored=True, seen:Backup restored=True, has:The app now has the data of the backup. Settings are not in a backup, so they are as before=True, once:OK=True, no:Schedule=True, no:Settings=True, no:Properties=True, no:Add property=True | restored.png sha256 `fb1c841e6bf066f7db2e40f4d12555e35d0fb620c4af45f43d1dd35925cb86c9` | Met |
| dark-1 | once:Backup restored, seen:Backup restored, has:The app now has the data of the backup. Settings are not in a backup, so they are as before, once:OK, no:Schedule, no:Settings, no:Properties, no:Add property | once:Backup restored=True, seen:Backup restored=True, has:The app now has the data of the backup. Settings are not in a backup, so they are as before=True, once:OK=True, no:Schedule=True, no:Settings=True, no:Properties=True, no:Add property=True | dark-1.png sha256 `413db2dde95bdec224c5341a78761ddb5e123c270adf28a2831be82739b053da` | Met |
| again | once:Backup restored, seen:Backup restored, has:The app now has the data of the backup. Settings are not in a backup, so they are as before, once:OK, no:Schedule, no:Settings, no:Properties, no:Add property | once:Backup restored=True, seen:Backup restored=True, has:The app now has the data of the backup. Settings are not in a backup, so they are as before=True, once:OK=True, no:Schedule=True, no:Settings=True, no:Properties=True, no:Add property=True | again.png sha256 `79bd851f1ba993ce5718e8899f4529ffd94569df738c01714102f410a6b075bf` | Met |
| closed-1 | seen:Properties, has:Schedule, has:Settings, has:Open property, no:Backup restored, no:Nothing was restored, no:OK | seen:Properties=True, has:Schedule=True, has:Settings=True, has:Open property=True, no:Backup restored=True, no:Nothing was restored=True, no:OK=True | closed-1.png sha256 `9ff2cd04485d098b66951cb8a374f6c190ee422011f385888e832c3af4a797cf` | Met |
| closed-2 | seen:Properties, has:Schedule, has:Settings, has:Open property, no:Backup restored, no:Nothing was restored, no:OK | seen:Properties=True, has:Schedule=True, has:Settings=True, has:Open property=True, no:Backup restored=True, no:Nothing was restored=True, no:OK=True | closed-2.png sha256 `9ff2cd04485d098b66951cb8a374f6c190ee422011f385888e832c3af4a797cf` | Met |
| nothing-1 | once:Nothing was restored, seen:Nothing was restored, has:The app has the same data as before. You can start the restore again, once:OK, no:Schedule, no:Settings, no:Properties, no:Add property | once:Nothing was restored=True, seen:Nothing was restored=True, has:The app has the same data as before. You can start the restore again=True, once:OK=True, no:Schedule=True, no:Settings=True, no:Properties=True, no:Add property=True | nothing-1.png sha256 `3ede1747e884eeaab9c97e52d5c9d2405b2c95ee097f57a1b6d92a0dcf9ddcc2` | Met |
| nothing-2 | seen:Properties, has:Schedule, has:Settings, has:Open property, no:Backup restored, no:Nothing was restored, no:OK | seen:Properties=True, has:Schedule=True, has:Settings=True, has:Open property=True, no:Backup restored=True, no:Nothing was restored=True, no:OK=True | nothing-2.png sha256 `9ff2cd04485d098b66951cb8a374f6c190ee422011f385888e832c3af4a797cf` | Met |
| nothing-3 | seen:Properties, has:Schedule, has:Settings, has:Open property, no:Backup restored, no:Nothing was restored, no:OK | seen:Properties=True, has:Schedule=True, has:Settings=True, has:Open property=True, no:Backup restored=True, no:Nothing was restored=True, no:OK=True | nothing-3.png sha256 `2f3e5f2852e6d5a117d20e1431a514ed310e7849ba1304443ed5562c13ea923d` | Met |

Row dark-large, font scale 2.0 in dark mode: `dark-2-top.png` sha256 `f9863a7f1b7d085cf28a625f82910e57ee263c914caff6bd2dd67beb64a7bebc`, `dark-2-end.png` sha256 `f9863a7f1b7d085cf28a625f82910e57ee263c914caff6bd2dd67beb64a7bebc`. The whole page fits on the screen, so scrolling moves nothing and the two pictures are equal. In them each line of the text and the whole button can be read. Met.

What the files showed after OK:
- `empty journal after 1 reads: present:`
- `no mark after 1 reads: <?xml version='1.0' encoding='utf-8' standalone='yes' ?> <map />`

| | Before the first row | After the last row |
|---|---|---|
| State | `font_scale 1.0`<br>`Night mode: no`<br>`restore-journal absent`<br>`shared_prefs present: capture_places.xml media_settings.xml platform-spike.xml`<br>`property rows 51`<br>`inspection rows 20`<br>`photo rows 115`<br>`files: 115`<br>`Night mode: no` | `Night mode: no`<br>`font_scale 1.0`<br>`Night mode: no`<br>`restore-journal absent`<br>`shared_prefs present: capture_places.xml media_settings.xml platform-spike.xml`<br>`property rows 51`<br>`inspection rows 20`<br>`photo rows 115`<br>`files: 115` |

The line `files: 115` counts the files in `files/`. The comparison of their digests before and after gave 0 changed lines.
This is the second run of all rows. In the first one (`hand-1`) each row was Met too, but it kept one digest for the whole folder, and that digest changed. The times of the files showed one changed file, `files/profileInstalled` with 24 bytes, which AndroidX writes. So the rows ran again with one digest for each file.

### Parts 1 to 8 of the main-screen flow (A6)
| Part | Run | Time | Driver | Result |
|---|---|---|---|---|
| 1 | `part1-1a` | 2027-01-01T17:21:00Z to 2027-01-01T17:24:04Z | exit 0, job: 0 left | 16 rows, each Met: root, schedule, settings, quality-Low, left-Low, quality-High, left-High, demo, back, base, visible, step-1, negative, step-2, step-3, video |
| 2 | `part2-1a` | 2027-01-01T17:24:04Z to 2027-01-01T17:27:55Z | exit 0, job: 0 left | 13 rows, each Met: form, invalid, ask, again, dialog, large, saved, hub, list, schedule-row, opened, returned, video |
| 3 | `part3-2a` | 2027-01-01T17:36:53Z to 2027-01-01T17:40:57Z | exit 0, job: 0 left | 6 rows, each Met: setup, leave, capture, draft, list, video |
| 4 | `part4-2a` | 2027-01-01T17:40:57Z to 2027-01-01T17:44:20Z | exit 0, job: 0 left | 10 rows, each Met: resume, room, ok, sheet, closed, fair, typed, kept, left, video |
| 5 | `part5-2a` | 2027-01-01T17:44:23Z to 2027-01-01T17:48:42Z | exit 0, job: 0 left | 7 rows, each Met: phrases, wear, undone, place, restored, end, video |
| 6 | `part6-2a` | 2027-01-01T17:48:43Z to 2027-01-01T17:53:41Z | exit 0, job: 0 left | 8 rows, each Met: needed, room-photo, used, scrolled, given-up, item-photo, left, video |
| 7 | `part7-2a` | 2027-01-01T17:53:42Z to 2027-01-01T18:00:28Z | exit 0, job: 0 left | 9 rows, each Met: dock, review, back, end, far, fix, first, left, video |
| 8 | `part8-2a` | 2027-01-01T18:00:28Z to 2027-01-01T18:05:39Z | exit 0, job: 0 left | 16 rows, each Met: ready, ask, cancelled, finished, report, boundary, agreed, open, other, property, sheet, kept, ways, share, closed, video |

One run is no pass and is not in the table: `part4-1a` ended with exit 1, `the page does not show Continue inspection`. Its recording is black from the first to the last frame, while the dump holds the whole property list. So the screen of the emulator was not drawn, and the first tap had no effect. Two runs of 2026-12-28 on APKs without this card stopped at the same step with the same black recording (T2-CAP2-UI-PHOTO-ADD `part4-5a`, T2-CAP2-UI-PHRASE-RULES `part4-2`). Part 4 needs a new part 3, so the parts ran again from part 3 on, on the same APK.
