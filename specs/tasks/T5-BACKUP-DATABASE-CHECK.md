---
id: T5-BACKUP-DATABASE-CHECK
title: checkDatabase refuses a database copy that lacks a table, a column, an index or a file, and counts what it holds
status: merged
depends_on: [T5-BACKUP-SNAPSHOT]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/DatabaseCheck.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DatabaseCheckTest.kt
  - specs/tasks/T5-BACKUP-DATABASE-CHECK.md
plan_ref: plans/backup-restore.md
requirements:
  - R1. IF the tables, indexes and triggers of the opened copy, or the name, type or NOT NULL of an ordinary column, differ from those of a new database, THEN checkDatabase shall return Incomplete.
  - R2. IF PRAGMA integrity_check does not answer ok or the file cannot be read, THEN checkDatabase shall return Incomplete.
  - R3. IF the active asset paths of the copy are not exactly the given paths, THEN checkDatabase shall return Incomplete.
  - R4. IF the version of the copy is above the schema version of the app, THEN checkDatabase shall return NewerApp and not open the copy with the driver.
  - R5. IF the version of the copy is below 1, THEN checkDatabase shall return Incomplete and not open the copy with the driver.
  - R6. WHEN the copy passes, checkDatabase shall return Complete with the numbers of properties, tenancies, inspections and templates that are not deleted. A copy of an older version is migrated first.
forbid:
  - A change to a frozen path
  - A list of the tables of the schema in the code or in the test. The new database gives the expected schema.
non_goals:
  - "The use in a snapshot and the comparison with the live database: T5-BACKUP-SNAPSHOT-CHECK"
  - "The body of an index, a trigger or a CHECK, and the default or the key of a column"
  - "Generated columns. The schema has none, and pragma_table_info does not show them."
  - "The migrations of versions 1 to 6. :core:verifyMainMyInspectionDatabaseMigration checks them."
  - "Row hashes for each table. The hash of the whole file covers them (format v1)."
  - "A repair of a damaged live database"
  - "The caller in the restore: the composition card of plans/backup-restore.md"
acceptance:
  - "A1 [R1] DatabaseCheckTest - a copy without notice_delivery_correction, without an index or without a column gives Incomplete. So does a copy with a column of another type or with an added NOT NULL, with an added trigger, or with a trigger that has the name of a removed index (dod)."
  - "A2 [R2] DatabaseCheckTest - a file cut to 8 bytes, a file cut to 8192 bytes and a file with an empty last page give Incomplete (dod)."
  - "A3 [R3] In the same test one path too few and one path too many give Incomplete (dod)."
  - "A4 [R4][R5] In the same test version 9 gives NewerApp, and the driver opens nothing. A database without tables and version gives Incomplete, and the driver opens nothing (dod)."
  - "A5 [R6] DatabaseCheckTest - a complete copy gives its four numbers, and so does a copy of version 7 without the table of version 8. A copy without an active template and without an active property passes with these two zeros. The check leaves no other file beside the copy (dod)."
  - "A6 RED first - the test commit holds a checkDatabase that always returns Complete with zeros. The DoD exits 1, and the three tests of DatabaseCheckTest fail on their assertions. Attempt evidence holds the exit code and the failed tests."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.DatabaseCheckTest"
dod_exit: 0
dod_assert: DatabaseCheckTest passes on SQLite files - a copy that lacks a part of the schema, is damaged, is newer, has no version or names other files is refused, and an older copy is migrated and accepted with its numbers. With the stub of A6 it exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the schema is not compared (A1); the columns are not compared (A1); the type of a column is not compared (A1); NOT NULL is not compared (A1); only tables are compared (A1); a trigger passes as an index (A1); no integrity check (A2); extra files are accepted (A3); missing files are accepted (A3); a newer version is opened (A4); a file of version 0 is opened (A4); the empty database stays (A5); the number of tenancies is that of the properties (A5)
doc_sync: None after merge.
---

# T5-BACKUP-DATABASE-CHECK

## Deliverable
`checkDatabase(file, assetPaths, open)` says whether this app can use a copy of its database, and how much the copy holds.
New: `DatabaseCheck` and `DatabaseCheckTest`.

## Why
The receipt service compares the archive with what was written. It does not look into the database.
In a run of 2026-12-23 a package without the table `notice_delivery_correction` got a verified receipt. It opened at version 8, and the first read of the corrections failed.
The restore runs the same check on the unpacked files. So the same app accepts in a restore what it accepted in the backup.

## What this check does not see
A complete database that holds less than the user had looks like a complete database. Zero properties are no fault: the user can have none yet.
Zero templates are no fault either. If the app cannot read its packaged templates, it installs none and still stores properties.
So the check refuses no numbers. It returns them, and two readers use them:
- In a backup, T5-BACKUP-SNAPSHOT-CHECK compares them with the live database.
- In a restore there is no other database to compare. The Restore page shows them beside the numbers of the live data, and the user confirms.

`open` must throw for a damaged file and never put a new one in its place. The driver of the app does that since T2-CAP2-DB-KEEP-DAMAGED-FILE (issue #773). The restore relies on it.

## Design notes
- `open` opens a file as the app does. On Android it is `appDatabaseDriver` of T2-CAP2-DB-JOURNAL-MODE with an absolute path. It creates the schema in a new file and migrates an older one.
- The expected schema comes from a new database that `open` creates beside the copy, under a new name each time. A new table therefore needs no change here.
  The check deletes that file. If it cannot, the staging folder of the caller deletes it or reports it.
- The columns are read with the table function `pragma_table_info`, which SQLite has since 3.16. Android 8 has 3.18.
- The version is read from bytes 60 to 63 of the file header, because the driver of Android throws on a newer version. The driver creates the schema in a file of version 0, so the check refuses such a file first.
- The numbers count the four roots of the data. Rooms, items, photos, audio, notices, supplements, reports and settings of a property each name an inspection or a property.
  Three kinds of rows name none and are not counted: the phrases, the records of earlier backups and the archive state of a file. The queries `selectActive` give the numbers, so no `.sq` file changes.
- `DROP TABLE` in the test stands for each lost table. The code has no rule for one table.
- The check catches every exception of the driver, because Android and the JVM report a damaged file with different classes.
- The migration changes only the copy.

## Not proven
The tests run on the desktop JVM. `pragma_table_info`, `integrity_check` and an absolute path in the Android driver get their evidence in the two page cards of the plan.

## Drafting evidence
Runs of 2026-12-24 on the prototype of 059d8eae: the Kotlin 2.4.10 compiler and TestNG on the compiled classes of :core, without Gradle. The `dod_command` was not run.
- RED, the stub of A6: 3 of 3 tests failed on their assertions.
- GREEN, the prototype: 3 of 3 passed.
- Mutants: 13 of 13 failed their named test.

## Size estimate
A prototype on the prototype of T5-BACKUP-SNAPSHOT changes 103 lines by `git diff --numstat`, all added: `DatabaseCheck.kt` 48, `DatabaseCheckTest.kt` 55.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the class passes.
