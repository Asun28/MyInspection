---
id: T2-CAP2-SVC-CAMERA-CUT
title: CameraPhotos stores only the part of a photo that the preview showed, and tells which photo size fits the memory
status: todo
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

## Attempt evidence
Runs of 2026-12-29 (UTC) on base a1558f0dd. The test commit is 48a0ce237 and the code commit 1fa5a4814.

| Item | Proof | Result |
|---|---|---|
| A1 | `CameraPhotosTest`: `the edges of the cut move inward to whole steps of the sample size, so a decode mixes no pixel from outside into the photo` | Pass. M1 to M7, M9 to M11 and G9 fail it |
| A2 | `CameraPhotosTest`: `the stored photo is the part that the preview showed, at each turn` | Pass. M7 and M8 fail it |
| A3, A4 | `CameraPhotosTest`: `the memory and the sample size count the cut only, and a cut that does not lie in the photo stores nothing`, and the test of A1 for a part with moved edges | Pass. M7, M9 to M15 and G1 to G9 fail one of them |
| A5 | `CameraPhotosTest`: `a size fits when its whole photo can be stored now after a quarter turn` | Pass. M16 to M18 fail it |
| A6 | The `dod_command` on 1fa5a4814, with `--rerun` | Exit code 0. 44 tests in 14 fresh reports, 0 failed, 0 skipped. The diff changes no assertion of an earlier test |
| A7 | `AndroidCameraSteps.decode` in the diff, and the device rows below | Met |
| A8 | The `dod_command` on 48a0ce237 | Exit code 1. The four new tests failed, each on an assertion; the other tests passed |

The messages of the RED run (`java.lang.AssertionError`):
- A1: `expected [(decode 3 1/1, PhotoCut(left=1, top=3, right=1922, bottom=1500))] but found [(decode 3 1/4, PhotoCut(left=0, top=0, right=8000, bottom=6000))]`.
- A2: `0 degrees expected [[RSTU, Z[\], bcde]] but found` the six rows of the whole photo.
- A3: `expected [AlreadyInRoom] but found [RejectedTooLarge(width=1000, height=750, requiredBytes=6000000, budgetBytes=3000000)]`.
- A5: `the size that the camera asks for at LOW`.

Mutants of 1fa5a4814, all in one Gradle run with an unchanged control that passed its 7 tests. Each mutant failed a test.
- M1 to M18 are the mutants of the `hygiene` line in its order.
- G1 to G4: a part that lies one pixel over an edge is taken. G5 to G8: a part that touches an edge of the photo is refused.
- G9: the memory counts the moved edges, and the decode gets the edges before the move.

What the caller gets when Android cannot read the part:
- `newInstance` throws an IOException or gives null: `RejectedUndecodable`, as for a whole photo before this card. No decoder exists then.
- `decodeRegion` gives null: `RejectedUndecodable`. It throws: `save` throws the same. The `finally` frees the decoder in both cases.
- A part outside the photo does not reach `decodeRegion`, because `store` refuses it first.

The sample size against the quality setting, computed for the four settings, each long edge of 1 to 16320 pixels and each position of an edge (190866 cases):
- The stored long edge is at most 1 pixel shorter than the setting asks for. That is so only when the part is less than one step longer than a multiple of the setting.
- One edge loses at most 7/8 of a step.

### Device check
Emulator with API 35, app `83f76cf2…` built from 1fa5a4814 and the probe. Each line gives the difference of the outer pixels from the color inside, and after `not moved` the control of its sample size.
```text
PASS gray ff000000 1/1 orientation 1 size (1002, 802) wanted (1002, 802) left,top,right,bottom [0, 0, 0, 0]; not moved [0, 0, 0, 0]
PASS gray ff000000 1/1 orientation 6 size (802, 1002) wanted (802, 1002) left,top,right,bottom [0, 0, 0, 0]; not moved [0, 0, 0, 0]
PASS gray ff000000 1/1 orientation 3 size (1002, 802) wanted (1002, 802) left,top,right,bottom [0, 0, 0, 0]; not moved [0, 0, 0, 0]
PASS gray ff000000 1/1 orientation 8 size (802, 1002) wanted (802, 1002) left,top,right,bottom [0, 0, 0, 0]; not moved [0, 0, 0, 0]
PASS gray ff000000 1/2 orientation 1 size (500, 400) wanted (500, 400) left,top,right,bottom [0, 0, 0, 0]; not moved [191, 191, 127, 127]
PASS gray ff000000 1/2 orientation 6 size (400, 500) wanted (400, 500) left,top,right,bottom [0, 0, 0, 0]; not moved [191, 191, 127, 127]
PASS gray ff000000 1/2 orientation 3 size (500, 400) wanted (500, 400) left,top,right,bottom [0, 0, 0, 0]; not moved [191, 191, 127, 127]
PASS gray ff000000 1/2 orientation 8 size (400, 500) wanted (400, 500) left,top,right,bottom [0, 0, 0, 0]; not moved [191, 191, 127, 127]
PASS gray ff000000 1/4 orientation 1 size (249, 200) wanted (249, 200) left,top,right,bottom [0, 0, 0, 0]; not moved [207, 207, 191, 64]
PASS gray ff000000 1/4 orientation 6 size (200, 249) wanted (200, 249) left,top,right,bottom [0, 0, 0, 0]; not moved [207, 207, 191, 64]
PASS gray ff000000 1/4 orientation 3 size (249, 200) wanted (249, 200) left,top,right,bottom [0, 0, 0, 0]; not moved [207, 207, 191, 64]
PASS gray ff000000 1/4 orientation 8 size (200, 249) wanted (200, 249) left,top,right,bottom [0, 0, 0, 0]; not moved [207, 207, 191, 64]
PASS gray ffffffff 1/1 orientation 1 size (1002, 802) wanted (1002, 802) left,top,right,bottom [0, 0, 0, 0]; not moved [0, 0, 0, 0]
PASS gray ffffffff 1/1 orientation 6 size (802, 1002) wanted (802, 1002) left,top,right,bottom [0, 0, 0, 0]; not moved [0, 0, 0, 0]
PASS gray ffffffff 1/1 orientation 3 size (1002, 802) wanted (1002, 802) left,top,right,bottom [0, 0, 0, 0]; not moved [0, 0, 0, 0]
PASS gray ffffffff 1/1 orientation 8 size (802, 1002) wanted (802, 1002) left,top,right,bottom [0, 0, 0, 0]; not moved [0, 0, 0, 0]
PASS gray ffffffff 1/2 orientation 1 size (500, 400) wanted (500, 400) left,top,right,bottom [0, 0, 0, 0]; not moved [191, 191, 127, 127]
PASS gray ffffffff 1/2 orientation 6 size (400, 500) wanted (400, 500) left,top,right,bottom [0, 0, 0, 0]; not moved [191, 191, 127, 127]
PASS gray ffffffff 1/2 orientation 3 size (500, 400) wanted (500, 400) left,top,right,bottom [0, 0, 0, 0]; not moved [191, 191, 127, 127]
PASS gray ffffffff 1/2 orientation 8 size (400, 500) wanted (400, 500) left,top,right,bottom [0, 0, 0, 0]; not moved [191, 191, 127, 127]
PASS gray ffffffff 1/4 orientation 1 size (249, 200) wanted (249, 200) left,top,right,bottom [0, 0, 0, 0]; not moved [207, 207, 191, 64]
PASS gray ffffffff 1/4 orientation 6 size (200, 249) wanted (200, 249) left,top,right,bottom [0, 0, 0, 0]; not moved [207, 207, 191, 64]
PASS gray ffffffff 1/4 orientation 3 size (249, 200) wanted (249, 200) left,top,right,bottom [0, 0, 0, 0]; not moved [207, 207, 191, 64]
PASS gray ffffffff 1/4 orientation 8 size (200, 249) wanted (200, 249) left,top,right,bottom [0, 0, 0, 0]; not moved [207, 207, 191, 64]
PASS color ff00c800 1/1 orientation 1 size (1002, 802) wanted (1002, 802) left,top,right,bottom [0, 1, 1, 2]; not moved [179, 179, 179, 179]
PASS color ff00c800 1/1 orientation 6 size (802, 1002) wanted (802, 1002) left,top,right,bottom [2, 0, 1, 1]; not moved [179, 179, 179, 179]
PASS color ff00c800 1/1 orientation 3 size (1002, 802) wanted (1002, 802) left,top,right,bottom [1, 2, 0, 1]; not moved [179, 179, 179, 179]
PASS color ff00c800 1/1 orientation 8 size (802, 1002) wanted (802, 1002) left,top,right,bottom [1, 1, 2, 0]; not moved [179, 179, 179, 179]
PASS color ff00c800 1/2 orientation 1 size (500, 400) wanted (500, 400) left,top,right,bottom [0, 0, 0, 2]; not moved [190, 190, 126, 126]
PASS color ff00c800 1/2 orientation 6 size (400, 500) wanted (400, 500) left,top,right,bottom [2, 0, 0, 0]; not moved [190, 190, 126, 126]
PASS color ff00c800 1/2 orientation 3 size (500, 400) wanted (500, 400) left,top,right,bottom [0, 2, 0, 0]; not moved [190, 190, 126, 126]
PASS color ff00c800 1/2 orientation 8 size (400, 500) wanted (400, 500) left,top,right,bottom [0, 0, 2, 0]; not moved [190, 190, 126, 126]
PASS color ff00c800 1/4 orientation 1 size (249, 200) wanted (249, 200) left,top,right,bottom [0, 0, 0, 0]; not moved [207, 207, 190, 62]
PASS color ff00c800 1/4 orientation 6 size (200, 249) wanted (200, 249) left,top,right,bottom [0, 0, 0, 0]; not moved [207, 207, 190, 62]
PASS color ff00c800 1/4 orientation 3 size (249, 200) wanted (249, 200) left,top,right,bottom [0, 0, 0, 0]; not moved [207, 207, 190, 62]
PASS color ff00c800 1/4 orientation 8 size (200, 249) wanted (200, 249) left,top,right,bottom [0, 0, 0, 0]; not moved [207, 207, 190, 62]
DONE failures 0 of 36, controls that show the outside 6 of 6
```
The lane added lines to the probe. Two grays inside black and inside white differed by at most 1 with moved edges, at the sample sizes 1, 2, 4 and 8. Without the move they differed by 24 to 130 at 2, 4 and 8.
For a GIF, a text and an empty file, `newInstance` threw `IOException: Image format not supported`, and `decode` gave null.
The probe and its line of the debug manifest are in no commit.

Limits:
- At the sample size 1 the two outer pixels at an odd edge can hold a mix of the color, not of the brightness, from outside. The control of the green case shows it: 179. The JPEG itself holds that mix, as the section Device check of the contract says.
- Not proven: a JPEG of a real camera, a real phone, and Android 8 to 14.

Size by `git diff --numstat`, the card file not counted: 88 lines.
