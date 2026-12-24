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
  - R1. WHEN a start finds the folder `ready` with data that can be used, RestoreSwap shall rename it to `run`, move the old database, its side files and the old media folder into `run/old`, and move the new database and the new media folder into the live place.
  - R2. WHEN the check accepts the data in the live place, RestoreSwap shall rename `run` to `RESTORED` and sync the journal folder, and only then delete the old data.
  - R3. IF a move or the check in R1 and R2 fails, or the check does not accept the data, THEN the same start shall try to put the old data back and end with NOT_RESTORED.
  - R4. IF less than `max(512 MiB, 10 %)` is free, THEN RestoreSwap shall rename `ready` to `LOW_STORAGE` and move no live file.
  - R5. IF the names in `ready` are not exactly those of the database and the media folder, or `ready` holds a link, or a look at it fails, THEN RestoreSwap shall rename `ready` to `NOT_RESTORED` and move no live file.
  - R6. RestoreSwap shall try the way forward once for each confirmed restore.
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
  - "A1 [R1][R2][R3] RestoreSwapTest - the start ends or fails at each operation in turn, with a check that accepts the data and with one that does not. The looks of R4 and R5 are not among these operations. A start that returns COMPLETED leaves wholly new or wholly old data, and so does the next start in each case. As long as no folder RESTORED exists, every old file exists. Without a fault, accepted data is used (dod)."
  - "A2 [R4][R5] RestoreSwapTest - one byte less than 512 MiB, a third entry, a missing media folder, a folder `old` in its place, a link at two depths, and a free space that cannot be read each give their end. The only rename is that of `ready`. Exactly 512 MiB is enough in A1 (dod)."
  - "A3 [R3][R6] RestoreSwapTest - a check that throws gives the old data back, and the next start does not run it again (dod)."
  - "A4 [R1] RestoreSwapTest - a phone without a database and without photos gets the data of the backup (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit has the final signatures, and its start ignores `ready`. The four tests of RestoreSwapTest fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.SwapDiskTest" --tests "nz.myinspection.core.application.Restore*Test"
dod_exit: 0
dod_assert: RestoreSwapTest passes on real files - wherever the process ends and whichever operation fails, the live data is wholly old or wholly new after the next start. The tests of the unpacked archive and of the way back pass. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - no look at the free space (A2); 512 MiB are too little (A1); no look at the names (A2); no look for a link (A2); a failed look lets the data pass (A2); refused data gets the name "run" (A2); no sync of the new folder "old" (A1); a failure of the swap leaves the app closed (A3); the answer of the check is not used (A1); a phone with old data is refused (A1); no way back after a refusal (A1); a start that finds "run" goes on (A1); the old media stay in the live place (A1); the old side files stay in the live place (A1)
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
- R4 and R5 come before the rename to `run`, because the way back counts on what `run` holds. With a folder `old` in the confirmed data and no media folder, it would take the live photos for the new ones and delete them. A link to `run/old/media` would show the old photos to the check, and the end would delete them. `unpackFullBackup` makes neither.
- `roomFor` moves out of `unpackFullBackup`, so both places have one rule. Below 5 GiB of free space it asks for 512 MiB, and above that it is always met.

## Not proven
- A folder in `ready` that the system cannot list for a moment. `Files.walk` throws then by its contract, and a failed look refuses the data. No test makes such a folder.
- The time that a start takes with thousands of photos. The renames do not depend on the number of photos, but the check does.
- A second failure on the way back in the same start, other than a failure of all later operations. T5-RESTORE-SWAP-BACK shows the way back from its own start.
- A file that the disk changes between the unpack and the restart. ADR-0006 asks for a sample at this point.

## Order
T5-RESTORE-SWAP-DISK, T5-RESTORE-SWAP-BACK, T5-RESTORE-SWAP-FORWARD, T5-RESTORE-SWAP-REQUEST, T5-RESTORE-SWAP-CHECK, T5-RESTORE-SWAP. Only the last one makes the app call the swap.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler and TestNG on Windows, without Gradle.
- RED: with the stub, 4 tests failed on an assertion and 3 passed.
- GREEN: with the prototype, 7 tests passed and 0 failed.
- Mutants: 14 of 14 failed a named test.
- Gradle: one run on the state after all six cards, with the test classes of all six commands, ended with exit code 0 (43 tests). Eleven of these tests belong to this command. On a busy Windows PC RestoreSwapTest took 69 seconds and RestoreBackTest 45 seconds. The `dod_command` was not run on the state of this card alone.
- Two faults: a one-off program, not part of a card, ended the first start after each change and then ended or failed the second start at each operation. In 2927 runs the third start had wholly old or wholly new data and no file in the journal folder.

## Size estimate
A prototype changes 108 lines by `git diff --numstat`, added/deleted: `RestorePackage.kt` 3/1, `RestoreSwap.kt` 40/10, `RestoreBackTest.kt` 1/1, `RestoreSwapTest.kt` 52/0.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test class passes.
