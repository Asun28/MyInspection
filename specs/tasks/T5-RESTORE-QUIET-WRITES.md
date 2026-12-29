---
id: T5-RESTORE-QUIET-WRITES
title: The app asks for a restore only after its own writes have ended, and it writes on if the request does not stand
status: merged
depends_on: [T5-RESTORE-SWAP]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/ApplicationAssembly.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/RestoreSwap.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RequestRestoreTest.kt
  - specs/tasks/T5-RESTORE-QUIET-WRITES.md
plan_ref: plans/backup-restore.md
sweep: "On 7a260afc5, git grep -n 'retire()' finds no caller in the main code of the app or of core. git grep -n 'gatedWrite\\|photoFiles' finds each write of core and the two holders of the photo files: the full backup and the photo cleanup."
requirements:
  - R1. WHEN the app asks for a restore, ApplicationAssembly shall first wait until each gated write and each photo cleanup that began has ended.
  - R2. WHILE the request waits for a gated write, that write and other gated writes shall go on.
  - R3. WHILE the request runs, a gated write and a photo cleanup of another thread shall be refused at once. None of them shall wait for the restore.
  - R4. IF a write or a holder of the photo files does not end within the limit of the caller, THEN the request shall not run, the answer shall be null, and the app shall write on.
  - R5. IF the answer is LOW_STORAGE or NOT_ASKED, THEN the app shall write on, and a photo cleanup shall run again.
  - R6. IF the answer is STANDS or EARLIER_RESTORE, or the request throws, THEN the gate shall stay closed and no photo cleanup shall start in this process.
forbid:
  - A gated write that waits for the restore. The photo cleanup reaches the gate while it holds the photo files, so the two would wait for each other
  - A change to context/DESIGN.md, to a frozen path or to a file of the app module, a new dependency or a new permission
non_goals:
  - "A photo that is written just then: its file and its record as one write are T5-RESTORE-QUIET-PHOTOS"
  - "The unpack, the check, the call of RestoreSwap.request and the end of the process: T5-RESTORE-RUN"
acceptance:
  - "A1 [R1][R2] RequestRestoreTest, a restore waits for a write that runs, and until then its own steps and other writes go on (dod)."
  - "A2 [R1][R3] RequestRestoreTest, a restore waits for the photo cleanup that runs, and no step of that cleanup waits for the restore (dod)."
  - "A3 [R3][R5][R6] RequestRestoreTest, during a request nothing writes. After LOW_STORAGE and NOT_ASKED a write and a cleanup run again, also for the second time. After STANDS, EARLIER_RESTORE and an error none of them does (dod)."
  - "A4 [R4] RequestRestoreTest, while a write runs or the photo files are in use for too long, nothing is asked and the app writes on. A later request is asked (dod)."
  - "A5 The tests of ApplicationAssembly, the photo cleanup, the full backup and the restore swap stay as they are and pass (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test and a requestRestore that calls the request at once. The four tests of RequestRestoreTest fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.*"
dod_exit: 0
dod_assert: Every test of the package core.application passes. With the test commit of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a write holds no lock, a write is refused while the restore only waits, no wait for a write (A1); a write waits for the restore, no wait for the cleanup, the cleanup is not looked at (A2); LOW_STORAGE or NOT_ASKED closes the gate, STANDS, EARLIER_RESTORE or an error reopens it, the photo files are free after the end or held after a refusal, the gate is open after the end, the write lock is kept (A3); the gate stays closed after the time limit (A4); a retired assembly writes (A3)
doc_sync: None after merge.
---

# T5-RESTORE-QUIET-WRITES

## Deliverable
`ApplicationAssembly.requestRestore(limitMs, request)`. T5-RESTORE-RUN calls it with `RestoreSwap.request`. No code calls it yet, so the app behaves as before.

## Why
The swap replaces the database and the media folder at the next start. A write after the request would be lost, although the app said that it was saved. `retire()` closes the gate, but it does not wait for a write that already passed it.

## Decisions
- **Writes hold a read lock, and the restore takes the write lock.** Writes run beside each other as before.
- **A write never waits.** It uses `tryLock()` without a time. So it passes while the restore only waits, also as a step inside another write. While the restore holds the lock, the write gets `Closed`, and each command has its answer for that already.
- **The restore waits with a limit.** A full backup holds the gate for its whole run, which can take minutes. Then the answer is null, and the user is told that the app is still busy. T5-RESTORE-RUN gives 30 seconds.
- **Null and no new value of `RestoreRequest`.** Null says that `RestoreSwap.request` was not called.
- **First the write lock, then the photo files.** A backup takes them in the same order. The photo cleanup holds the photo files and then comes to the gate, but it does not wait there. So no two of them wait for each other.
- **The photo files stay held after an end.** So a cleanup that starts before the process ends returns RETRY and deletes nothing.
- **An error counts as an end.** Nobody knows then whether the request stands, so the app must not write on. The caller ends the process.
- `retire()` stays. Tests use it, and no code of the app calls it.

## What was looked at
| What | Result |
|---|---|
| A write that began before the stop | The request waits for it (A1) |
| The photo cleanup worker | The request waits for a run, and later runs get RETRY (A2, A3) |
| The reminder worker | It reads the database. It writes only its own receipts in the preferences, which a restore does not replace |
| Settings and the records of the last backup | They are in the preferences too |
| A report | Its receipt passes the gate. Its PDF is outside of what a restore replaces |
| The import of an old report | `ReportImportCommits` has no caller yet. The card that calls it must do that inside a gated write |
| A photo of the camera or of an import | Its record passes the gate, its file does not. See Not proven |

## Not proven
- A photo file can be written after the request. Its record is refused then, the app says that the photo is not stored, and the photo cleanup deletes the file later. T5-RESTORE-QUIET-PHOTOS makes the file and the record one write.
- No test ran on Android. The locks are plain Java classes.

## Order
It can start now. It changes no file of the app module and no file of another registered card, so it can run beside the camera, report and backup page cards.

## Drafting evidence
Runs of 2026-12-29 on the code of 7a260afc5, with the Kotlin 2.4.10 compiler and TestNG, without Gradle where not said.
- RED, the stub of A6: the 4 tests of `RequestRestoreTest` fail, each on an assertion.
- GREEN, the prototype: 38 tests of 8 classes of `core.application` pass, the 4 new ones included.
- Mutants: 17 of 17 fail a named test. One of them, a write that waits for the restore, ends in a time limit in one of the three tests that fail.
- One Gradle run of the `dod_command` on the prototype: exit code 0 after 645 s, 36 classes, 138 tests, 0 failed, 0 skipped.

## Size estimate
A prototype changes 104 lines by `git diff --numstat`, added/deleted: `ApplicationAssembly.kt` 28/7, `RestoreSwap.kt` 1/1, `RequestRestoreTest.kt` 67/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package passes.
