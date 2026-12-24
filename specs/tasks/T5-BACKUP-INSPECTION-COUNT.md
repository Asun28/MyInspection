---
id: T5-BACKUP-INSPECTION-COUNT
title: The result of a verified full backup holds the number of inspections of its snapshot
status: merged
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/DataSnapshot.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/FullBackup.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/FullBackupTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/backup/DocumentBackupTest.kt
  - specs/tasks/T5-BACKUP-INSPECTION-COUNT.md
plan_ref: plans/backup-page.md
sweep: "On 98fc4d52, git grep under android for FullBackupResult.Verified( and DataSnapshot.Ready( finds their two constructors in FullBackup.kt and DataSnapshot.kt, and calls in FullBackupTest.kt and DocumentBackupTest.kt. No other code makes one."
requirements:
  - R1. WHEN takeSnapshot returns Ready, Ready.inspections shall be the number of inspections in the copy of the database that are not deleted.
  - R2. WHEN a full backup is verified, FullBackupResult.Verified.inspections shall be the number of its snapshot.
forbid:
  - A second count of the inspections, or a read of the live database after the copy
  - A change under android/core/src/main/sqldelight/ or to another frozen path
non_goals:
  - "The store of the number: T5-BACKUP-RUN-RECORD"
acceptance:
  - "A1 [R1][R2] FullBackupTest, a verified backup opens with the password, holds every file, counts the inspections and has a receipt - the database holds one draft with a photo and three other drafts, one of them deleted, and the result holds 3 (dod)."
  - "A2 [R2] FullBackupTest, a file that stays is reported beside the result, and it stops the next backup - the result holds 1 (dod)."
  - "A3 The other tests of nz.myinspection.core.application and of nz.myinspection.app.export.backup pass (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and both fields, and takeSnapshot gives Ready the number 0. The two tests of A1 and A2 fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.*" :app:testDebugUnitTest --tests "nz.myinspection.app.export.backup.*"
dod_exit: 0
dod_assert: FullBackupTest passes - the result of a verified backup holds 3 for three live drafts and one deleted draft. The other tests of the two packages pass. With the stub of A4 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail A1 - the number of properties, of templates, of photo files, or of all files takes the place of the number of inspections
doc_sync: None after merge.
---

# T5-BACKUP-INSPECTION-COUNT

## Deliverable
`DataSnapshot.Ready` and `FullBackupResult.Verified` get the field `inspections`.

## Why
The owner ruled on 2026-12-24 (`plans/backup-page.md`, point 3): the row `Last verified backup` shows the number of inspections. `takeSnapshot` counts them in the copy, compares the number with the live database and drops it.

## Decisions
- The number comes from `DatabaseCheck.Complete` of the copy, so it says what the backup holds.
- Drafts count. A deleted inspection does not. `T5-BACKUP-LAST-DETAILS` states the same meaning.

## Order
No card must merge before this one. T5-BACKUP-OUTCOME and T5-BACKUP-RUN-RECORD wait for it.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler and TestNG, without Gradle. One Gradle run on the prototypes of all cards of the run together also passed the tests of the `dod_command`.
- RED, the stub of A4: 2 of the 4 tests of FullBackupTest failed on an assertion.
- GREEN, the prototype: 19 of 19 tests of five classes passed: FullBackupTest, DataSnapshotTest, SnapshotCheckTest, ArchivedPhotosBackupTest and DatabaseCheckTest.
- Mutants: 4 of 4 failed A1.

## Size estimate
A prototype changes 30 lines by `git diff --numstat`, added/deleted: `DataSnapshot.kt` 3/3, `FullBackup.kt` 6/6, `FullBackupTest.kt` 6/4, `DocumentBackupTest.kt` 1/1.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two packages passes.
