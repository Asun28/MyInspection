---
id: T5-BACKUP-CLEANUP-GUARD
title: A photo cleanup deletes no file while a full backup writes its archive, and runs again later
status: merged
depends_on: [T5-BACKUP-INSPECTION-COUNT]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/ApplicationAssembly.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/FullBackup.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/PhotoCleanup.kt
  - android/core/src/main/kotlin/nz/myinspection/core/media/PhotoOrphanCleanupRunner.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/PhotoCleanupDuringBackupTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoOrphanCleanupRunnerTest.kt
  - specs/tasks/T5-BACKUP-CLEANUP-GUARD.md
plan_ref: plans/backup-restore.md
sweep: "On 29ea09a1, git grep -n -E 'photoCleanup\\(\\)|OrphanFileDeleter|takeSnapshot\\(|BackupWriter.write\\(' under android finds these places. PhotoCleanup.kt makes the cleanup. PhotoOrphanCleanupWorker is its one caller in the app, through AppComposition. FullBackup.kt is the one place that takes a snapshot and writes it. No other product code deletes a stored photo that an active row names."
diagnosis: "Issue #838: takeSnapshot lists the files of active rows, those of a discarded draft included, and BackupWriter opens them later, one after the other. PhotoCleanup soft-deletes the rows of that draft and deletes the files. Nothing orders the two."
requirements:
  - R1. WHILE a full backup takes its snapshot or writes its archive, a photo cleanup shall change nothing and return the decision RETRY.
  - R2. WHEN a full backup starts while a photo cleanup runs, the backup shall wait for the end of that cleanup before it takes its snapshot.
  - R3. WHEN BackupWriter.write has returned or failed, or a full backup has ended before it, the next photo cleanup shall run.
forbid:
  - A cleanup that waits for a backup
  - A guard that stays held while the document is closed, opened again and checked, or while the receipt is stored
  - A change to the order of the cleanup steps, or to a result of FullBackup
  - A change under android/core/src/main/sqldelight/ or to another frozen path
non_goals:
  - "A text or a log line for a cleanup that did not run"
  - "Other code that deletes photo files: T5-LOCAL-MEDIA-RETENTION must take the same guard, see Decisions"
  - "A backup in another process: the app has one process"
acceptance:
  - "A1 [R1][R3] PhotoCleanupDuringBackupTest, until the archive is written a cleanup changes nothing and asks for another run, and the read-back does not hold it - a second thread runs the cleanup at the opening of the document and before each write. Each time its decision is RETRY, and the row and the file stay. During the read-back it deletes the file. The backup is verified (dod)."
  - "A2 [R2] PhotoCleanupDuringBackupTest, a backup waits for the cleanup that runs before it reads the database - the backup starts on a second thread while the cleanup deletes a file. The backup reads no database before that step has ended. The backup is then verified (dod)."
  - "A3 [R3] PhotoCleanupDuringBackupTest, a cleanup runs again after each way a backup ends, and before a failed document is closed - six backups have the expected result, and after each the guard has one permit. FullBackupTest checks the receipt id and the count of a verified backup. The six: the document does not open; a write fails; the read-back fails; the provider throws another exception; a verified end; a missing photo (dod)."
  - "A4 The other tests of nz.myinspection.core.application, nz.myinspection.core.media and the worker pass (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, the guard and the RETRY report, and neither the backup nor the cleanup takes the guard. The tests named in section Drafting evidence fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.*" --tests "nz.myinspection.core.media.*" :app:testDebugUnitTest --tests "nz.myinspection.app.media.PhotoOrphanCleanupWorkerTest" --tests "nz.myinspection.app.export.backup.*"
dod_exit: 0
dod_assert: every test of the named packages and classes passes, the three tests of PhotoCleanupDuringBackupTest among them. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the backup takes no guard (A1, A2); it takes the guard after the snapshot (A2); it frees the guard before the write (A1); it frees it with the receipt (A1, A3); it frees it early only after a success (A3); a failure keeps the guard (A3); the guard is freed twice (A3); the backup does not wait for a cleanup (A2); the cleanup waits for the backup (A1, its wait of 20 seconds fails); the cleanup keeps the guard (A2, A3); a cleanup that did not run says SUCCESS (A1); the draft step of the cleanup runs during a backup (A1)
doc_sync: None after merge.
---

# T5-BACKUP-CLEANUP-GUARD

## Deliverable
`ApplicationAssembly` gets one guard for the photo files, a semaphore with one permit. A full backup holds it from before the snapshot until `BackupWriter.write` returns or throws. A photo cleanup holds it while it runs.

## Why
Issue #838. The daily cleanup can delete a photo of a discarded draft that the backup has listed and not yet copied. The backup then fails, and the user has to choose a new document.

## Decisions
- The cleanup does not wait. It ends with `RETRY`, and `PhotoOrphanCleanupWorker` maps that to `Result.retry()`, so WorkManager runs it again. The report holds no issue, so the worker logs nothing.
- The backup waits. A cleanup is local work and ends by itself. If the backup did not wait, the user would see a failure without a cause.
- The guard ends with `BackupWriter.write`, not with the backup. The writer still finishes the archive after the last photo. The provider of the document can be slow, and the check of the written archive needs no photo file.
- A semaphore, not a lock: a lock lets the same thread in twice. The backup releases it once, also when a later step throws.
- `PhotoOrphanCleanupReport.NOT_STARTED` is the one report that `from()` does not build. Its constructor stays private.
- IF a later card deletes the file of an active row, for example T5-LOCAL-MEDIA-RETENTION, THEN that card takes this guard.

## How the test orders the threads
- The document of the test calls the test back when it opens, before each write and when it opens again. The callback runs the cleanup on a second thread and waits for its result.
- For A2 the cleanup calls the test back before it deletes the file. The callback starts the backup. It goes on when a thread waits for the guard, or when the backup has ended.
- No order depends on a time. Each wait of the test fails after 20 seconds. TestNG ends a test after 60 seconds.

## Not proven
- No run on a phone, and no test starts WorkManager. No test covers the line of `PhotoOrphanCleanupWorker` that maps `RETRY` to `Result.retry()`.
- A backup that starts during a long cleanup shows no progress until the cleanup has ended. Its length on a phone was not measured.

## Order
T5-BACKUP-INSPECTION-COUNT also changes `FullBackup.kt`, in the same function, so it merges first. The prototype of this card was built on the prototype of that one.
No other card of `plans/backup-page.md` changes a file of this card. This card merges before a page starts a backup.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler and TestNG. One Gradle run held the prototypes of four cards: the three of this review and T5-BACKUP-INSPECTION-COUNT. It passed 793 core tests, 6 e2e tests and 90 app tests. Four core tests, which need symbolic links, and one app test were skipped. The `dod_command` was not run on its own.
After that run, `PhotoCleanupDuringBackupTest.kt` got limits for its waits and exact results, and `FullBackup.kt` got another parameter name. The runs below are later and have both.
- RED, the stub of A5: 2 of the 3 new tests failed on their assertions. The third test passes there, because nobody takes the guard.
  - `until the archive is written a cleanup changes nothing and asks for another run, and the read-back does not hold it`
  - `a backup waits for the cleanup that runs before it reads the database`
- GREEN, the prototype: all tests of PhotoCleanupDuringBackupTest, FullBackupTest and PhotoOrphanCleanupRunnerTest passed.
- Mutants: 12 of 12 failed a test, and the unchanged control passed.

## Size estimate
A prototype changes 110 lines by `git diff --numstat` against the prototype of T5-BACKUP-INSPECTION-COUNT, added/deleted: `ApplicationAssembly.kt` 13/0, `FullBackup.kt` 4/4, `PhotoCleanup.kt` 6/3, `PhotoOrphanCleanupRunner.kt` 3/0, `PhotoCleanupDuringBackupTest.kt` 75/0, `PhotoOrphanCleanupRunnerTest.kt` 1/1.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the named packages and classes passes.
