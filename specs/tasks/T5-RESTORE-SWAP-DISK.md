---
id: T5-RESTORE-SWAP-DISK
title: The file operations of a restore swap, each of which can fail or be the last one of a process in a test
status: todo
depends_on: [T5-RESTORE-UNPACK]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/SwapDisk.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/SwapDiskTest.kt
  - specs/tasks/T5-RESTORE-SWAP-DISK.md
plan_ref: plans/backup-restore.md
requirements:
  - R1. SwapDisk.present shall return false only if the system reports that no file has the name. A link counts as present.
  - R2. IF the system cannot tell whether a file exists, THEN SwapDisk.present shall throw an IOException.
  - R3. SwapDisk.move shall rename a file or a folder with ATOMIC_MOVE, then sync the folder of the new name, then the folder of the old name if it is another one.
  - R4. IF the new name of a move is present, or present throws for it, THEN SwapDisk.move shall throw an IOException and rename nothing.
  - R5. IF the source of a move is absent, THEN SwapDisk.move shall throw an IOException, and SwapDisk.moveIfPresent shall do nothing.
forbid:
  - A change under android/core/src/main/sqldelight/, data/templates/ or to another frozen path
  - A use of SwapDisk in the app before T5-RESTORE-SWAP-BACK
  - A rename without the look at its target, or without the sync of both folders
non_goals:
  - "The order of the renames in a restore: T5-RESTORE-SWAP-BACK and T5-RESTORE-SWAP-FORWARD"
  - "The sync of an Android folder: PhotoDirectoryDurability has it, and T5-RESTORE-SWAP gives it to the swap"
  - "A copy as a second way if a rename fails. All folders of a swap lie in the private internal storage"
acceptance:
  - "A1 [R3][R5] SwapDiskTest - a file, a folder and an absent file are moved, then the folder that holds them. The log names each rename and each sync in order. Every file has its new place, and every other file its old one (dod)."
  - "A2 [R1][R2][R4][R5] SwapDiskTest - a move onto a file, onto an empty folder and onto a name that no system can read throws an IOException, and so does a move of an absent file. No sync runs, and every file is where it was. A link to an absent folder counts as present (dod)."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit has a stub of SwapDisk with the final signatures: present asks File.exists, and move does nothing. Both tests fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.SwapDiskTest"
dod_exit: 0
dod_assert: SwapDiskTest passes on real files - a move syncs both folders and replaces nothing, and a file whose existence cannot be read stops it. With the stub of A3 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - no look at the target (A2); no sync of the new folder (A1); no sync of the old folder (A1); the old folder is synced first (A1); an unreadable file counts as absent (A2); moveIfPresent does not look at the source (A1); move accepts an absent source (A2); a link to an absent folder counts as absent (A2)
doc_sync: None after merge.
---

# T5-RESTORE-SWAP-DISK

## Deliverable
One small class with the file operations that a restore needs, and a test fixture that can end the process or fail at each of them.

## Why
A restore replaces the live data by renames. A process can end between any two of them, and each can fail.
The next cards must try each of these cases. So each rename, new folder, sync and deletion of the swap goes through one class that a test can number and stop. Each look of `move` and `moveIfPresent` at a source or a target does so too.

## Decisions
- `rename(2)` replaces an existing file, and an empty folder, without an error. So the move looks at its target first. No other code writes to these folders at that moment.
- `File.exists()` returns false for a file that cannot be read. `Files.readAttributes` throws, and only `NoSuchFileException` says that the file is absent.
- Each move syncs before the next step begins. So after a power cut the disk holds the first steps, never a later one alone. The new folder comes first, so the file always has a name on the disk.
- `SwapFixture` lies in `SwapDiskTest.kt`, because the next three cards use it. It fails a test if a rename, a new folder or a deletion begins before each earlier rename is synced, also across a simulated end of the process.

## Not proven
- That a rename is atomic and that a synced one outlives a power cut on a phone. The test shows the order of the calls. ATOMIC_MOVE asks the system for the first.
- The sync of a deletion. A deleted file that comes back after a power cut is waste, and the next start deletes it.
- On Android, `no_backup`, `databases` and `files` must be one file system. T5-RESTORE-SWAP names it.

## Order
T5-RESTORE-SWAP-DISK, T5-RESTORE-SWAP-BACK, T5-RESTORE-SWAP-FORWARD, T5-RESTORE-SWAP-REQUEST, T5-RESTORE-SWAP-CHECK, T5-RESTORE-SWAP. Only the last one makes the app call the swap.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler and TestNG on Windows, without Gradle.
- RED: with the stub, 2 tests failed on an assertion and 0 passed.
- GREEN: with the prototype, 2 tests passed and 0 failed.
- Mutants: 8 of 8 failed a named test.
- Gradle: one run on the state after all six cards, with the test classes of all six commands, ended with exit code 0 (43 tests). 2 of these tests belong to this command. The `dod_command` was not run on the state of this card alone.

## Size estimate
A prototype changes 110 lines by `git diff --numstat`, added/deleted: `SwapDisk.kt` 27/0, `SwapDiskTest.kt` 83/0.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test class passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `SwapDiskTest`: `a move renames a file or a folder and syncs its new folder, then its old one` | Pass. Mutants M2, M3, M4, M6 and M9 fail it. |
| A2 | `SwapDiskTest`: `a move replaces nothing, and a file whose existence cannot be read stops it` | Pass. Mutants M1, M5, M7 and M8 fail it. |
| A3 | The `dod_command` on the test commit 4e8172a4. Its `SwapDisk` is a stub: `present` asks `File.exists`, and `move` does nothing | Exit 1, 2 tests, 2 failed, each on an assertion. |

The messages of the RED run (`java.lang.AssertionError`):
- A1: `expected [[rename myinspection.db, sync old, sync databases, rename media, sync old, sync files, rename run, sync restore-journal]] but found [[]]`
- A2: `myinspection.db. Expected an exception of class java.io.IOException to be thrown, but was completed successfully.`

The `dod_command` on 587002d4 ended with exit code 0: 2 tests, 0 failed, 0 skipped.

Mutants, in one Gradle run on 587002d4. Each mutant had its own copy of the main file and of the test class. The unchanged copy passed its 2 tests. M1 to M8 are the 8 mutants of the `hygiene` line:
- M1 no look at the target; M2 no sync of the new folder; M3 no sync of the old folder; M4 the old folder is synced first.
- M5 an unreadable file counts as absent; M6 `moveIfPresent` does not look at the source; M7 `move` accepts an absent source; M8 a link to an absent folder counts as absent.
- M9 a move inside one folder syncs it twice.
- M10, a rename without ATOMIC_MOVE, fails no test, also in a run of its own. On one file system with an absent target both forms give the same result. "Not proven" names this limit.

Size by `git diff --numstat`, the card file not counted: 110 lines, main file 27 and test file 83.
