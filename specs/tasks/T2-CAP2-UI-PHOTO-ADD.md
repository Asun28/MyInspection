---
id: T2-CAP2-UI-PHOTO-ADD
title: An item that needs a photo has a button that imports one with the photo picker of Android, for the room or for the item
status: todo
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

## Attempt evidence
The RED commit is `59c8c2004`. The code, the flow and the skill are in `0db07af32`. `be1aef0c7` corrects one wait of part 6. The review found that the name of an item that is scrolled away does not take the focus. `58c0c53c5` and `6e2761b71` add the step of part 6 that shows it, and `3072ec995` is the repair with its sentence in the skill. The later commits change only this card file.
The size is 118 changed lines by `git diff --numstat`, the card file not counted: `CaptureScreen.kt` 50, `CapturePhotoTest.kt` 27, `CapturePhoto.kt` 14, `ui-verify-main-screen.ps1` 14, `SKILL.md` 8, `AppHost.kt` 5.

`CapturePhotoTest` has one test: `a photo is stored for its room or its item, and each other end of the import has its own problem`.

| Item | Proof | Result |
|---|---|---|
| A1 | `CapturePhotoTest` | passed |
| A2 | Device check, part 6 below | exit 0, every row Met |
| A3 | Device check, part 6 below: the row `given-up` comes after Back in the picker, and the row `item-photo` after the end of the process | exit 0, every row Met |
| A4 | Device check, parts 1 to 5 below | exit 0 each, every row Met |
| A5 | The merged manifest of `59c8c2004`, which changes no manifest against the base, and the one of the candidate are the same file, with the same 8 permissions | same |
| A6 | The RED run below | exit 1 |

GREEN: the `dod_command` with `--rerun` on `3072ec995`, 2026-12-28T23:58Z: exit 0, 74 tests, 0 failures.
Selftest gates 1 and 7 on `3072ec995`: `[SELFTEST-ONLY-PASS] gates=1,7`. `scripts/ui-verify-main-screen-checks.ps1` on `6e2761b71`: `[UI-FLOW-CHECKS-PASS] 7 cases`.
A cancelled save is no failed photo: the `try` of `problem` holds only blocking calls, and `withContext` in `AppHost.kt` throws the cancellation outside of it (by reading).

### RED (A6)
The `dod_command` ran on `59c8c2004`, ended 2026-12-28T20:10Z: exit 1, 74 tests, 1 failure. That commit holds the new test and a problem function that always gives NOT_STORED. `CapturePhotoTest` failed on its first assertion: `java.lang.AssertionError: expected [[null, null]] but found [[NOT_STORED, NOT_STORED]]`.

### RED of the repair (R7)
Part 6 on the APK from before the repair (sha256 `e6f620bc810422278a7ae379fd6dc1a64c2f943bdc909542682508efea15c40d`), run directly after parts 3 to 5. After the message of the failed photo, the new step scrolls to the end of the room, and the row `scrolled` shows that the item is off the screen. Then it chooses Go on without this photo.
- `focus-f1`, 2026-12-28T22:45Z, by hand: the item was scrolled away, the message went, the process kept its id, and no name took the focus. The log held `FocusRelatedWarning: FocusRequester is not initialized` and no exception. The driver ended with exit 2, because this run has no rows, and its first script had stopped at a wait.
- `part6-7a`, 2026-12-28T23:13:15Z, exit 0 with the first form of the step (`58c0c53c5`). It scrolled only until the name was gone. The list still held the item just above its edge, so the name took the focus. That step did not show the fault, so `6e2761b71` scrolls to the end of the room.
- `part6-8a`, 2026-12-28T23:31:08Z, exit 1, `the item does not have the focus after the answer`. The row `scrolled` is Met. The row `given-up` is Not Met: the name of the item and Import photo are not on the screen.

The same step passes with the repaired APK: part 6 below. The page now shows the room of the item, scrolls to the item only when it is not on the screen, and then gives its name the focus. It tries this in at most 5 frames. A scroll of the user cancels `scrollToItem`, and so ends the tries (by reading, not shown on the device). An item that the draft no longer has moves nothing (by reading).

### Mutants and guard sweep (R4)
Copies of `CapturePhoto.kt` and its test in one Gradle run on `0db07af32`. Neither file has changed since. The unchanged copy passes, and `CapturePhotoTest` fails for each mutant.

| Item | Mutant |
|---|---|
| A1 | An item photo goes to the room |
| A1 | A photo that is too large reads as not stored |
| A1 | A file that is no photo reads as not stored |
| A1 | No stream reads as not stored |
| A1 | A photo that the room has already counts as stored |
| A1 | A refused photo counts as stored |
| A1 | A closed database counts as stored |
| A1 | A failure of the stream is thrown |

No unit test drives a composable, so the guards of `CaptureScreen.kt` have no mutant. The device check, the trial below and the review cover them.

### Differences from the prototype
A trial by hand on the emulator (`trial-2` with the APK of the prototype) showed two faults.
1. The message of a failed photo took the focus again after each stored note. A trial typed `abc` into the note of the same item while the message waited. The focus went back to the message, and only `ab` was stored. The message now takes the focus once for each failure, and again after the answer to a failed save (`isNews`). The same steps with the APK from before the repair (`trial-4`), whose code for this has not changed: `abc` was stored, and the message did not take the focus. After `Try again`, after a tap on `Next room` and after Back in the picker the message had the focus.
2. The flow chose a photo by its position. The picture that the driver takes for each row is in the photo library too and comes first, so the second import took another photo and core stored it. The flow now gives its two photos dates in January 2030 and finds each one by its date. It also waits until a photo stands at the same place in two dumps, because a first message of the picker (`Choose Google Photos account`) moved the photos once.

The four unknown points of the card, from `trial-2`:

| Point | Seen |
|---|---|
| The description of a photo | `Photo taken on Jan 1, 2030, 1:00:00 AM`, in en-US |
| A first message | `Choose Google Photos account`, in one opening of the picker. It needs no answer |
| The scan of the media store | `scan_volume` returns at once, and the picker shows the photos with their new dates |
| The end of the process under the picker | After Home and `am kill` the process is gone and the picker stays in the task. Its answer reached the new process |

### Device check (A2, A3, A4)
Serial `emulator-5580`, headless, API 35, locale en-US. The candidate APK has the sha256 `1155e747db740e9215f225ebff9ee975dc61f26f00fe6240385d109e4f5a5fa3`, built from the app sources of `3072ec995` just before that commit. The later commits change no file of the APK.
I looked at each picture, and each one shows what its row says. No tap was made by hand in the counted runs.
From `part4-4a` on, the emulator ran from a copy of its data on D: (`ANDROID_AVD_HOME`), because C: had too little space for a start. The copy was made after `part3-3`, with the same sha256 of `userdata-qemu.img.qcow2`. Its new write time shows that the runs used it.

Runs that failed with the APK from before the repair, beside the ones above:
- `trial-3`, exit 1: no status bar was visible before the flow began.
- `part1-1a`, ended by hand: the emulator gave no dump before the flow began.
- `part2-1a`, exit 1, `no text Add property`: the dialog `System UI isn't responding` covered the page before the first tap.
- `part3-2a`, ended by the lane script: the page did not settle within 200 s after the boot.
- `part3-2b`, exit 1, `no text Address`: the dump after the first tap held no text. No property was saved.
- `part4-3` and its four repeats, exit 1, `the emulator exited`: C: had too little space, and none of them booted.
- `part6-4a`, 2026-12-28T22:08:04Z, exit 1, `the app still runs under the picker`: `am kill` came 2 s after Home, and Android did not yet count the app as in the background. The four rows before it were Met. `be1aef0c7` repeats `am kill` until the process has ended, for at most 15 times. The check stays. `part4-4a` and `part5-4a` before it ended with exit 0 and are not counted.
- `part4-5a`, 2026-12-28T22:15:10Z, exit 1, `the page does not show Continue inspection`: the list still showed after the tap on Open property, a step from before this card. `part3-5a` before it ended with exit 0 and is not counted.

The counted runs, all with the repaired APK, and none of its runs failed: `part3-9a`, `part4-9a`, `part5-9a` and `part6-9a` directly after each other, and then `part1-9a` and `part2-9a`.

Part 1, `part1-9a`, 2026-12-28T23:49:39Z to 2026-12-28T23:53:17Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `f9cc87d92b706ed9a3924491f3db03e956f9912290f9fbeb6c7ce471945f5391` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `681b42f97741de1015ec62c709f53ae7a5d5e666eed92336c60093be5dfe543a` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `5ea7eb5fc42d29780ca6670f2e3a261c48679df8f457d646f32ee27069cbb5db` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `bf829d93f4e2d459243543fcbcba218c41f3e38330b773c89c950463b2d1a864` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `5ea7eb5fc42d29780ca6670f2e3a261c48679df8f457d646f32ee27069cbb5db` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `a05c416527b1928f73df2af4dd670632b8aaf3916be81dea191c13bae21f4cbf` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `6a233b9c088f8414af18f215f6d49e0d77dec6ae8d305012a3793a8b1b1ff5a2` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `8c2de1cbd8116c8ffdb5000d5bf14053ac2960992370b75d04f31b44656056ab` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `ef475963de25394700c68be4ba8f3c3d08a014990cb584aa1101b407d72e43ea` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `8c2de1cbd8116c8ffdb5000d5bf14053ac2960992370b75d04f31b44656056ab` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `8c2de1cbd8116c8ffdb5000d5bf14053ac2960992370b75d04f31b44656056ab` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `cb0d03bf5250d2abfac7e71affbe5f391e91e63120afb64c8417a15d1fdce8b5` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `68d1a83d6d97b3860ba4ce65e5e4b76a8ae5c6fa8eb857f1e34cd3a1713641b1` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `d2b384d7042afa6b360e12a47bd6d96c29c4da9cf3d0a242cf530bad7cc859a8` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `59b9117467e6a1c110285b1ca502679b341a36c748f0f833ddd4a808318c60ac` | Met |
| video | finished file that lasts to the step-3 tap (133.3 s) | 142.2 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `107b721667fa615da183147969687b08bb3b759f461b9ef53f0db1f1370c9099` | Met |

Part 2, `part2-9a`, 2026-12-28T23:53:18Z to 2026-12-28T23:57:31Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `8403e2f916096b7d2258371bf8d79f1eff83f962142bed8301e0d6372de91122` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `da635c22b625d0669a2035ad6c575a649fd7a973809268ec14cf97058b0427ba` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `292e6f0f91d5396ffe483b03c7a8f11628210c4f6ceb30fa24d95bcf1aeb7e43` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `4d5b6f1c0e13913681c4700875d46da9cf4ca0ab3f6a439cb066dd48d57e0ee4` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `35f016e5db1cfca14639654ea1b82cd0494fb0a834ac844d6029abb5455171c2` | Met |
| large | seen:1 Rimu Road 348981578, seen:Cancel, seen:Save property | seen:1 Rimu Road 348981578=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `0496dfb5f4b272f7a9f14f44ca40869aa18c4bf39a4fe1b5fbbabe03ac3c4490` | Met |
| saved | once:1 Rimu Road 348981578, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 348981578=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `5d8e3b945275d07f4e2951c48badf58f0b432deb0849012c1a9152c3b234376b` | Met |
| hub | above:Property|1 Rimu Road 348981578, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 348981578=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `7b9113a22a7270a0008e2145ce8d3e64d20aaac98a8cbc8d844fb19ebcc501d4` | Met |
| list | seen:1 Rimu Road 348981578, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 348981578=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `3e581b72b218937ef42ed5271a726a51a42386f4758b6f6e05cd67a91d5e6889` | Met |
| schedule-row | seen:1 Rimu Road 348981578, no:Not available in this version, no:Open property | seen:1 Rimu Road 348981578=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `6f4255a5a561f549d38a9387385cf341f3ca37b8fd8d82c99c7f9bc7c9a7b005` | Met |
| opened | above:Property|1 Rimu Road 348981578, seen:Property, seen:1 Rimu Road 348981578, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 348981578=True, seen:Property=True, seen:1 Rimu Road 348981578=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `7b9113a22a7270a0008e2145ce8d3e64d20aaac98a8cbc8d844fb19ebcc501d4` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `c298c1b7154696ce8892840cb4a64ad2253f79880dcc8efcaab4f3f27ce0a31c` | Met |
| video | finished file that lasts to the returned tap (175 s) | 179.3 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `724c4aab9d98878fa0cfdeaa67f724dd693f908ce8167d0b43d31575441fdf9c` | Met |

Part 3, `part3-9a`, 2026-12-28T23:31:25Z to 2026-12-28T23:37:50Z, driver exit 0, settle: 1 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 348982857, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 29, 2026, above:December 29, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 348982857=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 29, 2026=True, above:December 29, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `8c9695eee7a6a95605337db65c8916e096a631621345d0670d05826953ec6f3f` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `e88f0daccecdc8f9d038883c326407c82108afd3bfe467f485a76703dfdb11e4` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `c2c5523a5b4ed719cd9a5391a2899073f800faf9d39e12477d82f9e70cd0d6da` | Met |
| draft | above:Property|1 Rimu Road 348982857, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348982857=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `7facc65af15abd128e2d1a1913464a8c5a3a93792cdc9f2259d5cc6b9d7f7dd3` | Met |
| list | seen:1 Rimu Road 348982857, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 348982857=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `cacf01ede88c55ec460e4bbdd1c553e4d66b2db346ddaed5a95132894004a294` | Met |
| video | finished file that lasts to the list tap (200.1 s) | 277.3 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `79a6738f8b31baba5ec14cbb0f3c70dcb115c7b0083d9d69168c6a90f1882f9e` | Met |

Part 4, `part4-9a`, 2026-12-28T23:37:50Z to 2026-12-28T23:41:14Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings · 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings · 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `9e8449d1ede0a264f900e15d5890ca78f56fe83eca2f42301a757584c7eee3ac` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `83c4e20876f90fcb9e89f2f0786b2a560d5066f19226c390823392e34afda3dc` | Met |
| ok | seen:91 ratings · 8 photos missing, seen:Lounge 1/10 | seen:91 ratings · 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `e8b525f3c00099f93ade375e41d6a1bafe7327f8e082ec6c1030097f380f463a` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `25c9020106ea38372ccb03fd380d463e1e3a5904d4665be1de282b89a1eb5a6c` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `f5ce7fb73d933c501e85dac95fbd40cfb19fa53709b300c21da8194e9d02a4de` | Met |
| fair | seen:91 ratings · 9 photos · 1 note missing, seen:Lounge 0/10, seen:Fair · Photo needed · Note needed, seen:Saved on this device, no:Poor | seen:91 ratings · 9 photos · 1 note missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed · Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `76a4a0839cf4c02b6573445e1e09ae5aa878e19799a916009e4c724a4c023dbc` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `c2f1f9de48f57fc6afbd0c7293ad72a508c90fa718d2591073b1bfbfd0c1e862` | Met |
| kept | seen:91 ratings · 9 photos missing, seen:Lounge 0/10, seen:Fair · Photo needed, no:Fair · Photo needed · Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings · 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed=True, no:Fair · Photo needed · Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `fb5bbe9b1b04de8690415ae483cf93eb08040c627f8100a60eb6bc0f91d13913` | Met |
| left | above:Property|1 Rimu Road 348982857, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348982857=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `5ade9953067a5ac6fee98b54a3f69d24bb94021eafe47cd46f1c1a7baf3a4bb8` | Met |
| video | finished file that lasts to the left tap (124.9 s) | 129.2 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `89b717c3e741881c2d14e86587c65a3bd21ff8b545a7f43b656bda23550722b0` | Met |

Part 5, `part5-9a`, 2026-12-28T23:41:14Z to 2026-12-28T23:44:50Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `5f5dde9680330ab2a061b6fa5e3bd9bf75611d4b0f4ca12264ad39ca82878b08` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `f3736d2bca8e335d9809d5706de09289d1548ae44353446e65395572eb27723c` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `4e1248cf571fd0850aef1a3e07aedf8746c54035ef253a458753d96c01f0aa7c` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair · , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair · =True, seen:Note=True | place.png sha256 `e8c86f0d65cbb3e6ac26552c1d6e681db410fa7472b9fd663f9f181e4d593f24` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair · , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair · =True, seen:Note=True | restored.png sha256 `e8c86f0d65cbb3e6ac26552c1d6e681db410fa7472b9fd663f9f181e4d593f24` | Met |
| end | above:Property|1 Rimu Road 348982857, seen:Continue inspection | above:Property|1 Rimu Road 348982857=True, seen:Continue inspection=True | end.png sha256 `36182312cdcfa4e3e30cd4f22abe5cb847ad98ec8fc0146b0f113f45911c1c8b` | Met |
| video | finished file that lasts to the end tap (133.2 s) | 142 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `9686d054b49e1375641827735e6d142f65368943842b73fe4d56ddf1de871ec2` | Met |

Part 6, `part6-9a`, 2026-12-28T23:44:50Z to 2026-12-28T23:49:38Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| needed | seen:90 ratings · 10 photos · 1 note missing, seen:Import photo | seen:90 ratings · 10 photos · 1 note missing=True, seen:Import photo=True | needed.png sha256 `332bdb9b7a1f0b1d8a9672174bff714688096ac411e788aaf60c0e4264db5019` | Met |
| room-photo | no:Import room photo, no:Couldn, seen:Saved on this device | no:Import room photo=True, no:Couldn=True, seen:Saved on this device=True | room-photo.png sha256 `b84db9801b77a9a3aad9e3fc56291b174b377002505319c27173a967a9c03e5f` | Met |
| used | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., seen:Try again | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, seen:Try again=True | used.png sha256 `ce5db7616b9a0c40e0a9a61e704bd61ebdfd2323b5c444197d7cf6c3fb3e8e47` | Met |
| scrolled | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., no:Doors & door furniture condition, seen:Overall kitchen & dining photo record | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, no:Doors & door furniture condition=True, seen:Overall kitchen & dining photo record=True | scrolled.png sha256 `25cc7e6bbd1c2bf52006e551b686faafc8d4d4f18994647262c1e33e6a7970e5` | Met |
| given-up | no:Couldn, seen:Doors & door furniture condition, seen:Import photo, seen:90 ratings · 9 photos · 1 note missing | no:Couldn=True, seen:Doors & door furniture condition=True, seen:Import photo=True, seen:90 ratings · 9 photos · 1 note missing=True | given-up.png sha256 `f65fc3df3e55b1a6723fc1cc8ceb48dfeda4ac2bf71afe345bac67f2c15283b7` | Met |
| item-photo | no:Import photo, no:Couldn, seen:Saved on this device | no:Import photo=True, no:Couldn=True, seen:Saved on this device=True | item-photo.png sha256 `7f86f5aa8a5bd29af3fb5c866fdbdfcc705d2f3653507b9255df62c90961c11b` | Met |
| left | above:Property|1 Rimu Road 348982857, seen:Continue inspection | above:Property|1 Rimu Road 348982857=True, seen:Continue inspection=True | left.png sha256 `bea56102cf67972423a826f10a58499ea9d5d872491adc31e769fadbe6edf73b` | Met |
| video | finished file that lasts to the left tap (187.5 s) | 196.1 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `cb9da03e5442ef8c266be006b4cdad52f41eae2dcbd3dc92fbecdf85f33bc10a` | Met |
