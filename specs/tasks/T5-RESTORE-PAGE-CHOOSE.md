---
id: T5-RESTORE-PAGE-CHOOSE
title: In a debug build the user chooses a backup, enters its password and lets the app check it
status: merged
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
