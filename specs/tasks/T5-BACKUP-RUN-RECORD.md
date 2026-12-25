---
id: T5-BACKUP-RUN-RECORD
title: A new process knows how the latest backup ended, and a verified backup stores the details that its receipt does not hold
status: todo
depends_on: [T5-BACKUP-RUN]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupRun.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupRunTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupRunRecordTest.kt
  - specs/tasks/T5-BACKUP-RUN-RECORD.md
plan_ref: plans/backup-page.md
sweep: "On 98fc4d52, BackupDetailsStore.write has no caller under android/app/src/main. VerifiedArchiveReceiptService stores the receipt before the full backup deletes its private files and returns."
requirements:
  - R1. The run shall store its attempt without an end before the full backup starts, and with its end before state shows the end.
  - R2. WHEN BackupRun is constructed, state shall hold the stored attempt.
  - R3. WHEN a backup is verified, the run shall store the receipt id, the start of the run, the number of inspections and the document name in BackupDetailsStore.
  - R4. IF a backup is not verified, THEN the run shall leave the stored details as they are.
  - R5. IF a store returns false or throws, THEN the backup and its state shall go on as without that store.
forbid:
  - A read or a write of the app database
  - A second store of the last verified backup
non_goals:
  - "The rows that show the attempt and the details: the card Page of the plan"
  - "The construction of BackupRun: the card Composition of the plan"
  - "A search for the receipt of an attempt whose end is not known, see section Decisions"
acceptance:
  - "A1 [R3][R4] BackupRunRecordTest, a verified backup stores its details, and a failed one after it keeps them - the clock moves with each call, and the stored time is the first one (dod)."
  - "A2 [R1][R2] BackupRunRecordTest, a new process reads how the latest attempt ended, or what a killed run left - the file holds the attempt without an end at the start of the full backup, at the look for content and at the open for writing. The state still shows a phase when the end is stored. A failed backup after it replaces the attempt (dod)."
  - "A3 [R5] BackupRunRecordTest, files that cannot be written stop no backup and hide no result - once with a commit that returns false, once with one that throws (dod)."
  - "A4 The tests of BackupRunTest pass. That file changes only the call of the constructor (dod, and reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and a BackupRun with the new constructor that reads and writes no store. The tests of A1 and A2 fail on an assertion. A3 passes with that stub, and its three mutants prove it."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*"
dod_exit: 0
dod_assert: BackupRunRecordTest and BackupRunTest pass - a new run on the same files reads the latest attempt, and only a verified backup writes its details. The other tests of the package pass. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a new process does not read the file (A2); the start is not stored, or only after the backup (A2, two mutants); the end is not stored (A2); the state shows the end before it is stored (A2); no details (A1); the time of the end is the time of the data (A1); the number of inspections is lost (A1); the name is lost (A1); a store that returns false stops the backup (A3); a store that throws stops it (A3); failed details stop the end (A3)
doc_sync: None after merge.
---

# T5-BACKUP-RUN-RECORD

## Deliverable
`BackupRun` gets `BackupAttemptStore` and `BackupDetailsStore`. Nothing constructs it yet.

## Why
- A backup goes on after the user left the app. If Android ends the process, the state in memory is gone. Then nobody would learn of the failure or of the unfinished document.
- The owner ruled that the page shows the time of the data, the number of inspections and the document name (`plans/backup-page.md`, point 3).

## Decisions
- One write at the start covers each later end of the process: the attempt then says INTERRUPTED and names its document.
- **An end that nobody knows stays unconfirmed.** The process can end after the receipt was stored and before the end of the attempt is. Then the file is whole, and the attempt still says INTERRUPTED and unfinished.
  No value ties a receipt to its attempt: the time follows a clock that can change, and a provider can use an address again. A wrong guess would call a broken file verified. So this card guesses nothing, and the text says only that the app could not confirm the file (T5-BACKUP-TEXTS).
- **A store that fails does not stop the backup.** A backup is worth more than its record. Then a process that ends during the backup leaves no word, and the file keeps the attempt before it. That needs two failures, the store and the process.
- The constructor reads a file. The caller constructs it off the main thread.

## Not proven
- No test ends a real process. A2 constructs a second run on the same files instead.

## Repair before the start
Found by the start check of T5-BACKUP-ATTEMPT on 2026-12-25. The picker can return an older backup. R1 and A2 store the attempt with `unfinished` true before the run looked at the content of that file. IF the process ends there, THEN the next start names the older backup and tells the user to delete it if it is not needed (`BackupTexts.kt`).
Repair: the run stores the start with `unfinished` false, and stores true at the phase ENCRYPTING, before it opens the document for writing. R1, A2, the decision on the one write at the start and the prototype change with it. No lane starts this card before that.

## Order
After T5-BACKUP-RUN. The card Composition of the plan waits for it.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle. The `dod_command` passed in Gradle only on the form before the last repair.
- RED, the stub of A5: 2 of the 3 tests of BackupRunRecordTest failed on an assertion.
- GREEN, the prototype: the 3 tests of BackupRunRecordTest and the 3 of BackupRunTest passed.
- Mutants: 12 of 12 failed their named test, and the unchanged control passed.

## Size estimate
A prototype changes 66 lines by `git diff --numstat`, added/deleted: `BackupRun.kt` 11/2, `BackupRunRecordTest.kt` 51/0, `BackupRunTest.kt` 1/1.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package passes.
