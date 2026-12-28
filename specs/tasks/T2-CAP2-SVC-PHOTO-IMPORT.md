---
id: T2-CAP2-SVC-PHOTO-IMPORT
title: PhotoImport stores one chosen photo through the import pipeline, and both pipelines record through PhotoRun
status: todo
depends_on: [T2-CAP2-SVC-PHOTO-PORT]
parallelizable_with: [T2-CAP2-UI-PHOTO-SAVE]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/media/CameraPhotoIngestPipeline.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoImport.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoImportPipeline.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoIngestOutcome.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoIngestPendingLease.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoRuntimeStorage.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/PhotoImportTest.kt
  - specs/tasks/T2-CAP2-SVC-PHOTO-IMPORT.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'PhotoImportPipeline.ingest\\|CameraPhotoIngestPipeline.ingest\\|recordLanded(' eac29685a -- android (2026-12-28): the two pipelines call recordLanded, and nothing calls either ingest. git grep -n 'is PhotoIngestOutcome' eac29685a -- android: PhotoIngestPendingLease.kt holds the only when over the outcomes."
requirements:
  - R1. WHEN save gets a photo, PhotoImport shall give it to the import pipeline with a new photo id, the media root of the app and the photo quality setting.
  - R2. Both pipelines shall take the path context and the record of a photo from PhotoRun.
  - R3. While one import runs in the process, a second one shall wait for its end, also from another PhotoImport.
  - R4. The copy of the original shall be in the folder photo-import beside the media root, and the end of the import shall delete it. WHEN an import starts, PhotoImport shall delete each copy that an earlier import left there. A failed delete shall be logged without a path, and the next import shall try it again.
  - R5. PhotoImport shall close the stream that it gets, also after a failure, and shall throw the failure of the stream.
  - R6. Each answer of PhotoRun.record shall have its own outcome of the pipelines. A new file that record discards shall be deleted under the media root. For AlreadyInRoom, for Unavailable and for a RejectedByGuard with orphanedFileRemains true, the publication lease shall keep its marker, so the photo cleanup can delete an unrecorded file.
forbid:
  - A change to a frozen path, a manifest or a stored photo, or a new dependency
  - A MediaFileStore reference outside of the media package
  - A changed line in PhotoStreamingWiringTest, PhotoOrphanCleanupWiringTest, MediaSurfaceTest or StoragePlacesTest
  - A file path, a photo or an address of a photo in a log
non_goals:
  - "The control on the page and the picker: T2-CAP2-UI-PHOTO-ADD"
  - "The first caller of the camera pipeline: the camera cards"
  - "A device run of the whole pipeline: Bitmap and ExifInterface have no JVM runtime, and T2-CAP2-UI-PHOTO-ADD runs it on the emulator"
acceptance:
  - "A1 [R1][R2][R4][R5] PhotoImportTest - PhotoRuntimeStorage.photoImport runs the real pipeline up to a stream that fails. The path context is asked for the room of the target. The copy is in photo-import beside the media root, with another photo id for each import. The old copy is gone before the first read and the new copy after the failure. The failure of the stream is thrown, and the stream is closed (dod)."
  - "A2 [R3] PhotoImportTest - a second import from another PhotoImport is blocked while the first one reads its stream. It runs after the end of the first one (dod)."
  - "A3 [R2][R6] PhotoImportTest - the record step gives PhotoRun the plan, the id, the target, the source and the time. Recorded, AlreadyInRoom, Unavailable and RejectedByGuard each have their own outcome, and the discard deletes its file under the media root. The lease closes with RECORDED for a recorded photo, and with RETAIN for AlreadyInRoom, for Unavailable and for a RejectedByGuard with orphanedFileRemains true (dod)."
  - "A4 [R2] PhotoStreamingWiringTest and PhotoOrphanCleanupWiringTest in :core, and MediaSurfaceTest, StoragePlacesTest, SafeLogTest and ImportIdentityTest in :app pass unchanged (dod)."
  - "A5 [R1] photoImport passes photoRun::activeAssets, its own media root and the given quality source to PhotoImportPipeline.ingest (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test, a save that only returns AlreadyInRoom, and AlreadyInRoom for each recorded photo. Both tests fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.Photo*WiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.media.*" --tests "nz.myinspection.app.platform.SafeLogTest" --tests "nz.myinspection.app.platform.StoragePlacesTest"
dod_exit: 0
dod_assert: PhotoImportTest passes - one import at a time copies beside the media root, removes old copies, closes its stream, and gives each answer of core its own outcome. The wiring tests of both pipelines and the media, log and storage tests pass unchanged. The DoD decodes no photo; T2-CAP2-UI-PHOTO-ADD covers that on the emulator.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - old copies stay (A1); each import has the same photo id (A1); the stream stays open (A1); the copies are inside the media root (A1); the path context is asked for another room (A1); no import waits (A2); only imports of one object wait (A2); AlreadyInRoom reads Unavailable (A3); Unavailable reads AlreadyInRoom (A3); a refused file stays (A3); Unavailable clears the marker (A3)
doc_sync: None after merge.
---

# T2-CAP2-SVC-PHOTO-IMPORT

## Deliverable
The service that a page calls to store a chosen photo (issue #706, screen fix 3).
New: `PhotoImport.kt` and `PhotoImportTest`. Changed: the recorder of both pipelines, two new outcomes, and `PhotoRuntimeStorage.photoImport`.

## Why
Both pipelines take a `PhotoAssociationRecorder`. Only `:core` can make one, because it needs the database. So no code of `:app` can call them today.
T2-CAP2-SVC-PHOTO-PORT gives the same three calls through `PhotoRun`, which `AppServices` holds.

## Design notes
- `PhotoRuntimeStorage` makes the service, because it is the one place for the media root. `AppHost` calls it with `services.photoRun` and the quality store, as it makes the other stores of a context. So `AppServices` and `AppComposition` do not change.
- The copy holds the original bytes with their place data. The pipeline deletes it at the end. When Android ends the process during an import, the next import deletes it.
- `StoragePlacesTest` already names the files folder for temporary files of photos.
- `save` and the pipeline both close the stream. A second close has no effect (`java.io.Closeable`), and the outer one covers a failure before the pipeline starts.
- A copy that cannot be deleted stops no import. `cleanupImportTemp` logs it, as the pipeline does for its own copy.
- The lock is one for the process, because `PhotoMemoryBudget` counts one import, and because the deletion of old copies must not hit a running one. A new activity makes a new `PhotoImport`.
- The lock is taken before `PhotoAssetLock`, and no code takes the two in the other order.
- A second try after a failure is safe: `PhotoRun.record` stores one content once for a target.
- `AlreadyInRoom` comes only from a reuse plan, which has no lease. The lease names it because its `when` is exhaustive.
- The names `recorder` and `activeAssetLookup` stay, because the wiring tests of `:core` read them in the source.

## Order
- T2-CAP2-SVC-PHOTO-PORT merges before.
- T2-CAP2-UI-PHOTO-ADD follows and is the first caller.
- T2-MEDIA-SYMLINK-PROOF is no dependency of this card. That card adds one test and changes no source file. The checks that it proves are merged: `MediaFileStore.resolve` and `photoAssetExists` refuse a link. This card changes none of them, and no user reaches the service before T2-CAP2-UI-PHOTO-ADD.

## Size estimate
A prototype changes 113 lines: `CameraPhotoIngestPipeline.kt` 6, `PhotoImport.kt` 23, `PhotoImportPipeline.kt` 6, `PhotoIngestOutcome.kt` 17, `PhotoIngestPendingLease.kt` 2, `PhotoRuntimeStorage.kt` 8, `PhotoImportTest.kt` 51.
Checked by the drafter, 2026-12-28, with TestNG: `PhotoImportTest` passes, both tests fail on the stubs of the RED, and each mutant of the hygiene line fails the test that it names. The DoD command also passed with Gradle, on the tree with the prototypes of the four photo cards.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and the named tests of `:core` and `:app` pass.

## Attempt evidence
The RED commit is `d92ea2309`. The code is in `1f0df76cb`. The later commit changes only this card file.
The size is 116 changed lines by `git diff --numstat`, the card file not counted.

Test 1 is `PhotoImportTest`: `an import removes what a killed one left, copies next to the media root, and the next one waits for its end`.
Test 2 is `PhotoImportTest`: `each answer of core has its outcome, a refused file goes, and an unrecorded one stays for the cleanup`.

| Item | Proof | Result |
|---|---|---|
| A1 | Test 1 | passed |
| A2 | Test 1 | passed |
| A3 | Test 2 | passed |
| A4 | `PhotoStreamingWiringTest`, `PhotoOrphanCleanupWiringTest`, `MediaSurfaceTest`, `StoragePlacesTest`, `SafeLogTest`, `ImportIdentityTest`, all unchanged | see the DoD run |
| A5 | `PhotoRuntimeStorage.photoImport` passes `photoRun::activeAssets`, `mediaRoot` and `profiles` to `PhotoImportPipeline.ingest` | for the reviewer to verify in the diff |
| A6 | The RED run below | exit 1 |

Tests 1 and 2 passed on `1f0df76cb`, 2026-12-28, as the unchanged control copies of the mutant run. `aidlc card attempt` runs the whole DoD on the committed candidate.

Differences from the prototype, all in `PhotoImportTest`: the lease assertion for a `RejectedByGuard` with `orphanedFileRemains` true (the corrected A3), a first import that finds no folder `photo-import`, and a failure outside of the pipeline that still closes the stream.

### Where the copy of the original can stay
| Case | Result |
|---|---|
| The stream fails or the write of the copy fails | `MediaFileStore.copyInto` deletes its file in a `finally`. Test 1 sees the empty folder after a stream failure. |
| A later step fails, the record step included | `PhotoImportPipeline.ingest` deletes the copy in a `finally`. No JVM test runs it, because `Bitmap` and `ExifInterface` have no JVM runtime. |
| Android ends the process | The copy stays until the next import, which deletes it before it reads. Test 1. |
| A delete fails | The log gets the operation, the reason and the photo id, no path. `SafeLogTest` proves the entry of `cleanupImportTemp`. The next import deletes all that is in the folder. |

### RED (A6)
The `dod_command` ran on `d92ea2309`, ended 2026-12-28T18:47Z: exit 1, 45 tests, 2 failures. Both are a `java.lang.AssertionError`:
- Test 1: expected an `IOException`, found the result `AlreadyInRoom`.
- Test 2: expected `Recorded` for the first answer, found `AlreadyInRoom`.

### Mutants
One Gradle run on `1f0df76cb`: the unchanged copies pass both tests, and each of the 16 mutants fails the test in the table.

| Mutant | Fails |
|---|---|
| old copies stay | Test 1 (A1) |
| a missing folder stops the first import | Test 1 (A1) |
| each import has the same photo id | Test 1 (A1) |
| the stream stays open | Test 1 (A1) |
| only the pipeline closes the stream | Test 1 (A1) |
| the copies are inside the media root | Test 1 (A1) |
| the path context is asked for another room | Test 1 (A1) |
| no import waits | Test 1 (A2) |
| only imports of one object wait | Test 1 (A2) |
| AlreadyInRoom reads Unavailable | Test 2 (A3) |
| Unavailable reads AlreadyInRoom | Test 2 (A3) |
| a refused file stays | Test 2 (A3) |
| the time of a recorded photo is lost | Test 2 (A3) |
| Unavailable clears the marker | Test 2 (A3) |
| AlreadyInRoom clears the marker | Test 2 (A3) |
| a refused photo whose file remains clears the marker | Test 2 (A3) |
