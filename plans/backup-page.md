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
- T5-BACKUP-INSPECTION-COUNT: core/application/DataSnapshot.kt, FullBackup.kt and FullBackupTest.kt, and export/backup/DocumentBackupTest.kt
- T5-BACKUP-PHASES adds export/backup/ReportingDocument.kt and its test
- T5-BACKUP-ONE-RUN adds feature/backup/OneRun.kt and its test
- T5-BACKUP-OUTCOME adds export/backup/BackupOutcome.kt and its test
- T5-BACKUP-ATTEMPT adds feature/backup/BackupAttempt.kt and its test
- T5-BACKUP-RUN adds feature/backup/BackupRun.kt and its test
- T5-BACKUP-RUN-RECORD: feature/backup/BackupRun.kt, a comment of BackupAttempt.kt, and BackupRunTest.kt. It adds BackupRunRecordTest.kt
- T5-BACKUP-TEXTS adds feature/backup/BackupTexts.kt and its test
- T5-BACKUP-SERVICE adds feature/backup/BackupService.kt, its test and a debug probe. It changes the main and the debug manifest
- T5-BACKUP-PAGE-FACTS adds feature/backup/BackupHealth.kt and its test. It adds texts to BackupTexts.kt
- T5-BACKUP-PAGE adds feature/backup/BackupScreen.kt, scripts/ui-verify-backup.ps1 and .claude/skills/verify-backup/SKILL.md. It changes BackupTexts.kt, navigation/AppHost.kt, AppNavigation.kt, FieldLedgerNavigationBarTest.kt and docs/DELIVERY-CHAINS.md
- T5-BACKUP-DESTINATION adds feature/backup/BackupDestination.kt and its test. It changes BackupHealth.kt, BackupTexts.kt and BackupHealthTest.kt
- T5-BACKUP-ENTRY-FORM adds feature/backup/BackupEntryForm.kt. It changes BackupPassword.kt, BackupScreen.kt, BackupTexts.kt, BackupPasswordTest.kt, BackupTextsTest.kt and .claude/skills/verify-backup/SKILL.md
- T5-BACKUP-ACTION changes BackupDestination.kt, BackupEntryForm.kt, BackupHealth.kt, BackupScreen.kt, BackupTexts.kt, BackupDestinationTest.kt, BackupHealthTest.kt, BackupTextsTest.kt, StoragePlacesTest.kt and .claude/skills/verify-backup/SKILL.md
- T5-BACKUP-RESTORE-FLOW adds scripts/ui-verify-steps.ps1. It changes scripts/ui-verify-backup.ps1, .claude/skills/verify-backup/SKILL.md and .claude/skills/verify-main-screen/SKILL.md
- T5-BACKUP-NOT-RECORDED changes BackupRun.kt, BackupHealth.kt, BackupTexts.kt, BackupScreen.kt, BackupRunRecordTest.kt, BackupHealthTest.kt and BackupTextsTest.kt
- T5-BACKUP-ANDROID-DOCUMENT adds export/backup/AndroidDocuments.kt and its test. It adds one line to StoragePlacesTest.kt
- T5-BACKUP-COMPOSITION: platform/composition/AppComposition.kt, the callers of its compose in the tests and in one debug probe, and both surface tests. It adds platform/composition/BackupComposition.kt
- T5-BACKUP-FIRST-FILE adds the debug probe platform/composition/BackupProbeActivity.kt, with its lines in the debug manifest and in StoragePlacesTest.kt

## Order of work
| Card | Result | depends_on | Budget (prototype) |
|---|---|---|---|
| T5-BACKUP-STATUS | The last verified backup of all app data, with its times and its number of photo files | - | 120 (81) |
| T5-BACKUP-PASSWORD | Two equal entries give the new password to one run, the form then holds nothing of it, and the end of the run overwrites it | - | 120 (115) |
| T5-BACKUP-LAST-DETAILS | The time of the data, the number of inspections and the document name of the last backup, in a private file beside the id of its receipt | - | 120 (83) |
| T5-BACKUP-INSPECTION-COUNT | The number of inspections of the snapshot in the result of a verified backup | - | 120 (30) |
| T5-BACKUP-PHASES | The phase and the bytes of a backup, from the calls on its document | - | 120 (88) |
| T5-BACKUP-ONE-RUN | One run at a time, with the password from its start to its end, and with a fixed order at the end | - | 120 (92) |
| T5-BACKUP-OUTCOME | One outcome for each result of a document backup | T5-BACKUP-INSPECTION-COUNT | 120 (65) |
| T5-BACKUP-ATTEMPT | The latest attempt in a private file | T5-BACKUP-OUTCOME | 120 (87) |
| T5-BACKUP-RUN | The backup run of the process in memory: its phase, its bytes, its end and what stays | T5-BACKUP-PHASES, T5-BACKUP-ATTEMPT, T5-BACKUP-ONE-RUN | 120 (101) |
| T5-BACKUP-RUN-RECORD | The attempt and the details of a verified backup on disk, so that a new process knows them. The document counts as unfinished only from the open for writing on | T5-BACKUP-RUN | 120 (86) |
| T5-BACKUP-TEXTS | One text and one recovery for each outcome, in one file. The owner approves the new texts first | T5-BACKUP-OUTCOME, T5-BACKUP-PHASES | 120 (82) |
| T5-BACKUP-SERVICE | The foreground service that protects a backup after the user left the app | T5-BACKUP-TEXTS | 120 (101) |
| T5-BACKUP-PAGE-FACTS | The lines of the two permanent rows of the page. The owner approves the new texts first | T5-BACKUP-RUN, T5-BACKUP-STATUS, T5-BACKUP-LAST-DETAILS, T5-BACKUP-TEXTS | 120 (100) |
| T5-BACKUP-PAGE | The page with its two rows and what a backup holds. Only a debug build has its row on Settings. The skill verify-backup with its flow | T5-BACKUP-COMPOSITION, T5-BACKUP-PAGE-FACTS, T3-REPORT-PAGE-OPEN | 120 (110) |
| T5-BACKUP-DESTINATION | The file name with date and time, the refused folders and the three refusals of a start, without a screen | T5-BACKUP-PASSWORD, T5-BACKUP-PAGE-FACTS | 120 (89) |
| T5-BACKUP-ENTRY-FORM | The two password fields in a secure window, the question before Back, and the place for the button of the page Restore. It starts nothing | T5-BACKUP-PAGE, T5-BACKUP-PASSWORD | 120 (86) |
| T5-BACKUP-ACTION | The picker, the start, the phases and the result with one next step | T5-BACKUP-ENTRY-FORM, T5-BACKUP-DESTINATION | 120 (106) |
| T5-BACKUP-RESTORE-FLOW | The backup flow of the repository has the rows of the password form, of one real backup and of the button Restore, with its steps in a file of their own | T5-BACKUP-ENTRY-FORM, T5-BACKUP-ACTION, T5-RESTORE-PAGE-CHOOSE | 120 (63) |
| T5-BACKUP-NOT-RECORDED | The page says when the app could not save how a backup ended, and an older record does not tell the user to delete a good backup (issue #1007) | T5-BACKUP-ACTION, T5-BACKUP-RESTORE-FLOW, T5-RESTORE-FLOW | 120 (72) |
| T5-BACKUP-ANDROID-DOCUMENT | The Android form of the document access, with a sync before the close of a file | T5-RESTORE-SWAP | 120 (67) |
| T5-BACKUP-COMPOSITION | `AppServices` holds the one run and the status of the last verified backup | T5-BACKUP-RUN-RECORD, T5-BACKUP-ANDROID-DOCUMENT, T5-BACKUP-SERVICE, T5-BACKUP-STATUS, T5-RESTORE-SWAP | 120 (77) |
| T5-BACKUP-FIRST-FILE | The first backup on a device, through the production composition | T5-BACKUP-COMPOSITION | 120 (49) |

The first three are merged. T5-BACKUP-INSPECTION-COUNT, T5-BACKUP-PHASES and T5-BACKUP-ONE-RUN can start at once.

## Cards that follow, not drafted yet
1. **Run**: drafted as the nine cards from T5-BACKUP-INSPECTION-COUNT to T5-BACKUP-SERVICE of the table above.
   Nothing cancels a run, because `context/DESIGN.md` gives the state RUNNING no action. A later card that adds a cancel ends the run through `OneRun`, which closes the password.
2. **Composition**: `AppServices` gets the run and the status, with one full backup for the process and the lines of both surface tests. The Android form of the document access is T5-BACKUP-ANDROID-DOCUMENT of the table above. Drafted as T5-BACKUP-COMPOSITION of the table above.
   It constructs the one `BackupRun` of the process off the main thread. The `work` of its `OneRun` starts a thread, and `keep` is `BackupService.during`.
3. **Page**: drafted as T5-BACKUP-PAGE-FACTS and T5-BACKUP-PAGE of the table above. Only a debug build shows the row, so that point 1 below holds. T5-BACKUP-IN-RELEASE, the last card of the Restore page, takes that condition away. The page has a skill and a flow of its own, verify-backup, so that its next cards can run beside the cards of the report page. That was decided on 2026-12-30 in the orchestrating session, with the advice of Codex.
4. **Password form**: the two fields in a secure window, paste, Show and Hide, and `There is no password recovery`. Drafted as T5-BACKUP-ENTRY-FORM of the table above.
   The form lives in `remember` only, without a Saver or a route argument. The page hides the entries when the app goes to the background and clears them when the user leaves. The device check shows empty entries after the activity was made again.
5. **Action**: `ACTION_CREATE_DOCUMENT` with the date and the time in the file name, the start, the phases and the result with its recovery. Drafted as T5-BACKUP-DESTINATION and T5-BACKUP-ACTION of the table above.
   It refuses a destination inside `Android/media/nz.myinspection.app` or `Android/data/nz.myinspection.app`, before it writes, and says why: Android empties both folders when the user deletes all local data or removes the app. Ruled on 2026-12-25 under a delegation of the owner. The card finds out for which document providers the app can see the folder, and names the others.
   After a failure before the app tries to open the document for writing, the attempt is not unfinished, and the document stays as it was: empty, or with the content that it had. T5-BACKUP-DESTINATION of the table above settles what the page says about an empty one, and it has the file name and the refusal.
   A card T5-BACKUP-DEVICE-ROUND, not drafted yet, takes the device evidence: a local folder and a USB drive in flight mode, a cloud provider that is offline, removed access, a full drive, an interrupted write, and the last verified backup after a failure.
6. **Flow rows**: each card of the pages Backup and Restore runs its new rows from its lane folder. T5-BACKUP-RESTORE-FLOW of the table above brings the rows of the page Backup into the repository. T5-RESTORE-FLOW (`plans/backup-restore.md`) brings those of the page Restore with the skill verify-restore. One card for both would change about 149 lines, so there are two, and each needs one full selftest. Until then the repository has no repeatable flow for the password form, the start of a backup and the restore. Decided on 2027-01-01 under the delegation of the owner.

## Points for the owner
The owner answered on 2026-12-24 (New Zealand time), in the orchestrating session. Point 3 and the scope of point 6 were asked later on the same day, and the answer was "yes yes".

1. Ruled: no release shows the Backup page before a restore works in the app. Until then, nobody has tested that a backup brings the data back.
2. Ruled: in the first version the user types the password for each backup, and the app refuses only an empty one. T5-BACKUP-PASSWORD does that and adds no text. Advice on the length would be a new text for `context/DESIGN.md`.
3. Ruled: the row `Last verified backup` also shows the time of the data, the number of inspections and the name of the document. `context/DESIGN.md` asks for them, and no receipt holds them. The run card keeps these three in a private file beside the id of the receipt. The time of the data is the start of the run, because the database is copied after it. A backup without that file, for example after a restore, shows only what its receipt holds.
4. Ruled: a backup goes on when the user leaves the app, with an Android foreground service. `context/DESIGN.md` says that it continues safely. T5-BACKUP-SERVICE takes the service.
5. Ruled: a manual backup writes one new document, not a folder. ADR-0006 allows it, and `context/DESIGN.md` names only a folder picker. The folder picker stays for the automatic backup.
6. Ruled: the app never deletes the unfinished document of a manual backup. It names it, and the user deletes it. This differs from ADR-0006, section 4, and T5-BACKUP-RUN and T5-BACKUP-TEXTS follow the ruling. An automatic backup still cleans up its own `.partial` files.
7. Ruled: settings, report PDFs and archived photos stay out of a new backup. The page says so for settings and report PDFs, and it names the older backup that holds the archived photos.

## Risks
- A second run with an overwritten password would write a backup that nobody can open. `RunPassword` refuses it.
- A Compose text field keeps a cleared text in its undo history. T5-BACKUP-PASSWORD deletes the history and tests it.
- After a restore, the status shows the receipts of the restored database, so an older backup or none.
- A process can end after a backup was verified and before the end of its attempt was stored. If the start of the attempt was stored, it then reads as interrupted, although the file is whole. So the text says only that the app could not confirm the file, and from T5-BACKUP-ACTION on that the user keeps it until a new backup is verified. No value ties a receipt to its attempt, and a guess could call a broken file verified.
- From Android 15 on, the foreground service of a backup has six hours in 24 hours. After them Android can freeze or end the process. If it ends the process, and the start of the attempt was stored, the next start of the app shows an interrupted attempt.

## Proof
- T5-BACKUP-STATUS: its test on real SQLite in memory, a RED run first, and the mutants of the card.
- T5-BACKUP-PASSWORD: its JVM test with a walk through the fields of the form, a RED run first, and the mutants of the card.
- The cards of the run: their JVM tests, a RED run first, and the mutants of each card. T5-BACKUP-SERVICE also has a node check of the merged release manifest and a device check on the emulator with a debug probe.
