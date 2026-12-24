---
id: T5-BACKUP-CHECK-STORAGE
title: A full disk that prevents creation or reading of the comparison database gives Failed and not DamagedDatabase
status: todo
depends_on: [T5-BACKUP-SNAPSHOT-CHECK]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/DatabaseCheck.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/DataSnapshot.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DatabaseCheckTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/SnapshotCheckTest.kt
  - specs/tasks/T5-BACKUP-CHECK-STORAGE.md
plan_ref: plans/backup-restore.md
sweep: "git grep on 9f411b01 for checkDatabase, DatabaseCheck and DamagedDatabase under android/. Only takeSnapshot calls checkDatabase and reads its result. Only DataSnapshot.kt and SnapshotCheckTest.kt name DamagedDatabase. FullBackup passes each Problem on. T5-BACKUP-IO lists the folder of these files and does not start as it stands."
diagnosis:
  root_cause: "checkDatabase makes a new database beside the copy and compares the schemas. One catch block returns Incomplete for each exception, also when that new database cannot be made. takeSnapshot returns DamagedDatabase for everything that is not Complete."
  repro: "SnapshotCheckTest with a driver whose new database gets one page: SQLite answers SQLITE_FULL, and the snapshot of a whole database is DamagedDatabase."
  same_class: "An IOException at the copy, at the read of a media file or in StagingFolder.fill already gives Failed. A missing media file gives MissingFiles."
requirements:
  - R1. IF checkDatabase cannot make or read the new database that it compares with, THEN it shall return NotChecked.
  - R2. IF checkDatabase returns NotChecked, THEN takeSnapshot shall return Failed.
  - R3. A copy that is damaged, incomplete, from a newer app or with other numbers shall be refused with the same result as before while the new database can be made and read.
forbid:
  - A change to a frozen path
  - A snapshot that is Ready without a check that returned Complete
non_goals:
  - "The text for the user. No page shows a Problem yet. The card Run of plans/backup-page.md gives each failure its text."
  - "A full disk while an older copy is migrated. It stays Incomplete, because the driver then writes into the copy itself. The copy of a backup has the version of the app, so only a restore migrates one, and no code of the app restores yet."
  - "The reason of the storage failure. DataSnapshot.Failed holds none today."
acceptance:
  - "A1 [R1] DatabaseCheckTest - a driver that gets one page for a new database fails with SQLITE_FULL, and the check of a whole copy gives NotChecked. So does a new database that opens and cannot be read, and a check whose folder does not exist. The first two leave no other file beside the copy (dod)."
  - "A2 [R2] SnapshotCheckTest - with the same driver, the snapshot of a whole database is Failed (dod)."
  - "A3 [R3] The other tests of DatabaseCheckTest, SnapshotCheckTest and DataSnapshotTest pass with no line changed (dod)."
  - "A4 RED first - the test commit holds the new value NotChecked, which no code returns. The DoD exits 1, and the two new tests fail on their assertions: Incomplete in place of NotChecked, and DamagedDatabase in place of Failed. Attempt evidence holds the exit code and the failed tests."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.DatabaseCheckTest" --tests "nz.myinspection.core.application.SnapshotCheckTest" --tests "nz.myinspection.core.application.DataSnapshotTest"
dod_exit: 0
dod_assert: The three classes pass on SQLite files - a full disk for the new database of the check gives NotChecked and Failed, and each damaged or incomplete copy is refused as before. With the stub of A4 it exits 1.
review_gate: codex {verdict:pass}
budget: 60
hygiene: R4 mutants, each must fail a named test - a new database that cannot be made gives Incomplete (A1); only an IOException gives NotChecked (A1); a new database that cannot be read gives Incomplete (A1); a folder that is missing gives Incomplete (A1); each exception gives NotChecked (A3); NotChecked gives DamagedDatabase (A2); NotChecked gives Ready (A2); each refused copy gives Failed (A3)
doc_sync: None after merge.
---

# T5-BACKUP-CHECK-STORAGE

## Deliverable
`takeSnapshot` returns `Failed` when the check of its copy cannot make or read its own database.
New: the value `DatabaseCheck.NotChecked`. `DataSnapshot` gets no new value.

## Why
The copy can fit on the disk while the new database beside it does not. The page would then tell the user that the database is damaged, although it is whole.

## Decisions
- `checkDatabase` gets a value of its own and throws no exception. A restore will call it too, and must not call a good backup damaged for this reason.
- Every exception of the two lines that make and read the new database counts, not only an `IOException`. SQLite reports a full disk with an exception of the driver. These lines do not read the copy, so they cannot find damage in it.
- An exception of the driver on the copy itself stays `Incomplete`, as strict as today.

## Not proven
The page limit of SQLite stands for a full disk, on the desktop JVM. No test ran on a full disk or on Android.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `DatabaseCheckTest`: `a check that cannot make its own database says nothing about the copy`. The driver error is 13, SQLITE_FULL. The helper `check` compares the list of files beside the copy | Pass |
| A2 | `SnapshotCheckTest`: `a full disk that stops the check is not called damage` | Pass |
| A3 | The 8 earlier tests of the three classes. The diff changes no line of them | Pass |
| A3 | `DatabaseCheckTest`: `a full disk while the copy itself is migrated leaves the copy refused`, a new test for the boundary in `non_goals` | Pass |
| A4 | The `dod_command` on the test commit cdcb762d, where no code returns `NotChecked` | Exit 1. 2 of 11 tests failed on an assertion |

The failures of A4:
- `a check that cannot make its own database says nothing about the copy`: expected NotChecked, found Incomplete.
- `a full disk that stops the check is not called damage`: expected Failed, found DamagedDatabase.

Mutants, 9 in one Gradle run with unchanged copies that passed. Each one failed a test of its item:
- A1: a new database that cannot be made gives Incomplete; only an IOException gives NotChecked; a new database that cannot be read gives Incomplete; a folder that is missing gives Incomplete.
- A2: NotChecked gives DamagedDatabase; NotChecked gives Ready.
- A3: each exception gives NotChecked; SQLITE_FULL on the copy itself gives NotChecked; each refused copy gives Failed.

Callers: `FullBackupTest` (4 tests) and the 11 tests of `nz.myinspection.app.export.backup` pass with no change to `FullBackup.kt` or `DocumentBackup.kt`.

Changed lines by `git diff --numstat`, added/deleted: `DatabaseCheck.kt` 6/2, `DataSnapshot.kt` 7/3, `DatabaseCheckTest.kt` 20/0, `SnapshotCheckTest.kt` 4/0. The sum is 42. The budget is 60.
