---
id: T5-RESTORE-COMPOSITION
title: The app holds one restore run on its own database and folders, and it can end its process and open again
status: todo
depends_on: [T5-RESTORE-COMMIT, T5-BACKUP-COMPOSITION, T5-BACKUP-ANDROID-DOCUMENT]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/RestoreComposition.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/platform/composition/TemplateAssetProbeActivity.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppCompositionTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/RestoreSwapTaskTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/restore/RestoreRunTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/AppRootTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/PhotoOrphanCleanupWorkerTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoOrphanCleanupWiringTest.kt
  - specs/tasks/T5-RESTORE-COMPOSITION.md
plan_ref: plans/backup-restore.md
sweep: "On fff15a35b, git grep finds the internal AppComposition.compose in TemplateAssetProbeActivity.kt:47, AppRootTest, PhotoOrphanCleanupWorkerTest and AppCompositionTest. BackupProbeActivity.kt:36 and ReportExportProbeActivity.kt:33 call the form with a Context, which does not change. PhotoOrphanCleanupWiringTest is the only test that reads the source of AppComposition.kt. No code of the app ends its process. The recovery task and the restore run get their swap from the one function restoreSwap. No verify skill covers a file of this card."
requirements:
  - R1. AppServices shall hold one RestoreRun of its own assembly, with a OneRun that no backup uses, and shall still name no database, context, file or path.
  - R2. The composition shall build no RestoreRun while a recovery task is pending.
  - R3. A check shall unpack into the staging folder `staging/restore`, which the next start of the app empties. It shall read the free space of the folder that holds the media root, because Android reports 0 bytes for a folder that does not exist.
  - R4. A request shall go into the restore journal that the recovery task of the next start reads, for the database file that the app has open and for the media root of PhotoRuntimeStorage.
  - R5. A request shall wait at most 30 seconds for the writes of the app.
  - R6. WHEN the run ends the process, the app shall ask Android to open its main activity in a new task, and shall end its process without a shutdown hook as soon as Android answers or refuses, and at the latest 5 seconds after it asked.
  - R7. The checks, the deletions and the request shall run on threads of their own, and the functions that start these threads shall catch nothing that the run throws.
forbid:
  - A page, a button or a text
  - A change under android/core/src/main, to a frozen path, to a manifest, or a new dependency
  - A second RestoreRun from AppComposition.forProcess, or a debug probe that calls a function of its RestoreRun
  - Any use of a physical phone, adb kill-server, or an adb device call without -s
non_goals:
  - "A restore on a device, and the proof that the app opens again: T5-RESTORE-PAGE-CONFIRM"
  - "The end of the last restore for the page after the restart: T5-RESTORE-END"
acceptance:
  - "A1 [R1][R2] AppCompositionTest - the services hold the run that compose got, no banned type is reachable, and a pending recovery builds no run (dod)."
  - "A2 [R3] RestoreSwapTaskTest, a check unpacks a backup into the folder of a restore, which the next start empties. The media folder does not exist in this test (dod)."
  - "A3 [R6] RestoreSwapTaskTest, the process ends after the app asked Android to open it again, also when Android refuses or does not answer (dod)."
  - "A4 [R4] PhotoOrphanCleanupWiringTest reads that the restore gets the database path of the same name that the driver opens (dod)."
  - "A5 [R1][R4][R5][R6][R7] The run gets a OneRun of its own and its swap from restoreSwap, with the same database and media root. The limit of a request is 30_000 ms, and the default limit of startAgain is 5_000 ms. The work of OneRun and of RestoreRun starts a thread and has no catch. endProcess has the type Nothing and calls Process.killProcess and then Runtime.halt (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and the new signatures. Its restore run uses another staging folder, its startAgain throws an error in place of the end, and its compose gives the run another database path. The tests of A2, A3 and A4 fail on an assertion."
  - "A7 [R1] StoragePlacesTest passes without a change, so the card adds no class that asks Android for a place to keep data (dod)."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoOrphanCleanupWiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.AppRootTest" --tests "nz.myinspection.app.feature.restore.*" --tests "nz.myinspection.app.media.PhotoOrphanCleanupWorkerTest" --tests "nz.myinspection.app.platform.StoragePlacesTest" --tests "nz.myinspection.app.platform.composition.*" :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: The named tests pass, lint reports no error and the debug app is built. The run starts no device. With the test commit of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail as named - the staging folder is the one of the backup, or the free space is the one of a folder that is not there (A2); the process goes on after a refusal of Android, waits for ever for its answer, ends before the app asked, or does not wait for the request to Android (A3); the restore gets another database name (A4)
doc_sync: None after merge.
---

# T5-RESTORE-COMPOSITION

## Deliverable
`AppServices.restoreRun`. No page uses it yet, so no user sees a change, and no user can start a restore.

## The data of the user when a step fails
No page calls the run in this card. This table says what holds as soon as one does. The tests of core are on master, this card does not change them, and CI runs them.

| What fails | The present data | Test |
|---|---|---|
| The check of a backup: the password, a damaged file, too little space, a database that the app cannot use | Unchanged. The check unpacks beside it | RestoreFilesTest, `the numbers of a backup stand beside the live ones, and the check changes no live file` and `a backup that the app cannot use gives its reason, and says if files of it stay`; A2 |
| The process ends during a check | Unchanged. The next start empties `staging/restore` | RestoreSwapTaskTest, `a start ends an unfinished restore in the folders of the app and keeps the markers of the report import` |
| The writes of the app do not end in 30 seconds | Unchanged. Nothing was asked, and the app writes on | RequestRestoreTest, `while something writes for too long nothing is asked, and the app writes on` |
| The request does not stand: too little space, or the journal cannot be written | Unchanged, and the app writes on | RequestRestoreTest, `during a request nothing writes, and only after a request that does not stand the app writes on` |
| The request stands, and Android refuses the new start or does not answer | Unchanged until the next start. The user makes it, or Android makes it for a reminder or the daily photo cleanup | RestoreRequestTest, `a request stands or it is not there, wherever the process ends or an operation fails`; A3 for the end of the process |
| The process ends during the request, or the request throws | Unchanged until the next start. The app ends its process after an exception. The next start does the whole restore, or opens the old data | RestoreRequestTest, the test above; RestoreRunTest, `a request that can stand ends the process, and the page never says that the data is unchanged` |
| The next start refuses the backup: too little space, other files, or a failed check in the live place | The old data. The unpacked backup is deleted | RestoreSwapTest, `data that cannot be used stays out of the live place`; RestoreCheckTest, `data that does not pass the check in the live place gives every old byte back` |
| The next start fails in the middle of the swap | No database opens until a start has finished the swap or the way back; the app shows `Records are closed`. Then wholly the old data or wholly the new data | RestoreSwapTest, `the data is wholly new or wholly old, wherever the process ends or an operation fails`; RestoreBackTest, `the way back can end or fail at each operation, and the next start finishes it` |
| The process ends, or a deletion fails, after the new data counts | Wholly the new data. The old data is deleted, and no start brings it back | RestoreBackTest, `after the end the new data stays, and a failed deletion does not keep the app closed` |

## Decisions
- **`Process.killProcess(Process.myPid())` ends the process.** It sends SIGKILL, which no code can catch, and no shutdown hook runs. Android ends an app in this way after a crash (`RuntimeInit.KillApplicationHandler`). `Runtime.halt` follows for the case that the signal did not end the process, and then an error. So the function never returns. `finish()` would leave the process alive, and `Runtime.exit` would wait for the shutdown hooks.
- **The app asks for its new start before it ends.** `Intent.makeRestartActivityTask` clears the old task, so no old page comes back. Android refuses the start if the user has left the app. Then the next start does the restore, also one that Android makes for a worker.
- **The app waits at most 5 seconds for that answer.** The call goes to the system process. Without a limit a call that hangs would keep a process alive that may not write any more.
- **A process that still lives for a moment cannot harm the data**, because the write gate and the photo files stay closed after a request that can stand (T5-RESTORE-QUIET-WRITES, T5-RESTORE-QUIET-PHOTOS).
- **No foreground service for a check** (decision D2 of 2027-01-01, 2.11). A check can take minutes, and Android can end a process in the background. Then nothing is lost: the next start empties the staging folder, and the user chooses the backup again. A service would need a notification with its own text.
- **The restore has its own `OneRun`.** A backup and a check of a restore can run at the same time, because they have two staging folders. A request during a backup waits up to 30 seconds, and then the text says that the app is still writing.
- **30 seconds** are long for a photo and short for a user who waits. After it the user can ask again without the password.
- **The swap of the run is another object than the swap of the recovery task.** Both work on the same folders, and the journal is on the disk.
- **The run finds its folders when the composition builds it.** A storage that `AppStoragePolicy` refuses has kept the app in Maintenance before that, because the recovery task asks the same policy first.
- **The threads of the run are no daemons**, as in `BackupComposition.kt`. A new thread takes this value from the thread that starts it.
- **If Android cannot start a thread, nothing is lost.** For a check, `OneRun` ends the run on the main thread, with UNEXPECTED. The deletion then runs there too. It finds only what an earlier check could not delete, because this check unpacked nothing, so the main thread waits for few files or none. For a cancel or a request, the exception ends the app. Nothing was asked then, and the next start empties the staging folder.

## Not proven
- No run on Android. T5-RESTORE-PAGE-CONFIRM shows on the emulator that the process ends and that the app opens again. IF it does not open again there, THEN the user opens it, and the restore still happens.
- The end of a real process. The tests put an error in its place.

## Order
T5-RESTORE-COMMIT is merged. It runs before T2-CAP2-DB-BEGIN-GUARD, because both change `TemplateAssetProbeActivity.kt` and `PhotoOrphanCleanupWiringTest.kt`. It runs beside T5-BACKUP-PAGE, T5-BACKUP-ENTRY-FORM and T5-BACKUP-ACTION, which share no file with it.

## Drafting evidence
Run of 2027-01-01 on fff15a35b with the prototype, through Gradle: the `dod_command` of this card. Exit code 0 after 377 s. 46 tests in 13 classes passed and none was skipped, lint reported no error and no warning in a file of this card, and the debug app was built. So the prototype compiles with T2-CAP2-SVC-PHOTO-LEFTOVERS and the other cards of 2027-01-01.
Runs of 2026-12-30 on cfd35fbc0 with the prototypes of the later restore cards, with the Kotlin 2.4.10 compiler and TestNG, without Gradle. They were not repeated on fff15a35b, so the lane takes its own RED receipt and its own mutants.
- RED, the stub of A6: the tests of A2 and A3 fail on an assertion. The test of A4 fails too with another database name in `AppComposition.kt`.
- Mutants: 6 of 6 of `RestoreComposition.kt` and the stub fail the test that the front matter names. The seventh, another database name, is the RED of A4.
The prototype differs from the one of 2026-12-30 only in the place of `unused()` in `RestoreRunTest.kt`, which is now at the end of the class after the tests of T5-RESTORE-COMMIT.

## Size estimate
The prototype changes 110 lines by `git diff --numstat` on fff15a35b, added/deleted.
- Main source, 54: `RestoreComposition.kt` 43/0, `AppComposition.kt` 8/3.
- Debug source, 2: `TemplateAssetProbeActivity.kt` 1/1.
- Tests, 54: `RestoreSwapTaskTest.kt` 25/1, `AppCompositionTest.kt` 6/5, `RestoreRunTest.kt` 10/0, `AppRootTest.kt` 2/1, `PhotoOrphanCleanupWorkerTest.kt` 2/1, `PhotoOrphanCleanupWiringTest.kt` 1/0.

The budget of 120 is the stop limit of the owner. The card file does not count. 10 lines are left for a review repair.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports. The split is then: `startAgain` and the test of A3, about 16 lines, go into a card of their own before T5-RESTORE-END, and until it is merged the user opens the app after its process has ended.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, the named tests pass, lint reports no error and the debug app is built.

## Attempt evidence
The RED commit is `4629d9e20`. The app code is in `a0a4d4c58`. Each commit after it changes only this card.
The size is 113 changed lines by `git diff --numstat` against master `d71318e0e`, the card file not counted.

| Item | Proof | Result |
|---|---|---|
| A1 | `AppCompositionTest` in the `dod_command`: `assertSame(restore, ready.services.restoreRun)`, `RestoreRun` in the walk of the services, and `restore = { fail(...) }` with a pending recovery | exit 0 on `a0a4d4c58`, 46 tests in 13 classes, 0 failed, 0 skipped |
| A2 | `RestoreSwapTaskTest`, `a check unpacks a backup into the folder of a restore, which the next start empties` | exit 0 on `a0a4d4c58`, 46 tests in 13 classes, 0 failed, 0 skipped |
| A3 | `RestoreSwapTaskTest`, `the process ends after the app asked Android to open it again, also when Android refuses or does not answer` | exit 0 on `a0a4d4c58`, 46 tests in 13 classes, 0 failed, 0 skipped |
| A4 | `PhotoOrphanCleanupWiringTest` reads the call of `restoreRun` with `PhotoRuntimeStorage.DATABASE_NAME` | exit 0 on `a0a4d4c58`, 46 tests in 13 classes, 0 failed, 0 skipped |
| A5 | The lines of `RestoreComposition.kt` and `AppComposition.kt`, listed below | read |
| A6 | The `dod_command` on `4629d9e20`: exit 1, 46 tests in 13 classes, 3 failed, 0 skipped. Lint and the build of the debug app ended without an error | RED |
| A7 | `StoragePlacesTest` in the `dod_command`. The diff does not change it | exit 0 on `a0a4d4c58`, 46 tests in 13 classes, 0 failed, 0 skipped |

The failures of A6, each on its assertion:
- A2: `expected [...\no_backup\staging\restore] but found [...\no_backup\staging\restore-test]`
- A3: `Expected an exception of class ...End to be thrown, but was java.lang.IllegalStateException: the app does not ask Android and does not end yet`
- A4: `a restore must replace the database that the app opened`

### What A2 reads back
The test makes a live database with the text `live`, and no media folder. The check gets a real archive.
- In the middle of the check, the test copies all files to a second root. There `restore/myinspection.db` has the 64 bytes of the backup. The only opened file is in `staging/restore`.
- The check ends with `filesStay = false`. Then the first root holds one file, the database, with the text `live`.
- The recovery task runs on the second root, as the next start after a process that ended in the check. Then that root also holds one file, the database, with the text `live`.
The last step is a loop over the two roots. It compares the list of all files and their text, so a file that stays in `staging/restore` or in the journal fails it.

### What A3 runs
The test is a loop over four cases: Android answers after 200 ms, Android refuses, Android does not answer, and an interrupt of the waiting thread. In each case `end` runs once. The refusal reaches no exception handler of the thread, because that would be a crash on Android.

### A5 by line
| What | Line |
|---|---|
| A `OneRun` of its own | `restoreRun`: `OneRun(::onThread) { it() }`. `backupRun` makes another one |
| The swap comes from `restoreSwap` | `restoreFiles`: `restoreSwap(environment, database, media, syncDirectory, open)`. `startupRecovery` calls the same function |
| The same database and media root | Both calls in `AppComposition.kt` give `app.getDatabasePath(PhotoRuntimeStorage.DATABASE_NAME)`. Both media roots are `PhotoRuntimeStorage.from(app).mediaRoot` |
| The limit of a request | `WAIT_FOR_WRITES_MS = 30_000L` |
| The limit of the new start | `startAgain`: `limitMs: Long = 5_000`. `restoreRun` gives no other value |
| A thread, and no catch | `onThread` is the work of `OneRun` and of `RestoreRun`. It has no `try` |
| The end of the process | `endProcess(): Nothing` calls `Process.killProcess`, then `Runtime.halt`, then `error` |

### Each failed step, and what is on the disk afterwards
The tests of core in this table ran on `a0a4d4c58` with the other tests of their classes: exit 0, 36 tests in 8 classes, 0 failed, 0 skipped. This card does not change them.

| Step that fails | On the disk afterwards | Shown by |
|---|---|---|
| No free space for the check | The live data as before. No unpacked file | RestorePackageTest, `each refusal has its own reason and leaves no file`; RestoreFilesTest, `the numbers of a backup stand beside the live ones, and the check changes no live file` |
| The process dies in the check | The live data as before, and the unpacked files in `staging/restore`. The next start deletes them | A2 |
| The writes of the app do not end in 30 seconds | Nothing is asked, so no file changes. The unpacked backup stays ready | RequestRestoreTest, `while something writes for too long nothing is asked, and the app writes on`; RestoreFilesTest, `after a request that does not stand the same backup can be asked for again, and the next start has its data` |
| No free space for the request | The live data as before. The unpacked backup is whole in `staging/restore` | RestoreRequestTest, `without the free space nothing is asked`: no journal folder is there, and the next request stands. Line: `RestoreSwap.request` returns LOW_STORAGE before its first change |
| The journal cannot be written | The live data as before. The unpacked backup is whole in exactly one place, `staging/restore` or `ready` in the journal. In `ready` the request stands | RestoreRequestTest, `a request stands or it is not there, wherever the process ends or an operation fails` |
| The process dies in the request | As in the row above. The next start opens wholly the old data or wholly the new data | The same test |
| Android refuses the new start, or does not answer | The live data as before, and the backup in `ready`. The process has ended. The next start does the restore | A3 for the end. The same test for the next start |
| The process dies after the request, before or after the app asked Android | As in the row above. No write of the app begins after the request | The same test; RequestRestoreTest, `during a request nothing writes, and only after a request that does not stand the app writes on` |
| The process dies in the swap of the next start | The next start finishes the swap or the way back. Then the data is wholly new or wholly old | RestoreSwapTest, `the data is wholly new or wholly old, wherever the process ends or an operation fails`; RestoreBackTest, `the way back can end or fail at each operation, and the next start finishes it` |

No row loses data. No test cuts the power of a device. The tests record each sync of core, and they end the process between two operations.
All callers in `src/main` use `AppComposition.forProcess`. It keeps the one composition, so no second recovery task runs in the process that asked for the restore.

### Guards and mutants
One Gradle run on `a0a4d4c58` with a copy of the source and of `RestoreSwapTaskTest` for each mutant. The control is green with 7 tests. 9 of 9 mutants fail the named test, each in 1 of 7 tests. The worktree was clean afterwards.

| Guard, loosened form | Failed test | What it found |
|---|---|---|
| The staging folder is `staging/backup` | A2 | The other folder |
| The staging folder is `staging` itself, which holds the markers of the report import | A2 | The other folder |
| The free space is the one of the media folder, which is not there | A2 | `Refused(LOW_STORAGE)` |
| A refusal of Android leaves `startAgain` | A3 | The exception in place of the end |
| No catch on the thread that asks Android | A3 | `crash` in the list of calls |
| `join()` without its limit | A3 | The limit of the test, 120 seconds |
| `end` runs before the app asks | A3 | `end` before `open` |
| No `join` | A3 | No `open` before `end` |
| The outer catch takes only an `Error` | A3 | The InterruptedException in place of the end |

Not in that run:
- Another database name (A4): the RED commit has it, and `PhotoOrphanCleanupWiringTest` fails on its assertion.
- The free space of `staging/restore` in place of the media parent: equivalent. Core makes that folder before it reads the space, and both are on one volume.
- `isDaemon` of the two thread functions: equivalent on Android, because the signal ends each thread, and Android does not end a process when its last thread ends.
- `catch (_: Throwable)` in `startAgain`: the interrupt shows the catch. No test makes `Thread.start` fail without memory, so that an `Error` is caught too is read in the line.
- The two numbers 30_000 and 5_000: read in the lines (A5).

### Verify skills
No verify skill covers a file of this card.

### Not proven
Only T5-RESTORE-PAGE-CONFIRM can show these on the emulator:
- The signal ends the real process, and Android opens the app again.
- A restore works on the real folders of Android, with the real driver, from the check to the new data.
- Android's refusal or silence on a device. The tests put an exception and a sleep in their place.
