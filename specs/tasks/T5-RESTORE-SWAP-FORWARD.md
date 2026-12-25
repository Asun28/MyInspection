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
  - R1. WHEN a start finds the folder `ready` with data that can be used, RestoreSwap shall rename it to `run`. Then it shall move into `run/old` the old side files, the old database and the old media folder, in this order. Then it shall move into the live place the new database, and after it the new media folder.
  - R2. WHEN the check accepts the data in the live place, RestoreSwap shall rename `run` to `RESTORED` and sync the journal folder, and only then delete the old data.
  - R3. IF a step between the rename to `run` and the rename to `RESTORED` fails, or the check does not accept the data, THEN the same start shall try to put the old data back and end with NOT_RESTORED. IF a rename of `ready`, the rename to `RESTORED`, or the sync of one of them fails, THEN run shall return PENDING, and the next start shall go on from the name that it finds.
  - R4. IF less than `max(512 MiB, 10 %)` is free, THEN RestoreSwap shall rename `ready` to `LOW_STORAGE` and move no live file.
  - R5. IF the names in `ready` are not exactly those of the database and the media folder, or `ready` is a link or holds one, or a look at it or at the free space fails, THEN RestoreSwap shall rename `ready` to `NOT_RESTORED`, move no live file, and delete nothing behind a link.
  - R6. RestoreSwap shall try the way forward once for each confirmed restore.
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
  - "A1 [R1][R2][R3][R7] RestoreSwapTest - the start ends or fails at each operation in turn, with a check that accepts the data, with one that does not, and with too little space. If a step after the rename to `run` and before the rename to `RESTORED` fails, the same start returns COMPLETED. The looks of R4 and R5 are not among these operations. A start that returns COMPLETED leaves no `ready` and no `run`, and wholly new or wholly old data. In each case the next start ends with wholly new or wholly old data. As long as no folder RESTORED exists, every old file exists. Without a fault, accepted data is used. After a process that ended directly after a rename in the live folders, endsWith checks the order of R7 (dod)."
  - "A2 [R4][R5] RestoreSwapTest - one byte less than 512 MiB gives LOW_STORAGE. A free space that cannot be read, a third entry, a missing media folder, an entry `old` in the place of the media folder or of the database, and a link at two depths each give NOT_RESTORED. The only rename is that of `ready`. A link in the place of `ready` itself gives NOT_RESTORED, the files behind it stay, and filesStay is true. Exactly 512 MiB is enough in A1 (dod)."
  - "A3 [R3][R6] RestoreSwapTest - a check that throws gives the old data back, and the next start does not run it again (dod)."
  - "A4 [R1] RestoreSwapTest - a phone without a database and without photos gets the data of the backup (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit has the final signatures, and its start ignores `ready`. The four tests of RestoreSwapTest fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.SwapDiskTest" --tests "nz.myinspection.core.application.Restore*Test"
dod_exit: 0
dod_assert: RestoreSwapTest passes on real files - wherever the process ends and whichever operation fails, the live data is wholly old or wholly new after the next start. The tests of the unpacked archive and of the way back pass. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - no look at the free space (A2); 512 MiB are too little (A1); no look at the names (A2); no look for a link (A2); a failed look lets the data pass (A2); refused data gets the name "run" (A2); no sync of the new folder "old" (A1); a failure of the swap leaves the app closed (A3); the answer of the check is not used (A1); a phone with old data is refused (A1); no way back after a refusal (A1); a start that finds "run" goes on (A1); the old media stay in the live place (A1); the old side files stay in the live place (A1); the new media go in before the new database (A1); the old media go aside before the old database (A1); the syncs after a restart have one fixed order (A1); a failed move leaves the app closed (A1); the end empties what is behind a link (A2); a failed rename of the confirmed data opens the app (A1); a failed rename of refused data opens the app (A1); a missing database is not seen (A2); no look whether the confirmed folder is a link (A2); a link that stays is not told (A2)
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
- The internal constructor gets two functions more: `usableBytes: () -> Long` and `check: (File) -> Boolean`. The check gets the folder `run` for its temporary files. It opens the new database in the live place and closes it, and it can leave side files there.
- `roomFor` moves out of `unpackFullBackup`, so both places have one rule. Below 5 GiB of free space it asks for 512 MiB, and above that it is always met.

## Not proven
- A folder in `ready` that the system cannot list for a moment. `Files.walk` throws then by its contract, and a failed look refuses the data. No test makes such a folder.
- The time that a start takes with thousands of photos. The renames do not depend on the number of photos. The look for links, the check and the deletion of the old data do.
- A second failure on the way back in the same start, other than a failure of all later operations. T5-RESTORE-SWAP-BACK shows the way back from its own start.
- A power cut itself. If the file system keeps both names of a file after one, a later rename can find its target taken, and then each start returns PENDING with the old data whole. A phone without an old database can keep the new one then, and a phone without old photos the new photos. The card that T5-RESTORE-SWAP-BACK asks for treats that case before T5-RESTORE-SWAP.
- A file that the disk changes between the unpack and the restart. ADR-0006 asks for a sample at this point.

## Order
After T5-RESTORE-SWAP-BACK and before T5-RESTORE-SWAP-REQUEST. The plan holds the whole order. Only T5-RESTORE-SWAP makes the app call the swap.

## Drafting evidence
Runs of 2026-12-25 on 475708e3, with the Kotlin 2.4.10 compiler and TestNG on Windows. The files that this card builds on are the same on dc7a1815.
- RED: with the stub, 4 tests failed on an assertion and 5 passed.
- GREEN: with the prototype, 9 tests passed and 0 failed.
- Mutants: 24 of 24 failed a named test.
- Model: a program outside this card ended the process, cut the power or let an operation fail at each file operation of a restore, any number of times in a row. It holds the order of this card, T5-RESTORE-SWAP-REQUEST and T5-RESTORE-SWAP-CHECK.
  - A disk with a journal (ext4): 191,286 runs. No old file was lost, no start mixed old and new data, and no start without a fault gave PENDING.
  - A disk that writes each folder alone: 1,001,877 runs. No old file was lost. Some states mixed the data or gave PENDING at each start: a file or the media folder had two names there.
- Gradle: the `dod_command` on dc7a1815 with this prototype ended with exit code 0. RED was not run with Gradle.

## Size estimate
A prototype changes 109 lines by `git diff --numstat`, added/deleted: `RestorePackage.kt` 3/1, `RestoreSwap.kt` 37/9, `RestoreBackTest.kt` 1/1, `RestoreSwapTest.kt` 57/0.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test class passes.
