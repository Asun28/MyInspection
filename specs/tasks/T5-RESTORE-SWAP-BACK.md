---
id: T5-RESTORE-SWAP-BACK
title: A start that finds an unfinished restore puts every old file back, also if it ends or fails again on the way
status: todo
depends_on: [T5-RESTORE-SWAP-DISK, T5-STAGING-FOLDER]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/RestoreSwap.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RestoreBackTest.kt
  - specs/tasks/T5-RESTORE-SWAP-BACK.md
plan_ref: plans/backup-restore.md
requirements:
  - R1. WHEN a start finds the folder `run` in the journal folder, RestoreSwap shall put the old database with its side files and the old media folder back, and then rename `run` to `NOT_RESTORED`.
  - R2. RestoreSwap shall take the live database for the new one only if `run/old` exists and `run` holds no database. The same rule shall hold for the media folder.
  - R3. WHEN the live database is the new one, RestoreSwap shall move its side files into `run` before the database itself.
  - R4. RestoreSwap shall sync the folders of all renames before it goes on from an earlier start, and the journal folder before it deletes anything.
  - R5. IF a read, a rename or a sync fails before the end is on the disk, THEN run shall return PENDING and delete nothing.
  - R6. WHEN the journal folder holds an end, RestoreSwap shall delete what the end folder holds, keep the empty folder, and return COMPLETED.
  - R7. IF something in the end folder cannot be deleted, THEN filesStay shall be true, run shall return COMPLETED, and the next start shall try again.
forbid:
  - A change under android/core/src/main/sqldelight/, data/templates/ or to another frozen path
  - A call of RestoreSwap from android/app before T5-RESTORE-SWAP
  - A way forward from `run`
  - A deletion of a file while `run` exists
non_goals:
  - "The way forward, the free space and the check of the new data: T5-RESTORE-SWAP-FORWARD"
  - "The registration as a recovery task of the app: T5-RESTORE-SWAP"
  - "The text of the maintenance screen"
acceptance:
  - "A1 [R1][R2][R3][R6] RestoreBackTest - ten states, built by hand, from no moved file to a swap whose new database has side files. One start gives every old file back, and a second start changes nothing. One start also does so if the phone had no data, and if `run` holds no media folder and no `old` (dod)."
  - "A2 [R1][R4][R5] RestoreBackTest - from the last of these states, the way back ends or fails at each operation in turn. A failure gives PENDING, except a failed deletion after the end. The next start has the old data (dod)."
  - "A3 [R4][R6][R7] RestoreBackTest - a start that finds RESTORED keeps the new data and ends or fails at each operation in turn. A failed deletion gives COMPLETED and filesStay, and any other failure gives PENDING (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit has a stub of RestoreSwap with the final signatures whose run returns COMPLETED and does nothing. The three tests fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.SwapDiskTest" --tests "nz.myinspection.core.application.RestoreBackTest"
dod_exit: 0
dod_assert: RestoreBackTest passes on real files - a start gives the old data back from each state of an unfinished swap, and also after an end or a failure at each operation of the way back. With the stub of A4 the command exits 1.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail a named test - a failure opens the app (A2); a failure is final (A2); the live database always counts as new (A1); the live media always count as new (A1); the database moves before its side files (A2); one side file is forgotten (A1); no sync before the way back goes on (A2); the parent of the live media is not synced (A2); the way back begins without the old folder (A1); no sync of the end (A2); a failed deletion is not told (A3); the old media stay away (A1)
doc_sync: None after merge.
---

# T5-RESTORE-SWAP-BACK

## Deliverable
The recovery step that ends an unfinished restore with the old data. No code starts a restore yet.

## Why
ADR-0006, section 4, asks for a journal and for a deterministic way after a crash.
The way back comes first, so that no card merges code that can begin a swap and not end it.

## Decisions
- The journal is a folder, `restore-journal`. It holds at most one entry, and the NAME of the entry is the state. So no content can be half written, and each change of the state is one rename.
- `run`: a start began the swap, and the old data counts. `run` holds the new data, and `run/old` takes the old data. `RESTORED`: the new data counts. `NOT_RESTORED`: the old data counts. All that an end folder holds is waste.
- `run` gets its name only with both new files in it, and `run/old` is created before the first live file moves. So a new file that is not in `run` is in the live place.
- Within the database group the database moves after its side files. If the process ends between two side files, the next start still sees that the live group is the new one.
- A start goes back and never forward. The plan said until now "It goes on after a crash". One direction needs one piece of code that reads a half-done state. A check that ends the process would otherwise run at each start, and the user could never open the app.
- `StagingFolder` deletes the waste. It never follows a link, and it goes on after an entry that it cannot delete.

## Not proven
- The power cut itself. The fixture shows that each rename is synced before the next step, also after a restart.
- If a rename in the live folders fails for good because the disk is damaged, the app stays closed with both sets of data whole. It never chooses the new data by itself.
- IF a power cut falls between the two syncs of one move and the file system keeps both names, THEN each later start returns PENDING. The app stays closed with the old data whole. This comes from `SwapDisk.move`, which is merged. A follow-up card comes before T5-RESTORE-SWAP.

## Order
T5-RESTORE-SWAP-DISK, T5-RESTORE-SWAP-BACK, T5-RESTORE-SWAP-FORWARD, T5-RESTORE-SWAP-REQUEST, T5-RESTORE-SWAP-CHECK, T5-RESTORE-SWAP. Only the last one makes the app call the swap.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler and TestNG on Windows, without Gradle.
- RED: with the stub, 3 tests failed on an assertion and 0 passed.
- GREEN: with the prototype, 3 tests passed and 0 failed.
- Mutants: 12 of 12 failed a named test.
- Gradle: one run on the state after all six cards, with the test classes of all six commands, ended with exit code 0 (43 tests). 5 of these tests belong to this command. The `dod_command` was not run on the state of this card alone.

## Size estimate
A prototype changes 116 lines by `git diff --numstat`, added/deleted: `RestoreSwap.kt` 54/0, `RestoreBackTest.kt` 62/0.
The repair of the first R3 finding (the order of the syncs after an interrupted rename) takes the count to about 135.
The budget of 150 is the stop limit, by a ruling of 2026-12-24 under the delegation of the owner. The card file does not count.
IF a review repair takes the count above 150, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test class passes.

## Attempt evidence
| Item | Proof in `RestoreBackTest` | Result |
|---|---|---|
| A1 | `a start puts the old data back from each state that a swap can leave` | Pass. M3, M4, M5, M6, M7, M8, M9, M12, G1, G2, G3, G6, G7, G8, G10, G11, R1, R2, R5 and R8 fail it. |
| A2 | `the way back can end or fail at each operation, and the next start finishes it` | Pass. M1, M2, M3, M4, M5, M6, M7, M8, M10, M12, G2, G4, G6, G9, G11, R1, R3, R4, R6, R7 and R8 fail it. |
| A3 | `after the end the new data stays, and a failed deletion does not keep the app closed` | Pass. M1, M2, M11, G2, G5 and G11 fail it. |
| A4 | The `dod_command` on the test commit 0626e723, where `run` of the stub returns COMPLETED and does nothing | Exit 1, 5 tests, 3 failed, each on an assertion. The 2 tests of `SwapDiskTest` passed. |

The messages of the RED run (`java.lang.AssertionError`), shortened:
- A1: `0 steps, start 0 expected [[NOT_RESTORED, false, {...old data...}, [NOT_RESTORED], {}]] but found [[null, false, ...`
- A2: `null at 0, null expected [(NOT_RESTORED, {...old data...` ("null at 0" is the run without a fault)
- A3: `null at 0, null did not expect to find [RESTORED] but found [null]`

Order of the commits: ca6d18bc and cedc3eed hold the first tests with the stub, and 2d6835c5 the implementation. There, two tests failed on a wrong expectation of the lane:
they asked for `filesStay` also when a nested file was deleted before its failure. Its folder is deleted then, and nothing stays.
0626e723 corrects that expectation and brings the stub back for the RED run. 7e45fde2 brings the same implementation again. The `dod_command` on 7e45fde2 ended with exit code 0.
a36880ac adds to A1 that the journal folder and its parent have no sync yet when the start begins. G7 and G10 passed all tests before it, and fail A1 with it. No RED run with the stub was made on a36880ac.

R3 decision 1 blocked 7dff677a with one finding, F1. If a process ended between a rename and its sync, the next start could sync the folder that the file left before the folder that got it.
96c9b4a3 repairs it: `syncLastRename` finds the direction of the last rename and syncs the folder that got the file first. A1 and A2 now also check this order after each rename of the swap and of the way back.
With the order of 7dff677a in the repaired code (R1), A1 and A2 fail. No RED run with the stub was made on these test lines.

Mutants, all in one Gradle run on 96c9b4a3, each with its own copy of the main file and of the test class. The unchanged copy passed its 3 tests, and each mutant failed a test. M1 to M12 are the mutants of the `hygiene` line, in its order.
- G1 no look for the journal folder; G2 no look for `run`; G3 a sync of absent folders too; G4 the first failed deletion stops the others; G5 an end folder that cannot be listed gives PENDING; G11 the end folder is deleted too.
- Left out of the folders to sync: G6 the parent of the live database; G7 the parent of the journal; G8 `run`; G9 `run/old`; G10 the journal.
- R1 the order of 7dff677a; R2 `old` never first; R3 `old` always first; R4 `run` never first; R5 `run` always first; R6 no look at the live place for the direction; R7 only the database, not its side files, tells that files went to `run`; R8 only the media tells the direction.

Size by `git diff --numstat` against the merge base, the card file not counted: 135 lines, main file 63 and test file 72.
