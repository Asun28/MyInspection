---
id: T5-RESTORE-SWAP
title: The app ends an open restore at its start, before it opens the database
status: merged
depends_on: [T5-RESTORE-SWAP-CHECK, T2-CAP2-DB-KEEP-DAMAGED-FILE]
parallelizable_with: [T5-RESTORE-REPORT-RECEIPTS, T1-VERIFIED-REPORT-STAGING, T5-BACKUP-RUN, T3-REPORT-PDF-ROOM-CONTINUED]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/RestoreSwapTask.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/RestoreSwapTaskTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoOrphanCleanupWiringTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/platform/StoragePlacesTest.kt
  - specs/tasks/T5-RESTORE-SWAP.md
plan_ref: plans/backup-restore.md
sweep: "On 2080d01d, git grep startupRecovery finds AppComposition.kt only. PhotoOrphanCleanupWiringTest is the one test that reads the text of that file."
requirements:
  - R1. WHEN the app composes, AppComposition shall run the restore swap on the live database and the live media folder before it opens the database.
  - R2. The swap shall use the protected folder `restore-journal`, and the folders `restore` and `backup` inside the protected folder `staging`.
  - R3. The swap shall open files with appDatabaseDriver and sync folders with PhotoDirectoryDurability.
  - R4. IF AppStoragePolicy refuses the folders of the swap, THEN the task shall return PENDING and the database shall stay closed.
  - R5. The swap shall read the free space from a folder that exists.
forbid:
  - A change under android/core/src/main/sqldelight/, data/templates/ or to another frozen path
  - A StagingFolder on the folder `staging` itself. The report import keeps its markers there
  - A request for a restore from the app
non_goals:
  - "The Restore page, which asks for a restore and shows its end"
  - "The text of the maintenance screen"
  - "The way of end and filesStay to a page. The card of the Restore page keeps the swap that the task made"
  - "A run on a device: the full round of the Restore page takes that evidence"
acceptance:
  - "A1 [R2] RestoreSwapTaskTest - in the folders of a fake storage environment, a start ends an unfinished restore with the old database. It deletes the leftovers of a restore and of a backup, and keeps a marker of the report import (dod)."
  - "A2 [R2][R5] RestoreSwapTaskTest - in the same folders, a request stands before a journal folder and a media folder exist, and it syncs the folder `staging`. The fake environment reports 0 bytes for a folder that does not exist, as Android does (dod)."
  - "A3 [R4] RestoreSwapTaskTest - with a file in the place of `no_backup` the policy refuses it, and the task returns PENDING. AppCompositionTest already shows that no database opens then (dod)."
  - "A4 [R1][R3] PhotoOrphanCleanupWiringTest - the composition names the live database, the media root, the sync and the driver inside a RestoreSwapTask, uses the task by default and gives it to the inner compose. This test reads the source text (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit has RestoreSwapTask.kt with the final signatures: the task returns FAILED, and the free space is 0. AppComposition.kt is unchanged. The four tests of RestoreSwapTaskTest, StoragePlacesTest and the wiring test fail on an assertion."
  - "A6 [R2] RestoreSwapTaskTest - a start without a journal folder, staging folders and photos returns COMPLETED and makes no file (dod)."
  - "A7 [R1] StoragePlacesTest - the line of AppComposition in the inventory names both calls, `getDatabasePath getFilesDir` (dod)."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoOrphanCleanupWiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.platform.composition.*" --tests "nz.myinspection.app.platform.StoragePlacesTest"
dod_exit: 0
dod_assert: RestoreSwapTaskTest, StoragePlacesTest and the wiring test pass - the task ends a restore in the folders of the app and stays PENDING if the policy refuses them, and the source of the composition uses it. With the stub of A5 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a storage that the policy refuses is an exception (A3); a storage that the policy refuses opens the app (A3); the free space of the journal folder (A2); the free space of the media folder (A2); the whole staging folder is a leftover (A1); the leftovers of a backup stay (A1); the journal lies in another folder (A1); the recovery is not passed on (A4); the task is not the default (A4); the composition uses the swap without the task (A4); another database file (A4); the sync of the app is not used (A1)
doc_sync: None after merge.
---

# T5-RESTORE-SWAP

## Deliverable
The swap runs at each start of the app. No page asks for a restore yet, so a start finds nothing to swap and only deletes leftovers of the two staging folders.

## Why
This is the last card of the swap. Until now no code of the app could call it.
It comes before the Restore page, so that a request can never exist in an app version that does not end it.

## Decisions
- The interface: `RestoreSwapTask(swap: () -> RestoreSwap)` and `restoreSwap(environment, database, media, syncDirectory, open): RestoreSwap`, both internal, in RestoreSwapTask.kt.
- `AppRoot` composes on a background thread, and the photo cleanup worker composes through the same function. So the swap runs once, before each of them gets a database.
- The task finds its folders inside `run()`. `RestoreSwap` is a recovery task too, but the composition does not use it alone. A failure there would otherwise end the app at each start. An unfinished restore can be in a folder that cannot be found, so the database must stay closed.
- An unfinished swap (`run`) needs no sync of `staging`: the start that made `run` had synced it (T5-RESTORE-SWAP-REQUEST, R8). So A2 looks for that sync, and A1 does not.
- `File.usableSpace` is 0 for a folder that does not exist. On a new phone the journal folder and the media folder do not exist, and each restore would end with LOW_STORAGE.
- The staging folders are `staging/restore` and `staging/backup`. `StagingFolder` deletes all that it finds, and `staging/report-import` holds the markers of an unfinished report import.
- The markers stay after a restore. The import asks the open database for its receipt, and otherwise deletes only the photos that the marker names by their ids.
- StoragePlacesTest of T5-ERASURE-PLACES (merged) fails for each new call that gives a place for data. So this card adds `getDatabasePath` to the line of AppComposition there. The test joins the calls of one class in one line, and T3-REPORT-EXPORT-WIRING has added that line with `getFilesDir`.
- IF T5-ERASURE-RESUME is on the base, THEN the erasure stays the first task of `startupRecovery`. Else a restore could bring back data that the user deleted.

## Not proven
- Nothing ran on Android. Only a device can show that `databases`, `files` and `no_backup` allow a rename between them, that a sync of these folders works, and that the driver opens a file by its whole path.
- The time of a start with an open restore.
- A power cut between the two syncs of a rename, on a file system that writes the two folders separately. The app then stays closed, old data is lost, or old and new data count together. This is a known limit: `plans/backup-restore.md`, Risks.

## Order
T5-RESTORE-SWAP-DISK, T5-RESTORE-SWAP-BACK, T5-RESTORE-SWAP-FORWARD, T5-RESTORE-SWAP-REQUEST, T5-RESTORE-SWAP-CHECK, T5-RESTORE-SWAP. Only the last one makes the app call the swap.

## Drafting evidence
Runs of 2026-12-25 with the prototypes of all cards of the swap and of T5-RESTORE-REPORT-RECEIPTS, with the Kotlin 2.4.10 compiler and TestNG on Windows.
- RED: with the stub, the 4 tests of RestoreSwapTaskTest failed on an assertion.
- GREEN: with the prototype, the 4 tests of RestoreSwapTaskTest passed.
- Mutants: 8 of 8 of RestoreSwapTaskTest failed a named test.
- Wiring test, run on a copy of the sources: it fails with the old AppComposition.kt and with each of its 4 mutants, and passes with the prototype.
- Gradle: the `dod_command` on 32cc3c54 with the prototypes ended with exit code 0 and 20 passed tests. StoragePlacesTest and the wiring test are among them.
- StoragePlacesTest, run on a copy of the compiled classes without AppComposition: it fails and names the new line. So A5 holds for it too.
- The files that this card changes are the same on 2080d01d.

## Size estimate
A prototype changes 91 lines by `git diff --numstat`, added/deleted: `AppComposition.kt` 7/2, `RestoreSwapTask.kt` 23/0, `RestoreSwapTaskTest.kt` 54/0, `StoragePlacesTest.kt` 1/1, `PhotoOrphanCleanupWiringTest.kt` 3/0.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test class passes.
