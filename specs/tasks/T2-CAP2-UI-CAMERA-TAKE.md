---
id: T2-CAP2-UI-CAMERA-TAKE
title: Take photo and Take room photo open the camera from the capture page, and without the permission the import stays the way on
status: merged
depends_on: [T2-CAP2-UI-CAMERA-FIT, T2-CAP2-SVC-PHOTO-ANSWER]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePhoto.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppNavigation.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePhotoTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-CAMERA-TAKE.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'CaptureScreen(\\|Import room photo\\|PhotoImport.problem' 6ee7bd8d0 -- android scripts .claude (2026-12-29): one call of CaptureScreen in AppHost.kt, one button, its text in part 6 of the flow, and one test of problem. The import keeps its text."
requirements:
  - R1. WHERE the device has a rear camera, each item that needs a photo shall show Take photo above Import photo, and each item that needs the photo of its room shall show Take room photo above Import room photo.
  - R2. WHEN the user taps one of them with the permission, the app shall store the open note and then open the camera for that room or that item.
  - R3. WHEN the user taps it without the permission, the app shall ask Android. IF Android wants a reason first, THEN the page shall show the reason of R4 once, and the next tap shall ask.
  - R4. IF the user refuses, THEN the page shall say with the focus that the camera permission is off, shall offer Open settings, and shall keep the import. Only a tap shall ask again.
  - R5. WHEN the user comes back from the settings, the message shall stay only while the permission is off.
  - R6. The camera shall store each photo through CameraPhotos off the main thread, because the save can wait for a whole import.
  - R7. The answers of a save shall be those of T2-CAP2-SVC-PHOTO-ANSWER: a recorded photo is added, and each other one keeps its problem and Try again.
  - R8. The preview shall show the part of the scene that the stored photo holds, no less and no more.
  - R9. WHEN the camera closes, the capture page shall show the draft that core gives, at the room and the item that the user left. A button that is gone gives its focus to the name of the item, as after an import.
  - R10. The camera shall show no page title and no navigation bar.
forbid:
  - A change to a frozen path, a manifest or context/DESIGN.md, or a new dependency
  - A permission question that no tap started
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK inside a worktree
non_goals:
  - "The permission CAMERA in the release manifest: T2-CAP2-APP-CAMERA-PERMISSION. Until then a release shows the refusal of R4, and the import works"
  - "A type of its own for ended memory: proposals #937 and #939"
acceptance:
  - "A1 [R3][R4] CapturePhotoTest - the first tap asks Android, a tap after a refusal shows the reason, a tap with the reason on the page asks, and a tap with the permission opens the camera (dod)."
  - "A2 [R7] PhotoAnswerTest passes unchanged. AppHost gives the camera page CameraPhotos.problem and no other save (dod, and reviewer-verified against the diff)."
  - "A3 [R8] Part 9 of the flow compares the preview with the stored file, as section Preview and photo says, with exit 0 (Attempt evidence)."
  - "A4 [R1][R2][R4][R6][R9][R10] Attempt evidence holds the section Device check of this card: exit 0 and every row Met (reviewer-verified against the diff)."
  - "A5 [R1][R2][R3][R5][R6][R10] The button shows only with FEATURE_CAMERA, and OpenCamera is a step, so it waits for the note. The result of the settings reads the permission again. Only a tap asks Android. The save runs on Dispatchers.IO (reviewer-verified against the diff)."
  - "A6 The other tests of the inspection and navigation packages pass. This card changes no answer of the import (dod)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and a cameraTap that gives ASK."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*" :app:assembleDebug
dod_exit: 0
dod_assert: CapturePhotoTest and PhotoAnswerTest pass. The other tests of both packages pass, and the debug app is built.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail CapturePhotoTest - a tap with the permission asks; a refusal asks without the reason; the reason comes again and again
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-CAMERA-TAKE

## Deliverable
A user can take each photo that an inspection needs with the camera (issue #706).

## Design notes
- The route is `CAMERA_CAPTURE` with the inspection, the room and the item. No stable id of the templates holds a space or a slash.
- `OpenCamera` is a `CaptureStep`, so a typed note is stored first, and `CapturePlace` brings the user back.
- The camera stays open after a photo, and the words of R4 come from `context/DESIGN.md`.
- After the end of the process the stored photos stay, and the capture page opens at the kept place.
- T2-CAP2-SVC-PHOTO-ANSWER says what the user sees for an error before and after the record.

## Device check
1. Run part 3 and then part 9 of the flow with the debug APK of the `dod_command`, as section Device check of T2-CAP2-UI-PHOTO-ADD describes. This proves a debug build only: its manifest alone has `CAMERA`.
2. The database row is one of the camera, for the room, with the time of the shutter. The stored file is upright: look at it.
3. Record the serial, the API level, the APK sha256, each row, the exit code, and `camera.png` and `stored.jpg`.

The meta-layer changes are the skill and the flow, so the lane runs selftest gates 1 and 7 (`CLAUDE.md`).

## Preview and photo
Part 9 takes the preview before and after the photo and looks up four strips of it, one at each edge, in the stored file.
- **Limit.** A strip fits with a correlation of 0.8 or more. Its best place is within 1 percent of the same edge. 3 to 10 percent further in it fits worse by 0.05 or more.
- **Controls.** In each run a photo with 5 percent less and one with 5 percent more must fail, at each side.
- **The scene.** The back camera of the emulator is `virtualscene`, a room with fixed objects that sways by less than 1 percent. IF the two previews differ or an edge has no mark, THEN the flow stops with `no result`, and the lane runs parts 3 and 9 again.
- The lane may correct a step, a wait, or where the emulator looks, and no limit, no strip and no control.

## Order
- After T2-CAP2-UI-CAMERA-FIT. T5-BACKUP-PAGE changes other lines of `AppHost.kt` and `AppNavigation.kt`. The two merge in either order, but not at the same time.

## Size estimate
A prototype changes 81 lines: `CaptureScreen.kt` 27, `CapturePhoto.kt` 5, `AppHost.kt` 10, `AppNavigation.kt` 2, `CapturePhotoTest.kt` 5, the flow 27, the skill 5.
Drafter, without Gradle: the tests pass, and the RED stub and each mutant fail one. The check of part 9 ran on four pictures of `virtualscene`: 6 right pairs pass, and 19 others stop.
The limit is 120 lines by `git diff --numstat`, without the card file.
IF a repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the tests of both packages pass, and the debug app is built.
