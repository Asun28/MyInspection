---
id: T5-BACKUP-SNAPSHOT
title: takeSnapshot gives the database and every active photo file of one moment as the source files of a full backup
status: todo
depends_on: [T5-BACKUP-ASSET-PATHS-SQL, T2-CAP2-DB-JOURNAL-MODE]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/DataSnapshot.kt
  - android/core/src/main/kotlin/nz/myinspection/core/media/StreamDigests.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DataSnapshotTest.kt
  - specs/tasks/T5-BACKUP-SNAPSHOT.md
plan_ref: plans/backup-restore.md
requirements:
  - R1. takeSnapshot shall copy the database file and read the active asset paths inside one database transaction of its own that changes no row.
  - R2. takeSnapshot shall return db.sqlite from that copy, then each active asset path, with the SHA-256 and the size of the stored file and the property id of its path.
  - R3. IF a path does not name a regular file below the media folder, THEN takeSnapshot shall return MissingFiles with every such path.
  - R4. IF the header of the copy does not name the rollback journal, or a file cannot be read or copied, THEN takeSnapshot shall return Failed.
forbid:
  - A change to a frozen path, core/backup/format included
  - photo.content_hash as the hash of a source file
non_goals:
  - "Encryption, the destination and the receipt: T5-BACKUP-FULL-RUN, which also deletes the staging folder"
  - "The check that the copy is a complete database: T5-BACKUP-DATABASE-CHECK and T5-BACKUP-SNAPSHOT-CHECK"
  - "A backup that leaves out a missing photo. ADR-0006 refuses it, and the owner confirmed that for now on 2026-12-24."
  - "A photo that T5-LOCAL-MEDIA-RETENTION archived. The owner ruled on 2026-12-24 that a new backup leaves it out. A later card of plans/backup-restore.md does that before retention starts."
  - "Reports and secrets. Format v1 has no place for them."
  - "Settings. This version leaves them out on purpose: the photo quality, the capture defaults and the record of the reminders shown, which are preferences files. The area configs/ of the package stays empty."
  - "A test with each writer of the app beside the copy: T5-BACKUP-IO, A7"
acceptance:
  - "A1 [R1] DataSnapshotTest - when takeSnapshot looks for the database file to copy it, a write by a second connection is refused (dod)."
  - "A2 [R2] In the same test the sources are db.sqlite without a property and the photo with its property. The photo row holds another hash. Both sources have the hash and the size of their bytes, and the photo has the bytes of the stored file. The copy opens and lists the photo (dod)."
  - "A3 [R3] DataSnapshotTest - of three photos one has no file and one has a folder in its place, and MissingFiles names both (dod)."
  - "A4 [R4] In the same test a live database in write-ahead mode gives Failed, and so does a copy that cannot be written (dod)."
  - "A5 [R1] In the same test a call inside another transaction throws an IllegalStateException (dod). The read of the paths and the copy stand in one transaction block (reviewer-verified against the diff)."
  - "A6 StreamDigestsTest passes unchanged (dod)."
  - "A7 RED first - the test commit holds a takeSnapshot that always returns Failed. The DoD exits 1, and both tests of DataSnapshotTest fail on their assertions. Attempt evidence holds the exit code and the failed tests."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.DataSnapshotTest" --tests "nz.myinspection.core.media.StreamDigestsTest"
dod_exit: 0
dod_assert: DataSnapshotTest passes on a SQLite file and real photo files - no write runs beside the copy, the hash is the hash of the stored file, each missing file is named, and a database in write-ahead mode gives no snapshot. StreamDigestsTest passes. With the stub of A7 it exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - no transaction (A1); a transaction of the caller is accepted (A5); the copy runs after the transaction (A1); the journal mode is not looked at (A4); a failed copy is not caught (A4); missing files are left out (A3); only the first missing file is named (A3); the owner is the inspection (A2); the database has an owner (A2)
doc_sync: None after merge.
---

# T5-BACKUP-SNAPSHOT

## Deliverable
`ApplicationAssembly.takeSnapshot(files)` gives the source files of a full backup: the database at one moment and each file that an active row of that moment names.
New: `DataSnapshot`, `AppDataFiles` and `DataSnapshotTest`. `StreamDigests.digest` becomes internal, so the snapshot uses the one hash loop.

## Why
`BackupWriter` needs each file with its hash and size before it writes. No code makes that list, and no code copies the live database.
A copy beside a writer can hold half of a commit. In WAL mode a copy of the main file lost a committed row in a run of 2026-12-23.

## Design notes
- T2-CAP2-DB-JOURNAL-MODE turns WAL off. The pool of Android then holds one connection, so another write waits until the transaction ends. On the JVM a second connection gets `database is locked`.
- The transaction changes nothing, so SQLite holds no changed page back. With a rollback journal the main file then holds every commit.
- The mode is read from the copy: bytes 18 and 19 of a SQLite file are 1 with a rollback journal and 2 in WAL mode. So a phone that opens the database in WAL mode all the same gives no snapshot, and neither does a copy that cannot be read.
  A run of 2026-12-24 showed the bytes: 1 and 1 in TRUNCATE mode, and 2 and 2 in WAL mode, also with an empty log. The size of the log file is no proof, because an unreadable file has the size 0 in Java.
- The copy opens and closes the live file a second time. On Linux that close drops the file locks of the process (SQLite, "How To Corrupt An SQLite Database File", section 2.2).
  Only the one connection of the app protects the copy. No second connection and no second process may write to the live file.
- The function copies the file at the given path. It cannot see that the path names another database than the open one. The composition card gives it the path that the app opened.
- The transaction covers the read of the paths and the copy of the database. The photos are hashed after it, so a save waits only for the copy.
- A photo that is removed after the transaction gives MissingFiles, Failed, or a refusal by the writer. The next run is correct.
- Two paths that differ only in case are two files on the phone, so both go into the package. A restore refuses the package on a file system that ignores case (T5-RESTORE-UNPACK). The ids of the app are lower case, so no such pair exists today.
- The staging folder gets a plain copy of the database. T5-BACKUP-FULL-RUN holds it as a StagingFolder and deletes it. It must be private internal storage, as ADR-0006 requires. The composition card of the plan chooses it.
- The function is internal. T5-BACKUP-FULL-RUN is its caller.

## Not proven
The tests run on the desktop JVM. The Backup page card of the plan takes the evidence on Android.

## Drafting evidence
Runs of 2026-12-24 on the prototype of 059d8eae: the Kotlin 2.4.10 compiler and TestNG on the compiled classes of :core, without Gradle. The `dod_command` was not run.
- RED, the stub of A7: 2 of 2 tests failed on their assertions.
- GREEN, the prototype of this card alone: 2 of 2 passed. The query of T5-BACKUP-ASSET-PATHS-SQL stood in the generated class by hand.
- Mutants: 9 of 9 failed their named test.

## Size estimate
A prototype on 059d8eae with T5-BACKUP-ASSET-PATHS-SQL changes 117 lines by `git diff --numstat`, added/deleted: `DataSnapshot.kt` 44/0, `StreamDigests.kt` 1/1, `DataSnapshotTest.kt` 71/0.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two classes passes.

## Attempt evidence
Runs of 2026-12-24 (New Zealand time) by the orch lane (session 03bae268, goal g-20261223233502-f0443d), on base 9214aa04, Windows with JDK 17.

| Step | Result |
| --- | --- |
| RED on 6a9797eb, the two tests against a `takeSnapshot` that always returns Failed | DoD exit 1: 6 tests, 2 failed |
| RED on adb3a11e, the final tests against the same stub | DoD exit 1 in 80 s: 6 tests, 2 failed. The first test: `Expected value to be of type DataSnapshot$Ready, actual DataSnapshot$Failed`. The second test: `expected [MissingFiles(relPaths=[...two paths...])] but found [Failed]` |
| GREEN on a2bfeac0 | DoD exit 0 in 62 s: DataSnapshotTest 2 tests and StreamDigestsTest 4 tests, 0 failed |

In the table, "snapshot test" is `a snapshot holds the database of one moment and the stored bytes of each photo`. "Failure test" is `each missing file is named, and a snapshot fails in write-ahead mode, on a failed copy or a transaction around it`.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | Snapshot test: the write of the second connection gets the SQLite error 5 (SQLITE_BUSY) | pass |
| A2 | Snapshot test: names, owners, hash, size and bytes of both sources, and the copy lists the photo | pass |
| A3 | Failure test: MissingFiles names the photo without a file and the photo with a folder in its place | pass |
| A4 | Failure test: Failed in WAL mode, and Failed with a file in the place of the folder for the copy | pass |
| A5 | Failure test: IllegalStateException inside another transaction. `copyDatabase` holds the read and the copy in one `transactionWithResult` block | pass; the block is for the reviewer |
| A6 | StreamDigestsTest, unchanged: 4 tests | pass |
| A7 | The two RED rows above | exit 1 |

Mutants and guard sweep on a2bfeac0, each on its own copy, in one Gradle run. The unchanged copy (control) passed 2 of 2. M5b ran in a second run with its own control.

| Mutant | Killed by |
| --- | --- |
| M1 no transaction | snapshot test: error 5 expected, the write went through |
| M2 a transaction of the caller is accepted | failure test: no IllegalStateException |
| M3 the copy runs after the transaction | snapshot test: the write went through |
| M4 the journal mode is not looked at | failure test: Failed expected in WAL mode |
| M5 no failure of a file is caught | failure test: the IOException left the function in WAL mode |
| M5b only a failed copy is not caught | failure test: the FileNotFoundException of the blocked copy left the function |
| M6 missing files are left out | failure test: MissingFiles expected |
| M7 only the first missing file is named | failure test: two paths expected |
| M8 the owner is the inspection | snapshot test: owners |
| M9 the database has an owner | snapshot test: owners |
| G1 a path outside the media folder is accepted | failure test: `../live.db` expected in MissingFiles |
| G2 no look for the file | failure test: MissingFiles expected |
| G3 an old copy in the folder stops the run | failure test: MissingFiles expected in the third run |
| G4 the parameter `folder` is ignored | failure test: Failed expected |
| G5 the copy runs before the read of the paths | snapshot test: the write went through |

- The refusal of A5 uses a closed probe transaction and not `noEnclosing`, by the lesson of T3-IMPORT-COMMIT-COMMITTER. No test tells the two forms apart, because both throw an IllegalStateException.
- Size by `git diff --numstat`, added/deleted: `DataSnapshot.kt` 47/0, `StreamDigests.kt` 1/1, `DataSnapshotTest.kt` 71/0. That is 120 lines, the budget.
