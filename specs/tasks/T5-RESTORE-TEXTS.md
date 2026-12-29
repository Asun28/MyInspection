---
id: T5-RESTORE-TEXTS
title: Each way that a restore can fail has its own text and one next step
status: todo
depends_on: [T5-RESTORE-UNPACK, T5-RESTORE-SWAP]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestoreTexts.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/restore/RestoreTextsTest.kt
  - specs/tasks/T5-RESTORE-TEXTS.md
plan_ref: plans/backup-restore.md
sweep: "On 501355919, no main code of the app module names RestoreRefusal, DatabaseCheck or RestoreRequest, and the package feature.restore does not exist. RestoreRefusal has 8 values, DatabaseCheck 4 results and RestoreRequest 4 answers."
requirements:
  - R1. Each RestoreRefusal, each DatabaseCheck that the app cannot use, and each answer of a request that does not stand shall have one RestoreProblem with a text and one next step.
  - R2. IF the unpack answers PASSWORD_NOT_ACCEPTED, THEN the text shall name both causes, a wrong password and a damaged file.
  - R3. IF the version, the scope or the schema of a backup is not supported, THEN the text shall begin with the text of context/DESIGN.md for that case, and the next step shall be another backup. DatabaseCheck.Incomplete is a combined answer: a schema that does not match, damage, or photos that do not fit. So its text begins with the same words and names no cause as proven.
  - R4. IF nothing was asked because the app still wrote, THEN the text shall say that and ask the user to wait.
  - R5. The app shall have one text for files of a backup that could not be deleted. It shall say that the next start tries again.
  - R6. No text shall name a cause that the app did not find. IF a cause is only possible, THEN the text shall say "may".
forbid:
  - A page, a run of a restore or a call of the restore code of core
  - A change to context/DESIGN.md, to a frozen path or to core, a new dependency or a new permission
non_goals:
  - "The texts for the end of a restore after the restart: T5-RESTORE-END"
  - "The numbers of the backup, the required free space and the typed word: T5-RESTORE-PAGE-CONFIRM"
  - "The warning on the screen Records are closed: T5-RECORDS-CLOSED-WARNING"
  - "What a request that throws shows: T5-RESTORE-COMMIT. It has no RestoreProblem and not the line that the data is unchanged"
acceptance:
  - "A1 [R1][R2][R3][R4][R5][R6] RestoreTextsTest, each problem has its own text and one next step (dod)."
  - "A2 [R1] RestoreTextsTest, each answer of the unpack, the check and the request has its problem, and a good one has none (dod)."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and a stub: each refusal and each bad check is UNEXPECTED, and one text is empty. A1 and A2 fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.restore.*"
dod_exit: 0
dod_assert: Every test of the package feature.restore passes. With the test commit of A3 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a wrong password asks for a file or names one cause, a newer app has the plain text or is said to be proven, refused data names one cause, a damaged file is tried again, the files are said to be gone (A1); two results of the check are exchanged, good data has a problem, no answer is NOT_ASKED, EARLIER_RESTORE is a problem, LOW_STORAGE and NOT_ASKED are exchanged (A2)
doc_sync: None after merge.
---

# T5-RESTORE-TEXTS

## Deliverable
`RestoreTexts.kt`: `RestoreStep`, `RestoreProblem` with the text and the next step of each, and the three functions that give the problem of an answer of core. No screen shows them yet. T5-RESTORE-RUN and the Restore page use them.

## Texts
The words marked "design" are in `context/DESIGN.md`. All others are new. They were decided on 2026-12-29 in the orchestrating session, under a delegation of the owner. IF the owner changes a word later, THEN a small card changes `RestoreTexts.kt`.

| When | Text | Next step |
|---|---|---|
| The password is wrong, or the head of the file was changed | The app could not open this backup. The password is wrong or the file is damaged | Enter the password again |
| The archive is damaged | This backup file is damaged or not complete | Choose another backup (design) |
| It holds one property only | This backup version or scope is not supported (design). It does not hold all app data | Choose another backup (design) |
| Unknown format, or no backup | This backup version or scope is not supported (design), or the file is not a backup | Choose another backup (design) |
| The version number of its database is too high for this app | This backup version or scope is not supported (design). A newer version of the app may have made it. Update the app or choose another backup | Choose another backup (design) |
| More files than a restore can take | This backup holds more files than the app can restore | Choose another backup |
| Its database is damaged, has another schema or does not fit its photos | This backup version or scope is not supported (design), or its data did not pass the check | Choose another backup (design) |
| Too little free space | This device does not have enough free space for the restore. Free up space first | Try again |
| The provider fails | Backup provider unavailable (design) | Try again (design) |
| A write to this device fails | The app could not store the data of the backup on this device | Try again |
| The check itself could not run | The app could not check the data in this backup. This device may be full | Try again |
| Something in the app still wrote after the time limit | The app is still working on your data, for example on a backup. Wait until that is finished | Try again |
| The request failed and does not stand | The app could not prepare the restore | Try again |
| An error that no code expects | The restore stopped because of an unexpected error | Try again |
| Beside each problem. Never after a request that throws, see Decisions | Your data on this device is unchanged | |
| Files could not be deleted | Private files of a backup may still be in the app. The app tries to delete them when it starts again | |

## Decisions
- **The text stands beside its next step in one list.** So a new problem cannot be added without both.
- **A refusal has a problem of the same name.** A2 fails if core gets a new refusal without a text.
- **"This device may be full"** follows the text of the backup for the same kind of failure, `DATA_NOT_READ`. The app does not know the cause, so it says "may".
- **Two answers of the database check prove no cause.** `Incomplete` also stands for a schema that does not match. `NewerApp` comes from the version number, which core reads before it checks the database, so damage can give it too. Both texts say this with "or" and "may".
- **`EARLIER_RESTORE` is no problem.** An earlier request stands, so the caller ends the process as after `STANDS`.
- **`UNEXPECTED` is for an error before the request.** Until then the app only read the backup and wrote into its own staging folder, so the data is unchanged. IF the request itself throws, THEN nobody knows whether the restore stands. T5-RESTORE-COMMIT ends the process then and shows no problem.

## Not proven
- No screen reader and no phone showed these texts.

## Order
It can start now. Both files are new, so it shares no file with another card.

## Drafting evidence
Runs of 2026-12-29 on the code of 8c152725c, with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle where not said.
- RED, the stub of A3: both tests fail, each on an assertion.
- GREEN, the prototype: the 2 tests pass.
- Mutants: 15 of 15 fail a named test.
- One Gradle run on a tree with the files of this card and of T5-RECORDS-CLOSED-WARNING, with the filters of both cards: exit code 0, and the 2 tests of this card passed. Three texts and their lines in the test changed after that run. Gradle did not run again.

## Size estimate
A prototype changes 94 lines by `git diff --numstat`, added/deleted: `RestoreTexts.kt` 57/0, `RestoreTextsTest.kt` 37/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package passes.

## Attempt evidence
Runs of 2026-12-29 (UTC). The test commit is 5abe1009a, the code commit 66e8e895e, both on the base a892aabae. The branch then took in master ef0914524, which changes no file of this card.

| Item | Proof | Result |
|---|---|---|
| A1 | `RestoreTextsTest`, each problem has its own text and one next step | pass |
| A2 | `RestoreTextsTest`, each answer of the unpack, the check and the request has its problem, and a good one has none | pass |
| A3 | the `dod_command` on 5abe1009a | exit code 1; 2 tests, 2 failed, each on an assertion, see below |
| dod | the `dod_command` on 66e8e895e | exit code 0; 2 tests in 1 class, 0 failed, 0 skipped |

The two failures of A3:
- A1: the text of `DAMAGED` is empty, and the test expects `This backup file is damaged or not complete`.
- A2: expected the names of the 8 refusals, found `UNEXPECTED` 8 times.

A script compared the 16 rows of the table Texts with `RestoreTexts.kt`: all texts and next steps are equal. Each of the four phrases marked "design" is in `context/DESIGN.md`.

Mutants of `RestoreTexts.kt` in one Gradle run on 66e8e895e. The unchanged copy passed, and the worktree was clean after the run. 18 of 18 failed a test.

| Mutant | Failed test |
|---|---|
| a wrong password asks for a file; it names one cause | A1 |
| a newer app has the plain text; it is said to be proven | A1 |
| refused data names one cause | A1 |
| a damaged file is tried again | A1 |
| the files are said to be gone | A1 |
| another text beside each problem | A1 |
| `NewerApp` gives `DATA_REFUSED`; `Incomplete` gives `NEWER_APP`; `NotChecked` gives `DATA_REFUSED` | A2 |
| good data has a problem | A2 |
| no answer is `NOT_ASKED` | A2 |
| `EARLIER_RESTORE` is a problem; `STANDS` is a problem | A2 |
| `LOW_STORAGE` gives `NOT_ASKED`; `NOT_ASKED` gives `LOW_STORAGE` | A2 |
| a refusal gets the problem of its neighbour | A2 |

Guard sweep. The change adds no comparison, filter or early return. Its only choices are the branches of the two `when` expressions, and the mutants above change each of them.

A new value: a new refusal without a problem of the same name makes `valueOf` throw in A2. The compiler refuses a new `DatabaseCheck` or `RestoreRequest`, because neither `when` has an `else`. No run added a value to core.

Size by `git diff --numstat`, the card file not counted: 94 lines.
