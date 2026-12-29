---
id: T2-CAP2-SVC-CAMERA-CUT
title: CameraPhotos stores only the part of a photo that the preview showed, and tells which photo size fits the memory
status: merged
depends_on: [T2-CAP2-SVC-CAMERA-PHOTO]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/media/CameraPhotos.kt
  - android/app/src/test/kotlin/nz/myinspection/app/media/CameraPhotosTest.kt
  - specs/tasks/T2-CAP2-SVC-CAMERA-CUT.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'TakenPhoto(\\|CameraSteps<' 3307cbf16 -- android (2026-12-29): only CameraPhotos.kt and CameraPhotosTest.kt. No page makes a TakenPhoto yet."
requirements:
  - R1. A TakenPhoto shall hold the part of its JPEG that the preview showed, in the pixels of the JPEG before its turn.
  - R2. CameraPhotos shall decode, turn and store only that part, with its edges moved inward to multiples of the sample size. So the user loses less than one step of the sample size at each edge, and no stored pixel comes from outside the part.
  - R3. The sample size shall come from the size of that part, and the memory check shall count the part with its moved edges.
  - R4. IF that part does not lie in the photo, or is empty before or after its edges move, THEN CameraPhotos shall decode and store nothing and shall answer RejectedUndecodable.
  - R5. CameraPhotos shall tell for a photo size whether a whole photo of it can be stored now at the present quality after a quarter turn.
forbid:
  - A change to a frozen path, to :core, to the import or to CameraPhotoIngestPipeline, or a new dependency
  - A decode of the whole photo before the cut
  - A default value for the part
  - A commit of the probe or of its line in the debug manifest
non_goals:
  - "The way out for the user after a refused part. The page keeps the photo, and each second try fails: T2-CAP2-UI-CAMERA-DROP drops such a photo"
  - "The part itself: CameraX gives it, and T2-CAP2-UI-CAMERA-SCREEN passes it on"
acceptance:
  - "A1 [R2] CameraPhotosTest - at the sample sizes 1, 2 and 4 a part with four odd edges is decoded with each edge at the next multiple inside it (dod)."
  - "A2 [R1][R2] CameraPhotosTest - for a turn of 0, 90, 180 and 270 degrees the stored picture is the part that the user saw upright. (dod)."
  - "A3 [R3] CameraPhotosTest - half of a photo, and a part with moved edges at sample size 2, pass after a quarter turn with exactly their own need and are refused with one byte less. A narrow part of a large photo is decoded in full size when half of it would be shorter than a stored photo (dod)."
  - "A4 [R4] CameraPhotosTest - a part over one of the four edges, one without width or height, and one that is empty after its edges move are refused, and nothing is decoded (dod)."
  - "A5 [R5] CameraPhotosTest - with the memory of an app of 256 MB the sizes 1280 x 960, 1920 x 1440, 2560 x 1920 and 4096 x 3072 fit at their quality. 8160 x 6120 does not fit at Extra high and fits at Low, and 4000 x 3000 does not fit at High (dod)."
  - "A6 The three tests that exist pass, and their assertions are unchanged. MediaSurfaceTest and the wiring tests of :core pass unchanged (dod)."
  - "A7 [R2] The Android step reads the part with BitmapRegionDecoder and frees the decoder (reviewer-verified against the diff). Attempt evidence holds the section Device check of this card."
  - "A8 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new tests, the new types, a save that takes the whole photo, edges that stay and a fits that says no. The four new tests fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.Photo*WiringTest" :app:testDebugUnitTest --tests "nz.myinspection.app.media.*"
dod_exit: 0
dod_assert: CameraPhotosTest passes - only the part that the preview showed is stored at each turn, its edges move inward, and a part outside the photo stores nothing. The other named tests pass.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - the edges stay (A1); they move outward (A1); one edge stays (A1, four mutants); the whole photo is stored (A2); the part is turned too (A2); the memory counts the whole photo, or the part before the move (A3, two mutants); the sample size counts the whole photo (A3); a part over one edge is taken (A4, four mutants); fits without the turn, without the sample size, or always (A5, three mutants)
doc_sync: None after merge.
---

# T2-CAP2-SVC-CAMERA-CUT

## Deliverable
The service stores what the user saw, and nothing beside it (issue #706, screen fix 3).

## Why
A preview that fills the screen hides about 40 % of the short side of a photo on a phone of 20:9 (computed). That part can show belongings of a tenant.
CameraX gives the shown part of a photo in memory as a rectangle and does not cut the JPEG. The merged `CameraPhotos` would store the hidden part.

## Facts (CameraX 1.5.3 and the image library of Android, read 2026-12-29)
- `PreviewView` gives its view port to the controller, which puts it on the preview and on the capture. So the rectangle of a photo is the part on the screen, in the pixels of the JPEG before the turn.
- With a sample size s one decoded pixel is the average of s x s pixels, and a region starts at `subset->x() / sampleSize`, rounded down (`SkSampledCodec.cpp`, line 100 in Android 8 and in main). So an odd left or upper edge mixes in pixels from outside.
- The same steps with libjpeg-turbo on a computer: at odd edges the outer pixels differ by 62 to 207 of 255 from the color inside the part. With moved edges they differ by at most 2.

## Design notes
- The cut comes before the turn. A photo of 4080 x 3060 needs 100 MB with a turn, and its part on a phone of 20:9 needs 60 MB.
- A part outside the photo belongs to another size. A clip of it could store a hidden part, so the photo is refused.
- `fits` counts the whole photo, because the camera chooses its size before a view port exists.

## Device check
The lane runs the uncommitted probe `CameraCutProbeActivity` on the emulator. The coordinator gives it with its steps.
It makes a JPEG of 1600 x 1200 with one color inside the part 301, 203, 1303, 1005 and another outside. It runs `AndroidCameraSteps.decode` and the turn at the sample sizes 1, 2 and 4 and for 0, 90, 180 and 270 degrees.
1. In each of the 36 cases the size is right, and the outer pixels at the four edges differ by at most 16 of 255 from the color inside.
2. The control reads the part with its edges not moved. At the sample sizes 2 and 4 each edge differs by more than 16.

Tolerance: one line from outside changes a pixel by at least 62, and a JPEG at quality 100 rounds by a few steps, so 16 separates both.
A JPEG holds one color for 2 x 2 pixels, but a brightness for each. So at the sample size 1 the two outer pixels of green beside red mix both colors in the photo itself, and the probe starts at the third one. Black beside white has no such mix.

## Order
- It runs beside T3-REPORT-PAGE and each card that does not change the two files. T2-CAP2-UI-CAMERA-SCREEN follows.

## Size estimate
A prototype changes 86 lines: `CameraPhotos.kt` 36, `CameraPhotosTest.kt` 50.
Checked by the drafter, 2026-12-29, with TestNG and without Gradle: all tests of the class pass, the four new ones fail on the stub of the RED, and each mutant of the hygiene line fails the test that it names. The probe compiles and did not run.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and the named tests of `:core` and `:app` pass.
