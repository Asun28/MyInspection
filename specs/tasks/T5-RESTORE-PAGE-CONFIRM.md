---
id: T5-RESTORE-PAGE-CONFIRM
title: In a debug build the user reads what a restore does, confirms it with a typed word, and the app ends, restores and opens with the result
status: merged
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
