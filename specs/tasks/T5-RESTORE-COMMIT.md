---
id: T5-RESTORE-COMMIT
title: The user commits or cancels a checked backup, and the process ends as soon as the request can stand
status: todo
depends_on: [T5-RESTORE-RUN, T5-RESTORE-CANCEL-READ, T5-RESTORE-QUIET-PHOTOS]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestoreRun.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/restore/RestoreRunTest.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/ApplicationAssembly.kt
  - specs/tasks/T5-RESTORE-COMMIT.md
plan_ref: plans/backup-restore.md
sweep: "On cfd35fbc0, only RestoreRunTest makes a RestoreRun, and no code calls RestoreFiles.request or RestoreFiles.clear but RestoreRun."
requirements:
  - R1. WHEN the user commits a backup that is ready, the run shall ask for the restore of the CheckedBackup that the state Ready holds. It shall ask once, on a thread of its own, with the state Committing.
  - R2. IF the request can stand (STANDS, EARLIER_RESTORE or an exception), THEN the run shall call `endProcess`, which has the type `() -> Nothing`, outside of each catch of its own. The state shall stay Committing, with no RestoreProblem and no text that the data is unchanged.
  - R3. IF the request does not stand, THEN the backup shall be Ready again with the reason, and the user can commit again without the password.
  - R4. WHEN the user cancels a check, the check shall end without waiting for the provider of the document, also while an open, a read or a close of it runs. A late answer of the provider shall change nothing. Without a cancel, a document that does not close shall change no answer, as T5-RESTORE-RUN has it.
  - R5. WHEN the user cancels a check or a backup that is ready, the run shall delete the unpacked files off the main thread, and the state shall be Closed with no problem. It shall say if files stay. No other check can start before the cancelled one has closed its document and ended. The look at the state and its change shall be one step under one lock, so that this holds also if the check ends at the same moment.
  - R6. WHILE the app asks for the restore, a cancel, a check and a second commit shall change nothing.
forbid:
  - A change to OneRun.kt, RestoreTexts.kt or a file of core, except one sentence in the comment of requestRestore in ApplicationAssembly.kt
  - A change to context/DESIGN.md or to a frozen path, a new dependency or a new permission
non_goals:
  - "How Android ends the process and opens the app again: T5-RESTORE-COMPOSITION"
  - "The typed word and the button: T5-RESTORE-PAGE-CONFIRM"
  - "The result after the restart: T5-RESTORE-END"
acceptance:
  - "A1 [R1][R2][R6] RestoreRunTest, a request that can stand ends the process, and the page never says that the data is unchanged. Its cases are STANDS, EARLIER_RESTORE, an Error and an Exception of the request. The end of the process throws in the test, and that Error leaves the block that `work` got, so no catch of the run holds it (dod)."
  - "A2 [R3] RestoreRunTest, after a request that does not stand the backup stays ready with the reason, and the user can ask again (dod)."
  - "A3 [R4][R5] RestoreRunTest, a cancel stops a check at its next read, deletes the data and leaves no problem, and a cancel ends a check also while the provider does not answer. In the second test an open, a read and a close hang on a real thread. The state gets to Closed, the files are deleted, a second check works, and the late answer of the first changes nothing. In the first test a check that starts during the deletion after a cancel is refused, and the state is still Cancelling then (dod)."
  - "A4 [R5] RestoreRunTest, a cancel that meets the end of a check deletes the backup, whichever comes first. The test holds the lock until the cancel waits for it, lets the check end, and then lets the cancel go on. No case depends on a time (dod)."
  - "A5 The question that CancellableDocument gets reads the state under the lock under which a cancel writes it. The comment of requestRestore says that a save of a photo that begins during a request gets Unavailable and leaves no file (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and the final signatures, and the commit and the cancel do nothing. The five new tests fail. Four fail on an assertion, and the one of A4 fails there or at its limit."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.restore.*"
dod_exit: 0
dod_assert: Every test of the package feature.restore passes. With the test commit of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a request that throws is a problem or only an Exception ends the process, STANDS or EARLIER_RESTORE does not end it, the run catches the end of the process, the state says Ready while the app asks, the request runs on the thread of the caller, it names another backup, or a cancel changes the state during it (A1); a refused request closes the backup or loses its reason (A2); a cancel stops no read, the document is read on the thread of the check, a failed close changes the answer, a cancelled check becomes ready or shows a problem, a cancel deletes nothing, deletes on the thread of the caller, hides files that stay, or opens the run before its check has ended, and an Error of the provider counts as a missing document (A3 and the test of T5-RESTORE-RUN); a cancel looks at the state before it has the lock, or takes none (A4)
doc_sync: None after merge.
---

# T5-RESTORE-COMMIT

## Deliverable
`RestoreRun` gets `commit()`, `cancel()`, the states `Committing` and `Cancelling`, and `Ready.problem`. Its constructor gets `work`, which runs a block on a thread, and `endProcess`.

One sentence in the comment of `ApplicationAssembly.requestRestore` is wrong since T5-RESTORE-QUIET-PHOTOS: "A photo that is stored just then gets no record." This card corrects it, because the caller of that function starts here.

## Why the process ends
After the request stands, the next start replaces the database and the photos. A write after that point would be lost without a word. T5-RESTORE-QUIET-WRITES keeps the writes closed, and this card ends the process.

## The end of the process
`endProcess` never returns. T5-RESTORE-COMPOSITION has to give this:

```kotlin
private fun endProcess(): Nothing {
    Process.killProcess(Process.myPid())
    Runtime.getRuntime().halt(10)
    error("the process did not end")
}
```

- `Process.killProcess` sends SIGKILL to the own process. The kernel ends the process then. No code of the app can catch that signal, and no hook runs. Android ends an app in the same way after a crash (`RuntimeInit.KillApplicationHandler`: `Process.killProcess`, then `System.exit`).
- `Runtime.halt` is the second way, and it runs no shutdown hook of Java. It is not the first way: on Android it goes to `nativeExit`, and that native code is not in the sources that this draft could read.
- The last line gives the type `Nothing`. IF both calls return, THEN the exception leaves the block of `work`. `work` is `Thread(block, "restore").start()` and has no catch, so the exception reaches the top of the thread, and there Android ends the app as after a crash.
- **A process that still lives for a moment cannot harm the data**, because after such a request core keeps the gate of the writes and the photo files closed until the process is gone.

## Decisions
- **A request that throws ends the process too.** Nobody knows then if the request stands. The line "Your data on this device is unchanged" could be false, so no text appears. The next start finds out: it does the restore, or it opens the app with the old data.
- **An interrupt counts as such an exception.** `requestRestore` throws it for an interrupt while it waits, and also for one inside the request. The caller cannot tell the two apart, so the process ends for both. The app never causes one: `cancel` sets a state and interrupts no thread, and it changes nothing while the app asks.
- **EARLIER_RESTORE ends the process.** An earlier request waits for the next start, and the writes of the app are closed.
- **No request follows an end.** The state stays Committing, and core gives each later request the same end (T5-RESTORE-FILES-REQUEST).
- **A cancel is a state.** The check reads its document through `CancellableDocument` (T5-RESTORE-CANCEL-READ), which looks at that state at least once every 100 ms. So the check ends also while the provider is silent. That has to come first, because `RestoreFiles.clear` waits for the check that runs. The clear follows on the thread of the check, after its end. The check of the database that follows the last read runs to its end, and its files are deleted then.
- **A cancel is final for its check.** `CancellableDocument` asks for the cancel until its reader has closed it. The state goes from Cancelling to Closed in `end`, which `OneRun` calls after the body and so after the close. While the state is Cancelling, `check`, `commit` and a second `cancel` change nothing. So the shared state is always the one of the check that asks, and a second check cannot switch the first reader back to waiting.
- **The question reads the state under the lock** under which `cancel` writes it. The reader is another thread, and so it sees the cancel at its next look.
- **An Error of the provider** is no missing document. It comes through `CancellableDocument`, and the run ends with UNEXPECTED. `OneRun` closes the password, and the run deletes the files. After a cancel there is no problem to show, and the files are deleted too.
- **A close never changes the answer.** The run keeps `finally { runCatching { it.close() } }` of T5-RESTORE-RUN. After a cancel `CancellableDocument.close` does not wait, and a cancel during the close ends that wait with an IOException. Both stay inside `runCatching`. The state is Cancelling then, so the end of the check deletes the files of a good backup too, and once.
- **A cancel and the end of a check can meet.** Both look at the state and change it in one step under one lock. If the cancel comes first, the end of the check deletes the files. If the check ends first, the cancel finds the state Ready and deletes them itself.
- **A failed deletion is no problem of the restore.** The state says `filesStay`, and the next start tries again.

## Not proven
- No test ends a process. In the test `endProcess` throws an Error of its own. T5-RESTORE-PAGE-CONFIRM shows the real end on the emulator.
- Only the tests of A3 and A4 use a second thread.
- A call that the provider never answers keeps the thread of the document until the process ends (T5-RESTORE-CANCEL-READ, "Not proven").

## Order
It starts after T5-RESTORE-RUN, because both change the same two files, and after T5-RESTORE-CANCEL-READ, which it uses. T5-RESTORE-COMPOSITION and T5-RESTORE-PAGE-CONFIRM need it.

## Drafting evidence
Runs of 2026-12-30 on cfd35fbc0, the master with T5-RESTORE-RUN and T5-RESTORE-CANCEL-READ, with the Kotlin 2.4.10 compiler and TestNG, without Gradle where not said.
- RED, the stub of A6: the five new tests of `RestoreRunTest` fail and the two older ones pass. Four fail on an assertion. The test of A4 waits for the lock, which the stub never takes, and fails at its limit (`ev/red.txt`).
- GREEN, the prototype with the restore cards after it: 7 of 7 tests of `RestoreRunTest` pass, and 40 tests of 10 other classes (`ev/green.txt`).
- Mutants: 23 of 23 and the stub fail a named test (`ev/mutants.txt`).
- Gradle, the DoD command, on an earlier form of the prototype on fbbad9a6f: exit code 0 after 155 s, with 11 tests in 3 classes of the package (`ev/gradle-summary.txt`).
- `Runtime.java`, `Process.java` and `RuntimeInit.java` were read in the Android sources of API 37.0.

## Size estimate
A prototype changes 106 lines by `git diff --numstat`, added/deleted: `RestoreRun.kt` 36/6, `RestoreRunTest.kt` 59/3, `ApplicationAssembly.kt` 1/1.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package `feature.restore` passes.

## Attempt evidence
RED is the test commit 005347d4d on b3d8dab09. GREEN is 0581e1ca7, which holds the master 22a7ad4d8. The change has 115 lines: 47 in the class, 66 in the test and 2 in the comment.
| Item | Proof | Result |
|---|---|---|
| A1 | RestoreRunTest, "a request that can stand ends the process, and the page never says that the data is unchanged" | RED fails on an assertion, GREEN passes |
| A2 | RestoreRunTest, "after a request that does not stand the backup stays ready with the reason, and the user can ask again" | RED fails on an assertion, GREEN passes |
| A3 | RestoreRunTest, "a cancel stops a check at its next read, deletes the data and leaves no problem" and "a cancel ends a check also while the provider does not answer, and its late answer changes nothing" | RED fails on an assertion in both, GREEN passes |
| A4 | RestoreRunTest, "a cancel that meets the end of a check deletes the backup, whichever comes first" | RED fails on an assertion, GREEN passes |
| A5 | Read in the diff: `isCancelled` and `change` are both `@Synchronized`, and `cancel` writes the state through `change`. The comment of `requestRestore` has the sentence | For the reviewer |
| A6 | The `dod_command` on 005347d4d | Exit 1: 11 tests in 3 classes, 5 failed, the five new ones, each on an assertion |
| DoD | The `dod_command` on 0581e1ca7 | Exit 0: 11 tests in 3 classes, 0 failed, 0 skipped |

The change differs from the prototype in these points:
- `check` and `commit` also look at the state and change it in one step under the lock. If `OneRun` refuses the start, because the last check has not quite ended, the state goes back to the one before.
- The wait of the A4 test also ends if the cancel ends without a wait. Before, wrong code ran into the limit, and the thread that stayed changed the result of another test.
- The run catches what a request throws, so an assertion inside the request of the A1 test was lost. The test now keeps what it saw in its list of calls.
- A cancel of a ready backup says if files stay. No test of the prototype failed without that.

Guard sweep and mutants, each alone against RestoreRunTest, without Gradle: 38 of 38 fail a named test.
- A1: a request that throws is a problem, only an Exception or only an Error ends the process, STANDS or EARLIER_RESTORE does not end it, the run catches the end of the process inside or outside of the request, the state is Ready while the app asks, the request runs on the thread of the caller, it names an equal copy, a cancel, a check or a second commit acts during it.
- A2: a refused request closes the backup, loses its reason, or closes it with the reason.
- A3: the document is read on the thread of the check, the question always says no, a failed close is the answer, a cancelled check is ready or shows a problem, the end of the check or the cancel of a ready backup deletes nothing or hides files, that cancel deletes on the thread of the caller or does nothing, the run opens before the deletion ended or at the cancel, a cancel acts in each state, an Error of the provider is a missing document, only an IOException is one.
- A4: a cancel looks at the state before it has the lock, `change` looks before it, or nothing takes it.
- R5: a refused start stays in Checking, forgets that files stay, or each start goes back.
- equivalent for the tests: `isCancelled` without its lock. The state is a snapshot state of Compose, and the reader sees the cancel at a later look too. A5 is read in the diff for this.

The test class ran 30 times in new processes, three at a time, beside the mutants and the builds of other lanes: 30 of 30 passed.

No verify skill covers the three files. Section Coverage of verify-main-screen and of verify-schedule names neither a file of `feature/restore` nor `ApplicationAssembly.kt`.
