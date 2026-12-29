---
id: T2-CAP2-SVC-PHOTO-ANSWER
title: A recorded photo counts as stored whatever its cleanup does, and ended memory is a problem on the page and not the end of the app
status: todo
depends_on: [T2-CAP2-UI-CAMERA-SCREEN, T5-RESTORE-QUIET-PHOTOS]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/PhotoRun.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/PhotoRunCommandTest.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoIngestOutcome.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoRuntimeStorage.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoImport.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/CameraPhotos.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePhoto.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/PhotoImportTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/CameraPhotosTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/PhotoAnswerTest.kt
  - specs/tasks/T2-CAP2-SVC-PHOTO-ANSWER.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'PhotoImportPipeline.ingest\\|CameraPhotoIngestPipeline.ingest\\|CameraSteps<\\|: PhotoRun\\b\\|PhotoRun::class' 501355919 -- android (2026-12-29): one call of each pipeline, in PhotoRuntimeStorage.kt and in CameraPhotos.kt. The pipeline and PhotoImport.save both close the source, so both get one stream whose close changes no answer. CameraSteps and PhotoRun have one implementation each, and two fakes of CameraSteps change."
requirements:
  - R1. IF an ingest ends with an Exception or an OutOfMemoryError after core recorded the photo, THEN the save shall give Recorded, for the camera and the import.
  - R2. IF it ends so before the record, or core cannot say what it recorded, THEN it shall throw that first failure.
  - R3. PhotoRun shall give the path of an active photo by its id, and nothing for a removed or an unknown photo.
  - R4. A photo of the camera shall have the target and the problems of an import.
  - R5. IF the memory ends before the record, THEN the page shall get TOO_LARGE, and the app shall go on. An Exception shall give NOT_STORED, as today. Each other Error shall go through, before and after the record.
  - R6. A CancellationException shall go through in each case, also from the question to core or the close. This comes before R2.
  - R7. WHEN the user tries a failed photo of the camera again, the save shall get the same JPEG, target and first time.
  - R8. IF the ingest of an import gave an answer and only the close of the source fails so, THEN that answer shall stand, without a question to core.
forbid:
  - A change to a frozen path, a query, a pipeline or VerifiedAssetWorkflow, or a new dependency
  - A change of the words of a problem
non_goals:
  - "The camera page and its buttons: T2-CAP2-UI-CAMERA-TAKE"
  - "The file that a failed cleanup leaves: T2-CAP2-SVC-PHOTO-LEFTOVERS"
  - "An outcome of its own for ended memory: proposals #937 to #939"
acceptance:
  - "A1 [R1][R5][R6] PhotoAnswerTest - before the record a full disk reads as not stored, and ended memory as too large. After the record both read as added. A cancellation and a StackOverflowError go through at both points (dod)."
  - "A2 [R4][R7] PhotoAnswerTest - after ended memory the photo stays on the page, and the second try gives the same JPEG, item and first time (dod)."
  - "A3 [R5][R6] PhotoAnswerTest - the import has two new answers. Ended memory reads as too large (before, it ended the app). A cancellation goes through (before, not stored), and a StackOverflowError as before (dod)."
  - "A4 [R1][R2][R5][R6] PhotoImportTest - an import that ends with an IOException or with ended memory gives Recorded when core holds its id. It throws the first failure when core holds no such photo, throws or has no memory. A StackOverflowError and a cancellation, also one of the question or the close, go through (dod)."
  - "A5 [R3] PhotoRunCommandTest - on real SQLite the active photo has its path. After a retake the new photo has its own path and the old one none, and an unknown id has none (dod)."
  - "A6 CapturePhotoTest passes unchanged, so each other answer of the import stays. The test of a closed gate in PhotoImportTest passes unchanged (dod)."
  - "A7 [R8] PhotoImportTest - the close fails with an IOException and with ended memory. Recorded, a refusal and Unavailable stand. After Unavailable the test fails at each call of core (dod)."
  - "A8 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new tests, a storedPath that gives null, a storedOrThrow that throws each failure, a CameraPhotos.problem that gives NOT_STORED, and no catch of ended memory."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.PhotoRunCommandTest" --tests "nz.myinspection.core.application.CommandSurfaceTest" :app:testDebugUnitTest --tests "nz.myinspection.app.media.*" --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: The named tests pass - a recorded photo counts as stored, and each failure before the record has its problem.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - a failure after the record reads as not stored; each failure counts as stored; a failure of core hides the first one; another Error or a cancellation is stored, or the one of the question or the close is lost; a failed close changes an answer; a closed gate asks core; the camera or the import does not ask core; a removed photo has a path; a photo of an item goes to its room; a problem is lost; ended memory reads as not stored, or it ends the app; each other Error is hidden; a cancellation is a problem; a failed save keeps its bitmap
doc_sync: None after merge.
---

# T2-CAP2-SVC-PHOTO-ANSWER

## Deliverable
The page tells the truth about a save that failed.

## What the user sees
| The save ends with | Before the record | After the record |
|---|---|---|
| a full disk or any other Exception | "It is not stored on this device." and `Try again` | the photo is added |
| ended memory | "The photo needs more memory than is free now." and `Try again` | the photo is added |

## Why
A save first records a photo. Then it deletes its temporary file, frees its bitmaps and closes the source. A failure there reads as "not stored" today.

## Design notes
- After a failure `storedOrThrow` asks core for the new id, because only the database knows whether the record stands.
- When core cannot answer, `Try again` is safe: core gives Recorded for a photo that the target already has.
- An import of a photo that the room already has still reads as not stored when its cleanup fails.
- A closed gate of T5-RESTORE-QUIET-PHOTOS gives Unavailable before the first step. That is an answer and starts no question (R8). `storedPath` never asks for the gate, so the question waits for no save and no restore.
- Android throws a provider's error from the read at EOF, before the record (R2). The close never throws it (ParcelFileDescriptor, API 37), so R8 hides no transfer failure.
- Known limit, as on master: if a provider ends early without an error, neither read nor close reports it, and a photo that still decodes is stored.

## Order
- After T2-CAP2-UI-CAMERA-SCREEN and T5-RESTORE-QUIET-PHOTOS (the same files). T2-CAP2-UI-CAMERA-TAKE waits for this card.

## Size estimate
A prototype changes 114 lines, 67 of them in tests.
Drafter, 2026-12-30, without Gradle: the tests pass, and the RED stubs and each mutant fail one.
The limit is 120 lines by `git diff --numstat`, without the card file.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the named tests pass.

## Attempt evidence
The RED commit is `c89e32632`. The implementation is `bea994860`. The commit `0c31ed861` adds one case to the test of A4. The last code commit repairs the finding of review decision 1.
The size is 113 changed lines by `git diff --numstat`, the card file not counted: 44 in the product files and 69 in the tests.

| Item | Proof | Result |
|---|---|---|
| A1 | `PhotoAnswerTest`: `an error before the record has its problem, and after the record the photo is added` | passed |
| A2 | `PhotoAnswerTest`: `a photo whose save runs out of memory stays, and a second try stores the same JPEG for the same item with its first time` | passed |
| A3 | `PhotoAnswerTest`: `an import that runs out of memory reads as too large, and a fault of the code goes through as before` | passed |
| A4 | `PhotoImportTest`: `a photo that core recorded before an error is stored, and each other error is thrown` | passed |
| A5 | `PhotoRunCommandTest`: `the stored path is the one of an active photo, and a replaced or an unknown photo has none` | passed |
| A6 | `CapturePhotoTest` and the test of the closed gate in `PhotoImportTest`, both unchanged | passed |
| A7 | The test of A4: the close fails with an IOException and with ended memory | passed |
| A8 | The `dod_command` on `c89e32632`, ended 2026-12-29T13:12Z | exit 1, 127 tests, 5 failed |

### RED (A8)
Three tests failed on an assertion, and two on the failure that the stub throws:
- A5: `did not expect to find [photos/...jpg] but found [null]`
- A1: `expected [[NOT_STORED, TOO_LARGE]] but found [[NOT_STORED, NOT_STORED]]`
- A2: `expected [(..., TOO_LARGE)] but found [(..., NOT_STORED)]`
- A3: the `OutOfMemoryError` of the import reached the test
- A4: the `IOException` of the import reached the test, although core held the photo

### Guards
Each loosened form ran alone over the classes of the Gradle build. The controls passed their 14 and 13 tests.
Each form failed a test: A4 stands for the test of A4 and A7.

| Guard | Loosened form | Fails |
|---|---|---|
| the save | a failure, or only ended memory, after the record is an error | A1, A4 |
| the save | a cancellation or another Error after the record is stored | A1, A4 |
| the first failure | each failure counts as stored | A1, A2, A4 |
| the question | its Exception, or its ended memory, hides the first failure | A4 |
| the question | its cancellation, or its other Error, is lost | A4 |
| who asks | the import does not ask, or a closed gate asks | A4 |
| who asks | the camera does not ask | A1 |
| the close | its failure or its ended memory changes an answer, or `Unavailable` | A4 |
| the close | its cancellation or its other Error is lost | A4 |
| the close | an earlier failure hides its cancellation or its other Error | A4 |
| the close | nobody closes the source | A4 and the first test of `PhotoImportTest` |
| the path | a removed photo has a path, or no photo has one | A5 |
| the page | a cancellation is a problem, or another Error is hidden | A1, A3 |
| the page | ended memory reads as not stored, or ends the app | A1, A2, A3 |
| the page | a problem is lost | A1, A2 |
| the page | a photo of an item goes to its room | A2 |
| the bitmap | a failed save keeps it | `CameraPhotosTest` |

The other Error of the question passed at first. The commit after the implementation adds its case to the test of A4.

### Changes against the prototype
`PhotoImport.save` alone closes the source, in `finally`. The pipeline gets a stream whose close does nothing, because the pipeline and `use` hide a failure of the close behind an earlier one (R5, R6).

### Review decision 1
F1: a read failed and the first close was cancelled or gave another Error, the pipeline hid that, and the second close did nothing. The test of A4 now uses a source whose first close fails and whose later ones do not. It failed on `6bb4d2fa8` with `Expected an exception of class java.util.concurrent.CancellationException to be thrown, but was completed successfully`, and it passes on the repair.

### Limits
- Not shown: ended memory with a real bitmap, and a provider that fails in its close. A bitmap has no JVM runtime.
- The import and the camera pass a real file and a real database only in the flow on the emulator, which has no failed save.
