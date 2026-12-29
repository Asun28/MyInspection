---
id: T2-CAP2-SVC-CAMERA-PHOTO
title: CameraPhotos stores one photo of the camera from memory, for a room or an item, with the time of the shutter
status: todo
depends_on: [T2-CAP2-SVC-PHOTO-IMPORT]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/media/CameraPhotos.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoImport.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoRuntimeStorage.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/CameraPhotosTest.kt
  - specs/tasks/T2-CAP2-SVC-CAMERA-PHOTO.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'CameraPhotoIngestPipeline.ingest\\|oneImport' 60cf71687 -- android (2026-12-29): nothing calls the camera pipeline, and only PhotoImport.kt names oneImport. git grep -n 'PhotoRuntimeStorage(' 60cf71687 -- android: a new member function changes no caller."
requirements:
  - R1. WHEN save gets a taken photo, CameraPhotos shall read the size of its JPEG and check the memory limit before it decodes the photo.
  - R2. CameraPhotos shall decode the photo with the sample size of the photo quality setting, and shall give it to the camera pipeline with a new photo id, its target and the same setting.
  - R3. CameraPhotos shall give the pipeline the time of the shutter that the taken photo holds, and the EXIF orientation that belongs to its turn of 0, 90, 180 or 270 degrees.
  - R4. IF the photo needs more memory than the limit, or cannot be read, THEN save shall return that outcome of the pipelines and store nothing.
  - R5. The decoded bitmap shall be recycled at the end of each save, also after a failure, and save shall throw the failure of a file.
  - R6. While an import or another camera photo is stored in the process, a camera photo shall wait for its end.
  - R7. CameraPhotos shall write no file of its own.
forbid:
  - A change to a frozen path, a manifest or a stored photo, or a new dependency
  - A MediaFileStore reference outside of the media package
  - A changed line in CameraPhotoIngestPipeline.kt, PhotoImportTest, PhotoStreamingWiringTest, PhotoOrphanCleanupWiringTest, MediaSurfaceTest or StoragePlacesTest
  - A photo, a target or a file path in a log
non_goals:
  - "The camera page, its permission and the first caller: T2-CAP2-UI-CAMERA-TAKE"
  - "Retake, which replaces a stored photo: T2-CAP2-UI-CAMERA-RETAKE"
  - "The rating OK of a photo run: a card of step 2"
  - "A device run: BitmapFactory has no JVM runtime, and T2-CAP2-UI-CAMERA-TAKE runs the whole path on the emulator"
acceptance:
  - "A1 [R1][R2][R3][R5] CameraPhotosTest - for each of the four turns the steps run in this order: size, decode with half the edges, pipeline, recycle. The pipeline gets the bitmap, the turn without a mirror, the target, the time of the shutter and the quality setting. Four photos have four ids (dod)."
  - "A2 [R1][R4][R5] CameraPhotosTest - a photo one byte over the limit is refused without a decode, and at the limit it is decoded. A photo without a size and one that does not decode read as undecodable. A failure of the pipeline is thrown, and its bitmap is recycled (dod)."
  - "A3 [R6] CameraPhotosTest - a camera photo is blocked while an import runs, and is stored after it (dod)."
  - "A4 PhotoStreamingWiringTest and PhotoOrphanCleanupWiringTest in :core, and PhotoImportTest, MediaSurfaceTest and StoragePlacesTest in :app pass unchanged (dod)."
  - "A5 [R2][R3][R7] AndroidCameraSteps passes the media root, photoRun, photoRun::activeAssets, the time and the quality setting to CameraPhotoIngestPipeline.ingest, and opens no file (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test, the new types and a save that only returns Unavailable. The three new tests fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.Photo*WiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.media.*" --tests "nz.myinspection.app.platform.StoragePlacesTest"
dod_exit: 0
dod_assert: CameraPhotosTest passes - a camera photo is checked before its decode, turned upright, stored with the time of the shutter, and waits for an import. The other tests of the media package and the wiring tests pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - no lock (A3); a lock of the object (A3); a decode in full size (A1); a check of the full size (A1); a check without the turn (A2); no check (A2); the turn in the other direction (A1); no half turn (A1); the time of the save in place of the shutter (A1); one id for each photo (A1); a bitmap that stays after a failure (A2); a photo of an item stored for its room (A1)
doc_sync: None after merge.
---

# T2-CAP2-SVC-CAMERA-PHOTO

## Deliverable
The service that the camera page calls to store a photo (issue #706, screen fixes 3 and 4).
New: `CameraPhotos.kt` and `CameraPhotosTest`. Changed: the lock of `PhotoImport` is shared, and `PhotoRuntimeStorage.cameraPhotos` makes the service.

## Why
`CameraPhotoIngestPipeline` takes a decoded bitmap, and nothing calls it. CameraX gives a JPEG in memory and the turn that makes it upright. This card closes that gap.

## Design notes
- The photo stays in memory until its own staged file, so a photo that is not saved leaves no file. A JPEG of 12 megapixels has about 5 MB, and its bitmap has 48 MB. So the page keeps the JPEG for a second try and not the bitmap.
- A failed save leaves no row without a file and no file without a cleanup. `VerifiedAssetWorkflow` deletes the staged file, records only after the sync of the folder, and leaves a marker for a published file without a record. The photo cleanup deletes that file. `VerifiedAssetWorkflowTest` and `PhotoOrphanCleanupRunnerTest` hold these rules.
- The report prints `exif_time_ms` of a camera photo, else the time of its record (`ReportContentProjector`). So the shutter gives the time, and a second try after an hour does not change it.
- The sample size and the check are the ones of the import. The pipeline checks the decoded bitmap again and reads the same quality setting.
- `BitmapFactory` ignores the EXIF orientation of the JPEG, so the turn is applied once.
- The lock is one for the process, because `PhotoMemoryBudget` counts one photo. It is taken before `PhotoAssetLock`, and no code takes the two in the other order.
- A second try after a failure is safe: `PhotoRun.record` stores one content once for a target.

## Device check
None in this card, because no page calls the service. T2-CAP2-UI-CAMERA-TAKE stores a photo of the virtual camera on the emulator and checks its turn.

## Order
- It runs beside T2-CAP2-UI-CAMERA-RULES and beside each card that does not change the three files of `media/`.
- T2-CAP2-UI-CAMERA-TAKE follows and is the first caller.
- T2-MEDIA-SYMLINK-PROOF is due before the first release in which a user can store a photo. This card changes no check of a file link.

## Size estimate
A prototype changes 100 lines: `CameraPhotos.kt` 42, `PhotoImport.kt` 5, `PhotoRuntimeStorage.kt` 4, `CameraPhotosTest.kt` 49.
Checked by the drafter, 2026-12-29, with TestNG and without Gradle: the new tests and `PhotoImportTest` pass, the three new tests fail on the stub of the RED, and each mutant of the hygiene line fails the test that it names.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and the named tests of `:core` and `:app` pass.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `CameraPhotosTest`: `a photo is decoded near its stored size, turned upright, and stored for its target with the time of the shutter` | Pass. M3, M4, M7 to M10, M12 and G1 to G3 fail it. |
| A2 | `CameraPhotosTest`: `a photo over the memory limit is refused before its decode, a broken one after it, and a failed save frees its bitmap` | Pass. M4, M5, M6, M11 and G4 fail it. |
| A3 | `CameraPhotosTest`: `a photo of the camera waits for the end of an import` | Pass. M1, M2, M4, G2 and G5 fail it. |
| A4 | The `dod_command` on the implementation cf38d6bb2 | Exit 0, 41 tests, 0 failed, 0 skipped. The diff changes no earlier test. |
| A5 | `AndroidCameraSteps` in the diff | It passes the media root, `photoRun`, `photoRun::activeAssets`, the time and the quality setting, and it opens no file. No JVM test runs this class. |
| A6 | The `dod_command` on the test commit 139b99bfd | Exit 1, 41 tests, 3 failed: the tests of A1, A2 and A3, each on an assertion. |

The messages of the RED run (`java.lang.AssertionError`):
- A1: `expected [AlreadyInRoom] but found [Unavailable]`.
- A2: `Expected value to be of type <...RejectedTooLarge>, actual <...Unavailable>`.
- A3: `expected [(BLOCKED, [])] but found [(TERMINATED, [])]`.

Mutants of cf38d6bb2. M1 to M12 are the mutants of the `hygiene` line in its order. The unchanged copy passed its 3 tests in the same run. Mutants that the `hygiene` line does not name:
- G1 a turn with a mirror; G2 a bitmap that stays after a stored photo; G3 another quality setting for the pipeline.
- G4 `Unavailable` for a photo that does not decode.
- G5 an import with a lock of its own. This one ran alone in the worktree, and `PhotoImportTest` passed with it.

The turn, read in the sources of `camera-core` 1.5.3:
- `ProcessingInput2Packet` takes the rotation of the EXIF data. On a device whose EXIF rotation CameraX does not trust, it takes the rotation of the request. `JpegImage2Result` puts that one value in `ImageInfo.rotationDegrees`, and neither step turns the pixels.
- When CameraX encodes the JPEG again (`Image2JpegBytes`), it hands on the same rotation, and the pixels stay unturned.
- `BitmapFactory` ignores the EXIF orientation, and `CameraPhotoIngestPipeline` reads no EXIF data. So `PhotoOrientationBaker` turns the pixels once: 0 not at all, 90 by orientation 6, 180 by 3 and 270 by 8.

The locks, outer to inner: `onePhoto`, `PhotoAssetLock`, then the database. The write gate holds its monitor only while it reads one flag, before the write starts. Only `PhotoImport.save` and `CameraPhotos.save` take `onePhoto`, and no code that holds one of the other locks calls them.

A failed save, held by earlier tests that ran on cf38d6bb2 (exit 0, 153 tests, 0 failed, 3 skipped):
- No staged file and no row: `VerifiedAssetWorkflowTest`, `stage failure never reaches publish or record`, `publish failure never records and discards the staged temp` and `issue 704 - a parent sync failure is thrown before record and the lease closes unfinished`.
- The marker and the cleanup of a published file: `PendingPhotoLeaseTest`, `PendingPhotoAssetCleanupTest` and `PhotoOrphanCleanupRunnerTest`.
- A refused or failed row removes the new file: `PhotoAssociationRecorderTest`.

Not proven: a real decode, a real turn and a real save on Android. No page calls the service yet.

Size by `git diff --numstat`, the card file not counted: 100 lines.
