---
id: T5-BACKUP-COMPOSITION
title: The app holds one backup run on the database that it has open, and the pages can read the last verified backup
status: merged
depends_on: [T5-BACKUP-RUN-RECORD, T5-BACKUP-ANDROID-DOCUMENT, T5-BACKUP-SERVICE, T5-BACKUP-STATUS, T5-RESTORE-SWAP]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/BackupComposition.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppCompositionTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/RestoreSwapTaskTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/backup/BackupRunRecordTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/AppRootTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/PhotoOrphanCleanupWorkerTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/StoragePlacesTest.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/platform/composition/TemplateAssetProbeActivity.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/CommandSurfaceTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoOrphanCleanupWiringTest.kt
  - specs/tasks/T5-BACKUP-COMPOSITION.md
plan_ref: plans/backup-page.md
sweep: "On 858f30478, git grep finds six calls of the internal AppComposition.compose outside of its file: TemplateAssetProbeActivity (2), AppRootTest, PhotoOrphanCleanupWorkerTest and AppCompositionTest (2). fullBackup() and backupStatus() of ApplicationAssembly have no caller under android/app/src/main. MainActivity, ReminderWorker and PhotoOrphanCleanupWorker call forProcess, and none of them on the main thread."
requirements:
  - R1. AppServices shall hold one BackupRun and the BackupStatus of its own assembly, and shall still name no database, context, file or path.
  - R2. The composition shall build no BackupRun while a recovery task is pending.
  - R3. A backup shall copy the database file that the app has open, and shall read photos from the media root of PhotoRuntimeStorage.
  - R4. A backup shall use the staging folder `staging/backup`, which the next start of the app empties, and never the folder above it.
  - R5. WHEN a backup starts, the app shall run it on a thread of its own inside BackupService.during.
  - R6. IF the storage policy refuses the staging folder, THEN the backup shall end as failed and the app shall go on.
forbid:
  - A page, a button or a text
  - A change under android/core/src/main, to a frozen path, to a manifest, or a new dependency
  - A second BackupRun or a second FullBackup in the composition that forProcess keeps for the app. A composition that the debug probe builds for itself has its own two, and starts no backup
  - Any use of a physical phone, adb kill-server, or an adb device call without -s
non_goals:
  - "A backup on a device: T5-BACKUP-FIRST-FILE"
  - "The page, the password form and the start of a backup: the later cards of the plan"
acceptance:
  - "A1 [R1][R2] AppCompositionTest - the services hold the run that compose got, the status reads the database of the composition, no banned type is reachable, and a pending recovery builds no run (dod)."
  - "A2 [R3][R4] RestoreSwapTaskTest, a backup works on the database and the photos of the app, in a folder that the next start empties - the other files of the staging folder are the subject of the older test beside it (dod)."
  - "A3 [R3] PhotoOrphanCleanupWiringTest reads that the backup gets the database path of the same name that the driver opens (dod)."
  - "A4 [R1] CommandSurfaceTest walks backupStatus() and BackupStatus (dod)."
  - "A5 [R5][R6] The work of OneRun starts a thread, and keep is BackupService.during. The folders are looked up inside the backup (reviewer-verified against the diff)."
  - "A6 [R1] Attempt evidence holds the rows of section Device check on the emulator with the candidate APK, each Met (reviewer-verified against the diff)."
  - "A7 StoragePlacesTest passes with one new line in PLACES, for TemplateAssetProbeActivity (dod)."
  - "A8 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and the new signatures. Its compose gives the services a status that is always empty and a backup another database path, and its backupFiles names the folder above. The tests of A1, A2 and A3 fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.CommandSurfaceTest" --tests "nz.myinspection.core.media.PhotoOrphanCleanupWiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.AppRootTest" --tests "nz.myinspection.app.feature.backup.*" --tests "nz.myinspection.app.media.PhotoOrphanCleanupWorkerTest" --tests "nz.myinspection.app.platform.composition.*" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:assembleDebug
dod_exit: 0
dod_assert: The named tests pass and the debug app is built. The run starts no device. With the test commit of A8 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail as named - the services hold a status of their own (A1); AppServices names a file (A1); the staging folder is the one above (A2) or one that no start empties (A2); the database and the photos change places (A2); the backup gets another database name (A3); BackupStatus names a database (A4)
doc_sync: None after merge.
---

# T5-BACKUP-COMPOSITION

## Deliverable
`AppServices.backupRun` and `AppServices.backupStatus`. No page uses them yet, so no user sees a change.

## Decisions
- **One more argument.** The internal `compose` gets `backup: (ApplicationAssembly) -> BackupRun`. It has no default, so no caller can forget it. T3-REPORT-EXPORT-WIRING did the same.
- **The database is one file.** The composition gives the driver a name and the backup the path that Android has for that name. A3 reads both in the source, because no JVM test opens an Android database.
  A backup also shows it: the full backup compares the numbers of the copy with those of the open database. T5-BACKUP-FIRST-FILE runs one.
- **The folders are looked up when a backup starts.** The policy throws for a storage that it refuses. At the start of the app that would stop everything. In the backup it ends one attempt.
- **The staging folder has a name of its own.** A backup deletes all that it finds there. The report import keeps its markers in the folder above. `restoreSwap` empties `staging/backup` at each start, so a copy of the database does not stay after a crash.
- `BackupRun` reads the latest attempt from a small file when it is made. Each caller of `forProcess` is off the main thread.
- The thread of a backup is no daemon and has a name. Nothing cancels it, as the plan says.
- The details of the last backup stay out of `AppServices`. The page reads them with `BackupDetailsStore.from`, as Settings reads its stores.

## Device check
On the emulator emulator-5580 (API 35) with the debug APK of the candidate, and `-s` in each adb call.

| Row | Steps | Met when |
|---|---|---|
| start | `am force-stop nz.myinspection.app`, `logcat -c`, start `nz.myinspection.app/.MainActivity` | The screen shows the page Properties, and `logcat -d AndroidRuntime:E *:S` has no line of the app |
| probe | Start `nz.myinspection.app/.platform.composition.TemplateAssetProbeActivity` | The line TEMPLATE-PROBE begins with `catalog=Ready` and has `secondRunUnchanged=true` |
| nothing made | `run-as nz.myinspection.app ls no_backup shared_prefs` before and after | No folder `staging` and no file `latest_backup_attempt.xml` or `last_backup.xml` is new |

## Not proven
- No backup runs in this card. The page cards can start after it, and T5-BACKUP-FIRST-FILE brings the first backup on a device.

## Order
After T5-BACKUP-RUN-RECORD and T5-BACKUP-ANDROID-DOCUMENT. The page cards and T5-BACKUP-FIRST-FILE wait for it.
It changes `AppComposition.kt`, so it runs beside no other card that does.

## Drafting evidence
Runs of 2026-12-29 on the drafts of the cards before it, without Gradle where not said. The prototype applies on 858f30478 after them.
- RED, the stub of A8: 2 of 10 tests of the two classes of the app failed on an assertion, and PhotoOrphanCleanupWiringTest failed with another database path.
- GREEN, the prototype: 23 tests of the app, 4 tests of core and StoragePlacesTest passed.
- Mutants: 7 of 7 failed as named, and the unchanged control passed.
- Gradle, one run on the prototypes of all backup cards up to T5-BACKUP-PAGE, on 858f30478: exit code 0. 85 tests of the app and 4 of core passed, and the debug app was built.

## Size estimate
A prototype changes 77 lines by `git diff --numstat`: 38 in the two files of the composition, 5 in the probe, and 34 in eight test files.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.
