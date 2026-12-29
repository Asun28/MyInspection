---
id: T5-BACKUP-FIXTURE-NO-SYNC
title: The database of DataFixture does not wait for the disk, so ten test classes take less time
status: todo
depends_on: [T5-BACKUP-SNAPSHOT]
parallelizable_with: []
allow_paths:
  - android/core/src/test/kotlin/nz/myinspection/core/application/DataSnapshotTest.kt
  - specs/tasks/T5-BACKUP-FIXTURE-NO-SYNC.md
plan_ref: plans/backup-restore.md
sweep: "On 0caf1711c, git grep -l DataFixture -- android finds ten files, all test classes of core.application: ArchivedPhotosBackupTest, DataSnapshotTest, DatabaseCheckTest, FullBackupTest, PhotoCleanupDuringBackupTest, ReportExportsTest, RequestRestoreTest, RestoreCheckTest, RestoreFilesTest and SnapshotCheckTest. None of them starts a process."
requirements:
  - R1. The driver of DataFixture shall open each connection with synchronous OFF.
  - R2. The function openAsTheApp shall keep synchronous FULL. The tests open with it the files that the code of the app gets.
  - R3. Each test that ran in the ten classes before this card shall run after it, with the same steps, assertions and time limits.
forbid:
  - A change to a file outside allow_paths, also to openAsTheApp in DatabaseCheckTest.kt and to AppDatabaseDriver.kt or its test
  - A changed or removed test, assertion or time limit
  - A new dependency
non_goals:
  - "The time that these tests spend outside the database of the fixture, for example in the files that openAsTheApp opens and in the key of an archive"
  - "Other tests that open a SQLite file of their own"
acceptance:
  - "A1 [R1][R2] DataSnapshotTest, the fixture does not wait for the disk, and a file that is opened as the app does: PRAGMA synchronous gives 0 through the driver of the fixture, and 2 through openAsTheApp (dod)."
  - "A2 [R3] Attempt evidence holds the names of the tests in the reports of the RED run and of the GREEN run. Both have the same names: each test that the ten classes have on the base, and the one of A1. None is skipped. The diff changes no line of an existing test."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test of A1 and a fixture whose driver is no longer private and still has no property. The test of A1 fails on its first assertion, 2 in place of 0, and every other test passes."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.ArchivedPhotosBackupTest" --tests "nz.myinspection.core.application.DataSnapshotTest" --tests "nz.myinspection.core.application.DatabaseCheckTest" --tests "nz.myinspection.core.application.FullBackupTest" --tests "nz.myinspection.core.application.PhotoCleanupDuringBackupTest" --tests "nz.myinspection.core.application.ReportExportsTest" --tests "nz.myinspection.core.application.RequestRestoreTest" --tests "nz.myinspection.core.application.RestoreCheckTest" --tests "nz.myinspection.core.application.RestoreFilesTest" --tests "nz.myinspection.core.application.SnapshotCheckTest"
dod_exit: 0
dod_assert: Every test of the ten classes passes, and none is skipped. With the test commit of A3 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail the test of A1 - the level NORMAL; the level set by one PRAGMA through the driver and not by a property; openAsTheApp with the level OFF
doc_sync: None after merge.
---

# T5-BACKUP-FIXTURE-NO-SYNC

## Deliverable
`DataFixture` opens its database with the property `synchronous=OFF`. One new test reads the level. No file of the app and no existing test changes.

## Why
Ten test classes use `DataFixture`, and most coming restore cards run some of them. Outside a transaction each statement of the fixture is a commit of its own, and with the level FULL each commit waits for the disk.

Three measurements of 2026-12-30, each with the old and the new fixture started at the same moment, on a machine at 100 % processor load:
- All ten classes in one JVM, on 8fb0e565e: 254 s before and 146 s after. The new run ended first, so the old one had less load at its end.
- Each class in a JVM of its own, on 8fb0e565e, in seconds with the start of the JVM:

| Class | Before | After |
|---|---|---|
| ArchivedPhotosBackupTest | 35 | 19 |
| DataSnapshotTest | 14 | 7 |
| DatabaseCheckTest | 51 | 39 |
| FullBackupTest | 17 | 9 |
| PhotoCleanupDuringBackupTest | 24 | 19 |
| ReportExportsTest | 30 | 16 |
| RequestRestoreTest | 12 | 7 |
| RestoreCheckTest | 61 | 41 |
| RestoreFilesTest | 30 | 12 |
| SnapshotCheckTest | 33 | 22 |
| Sum | 307 | 191 |

- `RestoreFilesTest` alone with the four tests that T5-RESTORE-FILES-REQUEST added, on 0caf1711c: 156 s before and 72 s after.

These are times of one machine with other lanes on it. The card promises no factor, and no check looks at a time.

## Why no test loses its proof
The level decides one thing: if SQLite waits until the disk has the bytes. By the documentation of SQLite, the data is safe with OFF when the program crashes. Only a crash of the operating system or a power cut can damage it. Another connection and a copy of the file read the same bytes with OFF and with FULL. The locks and the rollback journal stay.

| What the classes do | Where | Why it does not need the sync |
|---|---|---|
| A second connection writes while a transaction is open | `DataSnapshotTest`, through `writeBeside` | It gets SQLITE_BUSY from the lock, and not from the disk |
| The file is copied while a transaction is open | each `takeSnapshot`: `DataSnapshotTest`, `SnapshotCheckTest`, `ArchivedPhotosBackupTest`, `FullBackupTest`, `PhotoCleanupDuringBackupTest`, `RestoreFilesTest` | That transaction changes nothing, and each earlier commit is in the file |
| The file is copied or read while no transaction is open | `DatabaseCheckTest`, `RestoreCheckTest`, `RestoreFilesTest` | The same |
| Other threads use the database | `PhotoCleanupDuringBackupTest`, `RequestRestoreTest`, `RestoreFilesTest` | Each has its own connection with the same property. The order comes from locks and from waits for the state of a thread |
| The journal mode changes to WAL and back | `DataSnapshotTest` | The mode is in the file. The level is not |
| A process ends | `RestoreCheckTest` | `ProcessEnd` is an exception in the same process, and it hits a file that `openAsTheApp` opened |
| A sync fails | `RestoreFilesTest` | The test replaces the function that `RestoreSwap` gets for its own sync. The database of the fixture is not part of it |
| Rows are written and read | `ReportExportsTest` | One connection after the other reads what the operating system has |

So no class keeps the old level.

## Decisions
- **A property, and no PRAGMA.** `JdbcSqliteDriver` opens a new connection for each statement outside a transaction. A level that one `PRAGMA` sets ends with its connection. A mutant shows it.
- **`openAsTheApp` stays as it is.** It stands for the driver of the app, which keeps FULL (`AppDatabaseDriverTest`). The test of A1 also holds that function to FULL, so nobody widens this change to it by accident.
- **The driver of the fixture is no longer private,** so that the test can ask it for its level. The class is internal to the tests.
- **One test more, and none less.** The new test is the only honest RED of this card. A test that measures a time would depend on the machine.

## Not proven
- The gain on another machine, on Linux or without other lanes.
- What a power cut does to the file of a test. The test deletes that file, and no test reads it later.

## Order
It needs no open card. It shares no file with T3-REPORT-PAGE-OPEN, T2-CAP2-SVC-PHOTO-ANSWER, T2-CAP2-UI-CAMERA-FIT, T5-RESTORE-CANCEL-READ and T5-RESTORE-RUN. T5-RESTORE-FILES-REQUEST and T5-BACKUP-COMPOSITION are merged, and this card changes no file of them. A card that merges first can add a test that uses the fixture. The lane then reads that test for a use of the sync, as in the table above.

## Drafting evidence
Runs of 2026-12-30 with the Kotlin 2.4.10 compiler, TestNG and sqlite-jdbc 3.51.3.0, on 8fb0e565e and without Gradle where not said.
- RED, the stub of A3: the test of A1 failed on its first assertion, 2 in place of 0. The other two tests of `DataSnapshotTest` passed. The drafter did not run the other nine classes on the stub. Its fixture opens the database as the base does.
- Before and after: 40 of 40 tests of the ten classes passed on the base, and 41 of 41 on the prototype. The names differ by the test of A1 only.
- The same on 0caf1711c for `RestoreFilesTest`, the one class that changed since: 6 of 6 tests passed before and after. So the ten classes have 44 tests there, and 45 with this card.
- Mutants: 3 of 3 failed the test of A1.
- Gradle, the `dod_command` on this prototype, on 8fb0e565e: exit code 0 and 41 tests, none skipped, with the same names as in the run without Gradle. Gradle did not run on 0caf1711c.

## Size estimate
A prototype changes 10 lines by `git diff --numstat`, added/deleted: `DataSnapshotTest.kt` 9/1.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the ten classes passes.

## Attempt evidence
The code is that of commit 7fac7134e. Later commits of the branch change only this card and merge master. The base of the RED and GREEN runs is 9d357074f.

| Item | Proof | Result |
|---|---|---|
| A1 | `DataSnapshotTest`, `the fixture does not wait for the disk, and a file that is opened as the app does`: 0 through the driver of the fixture, 2 through `openAsTheApp` | Pass. M1, M2 and M3 fail it |
| A2 | The names in the reports of the RED run and of the GREEN run, listed below. `git diff 9d357074f 7fac7134e` deletes one line, the declaration of the driver in `DataFixture` | The two lists are equal, 45 names each, none skipped. The source of the base has 44 of them, and the other one is the test of A1. No line of an existing test changed |
| A3 | The `dod_command` on the test commit 221e219f2 | Exit 1. 45 tests, 1 failed. The test of A1 failed on its first assertion: `java.lang.AssertionError: OFF expected [(true, 0)] but found [(true, 2)]` |

GREEN: the `dod_command` on 7fac7134e ended with exit code 0. 45 tests, 0 failed, 0 skipped. Each of the ten reports was written after the start of its run, in both runs.

Mutants, one Gradle run with copies of `DataSnapshotTest.kt` in packages of their own. The unchanged control passed 3 of 3 tests in that run. Each mutant failed only the test of A1.

| Mutant | Change | Message |
|---|---|---|
| M1 | The level NORMAL | `OFF expected [(true, 0)] but found [(true, 1)]` |
| M2 | One `PRAGMA synchronous = OFF` through the driver, and no property | `OFF expected [(true, 0)] but found [(true, 2)]` |
| M3 | `openAsTheApp` with the level OFF | `FULL expected [(true, 2)] but found [(true, 0)]` |

Guards: the change adds no comparison, early return or filter.

Use of the sync: the ten classes were read again on 9d357074f, which holds PR 964 and PR 965. No test simulates a power cut, and no test reads the level except the one of A1. The waits for another thread look at its state, its result or the queue of the lock. The failed sync in `RestoreFilesTest` is the function that `RestoreSwap` gets.

Time, with other lanes on the machine:
- Gradle, one run each, one after the other: the sum of the ten reports is 56.3 s in the RED run and 60.9 s in the GREEN run. These two runs show no gain.
- The compiled classes of 7fac7134e, started with `java` and TestNG, against a copy whose fixture has the level FULL. One JVM at a time, in changing order, temp files on D: 185.1 s and 191.7 s with FULL, 89.1 s and 98.5 s with OFF. With FULL 1 of 45 tests fails, and with OFF none.
- Why the two Gradle runs show no gain is not proven. The load of the machine was not recorded.

The tests in the reports of both runs:
- ArchivedPhotosBackupTest, 3:
  - a backup leaves out an archived photo that an older backup holds, unless its file is there
  - a copy that lost the row or the state of an archived photo is refused
  - a photo without its file is missing if it is not archived or no valid backup holds it
- DataSnapshotTest, 3:
  - a snapshot holds the database of one moment and the stored bytes of each photo
  - each missing file is named, and a snapshot fails in write-ahead mode, on a failed copy or a transaction around it
  - the fixture does not wait for the disk, and a file that is opened as the app does
- DatabaseCheckTest, 6:
  - a check that cannot make its own database says nothing about the copy
  - a complete database gives its numbers, and an older one is migrated first
  - a database that lacks a part of the schema or has another part is refused
  - a full disk while the copy itself is migrated leaves the copy refused
  - a newer or damaged database and other files than its rows name are refused
  - the file of an archived photo can be absent, and no other file
- FullBackupTest, 4:
  - a file that stays is reported beside the result, and it stops the next backup
  - a verified backup opens with the password, holds every file, counts the inspections and has a receipt
  - an archive that reads back changed, a second run and a retired assembly give no receipt
  - without a snapshot the destination is not touched
- PhotoCleanupDuringBackupTest, 3:
  - a backup waits for the cleanup that runs before it reads the database
  - a cleanup runs again after each way a backup ends, and before a failed document is closed
  - until the archive is written a cleanup changes nothing and asks for another run, and the read-back does not hold it
- ReportExportsTest, 6:
  - a full disk is named, for the file and for the receipt, and another failure of the writer is thrown
  - a new report names a missing photo, and a stored report needs none
  - a new report names each camera photo whose file changed, compares no imported photo, and an earlier report stays usable
  - an export makes one verified file for each audience and quality, and the same export again gives the stored one
  - an imported inspection prints as an import
  - rows that give no report are damaged rows, and any other failure is thrown
- RequestRestoreTest, 5:
  - a restore waits for a write that runs, and until then its own steps and other writes go on
  - a restore waits for the file and the record of a photo, and until then other writes go on
  - a restore waits for the photo cleanup that runs, and no step of that cleanup waits for the restore
  - during a request nothing writes, and only after a request that does not stand the app writes on
  - while something writes for too long nothing is asked, and the app writes on
- RestoreCheckTest, 5:
  - a deletion of the report receipts that fails or ends the process gives every old byte back
  - a process that ends in the check leaves the old data, and nothing beside the live database
  - a restore deletes the report receipts and no other row or file, so a report can be made again
  - data that does not pass the check in the live place gives every old byte back
  - the database and the photos of a backup replace the old ones, and an older schema is migrated
- RestoreFilesTest, 6:
  - a backup that the app cannot use gives its reason, and says if files of it stay
  - a clear or a check that begins while a request waits runs after its answer, and the next start has the whole backup
  - after a request that can stand each later one has the same end at once, for each backup
  - after a request that does not stand the same backup can be asked for again, and the next start has its data
  - the numbers of a backup stand beside the live ones, and the check changes no live file
  - the swap gets no files but those of the present backup, also when a clear or a check leaves some
- SnapshotCheckTest, 4:
  - a copy with fewer properties, tenancies, inspections or templates than the live database is refused
  - a full disk that stops the check is not called damage
  - a live database without a template and a property gives a snapshot, and one that lacks a table does not
  - a new database in the place of the copy is refused, also if it has a template

Size by `git diff --numstat`, the card file not counted: 10 lines, 9 added and 1 deleted, budget 120.
