---
id: T5-BACKUP-SNAPSHOT-CHECK
title: takeSnapshot refuses a copy that is not complete or that holds other numbers than the live database
status: todo
depends_on: [T5-BACKUP-DATABASE-CHECK]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/DataSnapshot.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DataSnapshotTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/SnapshotCheckTest.kt
  - specs/tasks/T5-BACKUP-SNAPSHOT-CHECK.md
plan_ref: plans/backup-restore.md
requirements:
  - R1. WHEN takeSnapshot copies the database, it shall read the numbers of the live database inside the transaction of the copy.
  - R2. IF checkDatabase does not return Complete with exactly these numbers for the copy, THEN takeSnapshot shall return DamagedDatabase.
forbid:
  - A change to a frozen path
  - A second connection to the live database
non_goals:
  - "What makes a copy complete: T5-BACKUP-DATABASE-CHECK"
  - "Data that the live database lost before the backup. See the section below."
  - "The driver of the live database: T2-CAP2-DB-KEEP-DAMAGED-FILE"
acceptance:
  - "A1 [R1][R2] SnapshotCheckTest - a driver that deletes the properties, the tenancies, the inspections or the templates of the copy gives DamagedDatabase each time. Without that change the snapshot is Ready (dod)."
  - "A2 [R2] SnapshotCheckTest - the live database has a property without media. A driver that puts a new database in the place of the copy gives DamagedDatabase, also if the new one has a template (dod)."
  - "A3 [R2] SnapshotCheckTest - a live database without a template and without a property gives Ready. A live database that lacks a table gives DamagedDatabase (dod)."
  - "A4 [R1] takeSnapshot reads the numbers in the same transactionWithResult block as the asset paths, before the copy (reviewer-verified against the diff)."
  - "A5 RED first - the test commit holds a takeSnapshot with the new parameter open that does not call checkDatabase. The DoD exits 1, and the three tests of SnapshotCheckTest fail on their assertions. Attempt evidence holds the exit code and the failed tests."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.SnapshotCheckTest" --tests "nz.myinspection.core.application.DataSnapshotTest"
dod_exit: 0
dod_assert: SnapshotCheckTest passes on SQLite files - a copy that holds fewer properties, tenancies, inspections or templates than the live database is refused, and a legitimate database without templates is accepted. DataSnapshotTest passes. With the stub of A5 it exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the snapshot is not checked (A1); the numbers are not compared (A1); the properties, the tenancies, the inspections or the templates are not counted (A1, four mutants)
doc_sync: None after merge.
---

# T5-BACKUP-SNAPSHOT-CHECK

## Deliverable
`takeSnapshot` runs `checkDatabase` on its copy and compares the numbers with the live database.
New: `SnapshotCheckTest`. Changed: `AppDataFiles` gets `open`, and `DataSnapshot` gets `DamagedDatabase`.

## Why
A database that a driver puts in the place of the copy has a complete schema. If the live database has no photo, the asset paths are equal too.
Without the comparison, a property without media could be missing in a verified backup.

## What is compared
The numbers of the rows that are not deleted in `property`, `tenancy`, `inspection` and `template_version`. T5-BACKUP-DATABASE-CHECK says which rows hang from these four and which do not.
Photo and audio rows are compared more exactly: `checkDatabase` compares each path.
Soft-deleted rows are not counted. Equal numbers do not prove equal rows: a copy with another property in the place of one without media passes. No known fault of a driver does that.
Lost rows inside one inspection are not found by a number. `integrity_check` finds a damaged page, and no known fault loses such rows alone.

## Why both reads see the same state
- The live numbers, the asset paths and the bytes of the file are read inside one transaction that changes nothing.
- The app has one connection. Another connection cannot commit while this transaction holds its read lock. `DataSnapshotTest` tries such a write during the copy.
- The journal is a rollback journal (T5-BACKUP-SNAPSHOT refuses another mode), so the file holds every commit.
- `checkDatabase` reads the copy of these bytes. The live database has the version of the app, so the copy is not migrated before its rows are counted.

## Data that was lost before the backup
This card compares the copy with the live database of the moment. If the live database was replaced earlier, both have the same numbers, and the backup passes.
Since T2-CAP2-DB-KEEP-DAMAGED-FILE the app does not replace a damaged live database. T5-BACKUP-DOCUMENT-STORE writes only into a document that gives no byte, so the new backup goes beside an older one. That card names the two limits of its check.

## Not proven
The tests run on the desktop JVM. The evidence of the Android driver comes with the two page cards of the plan.

## Drafting evidence
Runs of 2026-12-24 on the prototype of 059d8eae: the Kotlin 2.4.10 compiler and TestNG on the compiled classes of :core, without Gradle. The `dod_command` was not run.
- RED, the stub of A5: 3 of 3 tests of SnapshotCheckTest failed on their assertions.
- GREEN, the prototype: 5 of 5 tests of the two classes passed.
- Mutants: 6 of 6 failed their named test.

## Size estimate
A prototype on the prototype of T5-BACKUP-DATABASE-CHECK changes 60 lines by `git diff --numstat`, added/deleted: `DataSnapshot.kt` 11/6, `DataSnapshotTest.kt` 1/1, `SnapshotCheckTest.kt` 41/0.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two classes passes.

## Attempt evidence
Runs of 2026-12-24 by the orch lane (session 03bae268, goal g-20261224013149-5dc494), on base 63f3fa68, Windows with JDK 17.

| Step | Result |
| --- | --- |
| RED on 013dd1fd: `takeSnapshot` with `open` that does not call `checkDatabase` | DoD exit 1 in 122 s: 5 tests, 3 failed on their assertions |
| GREEN on 1260e050: the two classes of the DoD, `FullBackupTest` and `DatabaseCheckTest` in one run | exit 0: 12 tests, 0 failed. The attempt runs the exact DoD |

The failed tests of the RED. Each expected `DamagedDatabase` and found `Ready`:
- Fewer test, at `property`: `a copy with fewer properties, tenancies, inspections or templates than the live database is refused`.
- New database test, at `templates: 0`: `a new database in the place of the copy is refused, also if it has a template`.
- Live test, at `notice_delivery_correction`: `a live database without a template and a property gives a snapshot, and one that lacks a table does not`.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | Fewer test: Ready without a change, then each of the four tables | pass |
| A2 | New database test: a new database with 0 and with 1 template | pass |
| A3 | Live test: Ready without templates and properties, then three lost tables | pass |
| A4 | `copyDatabase`: one `transactionWithResult` block reads the paths and the numbers, then copies the file | for the reviewer |
| A5 | The RED row above | exit 1 |

Mutants and guard sweep on 1260e050, each on its own copy, in one run. The control passed 5 of 5. "Not counted" leaves the number out of the comparison in `DataSnapshot.kt`.

| Mutant | Killed by |
| --- | --- |
| M1 the snapshot is not checked | all three tests |
| M2 the numbers are not compared | fewer test and new database test |
| M3 the properties are not counted | fewer test, and new database test with 1 template |
| M4 the tenancies are not counted | fewer test |
| M5 the inspections are not counted | fewer test |
| M6 the templates are not counted | fewer test |
| G1 a failed read of the live database leaves the function as an exception | live test: no such table `tenancy` |

- The prototype threw an SQLite exception if the live database lacked a counted table. `copyDatabase` now returns null, and the result is `DamagedDatabase` (A3).
- `checkDatabase` also returns `Incomplete` if it cannot create its comparison database, for example on a full disk. R2 makes that `DamagedDatabase`.
- Size by `git diff --numstat`, added/deleted: `DataSnapshot.kt` 14/8, `DataSnapshotTest.kt` 1/1, `SnapshotCheckTest.kt` 43/0. That is 67 lines of the budget of 120.
