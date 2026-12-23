---
id: T2-CAP2-DB-KEEP-DAMAGED-FILE
title: A corruption report on the app database deletes no file, because the callback of appDatabaseDriver replaces the inherited handler with one that does nothing
status: todo
depends_on: [T2-CAP2-DB-JOURNAL-MODE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppDatabaseDriver.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppDatabaseDriverTest.kt
  - docs/DATABASE-DESIGN.md
  - specs/tasks/T2-CAP2-DB-KEEP-DAMAGED-FILE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n -i 'onCorruption\\|deleteDatabase\\|allowDataLoss\\|attach database' abf7d81b -- android (2026-12-24): only the debug template probe deletes a database, its own probe file. No code attaches a database or handles a corruption report."
requirements:
  - R1. WHEN a corruption report arrives, the callback of appDatabaseDriver shall return without a call on the database and without a change to a file.
  - R2. IF the app database cannot be opened, THEN the driver of appDatabaseDriver shall throw to the caller of the first transaction and shall not replace the file.
  - R3. docs/DATABASE-DESIGN.md shall state (a) that a corruption report deletes no file and (b) that an open that keeps failing, or a failed query, throws to its caller.
forbid:
  - A change to a frozen path, to the schema or to the journal settings
  - Any use of the physical phone, or an adb call
non_goals:
  - "An error state or a message when the database cannot be opened. Without it the app crashes at such a start (section Start with a damaged file)."
  - "Repair, copy or export of a damaged file"
  - "A stop of writes after a corruption report: the connection stays open, and undamaged pages stay usable"
  - "Proof on a device that Android calls the handler (section What the test does not show)"
acceptance:
  - "A1 [R1] AppDatabaseDriverTest - one JournalModeCallback gets two reports, first from an open database, then from a closed one. Each report leaves every byte of a file on disk, calls nothing on the database and throws nothing (dod)."
  - "A2 [R1][R2] PhotoOrphanCleanupWiringTest passes unchanged: appDatabaseDriver passes JournalModeCallback and no other option to AndroidSqliteDriver (dod)."
  - "A3 [R2] The diff adds no catch and no option that lets androidx delete the file: allowDataLossOnRecovery keeps its default false, and FrameworkSQLiteOpenHelper 2.6.2 then rethrows the second failure (reviewer-verified against the diff)."
  - "A4 [R3] docs/DATABASE-DESIGN.md states (a) and (b) (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test without the override. It compiles, and A1 fails on its assertion that no call was made."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoOrphanCleanupWiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.composition.AppDatabaseDriverTest" --continue
dod_exit: 0
dod_assert: AppDatabaseDriverTest passes - a corruption report changes no byte and calls nothing, and the journal settings stay. PhotoOrphanCleanupWiringTest passes with the callback in appDatabaseDriver.
review_gate: codex {verdict:pass}
budget: 50
hygiene: R4 mutants, each must fail a named test - no override (A1); the override calls super, always, only when open, or only when closed (A1); it deletes, moves or empties the file (A1); it deletes the attached databases only (A1); it closes the connection (A1); it throws (A1); the second report on one callback calls super (A1); the factory passes no callback (A2)
doc_sync: None after merge. The pull request closes issue 773.
---

# T2-CAP2-DB-KEEP-DAMAGED-FILE

## Deliverable
The app keeps a damaged `myinspection.db` (issue #773).
Changed: one override in `JournalModeCallback`, one test, and one line of `docs/DATABASE-DESIGN.md`.

## Why
`JournalModeCallback` inherits the corruption handler of androidx.sqlite.
That handler attempts to delete the main file with its side files, and each attached database that it can list.
After the deletion a later open can create a database without records, and nothing tells the user.

## Proof of the drafter
A JVM program ran androidx.sqlite 2.6.2 and SQLDelight 2.3.2 on real files of schema v8 with 400 properties. The Android classes were stubs, written after the API 37 source.
It ran one `UPDATE` twice, then opened a new driver in the same JVM, and compared every byte of the file.

| Damage | Inherited handler | Prototype |
| --- | --- | --- |
| File header, or schema page | The file is deleted and created again. Both calls succeed. The count is 0. | Both calls throw `SQLiteDatabaseCorruptException`, each after four opens in about 0.5 s. The file is byte-equal. |
| Root page of the property table | The first call deletes the file, and both calls fail. The new driver finds 0 properties. | Both calls throw `SQLiteDatabaseCorruptException`. The file is byte-equal. |

The stubs decide when Android reports corruption. The program did not run the start of the app.

## Start with a damaged file
Read from the code, not run on a device:
- `templates(assets)` runs the first transaction of a new composition, after it has read the assets. An open that keeps failing leaves `AppRoot` as an exception, so the app crashes at that start.
- `PhotoOrphanCleanupWorker` catches `SQLiteDatabaseCorruptException` and does not count it as retryable. It attempts to log `EXECUTION_FAILED` and returns a failure. The periodic job has an interval of 24 hours and requires that storage is not low.
- With damage outside the pages that the start reads, the start can succeed. If `properties.all()` then throws, `readProperties` returns `Failed`. If `properties.create()` throws, `PropertyForm.saveTo` returns false.

## What the test does not show
- The inherited handler stops on the JVM at `Log.e`, which the unit-test `android.jar` does not implement. So A1 fails there on the recorded call, not on a deleted file.
- The handler reads no file content, so A1 uses 64 bytes on disk. A schema v8 file made through JDBC would add a test dependency to `:app`.
- That Android calls the handler comes from its source. An emulator run with a damaged copy could show it.

## Size estimate
The prototype changes 37 lines: `AppDatabaseDriver.kt` 5, `AppDatabaseDriverTest.kt` 31, `docs/DATABASE-DESIGN.md` 1. The owner limit is 120.
The test class also clears its call list before each test, because TestNG runs both tests on one instance.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two classes passes.

## Attempt evidence
Run of 2026-12-23 by the orch lane (goal g-20261223123813-43fe63), on base 7cb9e61f. RED and GREEN are one run each of the `dod_command`.

| Step | Result |
| --- | --- |
| RED (A5) at 4746927d: the new test without the override | DoD exit 1. The code compiles. AppDatabaseDriverTest: 2 tests, 1 failed, on the assertion that no call was made: `isOpen=true expected [[]] but found [[toString]]`. PhotoOrphanCleanupWiringTest: 2 tests, 0 failed |
| GREEN at 414070e0 | DoD exit 0, 4 tests, 0 failed, 0 skipped |

| Item | Proof | Result |
| --- | --- | --- |
| A1 | AppDatabaseDriverTest `a corruption report changes no byte of the database file and calls nothing on the database, open or closed` | pass |
| A2 | PhotoOrphanCleanupWiringTest, file not changed, `worker uses internal runtime storage and the process database, and scheduler keeps one constrained daily job` | pass |
| A3 | The diff of `AppDatabaseDriver.kt`: one override that returns Unit, no catch, no `allowDataLossOnRecovery`, and the constructor call is unchanged | ready for the reviewer |
| A4 | `docs/DATABASE-DESIGN.md`, section 2, the bullet `Damage`. TableIdentityContractTest, which reads this file, also passes: 4 tests | ready for the reviewer |
| A5 | The row RED | exit 1 |
| Size | 33 added and 4 deleted lines outside this card file, of 50 | pass |

Mutants on 414070e0. M1 to M11 ran in one Gradle run, each on its own copy of the source and of the test, and the unchanged copy passed in that run. M12 ran alone. Each mutant failed at an assertion.

| Mutant | Failing item |
| --- | --- |
| M1 no override | A1, call `toString` |
| M2 the override calls super | A1, call `toString` |
| M3 calls super only when open | A1, calls `isOpen`, `toString` |
| M4 calls super only when closed | A1, call `isOpen` |
| M5 deletes the file | A1, the file is gone |
| M6 moves the file | A1, the file is gone |
| M7 empties the file | A1, 0 bytes in place of 64 |
| M8 deletes the attached databases only | A1, call `getAttachedDbs` |
| M9 closes the connection | A1, call `close` |
| M10 throws | A1, `IllegalStateException` |
| M11 the second report on one callback calls super | A1, at `isOpen=false`, call `toString` |
| M12 the factory passes no callback | A2, `the app driver must pass the callback that sets the journal mode` |

Guard sweep: the change adds no comparison, filter or early return.
Not run: the app with a damaged file, on an emulator or a phone.
