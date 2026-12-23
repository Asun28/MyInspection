---
id: T5-BACKUP-STATUS
title: BackupStatus gives the last verified backup of all app data, with its times and its number of photo files
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/BackupStatus.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/BackupStatusTest.kt
  - specs/tasks/T5-BACKUP-STATUS.md
plan_ref: plans/backup-page.md
sweep: "git grep on a9b84ab3 under android (2026-12-24): only VerifiedArchiveReceiptService writes verified_backup_receipt, and only MediaArchiveLedger reads its rows, for the files that the app may delete. No command and no page reads the last verified backup."
requirements:
  - R1. WHEN lastVerified runs, BackupStatus shall return the receipt of the full backup with the latest verification time, and for equal times the one with the greatest id.
  - R2. BackupStatus shall leave out a property receipt, a revoked receipt and a receipt whose verification time lies after the clock of the assembly.
  - R3. The result shall hold the id of the receipt, its verification time, the start time of its archive and the number of its own files under photos/.
  - R4. IF no receipt is left, THEN lastVerified shall return null.
  - R5. BackupStatus shall write nothing, and its result shall hold no destination, file name or path.
forbid:
  - A change to MediaArchive.sq, to another frozen path, or to VerifiedArchiveReceiptService
  - A database, driver, query, file or path type in a public member of BackupStatus.kt
non_goals:
  - "The member of AppServices and the two surface tests: the composition card of the plan adds them with the first caller, because two waiting cards change CommandSurfaceTest"
  - "The name of the document, the number of inspections and the latest attempt, which no receipt holds: section Points for the owner of the plan"
  - "The words and the date format on the page: the page card of the plan"
acceptance:
  - "A1 [R1][R3] BackupStatusTest - of three full receipts the one with the latest verification comes back. It has neither the latest start nor the greatest or the smallest id, so it is neither the first nor the last row. It brings its id, its two times and its two photo files, and leaves out the audio, config and database files. A fourth receipt with the same verification time and a greater id then wins (dod)."
  - "A2 [R2] BackupStatusTest - an older full receipt comes back beside a property receipt, a revoked one and one after the clock. A receipt verified at the time of the clock counts (dod)."
  - "A3 [R4] BackupStatusTest - the result is null without a receipt, and with only a property receipt, a revoked one and one after the clock (dod)."
  - "A4 [R5] The function reads the receipts and, for the chosen one, its files. It calls no other query. The result holds the id, two times and one number, and no public member names a database, driver, query, file or path type (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and a BackupStatus with its final types whose lastVerified returns null. The test of A1 and the one that holds A2 fail on an assertion. The parts of A3 pass there, so only the mutants prove them."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.BackupStatusTest"
dod_exit: 0
dod_assert: BackupStatusTest passes on real SQLite in memory - the full, valid receipt with the latest verification comes back with its times and its photo files, and null without one.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the first row or the last row counts (A1); the latest start counts (A1); equal times give the smaller id (A1); the two times are swapped (A1); every file counts as a photo (A1); the files of all receipts count (A1); a property receipt counts (A2); a revoked receipt counts (A2); a receipt after the clock counts (A2); a receipt at the time of the clock does not count (A2); without a receipt it throws (A3)
doc_sync: None after merge.
---

# T5-BACKUP-STATUS

## Deliverable
The read behind the row `Last verified backup` of the Backup page (`context/DESIGN.md`, section Backup setup and health).
New: `BackupStatus.kt` and `BackupStatusTest.kt`. Nothing is replaced.

## Why
A verified backup leaves a receipt in the database. No command says when the last one was verified.

## Design notes
- The queries `selectAllVerifiedBackupReceipts` and `selectVerifiedBackupReceiptEntries` exist. Kotlin chooses the receipt, so `MediaArchive.sq` stays as it is.
- The choice follows `MediaArchiveLedger`: a revoked receipt and one from the future do not count. Without the second rule, one backup made with a wrong clock would hide each later backup.
- A failed attempt writes no receipt, so it cannot change this result. `context/DESIGN.md` asks for that.
- The snapshot of a full backup names each photo file once. So the number is the number of photo files, and two photos that share a file count once.
- The result holds the id of the receipt. The run of a backup returns the same id, so the page can join what only the run knows, such as the name of the document.

## What the page must not say
- `archiveStartedAtMs` is not the time of the data. `VerifiedArchiveReceiptService` reads the clock when it begins the archive. The planned full backup copies the database before that and then reads each photo. A change in between is not in the backup, although its time is earlier. So the page may say when the backup started. It does not promise the data up to that minute.
- A receipt says that the archive was read back as it was written. The check of the database inside is T5-BACKUP-DATABASE-CHECK of `plans/backup-restore.md`.
- A backup holds the database from before its own receipt. After a restore the status shows the last receipt of the restored database, or none.

## Order
- It can start now. T7-SMOKE-POLISH lists a folder that holds its files, so the two do not run in parallel. T1-APP-BOUNDARY-ASSEMBLY does too, and another card has superseded it. No other open card lists them.
- The composition card of `plans/backup-page.md` follows it.

## Size estimate
A prototype on a9b84ab3 adds 81 lines: `BackupStatus.kt` 28 and `BackupStatusTest.kt` 53.
The budget is the owner limit of 2026-12-22: 120 lines by `git diff --numstat`, the card file not counted.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
2026-12-24, on a9b84ab3 with this prototype, in a JVM run outside Gradle: the three tests pass, and each mutant of `hygiene` fails the test that it names. The stub of A5 fails the tests of A1 and A2 on an assertion. One Gradle run of the `dod_command` exited 0 with three tests. It ran before the review added the null check of A3 and changed two ids, and these lines are in the test only.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and the three tests of `BackupStatusTest` pass.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `BackupStatusTest`: `the latest verification counts, not the latest start or id, and it brings the number of its own photo files` | Pass. Each mutant below that names A1 fails it. |
| A2 | `BackupStatusTest`: `a property backup, a revoked one and one after the clock do not count, alone or beside an older full backup` | Pass. Each mutant below that names A2 fails it. |
| A3 | `BackupStatusTest`: `without a receipt there is no verified backup`, and the first assertion of the test of A2 | Pass. The mutant that throws fails both. |
| A4 | The diff: `selectAllVerifiedBackupReceipts`, then `selectVerifiedBackupReceiptEntries` for the chosen receipt, and no other query | For the reviewer. The public members hold `String`, `Long`, `Int`, `VerifiedBackup`, `BackupStatus` and the receiver `ApplicationAssembly`. |
| A5 | The `dod_command` on the test commit 54803b1e, whose `lastVerified` returns null | Exit 1, 3 tests, 2 failed on an assertion: `did not expect to find [VerifiedBackup(receiptId=b, ...)] but found [null]` (A1) and `did not expect to find [full] but found [null]` (A2). |

After the RED run, one path of the test changed from `audio/p/1.m4a` to `audio/photos/1.m4a`. It catches the last mutant of the list. Both assertions that failed stay as they were.

Mutants, in two Gradle runs with an unchanged copy that passed. Each one failed the test of its item:
- A1: the first row counts; the last row counts; the latest start counts; equal times give the smaller id; equal times give the first row; the two times are swapped; every file counts as a photo; the files of all receipts count; a path that holds `photos/` in another place counts.
- A2: a property receipt counts; a revoked receipt counts; a receipt after the clock counts; a receipt at the time of the clock does not count.
- A3: it throws without a receipt.
