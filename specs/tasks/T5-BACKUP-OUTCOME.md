---
id: T5-BACKUP-OUTCOME
title: Each result of a document backup has one outcome, and only a verified backup has the outcome VERIFIED
status: todo
depends_on: [T5-BACKUP-INSPECTION-COUNT]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/backup/BackupOutcome.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/backup/BackupOutcomeTest.kt
  - specs/tasks/T5-BACKUP-OUTCOME.md
plan_ref: plans/backup-page.md
sweep: "On 98fc4d52, DocumentBackupResult holds a Result of FullBackupRun and a DocumentFailure or null. FullBackupResult has 4 forms, DataSnapshot.Problem 3, ArchiveReceiptFailure 4 values and DocumentFailure 4 values. No code under android/app/src/main maps one of them to a text or a state."
requirements:
  - R1. DocumentBackupResult.outcome() shall return VERIFIED for FullBackupResult.Verified and for no other result.
  - R2. For each other result, outcome() shall return the value of section Outcomes.
  - R3. The mapping shall use a when without else for each sealed type and each enum, so that a new value does not compile without an outcome.
forbid:
  - A text for the user in this file
  - A change to DocumentBackup.kt, DocumentStore.kt or a file under android/core/
non_goals:
  - "The text and the recovery of each outcome: T5-BACKUP-TEXTS"
  - "The outcome INTERRUPTED, which no result has: T5-BACKUP-ATTEMPT"
acceptance:
  - "A1 [R1][R2] BackupOutcomeTest - each form of FullBackupResult, each problem of the snapshot, each failure of the receipt, and each failure of the provider with and without a reason has the outcome of section Outcomes. An exception has UNEXPECTED (dod)."
  - "A2 [R3] outcome() has four when expressions, over FullBackupResult, DataSnapshot.Problem, ArchiveReceiptFailure and DocumentFailure. None has an else, and no other branch chooses an outcome (reviewer-verified against the diff)."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test, the enum and an outcome() that returns INTERRUPTED. The test fails on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.backup.*"
dod_exit: 0
dod_assert: BackupOutcomeTest passes - every result has the outcome of the card, and only a verified backup is VERIFIED. The other tests of the package pass. With the stub of A3 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail A1 - an exception is NOT_STARTED; a refused check is VERIFIED; an incomplete receipt is CHECK_FAILED; a failure without a reason of the provider is PROVIDER_UNAVAILABLE; a full drive is PROVIDER_UNAVAILABLE; missing files are DATABASE_DAMAGED; a failed copy is DATABASE_DAMAGED
doc_sync: None after merge.
---

# T5-BACKUP-OUTCOME

## Deliverable
The enum `BackupOutcome` and the function `DocumentBackupResult.outcome()` in `export/backup`. Nothing calls them yet.

## Why
The Backup page shows one reason and one recovery for a failed backup. The result of a document backup spreads the reason over four types.

## Outcomes
| Result | Outcome |
|---|---|
| `Verified` | VERIFIED |
| an exception | UNEXPECTED |
| `NotStarted` | NOT_STARTED |
| `NoSnapshot`: `MissingFiles`, `Failed`, `DamagedDatabase` | FILES_MISSING, DATA_NOT_READ, DATABASE_DAMAGED |
| `VERIFY_UNAVAILABLE` with `UNAVAILABLE`, `ACCESS_DENIED`, `FULL`, `NOT_EMPTY` | PROVIDER_UNAVAILABLE, ACCESS_DENIED, DESTINATION_FULL, DOCUMENT_NOT_EMPTY |
| `VERIFY_UNAVAILABLE` without a reason of the provider | DATA_NOT_READ |
| `VERIFY_READBACK_MISMATCH` | CHECK_FAILED |
| `RECEIPT_INCOMPLETE`, `VERIFY_IDENTITY_MISMATCH` | UNEXPECTED |

- INTERRUPTED is for an attempt whose process ended. No result maps to it.
- `VERIFY_UNAVAILABLE` without a reason means that no call on the document failed. Then the app could not read one of its own files.
- Core also returns `VERIFY_READBACK_MISMATCH` if the archive could not be made whole, for example because a file changed or the list of files is too long. That can be before the first byte. So CHECK_FAILED speaks of the backup, not of the file.
- The names of the enum are stored by T5-BACKUP-ATTEMPT, so a later card must not rename one.

## Order
After T5-BACKUP-INSPECTION-COUNT, because the test makes a `Verified` with two values. T5-BACKUP-ATTEMPT waits for it.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle. One Gradle run on the prototypes of all cards of the run together also passed the tests of the `dod_command`.
- RED, the stub of A3: the one test failed on an assertion.
- GREEN, the prototype: it passed.
- Mutants: 7 of 7 failed A1, and the unchanged control passed.

## Size estimate
A prototype changes 65 lines by `git diff --numstat`, added/deleted: `BackupOutcome.kt` 43/0, `BackupOutcomeTest.kt` 22/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `BackupOutcomeTest`: `each result has its outcome, and only a verified backup is verified`, in the `dod_command` on 75d6082b | Pass. The command: exit 0, 14 tests, 0 failed, 0 skipped. Mutants M1 to M7 fail the test. |
| A2 | `BackupOutcome.kt` in the diff, for the reviewer | `outcome()` has four `when` expressions, over `FullBackupResult`, `DataSnapshot.Problem`, `ArchiveReceiptFailure` and `DocumentFailure`. None has an `else`. The first and the last also have a `null` branch: an exception, and no reason of the provider. |
| A3 | The `dod_command` on the test commit 983b79fe, whose `outcome()` returns INTERRUPTED | Exit 1, 14 tests, 1 failed: the test of A1, with `java.lang.AssertionError: expected [VERIFIED] but found [INTERRUPTED]`. |

Mutants of `BackupOutcome.kt` on 75d6082b, all in one Gradle run, each in a copy of its own. The unchanged copy passed. Each mutant failed the test of A1 on an assertion:
- M1 an exception is NOT_STARTED.
- M2 a refused check (`VERIFY_READBACK_MISMATCH`) is VERIFIED.
- M3 an incomplete receipt is CHECK_FAILED.
- M4 a failure without a reason of the provider is PROVIDER_UNAVAILABLE.
- M5 a full drive is PROVIDER_UNAVAILABLE.
- M6 missing files are DATABASE_DAMAGED.
- M7 a failed copy is DATABASE_DAMAGED.

The guards of the change are the two `null` branches: M1 and M4 are their loosened forms. Size by `git diff --numstat`, the card file not counted: 66 lines added, 0 deleted.
