---
id: T2-CAP2-SVC-CAMERA-REPLACE
title: CameraPhotos puts a new photo in the place of a stored one, and a failure keeps the stored one
status: todo
depends_on: [T2-CAP2-SVC-PHOTO-ANSWER]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/media/CameraPhotos.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/CameraPhotoIngestPipeline.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoIngestOutcome.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/CameraPhotosTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/PhotoImportTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/PhotoAnswerTest.kt
  - specs/tasks/T2-CAP2-SVC-CAMERA-REPLACE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'recordLanded(\\|PhotoRun.replace\\|\\.replace(old' 792f1e920 -- android/app (2026-12-30): the two pipelines call recordLanded, and nothing of :app calls PhotoRun.replace. The new parameters come last and have a default, so the import does not change. The three fakes of CameraSteps get the new parameter."
requirements:
  - R1. WHEN save gets the id of a stored photo, CameraPhotos shall store the new photo through PhotoRun.replace, so core records the new one and removes the old one in one transaction.
  - R2. WHEN core has replaced the photo, the outcome shall be Recorded with the new id.
  - R3. IF core refuses the new photo, or its database closes, THEN the outcome shall be the one of a new photo, and the old photo stays.
  - R4. IF the old photo is gone already, THEN the pipeline shall record the photo as a new one of its target.
  - R5. IF the new photo has the content of the old one, THEN the outcome shall be Unavailable, because core removed the old photo and recorded nothing. A second try then stores the photo by R4.
  - R6. Without an id, each photo of the camera and of the import shall be recorded as before.
forbid:
  - A change to a frozen path, to :core or to a stored photo, or a new dependency
  - A second transaction or a delete of a file in :app for a replaced photo
  - A changed line in PhotoStreamingWiringTest, PhotoOrphanCleanupWiringTest, MediaSurfaceTest or StoragePlacesTest
non_goals:
  - "The control Retake: T2-CAP2-UI-CAMERA-RETAKE. Until then nothing passes an id"
  - "A replacement of an imported photo by an import"
  - "The file of the replaced photo: the photo cleanup deletes it when no active photo names it"
acceptance:
  - "A1 [R1][R2][R3][R5] PhotoImportTest - the record step calls PhotoRun.replace with the old id and does not call record. Replaced gives Recorded with the reuse of the plan and the time, Refused gives RejectedByGuard with its orphan, and the same content and a closed database give Unavailable (dod)."
  - "A2 [R4] PhotoImportTest - after OldPhotoNotActive the step calls record with the same plan and gives its outcome (dod)."
  - "A3 [R1] CameraPhotosTest - the id goes to the pipeline step with the photo (dod)."
  - "A4 [R6] PhotoAnswerTest - each save of the camera page passes no id. The other tests of the media package and the wiring tests of :core pass, and their assertions are unchanged (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test, the new parameters and a recordLanded that ignores the id. The new test fails on its first assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.Photo*WiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.media.*" --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.platform.StoragePlacesTest"
dod_exit: 0
dod_assert: PhotoImportTest and CameraPhotosTest pass - a photo with an old id replaces it, each answer of core has its outcome, and without the old photo the new one is recorded. The other named tests pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - the old id is ignored (A1); a photo without the old one is not recorded (A2); a replaced photo has the old id (A1); the reuse is lost (A1); the time is lost (A1); a refusal reads as Unavailable (A1); the same content reads as recorded (A1); the id does not reach the pipeline step (A3); a save without an id passes one (A4)
doc_sync: None after merge.
---

# T2-CAP2-SVC-CAMERA-REPLACE

## Deliverable
The service behind `Retake` (issue #706).
Changed: `CameraPhotos.save`, `CameraPhotoIngestPipeline.ingest` and `recordLanded` take the id of the photo that the new one replaces.

## Why
`context/DESIGN.md`: `Retake` replaces the last confirmed photo in one core operation, and a failed save keeps the old one.
`PhotoRun.replace` does that in `:core` (T2-CAP2-SVC-RETAKE), and no code of `:app` calls it.

## Design notes
- The new photo has its own file before core replaces the old row. So no moment has a row without a file.
- The old file has no owner after the replacement. `OrphanedAssetCleanup` finds it by the removed row and deletes it when no active photo names it.
- `OldPhotoNotActive` comes when a first try was stored and its answer was lost. `PhotoRun.record` counts one content once for its target, so the second try adds no second photo.
- `SameContentOldRemoved` is a failure result by T2-CAP2-PHOTO-REPLACE. Two photos of a real camera do not have the same bytes, but the virtual scene of the emulator can give them.
- After an error that follows the record, T2-CAP2-SVC-PHOTO-ANSWER asks core for the new id. So a finished replacement counts as stored.
- For `Unavailable` the publication lease keeps its marker, so the photo cleanup can delete an unrecorded file.
- **The target comes from the old row** (T2-CAP2-PHOTO-REPLACE), so `save` does not compare it with its own. RETAKE passes only the id that the same page got from its own save. A later caller with another id must check the target itself.
- **A deleted room.** No statement of the app deletes a `room_instance`. A draft can be discarded while a retake runs. A room photo is then replaced, and Undo shows the new one. Core refuses an item photo, and Undo shows the old one. After the window the cleanup removes the photos of the draft and their files. With the same bytes core removes the old photo, and Undo shows none.

## Device check
None in this card, because nothing passes an id. T2-CAP2-UI-CAMERA-RETAKE runs it on the emulator.

## Order
- T2-CAP2-SVC-PHOTO-ANSWER, which changed `CameraPhotos.kt`, is merged.
- It changes no page. It shares no file with T2-CAP2-UI-CAMERA-TAKE or T2-CAP2-SVC-PHOTO-SMALL, so all three can run at the same time.

## Size estimate
A prototype changes 58 lines: `CameraPhotos.kt` 15, `CameraPhotoIngestPipeline.kt` 3, `PhotoIngestOutcome.kt` 14, `CameraPhotosTest.kt` 10, `PhotoImportTest.kt` 10, `PhotoAnswerTest.kt` 6.
Drafter, 2026-12-30, without Gradle: the tests pass on the merged T2-CAP2-SVC-PHOTO-ANSWER, and the RED stub and each mutant fail one. The scratch run `RetakeAfterDiscardProbe` on the merged core, with real files, markers and the cleanup, gave the results for a discarded draft. No file stayed after the next cleanup.
The limit is 120 lines by `git diff --numstat`, without the card file.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the named tests of `:core` and `:app` pass.

## Attempt evidence
The RED commit is `e5ce07c6a`. The implementation is `7b784a698`.
The size is 87 changed lines by `git diff --numstat`, the card file not counted: 33 in the product files and 54 in the tests.

| Item | Proof | Result |
|---|---|---|
| A1 | `PhotoImportTest`: `a photo takes the place of an old one, each other answer has its outcome, and without the old one it is recorded as new` | passed |
| A2 | The last assertion of the test of A1 | passed |
| A3 | `CameraPhotosTest`: `a photo is decoded near its stored size, turned upright, and stored for its target with the time of the shutter` | passed |
| A4 | `PhotoAnswerTest`: `a photo whose save runs out of memory stays, and a second try stores the same JPEG for the same item with its first time`, and the other tests of the `dod_command` | passed |
| R1 to R4 through `save` | `PhotoImportTest`: `a retake that fails before its record or in it keeps the old photo, and one that fails after it stored the new photo once, also after a second try` | passed |
| A5 | The `dod_command` on `e5ce07c6a`, ended 2026-12-29T15:31Z | exit 1, 122 tests, 2 failed |

### RED (A5)
`recordLanded` had the new parameter and ignored it. Both new tests failed on their first assertion:
- A1: expected `Recorded(..., reusedExistingAsset=true, ...)` for `Replaced`, but found the answer of `record`.
- The retake through `save`: expected `([null], [0])` for a failure in the record, but found `([1], [0, 1])`. Both photos stood.

### Guards
Each loosened form ran alone over the classes of the Gradle build. The control passed its 16 tests, and each form failed a test.

| Loosened form | Fails |
|---|---|
| The old id is ignored | A1, the retake through `save` |
| A photo without the old one is not recorded | A2, the retake through `save` |
| A replaced photo has the old id | A1, the retake through `save` |
| The reuse or the time is lost | A1 |
| A refusal reads as `Unavailable`, or goes to `record` | A1 |
| The same content reads as recorded, or goes to `record` | A1 |
| A closed database goes to `record` | A1 |
| The id does not reach the pipeline step | A3, the retake through `save` |
| A save of the camera page passes an id | A4 |
| After a failure the question names the old id, or the camera does not ask | the retake through `save` |

### A failure on the real core
A scratch test ran `CameraPhotos.save` and `recordLanded` over the real `PhotoRun` on SQLite with real files, for a room photo and for an item photo. Both gave the same results.

| Failure | Answer | Active photo |
|---|---|---|
| Before the record | the `IOException` | the old one |
| In the record: the removal of the old row fails | the `SQLiteException` | the old one |
| In the record: core refuses | `RejectedByGuard` | the old one |
| In the record: the database closed | `Unavailable` | the old one |
| After the record | `Recorded` with the new id | the new one |
| After the record, and the answer is lost | the `IOException` | the new one |
| The same, then one or two more tries | `Recorded` with the id of the first try | the new one, once |
| The same content | `Unavailable` | none (owner ruling of 2026-12-20) |
| The same content, then a second try | `Recorded` | the new one |

### Changes against the prototype
- The comment of `save` names the one case in which no old photo stays: a photo with the same content.
- The test of a retake through `save` is new.

### Limits
- No test runs the two lines that pass the id through `AndroidCameraSteps.ingest` and `CameraPhotoIngestPipeline.ingest`, because a bitmap has no JVM runtime. T2-CAP2-UI-CAMERA-RETAKE runs them on the emulator.
- No `verify-*` skill covers a changed file, so this card has no device run.
