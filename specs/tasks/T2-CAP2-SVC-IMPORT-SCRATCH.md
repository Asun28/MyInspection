---
id: T2-CAP2-SVC-IMPORT-SCRATCH
title: The app deletes the copies of original photos that an import left, at its next start and without a new import
status: todo
depends_on: [T2-CAP2-SVC-PHOTO-IMPORT, T2-CAP2-SVC-CAMERA-PHOTO, T5-RESTORE-COMPOSITION]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoImport.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoRuntimeStorage.kt
  - android/app/src/main/kotlin/nz/myinspection/app/platform/composition/AppComposition.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/PhotoImportTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/platform/composition/AppCompositionTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoOrphanCleanupWiringTest.kt
  - specs/tasks/T2-CAP2-SVC-IMPORT-SCRATCH.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'photo-import' 92359bd4f -- android/app/src/main (2027-01-01) gives one line, PhotoRuntimeStorage.kt:19. git grep -n 'forProcess' at the same commit gives three callers of AppComposition.forProcess(context): MainActivity.kt:28, ReminderWorker.kt:334 and PhotoOrphanCleanupWorker.kt:34. None of them changes."
requirements:
  - R1. WHEN AppComposition.forProcess composes the first Ready of a process, it shall delete the files in the folder photo-import before it keeps or returns that Ready.
  - R2. WHEN an import starts, PhotoImport shall delete the files in its folder with the same function, before it reads the photo.
  - R3. IF the result is Maintenance, or the process already keeps a Ready, THEN forProcess shall delete nothing.
  - R4. While an import runs, the delete shall wait and shall keep the copy of that import.
  - R5. The delete shall remove only files directly in the folder. It shall remove no subfolder and nothing behind a link, and it shall not create the folder.
  - R6. IF a file cannot be deleted or the folder cannot be read, THEN the delete shall go on with each other file and log one import-temp-delete entry without a name or a path. The start of the app and the import shall go on. An Error shall go through.
forbid:
  - A change to a frozen path, to PhotoImportPipeline, to clearLeftovers, to the photo cleanup worker or its schedule, or a new dependency
  - A new startup recovery task, a new job, or a call of the database for this delete
  - A file name or a path in a log
  - Any use of a physical phone, adb kill-server, or an adb device call without -s
non_goals:
  - "A second try at the end of the same import. The pipeline already deletes its copy there. A copy that stays is tried again at the next import or the next start"
  - "A force-stop in the middle of a real import. The device check writes the file that such a stop leaves. Issues #901 and #952 keep that run open"
  - "The unfinished photos in the media folder: T2-CAP2-SVC-PHOTO-LEFTOVERS, merged"
acceptance:
  - "A1 [R5] PhotoImportTest, the test of the copies that an import left - clearImportCopies deletes three files with the names of both copy stages and an old name. A stored photo, its marker, a file in a subfolder and a file behind a link stay. A folder that is a link loses nothing. Without the folder, none is created (dod)."
  - "A2 [R6] PhotoImportTest, the test of a copy that cannot be deleted - the first of three deletes is refused, throws an IOException, or throws an IllegalArgumentException. Each time all three are tried, and the log holds one entry. A folder that cannot be listed gives one entry, a missing one gives none. The whole log is compared, and an OutOfMemoryError comes out (dod)."
  - "A3 [R4] PhotoImportTest, the test of a running import - the delete of another thread is blocked and the copy is there. After the import the copy is gone (dod)."
  - "A4 [R1][R3] AppCompositionTest, the test of the one Ready composition - Maintenance, a delete that throws an Error, Ready, and a kept Ready give 0, 1, 1 and 0 deletes. After the Error the next call composes again, so the delete comes before the Ready is kept (dod)."
  - "A5 [R1] PhotoOrphanCleanupWiringTest - forProcess(context) passes clearImportCopies of the runtime storage (dod)."
  - "A6 [R2] The other tests of PhotoImportTest pass without a change. One of them finds no old copy at the first read of an import. SafeLogTest and StoragePlacesTest pass without a change (dod)."
  - "A7 [R1][R2][R5] Attempt evidence holds parts 3 to 6 with exit code 0 and each row of section Device check, Met with its command output, from the candidate APK on the emulator (reviewer-verified against the diff)."
  - "A8 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the changed tests, a deleteImportCopies that deletes and logs nothing and is not called by save, a forProcess that ignores its new parameter, and a forProcess(context) that passes an empty one. There save keeps its old line. The tests of A1 to A5 fail on their assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoOrphanCleanupWiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.media.*" --tests "nz.myinspection.app.platform.composition.AppCompositionTest" --tests "nz.myinspection.app.platform.SafeLogTest" --tests "nz.myinspection.app.platform.StoragePlacesTest" :app:assembleDebug
dod_exit: 0
dod_assert: The named tests pass - left copies go at the first Ready and at an import, and each other file stays. The debug app is built. The run starts no device, A7 covers that. With the test commit of A8 the command exits 1.
review_gate: codex {verdict:pass}
budget: 100
hygiene: Mutants, each must fail the named test. A1 - a subfolder is emptied; the file behind a link or behind a linked folder goes; the folder is created; only names with .import.tmp go. A2 - a failed file stops the others; an exception comes out; an Error is lost; a refused delete or an unreadable folder gives no entry; a missing folder gives one; the entry holds more than the operation and the reason. A3 - no lock. A4 - the delete runs for Maintenance or for a kept Ready; the Ready is kept before the delete. A5 - forProcess(context) passes no delete. A6 - save does not call the delete
doc_sync: None after merge.
---

# T2-CAP2-SVC-IMPORT-SCRATCH

## Deliverable
At its next start the app deletes each copy of an original photo that an import left. The user does not have to import again.

## Why
`PhotoImport` copies the chosen original into `files/photo-import` and deletes the copy at the end. Two cases leave it there: Android ends the app during the import, or the delete fails. Today only the next import deletes it (`PhotoImport.kt:22`). A user who never imports again keeps it.
The copy is the original file, so it can hold the place where the photo was taken. The stored photo is encoded anew and holds no such data (issue #901, pull request 900).
The daily cleanup lists only the media folder, and Android starts it only while the storage is not low.

## Design notes
- **One function.** `deleteImportCopies` replaces the line in `save`, and `clearImportCopies` calls it with the same folder.
- **The place.** `forProcess` composes once for each process, for the page and for both workers. Ready comes only after the recovery of a restore. No import can run before the first Ready, because its services come from that Ready.
- **The order of the locks.** The start holds the lock of `AppComposition`, then takes `onePhoto`. No holder of `onePhoto` calls `forProcess`, so no circle is possible.
- **Links.** `NoFollowLeafDeletion.delete` checks the folder and the file before each delete. It refuses a link, a subfolder and a folder that is a link. Each refusal gives one log entry, at each start. The app itself makes no subfolder and no link there.
- **No crash at the start.** An exception here would stop each start of the app, so each exception of a delete becomes a log entry. No step suspends, so no cancel is lost.
- **Changed for an import.** An exception of this first delete does not stop the import any more. The log entry holds no photo id, because the id was that of the new photo.
- **No default for the new parameter.** A caller that forgets the delete does not compile.
- **User data.** The delete reaches only temporary copies of the app itself, as the line in `save` does today. It reaches no stored photo, no record and no file of the user outside of the app. Nothing reads a copy that an import left, and a new try reads the photo from the library of the phone again.
- **Who uses the folder.** Only `PhotoRuntimeStorage` names it, and only an import writes there, with `onePhoto` held. A photo of the camera is in memory until its own file in the media folder. A backup reads the database and the media folder. A restore moves only these two. The report import has its own folder in `no_backup`. The merged manifest names no second process.

## Device check
On the emulator, always with `-s emulator-5580`, with the debug APK of the candidate. Hold the emulator lock from the first part to the last row.
Install with `install -r`. Never uninstall the app and never clear its data: part 3 needs a property that an earlier part 2 stored, and the next lanes use the same data.

**First, parts 3 to 6 of the skill verify-main-screen as one chain, about 19 minutes.** Each ends with exit code 0. Part 6 imports a photo for a room and one for an item, the second one in a new process, and finds no copy in `files/photo-import`. So they prove that an import still works with the new delete. They also pass without this card, because no part leaves a copy behind. So they do not prove R1.
Parts 1, 2, 7 and 8 are not run for this card. Each part starts the app through the changed `forProcess`, and no page of those four reaches another changed line. The shared run on master covers them.

**Then these rows, about 5 minutes with the start of the emulator.** No part has them. They prove R1 and R5 on Android, and that the stored photos stay.
1. Force-stop the app. With `run-as nz.myinspection.app`, record the sha256 of each `.jpg` below `files/media`. Part 6 left two or more. Then write `files/photo-import/a.import.tmp` and `files/photo-import/folder/b.import.tmp`.
2. Clear logcat and start the app. Within 60 seconds `a.import.tmp` is gone, `folder/b.import.tmp` is there, and the first page shows. Logcat has one line with `import-temp-delete`. It ends with `reason=delete-failed`, because the subfolder stays.
3. Force-stop the app, write `files/photo-import/c.import.tmp`, and start the app again. Within 60 seconds `c.import.tmp` is gone. No import ran.
4. Force-stop the app, delete `files/photo-import`, and start the app again. The first page shows and the folder is not there.
5. Each `.jpg` of row 1 is there with the same sha256.

At the end `files/photo-import` is not there, also after a row that is not Met: part 6 of a later run fails if a file is in it.

IF a part fails, THEN the lane runs the chain once more from part 3. IF it fails again, or a row is not Met, THEN the lane stops before the ship and reports it.

## Order
- Not beside T2-CAP2-DB-BEGIN-GUARD: both change `PhotoOrphanCleanupWiringTest.kt`. It can start when that card is closed or parked.
- It shares no file with T5-RESTORE-PREFLIGHT, T5-RESTORE-PAGE-CONFIRM, T5-BACKUP-RESTORE-FLOW or T5-RESTORE-FLOW.

## Not proven
- A force-stop during a real import, during the copy and after its rename. Issues #901 and #952 ask for it, so both stay open. The pull request says "Part of #952 and #901" and closes none.
- A phone. A session does not use one for this card.

## Attempt evidence
The code and the tests are those of commit cb31106a8. The merge e8c99f93e adds master c7bdcbfd4 and changes none of them. Later commits of the candidate change only this card.

| Item | Proof | Result |
|---|---|---|
| A1 to A3 | The three new tests of `PhotoImportTest` | Pass |
| A4 | `AppCompositionTest`, the test of the one Ready composition | Pass |
| A5 | `PhotoOrphanCleanupWiringTest`, the worker and storage test | Pass |
| A6 | The other tests of the 18 classes, none of them changed | Pass |
| A7 | The tables of section Device run | Parts 3 to 6 and each row Met |
| A8 | The `dod_command` on the test commit 8bd9c1a02 | Exit 1. 65 tests, 5 failed: those of A1 to A5, each on its assertion |

GREEN: the `dod_command` on cb31106a8 and, with `--rerun` for both test tasks, on e8c99f93e. Each ended with exit code 0. 65 tests in 18 classes, 0 failed, and the debug app was built.

### Device run
Emulator with API 35, `emulator-5580`. Debug APK of e8c99f93e, sha256 `0a5a459824712d556bd0ac0af139145dbe39500b40f0a797c0c3eebdf5795749`, the same in each run. One hold of the emulator lock, taken at 03:36:35Z and kept until after the last row. Times are UTC of 2027-01-02.

This is the third chain. The first two stopped in part 5 with exit code 1, so the card stopped the lane. They used the APK of cb31106a8, sha256 `367b09bc5efd806fc21a93787435b0dbb1eed274d4e1a0ef2c7fc594e7b8412b`.

| Chain | Parts with exit code 0 | Part 5 | Error of the flow | Cause |
|---|---|---|---|---|
| 1 | 3 and 4 | `part5-1a`, 01:20:10Z to 01:22:24Z, exit 1 | The message is missing, the phrase does not stand behind the note, or the note does not have the focus | The one dump fell into the moment in which the keyboard opened and the note was not in view. The recording shows all three |
| 2 | 3 and 4 | `part5-2a`, 01:29:27Z to 01:32:47Z, exit 1 | The page does not show Fair wear and tear | The keyboard closed and the page moved by 78 px before the tap, so the list of phrases did not open. That this tap itself missed is likely and not proven |

Both errors also came on apps without this change (T2-CAP2-DB-BEGIN-GUARD and T3-REPORT-SHEET-SHARE). Under the owner's delegation of 2027-01-01T19:25Z, decision D56 had the flow repaired first, as the card T0-UI-VERIFY-NOTE-KEYBOARD (PR 1022), and then allowed exactly one more chain with the merged flow.

| Run | Folder | Start | End | Exit code | Rows Met |
|---|---|---|---|---|---|
| Part 3 | `part3-3a` | 03:36:36Z | 03:41:09Z | 0 | 6 of 6 |
| Part 4 | `part4-3a` | 03:41:10Z | 03:44:45Z | 0 | 10 of 10 |
| Part 5 | `part5-3a` | 03:44:45Z | 03:48:42Z | 0 | 7 of 7 |
| Part 6 | `part6-3a` | 03:48:42Z | 03:53:07Z | 0 | 8 of 8 |
| Rows | `rows-2a` | 03:53:34Z | 03:55:44Z | 0 | 10 of 10 |

The rows of section Device check, from `rows-2a`. The driver installed the APK with `install -r`. An earlier start, `rows-1a`, is no result: a script of the lane ended it by mistake before the emulator had booted, so no row ran and nothing was written. In the same hold, with the data of part 6, the rows then ran once.

A short check script of another agent ran on the PC from 03:36:42Z to 03:37:43Z, during the boot for part 3.

| Expected | Observed | Result |
|---|---|---|
| two or more photos, a.import.tmp and folder/b.import.tmp written | 4 photos, files files/photo-import/a.import.tmp files/photo-import/folder/b.import.tmp | Met |
| a.import.tmp gone within 60 s, folder/b.import.tmp there, one log line with delete-failed | gone after 4.9 s, b there True, 1 lines: W/MyInspectionSafeLog( 3456): operation=import-temp-delete reason=delete-failed | Met |
| c.import.tmp gone within 60 s, no import ran | written True, gone after 4.8 s, photos 4 of 4 | Met |
| the folder is not there after the start, no log line | before the start False, after it False, 0 lines | Met |
| each photo is there with the same sha256 | 4 before, 4 after, same True | Met |
| files/photo-import is not there at the end | there False | Met |

After each start the first page showed its title and the draft inspection (`page-2`, `page-3`, `page-4`).

### Mutants
Two Gradle runs, on cb31106a8 and on e8c99f93e, where the sources are the same. Each mutant is a copy of the source file with a copy of its test class. The unchanged copies pass. Each of the 18 mutants of `hygiene` fails the test that it names, and the 4 of `PhotoRuntimeStorage` fail too.

| Test | Mutants |
|---|---|
| A1 | The subfolder is emptied; the folder behind a link is emptied; a delete that follows a folder that is a link; the folder is created; only names with .import.tmp go |
| A2 | The first failed file stops the others; only an IOException is caught; only an IllegalArgumentException is caught; an Error is caught; a refused delete gives no entry; an unreadable folder gives no entry; a missing folder gives one; the entry holds a count |
| A3 | Another lock |
| A4 | The delete runs for Maintenance; it runs for a kept Ready; the Ready is kept before the delete |
| A6 | `save` does not call the delete |
| A1, more | In `PhotoRuntimeStorage`: no delete; the delete gets the media folder; it gets a folder in the media folder; import and delete both use a folder in the media folder |

The mutant of A5 is the test commit of A8, where `forProcess(context)` passes an empty delete.

## Size estimate
A prototype changes 74 lines: `PhotoImport.kt` 17, `PhotoRuntimeStorage.kt` 8, `AppComposition.kt` 9, tests 40.
Judge, 2027-01-01, with Gradle on master d8b3b77ff in a scratch worktree, without T2-CAP2-DB-BEGIN-GUARD and without a device:
- The `dod_command`: exit code 0. 65 tests in 18 classes, 0 failed, 0 skipped, and the debug app was built.
- The RED form of A8: the tests of A1 to A5 fail on their assertion. In that run `save` had also lost its old line, so the old test of a killed import failed too.
- 19 mutants, each one of `hygiene` except that of A5, which is the RED form of A5: each fails the test that it names. The unchanged copies pass.
- The prototype also applies to 512456865, the candidate of T2-CAP2-DB-BEGIN-GUARD.

The limit is 100 lines by `git diff --numstat`, without the card file.
IF a review repair takes the count above 100, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the named tests pass, and the debug app is built.
