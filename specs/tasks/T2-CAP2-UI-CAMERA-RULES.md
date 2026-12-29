---
id: T2-CAP2-UI-CAMERA-RULES
title: CameraPage takes and stores one photo at a time, keeps a photo that core did not take, and lets Close wait for the save
status: merged
depends_on: [T2-CAP2-UI-PHOTO-SAVE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CameraPage.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CameraPageTest.kt
  - specs/tasks/T2-CAP2-UI-CAMERA-RULES.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'CameraPage' 60cf71687 -- android (2026-12-29): no match. The card adds two files and changes no caller."
requirements:
  - R1. WHEN the user taps the shutter, the page shall take one photo with the time of that tap and give it to the store without another question.
  - R2. While a capture or a save runs, while a failed photo waits, and after the page has closed, a tap on the shutter shall do nothing.
  - R3. IF core does not take a photo, THEN the page shall keep the photo and the problem, and a second try shall give the same photo to the store without a new capture.
  - R4. IF the camera gives no photo, or no answer within 10 seconds, THEN the page shall store nothing, shall say so in its state, and shall take the next tap.
  - R5. WHEN the user closes the page during a capture or a save, the page shall wait for the result. A stored photo shall then close the page.
  - R6. IF that capture, save or second try fails, THEN the page shall stay open, and only a new Close shall leave it.
  - R7. WHEN the user closes the page and no capture and no save runs, the page shall close at once, also with a failed photo.
forbid:
  - A change to a frozen path or to context/DESIGN.md, or a new dependency
  - A type of Android, of CameraX or of the media package in CameraPage.kt
  - An activity, a view or a camera in the state of the page
non_goals:
  - "The preview, the shutter, the words and the route: T2-CAP2-UI-CAMERA-SCREEN and T2-CAP2-UI-CAMERA-TAKE. Until then nothing makes a CameraPage"
  - "The last photo with Retake: T2-CAP2-UI-CAMERA-RETAKE"
  - "A photo that survives the end of the process: context/DESIGN.md restores confirmed evidence only"
  - "The position in a photo run: a card of step 2"
acceptance:
  - "A1 [R1][R2] CameraPageTest - the capture gets the time of its own tap. A second tap during the capture and one during the save take no photo and store none. After the answer of core the page reads as added until the next tap, and the next tap takes a second photo (dod)."
  - "A2 [R2][R3] CameraPageTest - after a failed save the page holds the photo and its problem, and a tap takes no photo. A second try gives the same photo to the store once, also after two taps on it, and a second failure shows its own problem. After a success a try does nothing (dod)."
  - "A3 [R4] CameraPageTest - a camera without a photo and one without an answer in time store nothing and read as missed. A photo that comes after the limit is not stored. A save that takes longer than the limit still counts (dod)."
  - "A4 [R2][R5][R6][R7] CameraPageTest - Close during a capture waits for the capture and its save and then closes, and a tap after it takes no photo. A missed photo, a failed save and a failed second try each keep the page open and end that Close. A new Close leaves a failed photo (dod)."
  - "A5 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test, the state of the page and a take that does nothing. The four tests fail on their assertions."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*"
dod_exit: 0
dod_assert: CameraPageTest passes - one tap stores one photo, a failed photo waits for a second try, a camera without an answer holds nothing, and Close waits for the save. The other tests of the package pass unchanged.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - a tap during a capture takes a photo (A1); a tap with a failed photo (A2); a tap after the close (A4); another time than the one of the tap (A1); a second try beside a try (A2); a second try that does nothing (A2); a failed photo is lost (A2); a failure reads as added (A2); added stays during the next photo (A1); missed stays (A3); no limit (A3); a missed photo is silent (A3); Close during a save leaves at once (A4); Close during a save is lost (A4); a failure closes (A4); an old Close ends the next photo (A4); each stored photo closes (A1)
doc_sync: None after merge.
---

# T2-CAP2-UI-CAMERA-RULES

## Deliverable
The rules of the camera page for one room or one item, without a screen (issue #706, screen fixes 3 and 4).
New: `CameraPage.kt` and `CameraPageTest`.

## Why
`context/DESIGN.md`, "Photos and camera": the shutter starts one single save, there is no review step, a failed save keeps the photo and offers `Try again`, and an exit during a save waits for its result.
These rules need no camera, so a JVM test can hold them.

## Design notes
- `retain` keeps the page over a rotation, as it keeps `CapturePage`. So a photo that is on its way to core is stored once, and a failed photo stays.
- `take` gets the capture from the activity that shows the page now. The page keeps none, so an old activity is not held.
- A rotation during a capture unbinds the camera. CameraX then ends the capture with an error, and the page reads as missed. Nothing was stored, and the user taps again.
- The limit of 10 seconds is for a camera that another app takes during a capture. Without it, Close would wait for ever.
- A failed photo stays as `P`, which is a JPEG in memory with the time of its shutter (`TakenPhoto`). The report prints that time also after a late second try.
- `context/DESIGN.md` lets a failed status save hold the camera open, and says so for no photo. So Close with a failed photo leaves and gives the photo up. The item still reads that it needs a photo, and nothing is stored.
- The end of the process loses a photo without a record. That is the contract: a restart restores confirmed evidence only.

## Device check
None in this card, because no page uses it. T2-CAP2-UI-CAMERA-TAKE runs the rules on the emulator.

## Order
- It runs beside T2-CAP2-SVC-CAMERA-PHOTO and beside each other card, because it only adds files.
- T2-CAP2-UI-CAMERA-SCREEN follows and is the first user.

## Size estimate
A prototype changes 100 lines: `CameraPage.kt` 51, `CameraPageTest.kt` 49.
Checked by the drafter, 2026-12-29, with TestNG and without Gradle: the four tests pass, they fail on the stub of the RED, and each mutant of the hygiene line fails the test that it names.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and the named tests of `:app` pass.
