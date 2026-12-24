---
id: T5-BACKUP-ONE-RUN
title: One run at a time holds its password, and ends only after the password is overwritten and the process is let go
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/OneRun.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/OneRunTest.kt
  - specs/tasks/T5-BACKUP-ONE-RUN.md
plan_ref: plans/backup-page.md
sweep: "On 98fc4d52, BackupPasswordForm.take in BackupPassword.kt makes a RunPassword, and no code under android/app/src/main reads its characters or closes it."
requirements:
  - R1. WHILE a run has not ended, start shall return false, call none of the new blocks, and close the new password unless it is the one of the run.
  - R2. A run shall call begin at once, body inside work and keep, and end once.
  - R3. WHEN end is called, the password shall be closed and keep shall have returned. A new start shall be possible only after end returned.
  - R4. IF begin, work, keep or body throws, THEN the run shall still close the password, call end once and let a new run start.
  - R5. end shall get the result of body if body returned, and else a failure.
  - R6. body shall get the RunPassword of the start itself. OneRun shall make no copy of its characters.
  - R7. IF work throws before its block began, THEN the run shall end at once, and the block shall do nothing if it runs later. IF work throws after its block began, THEN only the block shall end the run.
forbid:
  - An Activity, a composable, a Context or a scope of a page in this file
  - A new dependency
non_goals:
  - "The backup, its phases and its state: T5-BACKUP-RUN"
  - "The thread behind work and the service behind keep: the card Composition of the plan and T5-BACKUP-SERVICE"
  - "An action that cancels a run, see section Decisions"
acceptance:
  - "A1 [R2][R3][R5][R6] OneRunTest, a run has the one array of its password, and ends after the array is overwritten and the process is let go - the list of all calls has its order. The password is open until keep returns. A start inside keep and inside end is refused, and one after end is accepted (dod)."
  - "A2 [R1] OneRunTest, a start beside a run closes its own password and not the one of the run - also if the second start brings the password of the run (dod)."
  - "A3 [R4][R5] OneRunTest, a run that fails at any point closes its password, ends once and lets a new one start - begin, work before and after its block, body, and keep before and after the body. After a body that returned, end gets the result (dod)."
  - "A4 [R4][R7] OneRunTest, a block that runs late, or after its work failed, ends the run once - a held block runs twice, once after a work that returned and once after a work that threw. The password stays open until the run ends (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and a OneRun whose start does nothing and returns true. All four tests fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*"
dod_exit: 0
dod_assert: OneRunTest passes - one run at a time, one array of the password that is overwritten before each end, and one end for each run. The other tests of the package pass. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a second run runs beside the first (A1, A2); the password of a refused start stays (A2); a refused start closes the password of the run (A2); the password stays after the run (A1, A3); the password is closed after the end (A1); no new start after a run (A1, A3); a new start before the end (A1); the end comes before keep returned (A1); a failure of keep hides the result (A3); a failure of body has no end (A3); a failure of keep ends the thread (A3); a failure of begin holds the run (A3); a thread that does not start holds the run (A3, A4); a failure after the block ends the run twice (A3, A4); a block runs after its run ended (A4); the password is closed before keep returns (A1); body gets another array (A1)
doc_sync: None after merge.
---

# T5-BACKUP-ONE-RUN

## Deliverable
The class `OneRun` in `feature/backup`. Nothing calls it yet.

## Why
Two backups must not run side by side. T5-BACKUP-PASSWORD left three points to the card of the run: no copy, a closed password after each end, and a closed password after a refused start.
`start` of a service does not nest. So a run must let its service go before the next run starts one, and this class owns that order.

## Decisions
- The order of an end is: `keep` returns, the password is overwritten, `end` runs, and a new start is possible.
- A second start with the password of the run itself leaves that password open. An overwritten password would encrypt a backup that nobody can open.
- Every way out closes the password, so this class calls `close` itself in place of `use`.
- Nothing cancels a run. `context/DESIGN.md` gives the state RUNNING no action, and no page owns the thread. The end of the process is the only cancel, and it takes the memory with it. A later card that adds a cancel gets the closed password from this class.
- `end` must not throw. T5-BACKUP-RUN gives it a block that does not.

## Not proven
- The tests run the blocks on the thread of the test. The held blocks of A2 and A4 stand for a thread that has not begun.
- `PBKDF2` in core makes copies of its own while it derives the key. That is outside of this card.

## Order
No card must merge before this one. T5-BACKUP-RUN waits for it.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle. The `dod_command` passed in Gradle only on the form before the last repair.
- RED, the stub of A5: 4 of 4 tests failed on an assertion.
- GREEN, the prototype: 4 of 4 passed.
- Mutants: 17 of 17 failed their named tests, and the unchanged control passed.

## Size estimate
A prototype changes 92 lines by `git diff --numstat`, added/deleted: `OneRun.kt` 39/0, `OneRunTest.kt` 53/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package passes.

## Attempt evidence
| Item | Proof in `OneRunTest` | Result |
|---|---|---|
| A1 | `a run has the one array of its password, and ends after the array is overwritten and the process is let go` | Pass |
| A2 | `a start beside a run closes its own password and not the one of the run`, and for two threads `a refused start on another thread overwrites nothing after a new run took the same password` | Pass |
| A3 | `a run that fails at any point closes its password, ends once and lets a new one start` | Pass |
| A4 | `a block that runs late, or after its work failed, ends the run once` | Pass |
| A5 | The `dod_command` on the test commit dbf50371, with the stub that A5 describes | Exit 1, 12 tests in the package, 4 failed: the four tests of `OneRunTest`, each on an assertion |

The four assertions of A5 (`java.lang.AssertionError`):
- A1: `expected [[begin, work, keep, body, let go false false, end 7 true false]] but found [[]]`.
- A2: `Expected value to be false.`
- A3: `Expected value to be true.`
- A4: `expected [[body]] but found [[]]`.

R3 decision 1 found a race: a refused start could overwrite its password after the run had ended and a new run had started with that same password. One lock now covers the admission, the refusal and the release.
The fifth test failed on the code before the lock (commit 146a7201, the `dod_command` exits 1, 1 of 13 tests failed): `expected [false] but found [true]`. The refused start overwrites an array of 16 million characters, so the test can end the first run in the middle of it.

Mutants, 18 in one Gradle run beside an unchanged copy that passed its 5 tests. Each one failed the tests that `hygiene` names for it:
- M1 a second run runs beside the first (A1, A2); M2 the password of a refused start stays (A2); M3 a refused start closes the password of the run (A2).
- M4 the password stays after the run (A1 to A4); M5 the password is closed after the end (A1); M6 no new start after a run (A1, A3); M7 a new start before the end (A1).
- M8 the end comes before `keep` returned (A1, A3); M9 a failure of `keep` hides the result (A3); M10 a failure of `body` has no end (A3, A4); M11 a failure of `keep` ends the thread (A3).
- M12 a failure of `begin` holds the run (A3); M13 a thread that does not start holds the run (A3, A4); M14 a failure after the block ends the run twice (A3, A4); M15 a block runs after its run ended (A4).
- M16 the password is closed before `keep` returns (A1); M17 `body` gets another array (A1).
- M18 the password of a refused start is overwritten outside of the lock (the fifth test).

After the RED run of A5, one local variable of three tests and the parameter of `isClosed` were renamed from `password` to `own`, because `scripts/check-secrets.ps1` read the old lines as secrets. The four tests did not change in another way.

M12 failed with the `OutOfMemoryError` of the test, which left `start`. The other 17 failed on an assertion.

The code has five guards: the admission of a run (M1, M18), the comparison with the password of the run (M2, M3), the flag in the block (M15), the flag in the catch (M14), and the catch around `keep` (M11).
The lock around the release alone has no test. It makes the change visible to the thread of the next start.

Three points differ from the prototype. A lock takes the place of the atomic reference. `finish` has no `finally` around `end`, because `end` must not throw. The documentation of `start` says that `end` gets a failure if `body` did not return.

Size by `git diff --numstat`, the card file not counted: 111 lines, `OneRun.kt` 45 and `OneRunTest.kt` 66. The budget is 120.
