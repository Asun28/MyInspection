---
id: T5-BACKUP-FULL-RUN
title: fullBackup writes the database and its files as one encrypted archive through ArchiveStore and reports it verified only after the read back
status: todo
depends_on: [T5-BACKUP-SNAPSHOT, T5-STAGING-FOLDER]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/FullBackup.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/FullBackupTest.kt
  - specs/tasks/T5-BACKUP-FULL-RUN.md
plan_ref: plans/backup-restore.md
requirements:
  - R1. WHEN the snapshot is ready, fullBackup shall write it as a format v1 package of scope full through VerifiedArchiveReceiptService, and return Verified with the id of the stored receipt.
  - R2. IF the service rejects the archive, THEN fullBackup shall return Failed with the failure of the service and store no receipt.
  - R3. IF there is no snapshot, THEN fullBackup shall return NoSnapshot with its problem and not call the store.
  - R4. WHILE another run holds the staging folder, or after the assembly is retired, fullBackup shall return NotStarted, write nothing and leave the staging folder as it is.
  - R5. WHEN a backup that started ends, fullBackup shall delete the staging folder and say in filesStay whether something could not be deleted.
  - R6. IF a file of an earlier run cannot be deleted, THEN fullBackup shall return NoSnapshot with Failed and filesStay, and not call the store.
forbid:
  - A change to a frozen path, or a package of property scope
  - A log line, or the password outside the call
non_goals:
  - "The destination: T5-BACKUP-DOCUMENT writes a document"
  - "The phases Preparing, Encrypting, Writing and Verifying, and the last verified time: the Backup page of plans/backup-restore.md"
  - "A saved password and a backup without the user: T5-BACKUP-IO"
acceptance:
  - "A1 [R1][R5] FullBackupTest - the archive in the store opens with the password. It has the scope full, the time, the app version, the database and the bytes of the photo. The receipt with the returned id exists, and the staging folder is gone (dod)."
  - "A2 [R2] FullBackupTest - a store that gives back one changed byte gives Failed with VERIFY_READBACK_MISMATCH, and no receipt exists (dod)."
  - "A3 [R3][R5] FullBackupTest - a missing photo gives NoSnapshot with its path. The store has no write, no receipt exists and the staging folder is gone (dod)."
  - "A4 [R4] In the test of A2 a run of a second instance during the write gives NotStarted, and a run after it writes again. A run after retire() gives NotStarted and does not delete the staging folder. The store has two writes (dod)."
  - "A5 [R5][R6] FullBackupTest - the claimed folder has another path than files.staging, and the copy of the database in it cannot be deleted. The verified result has filesStay, and the next run gives NoSnapshot with filesStay and does not call the store. After an exception of the store the exception goes on and the staging folder is gone (dod)."
  - "A6 RED first - the test commit holds a fullBackup that always returns NotStarted without filesStay. The DoD exits 1, and the four tests of FullBackupTest fail on their assertions. Attempt evidence holds the exit code and the failed tests."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.FullBackupTest"
dod_exit: 0
dod_assert: FullBackupTest passes on a SQLite file, a real photo file and the real format - a verified archive opens and has a receipt; a changed archive, a missing photo, a second run and a retired assembly give no receipt, and a copy that stays is reported. With the stub of A6 it exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a second run starts (A4); the claim stays after a run (A4); a retired assembly runs (A4); the staging folder stays (A1); a refused run deletes the staging folder (A4); the failure is always VERIFY_UNAVAILABLE (A2); a copy that stays is not reported (A5); a run starts beside files of an earlier run (A5); the copy goes into another folder than the claimed one (A5)
doc_sync: None after merge.
---

# T5-BACKUP-FULL-RUN

## Deliverable
`ApplicationAssembly.fullBackup()` gives the command that writes the database and each file that it names as one encrypted archive, and verifies it.
New: `FullBackup`, `FullBackupRun`, `FullBackupResult` and `FullBackupTest`.

## Why
The snapshot, the writer and the receipt service exist, and nothing joins them. This card is the core half of a manual full backup (ADR-0006, section 4).

## Design notes
- The command follows `photoCleanup()`: it takes files, so `AppServices` does not hold it for the screens.
- The claim of `StagingFolder` refuses a second run, also of a second instance. So the card needs no flag of its own. The claim throws an IOException if a parent of the folder cannot be resolved. The caller gets it, and nothing was written.
- The copy goes into the folder that `fill` gives, not into the path of the caller. The two can differ if the path holds a link and "..".
- `filesStay` is separate from the result. A verified backup stays verified if its database copy cannot be deleted.
- Until T5-BACKUP-SNAPSHOT-CHECK merges, a verified archive can hold an incomplete database. No screen calls this command before both cards are merged.
- `gatedWrite` refuses a retired assembly. It does not stop a backup that runs already.
- The service writes, reopens and decrypts the whole archive, and compares the hash of all bytes. Only then it stores the receipt.
- The receipt is written after the snapshot. So a restored database lacks the receipt of its own archive.
- The caller owns the password array and clears it. The card copies it nowhere.
- A process that ends during a backup leaves the staging folder. The next run deletes it before it copies the database.

## Not proven
The tests run on the desktop JVM with a store in memory. The time and the memory of a backup with many photos on a phone are not measured.

## Drafting evidence
Runs of 2026-12-24 on the prototype of 059d8eae: the Kotlin 2.4.10 compiler and TestNG on the compiled classes of :core, without Gradle. The `dod_command` was not run.
- RED, the stub of A6: 4 of 4 tests failed on their assertions.
- GREEN, the prototype: 4 of 4 passed, with and without the prototypes of T5-BACKUP-DATABASE-CHECK and T5-BACKUP-SNAPSHOT-CHECK.
- Mutants: 9 of 9 failed their named test.

## Size estimate
A prototype on the prototypes of T5-BACKUP-SNAPSHOT, T5-BACKUP-DATABASE-CHECK, T5-BACKUP-SNAPSHOT-CHECK and T5-STAGING-FOLDER changes 118 lines by `git diff --numstat`, all added: `FullBackup.kt` 51, `FullBackupTest.kt` 67.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the class passes.

## Attempt evidence
Runs of 2026-12-24 by the orch lane (session 03bae268, goal g-20261224004801-87277a), on base 31ff84d5, Windows with JDK 17.

| Step | Result |
| --- | --- |
| f0797c2a, the first test commit | DoD exit 1, the test class did not compile. No RED evidence |
| RED on 184204e2, the final tests against a `fullBackup` that always returns NotStarted without filesStay | DoD exit 1: 4 tests, 4 failed on their assertions. "A2 and A4 test": `expected [FullBackupRun(result=Failed(failure=VERIFY_READBACK_MISMATCH), filesStay=false)] but found [FullBackupRun(result=NotStarted, filesStay=false)]`. "A3 test": the same with `NoSnapshot(problem=MissingFiles(...))` expected. "A1 test" and "A5 test": `expected [[]] but found [[FullBackupRun(result=NotStarted, filesStay=false)]]`, because no receipt exists |
| GREEN on 7de871f9 | DoD exit 0 in 58 s: 4 tests, 0 failed |

The names in the tables stand for these tests:
- A1 test: `a verified backup opens with the password, holds every file and has a receipt`
- A2 and A4 test: `an archive that reads back changed, a second run and a retired assembly give no receipt`
- A3 test: `without a snapshot the destination is not touched`
- A5 test: `a file that stays is reported beside the result, and it stops the next backup`

| Item | Proof | Result |
| --- | --- | --- |
| A1 | A1 test: scope, time, app version, file names and photo bytes. The database of the archive opens and lists the photo. The receipt has the returned id, and the staging folder is gone | pass |
| A2 | A2 and A4 test: VERIFY_READBACK_MISMATCH and no receipt | pass |
| A3 | A3 test: MissingFiles with the path, 0 writes, 0 receipts, no staging folder | pass |
| A4 | A2 and A4 test: NotStarted during the write, a second write after it, NotStarted after retire() with the staging folder kept, 2 writes | pass |
| A5 | A5 test: filesStay beside Verified, then NoSnapshot with filesStay and still 1 write. The exception of the store goes on and the staging folder is gone | pass |
| A6 | The RED row above | exit 1 |

Mutants and guard sweep on 7de871f9, each on its own copy, in one Gradle run. The unchanged copy (control) passed 4 of 4.

| Mutant | Killed by |
| --- | --- |
| M1 a second run starts | A2 and A4 test: NotStarted expected during the write |
| M2 the claim stays after a run | A2 and A4 test, and A5 test: the next run gave NotStarted |
| M3 a retired assembly runs | A2 and A4 test: NotStarted expected |
| M4 the staging folder stays | A1 test, A3 test and A5 test |
| M5 a refused run deletes the staging folder | A2 and A4 test |
| M6 the failure is always VERIFY_UNAVAILABLE | A2 and A4 test |
| M7 a copy that stays is not reported | A5 test: filesStay=true expected |
| M8 a run starts beside files of an earlier run | A5 test: NoSnapshot expected, Verified found |
| M9 the copy goes into `files.staging`, not into the claimed folder | A5 test: filesStay=true expected |
| G1 the IOException of the staging folder is not caught | A5 test: the IOException left the function |
| G2 every exception is caught | A5 test: IllegalStateException expected |
