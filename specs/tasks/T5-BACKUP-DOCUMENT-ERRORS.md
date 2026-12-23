---
id: T5-BACKUP-DOCUMENT-ERRORS
title: documentFailure gives each exception of a document provider a reason, by its system error before its text
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/export/backup/DocumentAccess.kt
  - android/app/src/test/kotlin/nz/myinspection/app/export/backup/DocumentAccessTest.kt
  - specs/tasks/T5-BACKUP-DOCUMENT-ERRORS.md
plan_ref: plans/backup-restore.md
requirements:
  - R1. IF an exception or one of its causes holds a system error, THEN documentFailure shall use the name of the first such error and no message, also if Android has no name for its number.
  - R2. IF no exception of the chain holds a system error, THEN documentFailure shall use the first message that is the full text of a known system error, or only ENOSPC, EDQUOT, EACCES or EPERM, also after "Remote error".
  - R3. documentFailure shall return FULL for ENOSPC or EDQUOT, else ACCESS_DENIED for EACCES, EPERM or a SecurityException in the chain, else UNAVAILABLE.
forbid:
  - A new dependency, a permission or a log line
  - A search for the name of an error inside a longer message
non_goals:
  - "The calls that use this reason, and NOT_EMPTY: T5-BACKUP-DOCUMENT-STORE"
  - "The text for the user: the Backup page of plans/backup-restore.md"
  - "A reason of its own for another system error, for example EROFS of a write-protected drive. It gives UNAVAILABLE."
acceptance:
  - "A1 [R1][R3] DocumentAccessTest - ENOSPC and EDQUOT as the system error of a cause give FULL, and EACCES and EPERM give ACCESS_DENIED. EIO and an unknown system error give UNAVAILABLE also under two messages that name ENOSPC (dod)."
  - "A2 [R2][R3] DocumentAccessTest - the text of ENOSPC gives FULL alone, after a path, in a cause, as the bare name and in a remote error. The word ERROR above it does not hide it, alone or as write failed: ERROR (Unknown). A SecurityException, one as a cause and the text of EACCES give ACCESS_DENIED (dod)."
  - "A3 [R2][R3] DocumentAccessTest - UNAVAILABLE comes from the file names ENOSPC.mibk, ENOSPC (1).mibk, EACCES (1).mibk and write failed: ENOSPC (1).mibk, from ENOENT after such a name, from EIO, from no message and from an IllegalStateException (dod)."
  - "A4 [R1] The default of errorName reads ErrnoException.errno through OsConstants.errnoName, and a number without a name gives unknown and not null (reviewer-verified against the diff)."
  - "A5 RED first - the test commit holds a documentFailure that always returns FULL. The DoD exits 1, and the three tests of DocumentAccessTest fail on their assertions. Attempt evidence holds the exit code and the failed tests."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.export.backup.DocumentAccessTest"
dod_exit: 0
dod_assert: DocumentAccessTest passes - a system error decides before a message, a message counts only if it is the text or the name of an error, and none of the tested file names counts. With the stub of A5 it exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a message counts before the system error (A1); only the outer exception counts (A1); a message that contains an error name counts (A3); a file name after the text of an error counts (A3); the bare name of an error is not seen (A2); each word that begins with E is the name of an error, alone or in the text of one (A2, two mutants); the name in a remote error is not seen (A2); a text with a path before it is not seen (A2); EACCES, EPERM or EDQUOT is UNAVAILABLE (A1, three mutants); a SecurityException is UNAVAILABLE (A2); ENOSPC is UNAVAILABLE (A1)
doc_sync: None after merge.
---

# T5-BACKUP-DOCUMENT-ERRORS

## Deliverable
`DocumentAccess` is the port for the calls on a document that the user chose with the system picker. `DocumentFailure` names why a provider failed.
`documentFailure(thrown, errorName)` finds that reason in an exception.
New: `DocumentAccess.kt` with these three, and `DocumentAccessTest`.

## Why
A provider can throw any exception. The user needs another recovery for a full drive than for a refused access.
The exceptions of Android reach the app in two forms. In the same process, an IOException has an `ErrnoException` as its cause, and its field `errno` is exact.
Through another process only the class and the message arrive, and the message can hold the name of the file. So the message counts only if all of it is the text of an error.

## Design notes
- The text has the form of `ErrnoException.getMessage()`: `write failed: ENOSPC (No space left on device)`. `FileNotFoundException` puts the path before it.
- The text of an error counts only with a name from the list in the code. An invented name does not hide the real error below it.
- Only four bare names count, because another word such as `ERROR` can stand above the real error.
  An exception whose whole message is the file name `ENOSPC` would read as a full drive. The app gives its documents a longer name.
- A provider that writes through a pipe reports its error with `closeWithError(message)`. Android then throws an IOException with the text `Remote error: ` and that message.
- EDQUOT means that the quota of the user is used up. For the user this is a full drive.
- ACCESS_DENIED does not say that the user removed a permission. A provider refuses for other reasons too, and the app cannot tell them apart.
- A provider without a stream gives no exception. T5-BACKUP-DOCUMENT-STORE handles it.

## Not proven
The class `ErrnoException` of android.jar throws in a JVM test, so the test uses its own class for a system error. The default of `errorName` is one line that a reviewer reads.
In a scratch run a stand-in class with the same name and field gave the right reasons through that line. The number 99999, which has no name, was one of them. The device evidence comes with the Backup page cards of the plan.

## Drafting evidence
Runs of 2026-12-24 on the prototype of 059d8eae: the Kotlin 2.4.10 compiler and TestNG on compiled classes, without Gradle. The `dod_command` was not run.
- RED, the stub of A5: 3 of 3 tests failed on their assertions.
- GREEN, the prototype: 3 of 3 passed.
- Mutants: 14 of 14 failed a named test.

## Size estimate
A prototype changes 78 lines by `git diff --numstat`, all added: `DocumentAccess.kt` 43, `DocumentAccessTest.kt` 35.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the class passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `DocumentAccessTest`: `the first system error of the chain decides, whatever the messages say` | Pass. It also checks that EIO above ENOSPC gives UNAVAILABLE. |
| A2 | `DocumentAccessTest`: `without a system error the text of one or a refused access decides` | Pass. It also checks the bare names EDQUOT, EACCES and EPERM, and that the bare name EIO does not hide ENOSPC below it. |
| A3 | `DocumentAccessTest`: `a file name with the text of an error and each other failure are UNAVAILABLE` | Pass. It also checks three more file names, and that the text of EIO above ENOSPC decides. |
| A4 | The diff: the default of `errorName` in `DocumentAccess.kt` | For the reviewer. No test runs this line with an `ErrnoException`. |
| A5 | The `dod_command` on the test commit 0c3e5eb9, whose `documentFailure` always returns FULL | Exit 1, 3 tests, 3 failed on an assertion: `EACCES expected [ACCESS_DENIED] but found [FULL]` (A1), `SecurityException: no access expected [ACCESS_DENIED] but found [FULL]` (A2) and `ENOSPC.mibk expected [UNAVAILABLE] but found [FULL]` (A3). |

Mutants, 22 in one Gradle run with two unchanged copies that passed. Each one failed the test of its item:
- A1: a message counts before the system error; only the outer exception counts; the last error of the chain counts before the first; EACCES, EPERM, EDQUOT or ENOSPC is UNAVAILABLE (four mutants).
- A2: the bare name is not seen; each word that begins with E is a name, alone or in the text of an error; each known name counts alone; the name in a remote error is not seen; a path before the text is not seen; the bare name EDQUOT or EPERM is not seen (two mutants); a SecurityException is UNAVAILABLE, or counts only as the outer exception.
- A3: a message that contains an error counts; more text after the text of an error counts; a digit after the parenthesis counts; a second pair of parentheses counts; more words before `failed` count.

Changed lines by `git diff --numstat`: 86, all added (`DocumentAccess.kt` 45, `DocumentAccessTest.kt` 41). The budget is 120.
