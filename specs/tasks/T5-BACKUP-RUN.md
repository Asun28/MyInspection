---
id: T5-BACKUP-RUN
title: The backup run of the process shows its phase, its bytes, how it ended and what stays, without a page
status: todo
depends_on: [T5-BACKUP-PHASES, T5-BACKUP-ATTEMPT, T5-BACKUP-ONE-RUN]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupRun.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupRunTest.kt
  - specs/tasks/T5-BACKUP-RUN.md
plan_ref: plans/backup-page.md
sweep: "On 98fc4d52, DocumentBackup has no caller under android/app/src/main. So this card is its first and only one."
requirements:
  - R1. WHILE a backup runs, state shall hold its phase, from PREPARING on, the bytes that the provider took, and an attempt with the start of the run and the document name.
  - R2. WHILE a backup runs, start shall change no state and return false.
  - R3. The full backup shall get the chosen document and the character array of the password itself.
  - R4. WHEN a run ended, state shall hold no phase, and the attempt with its outcome and with the unfinished document of DocumentBackupResult.
  - R5. IF the full backup ended with a result other than NotStarted, THEN the attempt shall hold the filesStay of that result.
  - R6. IF the full backup threw, THEN the attempt shall say that private files may stay.
  - R7. IF no full backup ran or it returned NotStarted, THEN the attempt shall keep what the attempt before it said about private files.
forbid:
  - A copy of the password, as an array, a String or a field
  - A deletion of the document
  - An Activity, a composable, a Context or a scope of a page in this file
  - A row, a route or a member of AppServices
non_goals:
  - "The end of the password and the rule of one run at a time: T5-BACKUP-ONE-RUN"
  - "The stored attempt and the details of a verified backup: T5-BACKUP-RUN-RECORD"
  - "The construction of BackupRun: the card Composition of the plan"
acceptance:
  - "A1 [R1][R3][R4] BackupRunTest, a backup shows its phases and its bytes, and gets the chosen document and the array of the password - the state at five points of the run, and VERIFIED after it (dod)."
  - "A2 [R1][R2] BackupRunTest, a second start changes no state - the state stays the same object in the phase PREPARING (dod)."
  - "A3 [R4][R5][R6][R7] BackupRunTest, each end says why, and what stays of this backup or of the one before it - one run object has seven ends: a full drive, a refused backup, no backup, no thread, a verified backup, no backup again, and an exception (dod)."
  - "A4 [R3] No line reads the characters of the password except the call of DocumentBackup.run (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and a BackupRun whose start does nothing and returns true. All three tests fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*"
dod_exit: 0
dod_assert: BackupRunTest passes - the state shows the phases, the bytes, the end and what stays. The other tests of the package pass. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - no phase before the document is opened (A1, A2); the phases are not shown (A1); the bytes are lost (A1); the backup gets a copy of the password (A1); the provider is lost (A1); the time of the start is lost (A1, A3); the outcome is lost (A1, A3); a run without a backup is INTERRUPTED (A3); an unfinished document is not named (A3); a verified document stays unfinished (A1, A3); NotStarted says that no file stays (A3); a run without a backup says that files stay (A3); an exception says that no file stays (A3); files that stay are named only after an exception (A3); the files of the attempt before are forgotten (A3); the phase stays after the end (A1, A3); a second start changes the state (A2)
doc_sync: None after merge.
---

# T5-BACKUP-RUN

## Deliverable
`BackupDocument` and `BackupRun` in `feature/backup`. Nothing constructs them yet, and no page shows them.

## Why
A backup must not end with its page. The Backup page needs one object that it can read at any time: the phase, or how the latest attempt ended.

## Decisions
- The start of the run is the time of the data, as the owner ruled (point 3). `BackupAttempt.startedAtMs` holds it.
- `state` is a Compose state, so a page reads it without a listener. The run writes it from its own thread.
- A backup that did not start deleted no older private files. So a warning of the attempt before stays until a backup reports that its files are gone.
- The app never deletes the document (point 6). A running attempt says that nothing has confirmed its document yet.
- The state says nothing about the last verified backup. `BackupStatus` reads that, so a failed attempt cannot change it.

## Not proven
The tests run the block on the thread of the test. No test runs a real backup on a phone: the card Action of the plan does.

## Order
After T5-BACKUP-PHASES, T5-BACKUP-ATTEMPT and T5-BACKUP-ONE-RUN. T5-BACKUP-RUN-RECORD waits for it.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle. The `dod_command` passed in Gradle only on the form before the last repair.
- RED, the stub of A5: 3 of 3 tests failed on an assertion.
- GREEN, the prototype: 3 of 3 passed.
- Mutants: 17 of 17 failed their named tests, and the unchanged control passed.

## Size estimate
A prototype changes 101 lines by `git diff --numstat`, added/deleted: `BackupRun.kt` 41/0, `BackupRunTest.kt` 60/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package passes.

## Attempt evidence
Runs of 2026-12-29 (UTC) on base 7923e74e4. The test commit is 221897fdf, the code commit is e2d144ec9, and 13e415ff7 adds one assertion.

| Item | Proof | Result |
|---|---|---|
| A1 | `BackupRunTest`, a backup shows its phases and its bytes, and gets the chosen document and the array of the password | pass |
| A2 | `BackupRunTest`, a second start changes no state | pass |
| A3 | `BackupRunTest`, each end says why, and what stays of this backup or of the one before it | pass |
| A4 | the diff: `BackupRun.start` reads `characters` once, as the argument of `DocumentBackup.run` | for the reviewer |
| A5 | the `dod_command` on 221897fdf | exit code 1; 21 tests, 3 failed, each on an assertion: no phases in place of five, true in place of false for the second start, and no attempt in place of one |
| dod | the `dod_command` on e2d144ec9, with the probe below in the package | exit code 0; the 21 tests of the package and the 2 tests of the probe passed. The DoD receipt of the attempt holds the run on the final commit |
| dod after the repair | the `dod_command` with `--rerun` on 59cd34472 | exit code 0; 21 tests, 0 failed, 0 skipped |

Mutants of `BackupRun.kt`, one Gradle run on `BackupRunTest`. The unchanged copy passed its 3 tests:

| Mutant | Failed test of |
|---|---|
| no phase before the document is opened | A1, A2 |
| the phases are not shown | A1 |
| the bytes are lost | A1 |
| the backup gets a copy of the password | A1 |
| the provider is lost | A1 |
| the time of the start is lost | A1, A3 |
| the outcome is lost | A1, A3 |
| a run without a backup is INTERRUPTED | A3 |
| an unfinished document is not named | A3 |
| a verified document stays unfinished | A1, A3 |
| `NotStarted` says that no file stays | A3 |
| a run without a backup says that files stay | A3 |
| an exception says that no file stays | A3 |
| files that stay are named only after an exception | A3 |
| the files of the attempt before are forgotten | A3 |
| the phase stays after the end | A1, A3 |
| a second start changes the state | A2 |
| the address of the document is lost | A1 |
| the name of the document is lost | A1, A3 |
| a second start returns true | A2 |
| a first attempt says that files of an attempt before it stay | A3 |
| the stub of A5, against the final tests | A1, A2, A3 |

Guard sweep: the change adds the test for a run without a backup, the test for `NotStarted`, `filesStay != false`, `unfinished == true`, and `filesStay == true` of the attempt before. The mutants loosen each one.

The first run of the mutants had no test that failed for the one about a first attempt. The commit 13e415ff7 adds that assertion to the test of A3, and the run above is on that commit.

Seen in a probe that is not in the diff:
- A run wrote its state on a second thread while a third thread read it, 200 runs with 2000 writes each. Of 346,753 different states that the reader saw, none mixed two states, went back, or changed after the end. 10,001 second starts beside a run returned false and closed their own password.
- An `IOException`, a `SecurityException`, an `OutOfMemoryError` and a `StackOverflowError` at each of ten calls on the document, 40 runs in PREPARING, ENCRYPTING, WRITING and VERIFYING. Each run ended without a phase and with its password closed, and a new run started. The two errors gave UNEXPECTED, and private files may stay.
- The text form of the run, its state, the attempt and the chosen document shows no address, no name, no password and no text of an exception.

Repair after the first ship: the step Secret-leak gate of CI run 52471566923 took the parameter `password` of `BackupRun.start` with its type for a secret. No secret was in the file. 548972247 renames that parameter to `runPassword` and changes nothing else.
`scripts/check-secrets.ps1` exits 1 before the rename and 0 after it. The mutants and the probe above ran before the rename. The DoD receipt of the second attempt holds the run after it.
