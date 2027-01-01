---
id: T5-BACKUP-FIRST-FILE
title: A device check makes the first backup through the production composition, in a new document of Downloads
status: merged
depends_on: [T5-BACKUP-COMPOSITION]
parallelizable_with: []
allow_paths:
  - android/app/src/debug/kotlin/nz/myinspection/app/platform/composition/BackupProbeActivity.kt
  - android/app/src/debug/AndroidManifest.xml
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/StoragePlacesTest.kt
  - specs/tasks/T5-BACKUP-FIRST-FILE.md
plan_ref: plans/backup-page.md
sweep: "git grep -n 'ProbeActivity' on 858f30478, android/app/src/debug: BackupServiceProbeActivity runs a loop and no backup, and ReportExportProbeActivity composes the app on a cache folder. No probe and no test runs a full backup on Android."
requirements:
  - R1. The debug probe shall make one backup with AppServices.backupRun of the production compose, into a new document that the media provider of Android holds.
  - R2. The probe shall use a database, photos, a staging folder and preferences of its own, and shall not read or change those of the app.
  - R3. On Android, the backup shall end as verified, and AppServices.backupStatus shall show it with its photo.
  - R4. WHEN the probe has made the row of the new document, it shall report how Android answers a read of that row, and shall then create the empty file, as a file picker does, before the backup starts.
forbid:
  - A change under android/app/src/main or android/core, or a new dependency
  - A new permission in the main or the debug manifest
  - Any use of a physical phone, adb kill-server, or an adb device call without -s
  - A capture or an APK inside a checkout, a worktree or a _local folder. The ignored Gradle output is allowed
non_goals:
  - "The picker, a USB drive, a cloud app and a full drive: the card Action of the plan"
  - "A backup that Android ends: T5-BACKUP-ACTION, with a file that takes long enough"
acceptance:
  - "A1 [R2] StoragePlacesTest passes with one new line in PLACES, for the probe (dod)."
  - "A2 [R1][R2] The context of the probe gives a cache folder for files, database and private folders, and its own names for the preferences. The activity needs the permission DUMP (reviewer-verified against the diff)."
  - "A3 [R1][R2][R3][R4] Attempt evidence holds the rows of section Device check on the emulator with the candidate APK, each Met with its command output (reviewer-verified against the diff)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the line in PLACES and no probe. StoragePlacesTest fails on its assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:assembleDebug
dod_exit: 0
dod_assert: StoragePlacesTest passes and the debug app is built. The run starts no device, A3 covers that. With the test commit of A4 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutant - the probe without its line in PLACES fails A1
doc_sync: None after merge.
---

# T5-BACKUP-FIRST-FILE

## Deliverable
`BackupProbeActivity` in the debug build, and one real backup on the emulator.

## Why
Each part of a backup has JVM tests with a document in memory. The calls on ContentResolver, the sync, the foreground service and the copy of an open Android database ran in no test. This card shows an error in them before a page needs them.

## Decisions
- **The probe runs the production `compose(context)`.** Only the context is its own, as in ReportExportProbeActivity. So the check covers the real path of the database, the staging folder, the thread and the service.
- **The document comes from the media provider.** It has a `content:` address, and another process opens the file. That is closer to the picker than a file of the app. An app may add a file to Downloads without a permission.
- An absolute path goes through `getDatabasePath` unchanged, as Android does it. The check of the copy opens such a path.
- The preferences of the probe have the prefix `probe_`, so the latest attempt of the user stays.
- **The probe makes the empty file.** `ContentResolver.insert` makes a row without a file. DocumentStore reads a new document first, so that it never writes over content. The production code stays. T5-BACKUP-ACTION checks a document of the real picker. The line in PLACES is `app/platform/composition/BackupProbeActivity getCacheDir getSharedPreferences insert openOutputStream`.
- Amended on 2027-01-01 (R4, A3, the rows "new row" and "own data"): the first backup on Android ended with PROVIDER_UNAVAILABLE. Decided under the owner's delegation of 2027-01-01T01:33Z.

## Device check
On the emulator emulator-5580 (API 35) with the debug APK of the candidate, and `-s` in each adb call.
Before: `am force-stop nz.myinspection.app`, `logcat -c`, and `run-as nz.myinspection.app ls -lR databases files no_backup shared_prefs`.
Start: `am start -n nz.myinspection.app/.platform.composition.BackupProbeActivity`. Wait at most two minutes for the BACKUP-PROBE line.

| Row | Met when |
|---|---|
| new row | `BACKUP-PROBE: before=` names the exception of the read of the row without a file, and the read after the creation gives the end of the file |
| verified | The line holds `VERIFIED unfinished=false filesStay=false photos=1 inspections=1`, and it begins with a `content://media/` address |
| document | `content read --uri <address>` gives a file with more than 0 bytes. `grep -c "Example Probe Road"` on it gives 0, because the backup is encrypted |
| staging | `run-as nz.myinspection.app ls cache/probe-backup/no_backup/staging` shows no `backup` |
| service | `dumpsys activity services nz.myinspection.app` shows no BackupService after the end, and logcat has no error of BackupService |
| own data | The list from before is the same, except `total`, `files/profileInstalled`, the two files `shared_prefs/probe_*.xml` and the three files `no_backup/androidx.work.workdb`, `-shm` and `-wal`, which WorkManager writes at a start of the app. Attempt evidence holds the same two lists around a start of the app without the probe, and names which of the three changed there |

IF the read of the row without a file works, THEN the lane stops and reports, because the cause is another one.

After: `content delete --uri <address>`, `am force-stop nz.myinspection.app`, then `run-as nz.myinspection.app rm -r cache/probe-backup` and `rm` of the two `probe_` files.
IF the backup ends with another outcome, THEN the lane stops and reports the line. The repair belongs to the card of the part that failed.

## Not proven
- One emulator, one small photo and local storage. T5-BACKUP-DEVICE-ROUND takes a USB drive, a cloud app, a full drive and many photos.
- No restore reads the file. The Restore cards do that.

## Order
After T5-BACKUP-COMPOSITION. It shares no file with the page cards, so it can run beside them.

## Drafting evidence
Runs of 2026-12-29 on the drafts of the cards before it, without Gradle where not said. The prototype applies on 858f30478 after them.
- RED: with the line in PLACES and no probe, StoragePlacesTest failed on its assertion.
- GREEN: with the probe it passed. The mutant without the line failed.
- No device ran the probe.
- Gradle, one run on the prototypes of all backup cards up to T5-BACKUP-PAGE, on 858f30478: exit code 0. 85 tests of the app and 4 of core passed, and the debug app was built.

## Size estimate
A prototype changes 49 lines by `git diff --numstat`, added/deleted: `BackupProbeActivity.kt` 46/0, `AndroidManifest.xml` 2/0, `StoragePlacesTest.kt` 1/0.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and StoragePlacesTest passes.
