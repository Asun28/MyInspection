---
id: T5-BACKUP-ACTION
title: In a debug build, the user chooses a destination, and the page shows the phases of the backup and its result with one next step
status: todo
depends_on: [T5-BACKUP-ENTRY-FORM, T5-BACKUP-DESTINATION]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupDestination.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupEntryForm.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupHealth.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupTexts.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupDestinationTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupHealthTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupTextsTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/StoragePlacesTest.kt
  - .claude/skills/verify-backup/SKILL.md
  - specs/tasks/T5-BACKUP-ACTION.md
plan_ref: plans/backup-page.md
sweep: "git grep -n 'backupRun\\|BackupRun(\\|CreateDocument\\|takePersistableUriPermission\\|StartProblem' -- android/app/src on c955be365: AppComposition.kt:49 makes the run through BackupComposition.kt:15, AppServices holds it, and AppHost.kt:122 gives it to BackupScreen. Only the debug probe BackupProbeActivity.kt calls BackupRun.start. SkeletonScreen.kt:60 has the one picker for a new document. Only the debug class SafProbe keeps the right to an address. StartProblem has three values, and only BackupDestination.kt, BackupTexts.kt and BackupDestinationTest.kt name them. Only BackupScreen of T5-BACKUP-ENTRY-FORM calls BackupEntryForm. git grep -n 'unfinished(' -- android on d71318e0e: only BackupHealth.kt:45 calls BackupTexts.unfinished, and BackupHealthTest.kt and BackupTextsTest.kt test it."
requirements:
  - R1. WHEN the user taps Choose destination with two equal entries, the app shall open the picker of Android for one new document, with the file name of T5-BACKUP-DESTINATION. From the tap until its answer started a backup, was refused or was none, a further tap shall open no second picker.
  - R2. IF an entry is missing or the entries differ, THEN the page shall say so below that field and open no picker.
  - R3. WHEN the picker gives a document and the form has a password, the app shall start one backup in it and close the form. The backup shall go on when the user leaves the page or the app.
  - R4. IF startBackup gives a StartProblem, THEN the page shall show BackupTexts.start of it, name the new file with BackupTexts.unused, and show the form.
  - R5. WHILE a backup runs, the page shall show its phase and no action for a backup. After its end it shall show the result and one such action, which is the recovery of BackupTexts after a failure. The button Try again of T5-BACKUP-PAGE, which reads the last backup again after a failed read, is no action for a backup and stays.
  - R6. WHEN the user closes the picker without a document, both entries shall stay, hidden.
  - R7. IF Android has no app that makes a new file, THEN the page shall say so and stay open with both entries.
  - R8. IF the chosen document has content, THEN the app shall not change it, and the page shall say so.
  - R9. IF the app does not know the end of an attempt (INTERRUPTED or UNEXPECTED) and the attempt tried to write, THEN the page shall tell the user to keep the file until a new backup is verified, and not that the user can delete it.
forbid:
  - A delete or a rename of a document by the app
  - A start of a second backup, a cancel, or a start without a tap of the user
  - A change to AppHost.kt, AppNavigation.kt, a file under scripts/ or another skill
  - A change to context/DESIGN.md, to a frozen path or to core, a new dependency or a new permission in a manifest
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The evidence with a USB drive, a cloud provider, a full drive and a removed access: T5-BACKUP-DEVICE-ROUND"
  - "The row Backup in a release: T5-BACKUP-IN-RELEASE"
  - "The folder of an automatic backup: T5-BACKUP-IO"
  - "The new rows in scripts/ui-verify-backup.ps1: T5-BACKUP-RESTORE-FLOW"
acceptance:
  - "A1 [R5] BackupHealthTest, the page has one action, and none while a backup runs; and the latest attempt shows its phase while it runs, and then its end and what stays (dod)."
  - "A2 [R3] StoragePlacesTest: BackupDestinationKt keeps the right to the chosen document, and no other new class keeps data (dod)."
  - "A3 [R1][R2][R3][R5][R9] Attempt evidence holds one run on the candidate APK with the flow of this card, started from the lane folder: exit 0, every row Met, with the new rows form-asked, verified, interrupted-action and large-keep, and the check of the database. With exit 0 the flow found the folders shared_prefs and databases, the font scale and the files in Download as before. It holds the sha256 of the script and its comparison with the script of T5-BACKUP-ENTRY-FORM, which shows only added lines. It also quotes in full the added line that stands before the row large-end, because the new line of the skill points to it (reviewer-verified against the diff)."
  - "A4 [R2][R3][R4][R6][R7][R8] Attempt evidence holds the rows by hand of section Device check, each Met (reviewer-verified against the diff)."
  - "A5 [R1][R3][R4] The page starts a backup only through startBackup, with the document of the answer. Each launch and each answer goes through OnePicker. An answer also takes the guard, because a new activity has a new one. The read of its name runs off the main thread (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, the old text of BackupTexts.unused, BackupTexts.unfinished with its new parameter and its old text, the constant CHOOSE, an action of BackupHealth that is always null, NO_PICKER with an empty text, and a stub of OnePicker that always launches. Both tests of A1, the test of A7, the test of A10 and the first test of A11 fail on an assertion, and StoragePlacesTest fails because its new line has no place in the code."
  - "A7 [R7] BackupDestinationTest, a start gives the password once, and each refusal has its reason and its text: the missing app has its own text (dod)."
  - "A8 scripts/selftest.ps1 -Only 1,7 passes on the candidate. Attempt evidence holds the command and the result lines."
  - "A9 [R8] DocumentStoreTest, a document with content is not changed, also if its close fails (dod)."
  - "A10 [R1] BackupDestinationTest, one tap opens one picker until its answer is handled (dod)."
  - "A11 [R9] BackupTextsTest, each phase has the word of the design, and what stays is named; and BackupHealthTest, the latest attempt shows its phase while it runs, and then its end and what stays: for each outcome the page says keep or delete as R9 asks (dod)."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*" --tests "nz.myinspection.app.export.backup.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: Every test of the command passes, lint reports no error and the debug app is built. The DoD drives no composable and no picker, A3 to A5 cover that. With the test commit of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - an action while a backup runs; the action after a failure is not its recovery; no action after a verified backup; no action before the first backup (A1); the missing app has the text of another refusal (A7); a tap before the answer opens a second picker, a tap after the answer opens none, a launch that failed blocks the next tap (A10); after INTERRUPTED, or after UNEXPECTED, the page says that the user can delete the file, and after a known end it says to keep it (A11)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-backup/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T5-BACKUP-ACTION

## Deliverable
The first backup that a user starts, in a debug build: password, picker, phases, result. The code for the run, the texts and the refusals exists. This card connects them.

## Texts
`Choose destination`, `Back up now`, `Try again` and `Choose another folder` are texts of `context/DESIGN.md`.
One text is new: `No backup started. Android found no app that can make a new file`. It was decided on 2026-12-29 under a delegation of the owner.
One text of T5-BACKUP-DESTINATION changes, decided on 2027-01-01 under the same delegation. The owner has not seen it yet. Old: `The app has no record of writing to {name}. If that file is empty, you can delete it`. New: `The app has no record that this attempt wrote to {name}. If that file is empty, you can delete it`. The old text is false if the user picks an older backup of the app and the start is refused, or the run fails before it looks at the file.
One more text changes, only for an attempt whose end the app does not know (INTERRUPTED, UNEXPECTED). It was decided on 2027-01-01 under the same delegation (D27), and the owner has not seen it yet. The first two sentences stay: `The app could not confirm that {name} is a complete backup. It does not delete the file`. The third one was `Delete it yourself if you do not need it` and is now `Keep the file until a new backup is verified, because it can be your last good backup`. After a known failure the third sentence stays as it was.
IF the owner changes a word later, THEN a small card changes `BackupTexts.kt`.

## The data of the user when a step fails
A backup reads a private copy of the database and the photo files. It changes no record and no photo of the app, except that a verified backup gets a receipt. So in each row the data in the app is unchanged. What can be lost is the typed password, a backup that the user counts on, or an older file that the user picks by mistake.

| What fails | The file, the password and the last verified backup | Test |
|---|---|---|
| Android has no app that makes a file | No file. Both entries stay | BackupDestinationTest, `a start gives the password once, and each refusal has its reason and its text`, for the text; row no picker |
| The user closes the picker without a file | No file. Both entries stay, hidden | None on the JVM, because the picker is an app of Android; row no document |
| Android makes the activity or the process again while the picker is open | Nothing starts. The entries are gone. The new file stays empty, and the page names it | The test of the first row, for a form without a password; row new activity |
| The folder is one that Android deletes with the app | Nothing starts. The entries stay. The new file stays empty, and the page names it | The test of the first row, and `only an address that is known to name an outer folder of the app is refused`; row app folder |
| The user picks a file with content, for example an older backup | The app looks for content, writes nothing and never calls the file unfinished. The password is overwritten. IF the start is refused or the run fails before that look, THEN the page says only that this attempt has no record of a write | DocumentStoreTest, `a document with content is not changed, also if its close fails`; BackupRunRecordTest, `an older backup that the user picked is never named as unfinished`; row older backup |
| The user leaves the page, or Android makes the activity again, while the app reads the name of the new file | Nothing starts. The entries are gone. The new file stays empty, and no text names it | None. It needs a page and a provider that answers slowly. A5, by reading |
| Another backup has not ended, also for a moment after its result shows | The new password is overwritten, and the one of the other run is not. The new file stays empty, and the page names it | OneRunTest, `a start beside a run closes its own password and not the one of the run`; BackupRunTest, `a second start changes no state` |
| A second tap before the answer is handled, also while the app reads the name of the new file | No second picker opens | The test of A10; A5, by reading |
| The open or a write fails: no access, a full drive, a provider that does not answer | The file is not complete, and the page says so if the app tried to write. The app never deletes it. The password is overwritten. The last verified backup stays on record | DocumentBackupTest, `only a document that the run tried to write is called unfinished`; BackupRunTest, `each end says why, and what stays of this backup or of the one before it`; BackupRunRecordTest, `a verified backup stores its details, and a failed one after it keeps them`; OneRunTest, `a run that fails at any point closes its password, ends once and lets a new one start` |
| The archive reads back changed | The same, and the backup gets no receipt | FullBackupTest, `an archive that reads back changed, a second run and a retired assembly give no receipt` |
| The process ends during a run | The file is not complete, not checked, or whole with its receipt stored. The next start shows `The backup was interrupted`. IF the app had stored that it opens the file for writing, THEN the page tells the user to keep the file until a new backup is verified. If not, it says only that it has no record of a write. IF the start of the attempt could not be stored, for example on a full phone, THEN it shows the attempt before it and does not name the new file. The password was only in memory. The next start, also one that Android makes, deletes the private copy in `staging/backup` | BackupRunRecordTest, `a new process reads how the latest attempt ended, or what a killed run left`, for the record; the tests of A11, for the text; RestoreSwapTaskTest, `a backup works on the database and the photos of the app, in a folder that the next start empties`; row leave |
| The end of the attempt or the details of a verified backup cannot be stored | The backup and its receipt stand. This process shows the true end. The next start can say `The backup was interrupted`, although the file is the last verified backup. It tells the user to keep the file until a new backup is verified. `Last verified backup` still shows its time, but can lack the file name and the number of inspections | The tests of A11, for the text. BackupRun does not read the result of these two writes, see Not proven |
| The private copy cannot be deleted after a run | The page says so. The next backup and each new process try again | FullBackupTest, `a file that stays is reported beside the result, and it stops the next backup`; RestoreRequestTest, `each start deletes the leftovers of a restore and of a backup, and nothing beside them` |

**A start that Android makes.** A reminder or the daily photo cleanup can start the app without the user. While a backup runs, the process lives, so that start uses the same composition and no recovery runs. The photo cleanup changes nothing until the archive is written, and it asks for another run (PhotoCleanupDuringBackupTest, `until the archive is written a cleanup changes nothing and asks for another run, and the read-back does not hold it`). In a new process the recovery runs first. It deletes the private copy and never touches the file of the user. No such start begins a backup.

## Decisions
- **The password comes first, then the picker.** That is the order of `context/DESIGN.md`. The entries stay in the form while the picker is open, hidden, and the window of the form is secure.
- **The button Choose destination opens a picker for one new document.** `context/DESIGN.md` says that a manual backup writes one new file that the user names in the picker, and the owner ruled it (`plans/backup-page.md`, point 5).
- **The app keeps the right to the document.** The answer of a picker gives a right that can end with the activity. A backup reads its file again after the write, maybe when the user has closed the app. So the app asks Android to keep the right. A provider need not offer that, and the backup then starts all the same.
- This is a right to the one file that the user chose. It is no permission of the app, and no manifest changes. The erasure of all local data takes it away, because Android removes the rights to documents then (`plans/local-data-erasure.md`, What the call does).
- The app does not give the right back. Android keeps 512 of them for each app and drops the oldest (`UriGrantsManagerService.java`, Android 14).
- **IF Android made the activity again while the picker was open, THEN the entries are gone.** The answer still arrives. The page opens the empty form, says that no backup started, and names the empty file.
- **IF a start is refused just after an end, THEN the page says that no backup started.** It never shows a phase for it, because only the state of the run gives a phase.
- After a failure the one button has the text of the recovery. It opens the form, because the password is gone after each run.
- **`BackupScreen` has the run and the status already** (T5-BACKUP-PAGE). So this card connects the picker and the start inside the feature, and `AppHost.kt` stays as it is.
- **One tap opens one picker.** `OnePicker` holds that from the tap until the answer is handled. Without it a second answer puts the form and a false text over the result of the run. IF a provider does not answer for the name, THEN the button does nothing until the user leaves the page and comes back. Nothing has started then.
- **The page does not guess that an interrupted backup is verified** (D27). A receipt holds an address and two times. A stored attempt holds its start and a file name. Only the details of the backup tie the two, and they are missing in the same cases. A rule on the times can call a part of a file verified: the process ends while one backup writes, and the next backup is verified but cannot store its attempt. So the page gives advice that is right in both cases. The app deletes nothing.
- **A missing picker does not end the app.** Android then throws at the launch. The page says so, and the entries stay.
- The type of the document is `application/octet-stream`. With it Android adds no other ending to the name (`FileUtils.splitFileName`).
- **The new rows of the flow are not in the repository yet** (decision D15 of 2027-01-01, 3.1). Each card of the two pages runs its rows from the lane folder, and T5-BACKUP-RESTORE-FLOW brings all rows with one full selftest. Until then the repository has no repeatable flow for the start of a backup.

## Rows that wait for T5-BACKUP-RESTORE-FLOW
| New row | What it shows |
|---|---|
| form-asked | Choose destination without entries opens no picker and says `Enter a password` |
| verified | After Save in the picker the page shows `Encrypted backup verified`, the new last backup with its file name, and `Back up now`. The database holds one more verified backup, and the window is not secure |
| interrupted-action | After an interrupted attempt the page tells the user to keep the file, with the whole text of R9 for `a.mibk`, and not to delete it. The one action is `Try again` |
| large-keep | At font scale 2 that whole text and `Try again` are on one screen |

No row of the older flow changes. One added line stands before `large-end`. It stores the same attempt without an unfinished file, opens the page again and scrolls in small steps. At font scale 2 the text of R9 takes two lines more than the old text, by calculation 238 px. The row `large-end` has only 92 px to spare (picture of T5-BACKUP-ENTRY-FORM, 2027-01-02). So with that text no place of the page shows both lines that the row compares.
That is a limit of this row and no fault of the page. At font scale 2 a page may scroll, if each text is whole and each button can be reached. The row `large-keep` shows that for the advice and its button.
**After this card the merged script stops at `large-end` without that line.** IF a card runs the merged backup flow before T5-BACKUP-RESTORE-FLOW is merged, THEN it runs a copy with that line. A shorter text would not save the row: T5-RESTORE-PAGE-CHOOSE puts a second button on the page, and the merged script then stops at `large-end` with the old text too.
The skill says this. Its new line in `proto.diff` is older and names only two of the four rows. So the lane puts this line in its place, in the commit of the code:

```text
Of the start of a backup: the rows `form-asked`, `verified`, `interrupted-action` and `large-keep` wait for T5-BACKUP-RESTORE-FLOW. Until then one run of them is in the Attempt evidence of `specs/tasks/T5-BACKUP-ACTION.md` at the squash merge commit of that card; the closing commit removes that section. Until then `scripts/ui-verify-backup.ps1` alone stops at the row `large-end`: at font scale 2 the text after an interrupted attempt is two lines longer, and no place of the page shows both lines that the row compares. The page itself scrolls and cuts no text. Run a copy with the line that the same evidence quotes, put before `large-end`. No card plans a row for a file with content, a refused folder or a picker without a choice; that card did these by hand.
```

## Device check
On the emulator only, with its test records and with the two words of the script as the only entries.
1. Take the emulator lock `D:/k/emulator.lock`. The driver starts an adb server and an emulator of its own, and it stops while something listens on 5037, 5580 or 5581 (`Get-NetTCPConnection`). IF a server or an emulator of the orchestrating session listens there, THEN the lane checks its command line, ends it by its pid and names it in the report. IF it belongs to anything else, THEN the lane stops and reports. Do not run `adb devices` before the driver: it starts a server.
2. Commit the code and the skill. This is the run commit. Build the APK with the `dod_command`.
3. Make the flow of this card. Copy the last script that the lane of T5-BACKUP-ENTRY-FORM ran to the lane folder of this card, and compare its sha256 with the evidence of that card. Then put in `flow.diff` of this prototype with `git apply`. It adds 19 lines and changes none. IF it does not apply, THEN put the same lines at the same places by hand. IF that script is gone, THEN take `ui-verify-backup.ps1` of this prototype, which holds the lines of both cards. Attempt evidence holds `git diff --no-index --numstat` of the two scripts. The flow passes with and without the button of T5-RESTORE-PAGE-CHOOSE, so the order of the two cards does not change it.
4. Run it as `.claude/skills/verify-backup/SKILL.md` describes, with `-Ready 'Properties'` and with `-Flow` on the copy. Record the sha256 of the copy, the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture. The rows with the form are black, and that is the secure window.
5. The driver ends its emulator with the flow. Start the same emulator again on port 5580, with its window, and do the rows of the next table by hand, with `-s emulator-5580` in each adb call and the captures outside every checkout. For `no document` and `large`, take the capture from that window on the computer, because an adb capture of a secure window is black.
6. In a later commit, set the Sync commit of verify-backup to the run commit. No covered file changes after it.
7. Run `pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7` on the candidate. The only meta-layer change of this card is in `.claude/skills/verify-backup/SKILL.md`, so the exemption in `CLAUDE.md` (section CI) holds, and no full selftest is necessary. IF a file under `scripts/` changes after all, THEN it does not hold, and the lane stops and reports.

**The flow leaves the emulator as it was.** A backup changes `last_backup.xml`, the record of the latest attempt, the database and `Download`. So the flow keeps the folder `databases` beside `shared_prefs`, notes the names in `Download`, puts the folders back at the end and compares the sha256 of all files.
**The flow deletes only the file that it made.** Before Save it stops if `Download` holds a file with the name in the picker. At the end it deletes a file only if it got to Save and exactly one name is new in `Download`. So a save that fails deletes nothing, and a number that Android adds to the name changes nothing. If more than one name is new, the flow deletes none and stops with an error that names them.
The flow reads first how many verified backups the database holds, and it expects `No verified backup yet` only for none.
Android keeps the right of the app to the deleted file. The drafter knows no adb command that takes it back. The page does not show it.

By hand, in this order:

| Row | Steps | Met when |
|---|---|---|
| no document | Type `maple` and `mapel`, tap `Choose destination`. Then make both `maple`, tap `Show`, open the picker, go Back | First the page says `The two passwords are different` and no picker opens. Then the form is open, its button says `Show` and no longer `Hide`, and the picture of the window shows both entries as dots. A tap on `Show` brings them back. The latest attempt did not change |
| app folder | Make the folder `Android/media/nz.myinspection.app` and choose it in the picker. IF the picker does not offer it, THEN record that | The page says that no backup started and why, and names the file. The entries stay. The file has 0 bytes |
| new activity | Open the picker, set font scale 1.3 with adb, save | The page says that no backup started and asks for the password. The file has 0 bytes |
| no picker | Disable the picker of Android (`pm disable-user` for its package), fill the form and tap `Choose destination`. Enable it again | The page says that Android found no app. The app runs on, and the entries stay |
| large | The form at font scale 2.0, with the keyboard open | The page scrolls to `Choose destination`. No text is cut |
| leave | Start a backup with the test photos of the emulator, then swipe the app out of the overview at once | After a new start the page shows a verified backup with the time of this one, or an attempt that it calls interrupted. IF the app had opened the file for writing, THEN the second one also says to keep the file. Record which one, and whether the read after the write was refused |
| again | Make a verified backup, and after it a second one | Two files are there. The page shows the time of the second one |
| older backup | Record the sha256 of the first file of the row again. Start a third backup, choose that file in the picker and agree to replace it | The page says `The file you chose already has content, so the app did not change it`. The file has the same sha256. `Last verified backup` is still the second one |

The rule of the flow holds here too:
- Before the first row, with the app stopped, copy the folders `shared_prefs` and `databases` of the app to its folder `kept`. Note the font scale, and the name and the sha256 of each file in `Download` and in `Android/media`. IF `kept` is there already, THEN stop and report.
- Before each Save look that no file has the name in the picker. If one has it, wait a minute for a new name. Only the row older backup picks a file that exists.
- After the last row, also after an error, stop the app, enable the picker, and put the folders and the font scale back. Delete only the files that are new against that list, one for each Save that made one, and the folder of this check. If there are more new files than that, delete none and record them.
- Compare all with the first state, then delete `kept`. Attempt evidence holds both states.

The flow and the rows by hand type only `maple` and `mapel`, never a password that a person uses. So the dumps and the rows hold no secret. The backups that they make open with `maple`, and they are deleted.

What the lane does when a row fails:
- The cause is in the code of this card: repair it within `allow_paths` and the budget, commit, and run the whole flow and the rows by hand again.
- The cause is a step or a wait of the new lines: correct it in the copy, name the change in the evidence, and run the whole flow again. No row is dropped and no check is made weaker. The step after `Choose destination` taps the button `android:id/button1` of the picker, and no run on a device has shown that name yet.
- A system dialog of the emulator lies over the app: that is no pass. Do it again.
- A backup into a document of the picker ends with `Backup provider unavailable`: stop and report. The repair belongs to `AndroidDocuments`, which this card does not change.
- In the row older backup the file is changed: stop and report at once, and keep the file. That is a loss of data.
- The cause is in another file: stop and report.

## Not proven
- No real provider except the storage of the emulator. T5-BACKUP-DEVICE-ROUND takes that evidence.
- A provider that empties the chosen file before it gives it to the app. The app then finds an empty file and cannot know that it had content. The row older backup shows this for the storage of the emulator only.
- That Android ends the right to a document with the activity. The row leave shows what happens with the kept right.
- **A failed write of the record of an attempt.** `BackupRun.store` (`BackupRun.kt` line 53) and the write of the details ignore their result. So a full phone can leave the record of an earlier attempt, and the next start then shows that one. The data and the receipt of a backup do not depend on it, and `Last verified backup` reads the receipt. `BackupRun.kt` is outside `allow_paths`. With R9 no such case tells the user to delete the backup that this attempt verified, with one exception: an earlier attempt failed with a known end and left this same file empty, and then all three writes of the new attempt fail. The lane opens a follow-up issue for what stays. IF the start, the mark of the first write and the end are all not stored, THEN the next start shows the attempt before it as the latest. IF only the end of a verified backup is not stored, THEN the heading says `The backup was interrupted`, and the user makes one more backup than necessary. IF the mark of the first write (line 36) is not stored and the process ends, THEN the page shows `no record that this attempt wrote` for a partial file.
- A restore of this file on a device. T5-RESTORE-PAGE-CONFIRM does one on the emulator. The one on a phone stays with the owner.

## Order
After T5-BACKUP-ENTRY-FORM. T5-BACKUP-DESTINATION is merged. It changes no file of the navigation and none of the main-screen flow.
- It can run beside T5-RESTORE-COMPOSITION, T5-RESTORE-FORM-PICKER, T2-CAP2-DB-BEGIN-GUARD, T5-RESTORE-PAGE-CHOOSE and T3-REPORT-SHEET-SHARE. The emulator takes one card at a time.
- Not beside T5-RESTORE-END, T5-ERASURE-RUN and T3-REPORT-SHEET-SAVE: `StoragePlacesTest.kt`. T5-RESTORE-END comes after this card (decision D23 of 2027-01-01, section 5). This card uses nothing of it.
- Not beside T5-RESTORE-PREFLIGHT: `BackupHealth.kt`. That card comes after this one.

## Drafting evidence
The prototype of 2027-01-02 stands on c955be365, which holds T5-BACKUP-PAGE, with the prototype of T5-BACKUP-ENTRY-FORM. It holds nothing of T5-RESTORE-END and of T5-RESTORE-COMPOSITION. Its changed lines are the same as those of 2027-01-01 after the second judge.
Runs of 2027-01-02 on that base, each with Gradle:
- RED, the test commit of A6, with the tests of the `dod_command`: exit code 1. Of 52 tests in 17 classes exactly five failed on an assertion: both tests of A1, the test of A7, the test of A10 and StoragePlacesTest.
- GREEN, the whole `dod_command` with lint and the debug app: exit code 0, 52 tests in 17 classes. Lint has no error and no warning on a line of this card.
- Mutants: each of the 8 for A1, A7 and A10 failed the test that the front matter names, and the unchanged control passed. `ev/mutants.json` holds none of the three for A11, so the lane adds them. `D:/k/mutants-one-run.mjs` cannot make them, because `BackupTexts.kt` uses the type StartProblem of `BackupDestination.kt`. Each copy needs both files.

Runs of 2026-12-30 on bda6c96f6 with the prototypes of T5-BACKUP-PAGE and T5-BACKUP-ENTRY-FORM of that day. Their output is on file:
- Gradle, with the tests of `feature.backup`, `navigation` and `platform.composition` and StoragePlacesTest: exit code 0 after 719 s, 65 tests in 17 classes, and the debug app was built. Lint was not in that run.
- RED, the stub of A6, with the Kotlin 2.4.10 compiler and TestNG: the first test of A1 and the test of A7 failed. StoragePlacesTest failed without the new line and passed with it.
- Mutants: 5 of 5 failed the test that the front matter names, and the unchanged control passed.
- The flow ran with the functions of the driver on a simulated app and a simulated picker, without the rows form-question and form-kept of today. Each row was Met. In each case with a made error, also in the cleanup, the files and the font scale at the end were those at the start.

Without a run on file: the composables, the picker and a device. The flow of 2027-01-02 has no syntax error (the parser of PowerShell 7). The lane takes RED and the mutants again on its own base.

The flow of this form ran on 2027-01-02 on top of the script of the lane of T5-BACKUP-ENTRY-FORM of that day, with the functions of the driver on a simulated app and a simulated picker. In 6 right setups each row was Met, also with the button of T5-RESTORE-PAGE-CHOOSE. 11 wrong apps each failed it, one of them with the old text `Delete it yourself if you do not need it`. In no run did the flow change a file of the app while the app ran. The output is on file in `D:/Projects/AIDLC/_local/orch-2027-01-01/cards-MI/T5-BACKUP-ACTION/ev/flow-sim-3.txt`. A simulated app says nothing about the real one.

R9 and its 16 lines came later on 2027-01-01 (D27). They are in `D27-1-test.diff` and `D27-2-src.diff`, which apply after `proto.diff` in this order. Nobody has compiled or run them. The runs above do not hold them. With them BackupTextsTest fails in RED too, so six tests fail on an assertion. The three patches apply in this order on `e058fe302` of T5-BACKUP-ENTRY-FORM, also with master `a81b9f39f`, and they keep the lines of `74cb399e3`, which hide the entries when the window loses the focus. No run on file holds those lines together with this card. The row `no document` shows that they also work with the picker.

## Size estimate
The prototype with R9 changes 106 lines by `git diff --numstat`, added/deleted, with the 2 lines of the Sync commit.
- Main source, 70: `BackupScreen.kt` 25/2, `BackupDestination.kt` 21/1, `BackupEntryForm.kt` 4/2, `BackupTexts.kt` 6/4, `BackupHealth.kt` 4/1.
- Tests, 33: `BackupDestinationTest.kt` 9/2, `BackupHealthTest.kt` 11/2, `BackupTextsTest.kt` 4/4, `StoragePlacesTest.kt` 1/0.
- Skill, 3: one new line 1/0, and the Sync commit 1/1.

The flow of the lane folder adds 19 lines to the script of T5-BACKUP-ENTRY-FORM, 19/0. They do not count here, because they are not in the candidate. They count in T5-BACKUP-RESTORE-FLOW.
The budget of 120 is the stop limit of the owner. The card file does not count. 14 lines are left for a review repair.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports. The first part to leave is R9 with its 16 lines: it goes into a card of its own directly after this one. IF that is not enough, THEN the split is: the document of the picker, with `backupDocument`, `OnePicker`, NO_PICKER, its text, the changed text, their tests and the line of `StoragePlacesTest.kt`, goes into a card of its own before this one. That part is about 40 lines today.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, every test of the command passes, lint reports no error and the debug app is built.

## Attempt evidence
Run commit `5136c04599795a225b520129aef8c61547d40d3d`. It holds the code and the skill. Emulator Pixel_6, serial emulator-5580, API 35. Only `maple` and `mapel` were typed.

| Item | Proof | Result |
|---|---|---|
| A1 | BackupHealthTest in the DoD; mutants A1-runs, A1-recovery, A1-verified and A1-first each fail it | pass |
| A2 | StoragePlacesTest in the DoD | pass |
| A3 | Flow run `flow-2a` below, script sha256 `fff21ce2c98082f67f5fd63ccaccd490145b59101eb9ad918627d96862ead852` | exit 0, every row Met |
| A4 | The eight rows by hand below | each Met |
| A5 | BackupScreen.kt and BackupDestination.kt | for the reviewer |
| A6 | DoD on the test commit `37f5a6dca` | exit 1, 52 tests, 6 failed |
| A7 | BackupDestinationTest in the DoD; mutant A7-text fails it | pass |
| A8 | `pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7` | lines below |
| A9 | DocumentStoreTest in the DoD | pass |
| A10 | BackupDestinationTest in the DoD; mutants A10-second, A10-after and A10-failed each fail it | pass |
| A11 | BackupTextsTest and BackupHealthTest in the DoD; mutants A11-interrupted, A11-unexpected and A11-known each fail one of them | pass |

### RED (A6)
Six tests failed on an assertion, and the other 46 passed: both tests of A1, the test of A7, the test of A10, the first test of A11, and StoragePlacesTest with `line without a place in the code: app/feature/backup/BackupDestinationKt takePersistableUriPermission`.

### DoD on the run commit
Exit 0, 52 tests in 17 classes, no failure and no skip. Lint has no error. Its one warning in a file of this card is for a line that this card does not change.

### Mutants and guards
One Gradle run on the run commit. The unchanged copies passed, and each of the 11 mutants of the front matter failed a test that it names.
The guards of the change without a test on the JVM: the check of the entries before the picker (rows form-asked and no document), the missing picker (row no picker), the failed right to a document and the missing name (A5, by reading, because no row makes a provider refuse them), and the guard that an answer takes in a new activity (A5, by reading).

### Flow run (A3)
Run `flow-2a`, 2027-01-01T15:21:14Z to 2027-01-01T15:30:58Z, driver exit 0, APK sha256 `905babfde29273a44518bfe207e37e9a40c7b420b59c095852ed1872f9d88995`, last line of the driver `job: 0 left`.
The script of T5-BACKUP-ENTRY-FORM has sha256 `02a0b22a5c1b6f964f2e4ed827ef0bff620fce60382b168aed609d9270f2dda7`, equal to the evidence of that card. `git diff --no-index --numstat` of the two scripts gives 20 added lines and 0 deleted lines. The merged `scripts/ui-verify-backup.ps1` did not change.
With exit 0 the flow found the folders shared_prefs and databases, the font scale and the files in Download as before.

**One line more than in the prototype.** The first run, `flow-1a`, ended with exit 1 after the picker. The backup was verified, but its file was not in Download: the picker opens in the folder of the last save, and an earlier card had saved in `Documents/MyInspection-Spike-20260906`. The cause was a step of the new lines. So the copy now goes to Downloads in the picker, and the whole flow ran again. The one file that `flow-1a` made there was deleted by its full name, and the three older files of that folder stayed. The added line:

```text
foreach ($x in "//node[@content-desc='Show roots']", "//node[@resource-id='android:id/title' and @text='Downloads']") { $r = Rect $script:ui.SelectSingleNode($x); Dev shell input tap ([int](($r[0] + $r[2]) / 2)) ([int](($r[1] + $r[3]) / 2)); Start-Sleep 2; Dump }; if (-not (Check 'once:Files in Downloads')) { throw 'the picker does not go to Downloads' }; $save = $script:ui.SelectSingleNode("//node[@resource-id='android:id/button1' and @enabled='true']") # the picker opens in the folder of the last save, and the flow looks for its file only in Download
```

The line that stands before the row `large-end`, for the new line of the skill. It uses `$xml` and `$record` of the row `interrupted`:

```text
Dev shell settings put system font_scale 1.0; Restart "echo $([Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes(($xml -replace 'true', 'false')))) | base64 -d | run-as nz.myinspection.app sh -c 'cat > $record'"; Tap 'Backup'; Await $last; Dev shell settings put system font_scale 2.0; Start-Sleep 4; foreach ($n in 1..25) { Dump; if ((Check 'seen:The backup was interrupted') -and (Check 'seen:Backups are encrypted') -and (High 'Backups are encrypted') -eq (High 'The backup was interrupted')) { break }; Dev shell input swipe 540 1100 540 1030 800; Start-Sleep 1 } # the attempt again, but without an unfinished file: with the long text of it no place of the page shows both lines of Reach whole. Small steps, because one swipe of Reach can go past the place
```

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| settings | above:Backup|Photo quality, seen:Backup, once:Properties, once:Schedule, no:Latest attempt | above:Backup|Photo quality=True, seen:Backup=True, once:Properties=True, once:Schedule=True, no:Latest attempt=True | settings.png sha256 `a0c6aa588f2e1ccc71f3351e355d154c0464027023ce0a3f3aa7cfc4f31f04c7` | Met |
| backup | seen:Backup, above:Last verified backup|No verified backup yet, above:No verified backup yet|Latest attempt, above:Latest attempt|No record of a backup attempt, above:No record of a backup attempt|What a backup holds, seen:Includes all app data and media, seen:Settings and report PDFs are not in the backup, seen:Backups are encrypted, no:Couldn, no:Schedule, no:Photo quality | seen:Backup=True, above:Last verified backup|No verified backup yet=True, above:No verified backup yet|Latest attempt=True, above:Latest attempt|No record of a backup attempt=True, above:No record of a backup attempt|What a backup holds=True, seen:Includes all app data and media=True, seen:Settings and report PDFs are not in the backup=True, seen:Backups are encrypted=True, no:Couldn=True, no:Schedule=True, no:Photo quality=True | backup.png sha256 `6989394c37b40d164fb88f464a517d2801110ebb43625b4593c0faeb1afa1cd7` | Met |
| negative | above:Latest attempt|Last verified backup must exit 1 | exit 1, ASSERT FALSE above:Latest attempt|Last verified backup | negative.png sha256 `6989394c37b40d164fb88f464a517d2801110ebb43625b4593c0faeb1afa1cd7` | Met |
| left-backup | once:Backup, once:Photo quality, once:Schedule, no:Latest attempt | once:Backup=True, once:Photo quality=True, once:Schedule=True, no:Latest attempt=True | left-backup.png sha256 `7d1c227c69bd553277d859f18c5188ba528ebbd98d189f4779cbf1a387dd247a` | Met |
| form | seen:There is no password recovery, above:There is no password recovery|Backup password, above:Backup password|Repeat the password, above:Repeat the password|Show, seen:Show, no:Back up now, no:Enter a password, no:The two passwords | seen:There is no password recovery=True, above:There is no password recovery|Backup password=True, above:Backup password|Repeat the password=True, above:Repeat the password|Show=True, seen:Show=True, no:Back up now=True, no:Enter a password=True, no:The two passwords=True | form.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-shown | seen:maple, above:maple|mapel, above:Repeat the password|The two passwords are different, above:The two passwords are different|Hide, seen:Hide, no:Enter a password | seen:maple=True, above:maple|mapel=True, above:Repeat the password|The two passwords are different=True, above:The two passwords are different|Hide=True, seen:Hide=True, no:Enter a password=True | form-shown.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-hidden | above:maple|mapel, above:Repeat the password|The two passwords are different, seen:Show, no:Hide | above:maple|mapel=True, above:Repeat the password|The two passwords are different=True, seen:Show=True, no:Hide=True | form-hidden.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-again | seen:Back up now, no:Backup password, no:maple | seen:Back up now=True, no:Backup password=True, no:maple=True | form-again.png sha256 `89354b988edbb44a6d6d990f42ea4b1baf347a69c96ecfb138d2b92cc16a1f7f` | Met |
| form-empty | seen:Backup password, seen:Repeat the password, seen:Hide, no:maple, no:mapel, no:The two passwords | seen:Backup password=True, seen:Repeat the password=True, seen:Hide=True, no:maple=True, no:mapel=True, no:The two passwords=True | form-empty.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-question | above:Discard the password?|The password that you entered on this page will be lost., seen:The password that you entered on this page will be lost., seen:Cancel, seen:Discard password, no:maple | above:Discard the password?|The password that you entered on this page will be lost.=True, seen:The password that you entered on this page will be lost.=True, seen:Cancel=True, seen:Discard password=True, no:maple=True | form-question.png sha256 `cea02a9ca1c5fe0f52292187a53efddc61eceb60d2f401a8d9cd51472194ad55` | Met |
| form-kept | seen:maple, seen:Show, no:Hide, no:Discard | seen:maple=True, seen:Show=True, no:Hide=True, no:Discard=True | form-kept.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-left | seen:Backup password, seen:Repeat the password, seen:Hide, no:maple, no:mapel | seen:Backup password=True, seen:Repeat the password=True, seen:Hide=True, no:maple=True, no:mapel=True | form-left.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| form-asked | above:Backup password|Enter a password, above:Enter a password|Repeat the password, above:Repeat the password|Choose destination, seen:Choose destination, no:The two passwords | above:Backup password|Enter a password=True, above:Enter a password|Repeat the password=True, above:Repeat the password|Choose destination=True, seen:Choose destination=True, no:The two passwords=True | form-asked.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| verified | above:Last verified backup|All app data, above:All app data|File: myinspection-backup-20270102-0427.mibk, above:File: myinspection-backup-20270102-0427.mibk|Latest attempt, above:Latest attempt|Encrypted backup verified, above:Encrypted backup verified|Back up now, seen:File: myinspection-backup-20270102-0427.mibk, seen:Back up now, no:No verified backup, no:Backup password, no:The app , no:Couldn | above:Last verified backup|All app data=True, above:All app data|File: myinspection-backup-20270102-0427.mibk=True, above:File: myinspection-backup-20270102-0427.mibk|Latest attempt=True, above:Latest attempt|Encrypted backup verified=True, above:Encrypted backup verified|Back up now=True, seen:File: myinspection-backup-20270102-0427.mibk=True, seen:Back up now=True, no:No verified backup=True, no:Backup password=True, no:The app =True, no:Couldn=True | verified.png sha256 `4b21dbc7f537e20f4fd9fbc4462dcfa9f7fd9fd88444208a2157cd566ef29477` | Met |
| interrupted | above:Last verified backup|All app data, above:Latest attempt|The backup was interrupted, above:The backup was interrupted|Started 29 December 2026, 21:05, seen:The app could not confirm that a.mibk is a complete backup, no:No record, no:Couldn | above:Last verified backup|All app data=True, above:Latest attempt|The backup was interrupted=True, above:The backup was interrupted|Started 29 December 2026, 21:05=True, seen:The app could not confirm that a.mibk is a complete backup=True, no:No record=True, no:Couldn=True | interrupted.png sha256 `581ea4553468fa183266b2ba4c5977d0f128bfa395793f4c41a9642d9c9db61e` | Met |
| interrupted-action | seen:The app could not confirm that a.mibk is a complete backup. It does not delete the file. Keep the file until a new backup is verified, because it can be your last good backup, above:The app could not confirm|Try again, once:Try again, seen:Try again, no:Delete it yourself, no:Back up now | seen:The app could not confirm that a.mibk is a complete backup. It does not delete the file. Keep the file until a new backup is verified, because it can be your last good backup=True, above:The app could not confirm|Try again=True, once:Try again=True, seen:Try again=True, no:Delete it yourself=True, no:Back up now=True | interrupted-action.png sha256 `581ea4553468fa183266b2ba4c5977d0f128bfa395793f4c41a9642d9c9db61e` | Met |
| large | seen:Backup, above:Last verified backup|All app data | seen:Backup=True, above:Last verified backup|All app data=True | large.png sha256 `274496b0e76898c2d6090eccf512667d7b5e3b02ef0855b1ccecd8db4497ce94` | Met |
| large-keep | seen:The app could not confirm that a.mibk is a complete backup. It does not delete the file. Keep the file until a new backup is verified, because it can be your last good backup, above:The app could not confirm|Try again, seen:Try again | seen:The app could not confirm that a.mibk is a complete backup. It does not delete the file. Keep the file until a new backup is verified, because it can be your last good backup=True, above:The app could not confirm|Try again=True, seen:Try again=True | large-keep.png sha256 `20d6e30656039f64c29927f9e2263e046e29e6f30eab0c6bbf44eb0e42d0fc8a` | Met |
| large-end | seen:Backups are encrypted, no:Couldn | seen:Backups are encrypted=True, no:Couldn=True | large-end.png sha256 `0a662706efef556567a73394b497552e996c8dbe40b121334674bda7c7035a08` | Met |
| returned | once:Backup, once:Photo quality, once:Schedule, no:Latest attempt | once:Backup=True, once:Photo quality=True, once:Schedule=True, no:Latest attempt=True | returned.png sha256 `79cee64721d2aa848da14c7c7398b762cb322bd8599aa309ce21d13700ed56f3` | Met |
| video | finished file that lasts to the returned tap (497.1 s) | 503.6 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `2f6b315300373bd8ac07ac298be2d827cedebbd0711630856429a7d51115cdd8` | Met |

Checks between the rows, in their order:
- secure windows of the app: 0 of 1
- secure windows of the app: 1 of 1
- the two entries are drawn as letters, 44 and 44 px high, drawn-letters.png sha256 225e8ce2dadedb1e6adbb7cad1481608c4fec0eb9be9b09f66b63db03bdebd9b
- the two entries are drawn as dots, 9 and 9 px high, drawn-dots.png sha256 bf2e6e7fc8cfd34715dda2a55144f70ca6e1bbc271beebb5e611b1fd81838b30
- secure windows of the app: 0 of 1
- secure windows of the app: 2 of 2
- secure windows of the app: 2 of 2
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 1 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 1 of 1
- secure windows of the app: 1 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1

The picture of each row was looked at. The rows with the form are black, which is the secure window.

### Rows by hand (A4)
Same APK, with the window of the emulator, 15:31Z to 15:59Z on 2027-01-01. The steps ran from a script of the lane folder, one row at a time.

| Row | Observed | Capture of the window | Result |
|---|---|---|---|
| no document | With `maple` and `mapel` the page said `The two passwords are different`, and the app kept the focus. With two equal entries, shown, the picker opened. After Back the form was open with `Show`, both entries were drawn as dots, and a tap on `Show` drew them as letters. The record of the latest attempt did not change, and no file was new | `nodoc-different.png` sha256 `0d994224e56aa289c8e63d193c489a505321fd54a5d1aa707c041f820d4e6c7a`; `nodoc-hidden.png` sha256 `996be2fc20afbe115018b62013ee16c227fd25bf6a2dc0860b6cae135121980d`; `nodoc-shown.png` sha256 `004bad87bd0a0c52dc6ac8d25f1f1ab843bcd5b80b7811b047e6b09d1c45bbff` | Met |
| app folder | The picker offered `Android/media/nz.myinspection.app`. The page said `No backup started. Android deletes this folder when you remove the app or delete its data. Choose another folder`, and named the file. Both entries stayed. The file has 0 bytes | `appfolder-refused.png` sha256 `eb860624951361600ac9b0f29cd60a8e906a567d605c5d7881bae69aee7fdd42` | Met |
| new activity | Font scale 1.3 while the picker was open, then Save. The page said `No backup started. Enter the same password in both fields`, and named the file. Both fields were empty. The file has 0 bytes | `newact-refused.png` sha256 `ef430e13c07155a98f9be8d0c017aff3ac67c1f0709cd411c8a316d78c450a97` | Met |
| no picker | With `com.google.android.documentsui` disabled the page said `No backup started. Android found no app that can make a new file`. The process was the same, both entries stayed, and no file was new. Enabled again, the next tap opened the picker | `nopicker.png` sha256 `f213c84824163cc773cff336ef4f789f1ca707d97f9faeaeeb04199927861a6c` | Met |
| large | Font scale 2.0 with the keyboard open. The page scrolls to `Choose destination`, and no text is cut | `large-choose.png` sha256 `0b675ad6bcf95aa1b7e0d43d5f8158315c00b8e162e5a2ba56ab2ca4683be485`; `large-problem.png` sha256 `3b6500387f7b32744a3b7c654c244675c87488007e5580fafbf30eda8122f5ec` | Met |
| leave | The phone itself waited for the stored start of the attempt, opened the overview and swiped the app out. The task was gone 2.6 s after the start. The end was stored 9.9 s after the start. So the backup went on without its activity, and the read after the write was not refused. After a new start the page showed a verified backup with the time of this one | `leave4-page.png` sha256 `0c9e1bccee1c37063c07486c543be1c236e7efb09416814fe25eb07f1d970407` | Met |
| again | Two verified backups, two files in Download. The page showed the time and the file name of the second one | adb: `backup-first.png` sha256 `83473988f2a175905a520b6787744a6d47c199b4101855a5d9a4ec46e80b5963`; `backup-second.png` sha256 `1e261ee54af4ec14c26cde78bc3bd4e26fbafd463fe7958eb6deab49c53a3004` | Met |
| older backup | The first file of the row again was chosen, and `OK` answered the question `Overwrite myinspection-backup-20270102-0454.mibk?`. The page said `The file you chose already has content, so the app did not change it`. The file had sha256 `464148562b64896c65cbcd1afa0b6f19521191f5b82f31098e17ba683372e32c` before and after. `Last verified backup` was still the second one | `older-page.png` sha256 `8d911840a37f60ca2ae9600588984bf2ac1d5bc72383079c51c780863cf58d04` | Met |

Two earlier tries of the row leave do not count. In the first one the overview opened before the app had its answer, and in the second one the swipe came before the overview was open. Both backups were verified.

State before the first row and after the last one, equal:
- `167d8516f5c3032d84df2aa7faddd6331a9974d3ba86ee5080d9a8334eae54d3  shared_prefs/media_settings.xml`
- `25d168cfffc0a6f9e2331e6b095c9c87ac4d39941ed9eef6b2298b2292600597  shared_prefs/platform-spike.xml`
- `4d5e0a6b7e1899f411edae3686b69b00990f47768d71d05cd2ed078cb19e524f  shared_prefs/capture_places.xml`
- `a97ed16944d2b70e4370cde32aa5ed1a14a6b7556503a8c04a4976d7fa9c0f8c  databases/myinspection.db`
- `font_scale 1.0`
- `716579bf022ca7a0d3e9220a4bceeec19a8c69664f99db58645c10acc3b51d7c  /sdcard/Download/inspection-skeleton.pdf`

The seven files of these rows and the folder of the row app folder were deleted by name, and `kept` is gone. The picker is enabled.

### Follow-up issue
#1007: the store of the latest attempt ignores a failed write, and the heading can call a good backup interrupted.

### Selftest (A8)
- `[GATE-RESULT] 1 PASS 112s`
- `[GATE-RESULT] 7 PASS 27.1s`
- `[SELFTEST-ONLY-PASS] gates=1,7`
- `exit 0 5136c04599795a225b520129aef8c61547d40d3d 2027-01-01T16:02:38Z`
