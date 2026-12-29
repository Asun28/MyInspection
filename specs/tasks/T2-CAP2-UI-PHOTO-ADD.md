---
id: T2-CAP2-UI-PHOTO-ADD
title: An item that needs a photo has a button that imports one with the photo picker of Android, for the room or for the item
status: merged
depends_on: [T2-CAP2-SVC-PHOTO-IMPORT, T2-CAP2-UI-PHOTO-SAVE, T2-CAP2-UI-RESUME-PLACE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CapturePhoto.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CaptureScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/navigation/AppHost.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/inspection/CapturePhotoTest.kt
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T2-CAP2-UI-PHOTO-ADD.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'CaptureScreen(\\|PhotoRuntimeStorage.from(\\|PickVisualMedia' on eac29685a with the prototypes of the waiting cards (2026-12-28), android/app/src/main: CaptureScreen has one caller, AppHost.kt. PhotoRuntimeStorage.from has callers in AppComposition.kt, ReportImportCommits.kt and PhotoOrphanCleanupWorker.kt, and none on a page. Nothing uses the photo picker."
requirements:
  - R1. While core reports a missing room photo or a missing item photo for an item, its card shall show Import room photo or Import photo.
  - R2. WHEN the user chooses the button, the page shall open the photo picker of Android for one image, and shall ask for no permission.
  - R3. WHEN the user has chosen an image, the page shall store it as a photo of the room for Import room photo, and of the item for Import photo.
  - R4. WHEN the user leaves the picker without an image, the page shall store no photo, and a failed photo shall stay.
  - R5. IF core does not take the photo, THEN the page shall name the target and the problem, give that message the focus, and offer Try again, Choose another photo and Go on without this photo. While a failed status or note waits for its answer, the page shall show that message and not the one of the photo.
  - R6. WHEN the picker gives an image after Android has ended the process of the app, the new page shall store it for the same target.
  - R7. WHEN the picker gives an image while the rooms are on the screen and no save has failed, or WHEN a failed photo is stored or given up, the name of its item shall take the focus.
forbid:
  - A new permission, a manifest change, a new dependency, or a change to a frozen path or to context/DESIGN.md
  - A photo, its address or a file path in a log or in a text of the page
  - A path or a file type in CaptureScreen.kt
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The camera, Take room photo and the sheet that offers Camera and Import (the camera cards). Take room photo of context/DESIGN.md names the camera"
  - "The photo itself on the page, a second photo of an item and an optional photo (the photo tile card)"
  - "The privacy choice Contains tenant belongings: each imported photo is stored without it (the privacy card)"
  - "The permission to read an address again after the end of the process: a failed photo ends with the page"
acceptance:
  - "A1 [R3][R5] CapturePhotoTest - a chosen photo goes to the import with its room, and an item photo with the stable id of its item. A stored photo gives no problem. A photo that is too large, one that cannot be read, one that the room has already, a refusal, a closed database, no stream and a failure each give their own problem (dod)."
  - "A2 [R1][R2][R3][R5][R7] Attempt evidence holds part 6 of section Device check on the candidate APK, run directly after part 5 with the same APK: exit 0, every row Met. The picker opens with no question of Android. The flow imports a room photo and gets the message for the same photo on an item. The message, and after the answer the name of the item, has the focus. The rows of the database are the counts of the page, and no copy of an original is left (reviewer-verified against the diff)."
  - "A3 [R4][R6] The same run leaves the picker with Back while a failed photo waits, and the message stays. It then ends the process of the app under the open picker, chooses a photo, and the new page stores it for the item (reviewer-verified against the diff)."
  - "A4 Attempt evidence holds the parts 1 to 5 of section Device check: exit 0, every row Met (reviewer-verified against the diff)."
  - "A5 [R2] The merged manifest of the candidate has the same permissions as the one of its base (reviewer-verified against the diff)."
  - "A6 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and a problem function that always gives NOT_STORED. The test fails on its first assertion."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.inspection.*" --tests "nz.myinspection.app.navigation.*" --tests "nz.myinspection.app.platform.StoragePlacesTest"
dod_exit: 0
dod_assert: CapturePhotoTest passes - each end of an import is stored evidence or one named problem, for the room and for an item. The other tests of the inspection and navigation packages and StoragePlacesTest pass unchanged. The DoD drives no composable; A2 to A4 cover that.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - an item photo goes to the room (A1); a photo that is too large reads as not stored (A1); a file that is no photo reads as not stored (A1); a photo that the room has already counts as stored (A1); a refused photo counts as stored (A1); a failure of the stream is thrown (A1)
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card, after confirming that the skill still describes the merged code.
---

# T2-CAP2-UI-PHOTO-ADD

## Deliverable
The first control that adds a photo to an inspection (issue #706, screen fix 3).
New: `CapturePhotoTest`. Changed: `CaptureScreen.kt`, `CapturePhoto.kt`, `AppHost.kt`, part 6 of the flow and the skill.

## Why
No page can add a photo. Finalize needs a room photo for each room with a panorama item, and each room of the present template has one. So nobody can finish an inspection.
With this card each kind of gap that core reports has a control on the page: the status, the note and now the photo.

## Design notes
- The import comes before the camera. The picker of Android needs no permission and no preview, and `context/DESIGN.md` keeps Import as the path beside the camera. A user can take a photo with the camera app and import it.
- `PickVisualMedia` opens the document picker of Android where the photo picker is missing.
- The label says Import, because `Take room photo` of the design names the camera.
- One item that needs both kinds does not exist: an item with the room photo rule has no item photo.
- The picker takes the window. The open note is stored then (T2-CAP2-UI-NOTE), and the photo waits for that save (T2-CAP2-UI-PHOTO-SAVE).
- `photoOf` is saved, so an answer after the end of the process still has its target. It stays after the answer, because Choose another photo opens the picker for the same target, and because a room photo does not name the item that takes the focus.
- The picker covers the app, so the user cannot leave the page while it is open. A page that is gone gets no answer, because its launcher is gone.
- The page opens the address in the same process that got it, so it needs no lasting permission for the address.
- A photo that comes back while a note save fails is stored all the same (T2-CAP2-UI-PHOTO-SAVE). The user answers the note first. The message of a failed photo then comes and takes the focus.
- After Back in the picker the button that opened it still has the focus. In a new process the kept place decides the focus (T2-CAP2-UI-RESUME-PLACE).
- `requestFocus` for a name that is scrolled away does nothing in the Compose version of the app. So the page first shows the room of that item and scrolls to the item, and then gives its name the focus (R7). Corrected on 2026-12-28: this note named the loss of the focus as accepted, and R7 has no such exception.
- `AppHost` makes the import from the context, as it makes the other stores. `remember` is enough, because the lock of `PhotoImport` holds for the process.
- Try again is offered for each problem. For a photo that the room has already it gives the same message again.

## Device check
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:assembleDebug`.
3. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory outside every worktree> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .MainActivity -Ready 'Properties' -Flow scripts\ui-verify-main-screen.ps1`. This is part 1.
4. Run the same command, one after the other, with `-Ready 'Add property'`, `'Open property'`, `'Draft inspection'`, `'Draft'` and `'Draft ins'`, each with a new output directory. These are parts 2 to 6.
5. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and the exit code. Look at each picture.

The meta-layer changes of this card are the skill and the flow script only. So the exemption in `CLAUDE.md` applies: the lane runs selftest gates 1 and 7 and not the full selftest.
The drafter ran no emulator, so part 6 is untested. First check the description `Photo taken` of a photo in the picker, a first message of the picker, the scan of the media store, and the end of the process under the picker. The lane may correct a step or a wait of a flow. It does not drop a row or weaken a check.
The counts of parts 4 to 6 are exact. So each further run of part 6 needs new runs of parts 3, 4 and 5 just before it.

## Order
- T2-CAP2-SVC-PHOTO-IMPORT, T2-CAP2-UI-PHOTO-SAVE and T2-CAP2-UI-RESUME-PLACE merge before.
- This card changes the flow and the skill, so it runs beside no other card that changes one of them.
- The Review cards of issue #771 follow. T2-CAP2-UI-GAP-JUMP can come before or after them, because each gap now has its control.
- T2-MEDIA-SYMLINK-PROOF: with this card a user stores the first photo file. That card changes no source file. It proves merged checks for a file link inside the private folder of the app, where only the app writes. So it is needed before a release with photos and not for this card.

## Size estimate
A prototype changes 100 lines: `CaptureScreen.kt` 34, `CapturePhoto.kt` 14, `AppHost.kt` 5, `CapturePhotoTest.kt` 27, the flow 12, the skill 8.
Checked by the drafter, 2026-12-28, with TestNG: all sources of `:app` compile, the tests of the capture page, of the navigation and of the import pass, `CapturePhotoTest` fails on the stub of the RED, and each mutant of the hygiene line fails it. The flow script parses. The DoD command also passed with Gradle, on the tree with the prototypes of the four photo cards. Not run: the flow, and each statement about the picker of Android.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.
