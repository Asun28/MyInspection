---
id: T5-RESTORE-FINISHED-COUNT
title: Before a restore the page says how many inspections are finished in the backup and on this device, and that a later finish is taken back
status: todo
depends_on: [T5-RESTORE-PREFLIGHT, T5-RESTORE-PAGE-CONFIRM, T5-RESTORE-FLOW]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/DatabaseCheck.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/RestoreFiles.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DatabaseCheckTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RestoreCheckTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RestoreFilesTest.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestorePreflight.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/restore/RestorePreflightTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/restore/RestoreRunTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/restore/RestoreTextsTest.kt
  - specs/tasks/T5-RESTORE-FINISHED-COUNT.md
plan_ref: plans/backup-restore.md
sweep: "git grep on c0883d27b under android for DatabaseCheck.Complete, RestoreNumbers, numbers() and For an inspection in the backup: In the main code, DatabaseCheck.kt:58 makes the one Complete and RestoreFiles.kt:64 the one RestoreNumbers. RestorePreflight.kt:19 and 45 hold the lines of the page. DataSnapshot.kt compares two Complete and reads inspections. RestoreSwap.kt:31 and RestoreTexts.kt:38 only test for the type. Six test files build one of the two classes: DatabaseCheckTest, RestoreCheckTest, RestoreFilesTest, RestorePreflightTest, RestoreRunTest and RestoreTextsTest. RestorePreflightTest also holds the texts."
requirements:
  - R1. WHEN a backup is ready, the page Restore shall show text 1 of section Texts between the numbers of the inspections and of the photo files. Both numbers count the finished inspections that are not deleted.
  - R2. Before the confirmation the page shall say with text 2 that a draft of the backup will be a draft after the restore, even if the user finished it later.
  - R3. The page shall promise a new report only for an inspection that was finished in the backup, with text 3.
forbid:
  - A change to a file under android/core/src/main/sqldelight, to another frozen path, to context/DESIGN.md or to a script, or a new dependency
  - A change of what a restore does, or of when a backup or a restore is refused, except that a backup also refuses a copy with another number of finished inspections (section Decisions)
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The names of the inspections that change. The page gives numbers and no list"
  - "A hint when all numbers are equal and the records still differ, for example one inspection deleted and one added. The page does not say that equal numbers mean equal data, and it says that what is not in the backup is lost"
  - "The page Backup. Its number counts all inspections, as before"
acceptance:
  - "A1 [R1] DatabaseCheckTest, a complete database gives its numbers, and an older one is migrated first: one of two inspections is finished, and the check counts one (dod)."
  - "A2 [R1] RestoreFilesTest, the numbers of a backup stand beside the live ones, and the check changes no live file: one of two inspections is finished in the backup, and three of four on the device (dod)."
  - "A3 [R1] RestorePreflightTest, the user reads what the backup is, and its numbers beside those of this device: three inspections on both sides, and none and one of them finished (dod)."
  - "A4 [R2][R3] RestorePreflightTest, only the word RESTORE confirms, and the page says what the restore does: texts 2 and 3 word for word, at their place in the list (dod)."
  - "A5 [R1][R2][R3] Attempt evidence holds the run of section Device check on the candidate APK: exit 0 and each row Met, with the rows draft-again and report-again (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and the new fields, and each count of finished inspections is 0. Exactly nine tests fail, each on an assertion: the one of A1, the two of A3 and A4, and all six of RestoreFilesTest, because each compares a good backup with its expected numbers."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.DatabaseCheckTest" --tests "nz.myinspection.core.application.DataSnapshotTest" --tests "nz.myinspection.core.application.FullBackupTest" --tests "nz.myinspection.core.application.RestoreCheckTest" --tests "nz.myinspection.core.application.RestoreFilesTest" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.restore.*" :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: The five named test classes of core and every test of feature/restore pass, lint reports no error and the debug app is built. The DoD draws no page, A5 covers that. With the test commit of A6 the command exits 1.
review_gate: codex {verdict:pass}
budget: 100
hygiene: Mutants, each must fail the named test. A1 - every inspection counts as finished; the drafts count as finished. A2 - the number of all inspections stands in the place of the finished ones. A3 - the line is missing; the line shows all inspections. A4 - text 2 is missing; text 3 is the old one
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-restore/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code. In the same commit add to its section Not covered - an inspection that was finished after the backup, which the section Attempt evidence of this card holds at its squash merge commit.
---

# T5-RESTORE-FINISHED-COUNT

## Deliverable
Closes issue #1027. The page Restore shows the number of finished inspections in the backup and on the device. If the user finished an inspection after the backup and changed nothing else, the two numbers differ. The page also says what the restore does to a draft of the backup, and it promises a new report only for an inspection that was finished in the backup.

## Why
An inspection that was a draft in the backup and is finished on the device counts once on each side. So its finish changes no number on the page (`RestorePreflight.kt:19`), and the restore then makes the inspection a draft again and removes the record of its report.
The sentence about reports promises a new report for each inspection of the backup (`RestorePreflight.kt:45`). A draft has no report.

## Texts
Two texts are new and one changes. The owner has not seen them yet.

| # | Text |
|---|---|
| 1 | `Finished inspections: {n} in the backup, {m} on this device` |
| 2 | `An inspection that was a draft in the backup will be a draft after the restore, even if you finished it later` |
| 3 | `The app no longer opens the report PDFs that it made before the restore. For an inspection that was already finished in the backup, you can generate the report again on the page of its property` |

Text 2 stands below `Records and photos that are not in the backup are lost. This cannot be undone`. In text 3 only `that was already finished` is new.
IF the owner changes a word later, THEN a small card changes `RestorePreflight.kt`.

## Decisions
Taken on 2027-01-02 under the owner's delegation of 2027-01-02T07:56Z.
- **The number and the sentence.** The number shows this user that something differs. The sentence says what it means, and it is also true when the numbers are equal by chance.
- **Equal numbers of other changes get no text of their own** (the last question of the issue). The sentence about lost records covers a record that was added later. A comparison by record would need new queries in a frozen file.
- **The count uses `finalized_at`**, as `DraftRecheck.kt` does, on the rows that core reads today. So no query and no schema changes.
- **A backup compares one number more.** `DataSnapshot` compares the numbers of the copy with the live ones. It reads the live numbers and copies the file in one transaction, so a right copy still passes.
- **No split.** The change of core has no use without the page.

## Device check (A5)
One run on the emulator with the candidate APK and the command of `.claude/skills/verify-restore/SKILL.md`, with a limit of 40 minutes. The flow is a copy of `scripts/ui-verify-restore.ps1` of the candidate in the lane folder, with a copy of `ui-verify-steps.ps1` beside it. No script in the repository changes, so this card needs no selftest. Three changes in the copy:
1. `Numbers` also expects `Finished inspections`, with one more on the device than in the backup.
2. After the backup, and while the app is stopped, one active draft gets the status FINALIZED in the database. This is the state of the issue. IF the app holds no draft, THEN the flow stops and puts the first files back. Then run part 2 and part 3 of the main screen flow first.
3. After the row `good`, the row `draft-again` checks the whole of text 2, and the row `report-again` the whole of text 3.

After the last restore the flow compares each row of each table but the receipts with the state directly before the backup, so it also shows that the inspection is a draft again.
The steps of the skill for a folder `kept` and for lost data apply. Attempt evidence holds the exit code, each row, the serial, the API level, the sha256 of the APK and of both scripts, and the changed lines. Look at the pictures: the page is secure, so a picture can be black, and then the dump is the evidence.
The changed lines have not run on a device. The lane may correct a step or a wait of them, names it in Attempt evidence and does the whole run again. It does not drop a row or weaken a check.
Hold the emulator lock `D:/k/emulator.lock` for each run. Before a run, nothing may listen on 5037, 5580 or 5581 (`Get-NetTCPConnection`). IF a server or an emulator of the orchestrating session listens there, THEN the lane checks its command line, ends it by its pid and names it in the report. IF it belongs to anything else, THEN the lane stops and reports.

## Not proven
- An inspection that the user finishes in the app between the backup and the restore. The flow sets `status`, `finalized_at` and `data_hash` in the database, and not `updated_at`. The issue holds two runs through the app.
- What TalkBack says. The new lines are plain texts, as the lines beside them.

## Order
It can start at once. It shares no file with T5-BACKUP-NOT-RECORDED or T2-CAP2-UI-SETUP-TIME. The emulator takes one card at a time. T2-CAPTURE-UI and T7-SMOKE-POLISH may not run beside it, as for each card of these folders.

## Size estimate
The prototype on c0883d27b changes 52 lines by `git diff --numstat`, the card file not counted. Added/deleted: `RestorePreflight.kt` 4/3, `RestorePreflightTest.kt` 5/4, `RestoreRunTest.kt` 1/1, `RestoreTextsTest.kt` 1/1, `DatabaseCheck.kt` 7/5, `RestoreFiles.kt` 3/3, `DatabaseCheckTest.kt` 3/1, `RestoreCheckTest.kt` 1/1, `RestoreFilesTest.kt` 5/3.
Ten paths are more than the usual five, because a new field of two data classes changes each test that builds one.
IF a review repair takes the count above 100, THEN the lane stops before the ship and reports.

## Drafting evidence
2027-01-02, on c0883d27b with the prototype in a scratch worktree:
- `scripts/check-cards.ps1` passes with this card, exit code 0.
- RED: the tests and the new fields, with each count of finished inspections at 0. The test part of `dod_command` exits 1. 9 of 44 tests fail, each on an assertion, as A6 says.
- GREEN: the whole `dod_command` exits 0. All 44 tests pass, lint reports no error, and the debug app is built.
- Mutants: the 7 of `hygiene` in one Gradle run, beside three unchanged copies that passed. Each fails the test that `hygiene` names.
- The copy of the flow with its three changes has no syntax error. Its change of the database ran on a small table with SQLite: one active draft becomes finished, and a deleted one does not.
- These runs had an earlier text 2: `An inspection that was a draft in the backup becomes a draft again, even if you finished it later`. Only its words changed after them, in `RestorePreflight.kt`, in `RestorePreflightTest.kt` and in the copy of the flow. No run has the new words.
- Not proven: no device ran the change or the changed lines of the flow (A5).

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.
