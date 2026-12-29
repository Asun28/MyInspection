---
id: T5-BACKUP-PAGE-FACTS
title: The two rows of the Backup page have their lines, from the last verified backup and from the latest attempt
status: todo
depends_on: [T5-BACKUP-RUN, T5-BACKUP-STATUS, T5-BACKUP-LAST-DETAILS, T5-BACKUP-TEXTS]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupHealth.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupTexts.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupHealthTest.kt
  - specs/tasks/T5-BACKUP-PAGE-FACTS.md
plan_ref: plans/backup-page.md
sweep: "On 858f30478, no file under android/app/src/main reads BackupStatus.lastVerified or BackupDetailsStore.read, and no text of the app names the last verified backup. SchedulePresentation.absoluteDate writes a date in the one form of the app. No helper writes a time of day in a fixed form."
requirements:
  - R1. The row of the last verified backup shall show the time of its verification, its scope, the time of its data, its numbers of inspections and photo files, and the name of its document.
  - R2. IF the details of that backup are not on the device, THEN the row shall leave out what only they hold.
  - R3. IF no verified backup exists, THEN the row shall say so. IF the read fails, THEN the row shall say that, and never that no backup exists.
  - R4. WHILE a backup runs, the row of the latest attempt shall show its phase and its start.
  - R5. WHEN no backup runs, the row shall show how the latest attempt ended, its start, an unfinished document by its name, and private files that may stay.
  - R6. No row shall take a value from the other one.
  - R7. A time shall not depend on the language of the device.
forbid:
  - A text of a backup in another file than BackupTexts.kt, its tests excepted
  - A change to an approved text of T5-BACKUP-TEXTS
  - A read of a receipt or of the database outside of BackupStatus
non_goals:
  - "The page and its row on Settings: T5-BACKUP-PAGE"
  - "The recovery buttons: the card Action of the plan"
  - "What a backup holds and leaves out: T5-BACKUP-PAGE"
acceptance:
  - "A1 [R1][R2][R7] BackupHealthTest, the last verified backup shows its time, its scope, the time of its data, its counts and its file - also without details, with the details of another backup, with one of each, and with a blank name (dod)."
  - "A2 [R3] BackupHealthTest, no backup and a failed read have different texts (dod)."
  - "A3 [R4][R5] BackupHealthTest, the latest attempt shows its phase while it runs, and then its end and what stays - also before the first attempt (dod)."
  - "A4 [R6] One function takes only LastBackup and the other only the state of the run (reviewer-verified against the diff)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, the new texts, and a BackupHealth that gives no line for a backup, for a failed read and for a missing attempt. The three tests fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*"
dod_exit: 0
dod_assert: BackupHealthTest passes with the exact lines of the card, and the other tests of the package pass. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a failed read is no backup (A2) or ends the app (A2); the details of another backup are taken (A1); the time of the data is the time of the check (A1); another time zone (A1, A3); a clock of 12 hours (A1, A3); a missing count reads 0 (A1); one reads as many (A1); a blank name is shown (A1); a running backup shows the end (A3); an unfinished document is not named (A3); private files are always named (A3)
doc_sync: None after merge.
---

# T5-BACKUP-PAGE-FACTS

## Before the start
The new texts of the table were decided on 2026-12-29 in the orchestrating session, with the advice of Codex, under a delegation of the owner. The prototype still has the older words of two of them, and the table counts. IF the owner changes a word later, THEN a small card changes `BackupTexts.kt`.

## Deliverable
`BackupHealth` and `readLastBackup` in `feature/backup`, and their texts in `BackupTexts`. No page shows them yet.

## Texts
"Design" means `context/DESIGN.md`.

| Where | Text | Source |
|---|---|---|
| Last verified backup, none | No verified backup yet | design |
| Last verified backup, scope | All app data | design |
| Last verified backup, failed read | Couldn’t read the record of the last verified backup. This did not check the backup file itself. | new. The app read only its own record |
| Last verified backup, time of the data | Data up to 29 December 2026, 21:05 | new |
| Last verified backup, numbers | 7 inspections, 340 photo files | new |
| Last verified backup, document | File: {name} | new |
| Latest attempt, none | No record of a backup attempt | new. `BackupAttemptStore` gives the same answer for no record and for one that it cannot read |
| Latest attempt, its start | Started 29 December 2026, 21:05 | new |

The phases, the ends, the unfinished document and the private files have the approved texts of T5-BACKUP-TEXTS.

## Decisions
- **A failed read is no answer.** A user who reads that no backup exists can delete the old one. So the failure has a text of its own.
- **The data can be older than the check.** The copy of the database is made at the start of a run. After a long backup the two times differ, so the row shows both (`plans/backup-page.md`, point 3).
- The number of photos counts files, because the receipt holds files. Two photos that share a file count once. So the text says photo files.
- The date has the form of the schedule, and the clock has 24 hours. Both are the same on each device. A record of a backup is then never read as another day.
- After Android ended a backup, the row still says that a private copy may be in the app. The start of the app has then emptied the folder, but it tells no page whether that worked. The text says "may".

## Order
All cards that it needs are merged. It shares no file with T5-BACKUP-RUN-RECORD, T5-BACKUP-ANDROID-DOCUMENT or T5-BACKUP-COMPOSITION, so it can run beside them. T5-BACKUP-PAGE waits for it.

## Drafting evidence
Runs of 2026-12-29 with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle where not said.
- RED, the stub of A5: 3 of 3 tests failed on an assertion.
- GREEN, the prototype: 3 of 3 passed, with the tests of BackupTexts.
- Mutants: 12 of 12 failed their named tests, and the unchanged control passed.
- Gradle, the `dod_command` with this prototype alone on 858f30478: exit code 0, 24 tests, 0 failed, 0 skipped.

## Size estimate
A prototype changes 100 lines by `git diff --numstat`, added/deleted: `BackupHealth.kt` 47/0, `BackupTexts.kt` 13/0, `BackupHealthTest.kt` 40/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `BackupHealthTest`: `the last verified backup shows its time, its scope, the time of its data, its counts and its file`, in the `dod_command` with `--rerun` on d40d36865 | Exit 0, 24 tests, 0 failed, 0 skipped. Mutants M3 to M12, M18 and M19 fail the test. |
| A2 | `BackupHealthTest`: `no backup and a failed read have different texts`, in the same run | Pass. Mutants M1, M2 and M20 fail the test. |
| A3 | `BackupHealthTest`: `the latest attempt shows its phase while it runs, and then its end and what stays`, in the same run | Pass. Mutants M5, M8 and M13 to M17 fail the test. |
| A4 | `BackupHealth.kt` in the diff, for the reviewer | `lastVerified` takes only `LastBackup`, and `latestAttempt` takes only `BackupRun.State`. The class holds only the time zone and the form of the clock. |
| A5 | The `dod_command` on the test commit 1dc767f73, whose `BackupHealth` gives no line for a backup, for a failed read and for an attempt | Exit 1, 24 tests, 3 failed: the three tests of `BackupHealthTest`, each with a `java.lang.AssertionError`. |

What the user reads when a record is missing, damaged or not readable:

| Row | No record | Damaged record | Failed read |
|---|---|---|---|
| Last verified backup | No verified backup yet | Damaged details: the row leaves out what only they hold | Couldn’t read the record of the last verified backup. This did not check the backup file itself. |
| Latest attempt | No record of a backup attempt | The same text, because `BackupAttemptStore` returns null for each | The same text |

Mutants on 4d28d8cf3, all in one Gradle run, each in a copy of its own. The unchanged copy passed, and each mutant failed its named test:
- M1 a failed read is no backup (A2). M2 a failed read ends the app (A2).
- M3 the details of another backup are taken (A1). M4 the time of the data is the time of the check (A1).
- M5 the clock, and M6 the date, in UTC (A1, M5 also A3). M7 the summer offset all year (A1).
- M8 a clock of 12 hours (A1, A3). M9 a clock with the digits of the language of the device (A1).
- M10 a missing count reads 0 (A1). M11 a blank name is shown (A1). M12 the start of the archive takes the place of a missing time of the data (A1).
- M13 a running backup shows the end (A3). M14 an unfinished document is not named, and M15 always named (A3).
- M16 private files are always named, and M17 never named (A3).
- M18 one reads as many (A1). M19 zero reads as one (A1). M20 no backup and a failed read have one text (A2).

Each guard of the change has its loosened form in this list: the caught exception M2, the receipt id M3, the missing details M10 and M12, the blank name M11, the phase M13, the two flags M14 to M17, and the singular M18 and M19.

When summer time ends, the clock shows one hour twice. The row then shows the same text for two moments, for example `5 April 2026, 02:30`. The test holds this.
The row shows a document name unchanged, with its full length, a line break or a text direction mark. No test covers these names, because no acceptance item names them.
`BackupHealth.kt` writes the clock with a fixed `DateTimeFormatter`, not with the padding of the prototype. Size by `git diff --numstat`, the card file not counted: 116 lines added, 0 deleted.
