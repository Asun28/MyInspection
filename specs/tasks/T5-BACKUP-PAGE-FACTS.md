---
id: T5-BACKUP-PAGE-FACTS
title: The two rows of the Backup page have their lines, from the last verified backup and from the latest attempt
status: merged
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
