---
id: T5-BACKUP-NOT-RECORDED
title: The page Backup says when the app could not save how a backup ended, and an older record does not tell the user to delete a good backup
status: todo
depends_on: [T5-BACKUP-ACTION, T5-BACKUP-RESTORE-FLOW, T5-RESTORE-FLOW]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupRun.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupHealth.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupTexts.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupScreen.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupRunRecordTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupHealthTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupTextsTest.kt
  - specs/tasks/T5-BACKUP-NOT-RECORDED.md
plan_ref: plans/backup-page.md
sweep: "git grep on eee980e1f under android for latestAttempt, BackupTexts.unfinished, BackupRun.State and attempts.write: BackupRun.kt:53 is the one place that writes an attempt, BackupHealth.kt:40-48 builds the lines of the row, and BackupScreen.kt:52 is the one page that shows them. In the tests, BackupHealthTest.kt:46, 53 and 57 and BackupTextsTest.kt:38 use them."
requirements:
  - R1. IF the app could not store how a backup ended, THEN the page Backup shall show text 1 of section Texts below Latest attempt, until the next backup starts or the app starts again.
  - R2. IF that backup was verified, THEN the page shall show text 2 in place of text 1. It names the file and tells the user to keep it.
  - R3. IF an attempt with a known end left an unfinished file, and the page does not know that no backup was verified after the start of that attempt, THEN the page shall tell the user with text 3 to keep the file, and shall not say that the user can delete it.
  - R4. A write that fails shall stop no backup and change no result. The app shall delete nothing because of it.
forbid:
  - A change to BackupAttempt.kt, BackupDetails.kt, android/core, a script, or a test other than the three of allow_paths
  - A result Encrypted backup verified for an attempt that is stored as interrupted
  - A second try of a write, a new place that keeps data, or a deletion of a file, a receipt or a record
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "A right record after the next start. The storage took no write, so the app cannot know it then"
  - "A text for the details of a verified backup that could not be stored. The row Last verified backup then has no file name and no number of inspections, and nothing in it is false"
  - "A process that ends after the first write to the file could not be marked. The page then says that it has no record of a write, and that the user can delete the file if it is empty. Such a file is not empty"
acceptance:
  - "A1 [R1][R4] BackupRunRecordTest, a result that could not be stored is marked, and a new process reads the record before it: for a commit that returns false, after a verified backup and after a failed one, and for one that throws, after a verified backup. Only the last of the three writes counts (dod)."
  - "A2 [R1][R2] BackupHealthTest, an end that could not be stored says so: for each of the twelve outcomes. BackupTextsTest, each phase has the word of the design, and what stays is named: texts 1, 2 and 3 word for word, with and without a file name (dod)."
  - "A3 [R3] BackupHealthTest, the page says that a file can be deleted only if it knows that no backup was verified after the attempt started: no backup, one before, one at the same time, one after, a failed read, and a read that has not ended (dod)."
  - "A4 [R1][R3][R4] The other tests of feature/backup pass. In them only the calls with a new parameter change, in BackupHealthTest and BackupTextsTest. The text for an interrupted attempt is the same as before (dod)."
  - "A5 [R1][R2][R3] Attempt evidence holds the run of section Device check on the candidate APK: exit 0 and each row Met, with the three added rows (reviewer-verified against the diff)."
  - "A6 [R3] BackupScreen gives latestAttempt the same answer about the last verified backup that its first row shows (reviewer-verified against the diff)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests, the three new parameters without an effect, and BackupTexts.notRecorded with an empty text. Exactly four tests fail, each on an assertion: the one of A1, both of A2 and the one of A3."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.backup.*" :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: Every test of feature/backup passes, lint reports no error and the debug app is built. The DoD draws no page, A5 and A6 cover that. With the test commit of A7 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail the named test. A1 - the result of the last write is not used; an exception, or a commit that returns false, counts as stored; each run is marked; the end is not stored. A2 - no text after a failed write; the advice to keep the file after each end, or after none; a missing file name shows as null; text 3 has no effect; text 3 also for an interrupted attempt. A3 - a failed read counts as no later backup; a backup at the same time counts as earlier; the advice is always keep, or always delete. A4 - text 1 also after a write that succeeded, which fails BackupHealthTest, the latest attempt shows its phase while it runs, and then its end and what stays
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-backup/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code. In the same commit add to its section Not covered - a result that the app could not save and the older record after it, which the section Attempt evidence of this card holds at its squash merge commit.
---

# T5-BACKUP-NOT-RECORDED

## Deliverable
Closes issue #1007. `BackupRun` uses the result of its last write, and the page Backup says so when that write failed. After the next start, an older record no longer tells the user to delete a file that can be the last good backup.

## Why
`BackupRun.store` ignores the result of `BackupAttemptStore.write` (`BackupRun.kt:52-53`). On a phone without free space the page then shows an older record after the next start, and nobody learned that.
One case can cost the user the last good backup:
1. An attempt fails with a known end, for example `Not enough space for the backup in the folder you chose`, and leaves an empty file.
2. The user picks the same file again. The app allows that, because the file is empty (`DocumentStore.kt:16`). The backup is verified, and no write of its attempt succeeds.
3. After the next start the page shows the first attempt again, and says of that file: `Delete it yourself if you do not need it`.

## Texts
Three texts are new. The owner has not seen them yet. `{name}` is the name of the file, or `the file you chose` if Android gave none.

| # | When | Text |
|---|---|---|
| 1 | The app could not store the end of a backup that was not verified | `The app could not save this result. When you open the app again, this page can show an older one` |
| 2 | The same after a verified backup | `The app could not save this result. When you open the app again, this page can show an older one. Keep {name}, because it is your last verified backup` |
| 3 | An attempt with a known end left an unfinished file, and a backup can have been verified after the start of that attempt | `The app could not confirm that {name} is a complete backup. It does not delete the file. Keep the file, because your last verified backup can be in it` |

In text 3 only the last sentence is new. If the page knows that no backup was verified later, it stays `Delete it yourself if you do not need it`. After an interrupted attempt or an error in the app the text stays as T5-BACKUP-ACTION made it.
IF the owner changes a word later, THEN a small card changes `BackupTexts.kt`.

## What the user sees when a write fails
| Write that fails | Until the app ends | After the next start of the app |
|---|---|---|
| The one at the start, or the mark before the first write to the file, and the end is stored | The result, as today | The result, as today |
| The end of a verified backup | `Encrypted backup verified` and text 2 | `The backup was interrupted`, and that the user keeps the file, as today. If only the write at the start succeeded: that the app has no record that this attempt wrote to the file, and that the user can delete it if it is empty, as today. The file of a verified backup is not empty. If no write succeeded: the attempt before it, with text 3 if that one left an unfinished file |
| The end of a backup that was not verified | The reason, what stays, and text 1 | The same as in the row above |
| The details of a verified backup | The result, as today | `Last verified backup` without a file name and without the number of inspections |

## Decisions
- **The page says it in the same process.** That is the only moment at which the app knows it. This answers the first question of the issue.
- **Only the last write counts.** It holds all facts of the attempt and replaces the two before it. So a start that could not be stored is no loss once the end is stored.
- **The heading of an interrupted attempt does not become verified.** This answers the second question of the issue, and it is the rule of T5-BACKUP-ACTION (D27). No stored value ties a receipt to its attempt, except the details, and they are missing in the same case. A rule on the two times could call a part of a file verified.
- **For the advice about the file, the two times are enough.** IF a backup was verified after an attempt with a known end had started, THEN it belongs to a later attempt that is not on record. Its file can be the one that the page names. So keep is right, whichever file it is. The rule only turns delete into keep. It deletes nothing and shows no value of the other row.
- **IF the page has not read the last verified backup, or cannot read it, THEN it says keep.** So for a moment after the page opens it can show text 3 and then `Delete it yourself if you do not need it`. The other order would show the dangerous advice first.
- **No second try.** A write that fails for lack of space fails again a moment later.
- **The tests add no test double.** They use `attempts` and `details` of `BackupRunRecordTest`, as the other tests of that class do.

## Device check (A5)
One run of the driver on the emulator, with the candidate APK and the command of `.claude/skills/verify-backup/SKILL.md`. The flow is a copy of `scripts/ui-verify-backup.ps1` in the lane folder, with the lines for three rows added. They stand after the line of the row `verified` and before the line that begins with `$started`. The copy of `ui-verify-steps.ps1` stands beside it. No script in the repository changes, so this card needs no selftest.
It is one run, so it is one hold of the emulator lock of this computer. The flow took 10 minutes on this computer on 2027-01-02, in the last run of T5-BACKUP-RESTORE-FLOW. The rows of this card add about 3 minutes (an estimate). Give the command a limit of 25 minutes.

| Row | Step before it | Met when |
|---|---|---|
| known-end | With the app stopped, write the record of an attempt of 29 December 2026 with the end CHECK_FAILED, the file a.mibk and an unfinished file. Then take the write right from the folder `shared_prefs` (`chmod 500`), start the app and open Backup | The page shows `The backup did not pass the check` and text 3 with a.mibk. It does not show `Delete it yourself` or text 1 |
| not-saved | Tap `Try again` and make a second backup in a new file | The page shows `Encrypted backup verified` and text 2 with the name of the new file |
| older-record | Give `shared_prefs` its old mode, stop the app, delete the second file, start the app and open Backup | The page shows `The backup did not pass the check` and text 3 again. It does not show `Encrypted backup verified` or a line that begins with `File: ` |

- The added lines put the old mode back also after an error. So the flow can put its folders back and compare them, as it does today.
- The added lines delete only the second file, also after an error. Its name is the one that the picker offered, and it was free just before Save. Each other new file stays, and the end of the flow reports it, as today.
- Attempt evidence holds the exit code, each row, the serial, the API level, the sha256 of the APK and of both scripts, the added lines, and the comparison with the scripts of the candidate. It shows added lines only.
- Look at the pictures of the three rows.
- Before the run, nothing may listen on 5037, 5580 or 5581 (`Get-NetTCPConnection`). IF a server or an emulator of the orchestrating session listens there, THEN the lane checks its command line, ends it by its pid and names it in the report. IF it belongs to anything else, THEN the lane stops and reports.

What the lane does when a row is not Met:
- The cause is in the code of this card: repair it, build the APK again and do the whole run again.
- The cause is a step or a wait of the added lines: correct it in the copy, name the change in Attempt evidence and do the whole run again. No check becomes weaker.
- The app stores the record although the folder takes no write: the lane stops before the ship and reports the mode of the folder and the record.
- IF the second whole run fails too, THEN the lane stops before the ship and reports both runs.

## Not proven
- A phone that is really full. The row not-saved takes away the write right in its place. In the source of Android for API 37, `commit` returns false in both cases, and the old record stays (`SharedPreferencesImpl.java`, lines 788-791 and 810-885). The emulator has API 35.
- After `commit` returned false, the new record can still be on the disk (`specs/tasks/T5-BACKUP-LAST-DETAILS.md`, Decisions). So texts 1 and 2 say `can`.
- A clock that was set back. The time of a later backup can then be before the start of the attempt, and the app ignores a receipt with a time after its clock (`BackupStatus.kt`). The page can then say `Delete it yourself`, as today.
- A restore after a backup without a record. A backup does not hold its own receipt, and the older record of an attempt stays on the device. The page can then say `Delete it yourself` about the file that the user restored, as today.
- What TalkBack says. Only the first line of the row is announced, as today. The new texts are lines below it.

## Order
After T5-BACKUP-RESTORE-FLOW, which brings the flow and its row `verified`. After T5-RESTORE-FLOW, because both closing commits set the Sync commit of verify-backup. T2-CAPTURE-UI and T7-SMOKE-POLISH allow a folder that holds these files, and neither may run beside this card.

## Size estimate
The prototype on b4995e997 changes 72 lines by `git diff --numstat`, 54 added plus 18 deleted. Added/deleted for each file: `BackupRun.kt` 6/6, `BackupHealth.kt` 7/4, `BackupTexts.kt` 7/3, `BackupScreen.kt` 1/1, `BackupRunRecordTest.kt` 12/0, `BackupHealthTest.kt` 13/2, `BackupTextsTest.kt` 8/2. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before the ship and reports. A split is R1 and R2 in one card, and R3 in a second one.

## Drafting evidence
2027-01-02, on b4995e997 with the prototype in a scratch worktree:
- `scripts/check-cards.ps1` passes with this card, exit code 0.
- RED: the three test files with a stub of the new signatures. The test part of `dod_command` exits 1, and 4 of 38 tests fail, each on an assertion:
  - BackupRunRecordTest, a result that could not be stored is marked, and a new process reads the record before it
  - BackupHealthTest, an end that could not be stored says so
  - BackupHealthTest, the page says that a file can be deleted only if it knows that no backup was verified after the attempt started
  - BackupTextsTest, each phase has the word of the design, and what stays is named
- GREEN: the whole `dod_command` exits 0. All 38 tests pass, lint reports no error, and the debug app is built.
- Mutants: 16, all in one Gradle run beside three unchanged copies that passed. Each of the 16 fails the test that `hygiene` names.
- The added lines of the device check fit in `scripts/ui-verify-backup.ps1` as 16 added lines without a syntax error. With stubs in place of the device they delete only the file with the name that the picker offered, also when a row fails.
- Not proven: no device ran the change or the three rows (A5). No run holds the change together with T5-RESTORE-FLOW. Its merge changed no file under android.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.
