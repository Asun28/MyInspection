---
id: T5-BACKUP-ATTEMPT
title: A private store keeps the latest attempt at a backup, and a file that does not decode reads as no attempt
status: todo
depends_on: [T5-BACKUP-OUTCOME]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupAttempt.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupAttemptTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/StoragePlacesTest.kt
  - specs/tasks/T5-BACKUP-ATTEMPT.md
plan_ref: plans/backup-page.md
sweep: "On 98fc4d52, git grep getSharedPreferences under android/app/src/main finds four stores, each with a file of its own: ReminderReceiptStore.kt, CaptureDefaultsStore.kt, PhotoQualitySettings.kt and BackupDetails.kt. None uses the name latest_backup_attempt."
requirements:
  - R1. WHEN write returned true, read of a new store shall return the written attempt, unless R3 applies.
  - R2. IF the store is empty or one of its values does not decode, THEN read shall return null.
  - R3. IF the stored attempt is VERIFIED and unfinished at once, THEN read shall return null.
  - R4. IF the commit returns false, THEN write shall return false.
  - R5. An attempt that is made without an end shall say INTERRUPTED, an unfinished document, and private files that may stay.
  - R6. The text form of an attempt shall hold none of its values.
forbid:
  - A write to the app database, or a change to a frozen path
  - A log, a diagnostic event or an exception text with the document name
  - The address of the document in the store
  - A new dependency
non_goals:
  - "The caller: T5-BACKUP-RUN makes the attempt, and T5-BACKUP-RUN-RECORD stores it"
  - "The last verified backup: BackupStatus and BackupDetailsStore hold it"
  - "The erasure of all app data: T5-LOCAL-DATA-ERASURE, see section Privacy"
acceptance:
  - "A1 [R1][R4][R5][R6] BackupAttemptTest, a new store reads the latest attempt, and a failed commit says so - each outcome comes back with its time, name and flags, once without a name. The values without an end and the text form are those of R5 and R6 (dod)."
  - "A2 [R2][R3] BackupAttemptTest, a file that does not decode, or that is verified and unfinished, reads as no attempt - each of the five keys gets a value of another type, a wrong text where a text can be wrong, and is removed. Only the name may be missing (dod)."
  - "A3 [R1] write uses one editor with clear, all values and one commit, and not apply. The store has a preferences file of its own with MODE_PRIVATE (reviewer-verified against the diff). StoragePlacesTest names the store: `app/feature/backup/BackupAttemptStore getSharedPreferences: the name, the time and the end of the latest attempt at a backup` (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and a store whose write stores nothing and returns true, and whose read returns an empty attempt. Both tests fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*" --tests "nz.myinspection.app.platform.StoragePlacesTest"
dod_exit: 0
dod_assert: BackupAttemptTest passes on a map that plays the preferences file - each attempt comes back whole, and a file that does not decode reads as no attempt. The other tests of the package and StoragePlacesTest pass. With the stub of A4 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the time, the name, the outcome, the unfinished document or the private files are not stored (A1, five mutants); an unknown outcome gets a known one (A2); a wrong flag is false (A2); a name of another type is no name (A2); a verified and unfinished attempt is read (A2); no verified attempt is read (A1, A2); a damaged file throws (A2); apply takes the place of commit (A1); the result of the commit is lost (A1); the text form shows the name (A1); an attempt without an end says that no private file stays (A1), or that its document is whole (A1)
doc_sync: None after merge.
---

# T5-BACKUP-ATTEMPT

## Deliverable
`BackupAttempt` and `BackupAttemptStore` in `feature/backup`. Nothing calls them yet.

## Why
`context/DESIGN.md` keeps the row `Latest attempt` beside the last verified backup. The owner ruled that the app names an unfinished document (`plans/backup-page.md`, point 6).
A backup goes on when the user leaves the app. If it fails there and Android ends the process, only a file can tell the user.

## Decisions
- The values without an end are those that a process leaves that ends at any point of the backup. So one write at the start is enough. The picker can also return a file that exists, such as an older backup. If the process ends before the run looked at its content, `unfinished` can name a whole older backup that this run did not change.
- The test cases hold one attempt with `filesStay` true and `unfinished` false: `filesStay = it == BackupOutcome.VERIFIED`. So a write that swaps the two flags fails.
- The KDoc of `filesStay` says that the next backup tries to delete the files first, as `BackupTexts.kt` does.
- The store is a preferences file of its own, in the form of `BackupDetailsStore`. It adds no file format.
- The names of `BackupOutcome` are the stored form. A changed file with another valid value still decodes. R3 refuses the one mix that could call an unfinished document verified.

## Privacy
- The file holds a time, the document name, the outcome and two flags. It holds no address of the document, no path and no password.
- The user can put an address or a name of a person into the document name. So the text form of an attempt leaves every value out.
- The file stays in the private storage of the app. `allowBackup` is false, and both rule files exclude the preferences.
- The next attempt replaces the file. The erasure of `plans/local-data-erasure.md` must reach `latest_backup_attempt` too.
- StoragePlacesTest of T5-ERASURE-PLACES is on the base (1c8b0af7). This card adds the line of A3 for its store there, under `BackupDetailsStore`, in the group that Android deletes with the data of the app.

## Not proven
- The tests play the preferences file with a map on the desktop JVM. No test ends a process in the middle of a write.
- After a failed commit, the running process can read the new attempt, because Android changes its memory first.

## Order
After T5-BACKUP-OUTCOME. T5-BACKUP-RUN waits for it.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle. The `dod_command` passed in Gradle only on the form before the last repair.
- RED, the stub of A4: 2 of 2 tests failed on an assertion.
- GREEN, the prototype: 2 of 2 passed.
- Mutants: 16 of 16 failed their named test, and the unchanged control passed.

## Size estimate
A prototype changes 87 lines by `git diff --numstat`, added/deleted: `BackupAttempt.kt` 52/0, `BackupAttemptTest.kt` 35/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the package passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `BackupAttemptTest`: `a new store reads the latest attempt, and a failed commit says so` | Pass. M1 to M6 and M13 to M21 fail it. |
| A2 | `BackupAttemptTest`: `a file that does not decode, or that is verified and unfinished, reads as no attempt` | Pass. M4, M7 to M16 and M20 fail it. |
| A3 | `BackupAttempt.kt` in the diff, for the reviewer. `StoragePlacesTest` for the line of the store | `write` uses one editor: `clear`, five `putString` and one `commit`. `from` opens `latest_backup_attempt` with `MODE_PRIVATE`. `StoragePlacesTest` passes. |
| A4 | The `dod_command` on the test commit c60e56215, whose `write` stores nothing and returns true, and whose `read` returns an empty attempt | Exit 1, 19 tests, 2 failed: both tests of `BackupAttemptTest`, each on an assertion. |

The messages of the RED run (`java.lang.AssertionError`):
- A1: `actual value is not null expected [null] but found [BackupAttempt]`
- A2: `expected [5] but found [0]`

The `dod_command` on the implementation 4abff800e ended with exit code 0 and 19 passed tests.

Mutants of `BackupAttempt.kt` on 4abff800e, all in one Gradle run, each in a copy of its own. The unchanged copy passed its 2 tests. Each mutant fails a named test:
- Not stored: M1 the time, M2 the name, M3 the outcome, M4 the unfinished document, M5 the private files. M6 swaps the two flags.
- Read wrongly: M7 an unknown outcome is `UNEXPECTED`, M8 and M9 a wrong flag is false, M10 a name of another type is no name, M11 a wrong time is 0.
- The guard of R3: M12 without it a verified and unfinished attempt is read, M13 it refuses each verified attempt, M14 it refuses each unfinished attempt.
- M15 a damaged file throws. M16 `apply` takes the place of `commit`. M17 the result of the commit is lost. M18 the text form shows the name.
- An attempt without an end: M19 says that no private file stays, M20 that its document is whole, M21 that its outcome is `UNEXPECTED`.

Equivalent, not run: `write` without `clear`. Each write sets all five keys, and no other key is in the file. A3 asks for `clear`.

Size by `git diff --numstat`, the card file not counted: 88 lines, main file 52 and test files 36.
