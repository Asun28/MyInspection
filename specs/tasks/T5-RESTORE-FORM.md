---
id: T5-RESTORE-FORM
title: The Restore page has a form that keeps the chosen document and never its password, and it knows what the user does next
status: todo
depends_on: [T5-RESTORE-RUN]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestoreForm.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestoreTexts.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/restore/RestoreFormTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/restore/RestoreTextsTest.kt
  - specs/tasks/T5-RESTORE-FORM.md
plan_ref: plans/backup-restore.md
sweep: "On 9c30def6f, no name RestoreForm exists. BackupPasswordForm holds two entries for a new password, and a restore needs one entry for a password that exists, so it is not used here."
requirements:
  - R1. WHILE no check runs, the form shall give the steps that the page offers, the main step first. WHILE no document is chosen, or the problem of the chosen one says "Choose another backup", the main step shall be a document. In each other case it shall be the password of the chosen one, and "Try again" if the problem says so.
  - R2. WHILE no check runs, a document shall always be one of the steps, with and without a problem.
  - R3. WHEN the user chooses a document, also the same one again, the form shall empty the entry and hide the problem of the earlier choice.
  - R4. WHEN the user starts the check, the form shall give the document, its name and the entry to the run once, and shall empty the entry. Without a document or an entry it shall start nothing.
  - R5. A saved form shall hold the document, its name and whether the run got it. It shall never hold the entry.
  - R6. The page shall say beside each problem that the data on this device is unchanged. It shall name files that stay, also without a problem.
forbid:
  - A page, a picker or a change of the navigation
  - A change to RestoreRun.kt, to a file of feature/backup or of core, to context/DESIGN.md or to a frozen path, a new dependency or a new permission
  - A print or a saved state of the password
non_goals:
  - "The screen with the picker, the secure window and the Cancel button: T5-RESTORE-PAGE-CHOOSE"
  - "The facts before the confirmation: T5-RESTORE-PREFLIGHT"
acceptance:
  - "A1 [R1][R2][R3] RestoreFormTest, the page asks for a document, then for its password, and a problem belongs to the document that had it. After SOURCE_UNAVAILABLE the steps are Try again and Choose another backup. The same document can be chosen and checked again, and its old problem is gone. The form has the same answers after it was saved and restored (dod)."
  - "A2 [R3][R4][R5] RestoreFormTest, a check gets the document and the entry once, and the entry is in no saved form. The undo of the entry is empty too (dod)."
  - "A3 [R6] RestoreTextsTest, beside a problem the page says that the data is unchanged, and files that stay have their line also without one (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and the final signatures. The form gives no step and starts nothing, and RestoreTexts.closed gives no line. The three tests fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.restore.*"
dod_exit: 0
dod_assert: Every test of the package feature.restore passes. With the test commit of A4 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a problem of an earlier document shows, a problem without a document is hidden, a damaged file asks for its password, a wrong password asks for another file, only the main step is offered, a problem loses its Try again, a refused start counts as a check, the same document keeps its old problem (A1); the entry stays after a check or after another document, it stays in the undo, an empty entry starts a check, the name is lost, the saved form forgets that the run got the document (A1, A2); a problem has no line about the data, or files that stay are named only with a problem (A3)
doc_sync: None after merge.
---

# T5-RESTORE-FORM

## Deliverable
`RestoreForm.kt`, and in `RestoreTexts` the texts of the page up to a good backup, with the name of the action that opens it. No page uses them yet.

## The texts
They were decided in the drafting of 2026-12-30 under the delegation of the owner, who gets the list.
- `Restore encrypted backup` is a text of context/DESIGN.md
- `Choose a backup`, `Backup password`, `Check the backup`, `Checking the backup`, `Stopping the check`
- "Android found no app that can open a file"
- "File: {name}", and "The file you chose has no name" if the provider gives none

## Decisions
- **The document stays in the saved state, and the password does not.** So a turn of the device keeps the choice, and the user enters the password again. The name of the file can say something about the user. The forms of a property and of an inspection keep addresses in the same place.
- **The right to read the document can be gone**, for example after the process ended. The check then says "Backup provider unavailable". The same text comes if a cloud app was offline, and the app cannot tell the two apart. So the main step is "Try again", which helps an offline provider, and "Choose another backup" stands beside it. Choosing the same document again gives a new right. context/DESIGN.md also gives both steps for this text.
- **"Choose another backup" is always there.** So a user who picked the wrong file need not check it first.
- **The run keeps its last problem**, and the form knows if that problem is about its own document. So nobody reads "damaged" beside a new file.
- **A refused start has no text.** `RestoreRun.check` returns false while another check or backup is open, and then the page shows that state and not the form. A backup that runs refuses no check, because the restore has its own `OneRun` (T5-RESTORE-COMPOSITION). The text of STILL_WRITING stays for a request. The run closes the password in each case, so the form empties the entry in each case.
- **"Try again" means the password again.** The run overwrites a password after each check, so each new check needs a new entry.

## Order
T5-RESTORE-RUN, whose state it reads, is merged, so it can start now. It can run beside T5-RESTORE-COMMIT: the two cards share no file, and the form uses nothing that COMMIT adds. T5-RESTORE-PREFLIGHT changes `RestoreTexts.kt` after it.

## Drafting evidence
Runs of 2026-12-30 on c667704dd with the prototypes of the cards before this one, with the Kotlin 2.4.10 compiler and TestNG, without Gradle where not said. The prototype applies to b3d8dab09, the master with T5-RESTORE-RUN.
- RED, the stub of A4: the three tests fail on an assertion (`ev/red.txt`).
- GREEN, the prototype: 2 of 2 tests of `RestoreFormTest` and 3 of 3 of `RestoreTextsTest` pass.
- Mutants: 17 of 17 and the two stubs fail the test that the front matter names (`ev/mutants.txt`).
- Gradle, the `dod_command` of T5-RESTORE-PREFLIGHT, which has that of T5-RESTORE-FORM in it, on an earlier form of both prototypes on fbbad9a6f, without T5-RESTORE-COMMIT: exit code 0 after 728 s, with 12 tests in 5 classes (`ev/gradle-summary.txt`).

## Size estimate
A prototype changes 105 lines by `git diff --numstat`, added/deleted: `RestoreForm.kt` 44/0, `RestoreTexts.kt` 14/0, `RestoreFormTest.kt` 41/0, `RestoreTextsTest.kt` 6/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package `feature.restore` passes.

## Attempt evidence
RED is the test commit bd637ac9b. GREEN is 9b0bde400. The base is 58f0d26a0.
| Item | Proof | Result |
|---|---|---|
| A1 | RestoreFormTest, "the page asks for a document, then for its password, and a problem belongs to the document that had it" | RED fails on an assertion, GREEN passes. 16 mutants fail it |
| A2 | RestoreFormTest, "a check gets the document and the entry once, and the entry is in no saved form" | RED fails on an assertion, GREEN passes. 12 mutants fail it |
| A3 | RestoreTextsTest, "beside a problem the page says that the data is unchanged, and files that stay have their line also without one" | RED fails on an assertion, GREEN passes. 5 mutants fail it |
| A4 | The `dod_command` on bd637ac9b | Exit 1: the three tests above fail on an assertion, the other tests pass |
| DoD | The `dod_command` on 9b0bde400 | Exit 0: 9 tests in 4 classes, 0 failed, 0 skipped |
| DoD after the merge of 3a2cff1c0 (T5-RESTORE-COMMIT) | The `dod_command` on 67f700c93 | Exit 0: 14 tests in 4 classes, 0 failed, 0 skipped |

After RED, GREEN added one line to the test of A1. A start that the run refuses keeps the problem that the page showed, and an entry of one space is an entry. Two mutants of the sweep needed it.

Guard sweep, each loosened form alone against both test classes, without Gradle. All 30 fail a test, and the unchanged code passes.
- The problem (A1): shown for a new document, hidden without a document, kept for the same document, a new document counts as checked, a refused start counts as a check, a refused start hides the problem.
- The steps (A1): a damaged file asks for its password, a wrong password asks for another file, only the main step, no Try again, no document asks for a password, the steps read a hidden problem, a step stands twice.
- The entry (A1, A2): it stays after a check, after another document, in the undo or in clear text, an empty one starts a check, one of a space does not.
- The start (A1, A2): it runs without a document, the name is lost, the run does not get the name.
- The saved form (A1, A2): it forgets the check, it forgets the name, it holds the entry.
- The texts (A3): no line about the data, that line without a problem, files that stay only with a problem or always, a blank name is shown.

Verify skills: the section Coverage of verify-main-screen and of verify-schedule names no file under `feature/restore/`, so no device run belongs to this card.
