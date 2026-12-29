---
id: T5-RESTORE-QUIET-WRITES
title: The app asks for a restore only after its own writes have ended, and it writes on if the request does not stand
status: todo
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

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `RequestRestoreTest`: `a restore waits for a write that runs, and until then its own steps and other writes go on` | Pass. M1 to M4 and G1 fail it. |
| A2 | `RequestRestoreTest`: `a restore waits for the photo cleanup that runs, and no step of that cleanup waits for the restore` | Pass. M1, M4 to M6 and G1 fail it. |
| A3 | `RequestRestoreTest`: `during a request nothing writes, and only after a request that does not stand the app writes on` | Pass. M1, M4, M7 to M15, M17 and G1 fail it. |
| A4 | `RequestRestoreTest`: `while something writes for too long nothing is asked, and the app writes on` | Pass. M1, M6, M15, M16 and G1 to G3 fail it. |
| A5 | The `dod_command` on 98da03845, which has the implementation 6140af00c and the last form of the test | Exit 0, 138 tests, 0 failed, 0 skipped. The diff changes no earlier test. |
| A6 | The `dod_command` on the test commit ed04919f6 | Exit 1, 138 tests, 4 failed: the four tests of `RequestRestoreTest`, each on an assertion. |

The messages of the RED run (`java.lang.AssertionError`):
- A1: `expected [[Done(value=another write), own step, request]] but found [[request, Done(value=another write), own step]]`
- A2: `expected [[Closed, delete, request]] but found [[request, Done(value=a step in the database), delete]]`
- A3: `during the request expected [(Closed, RETRY)] but found [(Done(value=written), SUCCESS)]`
- A4: `a write runs expected [null] but found [STANDS]`

Mutants of `ApplicationAssembly.kt`, each compiled alone with the Kotlin 2.4.10 compiler, without Gradle. The control passed its 4 tests.
- M1 a write holds no lock; M2 a write is refused while the restore only waits; M3 no wait for a write; M4 a write waits for the restore.
- M5 no wait for the cleanup; M6 the cleanup is not looked at.
- M7 LOW_STORAGE closes the gate; M8 NOT_ASKED closes it; M9 STANDS reopens it; M10 EARLIER_RESTORE reopens it; M11 an error reopens it.
- M12 the photo files are free after the end; M13 they are held after a refusal; M14 the gate is open after the end; M15 the write lock is kept.
- M16 the gate stays closed after the time limit; M17 a retired assembly writes.
- G1 a write keeps its read lock; G2 the write lock is kept after the time limit of the photo files; G3 the wait for the photo files gets the whole limit again and not the rest of it. The `hygiene` line does not name these three.

G3 passed the tests of the first candidate. So 98da03845 adds a case to the test of A4: a write takes 3 of the 4 seconds of the limit, then the photo files stay in use. The answer is null before 6 seconds are over; G3 ends after 7. This case measures time, and it has a margin of 2 seconds.
M1 to M5, M7 to M15, M17 and G1 ran against the first form of the test, which the last form only extends. The control, M6, M16, G2 and G3 ran against the last form.

One more mutant passes all four tests:
- A refused write keeps its read lock after the gate is closed for good. `equivalent:` after an end the photo files stay held, so a later request gets null with and without it. Only `retire()` alone could show it, and no code of the app calls that.

An interrupt of the waiting thread, seen in a probe that is not committed: during the wait for a write and during the wait for the photo files, `requestRestore` throws `InterruptedException` and does not call the request. Both locks are free, and the next write and the next request run. An interrupt inside the request counts as an error, so the gate stays closed.

The threads: `RequestRestoreTest` passed 26 times in 26 new processes beside other builds, and its first form 37 times. After each test it waits for the end of each thread that it started, and fails if one is left.

Size by `git diff --numstat`, the card file not counted: 111 lines, `ApplicationAssembly.kt` 28/7, `RestoreSwap.kt` 1/1, `RequestRestoreTest.kt` 74/0.
