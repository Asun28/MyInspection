---
id: T5-RESTORE-FILES
title: Core checks a backup file beside the live data and counts what it holds and what the app holds
status: todo
depends_on: [T5-RESTORE-UNPACK, T5-BACKUP-DATABASE-CHECK]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/RestoreFiles.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RestoreFilesTest.kt
  - specs/tasks/T5-RESTORE-FILES.md
plan_ref: plans/backup-restore.md
sweep: "On 501355919 and on a4df754a4, git grep finds no caller of unpackFullBackup in the main code, and checkRestored is called only by RestoreSwap. No name RestoreFiles, RestoreNumbers or CheckedBackup exists."
requirements:
  - R1. WHEN the app gets a backup and its password, core shall unpack it into the staging folder of the restore and check its database against its files. The live data shall stay as it is.
  - R2. WHEN the backup is good, core shall give the time of the backup, and the number of properties, inspections and photo files that the backup holds and that the app holds now.
  - R3. A photo file that is archived shall not count for the app, because its file is not on the device.
  - R4. IF the archive or its database cannot be used, THEN core shall give the reason, delete the unpacked files and say if one of them stays.
  - R5. WHEN the next check begins, core shall first delete what an earlier check left.
forbid:
  - A change to RestoreSwap.kt, RestorePackage.kt, DatabaseCheck.kt, StagingFolder.kt or ApplicationAssembly.kt
  - A change to context/DESIGN.md, to a frozen path or to a file of the app module, a new dependency or a new permission
non_goals:
  - "The request for a restore, and the deletion of a checked backup: T5-RESTORE-FILES-REQUEST"
  - "The document, the threads, the password in the memory of the app and the state for a page: T5-RESTORE-RUN"
  - "The folders and the drivers of Android: T5-RESTORE-COMPOSITION"
acceptance:
  - "A1 [R1][R2][R3] RestoreFilesTest, the numbers of a backup stand beside the live ones, and the check changes no live file. The backup comes from the full backup of the app (dod)."
  - "A2 [R1][R4][R5] RestoreFilesTest, a backup that the app cannot use gives its reason, and says if files of it stay: a wrong password, a database of a newer app, and a file that cannot be deleted. The next check deletes what stayed (dod)."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test and the final signatures, and each check gives DAMAGED. Both tests fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.Restore*"
dod_exit: 0
dod_assert: Every test of the filter passes. With the test commit of A3 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the database is not checked, the numbers of the app stand for the backup or the other way round, the database counts as a photo, an archived photo counts, the time is the one of the check (A1); files that stay are not named, deleted files are said to stay, a refused backup is said to stay (A2)
doc_sync: None after merge.
---

# T5-RESTORE-FILES

## Deliverable
`RestoreFiles.kt`: the interface `RestoreFiles` with `check`, its answers `CheckedBackup`, and `ApplicationAssembly.restoreFiles(...)`. No code calls it yet. T5-RESTORE-FILES-REQUEST adds the request.

## Why a class of its own
The parts are merged: the unpack and the check of a database. Here one test goes through both with a real backup file, without Android.

## Decisions
- **The numbers count what is on the device.** Two photos that share a file count once, as in `BackupStatus`. An archived photo does not count, because its file is only in an older backup. So a user can compare the two columns.
- **Core reads the live numbers at the end of a check.** Then they are from the same moment as the numbers of the backup. A write between the check and the confirm changes them. The page does not read them again.
- **The staging folder is claimed at the first use and held until the process ends.** The recovery task of the next start empties it.
- An exception of a check goes to the caller. `StagingFolder.fill` has deleted the files by then, except for an exception of the check itself. T5-RESTORE-FILES-REQUEST gives the caller `clear` for that.

## Not proven
- No test ran on Android, with its SQLite or with the size of a real backup.
- The numbers name no tenancies and no templates. `context/DESIGN.md` asks for properties, inspections and photos.

## Order
It can start now, because the unpack and the check of a database are merged. Both files are new, so it can run beside every other card. T5-RESTORE-FILES-REQUEST changes both files after it.

## Drafting evidence
Runs of 2026-12-30 on a4df754a4 with the prototype of T5-RESTORE-TEXTS, with the Kotlin 2.4.10 compiler and TestNG, without Gradle where not said.
- RED, the stub of A3: both tests fail, each on an assertion.
- GREEN, the prototype: both tests of `RestoreFilesTest` pass, and the 11 tests of `RequestRestoreTest`, `RestorePackageTest` and `RestoreCheckTest` too.
- Mutants: 9 of 9 fail a named test.
- Gradle ran on 2026-12-29 on the first form of this prototype, which also held the request of T5-RESTORE-FILES-REQUEST: exit code 0, 25 tests in 7 classes, 0 failed. The present form alone did not run with Gradle.

## Size estimate
A prototype changes 84 lines by `git diff --numstat`, added/deleted: `RestoreFiles.kt` 42/0, `RestoreFilesTest.kt` 42/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the filter passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `RestoreFilesTest`, "the numbers of a backup stand beside the live ones, and the check changes no live file". The backup comes from the full backup of the app. The live data has an archived photo, two photos that share a file, and an audio file. The test compares the hash of each live file before and after each check. | Passes at f2876b935 |
| A2 | `RestoreFilesTest`, "a backup that the app cannot use gives its reason, and says if files of it stay". Cases: a wrong password, a database of a newer app, a file that cannot be deleted, a check while it still stays, and the next check that deletes it. | Passes at f2876b935 |
| A3 | One run of the `dod_command` on the test commit 72b381b57 | Exit code 1. 20 tests ran, and the 2 tests of `RestoreFilesTest` failed, each on an assertion: `DAMAGED` in place of the expected answer |
| DoD | One run of the `dod_command` on f2876b935, 2026-12-29T12:00Z | Exit code 0. 20 tests in 6 classes, 0 failed, 0 skipped |

Mutants, one Gradle run on f2876b935 with a green control: 20 of 20 fail a named test. They hold the nine changes of `hygiene`, a file that two photos share and that counts twice, and a check that changes the live database, a live photo or a setting.

Guard sweep. Each loosened guard fails a test:
| Guard | Loosened form | Failed test |
|---|---|---|
| Only files of the photo area count | Each file counts | A1, A2 |
| An archived photo does not count | It counts | A1, A2 |
| Only a complete database is ready | The database is not checked | A2 |
| Another holder of the staging folder is refused | No check of the claim | A2 |

After an exception of the check itself, unpacked files can stay. `StagingFolder.fill` deletes them at the next check. `RestoreSwap.run` deletes `staging/restore` at the next start, through `RestoreSwapTask.kt`. This was read in the code, and no test of this card shows it.
