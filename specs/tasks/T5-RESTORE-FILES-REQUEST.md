---
id: T5-RESTORE-FILES-REQUEST
title: Core asks for the restore of exactly the backup that the last check found good, and of no other files
status: todo
depends_on: [T5-RESTORE-FILES, T5-RESTORE-QUIET-WRITES]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/RestoreFiles.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RestoreFilesTest.kt
  - specs/tasks/T5-RESTORE-FILES-REQUEST.md
plan_ref: plans/backup-restore.md
sweep: "On fbbad9a6f, git grep finds no caller of RestoreSwap.request, of requestRestore and of ApplicationAssembly.restoreFiles in the main code. RestoreSwap.request moves the whole folder that it gets and does not look at what is in it. In the main code only the functions gatedWrite, requestRestore, keepingPhotoFiles and photoCleanup take the gate or the photo files, and nothing that runs inside them calls RestoreFiles."
requirements:
  - R1. WHEN the app asks for the restore of a backup, it shall name the CheckedBackup.Ready that the check gave. Core shall call RestoreSwap.request inside ApplicationAssembly.requestRestore only if this object is the present one.
  - R2. A CheckedBackup.Ready shall be the present one from the end of its check until the next check or clear begins. It shall end before the first file is touched, also if that check or clear fails.
  - R3. IF the named backup is not the present one, THEN the answer shall be NOT_ASKED, and neither the swap nor the wait for the writes shall run.
  - R4. IF the answer is null, LOW_STORAGE or NOT_ASKED from the swap, THEN the files shall stay and the backup shall stay the present one, so that the app can ask again without the password.
  - R5. WHEN the app clears the restore, core shall delete the unpacked data and say if something stays.
  - R6. A check, a clear and a request shall run one after the other, each for its whole call. A check or a clear that begins while a request waits for the writes of the app shall run after the answer of that request.
  - R7. WHEN a request ends with STANDS, EARLIER_RESTORE or an exception, core shall remember that end. Each later request, for any backup, shall give the same answer or throw the same exception at once, without a wait and without the swap. A check after that end shall fail before it reads the archive.
forbid:
  - A change to RestoreSwap.kt, RestorePackage.kt, DatabaseCheck.kt, StagingFolder.kt or ApplicationAssembly.kt
  - A comparison by value. Two checks of one file give equal answers
  - A change to context/DESIGN.md, to a frozen path or to a file of the app module, a new dependency or a new permission
non_goals:
  - "The threads that call core, the password in the memory of the app and the state for a page: T5-RESTORE-RUN"
  - "The cancel and the end of the process: T5-RESTORE-COMMIT"
acceptance:
  - "A1 [R1][R4] RestoreFilesTest, after a request that does not stand the same backup can be asked for again, and the next start has its data: too little space, a swap that answers NOT_ASKED, and a write that runs. The next start is the real swap, and it replaces old data (dod)."
  - "A2 [R2][R3][R5] RestoreFilesTest, the swap gets no files but those of the present backup, also when a clear or a check leaves some. Its cases are no check, an earlier check of the same file, a clear that failed, a refused check, a check that left files, a check that threw, and a clear. Each answers NOT_ASKED with no free space, and the swap counts no call (dod)."
  - "A3 [R6] RestoreFilesTest, a clear or a check that begins while a request waits runs after its answer, and the next start has the whole backup. The answer is STANDS, so the check then fails. The test waits for the state of each thread and not for a time (dod)."
  - "A4 [R7] RestoreFilesTest, after a request that can stand each later one has the same end at once, for each backup: STANDS, EARLIER_RESTORE and an OutOfMemoryError of the swap. A check after each of them reads nothing of its stream (dod)."
  - "A5 [R5] In the test of A2 a clear deletes the unpacked data after a good check and also after a check that threw (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and the final signatures. Each request gives null, and a clear deletes nothing and gives false. The tests of A1 to A4 fail on an assertion, and the two older tests of the file stay green."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.Restore*" --tests "nz.myinspection.core.application.RequestRestoreTest"
dod_exit: 0
dod_assert: Every test of the two filters passes. With the test commit of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - each backup is present, each one after some good check, an equal one; a check ends nothing, only after its answer, or only without files that stay; a clear ends nothing, ends it only if it succeeds, or deletes nothing (A2); LOW_STORAGE, NOT_ASKED of the swap or no answer loses the backup, or counts as an end (A1); the request goes past the gate (A1, A3), the gate closes only after it, or the request waits longer than its limit (A1); the check, the clear or the request runs without the lock (A3); no end is remembered, STANDS, EARLIER_RESTORE or an exception is none, another backup gets NOT_ASKED after the end, or a check after the end reads the archive (A4)
doc_sync: None after merge.
---

# T5-RESTORE-FILES-REQUEST

## Deliverable
`RestoreFiles` gets `request(checked)` and `clear()`, and one lock for all its calls. `ApplicationAssembly.restoreFiles` gets the swap and the time limit. No code calls it yet.

The helper `check()` of `RestoreFilesTest` makes a new `RestoreFiles` for each call. It uses one shared object now, because the request needs the object of the check. The two tests of T5-RESTORE-FILES and the comparison of the live files before and after each check stay as they are.

## Why
The swap moves whatever the staging folder holds. After a clear or a check that failed, files can stay there that nobody checked. A user confirms the numbers that a page shows, so the request must be for that backup and no other.

## Decisions
- **The object is the proof, and not its values.** `present` holds the answer of the last good check, and the request compares with `!==`. Two checks of one file give equal answers, but the files of the first one are gone.
- **The backup ends before the first file changes.** So no failure in the middle leaves a backup that counts.
- **The look at the backup comes first.** So a backup that is not the present one gives NOT_ASKED, also with too little space or while the app writes.
- **One lock holds for the whole call of a check, a clear and a request.** So the backup that the request compared is the one that the swap moves, and no second comparison is necessary.
- **The lock cannot make a circle with the gate and the photo files.** A check and a clear take neither of the two. A request waits for them while it holds the lock, and that wait ends after `limitMs`. Nobody who holds one of them calls `RestoreFiles`: `gatedWrite` is internal to core, and core has no such call. A later caller must keep that, and the text of the interface says so.
- **A clear waits for the check or the request that runs.** So a cancel first makes the stream of the check fail, and then the clear gets its turn. T5-RESTORE-COMMIT does both.
- **All calls use one claim of the staging folder.** The first check or clear makes it, and it is held until the process ends. The request passes the same `StagingFolder` to the swap, because a second claim of the folder gives nothing.
- **`clear` is the only public way to delete the files.** The app calls it after an answer that it does not use, and after an exception of a check.
- **`request` deletes nothing after null, LOW_STORAGE or NOT_ASKED.** The unpack of a large backup takes minutes and needs the password. `RestoreSwap.request` reads the free space again.
- **STANDS, EARLIER_RESTORE and an exception are the end.** The gate and the photo files stay closed then. Without R7 a second request would wait and give null, and null says that the app writes on. An exception never means "try again", also when it is an interrupt of the wait. The caller ends the process for all three (T5-RESTORE-COMMIT).
- **After an end no check unpacks anything.** The next start reads the free space before it deletes the leftovers. An unpack keeps a reserve, but the migration of an older database after it does not. So a check could make that start refuse the restore that the user confirmed. It throws before it reads the archive. The caller ends the process anyway.
- **A clear stays allowed after an end.** It only deletes, and it touches no file that the next start needs. The request moves the folder with one rename, so its files are in the journal, or they are still in the folder and the next start deletes them unused.

## Not proven
- No test ran on Android, or with the size of a real backup.
- The test counts the reads of the free space by the swap. `RestoreSwap.request` reads it once, before it changes something.

## Order
It starts after T5-RESTORE-FILES, because both change the same two files. T5-RESTORE-RUN needs `clear`, and T5-RESTORE-COMMIT needs `request`.

## Drafting evidence
Runs of 2026-12-30 on fbbad9a6f, the master with T5-RESTORE-FILES, with the Kotlin 2.4.10 compiler and TestNG, without Gradle where not said.
- RED, the stub of A6: the 4 new tests of `RestoreFilesTest` fail, each on an assertion, and the 2 older ones pass.
- GREEN, the prototype: 6 of 6 tests of `RestoreFilesTest` pass.
- Mutants and Gradle: the files `ev/mutants.txt` and `ev/gradle-summary.txt` of the draft hold the results.

## Size estimate
A prototype changes 102 lines by `git diff --numstat`, added/deleted: `RestoreFiles.kt` 31/8, `RestoreFilesTest.kt` 57/6.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two filters passes.

## Attempt evidence
RED is the test commit ab4f52509, GREEN is e55e2c8f0. The base was 67ead4b91.
| Item | Proof | Result |
|---|---|---|
| A1 | RestoreFilesTest, "after a request that does not stand the same backup can be asked for again, and the next start has its data" | RED fails on an assertion, GREEN passes. 9 mutants fail it |
| A2 | RestoreFilesTest, "the swap gets no files but those of the present backup, also when a clear or a check leaves some" | RED fails on an assertion, GREEN passes. 9 mutants fail it |
| A3 | RestoreFilesTest, "a clear or a check that begins while a request waits runs after its answer, and the next start has the whole backup" | RED fails on an assertion, GREEN passes. 3 mutants fail it |
| A4 | RestoreFilesTest, "after a request that can stand each later one has the same end at once, for each backup" | RED fails on an assertion, GREEN passes. 6 mutants fail it |
| A5 | The test of A2, with "a clear after an exception" and the last clear | GREEN passes. The mutant "a clear deletes nothing" fails it |
| A6 | The `dod_command` on ab4f52509 | Exit 1: 29 tests, 4 failed on assertions. The two older tests of the file pass |
| DoD | The `dod_command` on e55e2c8f0 | Exit 0: 29 tests in 7 classes, 0 failed, 0 skipped |

Guard sweep, each loosened form alone against the test of its item, without Gradle:
- The look at the present backup (A2): each backup counts, any one after a good check, an equal one. All fail.
- The end of the backup before the first file (A2): a check ends nothing, only with an answer, only without files that stay. A clear ends nothing, only if it succeeds. All fail.
- What keeps the backup (A1): LOW_STORAGE, NOT_ASKED or null loses it, or counts as an end. All fail.
- The gate and its limit (A1): the request goes past the gate, only retires the app, or waits 100 s in place of 50 ms. All fail. The test of the last one takes the time of the wait and allows 30 s.
- The lock (A3): the check, the clear or the request runs without it. All fail.
- The remembered end (A4): no end, STANDS, EARLIER_RESTORE or an exception is none, another backup gets NOT_ASKED, a check after it reads the archive. All fail.

The `timeOut` of 10 minutes on three tests only stops a test that hangs. Under full load the fixtures of one test took 89 s, because SQLite syncs each write to the disk.

No circle of waits (R6), read on 67ead4b91: `git grep` finds the holders of the write gate and of the photo files in Drafts, DiscardedDraftPhotos, FullBackup, InspectionFinalize, PhotoCleanup, PhotoRun, Properties, RoomSave, TemplateBootstrap and ReportPublisher. None of them names `RestoreFiles`, and no main code calls `restoreFiles`.
