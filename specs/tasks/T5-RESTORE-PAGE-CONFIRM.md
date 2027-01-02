---
id: T5-RESTORE-PAGE-CONFIRM
title: In a debug build the user reads what a restore does, confirms it with a typed word, and the app ends, restores and opens with the result
status: todo
depends_on: [T5-RESTORE-PAGE-CHOOSE, T5-RESTORE-PREFLIGHT, T5-RESTORE-END, T5-BACKUP-ACTION]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestoreScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestorePreflight.kt
  - android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerControls.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/restore/RestorePreflightTest.kt
  - specs/tasks/T5-RESTORE-PAGE-CONFIRM.md
plan_ref: plans/backup-restore.md
sweep: "git grep -n 'RestoreRun\\|RestorePreflight\\|FieldLedgerDestructiveButton\\|FieldLedgerControls\\|IN_PROGRESS\\|TYPE_THE_WORD' -- android on 266e3dc5e with the prototypes of T5-BACKUP-ENTRY-FORM, T5-BACKUP-ACTION, T5-RESTORE-END, T5-RESTORE-FORM-PICKER, T5-RESTORE-PAGE-CHOOSE and T5-RESTORE-PREFLIGHT: only RestoreRunTest calls RestoreRun.commit, only RestoreScreen.kt reads its state on a page, AppHost.kt is the one caller of RestoreScreen, no code has a FieldLedgerDestructiveButton, and no test reads the source text of a file of this card. context/DESIGN.md declares that button (button-destructive). No verify skill names RestoreScreen.kt, RestorePreflight.kt or FieldLedgerControls.kt as a covered file. AppHost.kt is under verify-main-screen, and its one changed line gives the page Restore the backup run."
requirements:
  - R1. WHEN a backup is good, the page shall show, in this order, that it is good, what it is, its numbers beside those of this device, and what the restore does.
  - R2. The page shall offer "Back up current data first", which goes back to the page Backup. The good backup shall wait for the return. Cancel, which T5-RESTORE-PAGE-CHOOSE made, shall stay and delete the unpacked files.
  - R3. The action "Replace records and photos on this device" shall be disabled until the user typed RESTORE for this backup on this page. One or more taps shall ask for the restore once.
  - R4. WHILE the app asks for the restore, the page shall say "Restore in progress" and offer no action, and system Back shall do nothing.
  - R5. IF the request does not stand, THEN the page shall show the reason, that the data on this device is unchanged, and the good backup again. The entry of the word shall be empty, and the page shall be at its start, where the reason stands.
  - R6. WHEN the request stands, the process shall end. After the next start the app shall have the data of the backup and shall say "Backup restored".
  - R7. IF the data of the backup does not pass the check in its live place, THEN the app shall have the data as before the request and shall say "Current data restored safely".
  - R8. WHILE a backup runs, the page shall say so and keep the action disabled. WHEN it ends, the word shall be empty. IF the record of the latest attempt does not name a verified backup, THEN the page shall say that the app could not confirm one, and why, above the word. That shall not block the restore.
forbid:
  - A start of a restore without the typed word, or a word that a saved form keeps
  - A text that calls the time of the backup the time of its data
  - A change that shows the page in a release
  - A change to RestoreRun.kt, RestoreForm.kt, RestoreTexts.kt or AppNavigation.kt, or to a line of AppHost.kt other than the call of RestoreScreen, or to a file under scripts/ or .claude/
  - A change to core, to context/DESIGN.md or to a frozen path, a new dependency or a new permission
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The page in a release: T5-BACKUP-IN-RELEASE"
  - "The flow in the repository, the skill verify-restore and the full selftest: T5-RESTORE-FLOW"
  - "A foreground service for a long check"
acceptance:
  - "A1 [R1] RestorePreflightTest, the page says that the backup is good and what it is, then its numbers, then what the restore does (dod)."
  - "A2 [R1][R2][R3][R6][R7] Attempt evidence holds one run of the restore flow on the candidate APK, started from the lane folder: exit 0, and each row Met, with the rows of T5-RESTORE-PAGE-CHOOSE and the new rows wrong, good, effects, cancelled, ask, later, word, ready, kept-old, restored and list. It holds the two lines that name the process that ended, and the sha256 of both scripts (reviewer-verified against the diff)."
  - "A3 [R2][R3][R4][R5][R6] Attempt evidence holds the rows by hand of section Device check, each Met, and the state before and after them (reviewer-verified against the diff)."
  - "A4 [R3][R5] The page asks for the restore only through RestoreRun.commit, from one button that RestorePreflight.canReplace enables. The tap itself asks canReplace, and empties the word first. The word is in no saved form, and a new good backup gets a new entry. After a refused request the page goes to its start (reviewer-verified against the diff)."
  - "A5 [R4] In the state Committing the page has one line, no control and a BackHandler that does nothing (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds both tests, the three new texts, RestorePreflight.lines with an empty list, latest with null and canReplace with isConfirmed. The tests of A1 and A9 fail on an assertion."
  - "A7 [R3][R5][R6] RestoreRunTest, RestoreTextsTest, RestoreFormTest and StoragePlacesTest pass without a change (dod)."
  - "A8 FieldLedgerNavigationBarTest, `Settings opens the page Backup without a bar, and only in a debug build`, passes without a change. Only the page Backup opens the page Restore (dod)."
  - "A9 [R8] RestorePreflightTest, no restore waits behind a backup, and the page says when the latest one is not confirmed (dod). The entry of the word is new when a backup ends (reviewer-verified against the diff)."
  - "A10 AppHost.kt is under verify-main-screen. Attempt evidence holds one run of part 1 of its flow on the candidate APK, with exit 0 and each row Met (reviewer-verified against the diff)."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.restore.*" --tests "nz.myinspection.app.ui.theme.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" --tests "nz.myinspection.app.navigation.FieldLedgerNavigationBarTest" :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: Every test of the command passes, lint reports no error and the debug app is built. The DoD drives no composable and no restore, A2 to A5 cover that. With the test commit of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the test of A1 - the line that the backup is good is missing or not the first one, the numbers come after the effects, the effects are missing, or the numbers are missing. Mutants for the test of A9 - a running backup does not stop the action, its line is missing, a failed attempt gives no line, or a verified one gives a line
doc_sync: none. AppHost.kt is under verify-main-screen, and the lane runs only part 1 of its flow, so the Sync commit of that skill stays. No other verify skill covers a file of this card. T5-RESTORE-FLOW brings the skill verify-restore.
---

# T5-RESTORE-PAGE-CONFIRM

## Deliverable
The second half of the page Restore, in a debug build. With this card a user can restore an encrypted backup in the app. It connects parts that exist: the run (T5-RESTORE-RUN), the texts and the word (T5-RESTORE-PREFLIGHT), the end of the process (T5-RESTORE-COMPOSITION) and the text after the restart (T5-RESTORE-END).

## Texts
Three texts are new. The others exist since T5-RESTORE-PREFLIGHT and T5-RESTORE-END.
- `Backup checked. Its files are complete, and the app can use its database`. It stands first, and a screen reader announces it. It is true: the check compares each file with its sha256 in the backup (`BackupReader.kt`), and then opens the database and compares it with the files (`checkRestored` in `DatabaseCheck.kt`). Decided on 2027-01-01 under the delegation of the owner, who has not seen it.
- `A backup is running. Wait until it ends. Then type the word`. It stands above the entry of the word.
- `The app could not confirm that the latest backup attempt made a verified backup: <reason>`, with the reason of the page Backup. It stands there after such an attempt, also after one of an earlier day. It does not say that there is no backup: after a full storage or an end of the process, the record of a good backup can lack its end (T5-BACKUP-ACTION, R9).

The page repeats no time in another meaning. `Backup made` is the only line with a time.

## The data and the password when a step fails
No step of this card holds the password. The run overwrote it at the end of the check (OneRunTest, `a run has the one array of its password, and ends after the array is overwritten and the process is let go`), and a restore asks for none. So each row speaks of the data only. The unpacked files are in the private folder of the app, not encrypted, as the live data is.

| What happens | The data on this device, and the unpacked files | Test |
|---|---|---|
| The word is missing or has small letters | Unchanged. The good backup waits | RestorePreflightTest, `only the word RESTORE confirms, and the page says what the restore does`; rows ask and word |
| The user goes to make a backup first | Unchanged. The good backup waits | RestoreRunTest, `a good backup waits for the user, and another one is refused with its password closed`; rows later and backup first |
| Android makes the activity again after the word was typed | Unchanged. The good backup waits, and the word is gone | None on the JVM, because it needs a page. A4 by reading; row new activity |
| The process ends before the tap | Unchanged. The next start deletes the unpacked files. No restore happens | RestoreSwapTaskTest, `a check unpacks a backup into the folder of a restore, which the next start empties` |
| The request is refused: too little space, a write that lasts more than 30 s, or a folder that cannot be prepared | Unchanged, and the app writes on. The good backup waits for a second request | RestoreRunTest, `after a request that does not stand the backup stays ready with the reason, and the user can ask again`; RestoreRequestTest, `without the free space nothing is asked`; RequestRestoreTest, `while something writes for too long nothing is asked, and the app writes on`; row little space |
| A backup runs when the user wants to confirm | No restore starts, and the button is off. The word counts only if it was typed after the end of the backup. IF that backup failed, THEN the page says so above the word | RestorePreflightTest, `no restore waits behind a backup, and the page says when the latest one is not confirmed`; rows backup runs and backup failed |
| The file of the backup changes or goes after the check, or another backup was checked before | The restore uses only the unpacked copy of the backup that the page shows | RestoreFilesTest, `the swap gets no files but those of the present backup, also when a clear or a check leaves some`; row backup first |
| A photo or an entry of an inspection is not saved yet at the tap | The pages of an inspection have no navigation bar, so the user has left them before the page Restore opens. A photo save that still runs ends first. One that begins during the request is refused and leaves no file | RequestRestoreTest, `a restore waits for the file and the record of a photo, and until then other writes go on`; the pages by reading `AppNavigation.kt` |
| The process ends at any point of the request | The request stands, or it is not there. The next start does the restore, or it deletes the unpacked files | RestoreRequestTest, `a request stands or it is not there, wherever the process ends or an operation fails` |
| The request stands, or nobody can tell | The app writes nothing more, and the process ends | RestoreRunTest, `a request that can stand ends the process, and the page never says that the data is unchanged`; RequestRestoreTest, `during a request nothing writes, and only after a request that does not stand the app writes on`; row restored |
| Android does not open the app again | Unchanged until the next start, which does the restore. The page said `Open it again if it does not open by itself` | RestoreSwapTaskTest, `the process ends after the app asked Android to open it again, also when Android refuses or does not answer`; row leaves |
| The next start ends, or one of its steps fails, in the exchange | Wholly the old data or wholly the new data | RestoreSwapTest, `the data is wholly new or wholly old, wherever the process ends or an operation fails` |
| The new data does not pass the check in the live place | Each old byte is back. The unpacked files are deleted | RestoreCheckTest, `data that does not pass the check in the live place gives every old byte back`; row kept-old |
| The exchange cannot end | No database opens, and no file is deleted. The app shows `Records are closed`, and the next start tries again | AppRootTest, `a pending recovery shows the maintenance state` |
| The restore is good | The records and the photos of before are deleted for good. The page says it before the word. Only another backup brings them back | RestoreCheckTest, `the database and the photos of a backup replace the old ones, and an older schema is migrated`; rows effects and restored. Row two taps brings the data of before back from another backup |
| Report PDFs | They stay on the device. The app no longer opens them, because their receipts go | RestoreCheckTest, `a restore deletes the report receipts and no other row or file, so a report can be made again`; row report, which reads the file again |
| Settings | They stay | None on the JVM: `restoreSwap` gets no path of a preferences file, by reading. The flow compares the setting `Photo quality` after both restores |

**A start that Android makes.** A reminder or the daily photo cleanup can start the app without the user.
- IF the process lives and no request stands, THEN nothing changes: no recovery runs, and the good backup waits. While core holds the gate for a request, a write of that start is refused (`Closed`), and the photo cleanup answers RETRY and runs later: RequestRestoreTest, `during a request nothing writes, and only after a request that does not stand the app writes on`.
- IF a request stands and the process is new, THEN that start does the restore before the database opens, as a start by the user does. The text waits for the user: RestoreSwapTaskTest, `the start that ended a restore says how, until the user has seen it, and a start without an end says so only after a request`. Row leaves shows it on the emulator.
- IF no request stands and the process is new, THEN that start deletes the unpacked files and restores nothing.

## A second tap, and a result that nobody reads
Each place of the page after a good check, by reading the prototype and `RestoreRun.kt`.

| Place | What happens |
|---|---|
| Two taps on `Replace records and photos on this device` | The first one empties the word and sets the state to Committing in one step (`RestoreRun.change`). The second one finds an empty word and does nothing, also if the request was refused before the next frame. Row two taps |
| `Cancel` after that tap | `RestoreRun.cancel` acts only in Checking and Ready, so it does nothing |
| `Replace records and photos on this device` after `Cancel` | `RestoreRun.commit` acts only in Ready, so it does nothing |
| Two taps on `Back up current data first` | `AppHost.kt` closes the page only if it is the top page, so the page Backup stays |
| The answer of the request | Each answer shows its problem or ends the process. RestoreTextsTest, `each answer of the unpack, the check and the request has its problem, and a good one has none` |
| An exception of the request | The process ends, because nobody knows whether the request stands |
| The mark for the next start, and the call that opens the app again | `startAgain` reads no result of them, and the process ends in each case. IF the mark is missing and the next start finds no restore, THEN the app does not say `Nothing was restored` (T5-RESTORE-END, its table). No text of this page depends on them |
| The deletion of the unpacked files after `Cancel`, and after the exchange | IF files stay, THEN the page or the text after the start says so |

## Decisions
- **A restore never waits behind a backup** (decision D29 of 2027-01-01). Core would wait up to 30 s and then go on, also after a backup that failed. A failed backup does not block the restore, because a device without space could then never restore. The page says it, and the user types the word after that. The two new texts are decided under the delegation, not seen by the owner.
- **The numbers of this device are those of the check**, and the page says so (T5-RESTORE-PREFLIGHT, Decisions). IF the user makes a backup first and comes back, THEN the page still shows the same good backup and the same numbers.
- **The word counts for one good backup, one page and one request.** It is in no saved form. A saved form can come back in a new process, and then an old word would confirm another backup. So the user types it again after a new activity, after a return to the page and after a refused request. So each request is a decision of its own.
- **Back does not ask before it throws the word away.** The word is no secret and no work of the user. The rule of Cancel asks for a question when the task is dirty. This differs from `context/DESIGN.md`. Decided under the delegation, not seen by the owner.
- **Back does nothing while the app asks.** The request takes at most about 30 s. After it the process ends, or the page shows the reason.
- **The button does not look at the free space.** The check has looked at it, the page names the need, and the request looks again and says why it does not stand. The design keeps the button off until the space check passes. This differs from `context/DESIGN.md`. Decided under the delegation, not seen by the owner.
- **After a refused request the page goes to its start.** The reason stands there, and the button that the user tapped stands at the end. Too little space is known within a few milliseconds, so the page can stay where it was.
- **A wrong word gets no error text.** `confirmation-input` asks for one. The label names the word, and the button stays off. This differs from `context/DESIGN.md`. Decided under the delegation, not seen by the owner.
- **`FieldLedgerDestructiveButton` is new.** `context/DESIGN.md` declares it, with the colours of an error. This page is its first use.
- **The state Committing gets its text here.** T5-RESTORE-PAGE-CHOOSE left it empty, because nothing led to it.
- **After the restore the page Backup shows the last verified backup that the restored data knows.** A backup does not hold its own receipt, so the file that was restored is not named there.
- **The flow lets one restore fail with one file too many.** It puts a file that no record names into the folder of the unpacked photos, after the check and before the tap. The request stands, the next start exchanges the data, the check in the live place refuses it, and the app goes back. No code of the app changes for that.
- **The flow is not in the repository yet** (decision D15 of 2027-01-01, 3.1). The lane runs it from its lane folder, and T5-RESTORE-FLOW brings it with the skill verify-restore and one full selftest. T5-BACKUP-RESTORE-FLOW brings the shared steps before it. The candidate changes no file of the meta layer, so it needs no selftest run.

## Device check
On the emulator only, with its synthetic records and photos. The passwords are `maple` and the wrong one `mapel`. This is the first card in which a real restore runs.
1. Take the emulator lock `D:/k/emulator.lock`. The driver starts an adb server and an emulator of its own, and it stops while something listens on 5037, 5580 or 5581 (`Get-NetTCPConnection`). IF a server or an emulator of the orchestrating session listens there, THEN the lane checks its command line, ends it by its pid and names it in the report. IF it belongs to anything else, THEN the lane stops and reports. Do not run `adb devices` before the driver: it starts a server.
2. Commit the page. This is the run commit. Build the APK with the `dod_command`.
3. Make the flow. Copy the two scripts that the lane of T5-RESTORE-PAGE-CHOOSE ran to the lane folder of this card, and compare their sha256 with the evidence of that card. Then put in the lines of `flow-2.diff` of this prototype. Before its Save, that flow opens the list of roots and goes to Downloads, because the picker of Android opens in the folder of the last save. IF those scripts are gone, THEN take both scripts of the folder `flow-2` of this prototype.
4. Run it with the driver: `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new folder> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow <the copy of ui-verify-restore.ps1>`, with a limit of at least 30 min. Record the sha256 of both scripts, the serial, the API level, the APK sha256, each output row and the exit code. The pictures of the page Restore are black, because its window is secure. Look at the pictures kept-old, restored and list. Then run part 1 of the main-screen flow on the same APK, as `.claude/skills/verify-main-screen/SKILL.md` describes, with a new output directory.
5. The driver ends its emulator with the flow. Start the same emulator again on port 5580, with its window, and do the rows of the table by hand, with `-s emulator-5580` in each adb call and the captures outside every checkout.
6. **No file of the app changes while the app runs.** "Stop the app" means here: `am force-stop nz.myinspection.app`, then repeat `pidof nz.myinspection.app || echo none` until it gives `none`, as `Halt` in the flow does. Android can start the app again for a job, so do this before each copy and each deletion. IF the app still runs after 10 seconds, THEN change no file, save `dumpsys jobscheduler`, and report. Before the first row, stop the app, record the font scale, `cmd uimode night`, the free space of `/data` and the names in `Download`, and keep the data as the flow does: `run-as nz.myinspection.app sh -c 'mkdir kept && cp -a shared_prefs databases files no_backup kept'`. Record the sha256 of each file in the four folders. IF `kept` exists, THEN stop and report. Then make one backup with the password `maple`. The rows use it.
7. After the last row, also after an error, but not after a stop of the first or the third point of the list below, stop the app as in step 6, delete the four folders, copy them back from `kept`, compare each sha256 with step 6, and only then delete `kept`. Put the font scale and the dark mode back. Delete `/data/local/tmp/restore-fill` and the files that these rows made in `Download`, each by its full name. Record the values of step 6 again. They must be equal; the free space can differ by less than 50 MB.

**What the flow does with the data.** It needs one photo in the app. IF there is none, THEN it stops before it changes anything, and the lane first runs part 3 and part 9 of the main-screen flow.
It keeps the four folders in `kept`. Then it makes a backup, adds the property `9 After Street`, deletes one photo file and changes `Photo quality`. So the present data differs from the data of the backup in a record, a photo and a setting.
- After the restore that fails, each row of each table, each photo file, the number of receipts and the setting must be those just before the request.
- After the good restore, each row and each photo file must be those at the time of the backup, and the setting must be the changed one. The receipts of reports and backups are not in this comparison: the number of verified backups must be one less, because a backup does not hold its own receipt.
- After each of both, the process that asked must be gone, the app must open, and no unpacked file may be left. The flow also prints whether Android opened the app by itself. That is a record and no condition.
- Before OK the app must hold the mark that it asked (`shared_prefs/restore.xml`) and the name of the end in `restore-journal`: NOT_RESTORED, then RESTORED. After OK both must be gone. T5-RESTORE-END could not show that.

The flow notes before each confirmation which data the app must have after it. At its end, also after an error, it does one of two things:
- IF it has not seen that data, THEN it changes nothing more. It saves `logcat.txt`, `no-backup.txt`, `data-wanted.txt` and `data-found.txt` in the folder of `-Out` and stops the app. The four folders, `kept` and the new file in `Download` stay.
- IF it has seen it, or no confirmation came, THEN it puts the folders back and compares them. It deletes the backup in `Download` only if exactly one name is new.

| Row | Steps | Met when |
|---|---|---|
| leave | Start a check of a good backup, go Back at once, open the page again | No picker opens. The page shows the check or the good backup |
| damaged | Cut the last 1000 bytes of a copy of the file, make it known to the picker with the `scan_volume` call of the flow, and check it with the right password | The page says that the file is damaged or not complete, that the data is unchanged, and offers `Choose another backup` |
| new activity | Type RESTORE, then set font scale 1.3 with adb | The page shows the same good backup. The word is empty and the button is disabled |
| backup first | With a good backup, tap `Back up current data first`. Before the new backup, add the property `10 After Street`. Make a backup to a new file, open Restore again and confirm | The page shows the good backup without a password. The app says `Backup restored`, `10 After Street` is gone, and the new file is in `Download` |
| backup runs | With a good backup that waits and RESTORE typed, go back, start a backup, open Restore at once and type RESTORE. A backup of the data on this emulator took about 10 s on 2027-01-01. So one script on the device does the taps, types the word and takes the dump, as `leave4.ps1` in the lane folder of T5-BACKUP-ACTION. IF the backup ends before the dump, THEN repeat with more photos. Another way to slow the backup is right too, if it changes no file of the app. Name it in the evidence | The dump holds the whole word RESTORE, the line that a backup runs, and the disabled button. After the dump `shared_prefs/latest_backup_attempt.xml` still says INTERRUPTED, which shows that the backup ran. After its end the word is empty, and the button works after a new word |
| backup failed | With a good backup that waits, start a backup, choose a file in the picker that has content and that no other row uses, and agree to replace it, as the row older backup of T5-BACKUP-ACTION. Then open Restore | The page says `The app could not confirm that the latest backup attempt made a verified backup` and the reason, above the word. After the word the button is enabled. The sha256 of the chosen file is as before |
| little space | With the backup of step 6 as the good one, make the file `/data/local/tmp/restore-fill` with `fallocate`, so that about 400 MB are free. Type the word and tap. Then delete that file, type the word again and tap | First, without a scroll after the tap: the page says that there is not enough free space and that the data is unchanged, the good backup stands there and the word is empty. Then: the app says `Backup restored`, and it asked for no password |
| two taps | Check the file that the row backup first made. Type the word and tap the button two times with one adb call, `input tap X Y & input tap X Y` | The app says `Backup restored`, and `10 After Street` is there again. So the backup that the user made first brings the data back. After OK and a new start it says nothing |
| leaves | Type the word, tap the button and go to the home screen at once. IF the app does not open by itself, THEN run one of its jobs (`dumpsys jobscheduler` names them, `cmd jobscheduler run -f nz.myinspection.app <id>` starts one), and look in `no_backup/restore-journal`. Then open the app | The job leaves the folder `RESTORED` there. The app says `Backup restored`. Record the page that shows after OK. IF Android opened the app by itself, THEN record that; the rest of the row does not apply |
| report | Generate a report, make a backup, restore it, and open the inspection on the page of its property | Before that tap, the PDF file in `files/reports` has the same name and sha256 as before the restore. The page offers `Generate PDF`, and one tap makes the report again |
| look | The page with a good backup and the text after a restore: light, dark, and the largest font size | In pictures that overlap, from the start to the end of the page, each line and each control is whole in one of them. A dump is no proof of this, because it also holds a text that the edge of the screen cuts. An adb capture of the page is black, so take the picture from the emulator window on the computer, or with `adb -s emulator-5580 emu screenrecord screenshot <file>` |

What the lane does when a row fails:
- **A record, a photo or a setting is not what the row asks for: stop at once.** Do not run the flow again, do not open the app and do not put the folders back. The flow leaves them in that case. Copy `databases`, `files`, `no_backup`, `shared_prefs` and `kept` from the emulator to the lane folder, and report. That is a fault in merged code that can cost the user data.
- The flow says that the files of the app are not as before: its folder `kept` holds the first ones. Copy it to the lane folder first. Then do step 7 and report.
- The process does not end, or the app does not open with a text: save `logcat` and the names in `no_backup/restore-journal`, then stop and report. Do not put the folders back. The flow does the same by itself. The cause is in T5-RESTORE-COMPOSITION or T5-RESTORE-END.
- The cause is in the code of this card: repair it within `allow_paths` and the budget, commit, and run the flow and the rows by hand again.
- The cause is a step or a wait of the flow: correct it in the copy, name the change in the evidence, and run the whole flow again. No row is dropped and no check is made weaker.
- A system dialog of the emulator lies over the app: that is no pass. Do it again.

## Not proven
- Back while the page says `Restore in progress`, on a device. Without a backup before it, the request is too short for a tap. A5 covers it by reading.
- A restore on a phone, and one of a large backup. T5-BACKUP-IN-RELEASE needs that evidence, and the phone is a matter of the owner.
- A restore into an app without data on a device. RestoreSwapTest, `a phone without data gets the data of the backup`, covers it without Android.
- A power cut during the exchange. RestoreSwapTest and RestoreBackTest cover each step of it without Android.
- The end `Nothing was restored`, and a restore that the next start refuses for too little space. T5-RESTORE-END shows the first one with files made by hand.
- Reminders after a restore, on a device. T5-RESTORE-REMINDERS tests without Android that a planned reminder shows only if the data still holds its inspection with the same date.
- The page that stands there after OK when the user opens the app again and Android still had its saved pages. Row leaves records it. It can be the page Restore with the file and an empty password.
- What TalkBack says.

## Order
After T5-RESTORE-PAGE-CHOOSE, T5-RESTORE-PREFLIGHT, T5-RESTORE-END and T5-BACKUP-ACTION. T3-REPORT-SHEET is merged, so the page of the property can make a report again, as the text says.
- T5-RESTORE-FLOW waits for this card. T5-BACKUP-RESTORE-FLOW does not.
- It shares no file with T2-CAP2-DB-BEGIN-GUARD, the report cards or the camera cards, so it can run beside them. The emulator takes one card at a time.
- It changes one line of `AppHost.kt`, so it does not run beside a card that changes `AppHost.kt` or `FieldLedgerControls.kt`.
- `AppHost.kt` is under verify-main-screen. The changed line is composed only on the page Restore, which no part of the main-screen flow opens. The restore flow of this card runs it. So the lane runs part 1 alone, which shows that the app still opens its other pages, and the closing commit leaves the Sync commit of that skill alone (decision D29).

## Drafting evidence
Checked on 2027-01-01 by reading and with `git apply`. The prototype applies on fcb7732e6 and the code of T5-RESTORE-FORM-PICKER (pull request 1006) with the prototypes of T5-BACKUP-ACTION with its R9, T5-RESTORE-END, T5-RESTORE-PAGE-CHOOSE and T5-RESTORE-PREFLIGHT, the last two in the form of decision D29. The prototype of T5-RESTORE-END needs `git apply --3way` there. On 2027-01-01 the main files of the features restore and backup, of navigation and of composition compiled together with this prototype, `AppHost.kt` included, with Kotlin 2.4.10 and the Compose plugin and without Gradle. The 4 tests of RestorePreflightTest passed. With the stub of A6 the tests of A1 and A9 failed on an assertion. 9 of 9 mutants failed the test that `hygiene` names. The output is in `ev/compile-d29.txt` of the folder below.
The flow of this form ran on 2027-01-01 at 15:11Z with the functions of the driver of c955be365 on a simulated app, without a device. Each row was Met, with a keyboard on the screen and with an app that Android does not open again. 13 wrong apps each failed it. In nine of them the restore loses or changes a record, a photo, the setting or a receipt, or a changed copy is called good, or the process goes on, or the mark is missing. After each of the nine, the folder `kept` was still there. In three the app still runs after the stop. In one the button `Cancel` is cut at the end of the page. The output is on file in `D:/Projects/AIDLC/_local/orch-2027-01-01/cards-MI/T5-RESTORE-PAGE-CONFIRM/ev/flow-sim-4.txt`. A simulated app says nothing about the real one.
The second reading of 2027-01-01 wrote `proto-2.diff`. It applies on efcae3734 with the branches of T5-RESTORE-PAGE-CHOOSE (659b8342e) and T5-RESTORE-END (576a1f36c) and `proto-2.diff` of T5-RESTORE-PREFLIGHT. It has two lines more than `proto.diff`: after a refused request the page goes to its start. The same files compiled without Gradle, and the 23 tests of RestorePreflightTest, RestoreFormTest, RestoreRunTest, RestoreTextsTest and FieldLedgerNavigationBarTest passed. The flow in `flow-2` ran on the simulated app, also with a picker that opens in another folder, where the older flow failed. The output is in `ev/judge-2.txt` of the same folder.
Runs of 2026-12-30 on cfd35fbc0 with the older form, which had no line that the backup is good and another text of the button. Their output is on file in `D:/Projects/MyInspection/_local/orch-2026-12-28/next-restore/T5-RESTORE-PAGE-CONFIRM/ev`:
- Gradle: exit code 0 after 1313 s, 106 tests in 27 classes, and the debug app was built. Lint was not in that run.
- RED, the stub of A6: the test of A1 failed on an assertion.
- Mutants: 3 of 3 failed the test of A1: the numbers after the effects, no effects, and no numbers.

Without a run on file: lint and Gradle on this form, the way to the start of the page after a refused request, the word that is in no saved form, the check of the word in the tap, the empty word after it, and the empty word after the end of a backup.

## Size estimate
The prototype `proto-2.diff` changes 67 lines by `git diff --numstat`, added/deleted.
- Main source, 53: `RestoreScreen.kt` 19/6, `FieldLedgerControls.kt` 11/0, `RestorePreflight.kt` 15/0, `AppHost.kt` 1/1.
- Tests, 14: `RestorePreflightTest.kt` 14/0.

The flow of the lane folder has 62 lines in two files, 32 of them new here. They do not count here, because they are not in the candidate. They count in T5-RESTORE-FLOW.
The budget of 120 is the stop limit of the owner. The card file does not count. 53 lines are left for a review repair.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports. The split is then: `FieldLedgerControls.kt`, `RestorePreflight.kt` and the test (40 lines, A1 and the test of A9) go first as a card of their own, which needs no emulator. The page stays in this card.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, every test of the command passes, lint reports no error and the debug app is built.

## Attempt evidence
Test commit `c854d9fc10c3c69c74f95987173e7ebc5ee9c3a8`. Run commit `fd0e986bcab9a8e523430c6c623156d59dc7fda3`. Later commits change only this card file.

| Item | Proof | Result |
|---|---|---|
| A1 | RestorePreflightTest, `the page says that the backup is good and what it is, then its numbers, then what the restore does`, in the DoD; the five mutants A1 each fail it | pass |
| A2 | Restore flow `restore-4a` below | exit 0, every row Met |
| A3 | Rows by hand below | every row Met |
| A4, A5 | The code of `RestoreScreen.kt`, for the reviewer. Rows two taps, little space, new activity and backup runs show A4 | for the reviewer |
| A6 | `dod_command` on the test commit, 2027-01-01T21:16:58Z to 2027-01-01T21:23:29Z | exit 1, 41 tests, 2 failed |
| A7, A8 | The DoD; `git diff` shows no change in these tests | pass |
| A9 | RestorePreflightTest, `no restore waits behind a backup, and the page says when the latest one is not confirmed`, in the DoD; the five mutants A9 each fail it. Row backup runs shows the empty word | pass |
| A10 | Part 1 `part1-3a` below | exit 0, every row Met |
| DoD | `dod_command` on the run commit, with master in it, 2027-01-01T22:37:32Z to 2027-01-01T22:40:45Z | exit 0, 41 tests, 0 failed, lint and the debug app built. The times in the test reports, 22:38:36Z to 22:38:39Z, lie in this run, so no result came from a cache |

### Master after the run commit
T2-CAP2-DB-LOST-WRITES (PR 1017) merged after the run commit, so its change is not in the APK of these runs. It changes `Properties.kt`, `ReportPublisher.kt` and their tests, and no file of this card. The DoD runs again on the merge commit.

### RED (A6)
The tests of A1 and A9 failed on an assertion, and the other 39 passed. A1 found an empty list in place of the lines. A9 found `[null, null, null, null]` in place of the two texts.

### Mutants and guards
One Gradle run on the run commit. The unchanged copy passed. Each mutant failed the test beside it. The guards of the change that a unit test reaches are the running backup, the word and the verified outcome. Three guards are on the page, where no unit test reaches: the check in the tap, the empty word after the tap, and the way to the start of the page. Rows two taps and little space run them. The form without `clearFocus` failed the row little space, see Repair. No other loosened form of these three ran.

| Mutant | Failed test |
|---|---|
| A1-good-lost | `the page says that the backup is good and what it is, then its numbers, then what the restore does` |
| A1-good-not-first | `the page says that the backup is good and what it is, then its numbers, then what the restore does` |
| A1-numbers-after-effects | `the page says that the backup is good and what it is, then its numbers, then what the restore does` |
| A1-no-effects | `the page says that the backup is good and what it is, then its numbers, then what the restore does` |
| A1-no-numbers | `the page says that the backup is good and what it is, then its numbers, then what the restore does` |
| A9-running-does-not-stop | `no restore waits behind a backup, and the page says when the latest one is not confirmed` |
| A9-word-not-asked | `no restore waits behind a backup, and the page says when the latest one is not confirmed` |
| A9-running-no-line | `no restore waits behind a backup, and the page says when the latest one is not confirmed` |
| A9-failed-no-line | `no restore waits behind a backup, and the page says when the latest one is not confirmed` |
| A9-verified-gives-line | `no restore waits behind a backup, and the page says when the latest one is not confirmed` |

### Repair after the first device run
The first code commit `bb08bef51` passed the flow `restore-2a`, part 1 and the rows up to backup failed. In the row little space the app refused the request and the data stayed unchanged, but the page was not at its start: the entry kept the focus and pulled the page back. So the user did not see the reason (R5). The tap now takes the focus away (`1e58011dc`). After that, master with T2-CAP2-DB-BEGIN-GUARD and T1-APK-OFFLINE-VERIFY came in. The flow, part 1 and all rows by hand then ran again on the final APK.

### The run restore-3a, and why it found no photo
On the repaired APK the flow `restore-3a` stopped with `the app holds no photo`, before it changed anything. The lane stopped all runs and copied the disk of the emulator.
- At 22:48:08Z the lane had put the four folders of the app back from `kept`, with `cp -a`. Each of the 137 files was equal. It then deleted `kept`. About 8 s later it switched the emulator off, without `sync`.
- After the next boot, 131 of the 137 files had 0 bytes, and none was missing. They had their old write times. A write by the app changes that time. Two files were equal. The other four are databases: the app opened an empty one at its next start.
- So the lane's copy was not on the disk when the power went. No restore of the app ran between the equal list and the switch-off.
- The process log of Android in that image ends at 22:27Z, so it cannot show the last seconds.

Two trials repeated the put-back with the same commands on new synthetic data. Times are UTC:

```text
23:57:10 installed 9d925b2f562840f50786b3be8074100ab95982b7e3c9ec01bec8b18030b92ed4
23:57:10 database version, check, records: 8  ok  3 properties, 1 inspections, 1 finished, 9 photos  
23:57:12 kept made and synced
23:57:13 copy on this computer: 4714496 bytes
23:57:14 trial 1, put back with sync: before (now 2027-01-02 12:57:12, process none) 13 files; after (now 2027-01-02 12:57:13, process none): equal 13, missing 0, empty 0, other content 0, new 0
23:57:22 emulator off, listening: 0
23:58:02 trial 1 after the boot: before (now 2027-01-02 12:57:12, process none) 13 files; after (now 2027-01-02 12:58:00, process none): equal 13, missing 0, empty 0, other content 0, new 0
23:58:03 trial 2, put back without sync: before (now 2027-01-02 12:57:12, process none) 13 files; after (now 2027-01-02 12:58:02, process none): equal 13, missing 0, empty 0, other content 0, new 0
23:58:16 emulator off, listening: 0
23:59:19 trial 2 after the boot: before (now 2027-01-02 12:57:12, process none) 13 files; after (now 2027-01-02 12:59:17, process none): equal 1, missing 0, empty 12, other content 0, new 0
23:59:30 emulator off, listening: 0
00:00:06 data back with sync, after the boot: before (now 2027-01-02 12:57:12, process none) 13 files; after (now 2027-01-02 13:00:05, process none): equal 13, missing 0, empty 0, other content 0, new 0
00:00:06 kept removed
00:00:14 emulator off, listening: 0
```

After these trials the lane's scripts run `sync` after each put-back. Parts 1 to 8 of the main-screen flow made the new data in the run of T2-CAP2-DB-LOST-WRITES, because the contents of the old files were gone. They were synthetic. The app now had 13 files in the four folders, with 3 properties, 1 finished inspection and 9 photo records, which share 2 photo files. The main-screen flow makes such records. The page counts files, so it says 2.

Not proven: what the app's own restore leaves on the disk when the power fails right after it ends. RestoreSwapTest and RestoreBackTest cover each step of it without Android.

### Holds of the emulator
First hold, 21:31Z to 23:18Z: the runs before the repair, and `restore-3a`. Second hold, 23:56Z to 01:12Z: both trials, the flow, part 1 and all rows by hand, without a break. Only the second hold counts as evidence for A2, A3 and A10.

### Restore flow (A2)
Run `restore-4a`, 2027-01-02T00:00:14Z to 2027-01-02T00:17:08Z, driver exit 0, last line of the driver `job: 0 left`. Emulator Pixel_6, serial emulator-5580, API 35. APK sha256 `9d925b2f562840f50786b3be8074100ab95982b7e3c9ec01bec8b18030b92ed4`, built by the DoD on the run commit.
`ui-verify-restore.ps1` has sha256 `a3c5d651fa967a4de88f036865cc83b8ebfd0285c27668608fe756b34f0dfde6`, `ui-verify-steps.ps1` has `2fd9af12cd1a4f89d44a8778265d923f94c57fecc3dc26bec9de2dd333c291e3`. The second one is the file of the folder `flow-2` of the prototype, and it is equal to the one that T5-RESTORE-PAGE-CHOOSE ran. The first one holds each line of the one of that card, and only added lines.
One line is added to the file of `flow-2`: before the Back of the row `closed`, the flow closes the keyboard if Android reports that it is open. An earlier run, `restore-1a`, stopped at that row, because that Back closed only the keyboard. That run had not reached the part that changes data, and its rows do not count.

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| leave-asked | above:Discard the password?\|The password that you entered on this page will be lost., seen:The password that you entered on this page will be lost., seen:Cancel, seen:Discard password, no:maple | above:Discard the password?\|The password that you entered on this page will be lost.=True, seen:The password that you entered on this page will be lost.=True, seen:Cancel=True, seen:Discard password=True, no:maple=True | leave-asked.png sha256 `4dbba0c9cdff33a3c33637643d54313811ee2f61eb512ad5029c3857f04dd43e` | Met |
| leave-kept | seen:maple, no:Discard | seen:maple=True, no:Discard=True | leave-kept.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| leave-discarded | no:Restore encrypted backup, no:Discard, no:Last verified backup | no:Restore encrypted backup=True, no:Discard=True, no:Last verified backup=True | leave-discarded.png sha256 `9135bbe9c7c5044311df7000e91d3215729fb2d8f068d63c45f8d033204f1e51` | Met |
| left | above:Backups are encrypted\|Restore encrypted backup, seen:Restore encrypted backup, no:Choose a backup, no:Repeat the password, no:Schedule | above:Backups are encrypted\|Restore encrypted backup=True, seen:Restore encrypted backup=True, no:Choose a backup=True, no:Repeat the password=True, no:Schedule=True | left.png sha256 `e9ef9d4cc4d5a59af32ea33f7589f91147204b5688b072caf00377265eb5a281` | Met |
| file | above:File: restore-flow.mibk\|Backup password, above:Backup password\|Show, above:Show\|Check the backup, above:Check the backup\|Choose another backup, seen:Choose another backup, off:Check the backup, no:Last verified backup, no:Schedule | above:File: restore-flow.mibk\|Backup password=True, above:Backup password\|Show=True, above:Show\|Check the backup=True, above:Check the backup\|Choose another backup=True, seen:Choose another backup=True, off:Check the backup=True, no:Last verified backup=True, no:Schedule=True | file.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| shown | above:maple\|Hide, seen:maple, seen:Hide, seen:Check the backup, on:Check the backup | above:maple\|Hide=True, seen:maple=True, seen:Hide=True, seen:Check the backup=True, on:Check the backup=True | shown.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| hidden | seen:maple, seen:Show, no:Hide, on:Check the backup | seen:maple=True, seen:Show=True, no:Hide=True, on:Check the backup=True | hidden.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| question | above:Discard the password?\|The password that you entered on this page will be lost., seen:The password that you entered on this page will be lost., seen:Cancel, seen:Discard password, no:maple | above:Discard the password?\|The password that you entered on this page will be lost.=True, seen:The password that you entered on this page will be lost.=True, seen:Cancel=True, seen:Discard password=True, no:maple=True | question.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| kept | seen:Show, no:Hide, seen:Check the backup, on:Check the backup, no:Discard | seen:Show=True, no:Hide=True, seen:Check the backup=True, on:Check the backup=True, no:Discard=True | kept.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| discarded | seen:Restore encrypted backup, no:Backup password | seen:Restore encrypted backup=True, no:Backup password=True | discarded.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| empty | seen:Hide, seen:Check the backup, off:Check the backup, no:maple | seen:Hide=True, seen:Check the backup=True, off:Check the backup=True, no:maple=True | empty.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| refused | above:This backup version or scope is not supported, or the file is not a backup\|Your data on this device is unchanged, above:Your data on this device is unchanged\|Choose another backup, seen:Choose another backup, no:Backup password | above:This backup version or scope is not supported, or the file is not a backup\|Your data on this device is unchanged=True, above:Your data on this device is unchanged\|Choose another backup=True, seen:Choose another backup=True, no:Backup password=True | refused.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| negative | above:Your data on this device is unchanged\|This backup version must exit 1 | exit 1, ASSERT FALSE above:Your data on this device is unchanged\|This backup version | negative.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| again | seen:File: restore-flow.mibk, off:Check the backup, no:This backup version | seen:File: restore-flow.mibk=True, off:Check the backup=True, no:This backup version=True | again.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| gone | above:Backup provider unavailable\|Your data on this device is unchanged, above:Your data on this device is unchanged\|File: restore-flow.mibk, above:File: restore-flow.mibk\|Try again, off:Try again, on:Choose another backup | above:Backup provider unavailable\|Your data on this device is unchanged=True, above:Your data on this device is unchanged\|File: restore-flow.mibk=True, above:File: restore-flow.mibk\|Try again=True, off:Try again=True, on:Choose another backup=True | gone.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| closed | seen:Restore encrypted backup, no:Backup password | seen:Restore encrypted backup=True, no:Backup password=True | closed.png sha256 `4578add5b5f4e38e24a41679393b578453935b6e2da261d035e76efe08a99bc8` | Met |
| wrong | above:The app could not open this backup\|Your data on this device is unchanged, seen:Enter the password again, seen:Choose another backup, no:Backup checked | above:The app could not open this backup\|Your data on this device is unchanged=True, seen:Enter the password again=True, seen:Choose another backup=True, no:Backup checked=True | wrong.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| good | above:Backup checked. Its files are complete\|File: myinspection-backup-, above:File: myinspection-backup-\|Backup made, above:Backup made\|All app data, format 1, no:Data up to, no:Couldn | above:Backup checked. Its files are complete\|File: myinspection-backup-=True, above:File: myinspection-backup-\|Backup made=True, above:Backup made\|All app data, format 1=True, no:Data up to=True, no:Couldn=True | good.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| effects | above:The restore deletes the records and photos\|Records and photos that are not in the backup are lost | above:The restore deletes the records and photos\|Records and photos that are not in the backup are lost=True | effects.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| cancelled | seen:File: myinspection-backup-, seen:Show, no:Backup checked, no:Private files | seen:File: myinspection-backup-=True, seen:Show=True, no:Backup checked=True, no:Private files=True | cancelled.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| ask | above:Back up current data first\|Type RESTORE to confirm, above:Type RESTORE to confirm\|Replace records and photos on this device, off:Replace records and photos on this device | above:Back up current data first\|Type RESTORE to confirm=True, above:Type RESTORE to confirm\|Replace records and photos on this device=True, off:Replace records and photos on this device=True | ask.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| later | seen:Restore encrypted backup, no:Backup checked | seen:Restore encrypted backup=True, no:Backup checked=True | later.png sha256 `5611ba09c9adb46f17591000331b914ce70d6399ce1d7a808fc80003861f8cf0` | Met |
| word | seen:restore, seen:Replace records and photos on this device, off:Replace records and photos on this device | seen:restore=True, seen:Replace records and photos on this device=True, off:Replace records and photos on this device=True | word.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| ready | seen:RESTORE, seen:Replace records and photos on this device, on:Replace records and photos on this device | seen:RESTORE=True, seen:Replace records and photos on this device=True, on:Replace records and photos on this device=True | ready.png sha256 `c35bacdb98b522206335afa5b9baffd2e4e3352a40749bb747e469cd403af514` | Met |
| kept-old | above:Current data restored safely\|The backup was not restored. The app has the same data as before, seen:OK, no:Backup restored, no:Private files, no:Schedule | above:Current data restored safely\|The backup was not restored. The app has the same data as before=True, seen:OK=True, no:Backup restored=True, no:Private files=True, no:Schedule=True | kept-old.png sha256 `666d8219583ff5cfdc6c084cbe5c8af4d244982da1dfccc303b81ece9d9d589a` | Met |
| restored | above:Backup restored\|The app now has the data of the backup, seen:OK, no:Private files, no:Schedule | above:Backup restored\|The app now has the data of the backup=True, seen:OK=True, no:Private files=True, no:Schedule=True | restored.png sha256 `f42be3b9d359f7f57b8519b17e8d26243180a5dcd0592e01d1ca7aa38fe04ae5` | Met |
| list | seen:Add property, no:Backup restored | seen:Add property=True, no:Backup restored=True | list.png sha256 `e29294078f1a2fe9a894f9e74b1480bd525f8ea9bba1662453dc097992258f4f` | Met |
| video | finished file that lasts to the list tap (907.3 s) | 917.8 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `4d56b532ba5be7421d9c1593699242a2766afb3abe4e1c01987527ea97dcd3d1` | Met |

The processes that ended:
- process 13797 ended; the app opened by itself: True
- process 19694 ended; the app opened by itself: True

- secure windows of the app: 2 of 2
- secure windows of the app: 2 of 2
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 1 of 1
- the entry is drawn as letters, 44 px high, drawn-letters.png sha256 e1dfaa191a8a71601a8ec2aa27c8def471d01f081dcc1387040dd80cd906834c
- the entry is drawn as dots, 9 px high, drawn-dots.png sha256 bfd930cc8f7dcb5e9851b3274bed269cc809bd962b015f94cb38b79e6cc23b7e
- secure windows of the app: 2 of 2
- secure windows of the app: 2 of 2
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1
- secure windows of the app: 0 of 1

Pictures of the flow with the same sha256, `c35bacdb98b52220` and so on, are black: the page is secure, and adb cannot take a picture of it. For these rows the dump of the page is the proof. The rows by hand below hold pictures from the console of the emulator.

With exit 0 the flow found after the failed restore each row, each photo, the receipts and the setting as just before the request. After the good restore it found each row and each photo as at the time of the backup, one receipt less, and the changed setting. At its end it found the files of the app as before.

### Rows by hand (A3)
One run `hand-2`, 2027-01-02T00:21:53Z to the row `end` at 2027-01-02T01:12:25Z, on the emulator with its window, serial emulator-5580, the same APK `9d925b2f562840f50786b3be8074100ab95982b7e3c9ec01bec8b18030b92ed4`. The pictures come from the console of the emulator, because adb gives a black one.

| Row | Observed | Capture | Result |
|---|---|---|---|
| leave | No picker. On the return the page showed the good backup | hand-2/leave.png sha256 `9df135a511ed86fb730acb59663b2647cee588735a7d3e51addb2c57b2e11c60` | Met |
| damaged | 204769 bytes, the copy 203769. `This backup file is damaged or not complete`, `Your data on this device is unchanged`, `Choose another backup` | hand-2/damaged.png sha256 `8ebc15b3cf4017fc945e3a0957375b427634164474d0ea87a469d2a187b550b3` | Met |
| new activity | Font scale 1.3, process 5211 after 5211. Same good backup, entry empty, button off | hand-2/newact.png sha256 `16340733ad0359cf28925f08447b7f828cf4e07c753090d9ed67cdf3825d76b5`; hand-2/newact-top.png sha256 `366f1d8a9a38aaf8bb4f6410d09060175b9a495769d47fec8c6bf295549fe458` | Met |
| backup first | The good backup waited, no password. `Backup restored`. 10 After Street was in the data before and is gone. The new file is in Download with the sha256 of its save | hand-2/first-word.png sha256 `47357c6e5f98a5b7752db14d14c6e26983c29499808f4306d334f81ad8087088`; hand-2/first-restored.png sha256 `f2e1586b31f7a132c99091a8a812fa296026b6b62af1e1e28b995512c361bd54` | Met |
| backup runs | Dump: entry RESTORE, the line `A backup is running`, button off. Stored after the dump: INTERRUPTED. After its end: entry empty, button off; after a new word the button is on and the restore is good | hand-2/runs.png sha256 `1e1d9110c40c1f1ad974bc8b09bf2d714d673648b83d71b6b5815050229fc337`; hand-2/runs-end.png sha256 `e3d8349dbd305f5fff1f25b36d9200d0d00c9b970d7a398440e3de4d585976cb`; hand-2/runs-restored.png sha256 `a0ab3c7c4659016dfdde207fc641ef9d9772705d6201ceea63108eb5712c5da9` | Met |
| backup failed | The line with `The file you chose already has content, so the app did not change it` stands above the word. Button on after the word. sha256 of the file before and after `02a86631551cd53751bbae05b51b78786c43c0c1678c8829f14643fbefd851dc` | hand-2/failed-line.png sha256 `72688ed74bf84a5fbb22fba22b56a76ee67c2d2ce015b418c7a4d2d0c633b1c6`; hand-2/failed-word.png sha256 `6df13a1b2ed5176c08ad46c3eb22d05d61f2b64384e972fc0329fbbf97164c05` | Met |
| little space | 409576 KB free. Without a scroll: the reason, `Your data on this device is unchanged` and the good backup. Entry empty, button off, same process, records and photos as before. Then with space: `Backup restored`, no password asked | hand-2/space.png sha256 `a5fa9a771079cc815caca317385cc897b9af25ec2687d8fcdf5bd2e8c3ebb0c8`; hand-2/space2-restored.png sha256 `0ada4c8cdb2c0c8075f7faf92d1442ce2d38b1990c498f32b7129009b505cc40` | Met |
| two taps | `Backup restored` once. 10 After Street is there again. After OK and a new start the app says nothing | hand-2/twotaps-restored.png sha256 `de43d5e738aa394b16e0ae3c958aba2b46d172a962b32beda1c2cd5bbcd179ae` | Met |
| leaves | Android did not open the app. A background job, without a page, left `RESTORED` (after 1 s). Then `Backup restored`. After OK the page Properties shows | hand-2/leaves.png sha256 `b25c2b467c24c6c3a4a0f9ffdc41ce8094f56dde8827ae7a49ab1e70694a1c7d`; hand-2/leaves-after.png sha256 `c5f6160d3141f907f46dccb2f0f3e16998e209508bc2d5e3c13ea5a36e839ced` | Met |
| report | PDF `91a190b4ccd203f12bbadcabf01aeff937d3b27b05b5d79adfd1a94172a7e83a`. After the restore each PDF file has its name and sha256. The page offers Generate PDF, and one tap made the report again | hand-2/report-restored.png sha256 `041ec34c8dca5de4aa7f833e35c36c3700cbd4829949b37ecfaf8ff3b2ac6574`; hand-2/report-sheet.png sha256 `1cf114fde35e975e53694ff5b9f4c2a0c7d4730ecac88285dc60c95612b161e1`; hand-2/report-again.png sha256 `4cf2821fbe58838094c70d1e6ab282527aa4f057d9f57dda8e36dc81fa505776` | Met |
| look | Page with a good backup and text after a restore, in light, dark and font scale 2.0, in overlapping pictures. The lane looked at them: each line and control is whole in one of them | 22 pictures, list below | Met |

Steps that the card leaves open, or that differ:
- Backup runs: a shell script on the emulator tapped, typed and took the dump. Eight empty loops in the shell slowed the backup. They change no file of the app. This row ran three times. In the first two tries the dump was taken while the backup ran, but the script then ended with an error, so the row stopped. The second try showed exit code 143, which means that a signal ended the script. Its last command sent that signal to the loops. Without that command the third try ended with 0. No loop was left, and both backups ended VERIFIED. The loops now end by their own time limit. The table holds the third try. Row report ran three times. The first try made the tenant report, and the app said Report ready. An earlier run had made the same report, so the file kept its name, and the script stopped because it looked for a new name. That try made no restore. The second try stopped before a report, because the script tapped a choice that was already chosen. The third try makes the landlord report, which had no file.
- Leaves: the app has one job, its daily photo cleanup, and WorkManager puts a job off that is not due. So, while the app did not run, the script moved the last run of that job back by two days in `no_backup/androidx.work.workdb`. Then `cmd jobscheduler run -f` started it.

What each restore changed and kept. "Wanted" is each row of each table but the two receipts, and each photo file that an active record names, read at the time of the backup. A is the first backup, B the one with 10 After Street, D the one after the report.

| Row | Wanted | Records and photos equal | Setting Photo quality equal | Unpacked files left | Verified backups |
|---|---|---|---|---|---|
| first | A | True, `e1768d04ab4206b6` | True, `87460b510fa776c8` | none | 0 |
| runs | A | True, `e1768d04ab4206b6` | True, `87460b510fa776c8` | none | 0 |
| space1 | A | True, `e1768d04ab4206b6` | True, `87460b510fa776c8` | yes, the good backup waits | 0 |
| space2 | A | True, `e1768d04ab4206b6` | True, `87460b510fa776c8` | none | 0 |
| twotaps | B | True, `885b4eacd3748b00` | True, `87460b510fa776c8` | none | 1 |
| leaves | A | True, `e1768d04ab4206b6` | True, `87460b510fa776c8` | none | 0 |
| report | D | True, `e1768d04ab4206b6` | True, `87460b510fa776c8` | none | 0 |

State before the first row and after the last row:

| Value | Before | After |
|---|---|---|
| Font scale, dark mode, Download | 1.0, no, inspection-skeleton.pdf | 1.0, no, inspection-skeleton.pdf |
| Files in the four folders | 13 | 13, each with the same sha256 |
| Free KB in /data | 8618356 | 8618148, difference 0.2 MB |

Pictures of the row look: page-light-1.png `ac2b80dd0de4255f`, page-light-2.png `e858d5371b8ccc49`, page-light-3.png `025a4fa92f84bb1e`, page-light-4.png `aecd57a985df19ef`, page-dark-1.png `74bdb2d947b8e14f`, page-dark-2.png `39abf7758ecd42fb`, page-dark-3.png `38eb62884f7eb8a3`, page-dark-4.png `97dd017b7894f081`, page-large-1.png `94c17f0323b0b806`, page-large-2.png `ab7821847196a8c9`, page-large-3.png `73295df84ab24ea8`, page-large-4.png `830ac62f5936550f`, page-large-5.png `30e372117b90c050`, page-large-6.png `a50c5d60b3cef417`, page-large-7.png `52ef8b82b3896cc0`, page-large-8.png `533a00c37ac71cac`, page-large-9.png `4b28c1dc54502693`, page-large-10.png `585c92846862a9a3`, page-large-11.png `c18656177f2157e1`, text-light-1.png `8f9f3b718d953c69`, text-dark-1.png `430f48e255897422`, text-large-1.png `1eda14544530667c`.

### Part 1 of the main-screen flow (A10)
Run `part1-3a`, 2027-01-02T00:17:09Z to 2027-01-02T00:20:57Z, driver exit 0, last line `job: 0 left`, the same APK. The whole diff in `navigation/` and `AppRoot.kt` is the entry of this page:

```diff
diff --git a/android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt b/android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
index 0bec97752..3fda36047 100644
--- a/android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
+++ b/android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
@@ -124 +124 @@ fun AppHost(services: AppServices) {
-                    AppPage.RESTORE_TASK -> RestoreScreen(services.restoreRun) { if (navigation.top.page == page) go(navigation.pop()) }
+                    AppPage.RESTORE_TASK -> RestoreScreen(services.restoreRun, services.backupRun) { if (navigation.top.page == page) go(navigation.pop()) }
```

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `f6b071d256aeb5c9bcb6529d4b7105b47ea4c1860d872e66246e96a8081ae020` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `c2621aaebee9e4c7350b46036d67fcadead579ba96bd62ddfac10e9ff619fd8f` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `51bd87e25f99a08c0eb90e2e46828c83c9d6ca949a1bfce8ae4f8f229fa8aa81` | Met |
| quality-Low | above:Photo quality\|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality\|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `a12cd63d1e42849df625baa488a981f73db8234b19d877fbed5ff5369ccea141` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `c54a97f1bfb91d7414b0ab6aa5aff27304e96f88fe69ea194dc433077578963c` | Met |
| quality-Medium | above:Photo quality\|New photo quality, seen:Medium, no:Schedule, no:Settings | above:Photo quality\|New photo quality=True, seen:Medium=True, no:Schedule=True, no:Settings=True | quality-Medium.png sha256 `d433ef4cbe98cdb16434028e4adf6d4d6178ee6aa1c16c60984d79043243ba66` | Met |
| left-Medium | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Medium.png sha256 `c54a97f1bfb91d7414b0ab6aa5aff27304e96f88fe69ea194dc433077578963c` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `f13d6ce2fc5f3d5a2682b843996fa7cafb310c38cf0b22fa21e884ecd2b0c1f8` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `1be8d8414a50252a16ecefdd5e508a2037536e1c5ff2270488405f5805bbf8af` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `3cca167896afd4b8fb4e154d0ee63f3443b5376d34d8fbf0429654b5bff4e9b5` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `3cca167896afd4b8fb4e154d0ee63f3443b5376d34d8fbf0429654b5bff4e9b5` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `153531c67f30f930bdd3a39fd804ad27ba031e1b91e38f4209dde1128cfaa23a` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `153531c67f30f930bdd3a39fd804ad27ba031e1b91e38f4209dde1128cfaa23a` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `8d98bdbc1dadb2abf45562914d1a898598fd345ca7590cb124de2a26106f7622` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `401759c2e70c39e447a762345cae86561e6eb01d81c4b46d8b5f1e99fbcab8ff` | Met |
| video | finished file that lasts to the step-3 tap (135.3 s) | 143.4 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `eac2df24cfc0d6a5dc46c717e58bc323302c01b19e8762539382903d4bae048a` | Met |
