---
id: T2-CAP2-SVC-PHOTO-LEFTOVERS
title: The daily photo cleanup deletes the unfinished photos that a save left when Android ended the app
status: todo
depends_on: [T5-RESTORE-QUIET-PHOTOS]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoLeftovers.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoOrphanCleanupWorker.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/PhotoLeftoversTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppCompositionTest.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/PhotoCleanup.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/PhotoCleanupDuringBackupTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/PhotoCleanupTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RequestRestoreTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoOrphanCleanupWiringTest.kt
  - specs/tasks/T2-CAP2-SVC-PHOTO-LEFTOVERS.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'createTempFile\\|StreamFileStager.stage' 8fb0e565e -- android/app/src/main android/core/src/main (2026-12-30): in the media folder only the save of a camera photo and of an imported photo write such a file. Each holds the lock onePhoto."
requirements:
  - R1. WHEN the photo cleanup runs, it shall delete each file photos/(property)/(inspection)/(photo id).jpg-(digits).tmp below the media root, with or without a marker .jpg.pending.
  - R2. The cleanup shall delete these files only while it holds the photo files. A restore shall wait for this delete, and after a restore request the cleanup shall delete nothing.
  - R3. While a save of a photo runs, the cleanup shall wait and shall delete no file of that save.
  - R4. The cleanup shall delete no other file and no folder. It shall list no folder that is a link.
  - R5. While the startup recovery is pending, the cleanup shall delete nothing.
  - R6. IF a file cannot be deleted or a folder cannot be read, THEN the cleanup shall go on with each other folder and file, and the worker shall run again later. The cleanup that exists shall still run, and its failure shall keep its own result. An Error and a cancel shall go through.
forbid:
  - A change to a frozen path, to PendingPhotoAssetCleanup, to requestRestore, to a save of a photo or to the schedule of the worker, or a new dependency
  - A delete of a .jpg file or of a marker by the new code
  - A wait for the photo files while onePhoto is held
  - A file name or a path in a log
non_goals:
  - "The copies of originals in the folder photo-import: issue #952, a proposal."
  - "A cleanup at the start of the app"
acceptance:
  - "A1 [R1][R4] PhotoLeftoversTest - two unfinished photos go. Ten files with another name, ending, depth or folder stay, with a photo and a marker among them. A second run finds nothing (dod)."
  - "A2 [R4] PhotoLeftoversTest - with a linked folder below photos, only the media root and photos are listed. The file behind the link stays, and the answer is true (dod)."
  - "A3 [R6] PhotoLeftoversTest - when the first of three files throws an IOException or a SecurityException, or is refused, all three are tried and the answer is false. With a folder of a property or an inspection that throws one of them or gives no list, first or last in the listing, the leftovers of the other folders go and the answer is false. An OutOfMemoryError and a CancellationException come out unchanged (dod)."
  - "A4 [R3] PhotoLeftoversTest - while an import holds the lock, the cleanup is blocked and the file is there. After the import the file is gone (dod)."
  - "A5 [R2] RequestRestoreTest - a restore that comes during this delete waits until it ends, and a cleanup after the request does not call the delete (dod)."
  - "A6 [R2][R3] RequestRestoreTest - a save holds its lock and the gate, the cleanup waits for the save, and a restore waits for both. The save gets its record at once, and all three end (dod)."
  - "A7 [R5][R6] PhotoOrphanCleanupWiringTest - the worker gives its delete to the photo cleanup, in the step that needs a Ready composition. A left file turns only a success into a new run (dod)."
  - "A8 The other named tests pass. Three of them give the new parameter and change nothing else (dod)."
  - "A9 [R1] The device check below, with its output in the pull request."
  - "A10 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new tests, a clearLeftovers that deletes nothing and gives true, and a photo cleanup that does not call its new parameter."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.RequestRestoreTest" --tests "nz.myinspection.core.application.PhotoCleanup*" --tests "nz.myinspection.core.media.*" :app:testDebugUnitTest --tests "nz.myinspection.app.media.*" --tests "nz.myinspection.app.platform.composition.AppCompositionTest" :app:assembleDebug
dod_exit: 0
dod_assert: The named tests pass - unfinished photos go under the hold of the photo files, and each other file stays. The debug app is built.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test. A1 - any .tmp file goes; no check of the photo path; a folder with that name is a failure. A2 - a linked folder is listed. A3 - a file or a folder that fails stops the others; an IOException, a SecurityException, a refused delete or a missing list is lost; each error counts as a bad folder. A4 - no lock of a save. A5 - the delete before or after the hold. A7 - the worker deletes beside the hold; a left file is a success, or hides a failure
doc_sync: None after merge.
---

# T2-CAP2-SVC-PHOTO-LEFTOVERS

## Deliverable
The first repair of issue #924: no unfinished photo stays on the phone.

## Why
Each save first writes `(photo id).jpg-(number).tmp` beside the photos. When Android ends the app before the delete, the file stays, and the app shows it nowhere.

## Design notes
- **It needs no marker.** `VerifiedAssetWorkflow` makes `.jpg.pending` after the temporary file, so an app that ends during the encode leaves none.
- **The hold.** `PhotoCleanup.run` gets the parameter `deleteLeftovers` and calls it first, while it holds `photoFiles`.
- **The order of the locks.** The restore takes the write lock, then `photoFiles`. The cleanup takes `photoFiles` without a wait, then `onePhoto`. A save takes `onePhoto`, then the gate of T5-RESTORE-QUIET-PHOTOS without a wait, and it never asks for `photoFiles`. So no circle is possible (A6).
- A long import can hold the cleanup and so a restore. The restore then ends at its limit, and the user can ask again.
- **A bad folder.** Each folder and each file is a step of its own. The test gives the listing as a parameter, so it needs no rights of the file system.
- **Links.** `NoFollowLeafDeletion.isSafe` checks each folder before it is listed.

## Device check
On the emulator, with a new install of the debug app and before its first start:
1. With `run-as nz.myinspection.app`, write `files/media/photos/p/i/a.jpg-1.tmp` and `files/media/photos/p/i/b.txt`.
2. Start the app. The first run of the worker follows the start.
3. Within 60 seconds the `.tmp` file is gone, and `b.txt` is there.

## Order
- It can start now, but not beside T5-BACKUP-COMPOSITION, which names two of its tests.

## Size estimate
A prototype changes 109 lines: `PhotoLeftovers.kt` 22, the worker 5, `PhotoCleanup.kt` 7, tests 75.
Drafter, 2026-12-30, without Gradle: the tests pass, and each RED stub and each mutant fails one.
The limit is 120 lines by `git diff --numstat`, without the card file.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the named tests pass, and the debug app is built.

## Attempt evidence
RED is the test commit a55efc510, GREEN is 2d5ea519e. The base was bda6c96f6. The merge e24fa0812 brings in master up to 481240dce, and the checks ran again on it.
Review repair: fb9fa3eda is the failing test, 14cabbd46 the repair. A folder with the name `entry` stopped the cleanup of the folder that holds it, because the check of a folder asked for that name. The check now asks for a new name each time.
| Item | Proof | Result |
|---|---|---|
| A1 | PhotoLeftoversTest, "the unfinished files of photos go, and each other file stays". Since fb9fa3eda two more unfinished photos go, below a property and an inspection with the name `entry` | RED fails on an assertion, GREEN passes. On fb9fa3eda the test fails because both files stay, on 14cabbd46 it passes |
| A2 | PhotoLeftoversTest, "no linked folder is entered, and a file that cannot be deleted does not stop the others" | RED fails on an assertion, GREEN passes |
| A3 | The test of A2 for the files. "a folder that cannot be read does not stop the others, in each order, and an error goes through" for the folders | RED fails on an assertion, GREEN passes |
| A4 | PhotoLeftoversTest, "it waits for a running save" | RED fails on an assertion, GREEN passes |
| A5 | RequestRestoreTest, "a restore waits for the delete of the leftovers, and after its request nothing deletes them" | RED fails on an assertion, GREEN passes |
| A6 | RequestRestoreTest, "a photo save, the cleanup and a restore do not wait for each other in a circle" | RED fails on an assertion, GREEN passes |
| A7 | PhotoOrphanCleanupWiringTest, "worker uses internal runtime storage and the process database, ..." | RED fails on an assertion, GREEN passes |
| A8 | The other named tests. AppCompositionTest, PhotoCleanupTest and PhotoCleanupDuringBackupTest give the new parameter | GREEN passes |
| A9 | The device check with the APK of 14cabbd46, on a new emulator with API 35, a data disk of its own and no earlier install. Its output is in the PR summary | Met: 21.4 s after the start command only `b.txt` was there |
| A10 | The `dod_command` on a55efc510 | Exit 1: 326 tests, 7 failed, each on an assertion |
| DoD | The `dod_command` on 14cabbd46 | Exit 0: 331 tests, 0 failed. Gradle ran the app tests and kept the results of the core tests from the run on e24fa0812, because no core file changed |

In the RED commit the worker also gives an empty step, so that the test of A7 fails.

Who writes below the media root, read on bda6c96f6 and again after the merge:
- A save of a camera photo or of an imported photo writes `photos/(property)/(inspection)/(photo id).jpg-(digits).tmp`, then `.jpg.pending`, then the `.jpg`. Both hold `onePhoto` for the whole save.
- The report import only moves a finished `.jpg` there. Its temporary files are in `report-import` of the staging folder.
- The restore renames the whole folder before the database opens, when no worker can run. It unpacks in the staging folder.
- The copy of an original is in `photo-import` beside the media root. The backup only reads the photos. The reports are in another folder.

So the pattern matches only the first name of that list.

Guard sweep on 14cabbd46. 30 changed forms, each alone against its test, and each fails one. The unchanged copies pass.
- The name (A1): any text or no digit in place of the digits, any character before `tmp`, text after `.tmp`, no check of the photo path, one folder level less or more.
- The folder with such a name (A1): it counts as a failure.
- The missing media folder (A1): it counts as a failure.
- The link (A2): a linked folder is listed.
- The name in the check of a folder (A1): the fixed name `entry`.
- The failures (A3): an IOException or a SecurityException goes through; every Throwable or every RuntimeException is caught; a failure, a refused delete or a missing list is lost; the first failure stops the others.
- The lock (A4): no lock of a save.
- The hold (A5, A6): the delete before the hold, after it, also without it, or never.
- The worker (A7): no delete, a lost answer, the delete beside the hold, a left file as a success, a left file that hides a failure, another composition.
- equivalent: `.jpg` with any character before `jpg` in the pattern, because the check of the photo path asks for the dot.
