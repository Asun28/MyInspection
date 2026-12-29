---
id: T2-CAP2-UI-CAMERA-SCREEN
title: CameraScreen shows the live preview with the shutter and Close, and a tap stores exactly the part of the photo that the preview shows
status: todo
depends_on: [T2-CAP2-SVC-CAMERA-CUT, T2-CAP2-UI-CAMERA-RULES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CameraScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePhoto.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePhotoTest.kt
  - specs/tasks/T2-CAP2-UI-CAMERA-SCREEN.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'CameraScreen\\|PreviewView\\|ImageCapture' 3307cbf16 -- android (2026-12-29): only the debug probe CameraGhostProbe.kt uses CameraX. CapturePhoto.kt gets two new functions, and no caller changes."
requirements:
  - R1. The live preview of the rear camera shall fill the page behind Close, the name of the item or room, and the shutter Take photo. The preview shall be no stop for a screen reader.
  - R2. WHEN the user taps the shutter while the preview runs, the page shall take one photo in memory and give it to CameraPage with the turn and the crop rectangle of CameraX. That rectangle is the part that the preview shows.
  - R3. IF takePicture throws, for example before the camera is ready, or the copy of the JPEG fails, THEN the capture shall give no photo, so CameraPage reads as missed and stays usable.
  - R4. The page shall ask the camera for the photo size nearest to the long edge of the quality setting, and shall use no size that fits says no to while another one fits.
  - R5. While the preview does not run, and while CameraPage takes no photo, the shutter shall do nothing, shall read as disabled, and shall keep its size and the focus.
  - R6. The page shall show one message at a time. A running photo comes first, then a photo that core did not take, a camera that cannot be opened, a missed photo, and a stored photo. The preview shall stay visible through it.
  - R7. IF the camera gives no picture for 5 seconds, THEN the page shall say that it cannot be opened and name the import. WHEN pictures come again, that message shall go.
  - R8. WHEN core did not take a photo, the message shall offer Try again with the focus. WHEN a photo is stored, the shutter shall have the focus.
  - R9. System Back shall do the same as Close. WHEN CameraPage has closed, or Android opens the page again in a new process, the page shall call onClose.
  - R10. The page shall release the camera when it leaves the screen.
forbid:
  - A change to a frozen path, a manifest or context/DESIGN.md, or a new dependency
  - A TakenPhoto with another part than the crop rectangle of its image
  - A file, a log or a content address for a photo in the page, or an activity, a view or a camera in the retained state
non_goals:
  - "The route, the buttons and the permission: T2-CAP2-UI-CAMERA-TAKE. Until then nothing opens the page"
  - "The last photo with Retake: T2-CAP2-UI-CAMERA-RETAKE"
  - "Flash, overlay, compare, volume keys, an import control on the camera, a preview behind the system bars, and the choice Contains tenant belongings"
  - "A preview that shows the whole photo beside black bars: a question for the owner"
acceptance:
  - "A1 [R1] CapturePhotoTest - an item photo names the item and a room photo the room. Without a draft, and for a room that the draft does not hold, there is no name (dod)."
  - "A2 [R6][R7] CapturePhotoTest - a new page has no message. A missed, a stored, a running and a failed photo each have their own words. A camera that cannot be opened hides the words of a missed and of a stored photo, and not those of a running or a failed photo (dod)."
  - "A3 [R2][R4] The diff shows it: the controller of the PreviewView takes the photo; the part is image.cropRect; no other scale type or view port is set after the first picture; the size filter asks fits and falls back to the smallest size (reviewer-verified against the diff)."
  - "A4 [R1][R3][R5][R6][R8][R9][R10] The diff shows it: the preview has no semantics; the capture catches each failure and always answers; the scope of the page is never cancelled; the message has the 64% scrim; the image is closed; the shutter stays clickable and reads as disabled; Back calls close; the camera is unbound on dispose (reviewer-verified against the diff)."
  - "A5 The other tests of the package pass unchanged (dod)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and the two functions of CapturePhoto.kt, which give null."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*" :app:assembleDebug
dod_exit: 0
dod_assert: CapturePhotoTest passes - the camera names its target and shows one message at a time. The other tests of the package pass, and the debug app is built. The DoD drives no composable; A3, A4 and the device check of T2-CAP2-UI-CAMERA-TAKE cover that.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail CapturePhotoTest - an item photo reads as its room; a room photo has no name; a camera that cannot be opened hides a failed photo; it hides a running photo; a stored photo hides it; a missed photo hides it; a missed photo is silent; a stored photo is silent
doc_sync: None after merge.
---

# T2-CAP2-UI-CAMERA-SCREEN

## Deliverable
The page `CAMERA_CAPTURE` of `context/DESIGN.md` in its smallest form (issue #706, screen fixes 3 and 4): `CameraScreen.kt`, and in `CapturePhoto.kt` the name of the target and the messages.

## Design notes
- **What the user sees is what is stored.** `PreviewView` gives its view port to the controller, which puts it on the preview and on the capture. T2-CAP2-SVC-CAMERA-CUT cuts the photo to the rectangle. A turn of the device with a locked screen changes the turn and not the part.
- **Size asked for:** Low 1280 x 960, Medium 1920 x 1440, High 2560 x 1920, Extra high 4096 x 3072.
- **A phone without it** gives the next larger 4:3 size that fits the memory, else the next smaller one. Without the filter a phone with 4080 x 3060 and 8160 x 6120 gives the second at Extra high. That needs 450 MB.
- The capture stays in memory, so a missed or a refused photo leaves no file.
- `CameraController.takePicture` checks that the provider is there and throws an IllegalStateException when it is not (CameraX 1.5.3, read in its classes). `CameraPage` allows no throw from a capture.
- CameraX tries again while another app holds the camera, so the message of R7 needs no button.
- A rotation makes a new view. `retain` keeps `CameraPage`, so a running save and a failed photo stay. The saved process name differs only in a new process.
- `context/DESIGN.md` has no words for a missed photo and for a camera that cannot be opened. The owner sees the two sentences in the registration.

## Device check
None in this card, because nothing opens the page. T2-CAP2-UI-CAMERA-TAKE drives it.

## Order
- It changes no file of T3-REPORT-PAGE or T2-CAP2-UI-CAMERA-DROP. T2-CAP2-UI-CAMERA-TAKE follows.

## Size estimate
A prototype changes 100 lines: `CameraScreen.kt` 75, `CapturePhoto.kt` 12, `CapturePhotoTest.kt` 13.
Checked by the drafter, 2026-12-29, without Gradle: the compiler takes the screen, the tests pass, the RED stub and each mutant of the hygiene line fail the new test. The page ran on no device.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, the tests of the package pass, and the debug app is built.

## Attempt evidence
The RED commit is `6c0b2d8d2`. The page is in the three commits after it. The merge commits change no file of this card.
The size is 118 changed lines by `git diff --numstat` against master, the card file not counted: `CameraScreen.kt` 88, `CapturePhoto.kt` 12, `CapturePhotoTest.kt` 18.

| Item | Proof | Result |
|---|---|---|
| A1 | `CapturePhotoTest`, the first assertion of the new test | passed |
| A2 | `CapturePhotoTest`, the other assertions of the new test | passed |
| A3 | By reading, and the probe rows for the part | the stored part is the preview |
| A4 | By reading, and the probe rows below | shown on the emulator, see the limits |
| A5 | The GREEN run: 70 tests in 8 classes, 0 failures | passed |
| A6 | The RED run below | exit 1 |

GREEN: the `dod_command` ended 2026-12-29T11:14Z, exit 0. The XML reports have the time of this run.

### RED (A6)
The `dod_command` ran on `6c0b2d8d2`, ended 2026-12-29T10:41Z: exit 1, 70 tests, 1 failure. That commit holds the new test and two functions that give null. The new test failed on its first assertion: `expected [[Wall, Bedroom 2, null, null]] but found [[null, null, null, null]]`.

### Mutants
They ran in one Gradle run in a scratch worktree, with the control green. The two functions stood there unchanged in a file of their own. `CapturePhotoTest` failed for each of the 14.
- The name: an item photo reads as its room; a room photo has no name; any room; any item.
- The order: a camera that cannot be opened hides a failed photo, or a running photo; a stored photo hides it; a missed photo hides it.
- The words: a missed, a stored, a running, a failed photo is silent; a late camera is silent; a new page says `Photo added`.

### Probe on the emulator (A3, A4)
A debug activity in a scratch worktree opened the page. No commit holds it. API 35, camera `virtualscene`, photo 1280 x 960.

| Probe | Seen |
|---|---|
| The part, portrait | cut 0,148 to 1280,812 with turn 90. Scaled to the page it matches the preview best without a shift, correlation 0.9998. At 105 % size: 0.85 |
| The part, landscape | cut 0,247 to 1280,713. Best without a shift, 0.9991. At 105 % size: 0.79 |
| Edges in landscape | the preview spilled over the status bar. `clipToBounds` ends that, and a second run showed it |
| No camera permission | after 5 seconds the message for a camera that cannot be opened. The shutter reads as disabled |
| `takePicture` on a controller that is not ready | `Couldn’t take the photo`, and the next tap stored a photo |
| core did not take the photo | the message, `Try again` has the focus, and it stored the photo. Then the shutter has the focus |
| Back during a save | the page stayed on `Saving…`, then closed. Android lists no camera client |
| A turn during a save | a new activity, still `Saving…`, then `Photo added` |
| A turn just after the tap | one run gave `Couldn’t take the photo`, one gave `Photo added`. The page stayed usable |
| Another lifecycle owner, and back | live again, and a photo stored with each |
| Home | Android lists no camera client. Live again after the return |
| Camera blocked in the privacy settings | the shutter is disabled, and after 5 seconds the message |
| A new process | the page called `onClose` |

### Guards without a unit test
No unit test drives a composable or CameraX. The loosened forms were not run, except where a line says so.
- `isStreaming && isOpen`: `isOpen` is for a camera that another app takes away. CameraX 1.5.3 keeps the stream state on while it opens the camera again (read in the classes of `PreviewStreamStateObserver`). This case was not shown.
- `clipToBounds`: without it the preview spilled, seen in the first run.
- `isReady` on the tap, `opened != process`, `runCatching` around `takePicture`: the probe rows above.
- `runCatching` around the copy, and the size filter with its smallest size: by reading.

### Limits
- After the block in the privacy settings ended, CameraX did not open the camera again in the 90 seconds of the probe. Its state was `CLOSED`, not a new try.
- Not shown: a real phone, a real camera, TalkBack, and another app that takes the camera.
