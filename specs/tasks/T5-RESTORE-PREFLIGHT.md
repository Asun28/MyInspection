---
id: T5-RESTORE-PREFLIGHT
title: Before a restore the app can say what the backup holds beside this device, and what the restore does to the data
status: todo
depends_on: [T5-RESTORE-FORM, T5-BACKUP-PAGE-FACTS, T5-BACKUP-ACTION]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestorePreflight.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/backup/BackupHealth.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/restore/RestorePreflightTest.kt
  - specs/tasks/T5-RESTORE-PREFLIGHT.md
plan_ref: plans/backup-restore.md
sweep: "On c8369e17f with the prototypes of the cards before it: BackupHealth.time is private, and git grep 'ofPattern' finds no other code of the app that writes a date with a clock for a page. BackupHeader.readFrom accepts only BackupFormat.FORMAT_VERSION, and unpackFullBackup refuses each scope but Full. So a backup that is ready always has that format and all app data. RestoreSwap.request and the swap at the next start both refuse below 512 MiB of free space (roomFor in RestorePackage.kt). git grep 'Replace all data on this device' finds nothing under android, and context/DESIGN.md has 'Replace records and photos on this device' (lines 1259, 1261 and 1288). This card reads RestoreTexts.document and does not change RestoreTexts.kt."
requirements:
  - R1. The app shall give the name of the file, the time at which the backup was made, a warning that changes saved while it ran may not be in it, the scope and the format of a backup that is ready.
  - R2. The app shall give the numbers of properties, inspections and photo files of the backup beside those of this device. It shall say that it counted this device during the check.
  - R3. The app shall say that the restore deletes the records and photos on this device and puts those of the backup in their place, that what is not in the backup is lost, and that this cannot be undone.
  - R4. The app shall say that settings and report PDFs are not in the backup, that both stay on this device, that the app no longer opens the report PDFs that it made before, and where the user can generate a report again.
  - R5. The app shall say how much free space the restore needs, that the provider of the file need not stay connected, and that the app closes.
  - R6. Only the word RESTORE in capital letters shall confirm, with or without spaces around it.
  - R7. The four other texts of the confirmation shall read "Back up current data first", "Replace records and photos on this device", "Type RESTORE to confirm" and "Restore in progress".
forbid:
  - A page or a button that asks for the restore
  - A change to RestoreRun.kt, to RestoreTexts.kt, which T5-RESTORE-END can change at the same time, to core, to a file under scripts/ or .claude/ except the Sync commit that doc_sync names, to context/DESIGN.md or to a frozen path, a new dependency or a new permission
  - Any use of a physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The second half of the page: T5-RESTORE-PAGE-CONFIRM"
  - "A backup of one property, which format 1 does not have"
acceptance:
  - "A1 [R1][R2] RestorePreflightTest, the user reads what the backup is, and its numbers beside those of this device (dod)."
  - "A2 [R3][R4][R5][R6][R7] RestorePreflightTest, only the word RESTORE confirms, and the page says what the restore does (dod)."
  - "A3 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the test and the final signatures, the lists are empty, and each word confirms. Both tests fail on an assertion."
  - "A4 BackupHealth.kt is under verify-backup. Attempt evidence holds one run of the merged backup flow with the line of flow-large-end.diff on the candidate APK, with exit 0. It holds the sha256 of that copy and its comparison with the merged script, which shows one added line and no other change (reviewer-verified against the diff)."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.restore.*" --tests "nz.myinspection.app.feature.backup.BackupHealthTest" :app:lintDebug :app:assembleDebug
dod_exit: 0
dod_assert: Every test of the package feature.restore and BackupHealthTest pass, lint reports no error and the debug app is built. With the test commit of A3 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the line says Data up to, the warning about changes during the backup is lost, the numbers of the backup and of this device change places, a number stands on the line of another one, the time is another one, the line about the count is lost (A1); small letters confirm, a longer text confirms, a space at the start refuses, a space at the end refuses, only a String confirms, a line about the effects is lost, the button has the old text (A2)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-backup/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code. IF another lane changed that file in the meantime, THEN pull first and change only that line.
---

# T5-RESTORE-PREFLIGHT

## Deliverable
`RestorePreflight.kt` with its texts. `BackupHealth.time` becomes public, so that both pages write a time in the same way. No page uses the class yet.

## The texts
`Replace records and photos on this device`, `Back up current data first`, `Restore in progress` and the word `RESTORE` are those of `context/DESIGN.md`. The others were decided on 2026-12-30 under the delegation of the owner, who gets the list (decision D2, 2.9). The two texts with the mark (new) were changed on 2027-01-01 under the same delegation, and the owner has not seen them.
- "Backup made 29 December 2026, 14:05. Changes saved while that backup ran may not be in it" (new). The older text said "Data up to" that time
- "All app data, format 1"
- "Properties: 2 in the backup, 4 on this device", and the same for "Inspections" and "Photo files"
- "The app counted the data of this device when it checked the backup"
- "The restore deletes the records and photos on this device and puts those of the backup in their place"
- "Records and photos that are not in the backup are lost. This cannot be undone"
- "Settings and report PDFs are not in the backup. Both stay on this device" (new). The older text said it only of settings
- "The app no longer opens the report PDFs that it made before the restore. For an inspection in the backup, you can generate the report again on the page of its property"
- "The restore needs 540 MB of free space"
- "The app has copied the backup, so the restore works without the provider of the file"
- "The app closes for the restore. Open it again if it does not open by itself"
- "Type RESTORE to confirm"

## The data of the user
This card reads two numbers objects and a time, and gives texts. It writes nothing, deletes nothing, opens nothing and starts no work, so no step of it can fail for the data or the password. It has no result to check and no button to tap twice. The user decides by these texts. So each text about the data must be true, and a test of core shows what it says:

| The text | What makes it true | Test |
|---|---|---|
| Backup made {time}, and the warning | The time is the one of the manifest. `FullBackup.kt` (line 47) takes it after the copy of the database and the hash of the photos, and the app writes on meanwhile. So it is not the time of the data, as `BackupStatus.kt` says | RestoreFilesTest, `the numbers of a backup stand beside the live ones, and the check changes no live file`, for the time of the manifest. The order in `FullBackup.kt` by reading |
| The numbers | Core counts the backup after its check, and this device in the same step | RestoreFilesTest, `the numbers of a backup stand beside the live ones, and the check changes no live file` |
| Records and photos are replaced | The swap takes the database and the folder of the photos, and nothing else | RestoreCheckTest, `the database and the photos of a backup replace the old ones, and an older schema is migrated` |
| This cannot be undone | The first start after a good swap deletes the old data | RestoreBackTest, `after the end the new data stays, and a failed deletion does not keep the app closed` |
| Settings stay on this device | `restoreSwap` gets no path of a preferences file | None. By reading `RestoreSwapTask.kt`. T5-RESTORE-PAGE-CONFIRM shows it on the emulator |
| Report PDFs stay on this device, and the app no longer opens them | The swap deletes the rows of the stored reports in the restored database and no file | RestoreCheckTest, `a restore deletes the report receipts and no other row or file, so a report can be made again` |
| 540 MB of free space | Core refuses below 512 MiB, when the user confirms and again at the next start | RestoreRequestTest, `without the free space nothing is asked`; RestoreSwapTest, `data that cannot be used stays out of the live place` |
| Works without the provider | The request and the swap use the unpacked copy | RestoreFilesTest, `after a request that does not stand the same backup can be asked for again, and the next start has its data` |
| The app closes | The process ends after each request that can stand | RestoreRunTest, `a request that can stand ends the process, and the page never says that the data is unchanged` |

**A start that Android makes** changes none of these texts. A good backup lives only in the process that checked it. IF a reminder or the daily photo cleanup starts a new process, THEN no backup is ready and no page shows these lines.

## Decisions
- **Records and photos go, settings and the files of the reports stay.** A file of an earlier report stays in the private storage of the app, and the app does not find it any more. A copy that the user saved in another place is not touched.
- **The next step for a report** is the page of the property. T3-REPORT-SHEET (merged) lists each finished inspection there with `Generate PDF`.
- **The page does not say `Data up to`.** The page Backup says it with the start of the run, which is earlier (`plans/backup-page.md`, ruling 3). A file does not hold that start. So this page names the time of the manifest as what it is, and warns.
- **`All app data` stays in the line of the format.** `context/DESIGN.md` asks for this name of the scope beside a full backup, and the page Backup uses it with the same meaning. The line about settings and report PDFs says what it does not hold, in the words of the page Backup.
- **540 MB** are the 512 MiB (537 MB) that core asks for, rounded up, in the unit that Android shows.
- **A file without a name** gives "The file you chose has no name" in place of the first line.
- **Spaces around RESTORE are ignored**, as for `CLEAR`, because some keyboards add one. `context/DESIGN.md` (confirmation-input) asks for an exact match. Decided under the delegation, not seen by the owner.
- **The numbers of this device are those of the check.** `context/DESIGN.md` says for `preflight-summary`: "Must be recomputed before commit". The same row says that a stale replacement preview blocks the restore and offers Refresh. This form does neither. Decided under the delegation, not seen by the owner. Core looks again before the commit at what can make a restore fail or use wrong data: the free space, the identity of the checked backup, and writes that still run. It does not count again. A count needs a new call in core and would only change a number that the line above it already dates. The user gets new numbers with Cancel and a new check. A count again at the return to the page is a follow-up issue, which the lane opens.
- **The counts can be one write apart.** Core counts with several reads, so a write during the check can move one of them.
- **An archived photo is not in the numbers**, because its file is not on the device. No build archives photos yet. T5-LOCAL-MEDIA-RETENTION has to say here that a restore needs the older backup too.
- **The texts stand in `RestorePreflight`, not in `RestoreTexts`.** Only the page with a good backup uses them, and this card then shares no file with T5-RESTORE-END. Decision D29 of 2027-01-01, so that both cards can run at the same time.
- **`BackupHealth.time` becomes public** instead of a second formatter. So this card changes a file that verify-backup covers, and A4 asks for one run of its flow. The plan of decision D15 says that this card needs no emulator. It did not count that rule.

## Device check
One run of the merged backup flow on the APK of the `dod_command`, as `.claude/skills/verify-backup/SKILL.md` describes, with a new output directory outside every checkout. Run it with `-Flow` on a copy of `scripts/ui-verify-backup.ps1` in the lane folder, with `flow-large-end.diff` of this prototype put in. It adds one line before the row `large-end` and changes none. The script of the candidate stays as merged. Without that line the merged script stops at `large-end` since T5-BACKUP-ACTION: at font scale 2 no place of the page shows both lines that the row compares. That is a limit of the row and no fault of the page. IF T5-BACKUP-RESTORE-FLOW is merged first, THEN run the script of the repository without a copy. It uses the data that the flow makes, puts the first state back and compares it. No page of this card is there to look at.
The rows are `settings`, `backup`, `negative`, `left-backup`, `interrupted` (the one that shows a time of `BackupHealth.time`), `large`, `large-end` and `returned`.
1. Take the emulator lock `D:/k/emulator.lock`. The driver starts an adb server and an emulator of its own, and it stops while something listens on 5037, 5580 or 5581 (`Get-NetTCPConnection`). IF a server or an emulator of the orchestrating session listens there, THEN the lane checks its command line, ends it by its pid and names it in the report. IF it belongs to anything else, THEN the lane stops and reports.
2. Record the serial, the API level, the APK sha256, each output row and the exit code.

The candidate changes no file of the meta layer, so `CLAUDE.md` asks for no full selftest. For the Sync commit in the closing commit the lane runs `pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7`.

IF a row fails on the time of a backup, THEN the lane repairs it within `allow_paths`. IF the cause is a step or a wait of the added line, THEN the lane corrects it in the copy, names the change in the evidence, and runs the whole flow again. It drops no row and makes no check weaker. The added line scrolls at most 25 small steps and needs about 23 of them (an estimate from the times of the run of T5-BACKUP-ACTION). IF they are too few, THEN the lane takes 40, as T5-BACKUP-RESTORE-FLOW does. IF it fails on a system dialog of the emulator, THEN the lane runs the flow again. IF the cause is in another file, THEN the lane stops and reports. This card changes no flow.

## Not proven
- How the lines look on a page, and what a screen reader says. T5-RESTORE-PAGE-CONFIRM shows them.
- That the restored data is there after a real restore on Android. T5-RESTORE-PAGE-CONFIRM shows that.

## Order
It starts after T5-BACKUP-ACTION, because both change `BackupHealth.kt`. T5-RESTORE-FORM and T5-BACKUP-PAGE-FACTS are merged. It can run beside T5-RESTORE-END, T5-RESTORE-PAGE-CHOOSE and T2-CAP2-DB-BEGIN-GUARD: they share no file with it. The emulator takes one card at a time. T5-RESTORE-PAGE-CONFIRM waits for it.

## Drafting evidence
Checked on 2027-01-01 by reading and with `git apply`. The prototype applies on fcb7732e6 with the branch of T5-RESTORE-FORM-PICKER and the prototype of T5-BACKUP-ACTION, with and without those of T5-RESTORE-END and T5-RESTORE-PAGE-CHOOSE. On 2027-01-01 at 15:25Z the main files of both features compiled with Kotlin 2.4.10 and without Gradle, and the 6 tests of RestorePreflightTest and BackupHealthTest passed. The output is in `ev/compile-d29.txt` of the folder below. It differs from the prototype of 2026-12-30 in the text of the button, in the two texts with the mark (new), and in the place of the texts: they moved from `RestoreTexts.kt` to `RestorePreflight.kt`, and the test names them there.
The merged backup flow with the line of `flow-large-end.diff` ran on a simulated app with T5-BACKUP-ACTION, with and without the button Restore: it ended with each row Met. The merged script alone failed there. The output is in `ev/flow-large-end.txt` beside the draft in `D:/Projects/AIDLC/_local/orch-2027-01-01/cards-MI/T5-RESTORE-PREFLIGHT`. A simulated app says nothing about the real one.
Runs of 2026-12-30 with the older texts. Their output is on file in `D:/Projects/MyInspection/_local/orch-2026-12-28/next-restore/T5-RESTORE-PREFLIGHT/ev`:
- RED, the stub of A3, with the Kotlin 2.4.10 compiler and TestNG: both tests of `RestorePreflightTest` failed on an assertion.
- Mutants: 12 of 12 and the stub failed the test that the front matter names. In that stack the class had a third test, which T5-RESTORE-PAGE-CONFIRM adds.
- Gradle on fbbad9a6f, with every test of the `dod_command` of that day: exit code 0 after 728 s, 12 tests in 5 classes. Gradle on cfd35fbc0 with all restore and backup prototypes: exit code 0 after 745 s, and the debug app was built. Lint was in neither run.

On 2027-01-01 a second judge put `proto-2.diff` on 9fde53400 with the branches of T5-BACKUP-ACTION (e18141201) and T5-RESTORE-PAGE-CHOOSE (7c50612e8). It adds one line to the test, for a space before the word. The same way without Gradle passed the same 6 tests, and a mutant that refuses that space failed the test of A2.

Without a run on file: lint and Gradle on this form, and the mutants of the three changed texts.

## Size estimate
The prototype (`proto-2.diff`) changes 69 lines by `git diff --numstat`, added/deleted.
- Main source, 42: `RestorePreflight.kt` 40/0, `BackupHealth.kt` 1/1.
- Tests, 27: `RestorePreflightTest.kt` 27/0.

The budget of 120 is the stop limit of the owner. The card file does not count. 51 lines are left for a review repair.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports. The split is then: the numbers and the facts of the backup (`RestorePreflight.backup` and `numbers`, `BackupHealth.time`, the test of A1) in this card, and the effects with the confirmed word (`EFFECTS`, `isConfirmed`, the test of A2) in a second one.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, the named tests pass, lint reports no error and the debug app is built.

## Attempt evidence
Test commit `df4a8b3e240f8f98bdfab600466500ef32abc15c`. Run commit `a1e29d1c6`. Later commits change only this card file.

| Item | Proof | Result |
|---|---|---|
| A1 | RestorePreflightTest, first test, in the DoD; the six mutants A1 each fail it | pass |
| A2 | RestorePreflightTest, second test, in the DoD; the seven mutants A2 each fail it | pass |
| A3 | `dod_command` on the test commit, 2027-01-01T20:04:42Z to 2027-01-01T20:13:29Z | exit 1, 22 tests, 2 failed |
| DoD | `dod_command` on the run commit, 2027-01-01T20:13:56Z to 2027-01-01T20:20:34Z | exit 0, 22 tests, 0 failed, lint and the debug app built |
| A4 | Backup flow `backup-1a` below | exit 0, every row Met |

### RED (A3)
Both tests of RestorePreflightTest failed on an assertion, and the other 20 tests passed.
- First test: `expected [[File: a.mibk, Backup made 29 December 2026, 14:05. Changes saved while that backup ran may not be in it, All app data, format 1]] but found [[]]`.
- Second test: `expected [[RESTORE,  RESTORE, RESTORE ]] but found [[, RESTOR, restore, RESTORE,  RESTORE, RESTORE , RESTORE IT]]`.

### Mutants and guards
One Gradle run on the run commit. The unchanged copy passed. Each mutant failed the test beside it. The one guard of the change is the confirmed word; its looser and stricter forms are the mutants A2-small, A2-longer, A2-space-start, A2-space-end and A2-only-string.

| Mutant | Failed test |
|---|---|
| A1-data-up-to | `the user reads what the backup is, and its numbers beside those of this device` |
| A1-no-warning | `the user reads what the backup is, and its numbers beside those of this device` |
| A1-swapped | `the user reads what the backup is, and its numbers beside those of this device` |
| A1-other-line | `the user reads what the backup is, and its numbers beside those of this device` |
| A1-other-time | `the user reads what the backup is, and its numbers beside those of this device` |
| A1-no-count-line | `the user reads what the backup is, and its numbers beside those of this device` |
| A2-small | `only the word RESTORE confirms, and the page says what the restore does` |
| A2-longer | `only the word RESTORE confirms, and the page says what the restore does` |
| A2-space-start | `only the word RESTORE confirms, and the page says what the restore does` |
| A2-space-end | `only the word RESTORE confirms, and the page says what the restore does` |
| A2-only-string | `only the word RESTORE confirms, and the page says what the restore does` |
| A2-effect-lost | `only the word RESTORE confirms, and the page says what the restore does` |
| A2-old-button | `only the word RESTORE confirms, and the page says what the restore does` |

### Backup flow (A4)
Run `backup-1a`, 2027-01-01T20:41:23Z to 2027-01-01T20:46:17Z, driver exit 0, last line of the driver `job: 0 left`. Emulator Pixel_6, serial emulator-5580, API 35. APK sha256 `b5fddc549fbefc800c3b1d83275915cb45977ee49a5691d76974b6cd0d7ba429`, built by the DoD on the run commit.
The merged `scripts/ui-verify-backup.ps1` has sha256 `60b5b46d691b9cde5c59388949fd29e3e6bdc48d8d577a6f2748f4e099ad784e`, the copy `3e1d93d0e132b3d0f9c65efe67be6120224de3dfeea5f8ca27b1edbdc9b0059d`. Their comparison shows one added line before the row `large-end`, and no other change. It is the line of `flow-large-end.diff`:

```text
Dev shell settings put system font_scale 1.0; Restart "echo $([Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes(($xml -replace 'true', 'false')))) | base64 -d | run-as nz.myinspection.app sh -c 'cat > $record'"; Tap 'Backup'; Await $last; Dev shell settings put system font_scale 2.0; Start-Sleep 4; foreach ($n in 1..25) { Dump; if ((Check 'seen:The backup was interrupted') -and (Check 'seen:Backups are encrypted') -and (High 'Backups are encrypted') -eq (High 'The backup was interrupted')) { break }; Dev shell input swipe 540 1100 540 1030 800; Start-Sleep 1 } # the attempt again, but without an unfinished file: with the long text of it no place of the page shows both lines of Reach whole. Small steps, because one swipe of Reach can go past the place
```

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| settings | above:Backup|Photo quality, seen:Backup, once:Properties, once:Schedule, no:Latest attempt | above:Backup|Photo quality=True, seen:Backup=True, once:Properties=True, once:Schedule=True, no:Latest attempt=True | settings.png sha256 `9d65419fc62099617cfb4fa179d90e0b02523d7810db2b21b1798750b9421fae` | Met |
| backup | seen:Backup, above:Last verified backup|No verified backup yet, above:No verified backup yet|Latest attempt, above:Latest attempt|No record of a backup attempt, above:No record of a backup attempt|What a backup holds, seen:Includes all app data and media, seen:Settings and report PDFs are not in the backup, seen:Backups are encrypted, no:Couldn, no:Schedule, no:Photo quality | seen:Backup=True, above:Last verified backup|No verified backup yet=True, above:No verified backup yet|Latest attempt=True, above:Latest attempt|No record of a backup attempt=True, above:No record of a backup attempt|What a backup holds=True, seen:Includes all app data and media=True, seen:Settings and report PDFs are not in the backup=True, seen:Backups are encrypted=True, no:Couldn=True, no:Schedule=True, no:Photo quality=True | backup.png sha256 `b4a77f4d5be2e6dbcd260ae2f5588c418699ef46236e4387f9c4143c4f602db7` | Met |
| negative | above:Latest attempt|Last verified backup must exit 1 | exit 1, ASSERT FALSE above:Latest attempt|Last verified backup | negative.png sha256 `b4a77f4d5be2e6dbcd260ae2f5588c418699ef46236e4387f9c4143c4f602db7` | Met |
| left-backup | once:Backup, once:Photo quality, once:Schedule, no:Latest attempt | once:Backup=True, once:Photo quality=True, once:Schedule=True, no:Latest attempt=True | left-backup.png sha256 `78651803650fb1e4bf9df2253d05d224f176d79b2da10c5883499897082dbe21` | Met |
| interrupted | above:Last verified backup|No verified backup yet, above:Latest attempt|The backup was interrupted, above:The backup was interrupted|Started 29 December 2026, 21:05, seen:The app could not confirm that a.mibk is a complete backup, no:No record, no:Couldn | above:Last verified backup|No verified backup yet=True, above:Latest attempt|The backup was interrupted=True, above:The backup was interrupted|Started 29 December 2026, 21:05=True, seen:The app could not confirm that a.mibk is a complete backup=True, no:No record=True, no:Couldn=True | interrupted.png sha256 `2a9ed5cb3889f5460989b479f1a79892244007f06f9a0e4f2155c2eab5340b51` | Met |
| large | seen:Backup, above:Last verified backup|No verified backup yet | seen:Backup=True, above:Last verified backup|No verified backup yet=True | large.png sha256 `6b8f0fa5cf218455a7b672da0da08056fa4d53cbbfe8c5f9ae6f6c17719e0a1f` | Met |
| large-end | seen:Backups are encrypted, no:Couldn | seen:Backups are encrypted=True, no:Couldn=True | large-end.png sha256 `a5322ac86a27949823a810acbc048b380c29284f2ae36e565498579aff6298f8` | Met |
| returned | once:Backup, once:Photo quality, once:Schedule, no:Latest attempt | once:Backup=True, once:Photo quality=True, once:Schedule=True, no:Latest attempt=True | returned.png sha256 `fd4ead6ba53f06305688a3800fe4b6a60248069df55e7e3d061828d6a99d4617` | Met |
| video | finished file that lasts to the returned tap (159.2 s) | 165.1 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `7fa168943d7a4ab38c17173f94d491be72dea80a661255893f16ce53d60bd1e7` | Met |

With exit 0 the flow found the files of the app and the font scale as before.

### Follow-up
Issue 1013: a count again at the return to the page.
