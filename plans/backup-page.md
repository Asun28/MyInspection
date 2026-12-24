---
slug: backup-page
title: The Backup page and the parts that it needs, in cards of at most 120 lines
spec: context/DESIGN.md
size: T1
status: draft
created: 2026-12-24T00:00:00Z
---

# Backup page

This plan holds the page for a manual backup. It splits the item Backup page of `plans/backup-restore.md`, and it takes the backup part of the item Composition. The backup itself, the restore and its recovery task stay in that plan.
The sources are ADR-0002, ADR-0006 and the section Backup setup and health of `context/DESIGN.md`.

## What exists on a9b84ab3
- `VerifiedArchiveReceiptService` writes a receipt with the document, the start of the archive, the time of the verification, the scope, and the path and size of each file.
- No receipt holds the name of the document, the number of inspections, the size of the archive or a failed attempt.
- No page and no member of `AppServices` knows a backup. Nothing in the app sets a secure window, which `SensitiveSurfacePolicy` asks for on `BACKUP_PASSWORD`.
- The app has no foreground service. A backup ends when Android ends the process.

## Files that change
- T5-BACKUP-STATUS: core/application/BackupStatus.kt and BackupStatusTest.kt
- T5-BACKUP-PASSWORD adds feature/backup/BackupPassword.kt and BackupPasswordTest.kt
- T5-BACKUP-LAST-DETAILS adds feature/backup/BackupDetails.kt and BackupDetailsStoreTest.kt

## Order of work
| Card | Result | depends_on | Budget (prototype) |
|---|---|---|---|
| T5-BACKUP-STATUS | The last verified backup of all app data, with its times and its number of photo files | - | 120 (81) |
| T5-BACKUP-PASSWORD | Two equal entries give the new password to one run, the form then holds nothing of it, and the end of the run overwrites it | - | 120 (115) |
| T5-BACKUP-LAST-DETAILS | The time of the data, the number of inspections and the document name of the last backup, in a private file beside the id of its receipt | - | 120 (83) |

Each can start at once, beside the others.

## Cards that follow, not drafted yet
1. **Run**: the one backup run of the process, without a composable. It waits for T5-BACKUP-DOCUMENT, T5-BACKUP-CHECK-STORAGE and T5-BACKUP-ARCHIVED-PHOTOS of `plans/backup-restore.md`, for T5-BACKUP-PASSWORD and for T5-BACKUP-LAST-DETAILS.
   It passes the number of inspections of the snapshot through the result of the full backup, and it writes the details after a verified backup.
   It refuses a second start and holds the password from the start to the end, a cancel included. It enters `use` at once and makes no copy of the characters.
   It names the phases from the calls of the document access, because the full backup reports none. It counts the bytes of the archive.
   It keeps the latest attempt beside the last verified backup, with one text and one recovery for each failure. It names an unfinished document and private files that stay.
2. **Composition**: `AppServices` gets the run and the status, with one full backup for the process. It brings the Android form of the document access and the lines of both surface tests. It waits for card 1 and T5-BACKUP-STATUS.
3. **Page**: the row `Backup` on Settings and the page `BACKUP_SETTINGS` with its two permanent rows and the states of `context/DESIGN.md`. It says what a backup holds and leaves out. It waits for T2-CAP2-UI-SETTINGS and card 2.
4. **Password form**: the two fields in a secure window, paste, Show and Hide, and `There is no password recovery`. It waits for T5-BACKUP-PASSWORD and card 3.
   The form lives in `remember` only, without a Saver or a route argument. The page hides the entries when the app goes to the background and clears them when the user leaves. The device check shows empty entries after the activity was made again.
5. **Action**: `ACTION_CREATE_DOCUMENT` with the date and the time in the file name, the start, the phases and the result with its recovery. It waits for card 4.
   It takes the device evidence: a local folder and a USB drive in flight mode, a cloud provider that is offline, removed access, a full drive, an interrupted write, and the last verified backup after a failure.

## Points for the owner
The owner answered on 2026-12-24 (New Zealand time), in the orchestrating session. Point 3 and the scope of point 6 were asked later on the same day, and the answer was "yes yes".

1. Ruled: no release shows the Backup page before a restore works in the app. Until then, nobody has tested that a backup brings the data back.
2. Ruled: in the first version the user types the password for each backup, and the app refuses only an empty one. T5-BACKUP-PASSWORD does that and adds no text. Advice on the length would be a new text for `context/DESIGN.md`.
3. Ruled: the row `Last verified backup` also shows the time of the data, the number of inspections and the name of the document. `context/DESIGN.md` asks for them, and no receipt holds them. The run card keeps these three in a private file beside the id of the receipt. The time of the data is the start of the run, because the database is copied after it. A backup without that file, for example after a restore, shows only what its receipt holds.
4. Ruled: a backup goes on when the user leaves the app, with an Android foreground service. `context/DESIGN.md` says that it continues safely. The run card or a card of its own takes the service.
5. Ruled: a manual backup writes one new document, not a folder. ADR-0006 allows it, and `context/DESIGN.md` names only a folder picker. The folder picker stays for the automatic backup.
6. Ruled: the app never deletes the unfinished document of a manual backup. It names it, and the user deletes it. This differs from ADR-0006, section 4, and card 1 follows the ruling. An automatic backup still cleans up its own `.partial` files.
7. Ruled: settings, report PDFs and archived photos stay out of a new backup. The page says so for settings and report PDFs, and it names the older backup that holds the archived photos.

## Risks
- A second run with an overwritten password would write a backup that nobody can open. `RunPassword` refuses it.
- A Compose text field keeps a cleared text in its undo history. T5-BACKUP-PASSWORD deletes the history and tests it.
- After a restore, the status shows the receipts of the restored database, so an older backup or none.

## Proof
- T5-BACKUP-STATUS: its test on real SQLite in memory, a RED run first, and the mutants of the card.
- T5-BACKUP-PASSWORD: its JVM test with a walk through the fields of the form, a RED run first, and the mutants of the card.
