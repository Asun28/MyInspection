---
id: T5-BACKUP-TEXTS
title: One file holds the texts of a backup run, with one text and one recovery for each way that a backup can end
status: todo
depends_on: [T5-BACKUP-OUTCOME, T5-BACKUP-PHASES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupTexts.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupTextsTest.kt
  - specs/tasks/T5-BACKUP-TEXTS.md
plan_ref: plans/backup-page.md
sweep: "On 98fc4d52, no Kotlin file under android/app/src/main and no resource holds a text of a backup run. The section Backup setup and health of context/DESIGN.md is their design source."
requirements:
  - R1. Each BackupPhase shall have the word of section Texts.
  - R2. Each BackupOutcome shall have the text of section Texts, and each one except VERIFIED shall have one recovery label.
  - R3. The text of an unfinished document shall say that the app could not confirm it, and name it. IF the name is missing or blank, THEN the text shall say the file you chose.
  - R4. The file shall also hold the text for private files that may stay, the name of the notification channel and the title of the notification.
  - R5. No text except that of R3 shall hold a value of the run.
forbid:
  - A new framework or resource set for languages
  - A text that stands in another file than BackupTexts.kt, its test excepted
non_goals:
  - "The actions behind the recovery labels, and the rows that show the texts: the cards Page and Action of the plan"
  - "The texts of the setup, of the password form and of what a backup leaves out: the cards Page and Password form of the plan"
  - "A second language"
acceptance:
  - "A1 [R2] BackupTextsTest, each outcome has its text and its one recovery - the table of the test names every value of BackupOutcome with its text and its label (dod)."
  - "A2 [R1][R3][R4] BackupTextsTest, each phase has the word of the design, and what stays is named (dod)."
  - "A3 [R1][R2] No when of the file has an else, so a new phase or outcome does not compile without a text (reviewer-verified against the diff)."
  - "A4 [R5] Only the function for an unfinished document takes a value of the run, and that value is the name of the document. The functions for a phase, an outcome and a recovery take only their enum (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and a BackupTexts whose three functions for a phase, an outcome and a recovery return an empty text. Both tests fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*"
dod_exit: 0
dod_assert: BackupTextsTest passes - each phase and each outcome has exactly the text of the card. The other tests of the package pass. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a verified backup has a recovery (A1); a full folder says Try again (A1); two phases have the same word (A2); the name of the document is lost (A2); a missing name reads null (A2); a blank name is shown (A2); a damaged database has the text of a failed check (A1)
doc_sync: None after merge.
---

# T5-BACKUP-TEXTS

## Before the start
The owner approves the texts of the table that have the source "new". IF the owner changes one, THEN its line in the table and in the prototype changes before the card starts.

## Deliverable
The object `BackupTexts` in `feature/backup`. T5-BACKUP-SERVICE reads two of its texts. No page reads one yet.

## Why
`context/DESIGN.md` asks for a specific reason and one recovery for each failure. The app shows English only, and a later language must be possible. So the texts of a run stand in one file.

## Texts
"Design" means `context/DESIGN.md`.

| Value | Text | Recovery | Source |
|---|---|---|---|
| Phases | Preparing, Encrypting, Writing, Verifying | | design |
| VERIFIED | Encrypted backup verified | none | design |
| INTERRUPTED | The backup was interrupted | Try again | new |
| PROVIDER_UNAVAILABLE | Backup provider unavailable | Try again | design |
| ACCESS_DENIED | The app was not allowed to use the backup file | Choose another folder | new |
| DESTINATION_FULL | Not enough space for the backup in the folder you chose | Choose another folder | new |
| DOCUMENT_NOT_EMPTY | The file you chose already has content, so the app did not change it | Try again | new |
| CHECK_FAILED | The backup did not pass the check | Try again | new |
| DATA_NOT_READ | The app could not copy its data. This device may be full | Try again | new |
| FILES_MISSING | Photo or audio files are missing on this device, so the backup would not be complete | Try again | new |
| DATABASE_DAMAGED | The data on this device did not pass the check. Keep your earlier backups | Try again | new |
| NOT_STARTED | The backup did not start. Another backup may be running | Try again | new |
| UNEXPECTED | The backup stopped because of an error in the app | Try again | new |
| Unfinished document | The app could not confirm that {name} is a complete backup. It does not delete the file. Delete it yourself if you do not need it | | new |
| Private files | A private copy of your data may still be in the app. The next backup tries to delete it | | new |
| Notification channel | Backups | | new |
| Notification title | Backup in progress | | new |

- The design says `Backup folder access was removed` for a lost folder permission. A manual backup writes one document, and the app only knows that a call was refused. So ACCESS_DENIED has a text of its own.
- The design asks for the missing space and `Manage storage`. The provider gives no number, and the storage page of Android shows only this device. So DESTINATION_FULL offers another folder.
- An unfinished document can be empty, hold a part, or hold a whole backup that the app could not read back. So its text claims nothing about the content.
- The notification texts are generic, as the design asks.

## Order
After T5-BACKUP-OUTCOME and T5-BACKUP-PHASES. T5-BACKUP-SERVICE waits for it.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle. One Gradle run on the prototypes of all cards of the run together also passed the tests of the `dod_command`.
- RED, the stub of A5: 2 of 2 tests failed on an assertion.
- GREEN, the prototype: 2 of 2 passed.
- Mutants: 7 of 7 failed their named test, and the unchanged control passed.

## Size estimate
A prototype changes 82 lines by `git diff --numstat`, added/deleted: `BackupTexts.kt` 48/0, `BackupTextsTest.kt` 34/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package passes.

## Attempt evidence
The owner approved the texts of the table on 2026-12-24 ("yes to all"). The owner also approved that the first version has no cancel of a running backup and no notification with the result. No text of the table changed.

| Item | Proof | Result |
|---|---|---|
| A1 | `BackupTextsTest`: `each outcome has its text and its one recovery`, in the `dod_command` with `--rerun` on a03c16f5 | Pass. The command: exit 0, 15 tests, 0 failed, 0 skipped. Mutants M1, M2 and M7 fail the test. |
| A2 | `BackupTextsTest`: `each phase has the word of the design, and what stays is named`, in the same run | Pass. Mutants M3 to M6 fail the test. |
| A3 | `BackupTexts.kt` in the diff, for the reviewer | The file has three `when` expressions, over `BackupPhase` and two times over `BackupOutcome`. None has an `else`. |
| A4 | `BackupTexts.kt` in the diff, for the reviewer | `phase`, `outcome` and `recovery` take only their enum. Only `unfinished` takes a value of the run, the name of the document. |
| A5 | The `dod_command` on the test commit a9e0c9af, whose three functions return an empty text | Exit 1, 15 tests, 2 failed: both tests of `BackupTextsTest`, each with a `java.lang.AssertionError`. |

Mutants of `BackupTexts.kt` on a03c16f5, all in one Gradle run, each in a copy of its own. The unchanged copy passed. Each mutant failed its named test on an assertion:
- M1 a verified backup has a recovery (A1).
- M2 a full folder says Try again (A1).
- M3 two phases have the same word (A2).
- M4 the name of the document is lost (A2).
- M5 a missing name reads null (A2).
- M6 a blank name is shown (A2).
- M7 a damaged database has the text of a failed check (A1).

The guards of the change are the checks for a missing and for a blank name: M5 and M6 are their loosened forms. Size by `git diff --numstat`, the card file not counted: 82 lines added, 0 deleted.
