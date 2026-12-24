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

T5-BACKUP-IO names these cards as its first part, except T5-BACKUP-CHECK-STORAGE, T5-BACKUP-ARCHIVED-PHOTOS and T5-BACKUP-CLEANUP-GUARD.

## Cards that follow, not drafted yet
- **T5-RESTORE-SWAP**: a `StartupRecoveryTask` that puts the unpacked data in place of the live data before the app opens its database.
  It renames the old data aside, renames the new data into its place, opens and checks the new database and its files, marks the end, and then deletes the old data (ADR-0006, section 4).
  It reads the free space (ADR-0006, section 4) before the first rename, because time has passed since the user confirmed. With too little space it changes nothing.
  It goes on after a crash. A failed rename or a failed check puts the old data back.
  A file counts as moved only if it is provably absent. A file whose existence cannot be read counts as present, and the run then changes and deletes nothing.
- **Composition**: the recovery task in `AppComposition`, both folders from `AppStoragePolicy`, one `FullBackup` for the process, and the commands for the pages.
  It gives the backup the path of the database that the app opened, and a test shows that the two are one file.
  It reads the free space again immediately before it asks for the replacement (ADR-0006, section 4).
  The driver of the live database keeps a damaged file since T2-CAP2-DB-KEEP-DAMAGED-FILE (merged). The recovery task opens files with the same callback.
- **Backup page**: `ACTION_CREATE_DOCUMENT` with a file name that holds the date and the time, the password twice with the text that nobody can recover it, and the phases.
  It shows what the backup holds and leaves out, its size, the last verified backup and the latest attempt. It names an unfinished file that the user must delete, but only if the result of T5-BACKUP-DOCUMENT says so. After a failure before the write, the document can be an older, whole backup.
  It brings the Android form of `DocumentAccess`: mode `wt` and a sync before the close of a file. It needs a Settings page.
  `plans/backup-page.md` splits this item into cards. Its card Composition takes the `FullBackup` of the process and the Android form of `DocumentAccess`.
- **Restore page**: `ACTION_OPEN_DOCUMENT`, the password, the date and the numbers of the backup beside the numbers of the live data, the advice to make a backup first, and the typed word `RESTORE`.
  For `PASSWORD_NOT_ACCEPTED` it names both causes: a wrong password and a damaged file. For `filesStay` it says that private files of the backup are still in the app and that a restart retries the cleanup.
  It then restarts the app and shows the result of the swap.
- **Archived photos**: T5-BACKUP-ARCHIVED-PHOTOS leaves them out of a new backup. The Backup page names the older backup that holds them; its card brings the query. Both merge before T5-LOCAL-MEDIA-RETENTION starts.
- **T5-BACKUP-SNAPSHOT-REFERENCE**: the private snapshot reference that T5-PROPERTY-SNAPSHOT-CLOSURE expects from T5-BACKUP-IO. T5-BACKUP-IO closes only after it.
- **T5-BACKUP-IO** keeps the automatic backup into a folder with the saved password.

## Decisions
The lines that name a ruling hold an answer of the owner of 2026-12-24 (New Zealand time), in the orchestrating session.
- The database copy runs inside one transaction that changes nothing. ADR-0006 allows a file copy only behind a write barrier. The online backup of SQLite has no Android API, and `VACUUM INTO` needs Android 11.
- A restore swaps at the next start and not beside an open database. So no writer, worker or connection is open, and `AppComposition` keeps its one composition per process.
- The check of T5-BACKUP-DATABASE-CHECK runs twice in a restore: before the user confirms, and in the swap after the renames.
- A backup compares the numbers of its copy with the live database (T5-BACKUP-SNAPSHOT-CHECK). A restore has nothing to compare, so the Restore page shows the numbers and the user confirms them.
- One missing photo file refuses the backup, as ADR-0006 requires. The result names each file. Ruling: yes, for now.
- Ruling: a photo that T5-LOCAL-MEDIA-RETENTION archived stays out of a new backup, and the Backup page names the older backup that holds it.
- Settings are not in a backup of this version: the photo quality, the capture defaults and the record of the reminders shown. They stay as they are on the phone that restores, so a new phone has their first values.
- Ruling: settings and report PDFs stay out of a backup, and the Backup page says so.
- The app never deletes the document of a manual backup. The picker cannot prove that this run created it or that no other program holds it. Ruling: the page names the unfinished file, and the user deletes it. This differs from ADR-0006, section 4, which asks the app to try the delete first.
- The app writes only into a document that gives no byte when it looks, so it does not destroy an older backup that the user picked. It cannot stop another program that writes at the same time, and it cannot see content that the provider hides.
- The code lies in `core.application`, because it needs the one database of `ApplicationAssembly`.

## Where each part of T5-BACKUP-IO goes
| Old item | New place |
|---|---|
| A1 full backup, phases, receipt | The T5-BACKUP cards of the table above; the phases and states on the page: Backup page |
| A1 no v1 property export, v1 property restore refused | T5-RESTORE-UNPACK (R3); no card offers the export. This differs from ADR-0006, section 3, which keeps the v1 export of one property on the page. A1 of T5-BACKUP-IO asks for the difference |
| A2 staging, verify before replace, rollback after each failed step and after a killed process | T5-STAGING-FOLDER, T5-RESTORE-UNPACK, T5-BACKUP-DATABASE-CHECK, T5-RESTORE-SWAP |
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
| Free space of `max(512 MiB, 10%)` before the commit | T5-RESTORE-UNPACK (R5, R6), the composition before it asks for the replacement, and T5-RESTORE-SWAP after the restart, before the first rename |
| Explicit limits of the manifest size and the number of files, with hostile tests | The size: `BackupManifestTest` and `BackupWriterTest` of the format. The number: T5-RESTORE-UNPACK (R4), as many as the format can hold. `BackupWriter` refuses a larger manifest before its first byte, so a restore accepts the number of files of each backup |
| Maintenance mode, restore journal, reopen, mark, then delete the old data | T5-RESTORE-SWAP; the message in Maintenance: composition |
| Matrix of format, scope and schema versions | T5-BACKUP-DATABASE-CHECK (newer and older schema), T5-RESTORE-UNPACK (scope, unknown format) |
| Date and extent of the loss before a restore, and the advice to make a backup first | Restore page |
| Leftover staging after a killed process | The next use of `StagingFolder` and T5-RESTORE-SWAP at each start retry the cleanup |
| The private snapshot reference for T5-PROPERTY-SNAPSHOT-CLOSURE | T5-BACKUP-SNAPSHOT-REFERENCE |
| Full round on a device: backup, read back, clear, restore | Restore page |

## Files that change
- android/core/src/main/kotlin/nz/myinspection/core/application/StagingFolder.kt (T5-STAGING-FOLDER)
- android/core/src/main/kotlin/nz/myinspection/core/application/RestorePackage.kt (T5-RESTORE-UNPACK)
- android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq (T5-BACKUP-ASSET-PATHS-SQL)
- android/core/src/main/kotlin/nz/myinspection/core/application/DataSnapshot.kt (T5-BACKUP-SNAPSHOT, T5-BACKUP-SNAPSHOT-CHECK, T5-BACKUP-CHECK-STORAGE)
- android/core/src/main/kotlin/nz/myinspection/core/application/DatabaseCheck.kt (T5-BACKUP-DATABASE-CHECK, T5-BACKUP-CHECK-STORAGE)
- android/core/src/main/kotlin/nz/myinspection/core/application/FullBackup.kt (T5-BACKUP-FULL-RUN)
- android/app/src/main/kotlin/nz/myinspection/app/export/backup/ (T5-BACKUP-DOCUMENT-ERRORS, T5-BACKUP-DOCUMENT-STORE, T5-BACKUP-DOCUMENT)

## Risks
- An app version without T2-CAP2-DB-KEEP-DAMAGED-FILE deletes a damaged database file (issue #773), and a later open creates an empty one. No check can see that loss afterwards: an empty database is also the state of a new user. A backup of it goes into another document than an older backup, within the two limits of the empty check above.
- T5-BACKUP-ASSET-PATHS-SQL changes a frozen path. The owner approved one exact text. If another text is necessary, the card stops until the owner rules again, and so do T5-BACKUP-SNAPSHOT, T5-BACKUP-DATABASE-CHECK, T5-BACKUP-SNAPSHOT-CHECK, T5-BACKUP-FULL-RUN and T5-BACKUP-DOCUMENT.
- No card of this plan has run on Android. The two pages take that evidence.
- `BackupWriter` accepts two paths that differ only in case, and a restore refuses them on a file system that ignores case. The ids of the app are lower case. The card that connects the camera to `CameraPhotoIngestPipeline` (wave 2b of `plans/capture-2.md`) must take the photo id from `Uuid7Generator` too.
- After T5-LOCAL-MEDIA-RETENTION archives a photo, its row stays active without a file. Then T5-BACKUP-SNAPSHOT refuses every later backup. So T5-BACKUP-ARCHIVED-PHOTOS merges before that card starts, and so does the name of the older backup on the page.
- Report PDFs are not in a v1 package. A restored app makes a report again from its data.

## Proof
- Each card: its unit tests, a RED run first, and its R4 mutants.
- The two pages: a run on a device with a real document provider.
