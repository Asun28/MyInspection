---
id: T2-CAP2-SVC-PHOTO-SMALL
title: A page gets a stored photo by its id as a small upright picture, or nothing when the photo or its file is gone
status: todo
depends_on: [T2-CAP2-SVC-PHOTO-ANSWER]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/media/SmallPhoto.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/SmallPhotoTest.kt
  - specs/tasks/T2-CAP2-SVC-PHOTO-SMALL.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'inSampleSize\\|BitmapFactory.decodeFile' 8fb0e565e -- android/app/src/main (2026-12-30): the PDF export decodes a stored photo too, through a port that needs a page canvas. The rule for its sample size is PdfImageSampling of core, and this card uses it."
requirements:
  - R1. smallPhoto shall find the file of an active photo by its id through PhotoRun.storedPath of T2-CAP2-SVC-PHOTO-ANSWER.
  - R2. smallPhoto shall decode that file with the sample size of PdfImageSampling, so its long side has the asked size or more.
  - R3. IF there is no active photo or no regular photo file at a safe path, or IF the read ends with an Exception or an OutOfMemoryError, THEN smallPhoto shall give nothing. A CancellationException and each other Error shall go through.
forbid:
  - A change to a frozen path, a query or a stored photo, or a new dependency
  - A write, a delete or a hash of a file
  - A change of PhotoRun
non_goals:
  - "The page that shows the picture: T2-CAP2-UI-CAMERA-RETAKE, and later the photo tile of the capture page"
  - "A store of small pictures. A page decodes the picture when it shows it"
  - "A check that the file is unchanged: the report does that"
acceptance:
  - "A1 [R1][R3] SmallPhotoTest - the file of a stored photo is read. A photo without a file, a file outside the photo folders, a path out of the media root, an unknown photo and a closed database give nothing. A read that throws OutOfMemoryError gives nothing, and a cancellation goes through (dod)."
  - "A2 MediaSurfaceTest passes unchanged, so only the media package uses MediaFileStore (dod)."
  - "A3 [R2] The two decodes read the bounds first and then the sampled picture (reviewer-verified against the diff)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and a readStored that gives null. The new tests fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.media.*" --tests "nz.myinspection.app.platform.composition.*"
dod_exit: 0
dod_assert: SmallPhotoTest passes - an active photo has its picture, and each other case gives nothing. The other named tests pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - a file is read without the check of its path (A1); ended memory ends the app (A1); a cancellation is lost (A1)
doc_sync: None after merge.
---

# T2-CAP2-SVC-PHOTO-SMALL

## Deliverable
The read behind the last photo of the camera (issue #706). The photo tile of the capture page can use it too.

## Why
`context/DESIGN.md`: the last-shot panel shows the saved photo. `CameraPage` holds no stored photo (T2-CAP2-UI-CAMERA-RULES tests that with weak references), so the panel keeps the id only and reads the stored file.

## Design notes
- The stored file is upright and holds only the part that the preview showed. So the picture on the panel is the one that the report prints.
- A photo of 4096 x 1843, the part that a high screen shows, has the sample size 4 for 640 pixels. Its picture needs 1.9 MB.

## Device check
None in this card, because no page calls it. T2-CAP2-UI-CAMERA-RETAKE runs it on the emulator.

## Order
- After T2-CAP2-SVC-PHOTO-ANSWER, which adds `PhotoRun.storedPath`. This card only adds files, so it can run beside T2-CAP2-UI-CAMERA-TAKE and T2-CAP2-SVC-CAMERA-REPLACE. T2-CAP2-UI-CAMERA-RETAKE needs it.

## Size estimate
A prototype changes 38 lines: `SmallPhoto.kt` 18, `SmallPhotoTest.kt` 20.
Drafter, 2026-12-30, without Gradle: the tests pass, and the RED stub and each mutant fail one.
The limit is 120 lines by `git diff --numstat`, without the card file.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the named tests pass.

## Attempt evidence
The RED commit is `d33b83e93`. The implementation is `90bbe585b`. A later commit changes only the comment of `smallPhoto`, so that it says what R3 says.
The size is 87 changed lines by `git diff --numstat`, the card file not counted: 29 in `SmallPhoto.kt` and 58 in `SmallPhotoTest.kt`.

| Item | Proof | Result |
|---|---|---|
| A1 | `SmallPhotoTest`: `only an active photo with a regular file at a safe path is read` | passed |
| A1 | `SmallPhotoTest`: `a failed read and ended memory give nothing, and a cancellation and another Error go through` | passed |
| A2 | `MediaSurfaceTest`, unchanged | passed |
| A3 | `smallPhoto` in the diff: the first decode sets `inJustDecodeBounds`, the second sets `inSampleSize` | by reading, no JVM test |
| A4 | The `dod_command` on `d33b83e93`, ended 2026-12-29T15:17Z | exit 1, 59 tests, 2 failed |

### RED (A4)
Both new tests failed on an assertion:
- `expected [{stored=a picture}] but found [{}]`
- `Expected an exception of class java.util.concurrent.CancellationException to be thrown, but was completed successfully`

### Guards
Each loosened form ran in one Gradle run beside an unchanged copy, which passed its 2 tests.

| Guard | Loosened form | Result |
|---|---|---|
| the path | no check before `resolve` | fails the first test |
| the path | no check at all | fails the first test |
| the path | the check follows a link | fails the first test |
| the path | `File(mediaRoot, it)` in place of `MediaFileStore.resolve` | equivalent: `photoAssetExists` did the same check just before. Only a file that is swapped between the two calls can tell them apart |
| ended memory | not caught | fails the second test |
| a cancellation | not caught apart, so it gives null | fails the second test |
| an Exception | not caught | fails both tests |
| another Error | caught too | fails the second test |

### Read, not run
- A file that does not decode has the size -1. `PdfImageSampling.inSampleSize` requires a positive size and throws, so no second decode runs and the answer is null.
- The camera and the imports store upright pixels (`PhotoOrientationBaker`), and `Bitmap.compress` writes no EXIF. So `smallPhoto` turns nothing.

### Amendment
R3 has the text of the amendment on master `8c2fb5c46` (revision 1), which settles the finding of review decision 1.
