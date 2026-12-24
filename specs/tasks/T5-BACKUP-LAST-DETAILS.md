---
id: T5-BACKUP-LAST-DETAILS
title: A private store keeps the time of the data, the number of inspections and the document name of the last backup beside the id of its receipt
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupDetails.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupDetailsStoreTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/settings/defaults/CaptureDefaultsStoreTest.kt
  - specs/tasks/T5-BACKUP-LAST-DETAILS.md
plan_ref: plans/backup-page.md
sweep: "On df603323, git grep -n getSharedPreferences under android/app/src/main finds three stores: ReminderReceiptStore.kt, CaptureDefaultsStore.kt and PhotoQualitySettings.kt, each with its own file. None uses the name last_backup. Of these, only the test of CaptureDefaultsStore plays a preferences file on a map."
requirements:
  - R1. WHEN write returned true, read with the same receipt id shall return the written details.
  - R2. IF the store is empty, does not decode or holds the details of another receipt, THEN read shall return null.
  - R3. IF a write does not finish, THEN a new process shall read the earlier details, the new ones or none, and never a mix.
  - R4. WHERE the provider gave no document name, read shall return the details with a null name.
  - R5. The text form of the details shall hold none of their values.
forbid:
  - A write to the app database, or a change to a frozen path
  - A log, a diagnostic event or an exception text with the document name
  - A new dependency
non_goals:
  - "The caller: the run card of plans/backup-page.md calls write, and the page card calls read"
  - "The way of the number of inspections out of FullBackup, see section Values"
  - "The latest attempt and its failure: the run card keeps it"
  - "The erasure of all app data: T5-LOCAL-DATA-ERASURE, see section Privacy"
acceptance:
  - "A1 [R1][R2][R4] BackupDetailsStoreTest - an empty file reads null. A new store on the same file reads the details of the last write, once with and once without a name, and null for the id of the other backup (dod)."
  - "A2 [R3] BackupDetailsStoreTest - a write whose commit fails returns false. A new store on the file, which stayed as it was, reads the earlier details for their receipt and null for the new one (dod)."
  - "A3 [R2] BackupDetailsStoreTest - a value of another type, a text that is no number, another receipt id and each missing key except the name read null. The next write removes a foreign key and reads whole again (dod)."
  - "A4 [R5] BackupDetailsStoreTest - the text form is the name of the class (dod)."
  - "A5 [R1][R3] write uses one editor with clear, all values and one commit, and not apply. The store has a preferences file of its own with MODE_PRIVATE (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and a store whose read returns empty details and whose write returns true without a write, and the details keep the text form of a data class. All four tests of BackupDetailsStoreTest fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*" --tests "nz.myinspection.app.feature.settings.defaults.*"
dod_exit: 0
dod_assert: BackupDetailsStoreTest passes on a map that plays the preferences file - the details come back for their own receipt only, and a damaged file reads as no details. The other tests of the two packages pass. With the stub of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the details of another backup are read (A1); the time is not stored (A1); the number is not stored (A1); a missing name reads null (A1); a damaged file throws (A3); a name of another type reads as no name (A3); a foreign key stays (A3); the result of the commit is lost (A2); apply takes the place of commit (A1); the text form shows the values (A4)
doc_sync: None after merge.
---

# T5-BACKUP-LAST-DETAILS

## Deliverable
`BackupDetails` and `BackupDetailsStore` in `feature/backup`. Nothing calls them yet.

## Why
The owner ruled on 2026-12-24 (`plans/backup-page.md`, point 3): the Backup page also shows the time of the data, the number of inspections and the name of the document. No receipt holds them.

## Values
The run card calls `write` after the backup was verified. The lines are those of df603323.

| Value | Where the caller gets it |
|---|---|
| `receiptId` | `FullBackupResult.Verified`, `FullBackup.kt` line 9, inside the result of `DocumentBackup.run`, `DocumentBackup.kt` line 14 |
| `dataTimeMs` | The clock before the call of `DocumentBackup.run`: `SystemClockMs`, `Uuid7.kt` line 16. The plan rules that the start of the run counts. `archiveStartedAtMs` in `BackupStatus.kt` line 9 is later and is not this time |
| `inspections` | **Not available yet.** `DatabaseCheck.Complete`, `DatabaseCheck.kt` line 11, holds it. `takeSnapshot` compares it in `DataSnapshot.kt` line 30 and drops it |
| `documentName` | **No code yet.** The page card asks the provider for the display name of the document that `ACTION_CREATE_DOCUMENT` gave |

- The run card, or a small core card before it, must pass `inspections` through `DataSnapshot.Ready` and `FullBackupResult.Verified`. T5-BACKUP-ARCHIVED-PHOTOS changes `DataSnapshot.kt` too, so that step comes after it.
- The number counts each inspection that is not deleted, so drafts count too.

## Decisions
- The store is a preferences file of its own, as the three small stores of the app are. It adds no file format and no second way to write a file safely.
- `write` replaces everything in one synchronous commit. Android moves the earlier file to a second name, writes the new file and then deletes the earlier one. If the earlier one is still there at the next start, Android takes it back (`SharedPreferencesImpl` of API 37).
- `read` takes the id of the receipt that the page shows. So details of another backup never stand beside a receipt, for example after a restore or after a failed write.
- The result of `write` is no proof about the disk. Android ignores a failed sync and a failed deletion, so true can still lead back to the earlier file. A process that ends late can leave the new file after no result or after false. If Android cannot take the earlier file back, there are no details. In each other case the file is whole, and its receipt id decides whether the page shows it.
- After a failed commit, the running process can still read the new details, because Android changes its memory first. They are true: the backup was verified.
- A damaged file reads as no details, not as an error. The page then shows what the receipt holds, as the plan rules.

## Privacy
- The file holds four values: the id of the receipt, a time, a number and the document name. It holds no path, no document address and no password.
- The app proposes a name with the date and the time only (the plan, card 5). The user can change it, so it can hold an address or a name of a person.
- The file stays in the private storage of the app. `allowBackup` is false, and both rule files exclude the preferences from the cloud backup and from the move to another phone. A backup of this app holds no preferences.
- The store keeps the last backup only. The next successful write replaces the name. The clearing of tenant contacts does not touch this file.
- Erasure today: the app has no code for it. Only `Clear storage` of Android and the removal of the app delete the file.
- T5-LOCAL-DATA-ERASURE is open. Its contract names drafts and settings as a category, and success needs every category gone. The owner ruled that an erasure deletes everything of the app on the phone. That card must delete this file, `last_backup`, by name or with all preferences files. Its contract does not name the file yet.

## Not proven
The tests play the preferences file with a map on the desktop JVM. No test ends a process in the middle of a write. That part rests on the source of Android named above and on A5.

## Order
- No card must merge before this one. The run card of the plan waits for it.
- `CaptureDefaultsStoreTest.kt` gets one word, `internal`, so that both tests share its map. No todo card names that test in its paths.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler, TestNG and the `android.jar` of API 35, without Gradle. The `dod_command` was not run.
- RED, the stub of A6: 4 of 4 tests of BackupDetailsStoreTest failed on an assertion.
- GREEN, the prototype: these 4 and the 4 tests of CaptureDefaultsStoreTest passed.
- Mutants: 10 of 10 failed their named test, and the unchanged control passed.

## Size estimate
A prototype changes 83 lines by `git diff --numstat`, added/deleted: `BackupDetails.kt` 38/0, `BackupDetailsStoreTest.kt` 43/0, `CaptureDefaultsStoreTest.kt` 1/1.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two packages passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `BackupDetailsStoreTest`: `a new store reads the details of the last backup, and only for its receipt` | Pass. Mutants M1 to M5 and M9 fail it. |
| A2 | `BackupDetailsStoreTest`: `a write whose commit fails returns false, and the earlier details stay` | Pass. Mutant M8 fails it. |
| A3 | `BackupDetailsStoreTest`: `a damaged file reads as no details, and the next write repairs it` | Pass. Mutants M5 to M7 fail it. |
| A4 | `BackupDetailsStoreTest`: `the text form shows no name, id or number` | Pass. Mutant M10 fails it. |
| A5 | The diff of `BackupDetails.kt`, see the calls of `write` below | For the reviewer. `last_backup` is in no other source file under `android/app/src/main`. |
| A6 | The `dod_command` on the test commit 403362c4, with the stub that A6 describes | Exit 1, 12 tests in the two packages, 4 failed: the four tests of `BackupDetailsStoreTest`, each on an assertion |

The four assertions of A6 (`java.lang.AssertionError`):
- A1: `actual value is not null expected [null] but found [BackupDetails(receiptId=, dataTimeMs=0, inspections=0, documentName=null)]`.
- A2: `Expected value to be false.`
- A3: `expected [[receipt_id, data_time_ms, inspections]] but found [[retired]]`.
- A4: `expected [BackupDetails] but found [BackupDetails(receiptId=receipt-1, dataTimeMs=1790000000000, inspections=12, documentName=12 Sample Street.mibk)]`. The address is made up.

`write` is one expression on one editor, in this order: `edit()`, `clear()`, `putString` for each of the four values, and one `commit()`, whose result it returns. It calls no `apply`. The tests can see that a failed commit changes nothing. They cannot see an interrupted process, see section Not proven.

Mutants, in one Gradle run beside an unchanged copy that passed its 4 tests. Each one fails the test that `hygiene` names for it:
- M1 the details of another backup are read; M2 the time is not stored; M3 the number is not stored; M4 a missing name reads null (A1).
- M5 a damaged file throws; M6 a name of another type reads as no name; M7 a foreign key stays (A3).
- M8 the result of the commit is lost (A2); M9 `apply` takes the place of `commit` (A1); M10 the text form shows the values (A4).

The code has two guards: the comparison of the receipt id (M1) and the catch in `read` (M5).

Size by `git diff --numstat`, the card file not counted: 101 lines, `BackupDetails.kt` 47, `BackupDetailsStoreTest.kt` 52 and `CaptureDefaultsStoreTest.kt` 2. The budget is 120.
