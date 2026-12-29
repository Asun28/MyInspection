---
id: T5-RESTORE-RUN
title: The app has one restore run, which checks a backup that the user chose and keeps the answer for the page
status: todo
depends_on: [T5-RESTORE-FILES-REQUEST, T5-RESTORE-TEXTS]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestoreRun.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/restore/RestoreRunTest.kt
  - specs/tasks/T5-RESTORE-RUN.md
plan_ref: plans/backup-restore.md
sweep: "On 68646a165, DocumentAccess.openForRead is called only for a backup, by DocumentStore and ReportingDocument, and no name RestoreRun exists. OneRun, RunPassword and DocumentAccess are merged and stay as they are."
requirements:
  - R1. WHEN the user gives a backup and its password, the run shall open the document, give its bytes and the password to RestoreFiles.check, and close the document and the password in each case.
  - R2. WHILE the check runs, the state shall be Checking. WHEN the backup is good, the state shall be Ready with the CheckedBackup of core and the name of the backup.
  - R3. WHILE a backup is open, the run shall refuse another one, close the password of the refused one and change no state. It shall not close the password that the running check uses, also if the refused start names that same object.
  - R4. IF the backup cannot be used, THEN the state shall be Closed with its RestoreProblem, and it shall say if files of a backup stay in the app. That stays true until a cleanup has succeeded, also when the next document cannot be opened.
  - R5. IF the opening of the document gives null or throws, THEN the problem shall be SOURCE_UNAVAILABLE.
  - R6. IF the check throws, THEN the problem shall be UNEXPECTED and the run shall delete the unpacked files.
forbid:
  - A change to OneRun.kt, RunPassword.kt, DocumentAccess.kt, RestoreTexts.kt or a file of core
  - A change to context/DESIGN.md, to a frozen path or to core, a new dependency or a new permission
non_goals:
  - "The commit, the cancel and the end of the process: T5-RESTORE-COMMIT"
  - "The object in the composition, the threads and the resolver of Android: T5-RESTORE-COMPOSITION"
  - "A page: T5-RESTORE-PAGE-CHOOSE"
acceptance:
  - "A1 [R1][R2][R3] RestoreRunTest, a good backup waits for the user, and another one is refused with its password closed. While the check runs, a start with the same password object is refused, and that password stays open (dod)."
  - "A2 [R4][R5][R6] RestoreRunTest, each backup that is not good has its reason, and says if files stay. An empty document goes to core. After a failed cleanup a document that does not open still says that files stay (dod)."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test and the final signatures, and each check ends at once with UNEXPECTED. Both tests of RestoreRunTest fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.restore.*"
dod_exit: 0
dod_assert: Every test of the package feature.restore passes. With the test commit of A3 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a second backup is checked, the refused password stays open, the password of the running check is closed, the state does not say Checking, the document stays open, the name is lost (A1); only an IOException means no document, a missing document is UNEXPECTED, files that stay are not named, or not after a document that does not open, an empty document does not go to core, a failure deletes nothing, a failed deletion escapes, escapes only as an Error, or counts as done (A2)
doc_sync: None after merge.
---

# T5-RESTORE-RUN

## Deliverable
`RestoreRun.kt`: one object for the process, with `state` (`Closed`, `Checking`, `Ready`) and `check(uri, name, runPassword)`. No code makes it yet.

## Why
The check of a large backup takes minutes. So it belongs to the process and not to a page, as `BackupRun` does. A page reads the state again after a turn of the device.

## Decisions
- **The password lives in `RunPassword`.** `RestoreFiles.check` does not overwrite its array. `OneRun` does that at the end of each run, also after an exception. A refused check closes its password itself, but not the one of the check that runs. That is the rule of `OneRun`.
- **The parameter has the name `runPassword`.** `scripts/check-secrets.ps1` reads the shorter name as a secret.
- **Each exception while the document is opened means SOURCE_UNAVAILABLE.** A provider throws a SecurityException after the user removed the access, and others throw an IllegalArgumentException. The text names no cause.
- **An empty document goes to core.** Core answers NOT_SUPPORTED, because the file is shorter than the header of a backup. The user reads "This backup version or scope is not supported, or the file is not a backup", and that is true.
- **A document that does not open changes nothing in the staging folder.** So the state keeps what it said about files that stay.
- **An exception of the check means UNEXPECTED.** `RestoreFiles.check` turns the failures that it knows into answers, so the cause is not known here. A deletion that throws, also an Error, counts as files that stay, because the end of a run must not throw.
- **A check that could not run says nothing against the backup.** `NotChecked` gives NOT_CHECKED with the text "The app could not check the data in this backup. This device may be full" and the step `Try again`.
- **The live numbers in `Ready` are those of the check.** Core counts them with several reads and no transaction, so a write during the check can move one of them. The run keeps them as they are. T5-RESTORE-PAGE-CONFIRM shows them and says of which time they are.
- **The run deletes the files on the thread of the check,** because `OneRun` calls the end there. The check has ended then, so `clear` does not wait for its lock. A deletion of many photos does not stop the screen.
- **The state is not saved.** If Android ends the process, the next start empties the staging folder, and the user chooses the backup again.

## Not proven
- No test ran with a document of Android or with real threads.
- Nothing keeps the process alive while the user is in another app. T5-RESTORE-COMPOSITION decides about it.

## Order
It starts after T5-RESTORE-FILES-REQUEST, which has `clear`, and after T5-RESTORE-TEXTS. It does not need T5-BACKUP-ANDROID-DOCUMENT, because it uses the interface only. T5-RESTORE-COMMIT changes the same two files after it.

## Drafting evidence
Runs of 2026-12-30 on fbbad9a6f, the master with T5-RESTORE-FILES, with the prototype of T5-RESTORE-FILES-REQUEST, with the Kotlin 2.4.10 compiler and TestNG, without Gradle where not said.
- RED, the stub of A3: both tests fail, each on an assertion.
- GREEN, the prototype: 2 of 2 tests of `RestoreRunTest` pass, and the 2 tests of `RestoreTextsTest` too.
- Mutants: `ev/mutants.txt` of the draft holds the results.
- Gradle, the `dod_command` on the tree with the prototype of T5-RESTORE-COMMIT, which holds both tests of this card: `ev/gradle-summary.txt` of the draft holds the result.

## Size estimate
A prototype changes 90 lines by `git diff --numstat`, added/deleted: `RestoreRun.kt` 40/0, `RestoreRunTest.kt` 50/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package `feature.restore` passes.

## Attempt evidence
RED is the test commit 8de4fe035. GREEN is 7a271bd6c. The base is f086c50ab.
| Item | Proof | Result |
|---|---|---|
| A1 | RestoreRunTest, "a good backup waits for the user, and another one is refused with its password closed" | RED fails on an assertion, GREEN passes. 10 mutants fail it |
| A2 | RestoreRunTest, "each backup that is not good has its reason, and says if files stay" | RED fails on an assertion, GREEN passes. 10 mutants fail it |
| A3 | The `dod_command` on 8de4fe035 | Exit 1: 4 tests, 2 failed, both tests of RestoreRunTest on an assertion |
| DoD | The `dod_command` on 7a271bd6c | Exit 0: 4 tests in 2 classes, 0 failed, 0 skipped |

After RED, 7a271bd6c renamed three names in the test, because `scripts/check-secrets.ps1` read them as a secret. The stub with the renamed test fails the same two assertions, in a run without Gradle.

The run differs from the prototype in one point. A document that fails at its close does not change the answer of core. With `use`, a good backup would end as UNEXPECTED, against R2.

Guard sweep, each loosened form alone against RestoreRunTest, without Gradle:
- The refusal (A1): a second backup is checked, the refused password stays open, the password of the running check is closed, the run does not keep that password. All fail.
- The state (A1): it does not say Checking, the name is lost, Ready holds a copy of the object of core. All fail.
- The document (A1): it stays open, a failed close is the answer, it is opened before the work of the run begins. All fail.
- No document (A2): only an IOException counts, the problem is UNEXPECTED, files that stay are not named, an empty document does not go to core. All fail.
- Files that stay (A2): not named after a refusal, not named after an unusable database. Both fail.
- The deletion after an exception (A2): none, its exception escapes, only its Error escapes, a failed one counts as done. All fail.

Verify skills: the section Coverage of verify-main-screen and of verify-schedule names no file under `feature/restore/`, so no device run belongs to this card.
