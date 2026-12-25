---
id: T5-RESTORE-SWAP-FORWARD
title: A start that finds a confirmed restore replaces the live data once, or puts every old file back
status: todo
depends_on: [T5-RESTORE-SWAP-BACK, T5-RESTORE-UNPACK]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/RestoreSwap.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/RestorePackage.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RestoreBackTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RestoreSwapTest.kt
  - specs/tasks/T5-RESTORE-SWAP-FORWARD.md
plan_ref: plans/backup-restore.md
requirements:
  - R1. WHEN a start finds the folder `ready` with data that can be used, RestoreSwap shall rename it to `run`. Then it shall move into `run/old` the old side files in the order of `databaseFiles`, the old database and the old media folder, in this order. Then it shall move into the live place the new database, and after it the new media folder.
  - R2. WHEN the check accepts the data in the live place, RestoreSwap shall rename `run` to `RESTORED` and sync the journal folder, and only then delete the old data.
  - R3. IF an operation after the sync of the rename to `run`, up to the answer of the check, fails, or the check does not accept the data, THEN the same start shall try to put the old data back and end with NOT_RESTORED. IF a look for the journal folder or an entry in it, a sync of the journal folder, or `SwapDisk.move` of `ready` or `run` fails, its look at the target included, THEN run shall return PENDING, and the next start shall go on from the name that it finds.
  - R4. IF less than `max(512 MiB, 10 %)` is free, THEN RestoreSwap shall rename `ready` to `LOW_STORAGE` and move no live file.
  - R5. IF the names in `ready` are not exactly those of the database and the media folder, or `ready` is a link or holds one, or a look at it or at the free space fails, THEN RestoreSwap shall rename `ready` to `NOT_RESTORED`, move no live file, and delete nothing behind a link.
  - R6. RestoreSwap shall try the way forward at most once for each confirmed restore.
  - R7. WHEN the process ended between a rename of R1 and its syncs, the next start shall sync the folder that got the file before the folder that it left.
forbid:
  - A change under android/core/src/main/sqldelight/, data/templates/ or to another frozen path
  - A call of RestoreSwap from android/app before T5-RESTORE-SWAP
  - A deletion of the old data before RESTORED is on the disk
  - A second rule for the free space beside the one of unpackFullBackup
non_goals:
  - "The function that makes `ready`: T5-RESTORE-SWAP-REQUEST"
  - "The real check on SQLite files: T5-RESTORE-SWAP-CHECK"
  - "A second hash of each photo. T5-RESTORE-UNPACK checked and synced each file before the user confirmed"
acceptance:
  - "A1 [R1][R2][R3][R7] RestoreSwapTest - the start ends or fails at each operation in turn, with a check that accepts the data, with one that does not, and with too little space. If one operation after the sync of the rename to `run`, up to the answer of the check, fails and each later one works, the same start returns COMPLETED. If another operation fails, it returns PENDING, except a failed deletion after the end. So the sync of the rename to `run`, the look for `run` after the check and the look at the name `RESTORED` give PENDING. The looks of R4 and R5 are not among these operations. A start that returns COMPLETED leaves no `ready` and no `run`, and wholly new or wholly old data. In each case the next start ends with wholly new or wholly old data. As long as no folder RESTORED exists, every old file exists. Without a fault, accepted data is used. After a process that ended directly after a rename in the live folders, endsWith checks the order of R7 (dod)."
  - "A2 [R4][R5] RestoreSwapTest - one byte less than 512 MiB gives LOW_STORAGE. A free space that cannot be read, a third entry, a missing media folder, an entry `old` in the place of the media folder or of the database, and a link at two depths each give NOT_RESTORED. The only rename is that of `ready`. A link in the place of `ready` itself gives NOT_RESTORED, the files behind it stay, and filesStay is true. Exactly 512 MiB is enough in A1 (dod)."
  - "A3 [R3][R6] RestoreSwapTest - a check that throws gives the old data back, and the next start does not run it again (dod)."
  - "A4 [R1] RestoreSwapTest - a phone without a database and without photos gets the data of the backup (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit has the final signatures, and its start ignores `ready`. The four tests of RestoreSwapTest fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.SwapDiskTest" --tests "nz.myinspection.core.application.Restore*Test"
dod_exit: 0
dod_assert: RestoreSwapTest passes on real files - wherever the process ends and whichever operation fails, the live data is wholly old or wholly new after the next start. The tests of the unpacked archive and of the way back pass. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - no look at the free space (A2); 512 MiB are too little (A1); no look at the names (A2); no look for a link (A2); a failed look lets the data pass (A2); refused data gets the name "run" (A2); no sync of the new folder "old" (A1); a failure of the swap leaves the app closed (A3); the answer of the check is not used (A1); a phone with old data is refused (A1); no way back after a refusal (A1); a start that finds "run" goes on (A1); the old media stay in the live place (A1); the old side files stay in the live place (A1); the new media go in before the new database (A1); the old media go aside before the old database (A1); the syncs after a restart have one fixed order (A1); a failed move leaves the app closed (A1); the end empties what is behind a link (A2); a failed rename of the confirmed data opens the app (A1); a failed rename of refused data opens the app (A1); a failed sync of the rename to `run` does not stop the start (A1); a failed look for `run` after the check starts the way back (A1); a failed look at the name `RESTORED` starts the way back (A1); a failed look in the way forward leaves the app closed (A1); a missing database is not seen (A2); no look whether the confirmed folder is a link (A2); a link that stays is not told (A2)
doc_sync: None after merge.
---

# T5-RESTORE-SWAP-FORWARD

## Deliverable
The way forward of the swap: old data aside, new data in, check, end, then the deletion of the old data.

## Why
ADR-0006, section 4, sets the order: old data aside, new data in its place, reopen and sample the assets, mark the end, then clean up.
The plan rules that a restore swaps at the next start, when no connection is open.

## Decisions
- There is one moment at which the new data counts: the rename of `run` to `RESTORED`. Before it each start goes back. After it no code reads the old data again.
- The app opens the database only after the sync of that rename. So a power cut cannot undo what the user writes later.
- A confirmed restore is used at the next start or never. After LOW_STORAGE the unpacked copy is deleted. If it stayed, a start some days later would replace newer work.
- R4 and R5 come before the rename to `run`, because the way back counts on what `run` holds. With an entry `old` in the confirmed data and no media folder or no database, it would take the live photos or the live database for the new ones and delete them. A link to `run/old/media` would show the old photos to the check, and the end would delete them. `unpackFullBackup` makes neither.
- `clear()` of the merged code lists the end folder through a link. So a link in the place of `ready` to the live databases would delete them. `unpackFullBackup` makes no such link. `clear()` now leaves a link alone, and `filesStay` is true then.
- The order of the renames in R1 is fixed. `syncLastRename()` of T5-RESTORE-SWAP-BACK (merged) reads from it which folder got the last file, and `goBack()` already calls it. With another order a power cut could take both names of an old file or of a new one.
- This card adds no sync of its own beside those of `SwapDisk` and the one after the new folder `old`. The first prototype had a function `syncAll()` with one fixed order. That was the defect that the review of T5-RESTORE-SWAP-BACK found.
- `everyFault` ends the text of a case with the name of the operation. So `endsWith` of RestoreBackTest checks the order after each `rename <name>` without a new helper.
- A start that returned COMPLETED with `ready` still there would be a loss: the user goes on with the old data, and the next start replaces it. So a failed rename of `ready` keeps the app closed.
- After the check, a failed look for `run` or at the name `RESTORED` gives PENDING, not the way back in the same start (R3). Both keep every old file. PENDING moves nothing while the journal folder cannot be read. No database opens, so no later work can be lost. `Try again` or the next start then reads the name `run` and puts the old data back. The way back in the same start would move the new and the old data on a disk that has just failed.
- A failed rename to `run` or to `RESTORED`, or its sync, leaves open which name a power cut keeps. So no live file moves before the first one is on the disk, and nothing is deleted before the second one is.
- The internal constructor gets two functions more: `usableBytes: () -> Long` and `check: (File) -> Boolean`. The check gets the folder `run` for its temporary files. It opens the new database in the live place and closes it, and it can leave side files there.
- The merged `unpackFullBackup` has the rule for the free space in its inner function `room()`. The rule moves out of it into `roomFor(usableBytes)`, so both places have one rule. Below 5 GiB of free space it asks for 512 MiB, and above that it is always met.

## Not proven
- A folder in `ready` that the system cannot list for a moment. `Files.walk` throws then by its contract, and a failed look refuses the data. No test makes such a folder.
- The time that a start takes with thousands of photos. The renames do not depend on the number of photos. The look for links, the check and the deletion of the old data do.
- A second failure on the way back in the same start, other than a failure of all later operations. T5-RESTORE-SWAP-BACK shows the way back from its own start.
- A power cut itself. Android formats the internal storage as f2fs or as ext4 with a journal. Both write a rename whole. Android 8.0 formats an adopted SD card or USB drive as ext4 without a journal, and the app can be on such a volume. That disk can write one of the two folders of a rename alone:
  - The folder that got the file first: the file has two names. Then each start can return PENDING with the old data whole. A phone without an old database or old photos can go on with old and new data together.
  - The folder that the file left first: both names are lost, and no order of syncs prevents it.
  - No card repairs this. It is a known limit: `plans/backup-restore.md`, Risks.
- A file that the disk changes between the unpack and the restart. ADR-0006 asks for a sample at this point.

## Order
After T5-RESTORE-SWAP-BACK and before T5-RESTORE-SWAP-REQUEST. The plan holds the whole order. Only T5-RESTORE-SWAP makes the app call the swap.

## Drafting evidence
Runs of 2026-12-25 with the Kotlin 2.4.10 compiler and TestNG on Windows, with SwapDiskTest, RestoreBackTest and RestoreSwapTest.
- RED: with the stub, 4 tests failed on an assertion and 5 passed.
- GREEN: with the prototype, 9 tests passed and 0 failed.
- Mutants: 28 of 28 failed a named test.
- Gradle: the `dod_command` on c947137c with this prototype ended with exit code 0 and 11 passed tests. RED was not run with Gradle.
- The files that this card builds on are the same on 769a4227.
- Model: a program outside this card ended the process, cut the power or let an operation fail at each file operation of a restore, any number of times in a row. It holds the order of this card, T5-RESTORE-SWAP-REQUEST and T5-RESTORE-SWAP-CHECK.
  - A disk with a journal, which writes a rename whole: 195,453 runs. No old file was lost, no start mixed old and new data, and no start without a fault gave PENDING.
  - A disk that writes a folder alone, but only at its sync: 1,006,215 runs. No old file was lost. Some states mixed the data or gave PENDING at each start.
  - A disk that can write each folder alone at any time, one phone with a database and photos: 29,700 runs. Old files were lost, for example after the rename of the old database and a write of `databases` alone.

## Size estimate
A prototype changes 112 lines by `git diff --numstat`, added/deleted: `RestorePackage.kt` 3/1, `RestoreSwap.kt` 37/9, `RestoreBackTest.kt` 1/1, `RestoreSwapTest.kt` 60/0.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test class passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `RestoreSwapTest`: `the data is wholly new or wholly old, wherever the process ends or an operation fails` | Pass. M1, M2, M6 to M16, M18 to M24, M28, G1, G2 and G5 to G8 fail it. |
| A2 | `RestoreSwapTest`: `data that cannot be used stays out of the live place` | Pass. M1 to M6, M17, M25 to M27, G3, G4 (on Linux) and G8 fail it. |
| A3 | `RestoreSwapTest`: `a check that throws puts the old data back, and it does not run again` | Pass. M2, M7, M8, M11, M12, M14 and G5 to G7 fail it. |
| A4 | `RestoreSwapTest`: `a phone without data gets the data of the backup` | Pass. M2, M7, G2, G6 and G7 fail it. |
| A5 | The `dod_command` on the test commit c6bc27219, which has the final signatures and a start that ignores `ready` | Exit 1, 11 tests, 4 failed: the four tests of `RestoreSwapTest`, each on an assertion. |

The messages of the RED run (`java.lang.AssertionError`), shortened:
- A1: `without a fault did not expect to find [RESTORED] but found [null]`
- A2: `LOW_STORAGE expected [[LOW_STORAGE, false, {...old data...`
- A3: `it throws expected [[NOT_RESTORED, false, {...old data...`
- A4: `no old data expected [[RESTORED, false, {...new data...`

The `dod_command` on the implementation 9693f029e ended with exit code 0 and 11 passed tests.

Mutants of 9693f029e, each with its own copy of the main file and of the three test classes. The unchanged copy passed its 9 tests in each run. M1 to M28 are the 28 mutants of the `hygiene` line, and each fails a named test. M1 to M16 and M18 have its order; M28 is the fixed order of the syncs, M17 the end behind a link, and M19 to M27 the nine after that one.
M19, M21, M22 and M23 gave no result in the first run and ran again with short names.
Guards that the `hygiene` line does not name:
- G1 refused data is replaced too; G2 the way back also runs after accepted data; G5 no look for `ready`; G6 the sync after the new folder `old` is of `old` and not of `run`; G7 the check gets `run/old`; G8 LOW_STORAGE keeps the unpacked data.
- G3 a junction does not count as a link, killed on Windows. G4 a symbolic link does not count as a link: Windows and the CI cannot see it, because the tests make a junction there.
  On Linux 6.6 with ext4 and OpenJDK 17 the 9 tests passed with symbolic links, and G4 failed A2: the check saw the old photos through the link.
- `roomFor` moved out of `unpackFullBackup`: without the 10 %, without the 512 MiB, or not used there, a test of `RestorePackageTest` fails.

Size by `git diff --numstat`, the card file not counted: 110 lines, main files 48 and test files 62.
