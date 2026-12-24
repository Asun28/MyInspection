---
id: T5-BACKUP-ARCHIVED-PHOTOS
title: A full backup leaves out an archived photo without its file if a valid receipt covers it, and still stops for every other missing file
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/media/archive/MediaArchiveLedger.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/DataSnapshot.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/DatabaseCheck.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/ArchivedPhotosBackupTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/DatabaseCheckTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/FullBackupTest.kt
  - specs/tasks/T5-BACKUP-ARCHIVED-PHOTOS.md
plan_ref: plans/backup-restore.md
sweep: "On df603323, git grep under android/core/src/main and android/app/src/main: recordAssetState has no caller, so nothing in the app archives a photo yet. selectArchivedAssetStates has one reader, MediaArchiveLedger.kt. checkDatabase has one caller, takeSnapshot. FullBackup.kt is the only caller of createVerifiedReceipt, with the scope Full."
requirements:
  - R1. WHEN an active photo has no file and archivedPhotosWithValidReceipt holds its path, takeSnapshot shall leave the path out of the backup.
  - R2. IF another active photo or an audio has no file, THEN takeSnapshot shall return MissingFiles with its path.
  - R3. WHEN an archived photo has its file, takeSnapshot shall put the file into the backup.
  - R4. archivedPhotosWithValidReceipt shall hold each archived photo that evaluateArchivedEligibility accepts and that has a live room and inspection.
  - R5. checkDatabase shall accept the absence of an active file under photos/ whose state is ARCHIVED in the checked database, and of no other active file.
  - R6. WHEN R2 names no missing file, IF the active paths of the copy differ from those of the live database, or the copy does not hold the state ARCHIVED of a photo that stays out, THEN takeSnapshot shall return DamagedDatabase.
forbid:
  - A change under android/core/src/main/sqldelight/ or to another frozen path
  - A second rule for a valid receipt beside evaluateArchivedEligibility, or a change to it
  - A write to local_asset_state or to a receipt, or a read of the states outside the transaction of the copy
non_goals:
  - "The name of the older backup on the Backup page, and the query for it: the page card of plans/backup-page.md"
  - "The archive of a photo, its deletion and its way back: T5-LOCAL-MEDIA-RETENTION"
  - "One missing photo that stops the whole backup: the owner ruled that it stays so for now"
  - "A check that the user still has the older document"
acceptance:
  - "A1 [R1][R3] ArchivedPhotosBackupTest - an older backup holds two photos. One is archived and its file is gone. The next backup is Verified and holds the database and the other photo. When the file is there again, a backup holds it (dod)."
  - "A2 [R2][R4] ArchivedPhotosBackupTest - MissingFiles names the photo, and nothing is written, in each of these cases: its receipt is revoked, lies after the clock, is of another property, or has another size or hash; its row has another hash; its state is PRESENT or RESTORING; its room is deleted (dod)."
  - "A3 [R6] ArchivedPhotosBackupTest - a driver that deletes the row or the state of the archived photo in the copy gives DamagedDatabase (dod)."
  - "A4 [R5] DatabaseCheckTest - with the state ARCHIVED a check with and without the path gives Complete, and a check with a path that no row names gives Incomplete. An absent photo with PRESENT or RESTORING gives Incomplete, and so does an absent audio with ARCHIVED (dod)."
  - "A5 [R1] copyDatabase reads the asset paths, the archived paths and the numbers in one transactionWithResult block, before the copy (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit changes only the three test files and needs no stub, because the tests name no new member. The tests of A1 to A4 fail on an assertion. The test of A2 fails there only on its last line, a backup that passes; the mutants prove its cases."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.*" --tests "nz.myinspection.core.media.archive.*"
dod_exit: 0
dod_assert: ArchivedPhotosBackupTest passes on SQLite files and real archives - a backup passes without an archived photo that an older backup holds, and still stops for every other missing photo. The other tests of the two packages pass. With the old main files the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - an archived photo counts as missing (A1); a file that is there stays out (A1); every absent file stays out (A2); the rule for a valid receipt is not asked (A2); a photo of a deleted room counts (A2); the check does not get the absent paths (A3); the check refuses an absent archived photo (A4); it accepts every absent file (A4); it accepts a file that no row names (A4); it refuses an archived photo that is there (A4); each state counts (A4); a state of audio counts (A4)
doc_sync: None after merge.
---

# T5-BACKUP-ARCHIVED-PHOTOS

## Deliverable
A full backup passes when the only files that are gone belong to archived photos with a valid receipt of an older backup.

## Why
T5-LOCAL-MEDIA-RETENTION will delete the file of an archived photo and keep its row. Today `takeSnapshot` returns `MissingFiles` for such a row, so every later backup would stop.
The owner ruled on 2026-12-24: archived photos stay out of a new backup, and the page names the older one that holds them. One missing photo still stops the whole backup, for now. Both rulings stand in `plans/backup-restore.md`.

## Where the fact stands
No new table, column or query is needed.
- `local_asset_state` holds a path with its state: PRESENT, ARCHIVED or RESTORING. The existing query `selectArchivedAssetStates` gives the archived ones.
- `verified_backup_receipt` and its entries hold the path, the hash and the size of each file of a verified backup.
- `evaluateArchivedEligibility` in `MediaArchiveLedger` decides whether a receipt covers an archived file.

## Decisions
- The state alone is not enough to leave a photo out. Without a valid receipt no backup is known that holds the photo, so the backup stops and names it.
- A photo with the state RESTORING counts as missing without its file. Its way back has not ended.
- Only a photo with a live room and inspection counts, because the ledger compares the hash of such owners only. No code of the app deletes a room. It deletes an inspection only as a draft, together with its photos.
- Only paths under `photos/` count, and the path decides, not the table. The ruling is about photos, and nothing archives audio. The schema would accept an audio row with a path under `photos/`, but no code of the app inserts an audio row.
- A missing file ends the snapshot before the check of the copy. So R2 comes before R6, as `MissingFiles` came before `DamagedDatabase` until now.
- A receipt that was verified after the clock does not count. So a phone clock that was set back can stop a backup until the clock is right.
- A restore calls `checkDatabase` without `absent`, because the file of the backup is all it has. It looks at the state and not at the receipts. A refusal there would lose the whole backup for a photo that is not in it.
- A backup also gives the absent paths. So the copy must name the same paths as the live database, and a restore of this backup later passes the same check.
- Two rows of photos can name one path. The check compares paths, so it does not see the loss of one of these rows alone. That was so before this card.
- An imported photo whose `content_hash` is the hash of its source gives HASH_MISMATCH in the ledger, so without its file it counts as missing. T5-LOCAL-MEDIA-RETENTION, A5, changes that rule, and this code follows it.

## Privacy
The new set holds paths and stays in the app. No log and no text gets them. `MissingFiles` holds paths today.

## Not proven
- A receipt says that the older document was right at its time. It does not say that the user still has it.
- The ledger runs four queries for each archived photo while the transaction of the copy is open. An earlier version, also with four, needed 1.0 to 1.3 s on a busy desktop, for 3000 archived photos in 20 receipts. No phone was measured.
- Nothing ran on Android. The tests use SQLite files on the desktop JVM.

## Order
- This card must merge before T5-LOCAL-MEDIA-RETENTION starts, because that card makes the first archived photo.
- The ruling also asks for the name of the older backup on the page before T5-LOCAL-MEDIA-RETENTION starts. The page card brings it with its query.
- The paths of T5-BACKUP-IO hold `core/application`, and those of T5-LOCAL-MEDIA-RETENTION hold `core/media/archive`. Neither runs at the same time as this card.

## Drafting evidence
Runs of 2026-12-24 with the Kotlin 2.4.10 compiler and TestNG, without Gradle. The `dod_command` was not run.
- RED, the tests alone: the four tests of A6 failed on an assertion, and 47 tests passed.
- GREEN, the prototype: 51 of 51 tests of eight classes passed. They cover the ledger, the snapshot, the check and the full backup.
- Mutants: 12 of 12 failed their named test, and each unchanged control passed.

## Size estimate
A prototype changes 104 lines by `git diff --numstat`, added/deleted: `MediaArchiveLedger.kt` 14/0, `DataSnapshot.kt` 9/7, `DatabaseCheck.kt` 5/3, `ArchivedPhotosBackupTest.kt` 55/0, `DatabaseCheckTest.kt` 9/0, `FullBackupTest.kt` 1/1.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two packages passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `ArchivedPhotosBackupTest`: `a backup leaves out an archived photo that an older backup holds, unless its file is there` | Pass. Mutants M1, M2, M7 and M10 fail it. |
| A2 | `ArchivedPhotosBackupTest`: `a photo without its file is missing if it is not archived or no valid backup holds it` | Pass. Mutants M3, M4 and M5 fail it on a case, and M1 and M7 on its last line. |
| A3 | `ArchivedPhotosBackupTest`: `a copy that lost the row or the state of an archived photo is refused` | Pass. M6 fails it for the lost row, and M8 for the lost state. |
| A4 | `DatabaseCheckTest`: `the file of an archived photo can be absent, and no other file` | Pass. Mutants M7 to M13 fail it. |
| A5 | `DataSnapshot.kt`, `copyDatabase`: line 45 opens the `transactionWithResult` block, line 46 reads the asset paths, the archived paths and the numbers, and line 48 copies the file in the same block | For the reviewer to read in the diff. |
| A6 | The `dod_command` on the test commit 98eaf55f, which has the main files of the base | Exit 1, 143 tests, 4 failed: the tests of A1 to A4, each on an assertion. |

The messages of the RED run (`java.lang.AssertionError`, paths and package names cut):
- A1 and A2, the last line: `Expected value to be of type <FullBackupResult$Verified>, actual <class FullBackupResult$NoSnapshot>.`
- A3: `DELETE FROM photo WHERE rel_path = '...' expected [DamagedDatabase] but found [MissingFiles(relPaths=[...])]`
- A4: `Expected value to be of type <DatabaseCheck$Complete>, actual <class DatabaseCheck$Incomplete>.`

Mutants, in one Gradle run on e5909e5c. Each mutant had its own copy of the four linked main files and the four test classes. The unchanged copy passed its 15 tests, and each mutant failed at least one:
- M1 an archived photo counts as missing; M2 a file that is there stays out; M3 every absent file stays out.
- M4 the rule for a valid receipt is not asked; M5 a photo of a deleted room counts; M6 the check does not get the absent paths.
- M7 the check refuses an absent archived photo; M8 it accepts every absent file; M9 it accepts a file that no row names; M10 it refuses an archived photo that is there.
- M11 each state counts; M12 a state of audio counts; M13 a check without the absent paths compares them.

Size by `git diff --numstat`, the card file not counted: 104 lines, main files 38 and test files 66.
