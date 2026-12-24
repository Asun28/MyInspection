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
  - R1. WHEN request gets a claimed staging folder, RestoreSwap shall rename it to `ready` in the journal folder and sync both folders. IF both work, THEN it shall return STANDS.
  - R2. IF `ready` or `run` exists, THEN request shall return EARLIER_RESTORE and change nothing.
  - R3. IF less than `max(512 MiB, 10 %)` is free, THEN request shall return LOW_STORAGE and change nothing.
  - R4. WHEN the folder of an earlier end exists, request shall delete it first. IF something of it stays, THEN request shall return NOT_ASKED.
  - R5. IF the rename or a sync after it fails, THEN request shall return NOT_ASKED if `ready` is provably absent, and else STANDS.
  - R6. forgetEnd shall delete the folders of an end and return whether all of them are gone.
  - R7. Each start that does not return PENDING shall delete the given staging folders. IF one stays, THEN filesStay shall be true and run shall return COMPLETED.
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
  - "A1 [R1][R4][R5] RestoreRequestTest - the request ends or fails at each operation in turn, beside an earlier end with a file. The live data stays, and every unpacked file is in exactly one of the two places. The answer is STANDS if `ready` exists, or if the rename and each later read fail. Else it is NOT_ASKED. Beside `ready` there is no other entry. Without a fault each rename is synced. The next start then restores, or keeps the old data (dod)."
  - "A2 [R2][R4][R6] RestoreRequestTest - with `ready` and with `run`, a second request gets EARLIER_RESTORE and its files stay. After the next start it is accepted, and forgetEnd leaves the journal folder empty (dod)."
  - "A3 [R3][R1] RestoreRequestTest - one byte less than 512 MiB gives LOW_STORAGE and no journal folder. The first request of a phone makes the folder (dod)."
  - "A4 [R7] RestoreRequestTest - a start deletes the staging folders of a restore and of a backup, and keeps the file beside them. After failed deletions, and while another run holds a folder, filesStay is true. The next start tries again (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit has the final signatures: request returns NOT_ASKED, and run ignores the staging folders. The four tests of RestoreRequestTest fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.SwapDiskTest" --tests "nz.myinspection.core.application.Restore*Test"
dod_exit: 0
dod_assert: RestoreRequestTest passes on real files - after an end or a failure at each operation the request is whole or not there, a second one is refused while the first is open, and a start that returns COMPLETED has tried to delete the leftovers. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a confirmed restore is no obstacle (A2); an unfinished restore is no obstacle (A2); no look at the free space (A3); the end of the last restore stays (A1); a request stands beside an earlier end (A1); the first request makes no folder (A3); the new folder is not synced (A3); a request that may be there does not count (A1); a request that is there after a failure does not count (A1); no sync before a confirmed restore begins (A1); the leftovers stay (A4); a leftover that stays is not told (A4); the staging parent is not synced (A1); an unreadable folder is an exception (A1)
doc_sync: None after merge.
---

# T5-RESTORE-SWAP-REQUEST

## Deliverable
The function that the Restore page will call after the user typed RESTORE, and the cleanup of leftovers at each start.

## Why
The unpacked data lies in a staging folder, and the next run of a restore or a backup empties that folder.
So a confirmed restore must leave it in the moment of the confirmation. One rename does that and costs no space.

## Decisions
- STANDS also covers the case in which nobody can tell whether `ready` exists. The next start would use it. So the app must then behave as if it exists.
- The caller has a duty that this function cannot check: it stops new writes, waits until each write that began has ended, and only then asks. A later write goes into the old data and is lost with it. `ApplicationAssembly.retire()` stops new writes and does not wait. The Restore page needs both.
- After STANDS the caller ends the process and makes no second request. One request runs at a time: this function has no lock.
- After an uncertain STANDS the next start can find no request and no end. The Restore page then says that nothing was restored.
- The staging folders hold copies of the database and the photos in plain form if a process ended early. ADR-0006, section 2, asks for their cleanup.

## Not proven
- That the page keeps its duty. The card of the Restore page must test it.

## Order
T5-RESTORE-SWAP-DISK, T5-RESTORE-SWAP-BACK, T5-RESTORE-SWAP-FORWARD, T5-RESTORE-SWAP-REQUEST, T5-RESTORE-SWAP-CHECK, T5-RESTORE-SWAP. Only the last one makes the app call the swap.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler and TestNG on Windows, without Gradle.
- RED: with the stub, 4 tests failed on an assertion and 7 passed.
- GREEN: with the prototype, 11 tests passed and 0 failed.
- Mutants: 14 of 14 failed a named test.
- Gradle: one run on the state after all six cards, with the test classes of all six commands, ended with exit code 0 (43 tests). 15 of these tests belong to this command. The `dod_command` was not run on the state of this card alone.

## Size estimate
A prototype changes 93 lines by `git diff --numstat`, added/deleted: `RestoreSwap.kt` 29/3, `RestoreBackTest.kt` 1/1, `RestoreRequestTest.kt` 55/0, `RestoreSwapTest.kt` 2/2.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test class passes.
