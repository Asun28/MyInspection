---
id: T5-BACKUP-RUN-RECORD
title: A new process knows how the latest backup ended, and a verified backup stores the details that its receipt does not hold
status: todo
depends_on: [T5-BACKUP-RUN]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupRun.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupAttempt.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupRunTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupRunRecordTest.kt
  - specs/tasks/T5-BACKUP-RUN-RECORD.md
plan_ref: plans/backup-page.md
sweep: "On 858f30478, BackupDetailsStore.write and BackupAttemptStore have no caller under android/app/src/main, and BackupRunTest holds the one constructor call of BackupRun. ReportingDocument reports ENCRYPTING once in a run, just before it opens the document for writing. VerifiedArchiveReceiptService stores the receipt before the full backup deletes its private files and returns."
requirements:
  - R1. The run shall store its attempt without an end before the full backup starts, with unfinished false.
  - R2. WHEN the run is about to open the document for writing, it shall store the attempt with unfinished true, before the provider gets that call.
  - R3. The run shall store the attempt with its end before state shows the end.
  - R4. WHEN BackupRun is constructed, state shall hold the stored attempt.
  - R5. WHEN a backup is verified, the run shall store the receipt id, the start of the run, the number of inspections and the document name in BackupDetailsStore.
  - R6. IF a backup is not verified, THEN the run shall leave the stored details as they are.
  - R7. IF a store returns false or throws, THEN the backup and its state shall go on as without that store.
  - R8. WHILE a backup runs, the attempt in state shall say the same about the document as R1 and R2.
forbid:
  - A read or a write of the app database
  - A second store of the last verified backup
non_goals:
  - "The rows that show the attempt and the details: the card Page of the plan"
  - "The construction of BackupRun: the card Composition of the plan"
  - "A search for the receipt of an attempt whose end is not known, see section Decisions"
acceptance:
  - "A1 [R5][R6] BackupRunRecordTest, a verified backup stores its details, and a failed one after it keeps them - the clock moves with each call, and the stored time is the first one (dod)."
  - "A2 [R1][R2][R3][R4] BackupRunRecordTest, a new process reads how the latest attempt ended, or what a killed run left - the file holds the attempt without an end at three points. At the start of the full backup and at the look for content it is not unfinished. At the open for writing it is. The state still shows a phase when the end is stored. A failed backup after it replaces the attempt (dod)."
  - "A3 [R1][R2] BackupRunRecordTest, an older backup that the user picked is never named as unfinished - at each call on a document with content, and after the end, the file says unfinished false (dod)."
  - "A4 [R7] BackupRunRecordTest, files that cannot be written stop no backup and hide no result - once with a commit that returns false, once with one that throws, for both files (dod)."
  - "A5 [R8] The tests of BackupRunTest pass. That file changes the call of the constructor and one assertion. At the points start and open 1 the attempt of the running state now says unfinished false. At the three later points it says true, as before (dod, and reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and a BackupRun with the new constructor that reads and writes no store. The tests of A1, A2, A3 and the first test of BackupRunTest fail on an assertion. A4 passes with that stub, and its three mutants prove it."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*"
dod_exit: 0
dod_assert: BackupRunRecordTest and BackupRunTest pass - a new run on the same files reads the latest attempt, an attempt is unfinished only from the open for writing on, and only a verified backup writes its details. The other tests of the package pass. With the stub of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a new process does not read the file (A2, A3); the start is not stored (A2, A3); the start is stored as unfinished (A2, A3, A5); unfinished is never set (A2, A5), is not stored (A2), is stored and not shown (A5), or is stored after the first bytes (A2, A5); the end is not stored (A2); the state shows the end before it is stored (A2); no details (A1); the time of the end is the time of the data (A1); the number of inspections is lost (A1); the name is lost (A1); a store that returns false stops the backup (A4); a store that throws stops it (A4); failed details stop the end (A4)
doc_sync: None after merge.
---

# T5-BACKUP-RUN-RECORD

## Deliverable
`BackupRun` gets `BackupAttemptStore` and `BackupDetailsStore`. Nothing constructs it yet.

## Why
- A backup goes on after the user left the app. If Android ends the process, the state in memory is gone. Then nobody would learn of the failure or of the unfinished document.
- The owner ruled that the page shows the time of the data, the number of inspections and the document name (`plans/backup-page.md`, point 3).

## Decisions
- **Two writes cover each later end of the process.** The one at the start says INTERRUPTED and that private files may stay. The one before the open for writing adds that the document is unfinished.
  The picker can return an older backup. Until the open for writing the run only looks for content, so the document is as the user left it. An attempt that calls it unfinished would tell the user to delete an older backup (`BackupTexts.unfinished`).
- The second write is at the phase ENCRYPTING. `ReportingDocument` reports that phase before it passes the open for writing on, and only after the look for content found none.
- The state and the file say the same about the document, because both take one value. So the running state of T5-BACKUP-RUN changes: it calls the document unfinished later than before. No page shows that state yet.
- **An end that nobody knows stays unconfirmed.** The process can end after the receipt was stored and before the end of the attempt is. Then the file is whole, and the attempt still says INTERRUPTED and unfinished.
  No value ties a receipt to its attempt: the time follows a clock that can change, and a provider can use an address again. A wrong guess would call a broken file verified. So this card guesses nothing, and the text says only that the app could not confirm the file (T5-BACKUP-TEXTS).
- **A store that fails does not stop the backup.** A backup is worth more than its record. Then a process that ends during the backup leaves no word, and the file keeps the attempt before it, or does not name the document. That needs two failures, the store and the process.
- The constructor reads a file. The caller constructs it off the main thread.

## Not proven
- No test ends a real process. A2 constructs a second run on the same files instead.

## Order
After T5-BACKUP-RUN. The card Composition of the plan waits for it.

## Drafting evidence
Runs of 2026-12-29 with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle where not said. The prototype applies on 858f30478 and gives the same four files there.
- RED, the stub of A6: 4 of the 7 tests of BackupRunRecordTest and BackupRunTest failed on an assertion.
- GREEN, the prototype on 858f30478: the 25 tests of the package passed, and the 14 of `export.backup`.
- Mutants: 16 of 16 failed their named tests, and the unchanged control passed.
- Gradle, the `dod_command` with the prototype on 858f30478: exit code 0, 25 tests, 0 failed, 0 skipped.
- This form replaces the one of 2026-12-24, which stored unfinished true at the start (found by the start check of T5-BACKUP-ATTEMPT).

## Size estimate
A prototype changes 86 lines by `git diff --numstat`, added/deleted: `BackupRun.kt` 17/4, `BackupAttempt.kt` 1/1 (a comment), `BackupRunRecordTest.kt` 59/0, `BackupRunTest.kt` 2/2.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package passes.

## PR summary
### What
`BackupRun` now stores how the latest backup ended, so a new process can show it. A verified backup also stores the start of its run, the number of inspections and the document name. Nothing constructs `BackupRun` in the app yet.

### Why / Intent
A backup goes on after the user leaves the app. If Android ends the process, the state in memory is gone. The user would then not learn that a document is unfinished.

### How / Behaviour
The run stores the attempt three times.
1. Before the full backup starts, it stores an attempt that is interrupted and not unfinished.
2. Before the provider gets the open for writing, it stores the attempt as unfinished.
3. At the end, it stores the outcome before the state shows it.

A document with content never reaches step 2, so an older backup is never called unfinished.
The constructor reads the stored attempt into the state.
Only a verified backup writes the details. A later failed backup keeps them.
The running state now calls the document unfinished from step 2 on, and no longer from the start.

### System impact
CLI/API/state compatibility: the constructor of `BackupRun` takes two more parameters. No product code calls it. The two preferences files and their formats exist already. This change is their first writer.
Performance and resource lifetime: a backup makes three commits of the attempt, and one of the details if it is verified. The number does not grow with the size of the archive.
Concurrency and locking: the thread of the backup makes the commits, so a slow disk delays the backup and not the page. There is one exception. If the system cannot start a thread, `OneRun` ends the run on the thread of the caller, and that thread makes one commit.

### Security
Permissions and trust boundaries: No change.
Untrusted input: the provider gives the document name. The app stores it in its private preferences, and the text forms of both records leave it out.
Secrets and personal data: the user can put an address into the document name. No password and no document address is stored. `OneRun` overwrites the password before the end is stored.
Dependency changes: None.

### Tests and review
Four new tests in `BackupRunRecordTest` cover the details, the stored attempt at each point, an older backup and stores that fail. `BackupRunTest` changes the constructor call and one assertion. That assertion still compares the whole attempt at all five points.
Failure cases: a commit that returns false, one that throws an exception, one that throws an Error, and one store that fails while the other works.
Evidence and verification limits: the card check passes with 25 tests. All 22 mutants fail a test. No test ends a real process or uses a real preferences file of Android.

### Risk
Low: no product code calls the changed code yet.
Failure and detection: the process can end after the receipt is stored and before the end of the attempt is. The user then reads that the app could not confirm the file, although it is whole. If a store fails and the process also ends, the page can show the attempt before it.
Rollback and state recovery: revert the commit. No product code writes the files yet, so no stored data needs a repair.

### Ownership
Card T5-BACKUP-RUN-RECORD of the plan `plans/backup-page.md`.

### Docs
Not applicable: the plan already lists the card, and no other document describes this state.

## Attempt evidence
All runs are of 2026-12-29, on a Windows PC, from the card worktree.

- **RED**, commit b90cc09f7, the tests with the stub of A6: the `dod_command` ended with exit code 1. Of 25 tests, 4 failed, each on an assertion: the tests of A1, A2 and A3, and the first test of `BackupRunTest`. A4 passed.
- **GREEN**, commit cbbedbe2e: the same command ended with exit code 0. The 25 tests of the package passed, with 0 failed and 0 skipped. A probe of the lane ran beside them and is not in the candidate.
- **Changed lines** without the card file: 92 of the budget of 120. `BackupRun.kt` 17/4, `BackupAttempt.kt` 1/1, `BackupRunRecordTest.kt` 65/0, `BackupRunTest.kt` 2/2.
- **Changes to the prototype**: A3 also reads the state at each call. A4 also uses a store that throws an Error, and checks that the password is closed. In A1 and A2 the other file fails, so one failure cannot stop the other write.

### Mutants and guard sweep
One Gradle run on commit cbbedbe2e. The unchanged control passed, and each of the 22 mutants failed on an assertion. R marks a failure in the first test of `BackupRunTest`.

| Mutant | Failed tests |
| --- | --- |
| A new process does not read the file | A2, A3 |
| The start is not stored | A2, A3 |
| The start is stored as unfinished | A2, A3, R |
| Unfinished is never set | A2, R |
| Unfinished is shown and not stored | A2 |
| Unfinished is stored and not shown | R |
| Guard `phase == ENCRYPTING` moved to WRITING, after the first bytes | A2, R |
| Guard `phase == ENCRYPTING` loosened to each phase from it on | A2 |
| The end is not stored | A2 |
| The state shows the end before it is stored | A2 |
| No details | A1 |
| The time of the end is the time of the data | A1, A2 |
| The number of inspections is lost | A1 |
| The name in the details is lost | A1 |
| Guard `as? Verified` loosened to each result | A1 |
| A store that returns false stops the backup | A4 |
| Guard `runCatching` of the attempt removed | A1, A4 |
| Guard `runCatching` of the attempt catches no Error | A4 |
| Guard `runCatching` of the details removed | A2, A4 |
| Guard `runCatching` of the details catches no Error | A4 |
| Failed details lose the end of the attempt | A2 |
| A failed attempt loses the details | A1 |

### What a process that ends leaves
A probe read both files at each call of the provider.

| The process ends | The stored attempt | What the user can read |
| --- | --- | --- |
| Before the first write | The attempt before it, or none | Nothing about this backup |
| After the first write, up to the open for writing | Interrupted, not unfinished | The backup was interrupted, and a private copy may still be in the app |
| After the second write, before the provider gets the open | Interrupted, unfinished | Also that the app could not confirm the file, although this run did not change it. The look for content found it empty |
| From the open for writing to the stored receipt | Interrupted, unfinished | The same, and the file can be incomplete |
| After the stored receipt, before the end is stored | Interrupted, unfinished | The same, although the file is whole (section Decisions) |
| After the end is stored | The outcome | The outcome |

### Threads
The probe used a worker thread and 400 ms for each commit. `start` returned in less than 1 ms, and all four commits of a verified backup ran on the worker.
One path differs: if the system cannot start a thread, `OneRun` calls the end on the thread of the caller, and one commit runs there. Requirement R3 of this card asks for this write, and no other thread exists for it.
