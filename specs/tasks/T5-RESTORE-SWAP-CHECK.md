---
id: T5-RESTORE-SWAP-CHECK
title: The swap checks the restored database and its photos in the live place, and a refused backup leaves no trace there
status: todo
depends_on: [T5-RESTORE-SWAP-REQUEST, T5-BACKUP-ARCHIVED-PHOTOS]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/RestoreSwap.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/DatabaseCheck.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RestoreCheckTest.kt
  - specs/tasks/T5-RESTORE-SWAP-CHECK.md
plan_ref: plans/backup-restore.md
requirements:
  - R1. checkRestored shall run checkDatabase on the database of a backup with the paths of all files in its media folder.
  - R2. RestoreSwap shall end with RESTORED only if checkRestored returns Complete for the database and the media folder in the live place.
  - R3. WHEN the backup holds an older schema, the swap shall migrate its database before it ends with RESTORED.
  - R4. checkDatabase shall create its temporary database in the given folder. The swap shall give the folder `run`.
  - R5. IF checkRestored returns another result, THEN the old database, its side files and the old photos shall be back byte for byte.
  - R6. IF the media folder is absent or a folder in it cannot be listed, THEN checkRestored shall return NotChecked.
forbid:
  - A change under android/core/src/main/sqldelight/, data/templates/ or to another frozen path
  - A call of RestoreSwap from android/app before T5-RESTORE-SWAP
  - A change to the rules of checkDatabase
  - A temporary file beside the live database
non_goals:
  - "The Android driver: T5-RESTORE-SWAP"
  - "A sample of the photo bytes. The paths are compared, and the bytes were checked at the unpack"
  - "The numbers on the Restore page. checkRestored gives them"
acceptance:
  - "A1 [R1][R2][R3] RestoreCheckTest - an unpacked backup with schema 7 and two photos replaces a database with one photo. The swap is the first that migrates it. After the start its file has the schema version of the app, checkRestored gives its numbers, and the media folder holds only the new files. The swap synced the two live folders and the journal folder with the given function (dod)."
  - "A2 [R1][R2][R5] RestoreCheckTest - a missing photo, one file more, a damaged page, an empty database file and a database of a newer app each end with NOT_RESTORED and every old byte, side files included. A media folder that cannot be listed gives NotChecked and the same end. An absent one gives NotChecked too, and so does one with a folder that cannot be listed (dod)."
  - "A3 [R4][R5] RestoreCheckTest - an Error ends the start in the check, after the migration. The temporary database was in `run`. The next start does not check again, deletes a temporary file that was left there, and the live folders hold exactly the old bytes (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit has the final signatures, and checkRestored returns NotChecked. The tests of A1 and A3 fail on an assertion. The test of A2 passes there, because the stub refuses every backup, and the mutants prove it."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.DatabaseCheckTest" --tests "nz.myinspection.core.application.SwapDiskTest" --tests "nz.myinspection.core.application.Restore*Test"
dod_exit: 0
dod_assert: RestoreCheckTest passes on SQLite files - a good backup is migrated and used, and a refused one leaves every old byte. DatabaseCheckTest still passes. With the stub of A4 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the temporary database lies beside the live one (A3); the files beside the database are not read (A2); photos that cannot be listed count as absent (A2); a folder in the media folder that cannot be listed counts as absent (A2); the public constructor does not pass on the sync (A1); an absent folder of photos counts as empty (A2); a database that was not checked is taken (A2); a refused database is taken (A2); the database of a newer app is taken (A2); the swap does not give its folder (A3)
doc_sync: None after merge.
---

# T5-RESTORE-SWAP-CHECK

## Deliverable
The real check in the swap, and a public constructor that the app can call.

## Why
The plan rules that the check of T5-BACKUP-DATABASE-CHECK runs twice in a restore: before the user confirms, and in the swap after the renames.
`checkDatabase` makes a temporary database beside the file that it checks. In the swap that is the folder of the live databases, where a process that ends would leave it for good.

## Decisions
- The interface: `checkRestored(database, media, open, work = database.parentFile): DatabaseCheck`, a last parameter `work` with the same default for `checkDatabase`, and a public constructor `RestoreSwap(database, media, journal, leftovers, usableBytes, syncDirectory, open)`.
- `checkDatabase` deletes the journal beside the file that it checks. So the KDoc of `checkRestored` says: never call it for a database that the app has open.
- The temporary database now lies in `run`. So it is deleted with the waste, also after a process that ended.
- `checkRestored` has no `absent` parameter. The rows of the backup say which photos are archived, and only those can be absent (T5-BACKUP-ARCHIVED-PHOTOS).
- Windows refuses to rename a file that is open. So on Windows the way back after a refused check also shows that the check closed the database. A Linux run does not show it.

## Not proven
- That the Android driver leaves no connection open after the check. A phone renames an open file without an error.
- The time of `integrity_check` with a large database on a phone.

## Order
T5-RESTORE-SWAP-DISK, T5-RESTORE-SWAP-BACK, T5-RESTORE-SWAP-FORWARD, T5-RESTORE-SWAP-REQUEST, T5-RESTORE-SWAP-CHECK, T5-RESTORE-SWAP. Only the last one makes the app call the swap.

## Drafting evidence
Runs of 2026-12-25 with the prototypes of the cards before it, with the Kotlin 2.4.10 compiler and TestNG on Windows, with RestoreCheckTest and DatabaseCheckTest.
- RED: with the stub, 2 tests failed on an assertion and 7 passed.
- GREEN: with the prototype, 9 tests passed and 0 failed.
- Mutants: 10 of 10 failed a named test.
- Gradle: the `dod_command` on c947137c with the prototypes ended with exit code 0 and 24 passed tests. RED was not run with Gradle.
- The files that this card builds on are the same on 2080d01d.

## Size estimate
A prototype changes 85 lines by `git diff --numstat`, added/deleted: `DatabaseCheck.kt` 12/2, `RestoreSwap.kt` 5/0, `RestoreCheckTest.kt` 66/0.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test class passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `RestoreCheckTest`: `the database and the photos of a backup replace the old ones, and an older schema is migrated` | Pass. M5, G1, G2 and G4 fail it. |
| A2 | `RestoreCheckTest`: `data that does not pass the check in the live place gives every old byte back` | Pass. M2, M3, M4, M6, M7, M8, M9 and G3 fail it. |
| A3 | `RestoreCheckTest`: `a process that ends in the check leaves the old data, and nothing beside the live database` | Pass. M1, M2, M10 and G5 fail it. |
| A4 | The `dod_command` on the test commit f1c701583, which has the final signatures and a `checkRestored` that returns NotChecked | Exit 1, 24 tests, 2 failed: the tests of A1 and A3, each on an assertion. The test of A2 passed, because the stub refuses every backup. |

The messages of the RED run (`java.lang.AssertionError`):
- A1: `expected [(COMPLETED, RESTORED)] but found [(COMPLETED, NOT_RESTORED)]`
- A3: `actual value is not null expected [null] but found [COMPLETED]`

The `dod_command` on the implementation 529feed5a ended with exit code 0 and 24 passed tests, on Windows.

Mutants of 529feed5a, each with its own copy of both main files, of `DatabaseCheckTest` and of `RestoreCheckTest`. The unchanged copy passed its 9 tests. M1 to M10 are the mutants of the `hygiene` line in its order, and each fails the test that the line names.
Guards that the `hygiene` line does not name, each caught by a test:
- G1 folders count as files; G2 the paths keep the separator of Windows, which no input shows on Linux; G3 a folder that cannot be read gives Incomplete.
- G4 the public constructor does not pass on the free space; G5 it does not pass on the leftovers.
- G6 the default folder of `checkDatabase` is another one, which `DatabaseCheckTest` catches.

Size by `git diff --numstat`, the card file not counted: 87 lines, main files 20 and test file 67.
