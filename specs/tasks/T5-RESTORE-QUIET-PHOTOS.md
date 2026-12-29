---
id: T5-RESTORE-QUIET-PHOTOS
title: A restore also waits for the file of a photo, because the file and its record are one write of the app
status: todo
depends_on: [T5-RESTORE-QUIET-WRITES]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/application/PhotoRun.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/CameraPhotos.kt
  - android/app/src/main/kotlin/nz/myinspection/app/media/PhotoRuntimeStorage.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/RequestRestoreTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/PhotoImportTest.kt
  - specs/tasks/T5-RESTORE-QUIET-PHOTOS.md
plan_ref: plans/backup-restore.md
sweep: "On 6996d15f1, git grep -n 'Pipeline.ingest(' finds two calls in the main code: the import in PhotoRuntimeStorage.kt and the camera in CameraPhotos.kt. PhotoRun has one implementation in the main code, PhotoRunCommand."
requirements:
  - R1. WHEN the app stores a photo of the camera or of an import, its file and its record shall be one gated write, so a request for a restore waits for both.
  - R2. WHILE the request waits for a photo, other writes of the app shall go on.
  - R3. WHILE a request runs, and after a request that can stand, the app shall begin to store no photo. It shall answer PhotoIngestOutcome.Unavailable, as it does for a closed gate today, and write no file.
  - R4. IF the request does not stand, THEN the app shall store photos again.
forbid:
  - A change to ApplicationAssembly.kt, PhotoImportPipeline.kt or CameraPhotoIngestPipeline.kt
  - A change to context/DESIGN.md, to a frozen path or to a table, a new dependency or a new permission
non_goals:
  - "The copy of an original in the folder photo-import: no restore replaces that folder, and issue #952 covers its cleanup"
  - "The text for a photo that is not stored: the pages of the capture have it"
acceptance:
  - "A1 [R1][R2] RequestRestoreTest, a restore waits for the file and the record of a photo, and until then other writes go on (dod)."
  - "A2 [R3][R4] RequestRestoreTest, during a request nothing writes, and only after a request that does not stand the app writes on. A photo is now one of the writes that it looks at (dod)."
  - "A3 [R3] PhotoImportTest, while the app asks for a restore, no import and no photo of the camera begins (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the tests and a PhotoRun.storing that runs its block without the gate and has no caller. A1, A2 and A3 fail on an assertion."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.application.*" :app:testDebugUnitTest --tests "nz.myinspection.app.media.*"
dod_exit: 0
dod_assert: Every test of the two filters passes. With the test commit of A4 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a photo passes the gate (A1, A2), a refused photo throws (A2); the camera or the import stores beside the gate, a refused photo asks core again (A3)
doc_sync: None after merge.
---

# T5-RESTORE-QUIET-PHOTOS

## Deliverable
`PhotoRun.storing(ingest)` runs the write of a photo file and of its record as one gated write. The camera and the import call it.

## Why
A photo file is written before its record. T5-RESTORE-QUIET-WRITES waits for the record only. A request between the two gives a file without a record, and the user is told that the photo is not stored. With this card the restore waits, and the photo is stored.

## Decisions
- **One write around the pipeline and not two.** The record inside it passes the gate again on the same thread, which T5-RESTORE-QUIET-WRITES allows.
- **No photo waits for a restore.** It gets the answer `Unavailable` at once, which the pages know already.
- **A slow photo can refuse a restore.** If a photo takes longer than the limit of the caller, the request is not asked, and the user can ask again.

## Not proven
- No test ran with the camera or on Android.

## Order
It starts after T5-RESTORE-QUIET-WRITES, and it must be merged before T5-RESTORE-PAGE-CONFIRM, the first card in which a user can ask for a restore. It shares files with three drafts of the camera. T2-CAP2-SVC-PHOTO-ANSWER changes `PhotoRun.kt`, `CameraPhotos.kt`, `PhotoRuntimeStorage.kt` and `PhotoImportTest.kt`. T2-CAP2-SVC-CAMERA-REPLACE changes `CameraPhotos.kt` and `PhotoImportTest.kt`. T2-CAP2-SVC-PHOTO-LEFTOVERS changes `RequestRestoreTest.kt`. None of them needs this card, and this card needs none of them, so two of them that share a file run one after the other. The later one keeps the lines of both.

## Drafting evidence
Runs of 2026-12-30 on a4df754a4 with the Kotlin 2.4.10 compiler and TestNG, without Gradle where not said.
- RED, the stub of A4: `a restore waits for the file and the record of a photo`, `during a request nothing writes` and `while the app asks for a restore` fail, each on an assertion. The other 11 tests pass.
- GREEN, the prototype: 14 of 14 tests pass: 4 of `RequestRestoreTest`, 3 of `PhotoImportTest` and 7 of `CameraPhotosTest`.
- Mutants: 4 of 4 fail a named test.
- Gradle did not run on this prototype before the registration.

## Size estimate
A prototype changes 42 lines by `git diff --numstat`, added/deleted: `PhotoRun.kt` 5/0, `CameraPhotos.kt` 4/1, `PhotoRuntimeStorage.kt` 1/1, `RequestRestoreTest.kt` 9/9, `PhotoImportTest.kt` 10/2.

The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two filters passes.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `RequestRestoreTest`: `a restore waits for the file and the record of a photo, and until then other writes go on` | Pass on a162d956d. M1 and M2 fail it. |
| A2 | `RequestRestoreTest`: `during a request nothing writes, and only after a request that does not stand the app writes on` | Pass on a162d956d. M1 and M3 fail it. |
| A3 | `PhotoImportTest`: `while the app asks for a restore, no import and no photo of the camera begins` | Pass on a162d956d. M4 to M8 fail it. |
| A4 | The `dod_command` on the test commit 19be9dc9c | Exit 1, 177 tests, 3 failed: the tests of A1, A2 and A3, each on an assertion. |

The messages of the RED run (`java.lang.AssertionError`):
- A1: `expected [[Done(value=another write), file, record, request]] but found [[request, Closed, file]]`
- A2: `during the request expected [[Closed, null, RETRY]] but found [[Closed, stored, RETRY]]`
- A3: `the pipeline ran`

Mutants, each compiled alone with the Kotlin 2.4.10 compiler, without Gradle. The controls passed their 5 and 10 tests.
- `PhotoRun.kt`: M1 a photo passes the gate; M2 the gate is looked at before the photo and not held; M3 a refused photo throws.
- `CameraPhotos.kt`: M4 the Android steps store beside the gate; M5 `save` does not call `storing`; M6 a refused photo is stored after all.
- `PhotoRuntimeStorage.kt`: M7 the import stores beside the gate; M8 a refused photo asks core again.

The test `a restore waits for a write that runs, and until then its own steps and other writes go on` stays as it was. The prototype replaced it with the test of A1.

The locks, read in the code: a photo takes `onePhoto`, then the gate, then `PhotoAssetLock`. Only `PhotoImport.save` and `CameraPhotos.save` take `onePhoto`, and neither runs inside a gated write. A gated write never waits at the gate, so a cleanup that holds `PhotoAssetLock` cannot wait there for a restore. The gate opens no transaction.

Size by `git diff --numstat`, the card file not counted: 42 lines, `PhotoRun.kt` 5/0, `CameraPhotos.kt` 4/1, `PhotoRuntimeStorage.kt` 1/1, `RequestRestoreTest.kt` 14/3, `PhotoImportTest.kt` 11/2.
