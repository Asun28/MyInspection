---
slug: backup-restore
title: A full backup that a user can make and restore, in cards of at most 120 lines
spec: docs/adr/0006-offline-security-backup-hardening.md
size: T2
status: draft
created: 2026-12-24T00:00:00Z
---

# Backup and restore

This plan splits T5-BACKUP-IO. ADR-0002, ADR-0006 and [the design](../context/DESIGN.md#offline-and-data-protection-experience) stay the requirement sources.
Format v1 and its full package do not change. The cards for one property (format v2) come later.

## What exists on 059d8eae
- Format v1 with its writer and reader, `VerifiedArchiveReceiptService` and its port `ArchiveStore`.
- `LocalSecretBox`, `AppStoragePolicy`, `SensitiveSurfacePolicy` and the startup recovery list of `ApplicationAssembly`.
- No code of the app calls the writer, the reader or the receipt service. A user can make no backup today.

## What a run showed on 2026-12-23 and 2026-12-24 (desktop JVM, SQLite 3.51.3, no phone)
- A v1 package gave back all 22 tables of schema v8 with equal rows, the rows of `notice_delivery_correction` included.
- A package without that table also got a verified receipt. It opened at version 8, and a read of the corrections failed with `no such table`.
- A copy of the main database file lost a committed row in WAL mode and kept it in TRUNCATE mode.
- `photo.content_hash` of an imported photo is the hash of its source file. As the hash of a package entry it makes the writer refuse the package.
- `File.deleteRecursively` of Kotlin deleted a photo outside the folder, through a junction inside it.

## Order of work
| Card | Result | depends_on | State |
|---|---|---|---|
| T5-STAGING-FOLDER | A private folder for one run. It is empty after a failure, or the caller learns that a file stays | - | Registered |
| T5-RESTORE-UNPACK | A checked archive beside the live data | T5-STAGING-FOLDER | Registered |
| T5-BACKUP-ASSET-PATHS-SQL | The query that lists each file of an active photo or audio row | - | Registered. Frozen path: the owner approved its text on 2026-12-24 |
| T5-BACKUP-SNAPSHOT | The database and its files at one moment | T5-BACKUP-ASSET-PATHS-SQL, T2-CAP2-DB-JOURNAL-MODE | Registered |
| T5-BACKUP-DATABASE-CHECK | A database that lacks a table, a column or a file is refused, in a backup and in a restore, and its numbers are known | T5-BACKUP-SNAPSHOT | Registered |
| T5-BACKUP-SNAPSHOT-CHECK | A copy gives no snapshot if its schema or its active asset paths differ, or if it holds another number of properties, tenancies, inspections or templates than the live database. A copy with other rows in equal numbers passes | T5-BACKUP-DATABASE-CHECK | Registered |
| T5-BACKUP-CHECK-STORAGE | A full disk that prevents creation or reading of the comparison database gives Failed, and not DamagedDatabase | T5-BACKUP-SNAPSHOT-CHECK | Registered |
| T5-BACKUP-FULL-RUN | One verified full archive with its receipt | T5-BACKUP-SNAPSHOT, T5-STAGING-FOLDER | Registered |
| T5-BACKUP-DOCUMENT-ERRORS | Each exception of a document provider has a reason, by its system error before its text | - | Registered |
| T5-BACKUP-DOCUMENT-STORE | An archive in one empty document, on the way in and out. The first failure has the reason | T5-BACKUP-DOCUMENT-ERRORS | Registered |
| T5-BACKUP-DOCUMENT | The archive in a document that the user chose, and a report if the run tried to write and has no verified backup | T5-BACKUP-SNAPSHOT-CHECK, T5-BACKUP-FULL-RUN, T5-BACKUP-DOCUMENT-STORE | Registered |
| T5-BACKUP-ARCHIVED-PHOTOS | A backup leaves out an archived photo without its file if a valid receipt covers it, and still stops for every other missing file | - | Registered |
| T5-BACKUP-CLEANUP-GUARD | A photo cleanup deletes no file while a backup writes its archive, and runs again later (issue #838) | T5-BACKUP-INSPECTION-COUNT | Registered |
| T5-BACKUP-FIXTURE-NO-SYNC | Only tests: the database of the fixture DataFixture does not wait for the disk, so ten test classes take less time | T5-BACKUP-SNAPSHOT | Registered |
| T5-RESTORE-SWAP-DISK | File operations of a swap that each can fail or be the last one in a test | T5-RESTORE-UNPACK | Registered |
| T5-RESTORE-SWAP-BACK | A start that finds an unfinished restore puts every old file back | T5-RESTORE-SWAP-DISK, T5-STAGING-FOLDER | Registered |
| T5-RESTORE-SWAP-FORWARD | A start that finds a confirmed restore replaces the live data once, or puts every old file back | T5-RESTORE-SWAP-BACK, T5-RESTORE-UNPACK | Registered |
| T5-RESTORE-SWAP-REQUEST | One rename confirms a restore. A second request is refused until the first has ended | T5-RESTORE-SWAP-FORWARD | Registered |
| T5-RESTORE-SWAP-CHECK | The swap checks the restored database and its photos in the live place | T5-RESTORE-SWAP-REQUEST, T5-BACKUP-ARCHIVED-PHOTOS | Registered |
| T5-RESTORE-REPORT-RECEIPTS | A restore deletes the report receipts in the restored database, so that a report can be made again. It merges before the Restore page | T5-RESTORE-SWAP-CHECK | Registered |
| T5-RESTORE-SWAP | The app ends an open restore at its start, before it opens the database | T5-RESTORE-SWAP-CHECK, T2-CAP2-DB-KEEP-DAMAGED-FILE | Registered |
| T5-RESTORE-REMINDERS | A planned reminder shows only if the data of the app still holds its inspection with the same due date. It merges before the Restore page | - | Registered |
| T5-RESTORE-QUIET-WRITES | The app asks for a restore only after its own writes have ended, and it writes on if the request does not stand | T5-RESTORE-SWAP | Registered |
| T5-RESTORE-QUIET-PHOTOS | A restore also waits for the file of a photo, because the file and its record are one write of the app. It merges before the Restore page | T5-RESTORE-QUIET-WRITES | Registered |
| T5-RECORDS-CLOSED-WARNING-2 | The screen "Records are closed" warns the user against clearing the data of the app (issue 920) | - | Registered |
| T5-INSTALL-INTERNAL-ONLY | The manifest keeps the app off an SD card or USB drive that is used as internal storage. It merges before the first release | - | Registered |
| T5-RESTORE-TEXTS | Each way that a restore can fail has a text and one next step | T5-RESTORE-UNPACK, T5-RESTORE-SWAP | Registered |
| T5-RESTORE-CANCEL-READ | The app reads a chosen document on a thread of its own, so a cancel never waits for the app that provides it | T5-RESTORE-UNPACK | Registered |
| T5-RESTORE-FILES | Core checks a backup file beside the live data, and counts what both hold | T5-RESTORE-UNPACK, T5-BACKUP-DATABASE-CHECK | Registered |
| T5-RESTORE-FILES-REQUEST | Core asks for the restore of exactly the backup that the last check found good | T5-RESTORE-FILES, T5-RESTORE-QUIET-WRITES | Registered |
| T5-RESTORE-RUN | The one restore run of the process: its state, its password and the check of a backup | T5-RESTORE-FILES-REQUEST, T5-RESTORE-TEXTS | Registered |
| T5-RESTORE-COMMIT | The user commits or cancels a checked backup. The process ends as soon as the request can stand | T5-RESTORE-RUN, T5-RESTORE-CANCEL-READ | Registered |
| T5-RESTORE-COMPOSITION | The app holds the one restore run on its own database and folders, and it can end its process and open again | T5-RESTORE-COMMIT, T5-BACKUP-COMPOSITION | Registered |
| T5-RESTORE-END | After a restore the app says once which data it has now, before it shows a page | T5-RESTORE-COMPOSITION | Registered |
| T5-RESTORE-FORM | The document that the user chose for a restore, the entry of its password, and what the page offers next | T5-RESTORE-RUN | Registered |
| T5-RESTORE-FORM-PICKER | The form opens one picker at a time, and it keeps a chosen document until its name is there | T5-RESTORE-FORM | Registered |
| T5-RESTORE-PAGE-CHOOSE | The page Restore up to a checked backup, in a debug build: the picker, the password, the check and its refusals. It asks for no restore | T5-RESTORE-COMPOSITION, T5-RESTORE-FORM-PICKER, T5-BACKUP-PAGE, T5-BACKUP-ENTRY-FORM | Registered |
| T5-RESTORE-PAGE-CONFIRM | The page Restore from a good backup on, in a debug build: what the restore does, the typed word, the request and the end of the process. The first real restore runs in its device check | T5-RESTORE-PAGE-CHOOSE, T5-RESTORE-PREFLIGHT, T5-RESTORE-END, T5-BACKUP-ACTION | Registered |
| T5-RESTORE-FLOW | The flow of a restore in the repository, from the choice of a backup to the text after the next start, with the skill verify-restore and one full selftest | T5-BACKUP-RESTORE-FLOW, T5-RESTORE-PAGE-CONFIRM | Registered |
| T5-RESTORE-PREFLIGHT | What the user reads before the confirmation: the backup, its numbers beside the live ones, and what the restore does | T5-RESTORE-FORM, T5-BACKUP-PAGE-FACTS, T5-BACKUP-ACTION | Registered |
| T5-RESTORE-FINISHED-COUNT | Before a restore the page says how many inspections are finished in the backup and on this device, and that a later finish is taken back (issue #1027) | T5-RESTORE-PREFLIGHT, T5-RESTORE-PAGE-CONFIRM, T5-RESTORE-FLOW | Registered |

T5-BACKUP-IO names ten of these cards as its first part. This table is the full list.

## Cards that follow, not drafted yet
- **Composition**: one `FullBackup` for the process, and the commands for the pages. T5-RESTORE-SWAP brings the recovery task. The staging folder of a backup is `staging/backup`, never `staging` itself, because the report import keeps its markers there.
  It gives the backup the path of the database that the app opened, and a test shows that the two are one file.
  It reads the free space again immediately before it asks for the replacement (ADR-0006, section 4).
  The driver of the live database keeps a damaged file since T2-CAP2-DB-KEEP-DAMAGED-FILE (merged). The recovery task opens files with the same callback.
- **Backup page**: `ACTION_CREATE_DOCUMENT` with a file name that holds the date and the time, the password twice with the text that nobody can recover it, and the phases.
  It shows what the backup holds and leaves out, its size, the last verified backup and the latest attempt. It names an unfinished file that the user must delete, but only if the result of T5-BACKUP-DOCUMENT says so. After a failure before the write, the document can be an older, whole backup.
  It brings the Android form of `DocumentAccess`: mode `wt` and a sync before the close of a file. It needs a Settings page.
  `plans/backup-page.md` splits this item into cards. Its card Composition takes the `FullBackup` of the process and the Android form of `DocumentAccess`.
- **Restore page**: `ACTION_OPEN_DOCUMENT`, the password, the date and the numbers of the backup beside the numbers of the live data, the advice to make a backup first, and the typed word `RESTORE`.
  For `PASSWORD_NOT_ACCEPTED` it names both causes: a wrong password and a damaged file. For `filesStay` it says that private files of the backup are still in the app and that a restart retries the cleanup. T5-RESTORE-TEXTS of the table above has these texts. T5-RESTORE-PAGE-CHOOSE of the table above is the first part of this page, and T5-RESTORE-PAGE-CONFIRM is the second part.
  It unpacks into `staging/restore` with T5-RESTORE-FILES, which also has the numbers. Before it asks for the swap it stops new writes and waits until each write that began has ended, the photo files outside the write gate included. `ApplicationAssembly.retire()` does not wait. T5-RESTORE-QUIET-WRITES of the table above adds that for the write gate and the photo cleanup, and T5-RESTORE-QUIET-PHOTOS for the photo files. A later write would be lost.
  It ends the process after the answer STANDS and after each other end that can stand (T5-RESTORE-COMMIT). After the restart it shows the end of the swap with T5-RESTORE-END: restored, not restored, or too little space. It takes the end and `filesStay` from the swap that the recovery task made. If there is no end, nothing was restored, and it says so. Then it calls `forgetEnd`.
- **Archived photos**: T5-BACKUP-ARCHIVED-PHOTOS leaves them out of a new backup. The Backup page names the older backup that holds them; its card brings the query. Both merge before T5-LOCAL-MEDIA-RETENTION starts.
- **T5-BACKUP-SNAPSHOT-REFERENCE**: the private snapshot reference that T5-PROPERTY-SNAPSHOT-CLOSURE expects from T5-BACKUP-IO. T5-BACKUP-IO closes only after it.
- **T5-BACKUP-IO** keeps the automatic backup into a folder with the saved password.

## Decisions
The lines that name a ruling hold an answer of the owner of 2026-12-24 (New Zealand time), in the orchestrating session.
- The database copy runs inside one transaction that changes nothing. ADR-0006 allows a file copy only behind a write barrier. The online backup of SQLite has no Android API, and `VACUUM INTO` needs Android 11.
- A restore swaps at the next start and not beside an open database. So no writer, worker or connection is open, and `AppComposition` keeps its one composition per process.
- The swap deletes no old file before `RESTORED` is on the disk, and it copies nothing. The name of one folder in `restore-journal` is the state, and the rename to `RESTORED` is the one moment at which the new data counts.
- The order of the renames of the swap is fixed. A start that finds an unfinished swap reads from it which folder got the last file, and syncs that folder first. In another order a power cut could take both names of a file.
- A start that finds a confirmed restore begins it. A start that finds a swap that had begun puts the old data back and does not go on. A check that ends the process would otherwise run at each start.
- No page and no worker gets the database before the recovery has completed. Until then only the swap opens it, for its check and to delete the report receipts. With too little space the restore ends, and the user starts it again. If it waited, a later start would replace newer work.
- The check of T5-BACKUP-DATABASE-CHECK runs twice in a restore: before the user confirms, and in the swap after the renames.
- A backup compares the numbers of its copy with the live database (T5-BACKUP-SNAPSHOT-CHECK). A restore has nothing to compare, so the Restore page shows the numbers and the user confirms them.
- One missing photo file refuses the backup, as ADR-0006 requires. The result names each file. Ruling: yes, for now.
- Ruling: a photo that T5-LOCAL-MEDIA-RETENTION archived stays out of a new backup, and the Backup page names the older backup that holds it.
- Settings are not in a backup of this version: the photo quality, the capture defaults and the record of the reminders shown. They stay as they are on the phone that restores, so a new phone has their first values.
- Ruling: settings and report PDFs stay out of a backup, and the Backup page says so.
- Ruling: after a restore the app deletes the report receipts in the unpacked database, so that a report can be made again. Old report PDFs on the phone stay, and the backup file keeps its receipts (T5-RESTORE-REPORT-RECEIPTS).
- The app never deletes the document of a manual backup. The picker cannot prove that this run created it or that no other program holds it. Ruling: the page names the unfinished file, and the user deletes it. This differs from ADR-0006, section 4, which asks the app to try the delete first.
- The app writes only into a document that gives no byte when it looks, so it does not destroy an older backup that the user picked. It cannot stop another program that writes at the same time, and it cannot see content that the provider hides.
- The code lies in `core.application`, because it needs the one database of `ApplicationAssembly`.

## Where each part of T5-BACKUP-IO goes
| Old item | New place |
|---|---|
| A1 full backup, phases, receipt | The T5-BACKUP cards of the table above; the phases and states on the page: Backup page |
| A1 no v1 property export, v1 property restore refused | T5-RESTORE-UNPACK (R3); no card offers the export. This differs from ADR-0006, section 3, which keeps the v1 export of one property on the page. A1 of T5-BACKUP-IO asks for the difference |
| A2 staging, verify before replace, rollback after each failed step and after a killed process | T5-STAGING-FOLDER, T5-RESTORE-UNPACK, T5-BACKUP-DATABASE-CHECK, T5-RESTORE-SWAP-BACK, T5-RESTORE-SWAP-FORWARD, T5-RESTORE-SWAP-CHECK |
| A3 distinct failures | T5-BACKUP-FULL-RUN (data), T5-BACKUP-DOCUMENT-ERRORS and T5-BACKUP-DOCUMENT-STORE (document), T5-RESTORE-UNPACK (archive); saved password, locked device and lost key: T5-BACKUP-IO |
| A3 no secret in a log or a package | No card of this plan writes a log; T5-BACKUP-IO keeps it for the saved password |
| A4 flight mode | Evidence of the two pages on a device; no other card opens a network connection |
| A5 the format stays the authority | The cards that write or read an archive use `BackupWriter` and `BackupReader`. No card changes a file under `core/backup/format` |
| A6, R1 background, saved password | T5-BACKUP-IO |
| A7, R2 one moment | T5-BACKUP-SNAPSHOT with one second connection. The test with each writer (capture, finalize, retention): T5-BACKUP-IO |
| A8, R3 single document: change, short read, removed access, low space | T5-BACKUP-DOCUMENT-ERRORS, T5-BACKUP-DOCUMENT-STORE and T5-BACKUP-DOCUMENT with a document in memory, and T5-BACKUP-FULL-RUN with a changed archive. The evidence with a real provider: Backup page |
| A8, R3 folder with `.partial`: safe rename or copy, second check, cleanup by the mark of the app at the next maintenance, a reason code without private data after a failed cleanup | T5-BACKUP-IO, with a real provider |
| Weekly and after finalize, lasting folder permission, one queue, notice when the access is lost (ADR-0002) | T5-BACKUP-IO |
| Nobody can recover the password: say it when the user sets one (ADR-0002) | Backup page; for the saved password T5-BACKUP-IO |
| The last verified backup keeps its state after a failure, and a leftover is named to the user | T5-BACKUP-DOCUMENT gives the result, the Backup page shows it |
| Free space of `max(512 MiB, 10%)` before the commit | T5-RESTORE-UNPACK (R5, R6), the composition before it asks for the replacement, T5-RESTORE-SWAP-REQUEST (R3), and T5-RESTORE-SWAP-FORWARD (R4) after the restart, before the first live rename |
| Explicit limits of the manifest size and the number of files, with hostile tests | The size: `BackupManifestTest` and `BackupWriterTest` of the format. The number: T5-RESTORE-UNPACK (R4), as many as the format can hold. `BackupWriter` refuses a larger manifest before its first byte, so a restore accepts the number of files of each backup |
| Maintenance mode, restore journal, reopen, mark, then delete the old data | T5-RESTORE-SWAP-BACK, T5-RESTORE-SWAP-FORWARD, T5-RESTORE-SWAP-CHECK and T5-RESTORE-SWAP; the message in Maintenance: T5-RECORDS-CLOSED-WARNING-2 |
| Matrix of format, scope and schema versions | T5-BACKUP-DATABASE-CHECK (newer and older schema), T5-RESTORE-UNPACK (scope, unknown format) |
| Date and extent of the loss before a restore, and the advice to make a backup first | Restore page |
| Leftover staging after a killed process | The next use of `StagingFolder` and T5-RESTORE-SWAP-REQUEST (R7) at each start retry the cleanup |
| The private snapshot reference for T5-PROPERTY-SNAPSHOT-CLOSURE | T5-BACKUP-SNAPSHOT-REFERENCE |
| Full round on a device: backup, read back, clear, restore | Restore page |

## Files that change
- android/core/src/main/kotlin/nz/myinspection/core/application/StagingFolder.kt (T5-STAGING-FOLDER)
- android/core/src/main/kotlin/nz/myinspection/core/application/RestorePackage.kt (T5-RESTORE-UNPACK)
- android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq (T5-BACKUP-ASSET-PATHS-SQL)
- android/core/src/main/kotlin/nz/myinspection/core/application/DataSnapshot.kt (T5-BACKUP-SNAPSHOT, T5-BACKUP-SNAPSHOT-CHECK, T5-BACKUP-CHECK-STORAGE)
- android/core/src/main/kotlin/nz/myinspection/core/application/DatabaseCheck.kt (T5-BACKUP-DATABASE-CHECK, T5-BACKUP-CHECK-STORAGE)
- android/core/src/main/kotlin/nz/myinspection/core/application/FullBackup.kt (T5-BACKUP-FULL-RUN)
- android/core/src/main/kotlin/nz/myinspection/core/application/SwapDisk.kt (T5-RESTORE-SWAP-DISK)
- android/core/src/main/kotlin/nz/myinspection/core/application/RestoreSwap.kt (T5-RESTORE-SWAP-BACK, T5-RESTORE-SWAP-FORWARD, T5-RESTORE-SWAP-REQUEST, T5-RESTORE-SWAP-CHECK, T5-RESTORE-REPORT-RECEIPTS, T5-RESTORE-QUIET-WRITES)
- android/core/src/main/kotlin/nz/myinspection/core/application/ApplicationAssembly.kt (T5-RESTORE-QUIET-WRITES)
- android/core/src/main/kotlin/nz/myinspection/core/application/PhotoRun.kt (T5-RESTORE-QUIET-PHOTOS)
- android/app/src/main/kotlin/nz/myinspection/app/media/CameraPhotos.kt and PhotoRuntimeStorage.kt (T5-RESTORE-QUIET-PHOTOS)
- android/app/src/main/kotlin/nz/myinspection/app/platform/composition/ (T5-RESTORE-SWAP)
- android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ReminderWorker.kt (T5-RESTORE-REMINDERS)
- android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestoreTexts.kt (T5-RESTORE-TEXTS, T5-RESTORE-FORM, T5-RESTORE-END)
- android/app/src/main/kotlin/nz/myinspection/app/feature/restore/CancellableDocument.kt (T5-RESTORE-CANCEL-READ)
- android/core/src/main/kotlin/nz/myinspection/core/application/RestoreFiles.kt (T5-RESTORE-FILES, T5-RESTORE-FILES-REQUEST)
- android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestoreRun.kt (T5-RESTORE-RUN, T5-RESTORE-COMMIT)
- android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt and RestoreComposition.kt (T5-RESTORE-COMPOSITION)
- android/app/src/main/kotlin/nz/myinspection/app/MainActivity.kt and feature/restore/RestoreNotice.kt (T5-RESTORE-END)
- android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestoreForm.kt (T5-RESTORE-FORM, T5-RESTORE-FORM-PICKER)
- android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestoreScreen.kt, and the page in navigation/AppHost.kt and AppNavigation.kt (T5-RESTORE-PAGE-CHOOSE)
- android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestoreScreen.kt, ui/theme/FieldLedgerControls.kt and one line of navigation/AppHost.kt (T5-RESTORE-PAGE-CONFIRM)
- scripts/ui-verify-restore.ps1, scripts/ui-verify-steps.ps1, .claude/skills/verify-restore/SKILL.md, .claude/skills/verify-backup/SKILL.md and docs/DELIVERY-CHAINS.md (T5-RESTORE-FLOW)
- android/app/src/main/kotlin/nz/myinspection/app/feature/restore/RestorePreflight.kt (T5-RESTORE-PREFLIGHT, T5-RESTORE-PAGE-CONFIRM), and the function time in feature/backup/BackupHealth.kt (T5-RESTORE-PREFLIGHT)
- android/core/src/main/kotlin/nz/myinspection/core/application/DatabaseCheck.kt and RestoreFiles.kt, and the texts in feature/restore/RestorePreflight.kt (T5-RESTORE-FINISHED-COUNT)
- android/app/src/main/AndroidManifest.xml and android/app/build.gradle.kts (T5-INSTALL-INTERNAL-ONLY)
- android/app/src/main/kotlin/nz/myinspection/app/AppRoot.kt (T5-RECORDS-CLOSED-WARNING-2)
- android/app/src/main/kotlin/nz/myinspection/app/export/backup/ (T5-BACKUP-DOCUMENT-ERRORS, T5-BACKUP-DOCUMENT-STORE, T5-BACKUP-DOCUMENT)

## Risks
- After a restore, an inspection with archived photos has no report receipt. Its report can be made again only when its photos are back from the older backup. An old PDF stays on the phone, but the app does not open it. The owner sees this before T5-LOCAL-MEDIA-RETENTION starts.
- An app version without T2-CAP2-DB-KEEP-DAMAGED-FILE deletes a damaged database file (issue #773), and a later open creates an empty one. No check can see that loss afterwards: an empty database is also the state of a new user. A backup of it goes into another document than an older backup, within the two limits of the empty check above.
- T5-BACKUP-ASSET-PATHS-SQL changes a frozen path. The owner approved one exact text. If another text is necessary, the card stops until the owner rules again, and so do T5-BACKUP-SNAPSHOT, T5-BACKUP-DATABASE-CHECK, T5-BACKUP-SNAPSHOT-CHECK, T5-BACKUP-FULL-RUN and T5-BACKUP-DOCUMENT.
- No card of this plan has run on Android. The two pages take that evidence.
- `BackupWriter` accepts two paths that differ only in case, and a restore refuses them on a file system that ignores case. The ids of the app are lower case. The card that connects the camera to `CameraPhotoIngestPipeline` (wave 2b of `plans/capture-2.md`) must take the photo id from `Uuid7Generator` too.
- After T5-LOCAL-MEDIA-RETENTION archives a photo, its row stays active without a file. Then T5-BACKUP-SNAPSHOT refuses every later backup. So T5-BACKUP-ARCHIVED-PHOTOS merges before that card starts, and so does the name of the older backup on the page.
- Report PDFs are not in a v1 package, but their receipts are in the database. After a restore without T5-RESTORE-REPORT-RECEIPTS, on a phone without the PDFs, `ReportPublisher` answers `ReceiptTaken` for each audience and quality that was exported before the backup. So the app cannot make that report again.
  `cleanupEligible` also counts these receipts, so it accepts the archive of photos although no report file is on the phone. That card merges before the Restore page.
- The swap is safe only on a file system that writes a rename whole. Ext4 with a journal (a run on Linux 6.6) and f2fs (its sources) do that. The sources of Android 8.0 and 14 format the internal storage as one of them.
  Android 8.0 formats an adopted SD card or USB drive as ext4 without a journal. Android 8.1 formats it with a journal. The manifest keeps the app and its data off such a volume (`internalOnly`, T5-INSTALL-INTERNAL-ONLY). The developer option "Force allow apps on external" switches that off.
  On a volume without a journal a power cut during a restore can leave a file or a folder with two names or with none. Then the app stays closed with the old data out of reach, old data is lost, or old and new data count together. ADR-0006, section 4, does not allow the last one.
  This is a known limit. The owner accepted it on 2026-12-25 for an app that is on such a volume in spite of the manifest (ADR-0006, section 4), and no card repairs it. A repair of two names deletes a live name before `RESTORED`, and nothing repairs a file without a name. This line replaces the card that T5-RESTORE-SWAP-BACK announces.
  After a reinstall the user can restore the backup file again, but the old data is gone. No phone ran any of this.
- Reminders that are planned in WorkManager stay after a restore. Without T5-RESTORE-REMINDERS one can show for a property that the backup does not hold.

## Proof
- Each card: its unit tests, a RED run first, and its R4 mutants.
- The two pages: a run on a device with a real document provider.
- The swap: a test numbers the operations of `SwapDisk` in a run without a fault. Each in turn is the last one of the process, or fails. The next start without a fault then has wholly old or wholly new data. Windows and Linux prove the order of the operations. Only a device proves the renames between its folders and the end of each connection.
