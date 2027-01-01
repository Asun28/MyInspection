---
slug: local-data-erasure
title: Delete all local data, with the list of every place where the app keeps something
spec: context/DESIGN.md
size: T1
status: draft
created: 2026-12-24T00:00:00Z
---

# Delete all local data

This plan replaces the old form of T5-LOCAL-DATA-ERASURE. Its sources are the section App health and full local-data erasure of `context/DESIGN.md`, section 2.2 of `docs/SECURITY.md`, and section 14 of `docs/inspection-app-requirements.md`.

Rulings of the owner, 2026-12-24:
- The erasure deletes everything of the app on the phone.
- The app never deletes a backup document that the user started, if it lies outside of the app's own folders. The page says so, and it names these folders.
- Report PDFs and settings are not in a backup. So the page does not suggest that a backup brings them back.

Rulings under a delegation of the owner, 2026-12-25 (New Zealand time): the section Points for the owner holds them. The owner can still choose another way until the last card merges.

## Inventory on 117f122a
`A` is `android/app/src/main/kotlin/nz/myinspection/app`, and `C` is `android/core/src/main/kotlin/nz/myinspection/core`. The storage names are those of Android, below the data folder of the app.

The main app reaches the code of these today:

| Place | What it holds | Code |
|---|---|---|
| `databases/myinspection.db` with `-journal`, `-wal`, `-shm` | all records | A/media/PhotoRuntimeStorage.kt:16, A/platform/composition/AppDatabaseDriver.kt:11 |
| `files/media` | photos, later audio, `.pending` markers and `.tmp` files | A/media/PhotoRuntimeStorage.kt:19, A/media/MediaFileStore.kt:109, C/media/PendingPhotoLease.kt:99, C/media/StreamFileStager.kt:39 |
| preferences `media_settings` | photo quality | A/feature/settings/media/PhotoQualitySettings.kt:34, :39 |
| preferences `capture_defaults` | settings of a capture | A/feature/settings/defaults/CaptureDefaultsStore.kt:23, :26 |
| `no_backup/androidx.work.workdb` with side files, the preferences `androidx.work.util.preferences` and `androidx.work.util.id`, jobs of Android, and before Android 11 one alarm | the cleanup job | A/media/PhotoOrphanCleanupScheduler.kt:22 |
| the list of recent apps | a picture of the last screen, the ids of the open pages, and the text of a form that is not saved yet, such as the address of a new property or the choices for a new inspection | A/navigation/AppHost.kt, A/feature/property/PropertyCreateScreen.kt:38, A/feature/inspection/InspectionSetupScreen.kt:24 |
| the log of Android | codes and random ids, no text of the user | A/media/PhotoOrphanCleanupWorker.kt:102, A/feature/schedule/ReminderDiagnostics.kt:96 |
| `files/profileInstalled` and one more file of the library profileinstaller | no private data | library |

The code of these exists, but the main app does not call it yet:

| Place | What it holds | Code |
|---|---|---|
| preferences `reminder-receipts-v1`, and one job for each reminder | planned reminders with the id of the property | A/feature/schedule/ReminderReceiptStore.kt:282, :416, A/feature/schedule/ReminderScheduler.kt:792 |
| notifications, and the channel `inspection-reminders` with the name `Inspection reminders` | the type of the inspection, and in the tap the id of the property | A/feature/schedule/ReminderWorker.kt:332, :355 |
| preferences `last_backup` | the document name, the time and the counts of the last backup | A/feature/backup/BackupDetails.kt:38, :45 |
| the clipboard of Android | the text of a notice, after a tap on Copy notice | A/feature/notice/NoticeScreens.kt:548 |
| `no_backup/secret-envelope` and keys in the Android Keystore | the saved backup password and the key of the remediation provider, encrypted | A/platform/LocalSecretEnvelopeStore.kt:100, A/platform/AndroidSecretKeys.kt:26, :48 |
| `no_backup/staging/report-import` | markers and photos of an import that did not finish | A/importing/ReportImportCommits.kt:37, :45, C/report/importing/commit/ImportMediaStaging.kt:38 |
| the temporary folder of a photo import | a copy of the picked photo | A/media/PhotoImportPipeline.kt:196 |
| `files/reports/` | report PDFs, and in `export/copies/` the copies that another app can get | C/report/exporting/ReportFiles.kt:19, C/report/exporting/ReportCopies.kt, A/platform/composition/AppComposition.kt:40 |
| `no_backup/staging/backup` and `no_backup/staging/restore` | whole copies of the database and the photos | C/application/DataSnapshot.kt:26, C/application/DatabaseCheck.kt:29, C/application/RestorePackage.kt:25 |
| the other folders of `no_backup`: `database`, `settings`, `receipts`, `restore-journal` | nothing yet | A/platform/AppStoragePolicy.kt:29 |
| `Android/data/nz.myinspection.app` on external storage | nothing yet. The app reads only its state | A/platform/AndroidAppStorageEnvironment.kt:28 |

Open cards add these: the preferences `capture_places` (T2-CAP2-UI-RESUME-PLACE), the preferences `latest_backup_attempt` (T5-BACKUP-ATTEMPT), the preferences `restore` (T5-RESTORE-END), and the restore journal with whole copies of the old and the new data (T5-RESTORE-SWAP). Later cards add the diagnostics database, the envelope of the automatic backup, and a lasting permission for a backup folder. T5-BACKUP-ACTION adds a lasting permission for each document that the user chooses for a manual backup. The call of Android removes these permissions, see "What the call does".
The debug build also has probes. They write test data into the preferences `platform-spike`, the app folders and the Keystore. One takes real photos with the camera into the app folder on external storage. One takes a lasting permission for a folder that the user picks, and writes a text file there. That file stays.
A document that the user saved through the file picker of Android is outside of the app: a backup, or the PDF of A/skeleton/SkeletonScreen.kt:70. The one exception is a folder with the name of the app, see "What the call does". The main app takes no lasting permission for one before T5-BACKUP-ACTION.

## The ways, compared
| | Way 1: one call of Android | Way 2: the app deletes each place | Way 3: the storage page of Android |
|---|---|---|---|
| How | `ActivityManager.clearApplicationUserData()` | close the database, cancel the jobs, delete each place of the inventory, check it, start again | the app opens its page in the Android settings, and the user taps Clear storage |
| Reaches | every row of the inventory except the clipboard, the log and the settings of the channel | what the list names. The open database of WorkManager, the recent apps and the granted permissions stay hard to reach | the same as way 1, and the settings of the channel |
| New place in a later card | covered without a change | a new deletion and a new test each time | covered without a change |
| Cut off in the middle | the next start repeats the call, with a marker | the next start goes on, with a marker and a test for each place | nobody notices |
| The word ERASE | yes | yes | the app can ask for it before it opens the page. Android asks only its own question |
| Check of the result | none. Android does not report a file that it could not delete | the app can look at each place | none |
| Cards | 6, the page included | about 10, the page included | 3 or 4 |

**Ruled: way 1.** The risk of way 2 is a place that somebody forgets, and private data then stays on the phone. Way 1 has no list to forget.

### What the call does
Read in the source of Android at the tags `android-8.0.0_r1` and `android15-release`, in ActivityManagerService, PackageManagerService, NotificationManagerService and `installd`. No device ran it for this plan.
1. The app needs no permission for its own data. Android ends every process of the app and removes it from the recent apps.
2. The package service of Android then does steps 3 to 6 alone. So the end of the app does not stop the deletion.
3. It resets the granted permissions. Then it empties the normal private storage: databases, files, preferences, `no_backup` and caches.
4. Then it empties the device-protected storage, also when step 3 could not delete a file.
5. Then it empties the folders of the app on the mounted external storage: `Android/data` and `Android/media`.
6. Then it deletes the keys of the app in the Keystore. Android 8 does step 6 before step 5.

The activity service removes the permissions for documents, the notifications, the jobs and the alarms at the same time. No order between these and steps 3 to 6 is certain. Android 8 removes the alarms, and maybe the jobs, only after step 6. No alarm survives a restart of the phone.

It does not cover:
- **The clipboard.** A copied notice can stay there, and in the clipboard history of the keyboard. Newer versions of Android can empty the clipboard after a time. That is a setting of the phone, so the app does not count on it.
- **The notification history,** if the user switched it on in Android. It can show the type of an inspection until Android removes old entries. It shows no address.
- **The log of Android.** The app writes only codes and ids there.
- **The settings of the notification channel.** They hold no private data.
- **Failures.** The answer true means that Android accepted the request. A failure of the deletion goes only to the log of Android, and the marker below goes too. So an absent marker does not prove that every file is gone.
- **A restart of the phone in the middle.** Android does not go on afterwards. The marker below is for this case.
- Everything outside of the app: documents, shared files, and words that a keyboard learned.

It covers two folders that a user could take for outside ones: `Android/media/nz.myinspection.app` and `Android/data/nz.myinspection.app`, on each storage that is mounted. They are storage of the app itself, and Android empties them also when the user removes the app. The main app makes neither. A user who saves a backup there loses it. So the page names both folders, and the Backup page refuses them as a destination (`plans/backup-page.md`, card Action).

## The order of the deletion
1. The user reads the page and types `ERASE`. No backup runs.
2. The app writes the marker `erase-all-data` into the `no_backup` folder of the device-protected storage, and syncs it. The marker holds no data. `docs/SECURITY.md` forbids only tenant data there.
3. The app calls Android. Android ends the app and deletes in the order above. The marker goes after Android worked on all databases, files and preferences.
4. The user opens the app again and sees it empty.

The erasure is the first startup recovery task, before the restore. So a restore that did not finish cannot bring back data that the user deleted.

## When it ends in the middle
| Moment | Result |
|---|---|
| before the marker is on disk | nothing is deleted, and the page asks again |
| between the marker and the call | the next start calls Android before the app opens its main database |
| the app ends after the call | normal: Android ends it, and the deletion goes on |
| the phone restarts during the deletion of the normal private storage | the marker is still there, so the next start repeats the call |
| the phone restarts after the marker is gone | Android already worked on the databases, files and preferences, so they are gone unless a deletion failed. Keys can stay, but their encrypted files are gone. Files in the app folder on external storage could stay, and the main app writes none there |
| Android refuses the call. Its source does that only for an app that a managed phone protects, and before it deletes anything | the app removes the marker, syncs its folder, and the page says that nothing was deleted |
| Android refuses the repeat at a start | the app shows `Data removal incomplete` with `Try again`, and no record opens. This lasts until the managed phone allows the call |

## What the user sees
- Settings ends with `Danger zone` and the row `Delete all local data`.
- The page lists what is deleted and what is not deleted. It shows the last verified backup, or says that nobody can bring the records back without one. It says that a backup holds neither settings nor report PDFs, and it offers `Back up current data`.
- It says that the app closes, and that nobody can undo the deletion.
- The button works only after `ERASE`, and not while a backup runs. An end of the app would leave an unfinished backup document, and after the erasure nothing could name it for the user.
- While the deletion runs there is no way back. If it did not start, the page says so and works again.

## A test for a new place
`StoragePlacesTest` reads the compiled classes of the debug build. It finds each class that calls a method of Android that gives a file, a folder, a preferences file or a database. It compares these classes with its own table.
The methods come from the Android library itself, by their return type. Names that somebody typed are needed only for the other ways: documents, clipboard, notifications, jobs, keys and the database driver. It matches whole method names and types, not text.
A later card that adds a place fails this test until it adds one line. So such a card also names the test in its `allow_paths`. T5-BACKUP-ATTEMPT and T5-RESTORE-SWAP are the first two.
It does not see a second file in a folder or a store that is listed already, also not from a nested class. It does not see a file that a library writes by itself, or a place that only `core` names. `core` gets its folders from the app.

## Order of work
| Card | Result | depends_on | Budget |
|---|---|---|---|
| T5-ERASURE-PLACES | The tested list of the places | - | 120 |
| T5-ERASURE-RULES | The texts of the page, and when it allows the deletion | - | 120 |
| T5-ERASURE-RUN | The marker and the call | T5-ERASURE-PLACES | 120 |
| T5-ERASURE-RESUME | The repeat at the start, and the device check with one file in each place | T5-ERASURE-RUN | 120 |
| T5-ERASURE-DOCS | Four documents describe way 1 | T5-ERASURE-RESUME | 14 |
| T5-LOCAL-DATA-ERASURE | The page, its row on Settings, and the check on the emulator | all above, and the Backup page | 120 |

The page comes after the Backup page of `plans/backup-page.md`, because it offers a backup first. No release, and no build for the phone of the owner, shows the Backup page or this page before a restore works in the app.
IF the owner chooses another way, THEN the first card stays, and a drafter replaces the others.

## Points for the owner
All four were ruled on 2026-12-25 (New Zealand time), under a delegation of the owner.
1. Ruled: way 1. The device check of T5-ERASURE-RESUME puts one made-up file in each place and shows that all are empty afterwards. A file that stays there would open this point again.
2. Ruled: the marker, with the repeat at the start. Without it, a restart of the phone in the middle can leave photos that no page shows.
   The removal of the marker counts only if it is proven. Only one deletion starts at a time in the process.
3. Ruled: the page says that a copied notice can stay on the clipboard and in the clipboard history of the keyboard. The app never reads the clipboard, so it cannot know whose text is there. If it emptied the clipboard, it could delete a text of another app.
4. Ruled: the texts of T5-ERASURE-RULES, T5-ERASURE-RESUME and T5-LOCAL-DATA-ERASURE, as their tables hold them. Before the page card starts, its drafter compares each row Deleted with what the app holds then.

## Differences from the old card
| Old card | Now | Why |
|---|---|---|
| The app deletes each category and checks it | one call of Android, without a check of each file | way 1 |
| The diagnostics database goes last | no order inside the app | Android ends the app first |
| States VERIFYING and COMPLETE, and a jump to the first run | the app closes, and the user opens it again | Android ends the app |
| `Back up current data` without a limit | the page names what a backup does not hold | ruling |
| `.mibk` files outside stay | the page also names other files outside, a copied notice, and the two folders where a backup does not stay | ruling |
| One card for four folders | six cards of at most 120 lines | limit of the owner |

## Risks
- A marker that is there by mistake deletes everything. Only `EraseAllData.start` writes it, after the confirmation. If the write fails or Android refuses, the app removes the marker.
- If Android refuses and the marker cannot be removed, the page stays at `Deleting all local data`. The next start then asks Android again, and shows `Data removal incomplete` if Android still refuses.
- If Android cannot read the folder of the marker, the app takes the marker as absent and opens the records. It must not delete data on a guess.
- The order of the storage areas is a fact of the source, not a promise of the documentation. If a version of Android changed it, a restart in the middle could go unnoticed. The deletion itself does not depend on it.
- `docs/adr/0006-offline-security-backup-hardening.md` allows photos and audio on external storage. Android empties that storage after the marker is gone. So a card that moves them there first finds a new place or a new check for the marker. StoragePlacesTest would not notice the move, because its table already holds the class that knows that folder.
- A phone maker can change these services. The device check covers the emulator only.
- T5-LOCAL-MEDIA-RETENTION will move photos into older backups. The page then needs one more line: a new backup does not hold those photos. That card does not name `ErasureRules.kt` in its `allow_paths` yet, so its next draft adds it.
- `context/DESIGN.md` asks that Cancel returns the focus to the row on Settings. No row of Settings does that yet. A follow-up issue holds it, and T5-LOCAL-DATA-ERASURE leaves it out.

## Proof
- Each code card: its JVM tests, a RED run first, and the mutants of the card. No test deletes anything outside of a temporary folder.
- T5-ERASURE-RESUME: on the emulator, a marker made with `run-as` makes the next start delete the data, with one made-up file in each place of storage.
- T5-LOCAL-DATA-ERASURE: on the emulator, the whole flow with a property, a photo, a setting, a reminder and a document outside.
