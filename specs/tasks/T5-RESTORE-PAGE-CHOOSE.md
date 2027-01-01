---
id: T5-RESTORE-PAGE-CHOOSE
title: In a debug build the user chooses a backup, enters its password and lets the app check it
status: todo
depends_on: [T5-RESTORE-COMPOSITION, T5-RESTORE-FORM-PICKER, T5-BACKUP-PAGE, T5-BACKUP-ENTRY-FORM]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestoreScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/test/kotlin/nz/myinspection/app/navigation/FieldLedgerNavigationBarTest.kt
  - specs/tasks/T5-RESTORE-PAGE-CHOOSE.md
plan_ref: plans/backup-restore.md
sweep: "git grep -n 'restoreRun\\|RESTORE_TASK\\|RestoreForm(\\|BackupScreen(\\|OpenDocument' -- android on c8369e17f with the candidate of T5-BACKUP-PAGE and the prototypes of T5-BACKUP-ENTRY-FORM, T5-RESTORE-COMPOSITION, T5-RESTORE-END and T5-RESTORE-FORM-PICKER: no page reads AppServices.restoreRun, no code opens an existing document, and only RestoreFormTest makes a RestoreForm, calls choose or reads the saved list. AppHost.kt is the one caller of BackupScreen, without the action onRestore. AppNavigation.restore finds a page by its name, so a new page needs no change there. FieldLedgerNavigationBarTest is the one test that reads all pages. No test reads the source text of AppHost.kt."
requirements:
  - R1. AppHost shall give the page Backup the action that opens the page Restore. That page shall have the title Restore and no navigation bar.
  - R2. WHEN the page Restore opens while no check runs, no good backup waits and no problem or leftover file is on record, the app shall open the picker of Android once. IF the user closes the picker and the page has no document, no problem and no leftover file on record, THEN the page shall close. A document whose name is not read yet counts as a document.
  - R3. WHEN the user chose a document, and it has no problem or one whose step is not Choose another backup, the page shall show its name, one hidden entry for the password, and the action to check it. It shall also let the user choose another document, with and without a problem. The latest choice shall count. IF Android makes the activity again while the name of a chosen document is read, THEN the app shall read that name again.
  - R4. WHILE the page shows, its window shall be secure. WHEN the app pauses or its window loses the focus, for example to the overview of the apps, the entry shall be hidden. WHEN the page goes, the entry shall be empty and the window shall not be secure any more.
  - R5. WHILE a check runs, the page shall say so and offer Cancel. The check shall go on when the user leaves the page.
  - R6. IF a check ends with a problem, THEN the page shall show its text, that the data on this device is unchanged, and the steps that RestoreForm.steps gives.
  - R7. WHEN a backup is good, the page shall show its file name and offer Cancel, which deletes the unpacked files.
  - R8. IF Android has no app that opens a file, THEN the page shall say so and stay open.
  - R9. WHILE the entry is not empty, Back shall ask first, and the page shall close only after Discard password. WHILE it is empty, Back shall close the page at once. The question shall show no entry, and its window shall be secure.
  - R10. AppHost shall give the feature Restore the run in one entry. All other wiring shall be in feature/restore.
forbid:
  - A button that asks for the restore, or a call of RestoreRun.commit
  - A change that shows the page in a release
  - A change to BackupScreen.kt, RestoreForm.kt, RestoreRun.kt or RestoreTexts.kt, or to a file under scripts/ or .claude/, except the Sync commits that doc_sync names
  - A change to core, to context/DESIGN.md or to a frozen path, a new dependency or a new permission
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "What a good backup holds, the confirmation and the restore: T5-RESTORE-PAGE-CONFIRM"
  - "The flow of the page in the repository, the skill verify-restore and its name in docs/DELIVERY-CHAINS.md: T5-RESTORE-FLOW. The row large-restore of the backup flow: T5-BACKUP-RESTORE-FLOW"
  - "The action Restore encrypted backup of the first run, and the page in a release: T5-BACKUP-IN-RELEASE and a card after it"
acceptance:
  - "A1 [R1] FieldLedgerNavigationBarTest, Settings opens the page Backup without a bar, and only in a debug build. It also asserts the title of the page Restore and that it has no bar (dod)."
  - "A2 [R1][R2][R3][R4][R6][R9] Attempt evidence holds one run of the restore flow on the candidate APK, started from the lane folder: exit 0, and each row Met, with the rows leave-asked, leave-kept, leave-discarded, left, file, shown, hidden, question, kept, discarded, empty, refused, negative, again, gone, closed and video, and with its checks of the secure window and of the picture of the entry: letters after Show, dots after the return. The row kept also shows that the question hid the entry. It holds the sha256 of both scripts (reviewer-verified against the diff)."
  - "A3 [R2][R4][R6][R8] Attempt evidence holds the rows by hand of section Device check, each Met, and the state before and after them (reviewer-verified against the diff)."
  - "A4 [R1] Attempt evidence holds one run of the parts 1 to 8 of the main-screen flow and one run of the merged backup flow of verify-backup with the two lines of flow-backup.diff on the candidate APK, each with exit 0 and the second one with the new row large-restore Met. It holds the sha256 of that copy and its comparison with the merged script, which shows only added lines. AppHost.kt and AppNavigation.kt are under verify-main-screen, and the page Backup now shows one more line (reviewer-verified against the diff)."
  - "A5 [R3][R4][R5][R7][R10] The page starts a check only through RestoreForm.check, and nothing cancels it but the two Cancel buttons. RestoreScreen sends each launch and each answer of the picker through RestoreForm. The effect that reads the name has form.waiting as its key and gives the name only to form.named. After a closed picker the page closes only if form.isBlank. The read runs off the main thread. The pause of the activity and the lost focus of its window both hide the entry. AppHost names one composable and one service of the feature (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test, the page RESTORE_TASK with an empty title and with the bar, and an empty branch for it in AppHost.kt. The test of A1 fails on an assertion."
  - "A7 [R3][R5][R6][R7] RestoreRunTest and RestoreFormTest pass without a change (dod)."
  - "A8 StoragePlacesTest passes without a change, so the page adds no class that asks Android for a place to keep data (dod)."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*" --tests "nz.myinspection.app.feature.restore.*" --tests "nz.myinspection.app.navigation.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: Every test of the command passes, lint reports no error and the debug app is built. The DoD drives no composable and no picker, A2 to A5 cover that. With the test commit of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the test of A1 - the page Restore has another title, or it shows the navigation bar
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md and of .claude/skills/verify-backup/SKILL.md to the squash merge commit of this card, after confirming that each skill still describes the merged code. IF another lane changed one of them in the meantime, THEN pull first and change only that line. IF the lane did not run the parts 1 to 8 or the backup flow, THEN it leaves the line of that skill alone and says so.
---

# T5-RESTORE-PAGE-CHOOSE

## Deliverable
The first half of the page Restore, in a debug build: picker, password, check and refusal. The run, the form and the texts exist, and this card connects them. Since T5-RESTORE-FORM-PICKER the form opens one picker at a time and holds a document whose name is not read yet. T5-BACKUP-ENTRY-FORM made the place for the button on the page Backup, and this card gives it its action.
No user can start a restore yet. T5-RESTORE-PAGE-CONFIRM adds that.

## Texts
The card adds no text but the title `Restore`, the name of the row in `context/DESIGN.md`. The question before Back takes the texts of T5-BACKUP-ENTRY-FORM.

## The data and the password when a step fails
Nothing in this card asks for a restore, so each row leaves the records and the photos of the app as they were. A check unpacks the backup beside them, in `no_backup/staging/restore`. These files are not encrypted. They are in the private folder of the app, as the live data is.

| What happens | The data, and the files of the backup | The password | Test |
|---|---|---|---|
| The user closes the picker, or Android has none | Nothing was read | None | None on the JVM, because the picker is an app of Android; rows left and no picker |
| Android makes the activity again, or ends the process and opens the page again, with the picker or the entry open | Nothing was unpacked. The chosen document stays chosen, also while its name is read. After a new process the right to read can be gone; then the check says so | The entry is gone | RestoreFormTest, `a check gets the document and the entry once, and the entry is in no saved form`, and `one picker opens at a time, and a choice that waits for its name starts no check, is not lost and keeps the page open`; row new activity |
| A second tap opens the picker, or the user taps while the name of a document is read | One picker opens. No check of another document starts. The choice stays | The entry for the document before it is emptied when the name is there | RestoreFormTest, `one picker opens at a time, and a choice that waits for its name starts no check, is not lost and keeps the page open` |
| The user goes Back with an entry | Nothing was read | The page asks first. After Discard password the entry is gone | None on the JVM, because it needs a page; rows question, kept and discarded |
| The user chooses another document | Nothing of the first one is used | The entry is emptied, because it belongs to the first document | RestoreFormTest, `the page asks for a document, then for its password, and a problem belongs to the document that had it` and the test of the second row |
| The user opens Restore with an entry in the password form of the page Backup | Nothing was read | The page Backup asks first. After Discard password the entry is gone | BackupPasswordTest, `Back asks while one entry is not empty`; rows leave-asked, leave-kept and leave-discarded |
| The document cannot be read: deleted, no right, no connection | IF the document does not open, THEN no file was unpacked. IF the connection ends later, THEN as the next row | Overwritten at the end of the check. The user types it again | RestoreRunTest, `each backup that is not good has its reason, and says if files stay`; OneRunTest, `a run that fails at any point closes its password, ends once and lets a new one start`; row gone |
| Wrong password, a damaged file, no backup, too little space, a database that the app cannot use, or an unexpected error | The app deletes what it unpacked. IF a file stays, THEN the page says so, and each later check and start tries again | The same | RestorePackageTest, `each refusal has its own reason and leaves no file`; RestoreFilesTest, `a backup that the app cannot use gives its reason, and says if files of it stay`; row refused |
| The provider does not answer, and the user taps Cancel | As the row above. A late answer changes nothing | Overwritten when the check ends | RestoreRunTest, `a cancel ends a check also while the provider does not answer, and its late answer changes nothing` |
| The user leaves the page during a check | The check goes on. The page shows its end when the user comes back | In the memory of the run until the check ends, then overwritten | OneRunTest, `a run has the one array of its password, and ends after the array is overwritten and the process is let go`; A5 for the page. T5-RESTORE-PAGE-CONFIRM shows it on the emulator |
| The user taps Cancel with a good backup | The app deletes the unpacked files, or says that some stay | Already overwritten | RestoreRunTest, `a cancel that meets the end of a check deletes the backup, whichever comes first` |
| The process ends during a check, or while a good backup waits | The next start deletes the unpacked files before it opens the database. IF a file stays, THEN each later start and check tries again. The user chooses the backup again. No restore happens, because nothing asked for one. The page does not say that a check was interrupted, see Not proven | Gone with the process | RestoreSwapTaskTest, `a check unpacks a backup into the folder of a restore, which the next start empties` |

**A start that Android makes.** A reminder or the daily photo cleanup can start the app without the user. IF the process lives, THEN that start uses the same composition, no recovery runs, and a good backup goes on waiting (AppCompositionTest, `compose builds Drafts, History, PhotoRun, Properties and CaptureReads without SQL, and the process keeps one Ready composition`). IF the process is new, THEN the last row holds: the recovery deletes the unpacked files. It restores nothing.

## Decisions
- **The picker opens with the page**, as `context/DESIGN.md` says. It does not open if a check runs, a good backup waits, or a problem of the last check stands there. Then the page shows that first.
- **The picker shows files of each type.** Android knows no type for `.mibk`, and providers give different ones. The check finds a file that is no backup.
- **The app does not ask Android to keep the right to the document.** The check reads the document once and copies it.
- **A good backup waits when the user leaves the page.** The unpacked files stay in the private folder of the app until the user cancels, a restore takes them, or the next start of the app empties that folder.
- **The read of a name can take long**, because the provider answers it. The next choice takes its place, so a late name never replaces a later choice. Until the name is there, the page shows the document before it and starts no check, because the check would take that older document (T5-RESTORE-FORM-PICKER, Decisions).
- After Cancel the page asks for the password of the same file again.
- **Back asks before it throws an entry away.** `context/DESIGN.md` puts the unsaved task payload before the way back (Overlay dismissal and interception), and T5-BACKUP-ENTRY-FORM does the same for its two fields. The page uses the same dialog and the same texts. The old draft had no such question.
- **The page Backup asks before it opens this page with a filled entry** (R9 of T5-BACKUP-ENTRY-FORM). No run of that card can show it, because nothing gave the action then. So the rows are here.
- **The entry hides when the window loses the focus, and not only at the pause.** The overview of Android shows the page live and does not pause it, so a shown password stayed readable there (emulator, T5-BACKUP-ENTRY-FORM, commit 74cb399e3). The question before Back takes the focus too. So after Cancel the entry is hidden.
- **One entry in `AppHost.kt`**: `RestoreScreen(services.restoreRun)` and the way back. So T5-RESTORE-PAGE-CONFIRM does not change `AppNavigation.kt`, and in `AppHost.kt` only the arguments of that entry (decision D29).
- **The state Committing shows nothing here.** No button of this card leads to it. Its text comes with T5-RESTORE-PREFLIGHT, which merges later, and T5-RESTORE-PAGE-CONFIRM shows it.
- **The flow checks a file that is no backup**, which it makes itself. So this card does not wait for T5-BACKUP-ACTION, and the check still runs in core.
- **The flow is not in the repository yet** (decision D15 of 2027-01-01, 3.1). The lane runs it from its lane folder, and T5-RESTORE-FLOW brings it with the skill verify-restore and one full selftest. The candidate changes no file of the meta layer, so it needs no selftest run. Only the closing commit moves two Sync lines. Until T5-RESTORE-FLOW is merged, the repository has no repeatable flow for this page.
- `BackupDestination.kt` of T5-BACKUP-ACTION also reads the name of a document. The two reads stay apart: that one also keeps the right to the document, and this page must not.

## Device check
On the emulator only. The one file is `restore-flow.mibk` in `Download`, with the text `no backup`, and the one password is `maple`. No real backup is used.
1. Take the emulator lock `D:/k/emulator.lock`. The driver starts an adb server and an emulator of its own, and it stops while something listens on 5037, 5580 or 5581 (`Get-NetTCPConnection`). IF a server or an emulator of the orchestrating session listens there, THEN the lane checks its command line, ends it by its pid and names it in the report. IF it belongs to anything else, THEN the lane stops and reports. Do not run `adb devices` before the driver: it starts a server.
2. Commit the page. This is the run commit. Build the APK with the `dod_command`.
3. Copy `ui-verify-restore.ps1` and `ui-verify-steps.ps1` of this prototype to one folder in the lane folder. Run the first one with the driver: `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new folder> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow <the copy>`, with a limit of at least 10 min. Record the sha256 of both scripts, the serial, the API level, the APK sha256, each output row and the exit code. The pictures of the page Restore are black, because its window is secure.
   The dump gives the text of a password field also while the page hides it (emulator, T5-BACKUP-ENTRY-FORM, 2027-01-02). So `Drawn`, taken from the flow of that card, reads a picture from the console of the emulator and tells letters from dots.
4. Run the parts 1 to 8 of the main-screen flow in order, as `.claude/skills/verify-main-screen/SKILL.md` describes, and the merged backup flow as `.claude/skills/verify-backup/SKILL.md` describes, on the same APK. Run the backup flow with `-Flow` on a copy of `scripts/ui-verify-backup.ps1` in the lane folder, with `flow-backup.diff` of this prototype put in. It adds two lines and changes none, and the script of the candidate stays as merged.
   - The first line stands before the row `large-end`. It stores the same attempt without an unfinished file, opens the page again and scrolls in small steps. Without it the row fails: at font scale 2 the second button makes the page longer, so at its end the line `The backup was interrupted` is cut.
   - The second line adds the row `large-restore`: at font scale 2 the page scrolls to `Restore encrypted backup`, and the button is not cut.
   - **Each of the two cards brings the first line in its own copy, also the one that merges first**: this card in `flow-backup.diff`, T5-BACKUP-ACTION in its `flow.diff`. The merged script gets it with T5-BACKUP-RESTORE-FLOW. Both lines pass with and without T5-BACKUP-ACTION on master.
5. The driver ends its emulator with each flow. Start the same emulator again on port 5580, with its window, and do the rows of the table by hand, with `-s emulator-5580` in each adb call and the captures outside every checkout.
6. Before the first row, with the app stopped, record the font scale, `cmd uimode night`, the names in `Download`, the number of rows in `property`, `inspection` and `photo` (`run-as nz.myinspection.app sqlite3 databases/myinspection.db`), and the sha256 of each file below `files`. Make the file `restore-flow.mibk` in `Download` again for these rows. IF a file of that name is there, THEN stop and report.
7. After the last row, also after an error, stop the app, enable the picker, put the font scale and the dark mode back, delete `restore-flow.mibk`, and record the same values again. They must be equal. Then start the app once, and look that `no_backup/staging/restore` is empty or absent.

| Row | Steps | Met when |
|---|---|---|
| new activity | Open the picker, set font scale 1.3 with adb, choose the file | The page shows the file and an empty entry |
| recents | Choose the file, type `maple`, tap Show, and open the overview of the apps. Take the picture from the console of the emulator (`adb -s emulator-5580 emu screenrecord screenshot <file>`), because adb gives a black one. Then go back to the app | The card of the app shows no letter of the entry. After the return the page shows `Show` and dots |
| earlier problem | Check the file, so that the page shows its problem. Go Back, and open Restore again | The page shows the problem, `Your data on this device is unchanged` and one button for another backup. No picker opens |
| no picker | Force stop. Disable the picker of Android (`pm disable-user` for its package) and open the page. Enable it again | The page says that Android found no app that can open a file. The app runs on |
| look | Light, dark, and the largest font size, each with the keyboard open | The page scrolls to each control. No text is cut. An adb capture is black, so take it from the emulator window on the computer |

What the lane does when a row fails:
- The cause is in the code of this card: repair it within `allow_paths` and the budget, commit, and run the restore flow and the rows by hand again. IF `AppHost.kt` or `AppNavigation.kt` changed, THEN also the parts 1 to 8 and the backup flow.
- A row leave-asked, leave-kept or leave-discarded fails, and the cause is in `BackupScreen.kt`: stop and report.
- The cause is a step or a wait of the restore flow or of the two lines of `flow-backup.diff`: correct it in the copy, name the change in the evidence, and run the whole flow again. No row is dropped and no check is made weaker. The flow finds the file in the picker by its name, and no run on a device has shown yet that the picker lists it on its first screen.
- A system dialog of the emulator lies over the app: that is no pass. Do it again.
- Another row of a merged flow fails, or the cause is in another file: stop and report.
- The data at the end is not the data at the start: stop and report at once.

## Not proven
- A slow name, and two taps within one frame, on a device. RestoreFormTest covers both rules without Android.
- **While a name is read, the page does not say so.** IF the name never comes, THEN `Check the backup` stays off until the user chooses another document or leaves.
- **The text for an interrupted check.** `context/DESIGN.md` (Restore as a guarded task) asks for a text of its own for an interrupted verification. IF the process ends during a check, THEN the next start deletes the files and the page opens as new. It says nothing about the check. The lane opens a follow-up issue for it.
- A provider that does not answer, on a device. T5-RESTORE-COMMIT and T5-RESTORE-CANCEL-READ test that with threads and without Android.
- A document whose right is gone, on a device. The row gone deletes the document instead. RestoreRunTest shows that a missing document and a refused right have the same problem.
- A real provider except the storage of the emulator.
- A good backup, a wrong password and a check that goes on without the page, on a device. No card before this one makes a backup, and core refuses another file at once. T5-RESTORE-PAGE-CONFIRM checks them.
- What an autofill service does with the entry. Compose marks the field as a password, as in T5-BACKUP-ENTRY-FORM.

## Order
After T5-RESTORE-COMPOSITION, T5-RESTORE-FORM-PICKER, T5-BACKUP-PAGE and T5-BACKUP-ENTRY-FORM.
- It can run beside T5-BACKUP-ACTION, T5-RESTORE-END and T5-RESTORE-PREFLIGHT, which share no file with it. The emulator takes one card at a time.
- IF T5-BACKUP-ACTION merges while this card runs, THEN the lane merges master and repeats the DoD and what the loop asks for. That changes the page Backup, so the restore flow and the backup flow with `flow-backup.diff` run again. The parts 1 to 8 do not, because their files are the same.
- It changes `AppHost.kt` and `AppNavigation.kt`, so it runs beside no other card that does: T3-REPORT-SHEET-SAVE, T3-REPORT-PAGE-ROW, T2-CAP2-UI-CAMERA-RETAKE, T2-CAP2-UI-BACK-ARROW and T5-LOCAL-DATA-ERASURE.

## Drafting evidence
Checked on 2027-01-01 by reading and with `git apply`. The prototype applies on 9863d0fa9 with the candidate of T5-BACKUP-PAGE at 366a422ec and the prototypes of T5-BACKUP-ENTRY-FORM, T5-RESTORE-COMPOSITION, T5-RESTORE-END, T5-BACKUP-ACTION and T5-RESTORE-FORM-PICKER. It does not use anything of T5-RESTORE-END and T5-BACKUP-ACTION. The drafter compiled and ran nothing.
It differs from the prototype of 2026-12-30 in five places: `BackupScreen.kt` is no longer in it, the question before Back is new, the picker and the name go through the guard and the waiting document of T5-RESTORE-FORM-PICKER (two readings of 2027-01-01), the entry hides when the window loses the focus (decision D29 of 2027-01-01, two lines as in commit 74cb399e3), and the state Committing no longer uses a text that only T5-RESTORE-PREFLIGHT brings. With that text this card did not compile on its own.
Runs of 2026-12-30 on cfd35fbc0 with the prototypes of the restore and backup pages up to T5-RESTORE-PAGE-CONFIRM. Their output is on file in `D:/Projects/MyInspection/_local/orch-2026-12-28/next-restore/T5-RESTORE-PAGE-CHOOSE/ev`:
- Gradle: exit code 0 after 1313 s, 106 tests in 27 classes, and the debug app was built. Lint was not in that run.
- RED, the stub of A6, with the Kotlin 2.4.10 compiler and TestNG: the test of A1 failed on an assertion, and so did the test of the class that lists the pages with a bar.
- Mutants: 2 of 2 failed the test of A1.
- The flow ran with the functions of the driver on a simulated app, without the rows leave-asked, leave-kept, leave-discarded, question, kept, discarded and empty: each row was Met. The file also holds runs on wrong versions of that app, and each shown one failed.

The restore flow of this form ran on 2027-01-01 at 14:55Z in the same way, with all its rows: each was Met, also with a keyboard on the screen. 14 wrong apps and 3 apps with a cut line each failed it. One of the 14 keeps the entry shown behind the question, and the flow before decision D29 did not find it. The output is in `ev/flow-sim-4.txt` of the folder that the next lines name. The flow needs a page Restore whose texts and buttons fit on one screen at font scale 1. On a shorter screen it stops with an error.
The backup flow with the two lines ran on a simulated app with both buttons, with and without T5-BACKUP-ACTION: each row was Met. The merged script alone failed at `large-end` with both buttons, and with the longer text of T5-BACKUP-ACTION. The output of all runs is on file in `D:/Projects/AIDLC/_local/orch-2027-01-01/cards-MI/T5-RESTORE-PAGE-CHOOSE/ev/flow-sim-3.txt`. A simulated app says nothing about the real one.

Without a run on file: lint, the question before Back (R9), the lost focus of the window, and the read of the name. The three scripts have no syntax error (the parser of PowerShell 7, 2027-01-02).

## Size estimate
The prototype changes 81 lines by `git diff --numstat`, added/deleted.
- Main source, 80: `RestoreScreen.kt` 75/0, `AppHost.kt` 3/1, `AppNavigation.kt` 1/0.
- Tests, 1: `FieldLedgerNavigationBarTest.kt` 1/0.

The restore flow of the lane folder has 30 lines in two files, and `flow-backup.diff` adds 2 lines to the copy of the backup flow. They do not count here, because they are not in the candidate. They count in T5-RESTORE-FLOW, and the steps and the two lines in T5-BACKUP-RESTORE-FLOW.
The budget of 120 is the stop limit of the owner. The card file does not count. 39 lines are left for a review repair.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports. The split is then: `RestoreScreen.kt` goes first as a card of its own (75 lines and the repair), which no page opens and which needs no emulator. The way to it stays in this card: `AppHost.kt`, `AppNavigation.kt` and the test (6 lines, R1, R10), with all device rows.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, every test of the command passes, lint reports no error and the debug app is built.

## Attempt evidence
Two commits have device runs. Between them only master came in, with T5-RESTORE-END. The code of this card is the same on both.

| Commit | APK sha256 | Runs |
|---|---|---|
| `2ee8df640bb83904cfa9f5fc58642e974383d3f6`, with T5-BACKUP-ACTION and T5-RESTORE-END | `3965b9089c7d6cdd4da72cf7614f52686adb33da47b39806fc1217a588086e80` | Restore flow `restore-3a`, backup flow `backup-3a`, parts 1 to 8 |
| `659b8342e`, with T5-BACKUP-ACTION | `eafb4ff078f91f80e19b077cf96e4bf199e3b46eb9b6c9d03bb48ef90545657e` | Rows by hand `hand-2`, and an earlier restore flow `restore-2c`, exit 0, each row Met |

T5-RESTORE-END changed `MainActivity.kt`, which opens the first page. The rows by hand did not run again after that merge. Decision D41 accepts that, because `RestoreScreen.kt`, `AppHost.kt` and `AppNavigation.kt` are equal on both commits.

Emulator Pixel_6, serial emulator-5580, API 35. The one password typed was `maple`. The one file was `restore-flow.mibk` with the text `no backup`.

| Item | Proof | Result |
|---|---|---|
| A1 | FieldLedgerNavigationBarTest in the DoD; mutants M1 and M2 each fail it | pass |
| A2 | Restore flow `restore-3a` below | exit 0, every row Met |
| A3 | Rows by hand below, and the state before and after them | each Met. One of 110 files is not equal, a marker file of AndroidX. Decision D41 accepts it |
| A4 | Parts 1 to 8, and backup flow `backup-3a` below | exit 0, every row Met |
| A5 | RestoreScreen.kt, AppHost.kt and the table of the guards below | for the reviewer |
| A6 | DoD on the test commit `6d92c74de` | exit 1, 62 tests, 2 failed |
| DoD | `dod_command` on `2ee8df640bb83904cfa9f5fc58642e974383d3f6`, 2027-01-01T18:26:48Z to 18:32:28Z | exit 0, 65 tests, 0 failed, lint and the debug app built |
| A7 | RestoreRunTest and RestoreFormTest in the DoD, files unchanged | pass |
| A8 | StoragePlacesTest in the DoD, file unchanged | pass |

### RED (A6)
The test of A1 failed on its assertion: `expected [Restore] but found []`. The test of the pages with a bar failed too, because the stub showed the bar. The other 60 tests passed.

### Mutants
One Gradle run on `7c50612e8`. The unchanged copy passed.
- M1, the page has the title `Backup`: the test of A1 failed, `expected [Restore] but found [Backup]`.
- M2, the page shows the navigation bar: the test of A1 failed, `Expected value to be false`.

### Guards of the page (A5)
No JVM test drives a composable, so each guard of the page has a device row or is for the reviewer.

| Guard | Shown by |
|---|---|
| The picker opens only if no check, problem or file is on record (`isPickerDue`) | Rows leave-discarded and earlier problem |
| The page closes after a closed picker only if `form.isBlank` | Rows left and earlier problem |
| A late name changes nothing (`form.waiting` as the key, `form.named`) | RestoreFormTest; for the reviewer |
| The entry hides at the pause and at the lost focus | Rows hidden, kept and recents |
| Back asks only with an entry | Rows question and closed |
| The check is off without an entry | Rows file, shown and empty |
| The check is off while a name is read | RestoreFormTest for `form.check`; the state of the button is for the reviewer |
| A closed page loses its state also after a stop of the activity (the second `removeState` in AppHost.kt) | Rows file and discarded; the run `restore-1a` without it failed |
| `onClose` closes only this page (`navigation.top.page == page`) | For the reviewer; two calls within one frame have no run |

### The fault that the first run found
The first run of the restore flow, `restore-1a` on `969dfb4e9` (APK sha256 `c37cd7058034a66dbd2f0f53a6fc34339fa5d16ec795fdfdcc77b332807d0b38`), ended with exit 1 after the row left. The page Restore opened the second time without its picker.
- Cause: `AppHost` drops the saved state of a closed page with `removeState`. In Compose 1.11.4 a stop of the activity, here under the picker, writes the state of the showing page into the saved states. One `removeState` of a showing page drops its registry and leaves that entry. So the closed page opened again with its old state. By reading, this held for each page of the app.
- Repair: `AppHost` calls `removeState` two times. The second call drops the entry.
- No JVM test fails without the repair. The line is in a local function of the composable `AppHost`, and the tests of this module drive no composable. The restore flow failed without it, and `restore-2c` and `restore-3a` passed with it.

### Restore flow (A2)
Run `restore-3a`, 2027-01-01T18:50:03Z to 2027-01-01T18:56:31Z, driver exit 0, APK sha256 `3965b9089c7d6cdd4da72cf7614f52686adb33da47b39806fc1217a588086e80`, last line of the driver `job: 0 left`.
`ui-verify-restore.ps1` sha256 `47bfd46cea10e9937acdb3b952947c3805d6f160eb5863f7f33e71a6e0f810ae`, `ui-verify-steps.ps1` sha256 `2fd9af12cd1a4f89d44a8778265d923f94c57fecc3dc26bec9de2dd333c291e3`.
The draft of the first script had the sha256 `6823834313c4054e4d69e104eacc81c62a78197cdcc6ec86c371c62916bf0c3b`. Changed steps:
- `Pick`: the picker of Android can open in the folder of an earlier save. IF the picker does not list the file, THEN `Pick` goes to Downloads.

Adb pictures of the page Restore, and of the page Backup with its password form, are black, because the window is secure. So several pictures have the same sha256. The rows read the texts and states of the page, and `Drawn` reads the console of the emulator.

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| leave-asked | above:Discard the password?|The password that you entered on this page will be lost., seen:The password that you entered on this page will be lost., seen:Cancel, seen:Discard password, no:maple | above:Discard the password?|The password that you entered on this page will be lost.=True, seen:The password that you entered on this page will be lost.=True, seen:Cancel=True, seen:Discard password=True, no:maple=True | leave-asked.png sha256 `490b15543b04cd71ace4459a135c73211f0e589343530a8e3600e255c6704862` | Met |
| leave-kept | seen:maple, no:Discard | seen:maple=True, no:Discard=True | leave-kept.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| leave-discarded | no:Restore encrypted backup, no:Discard, no:Last verified backup | no:Restore encrypted backup=True, no:Discard=True, no:Last verified backup=True | leave-discarded.png sha256 `09f29ced471645a50312fc249d55a4421998c3c3e00fb4d128f436c18d2b8775` | Met |
| left | above:Backups are encrypted|Restore encrypted backup, seen:Restore encrypted backup, no:Choose a backup, no:Repeat the password, no:Schedule | above:Backups are encrypted|Restore encrypted backup=True, seen:Restore encrypted backup=True, no:Choose a backup=True, no:Repeat the password=True, no:Schedule=True | left.png sha256 `b48ac478421e8bc4388aad5bcb4b19389923126e91f9544ff023d9a7be2021e3` | Met |
| file | above:File: restore-flow.mibk|Backup password, above:Backup password|Show, above:Show|Check the backup, above:Check the backup|Choose another backup, seen:Choose another backup, off:Check the backup, no:Last verified backup, no:Schedule | above:File: restore-flow.mibk|Backup password=True, above:Backup password|Show=True, above:Show|Check the backup=True, above:Check the backup|Choose another backup=True, seen:Choose another backup=True, off:Check the backup=True, no:Last verified backup=True, no:Schedule=True | file.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| shown | above:maple|Hide, seen:maple, seen:Hide, seen:Check the backup, on:Check the backup | above:maple|Hide=True, seen:maple=True, seen:Hide=True, seen:Check the backup=True, on:Check the backup=True | shown.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| hidden | seen:maple, seen:Show, no:Hide, on:Check the backup | seen:maple=True, seen:Show=True, no:Hide=True, on:Check the backup=True | hidden.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| question | above:Discard the password?|The password that you entered on this page will be lost., seen:The password that you entered on this page will be lost., seen:Cancel, seen:Discard password, no:maple | above:Discard the password?|The password that you entered on this page will be lost.=True, seen:The password that you entered on this page will be lost.=True, seen:Cancel=True, seen:Discard password=True, no:maple=True | question.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| kept | seen:Show, no:Hide, seen:Check the backup, on:Check the backup, no:Discard | seen:Show=True, no:Hide=True, seen:Check the backup=True, on:Check the backup=True, no:Discard=True | kept.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| discarded | seen:Restore encrypted backup, no:Backup password | seen:Restore encrypted backup=True, no:Backup password=True | discarded.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| empty | seen:Hide, seen:Check the backup, off:Check the backup, no:maple | seen:Hide=True, seen:Check the backup=True, off:Check the backup=True, no:maple=True | empty.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| refused | above:This backup version or scope is not supported, or the file is not a backup|Your data on this device is unchanged, above:Your data on this device is unchanged|Choose another backup, seen:Choose another backup, no:Backup password | above:This backup version or scope is not supported, or the file is not a backup|Your data on this device is unchanged=True, above:Your data on this device is unchanged|Choose another backup=True, seen:Choose another backup=True, no:Backup password=True | refused.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| negative | above:Your data on this device is unchanged|This backup version must exit 1 | exit 1, ASSERT FALSE above:Your data on this device is unchanged|This backup version | negative.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| again | seen:File: restore-flow.mibk, off:Check the backup, no:This backup version | seen:File: restore-flow.mibk=True, off:Check the backup=True, no:This backup version=True | again.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| gone | above:Backup provider unavailable|Your data on this device is unchanged, above:Your data on this device is unchanged|File: restore-flow.mibk, above:File: restore-flow.mibk|Try again, off:Try again, on:Choose another backup | above:Backup provider unavailable|Your data on this device is unchanged=True, above:Your data on this device is unchanged|File: restore-flow.mibk=True, above:File: restore-flow.mibk|Try again=True, off:Try again=True, on:Choose another backup=True | gone.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| closed | seen:Restore encrypted backup, no:Backup password | seen:Restore encrypted backup=True, no:Backup password=True | closed.png sha256 `ee941b2f42a2d4d6a3109be00a7f14d0b661725a36950a51fc29513a55f58a57` | Met |
| video | finished file that lasts to the closed tap (310.1 s) | 316.6 s, recorder at closed alive, at the end gone, error:  | video.mp4 sha256 `551ea001bb7cafb5603be3adac407a5cb0a920c8c7edab3ba183da5bd2ae4ca5` | Met |

Checks between the rows, in their order:
- secure windows of the app: 2 of 2
- secure windows of the app: 2 of 2
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 1 of 1
- the entry is drawn as letters, 44 px high, drawn-letters.png sha256 3c2622bae60972144ece093959982b72f306ff0903f96f9677de62df3f6f884f
- the entry is drawn as dots, 9 px high, drawn-dots.png sha256 c32d3e121b7f9dd8ba1742291e970c74abcae59fbb32ac68f3d29cc0234f8d18
- secure windows of the app: 2 of 2
- secure windows of the app: 2 of 2
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1

### Rows by hand (A3)
APK of `659b8342e`, sha256 `eafb4ff078f91f80e19b077cf96e4bf199e3b46eb9b6c9d03bb48ef90545657e`.
One run `hand-2`, 2027-01-01T17:03:21Z to 17:13:34Z, on the emulator with its window. Each picture comes from the console of the emulator, because adb gives a black one.

| Row | Observed | Capture | Result |
|---|---|---|---|
| new activity | The font scale went to 1.3 with the picker open. After the choice the page shows `File: restore-flow.mibk`, an empty entry, and Check the backup off. The process is the same | hand-2/newact.png sha256 `386d02ef5113fc72b12d7e67eeb18bd7f5dcc957f1685a39fe805a2a2037e8ef` | Met |
| recents | Before: letters. In the overview, after 1 s and after 4 s, the card of the app shows five dots and Show. After the return the page shows Show, and `Drawn` reads dots, 9 px high | hand-2/recents-before.png sha256 `c22e3fe596e635cea41e2dd7c0a9d54fd2a2d700a76e8e9627c28d319a560745`; hand-2/recents-1s.png sha256 `5ee39ef74cee1bd88c16665838a6434f12f4c9a6c3ffb2c1d786d041ca57c3fa`; hand-2/recents.png sha256 `5ee39ef74cee1bd88c16665838a6434f12f4c9a6c3ffb2c1d786d041ca57c3fa`; hand-2/recents-return.png sha256 `917be22437021fd656f9de8e42b57f6cf0105b360284a7b9460da82d5e381bf2` | Met |
| earlier problem | After Back and a new open, the page shows the problem, `Your data on this device is unchanged` and one button, `Choose another backup`. No picker opened. Added step: that button opens the picker, and after Back in the picker the page stays with its problem | hand-2/earlier.png sha256 `0e07c06130c6e80da3c18d869d941ba335f1254a4e4ec51c11832a6ea8f16e58` | Met |
| no picker | The page shows `Android found no app that can open a file` and `Choose a backup`, also after a second tap. The process is the same. With the picker on again, a tap opens it | hand-2/nopicker.png sha256 `9e44641fe6b07baea6fdc127acb2c7a37c8f9003ca35a3f73586480a983ccb34` | Met |
| look, light | Keyboard open. File name, entry, Show, Check the backup and Choose another backup are each whole. The problem, the sentence on the data and the button are whole | hand-2/light-file.png sha256 `ff0c95651d0d41f6ab9488c071cd76050b41bc31866aed94d260b9c2e40e888e`; hand-2/light-show.png sha256 `d04e0f546ec61397920eb0c865379071aff4442ffee4ad625406fbb163ee6a53`; hand-2/light-problem.png sha256 `9eab2bde80e97ff58b9a4a8a09848d8a871817c747d774c3fedb9235e90d4457` | Met |
| look, dark | The same | hand-2/dark-file.png sha256 `debefe5cb4d5d93815b3d75c691cc66db3d1e59602bfb9d09ab83333ac7a2b70`; hand-2/dark-show.png sha256 `f23883ff955699d41649026f1603ea249507539fc73d586e0cfa86b30a2ef2aa`; hand-2/dark-problem.png sha256 `74a79147730523e6fab28591fcd160c7ac479649c19a762f8de32db7fe439631` | Met |
| look, font scale 2.0 | The same. All controls fit above the keyboard, so the page did not have to scroll | hand-2/large-file.png sha256 `2785b72d0a39b3563a4e4102092504e601368537318b680c525d06718ccccf8c`; hand-2/large-check.png sha256 `2785b72d0a39b3563a4e4102092504e601368537318b680c525d06718ccccf8c`; hand-2/large-problem.png sha256 `0e3df70dc1db9520a1f6e225951a1b20f1130a6fb8486baa512978dede7be776` | Met |

State before the first row and after the last row:

| Value | Before | After |
|---|---|---|
| Font scale, dark mode | 1.0, no | 1.0, no |
| Names in Download | inspection-skeleton.pdf | inspection-skeleton.pdf |
| Rows in property, inspection, photo | 46, 18, 106 | 46, 18, 106 |
| Files below `files` | 110 | 110, of which 109 have the same sha256 |
| sha256 of the sorted list of the files | `f6eba649923c0da5b8962072389093842d8e187ad810c556183f59401d571c27` | `90cf3f8c66d5c7ab0438f89b07e08a6d9a25998a4fc3ffd128e7969446da2348` |
| `no_backup/staging/restore` after a start | not read | absent |

**One file is not equal: `files/profileInstalled`.** The step `end` of the script ended with exit 1 (`as before: False`) for this file alone. Step 7 asks for equal values. Decision D41 accepts this one, because the file holds no data of the user.
`ProfileVerifier` of androidx.profileinstaller 1.4.0 writes its 24 bytes: a version, a result code, the install time of the app, and the size of the profile that the Android runtime keeps. Only that size changed, from 22413 to 22554, when the runtime wrote its profile during the rows.
Its sha256 went from `b6fda4324dee9b6406678b5a66ccbfe216240e851678701fa44eaf66a5a54d03` to `8ba93b1cd84e7f9663a06f6bd9e0f1f68a145a9702925cb7eda49941fac20e50`. The list of before with only this hash replaced gives the digest of after. So the other 109 files, with all photos and reports, are equal.
An earlier run `hand-1` of the same rows does not count. Its first state was taken before the first start after the install, and its last row was cut off by the step that ends a run.

### Parts 1 to 8 of the main-screen flow (A4)
One chain on the APK of `2ee8df640bb83904cfa9f5fc58642e974383d3f6`, sha256 `3965b9089c7d6cdd4da72cf7614f52686adb33da47b39806fc1217a588086e80`.
Earlier runs on `659b8342e` and `2ee8df640` do not count. None of them shows a fault of the app:
- `part7-2a` on `659b8342e`, exit 2: each row of the page was Met, but it has no video, because adb did not reach its own server when the recorder started (error 10060).
- `part7-3a` on `2ee8df640`, exit 1: part 7 continues the inspection that part 6 left just before, and the lane ran it alone.
- `part3-4a` on `2ee8df640`, exit 1: adb lost its server again while the script typed an address.

| Part | Run | Time | Driver | Result |
|---|---|---|---|---|
| 1 | part1-5a | 2027-01-01T19:09:37Z to 2027-01-01T19:13:17Z | exit 0, 16 rows: root, schedule, settings, quality-Low, left-Low, quality-High, left-High, demo, back, base, visible, step-1, negative, step-2, step-3, video | each Met, job: 0 left |
| 2 | part2-5a | 2027-01-01T19:13:18Z to 2027-01-01T19:17:04Z | exit 0, 13 rows: form, invalid, ask, again, dialog, large, saved, hub, list, schedule-row, opened, returned, video | each Met, job: 0 left |
| 3 | part3-5a | 2027-01-01T19:17:04Z to 2027-01-01T19:21:40Z | exit 0, 6 rows: setup, leave, capture, draft, list, video | each Met, job: 0 left |
| 4 | part4-5a | 2027-01-01T19:21:41Z to 2027-01-01T19:25:02Z | exit 0, 10 rows: resume, room, ok, sheet, closed, fair, typed, kept, left, video | each Met, job: 0 left |
| 5 | part5-5a | 2027-01-01T19:25:02Z to 2027-01-01T19:28:51Z | exit 0, 7 rows: phrases, wear, undone, place, restored, end, video | each Met, job: 0 left |
| 6 | part6-5a | 2027-01-01T19:28:51Z to 2027-01-01T19:33:35Z | exit 0, 8 rows: needed, room-photo, used, scrolled, given-up, item-photo, left, video | each Met, job: 0 left |
| 7 | part7-5a | 2027-01-01T19:33:35Z to 2027-01-01T19:41:08Z | exit 0, 9 rows: dock, review, back, end, far, fix, first, left, video | each Met, job: 0 left |
| 8 | part8-5a | 2027-01-01T19:41:09Z to 2027-01-01T19:46:29Z | exit 0, 16 rows: ready, ask, cancelled, finished, report, boundary, agreed, open, other, property, sheet, kept, ways, share, closed, video | each Met, job: 0 left |

### Backup flow (A4)
Run `backup-3a`, 2027-01-01T18:47:01Z to 2027-01-01T18:50:03Z, driver exit 0, same APK as the restore flow, last line of the driver `job: 0 left`.
The copy has the sha256 `f8cfaee54830370d63a2583f49032bf37da791f0d66bf6387fa7dc3c301b7dfd`. The merged script has `60b5b46d691b9cde5c59388949fd29e3e6bdc48d8d577a6f2748f4e099ad784e`. The comparison shows two added lines, and no changed or removed line.

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| settings | above:Backup|Photo quality, seen:Backup, once:Properties, once:Schedule, no:Latest attempt | above:Backup|Photo quality=True, seen:Backup=True, once:Properties=True, once:Schedule=True, no:Latest attempt=True | settings.png sha256 `8092b636856ac15dce9d4dbe3b6d91588469cb469d2585ebe18a4c2509e23dcd` | Met |
| backup | seen:Backup, above:Last verified backup|No verified backup yet, above:No verified backup yet|Latest attempt, above:Latest attempt|No record of a backup attempt, above:No record of a backup attempt|What a backup holds, seen:Includes all app data and media, seen:Settings and report PDFs are not in the backup, seen:Backups are encrypted, no:Couldn, no:Schedule, no:Photo quality | seen:Backup=True, above:Last verified backup|No verified backup yet=True, above:No verified backup yet|Latest attempt=True, above:Latest attempt|No record of a backup attempt=True, above:No record of a backup attempt|What a backup holds=True, seen:Includes all app data and media=True, seen:Settings and report PDFs are not in the backup=True, seen:Backups are encrypted=True, no:Couldn=True, no:Schedule=True, no:Photo quality=True | backup.png sha256 `6df1e56973a84ae2c5ba3be3e087951abd36e55027fc06ea33d5f9c90b9cbfa3` | Met |
| negative | above:Latest attempt|Last verified backup must exit 1 | exit 1, ASSERT FALSE above:Latest attempt|Last verified backup | negative.png sha256 `46b6684f717eb77f1208ac3575c1f260d1e8e172d13023af6420176aa27d6e3f` | Met |
| left-backup | once:Backup, once:Photo quality, once:Schedule, no:Latest attempt | once:Backup=True, once:Photo quality=True, once:Schedule=True, no:Latest attempt=True | left-backup.png sha256 `3ad473d39e870ca39f4d2fe97b56feb2fc960efef868b3b847bc512c85a67fb2` | Met |
| interrupted | above:Last verified backup|No verified backup yet, above:Latest attempt|The backup was interrupted, above:The backup was interrupted|Started 29 December 2026, 21:05, seen:The app could not confirm that a.mibk is a complete backup, no:No record, no:Couldn | above:Last verified backup|No verified backup yet=True, above:Latest attempt|The backup was interrupted=True, above:The backup was interrupted|Started 29 December 2026, 21:05=True, seen:The app could not confirm that a.mibk is a complete backup=True, no:No record=True, no:Couldn=True | interrupted.png sha256 `b3d5c62be937d2e673ef50f8248fe7430cd9d4c437ae82b4b646739ffe7edb11` | Met |
| large | seen:Backup, above:Last verified backup|No verified backup yet | seen:Backup=True, above:Last verified backup|No verified backup yet=True | large.png sha256 `79911fe41251b77f97b4935d23c22790d04ee1c60bb6b124753110da64ab248b` | Met |
| large-end | seen:Backups are encrypted, no:Couldn | seen:Backups are encrypted=True, no:Couldn=True | large-end.png sha256 `c8bc9cde7dead114b4f5e7db7ea342e0b4b1f0fb1080eb4de2b96e0a697e19f9` | Met |
| large-restore | above:Backups are encrypted|Restore encrypted backup, seen:Restore encrypted backup | above:Backups are encrypted|Restore encrypted backup=True, seen:Restore encrypted backup=True | large-restore.png sha256 `09ec7ceb5cb6fda8065998c9504290f20648273d5fdfaabb03f88efff7ad710a` | Met |
| returned | once:Backup, once:Photo quality, once:Schedule, no:Latest attempt | once:Backup=True, once:Photo quality=True, once:Schedule=True, no:Latest attempt=True | returned.png sha256 `42bd1cd568894c11922274e6564b37511ee41b180abf5439a5a49451626e4e46` | Met |
| video | finished file that lasts to the returned tap (114.5 s) | 120.3 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `6f310cdaa58656ec488d70e63f45a10912dbc23ac7464475c29a84e3f6e70e2a` | Met |

### Third reading before the run
An independent reading of the card and the prototype (2027-01-01 15:12Z) agreed. It compiled the prototype on 9fde53400, and 15 of 15 tests of the form, the run and the navigation passed. It ran no lint, Gradle or emulator. The page differs from that prototype in one import and the line that uses it. The repair in AppHost.kt came after that reading.

### Follow-up
Issue 1008: the page does not say that a check was interrupted.
