---
id: T5-RESTORE-SWAP-REQUEST
title: One rename confirms a restore, the next start that can finish uses or ends it, and a second request is refused until then
status: todo
depends_on: [T5-RESTORE-SWAP-FORWARD]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/RestoreSwap.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RestoreBackTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RestoreSwapTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RestoreRequestTest.kt
  - specs/tasks/T5-RESTORE-SWAP-REQUEST.md
plan_ref: plans/backup-restore.md
requirements:
  - R1. WHEN request gets a claimed staging folder, RestoreSwap shall create the journal folder if it is absent. Each request shall then sync the parent of the journal folder and the journal folder. Then it shall rename the staging folder to `ready` in the journal folder with `SwapDisk.move`, which syncs the journal folder and then the folder that it left. IF all of this works, THEN it shall return STANDS.
  - R2. IF `ready` or `run` exists, THEN request shall return EARLIER_RESTORE and change nothing.
  - R3. IF less than `max(512 MiB, 10 %)` is free, THEN request shall return LOW_STORAGE and change nothing.
  - R4. WHEN the folder of an earlier end exists, request shall delete it before the syncs of R1. IF something of it stays, THEN request shall return NOT_ASKED.
  - R5. IF a step before `SwapDisk.move` fails, THEN request shall return NOT_ASKED. IF `SwapDisk.move` fails, its look at the target included, THEN request shall return NOT_ASKED if `ready` is provably absent, and else STANDS.
  - R6. forgetEnd shall delete the folders of an end. It shall return true only if each deletion worked, and then `end` shall be null.
  - R7. Each start that does not return PENDING shall delete each given staging folder, also after one that stays. IF one stays, THEN filesStay shall be true and run shall return COMPLETED.
  - R8. WHEN a start finds `ready`, RestoreSwap shall sync the parent of the journal folder, then the journal folder, and then the parents of the given staging folders. It shall skip a folder that is absent. Only then it shall rename `ready`. IF one of these syncs fails, THEN run shall return PENDING and rename nothing.
forbid:
  - A change under android/core/src/main/sqldelight/, data/templates/ or to another frozen path
  - A call of RestoreSwap from android/app before T5-RESTORE-SWAP
  - A copy of the unpacked files
  - A change of a live file in request
non_goals:
  - "The stop of all writes and the end of the process: the Restore page"
  - "The numbers of the backup, the password and the word RESTORE: the Restore page"
  - "The names of the staging folders on the phone: T5-RESTORE-SWAP"
acceptance:
  - "A1 [R1][R4][R5][R8] RestoreRequestTest - the request ends or fails at each operation in turn, beside an earlier end with a file. The live data stays, and every unpacked file is in exactly one of the two places. The answer is STANDS if `ready` exists, or if `SwapDisk.move` and each later read fail. Else it is NOT_ASKED. Beside `ready` there is no other entry. The next start then restores, or keeps the old data. Without a fault the request deletes the earlier end, syncs `no_backup` and `restore-journal`, renames the staging folder, and syncs `restore-journal` and `staging`, in this order. The syncs of the next start begin with `no_backup`, `restore-journal` and `staging` (dod)."
  - "A2 [R2][R4][R6] RestoreRequestTest - with `ready` and with `run`, a second request gets EARLIER_RESTORE and its files stay. After the next start it is accepted. forgetEnd on the swap that ended it leaves the journal folder empty and `end` null (dod)."
  - "A3 [R3][R1] RestoreRequestTest - one byte less than 512 MiB gives LOW_STORAGE and no journal folder. The first request of a phone makes the folder (dod)."
  - "A4 [R7][R8] RestoreRequestTest - a start deletes the staging folders of a restore and of a backup, and keeps the file beside them. After failed deletions, and while another run holds a folder, filesStay is true. The other folder goes in that start, and the next start tries again. RestoreSwapTest: a start without a folder `staging` does not sync it. A1 of that test runs with an empty folder `staging`, and a start whose sync of it fails returns PENDING. A start whose sync of `no_backup` or `restore-journal` fails returns PENDING too (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit has the final signatures: request returns NOT_ASKED, and run ignores the staging folders. The four tests of RestoreRequestTest fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.SwapDiskTest" --tests "nz.myinspection.core.application.Restore*Test"
dod_exit: 0
dod_assert: RestoreRequestTest passes on real files - after an end or a failure at each operation the request is whole or not there, a second one is refused while the first is open, and a start that returns COMPLETED has tried to delete the leftovers. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a confirmed restore is no obstacle (A2); an unfinished restore is no obstacle (A2); no look at the free space (A3); the end of the last restore stays (A1); a request stands beside an earlier end (A1); the first request makes no folder (A3); the new folder is not synced (A3); a request that may be there does not count (A1); a request that is there after a failure does not count (A1); no sync before a confirmed restore begins (A1); the leftovers stay (A4); a leftover that stays is not told (A4); the staging parent is not synced (A1); the staging parent is synced before the journal folder (A1); the parent of the journal is not synced at the start (A1); the deletion of the last end is not synced (A1); the last end is deleted after the syncs (A1); a leftover that stays keeps the next one (A4); an absent folder is synced (A4); a forgotten end is still told (A2); an unreadable folder is an exception (A1)
doc_sync: None after merge.
---

# T5-RESTORE-SWAP-REQUEST

## Deliverable
The function that the Restore page will call after the user typed RESTORE, and the cleanup of leftovers at each start.

## Why
The unpacked data lies in a staging folder, and the next run of a restore or a backup empties that folder.
So a confirmed restore must leave it in the moment of the confirmation. One rename does that and costs no space.

## Decisions
- The interface: `request(unpacked: StagingFolder): RestoreRequest`, `forgetEnd(): Boolean`, and one more parameter of the internal constructor, `leftovers: List<File>`, for the staging folders of a restore and of a backup.
- STANDS also covers the case in which nobody can tell whether `ready` exists. The next start would use it. So the app must then behave as if it exists.
- The caller has a duty that this function cannot check: it stops new writes, waits until each write that began has ended, and only then asks. A later write goes into the old data and is lost with it. `ApplicationAssembly.retire()` stops new writes and does not wait. The Restore page needs both.
- After EARLIER_RESTORE the caller does the same as after STANDS. A start that returned COMPLETED left no `ready` and no `run`, so in an open app this answer means that a request of this process stands.
- Each request syncs the parent of the journal folder, also if the folder exists. The request that created it can have failed before this sync, and then a power cut could take the folder with `ready` in it.
- After STANDS the caller ends the process and makes no second request. One request runs at a time: this function has no lock.
- NOT_ASKED says nothing about an earlier request, because the look at `ready` or `run` can fail. The KDoc of `RestoreRequest` says so, and that after STANDS or EARLIER_RESTORE the caller never asks again in this process. The card of the Restore page tests it.
- The order of R8 is that of `SwapDisk.move`: the folder that got the data comes first. The first prototype synced the staging parent first. After a request that ended between its rename and its syncs, a power cut between these two syncs could take both names of the unpacked data. Without any sync there, a repair of the file system could keep the folder under its old name in `staging`, and with it the old data that a later step moved into it. Each start deletes that folder.
- The sync of the journal folder in R1 comes after the deletion of the last end and before the rename to `ready`. So the deletion is on the disk before `ready` appears. Else, after an uncertain STANDS, a power cut could bring back an old `RESTORED`, and the page would show it as the end of this request.
- `goBack()` syncs no staging parent. A start renames `ready` to `run` only after R8.
- After an uncertain STANDS the next start can find no request and no end. The Restore page then says that nothing was restored.
- The staging folders hold copies of the database and the photos in plain form if a process ended early. ADR-0006, section 2, asks for their cleanup.

## Not proven
- That the page keeps its duty. The card of the Restore page must test it.
- A power cut that leaves the unpacked folder under both names. A file system with a journal does not make this state, and no test can give a folder two names. In the model the start uses `ready`, and it deletes the content of the staging folder only after the end.
  - If the disk writes a folder only at its sync, and the file system is repaired at the first restart or never, no old file was lost there.
  - If it is repaired only at a later restart, old data can be lost. The repair can keep the name in `staging`. The folder then holds the old data in `old`, and the next start deletes it. It is a part of the known limit in `plans/backup-restore.md`, Risks.
  - Follow-up, not in this card: a start can return PENDING if a staging folder holds a file in `old`. `unpackFullBackup` never makes that name. This costs one look for each staging folder at each start. In the model no old file was lost then, and the app stays closed.

## Order
After T5-RESTORE-SWAP-FORWARD and before T5-RESTORE-SWAP-CHECK. The plan holds the whole order. Only T5-RESTORE-SWAP makes the app call the swap.

## Drafting evidence
Runs of 2026-12-25 with the prototype of T5-RESTORE-SWAP-FORWARD, with the Kotlin 2.4.10 compiler and TestNG on Windows, with SwapDiskTest, RestoreBackTest, RestoreSwapTest and RestoreRequestTest.
- RED: with the stub, 4 tests failed on an assertion and 9 passed.
- GREEN: with the prototype, 13 tests passed and 0 failed.
- Mutants: 21 of 21 failed a named test.
- Gradle: the `dod_command` on c947137c with both prototypes ended with exit code 0 and 15 passed tests. RED was not run with Gradle.
- Model: the runs that T5-RESTORE-SWAP-FORWARD names hold the order of this card too.
  - With the staging parent synced first, a control lost no old file. Without any sync before the rename of `ready`, a control lost old files.
  - With a repair of the file system at some restarts only, on a disk that writes each folder alone at its sync, one phone with a database and photos: 11,163 runs, and old files were lost. With the look for `old` of the follow-up, the same phone: 8,691 runs, and none was lost.

## Size estimate
A prototype changes 96 lines by `git diff --numstat`, added/deleted: `RestoreSwap.kt` 29/2, `RestoreBackTest.kt` 1/1, `RestoreRequestTest.kt` 57/0, `RestoreSwapTest.kt` 3/3.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test class passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `RestoreRequestTest`: `a request stands or it is not there, wherever the process ends or an operation fails` | Pass. M4, M5, M7 to M16, M21, G4, G8 and G10 fail it. |
| A2 | `RestoreRequestTest`: `a second restore waits until the first one has ended` | Pass. M1 to M4, M20, G1 to G3, G7, G8 and G10 fail it. |
| A3 | `RestoreRequestTest`: `without the free space nothing is asked` | Pass. M3, M6, M7 and M21 fail it. |
| A4 | `RestoreRequestTest`: `each start deletes the leftovers of a restore and of a backup, and nothing beside them`. `RestoreSwapTest`: its A1 with an empty folder `staging`, and `a phone without data gets the data of the backup` without that folder | Pass. M16 to M19, G5, G7 and G9 fail it. |
| A5 | The `dod_command` on the test commit 66109fcfb, which has the final signatures, a request that returns NOT_ASKED, and a start that ignores the staging folders | Exit 1, 15 tests, 4 failed: the four tests of `RestoreRequestTest`, each on an assertion. |

The messages of the RED run (`java.lang.AssertionError`):
- A1: `without a fault expected [STANDS] but found [NOT_ASKED]`
- A2: `also without the free space expected [EARLIER_RESTORE] but found [NOT_ASKED]`
- A3: `expected [LOW_STORAGE] but found [NOT_ASKED]`
- A4: `expected [(COMPLETED, true)] but found [(COMPLETED, false)]`

The `dod_command` on the implementation 4a0acea02 ended with exit code 0 and 15 passed tests.
On Linux 6.6 with ext4 and OpenJDK 17 the 13 tests of the four swap test classes passed too.

Mutants of 4a0acea02, each with its own copy of the main file and of the four test classes. The unchanged copy passed its 13 tests. M1 to M21 are the 21 mutants of the `hygiene` line, and each fails a named test.
M1 to M7 have its order. M8 is the deletion of the last end that is not synced, M9 the last end that is deleted after the syncs, M10 the parent of the journal that is not synced at the start, M11 a request that may be there, M12 a request that is there after a failure, M13 no sync at the start, M14 and M15 the staging parent, and M16 to M21 the last six: the leftovers stay, one is not told, one keeps the next one, an absent folder, a forgotten end, an unreadable folder.
Guards that the `hygiene` line does not name:
- G1 the free space is read before the look for an earlier request; G2 the earlier end is deleted before the look at the free space; G3 `end` is null after a failed `forgetEnd`; G4 the start syncs the same folder twice.
- G5 a failed sync of the start is ignored; G6 `filesStay` forgets the waste of the end, which `RestoreBackTest` and A2 of `RestoreSwapTest` catch; G7 the leftovers go before the restore has ended; G8 the journal folder is created although it exists; G9 a folder that another run holds is an exception; G10 `forgetEnd` deletes nothing.
- G11 `forgetEnd` stops at the first folder that stays. No test fails. Equivalent: the journal folder holds at most one entry, so no second end folder exists.

Size by `git diff --numstat`, the card file not counted: 106 lines, main file 34 and test files 72.
