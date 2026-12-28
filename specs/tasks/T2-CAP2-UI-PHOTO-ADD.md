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
The RED commit is `59c8c2004`. The code, the flow and the skill are in `0db07af32`. `be1aef0c7` corrects one wait of part 6. The later commits change only this card file.
The size is 106 changed lines by `git diff --numstat`, the card file not counted: `CaptureScreen.kt` 39, `CapturePhotoTest.kt` 27, `CapturePhoto.kt` 14, `ui-verify-main-screen.ps1` 13, `SKILL.md` 8, `AppHost.kt` 5.

`CapturePhotoTest` has one test: `a photo is stored for its room or its item, and each other end of the import has its own problem`.

| Item | Proof | Result |
|---|---|---|
| A1 | `CapturePhotoTest` | passed |
| A2 | Device check, part 6 below | exit 0, every row Met |
| A3 | Device check, part 6 below: the row `given-up` comes after Back in the picker, and the row `item-photo` after the end of the process | exit 0, every row Met |
| A4 | Device check, parts 1 to 5 below | exit 0 each, every row Met |
| A5 | The merged manifest of `59c8c2004`, which changes no manifest against the base, and the one of the candidate are the same file, with the same 8 permissions | same |
| A6 | The RED run below | exit 1 |

GREEN: the `dod_command` on `0db07af32`, 2026-12-28T21:47Z: exit 0, 74 tests, 0 failures.
Selftest gates 1 and 7 on `89ee16fda`: `[SELFTEST-ONLY-PASS] gates=1,7`. `scripts/ui-verify-main-screen-checks.ps1` on `be1aef0c7`: `[UI-FLOW-CHECKS-PASS] 7 cases`.
A cancelled save is no failed photo: the `try` of `problem` holds only blocking calls, and `withContext` in `AppHost.kt` throws the cancellation outside of it (by reading).

### RED (A6)
The `dod_command` ran on `59c8c2004`, ended 2026-12-28T20:10Z: exit 1, 74 tests, 1 failure. That commit holds the new test and a problem function that always gives NOT_STORED. `CapturePhotoTest` failed on its first assertion: `java.lang.AssertionError: expected [[null, null]] but found [[NOT_STORED, NOT_STORED]]`.

### Mutants and guard sweep (R4)
Copies of `CapturePhoto.kt` and its test in one Gradle run on `0db07af32`. The unchanged copy passes, and `CapturePhotoTest` fails for each mutant.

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
1. The message of a failed photo took the focus again after each stored note. A trial typed `abc` into the note of the same item while the message waited. The focus went back to the message, and only `ab` was stored. The message now takes the focus once for each failure, and again after the answer to a failed save (`isNews`). The same steps with the candidate APK (`trial-4`): `abc` was stored, and the message did not take the focus. After `Try again`, after a tap on `Next room` and after Back in the picker the message had the focus.
2. The flow chose a photo by its position. The picture that the driver takes for each row is in the photo library too and comes first, so the second import took another photo and core stored it. The flow now gives its two photos dates in January 2030 and finds each one by its date. It also waits until a photo stands at the same place in two dumps, because a first message of the picker (`Choose Google Photos account`) moved the photos once.

The four unknown points of the card, from `trial-2`:

| Point | Seen |
|---|---|
| The description of a photo | `Photo taken on Jan 1, 2030, 1:00:00 AM`, in en-US |
| A first message | `Choose Google Photos account`, in one opening of the picker. It needs no answer |
| The scan of the media store | `scan_volume` returns at once, and the picker shows the photos with their new dates |
| The end of the process under the picker | After Home and `am kill` the process is gone and the picker stays in the task. Its answer reached the new process |

### Device check (A2, A3, A4)
Serial `emulator-5580`, headless, API 35, locale en-US. The candidate APK has the sha256 `e6f620bc810422278a7ae379fd6dc1a64c2f943bdc909542682508efea15c40d`, built from the app sources of `0db07af32` just before that commit. The later commits change no file of the APK.
I looked at each picture, and each one shows what its row says. No tap was made by hand.
From part 4 on, the emulator ran from a copy of its data on D: (`ANDROID_AVD_HOME`), because C: had too little space for a start. The copy was made after `part3-3`, with the same sha256 of `userdata-qemu.img.qcow2`. Its new write time shows that the runs used it.

Runs with this APK that failed:
- `trial-3`, exit 1: no status bar was visible before the flow began.
- `part1-1a`, ended by hand: the emulator gave no dump before the flow began.
- `part2-1a`, exit 1, `no text Add property`: the dialog `System UI isn't responding` covered the page before the first tap.
- `part3-2a`, ended by the lane script: the page did not settle within 200 s after the boot.
- `part3-2b`, exit 1, `no text Address`: the dump after the first tap held no text. No property was saved.
- `part4-3` and its four repeats, exit 1, `the emulator exited`: C: had too little space, and none of them booted.
- `part6-4a`, 2026-12-28T22:08:04Z, exit 1, `the app still runs under the picker`: `am kill` came 2 s after Home, and Android did not yet count the app as in the background. The four rows before it were Met. `be1aef0c7` repeats `am kill` until the process has ended, for at most 15 times. The check stays. `part4-4a` and `part5-4a` before it ended with exit 0 and are not counted.
- `part4-5a`, 2026-12-28T22:15:10Z, exit 1, `the page does not show Continue inspection`: the list still showed after the tap on Open property, a step from before this card. `part3-5a` before it ended with exit 0 and is not counted.

The counted runs, all with this APK: `part1-1b`, `part2-2a`, and then `part3-6a`, `part4-6a`, `part5-6a` and `part6-6a` directly after each other. Parts 1 and 2 ran before `be1aef0c7`, which changes a step of part 6 only.

Part 1, `part1-1b`, 2026-12-28T21:03:48Z to 2026-12-28T21:10:23Z, driver exit 0, settle: 1 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `1cc9dde7015dc39fa83f594ed950ee771aee630b1e180c0cbbffbcdec992eaa6` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `b11feba61197b80d19b73cf6764238395bbd554ebe4758bb9662fe17983bc565` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `c08158529d4bacb1872779d481d26962ccf5f195e0938d755fbb0abf956d78dc` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `5149033b7e3f2d9ea61edd365016814a72a7fc8dedf866b2f7000eaf9fe589ff` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `753afd0ec669e298740d2d968ffa5e072ef530c3ca2edef7536352afb468f13b` | Met |
| quality-Medium | above:Photo quality|New photo quality, seen:Medium, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Medium=True, no:Schedule=True, no:Settings=True | quality-Medium.png sha256 `101eb575e45b4a8bb92cd21125c8ecf9845d8083bf9a8b629b96c16d45afbeab` | Met |
| left-Medium | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Medium.png sha256 `65e83444090110a7a02ab9d45d905220d40ace2c8ace9d44f9aded4dfde5986b` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `ec0f99556249cb4ec4017fd7518d719693eee453d4dc9fda0d7635c9a1194918` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `a651307ffd4dfe22fa57f83b205d888fdbc3c09e83301e13e41129d7b90c6601` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `ec0f99556249cb4ec4017fd7518d719693eee453d4dc9fda0d7635c9a1194918` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `e12a4e8a0ce77b9cfa16f87e6ec53d169b9cb2fc9446d9c7b1c7c2d4b80c6c6d` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `0f8df76db9e62cde5999d69e485b85e887583221f2f858576df3eab72c6f254d` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `0f8df76db9e62cde5999d69e485b85e887583221f2f858576df3eab72c6f254d` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `ba03ea93fe839f9802a490ca2e5b1e6fe350271553c9e17d2b249a28712efcc5` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `24fb841f3475ce385fd130bacd743126bf3f50b32ae8e963976a7030f4b3906a` | Met |
| video | finished file that lasts to the step-3 tap (193 s) | 204.9 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `4d981822deda7c835741d004eaf5e21bf3e439436852284e863dff03def2b638` | Met |

Part 2, `part2-2a`, 2026-12-28T21:16:04Z to 2026-12-28T21:24:24Z, driver exit 0, settle: 3 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `cc47ec5eaa0d12dbb81d0759acdf4bd72cbb922c3867a1aeedf2e0c65b4d114a` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `4ddc912dbb9f99c56575c8f0ee31ce5acf9c059ba7d9825de9ade4e61bf30637` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `cb1fd061e6eb9e34e3a5a7d0259929fcdee478dce042d4c698a8c76b29f0cb33` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `e29e4754a72df0f7b462075b7ee01323e5aeb3ff8888072638ab0c4bd92fdaf2` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `a6bc2885e06f37398a10c10bf82375daa12d60c9a0526da46f40a8ac2b51cd53` | Met |
| large | seen:1 Rimu Road 348990865, seen:Cancel, seen:Save property | seen:1 Rimu Road 348990865=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `56a59970eb241d7c8a06c5ea0286716089e7d391f6cf6fc37505d9488fdf984a` | Met |
| saved | once:1 Rimu Road 348990865, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 348990865=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `b134da5a7f4139259971f9f17cb0621dc02d9be9e2ecdc2e74c1a66b3be7b2cc` | Met |
| hub | above:Property|1 Rimu Road 348990865, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 348990865=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `daf7815b4a295c7dd77db30177d285b7703b9386fc0dc0be26425e364e4c4f6d` | Met |
| list | seen:1 Rimu Road 348990865, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 348990865=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `b134da5a7f4139259971f9f17cb0621dc02d9be9e2ecdc2e74c1a66b3be7b2cc` | Met |
| schedule-row | seen:1 Rimu Road 348990865, no:Not available in this version, no:Open property | seen:1 Rimu Road 348990865=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `503f41f8836625d4382d860ec099ffc65436cb53659ebc41ec360aad074d9313` | Met |
| opened | above:Property|1 Rimu Road 348990865, seen:Property, seen:1 Rimu Road 348990865, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 348990865=True, seen:Property=True, seen:1 Rimu Road 348990865=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `032c190718488505147f48815974215d4499151f1df3be8da2c4aef76307ed8a` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `994c1a57e650dbe9d2749d93b6d519cd59963a60d7c02fc2f1041536c2e8d83e` | Met |
| video | finished file that lasts to the returned tap (272 s) | 276.4 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `05436a8d14fcded2cfa0a884792282f0537f0c4db261642e1707f65485442c59` | Met |

Part 3, `part3-6a`, 2026-12-28T22:15:12Z to 2026-12-28T22:22:03Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 348987448, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|December 29, 2026, above:December 29, 2026|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 348987448=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|December 29, 2026=True, above:December 29, 2026|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `0194bb3ed4a3c6ead01a9c73d83bac62ce67269ba9266ab5115c59dfdd09c4e0` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `4c8a99aa9977f680e05ea8e0adc270e2bdeeb2cc32c3f4011a1d9449c2e13e6d` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `9f18f55bb23bea2aed24b74494a6b05f2f1d54d6e5cfed4ca061554baafd078e` | Met |
| draft | above:Property|1 Rimu Road 348987448, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348987448=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `249b52d16cb4041327f2e3281d56fc43200ca492274437feaf72489357132203` | Met |
| list | seen:1 Rimu Road 348987448, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 348987448=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `aa1a5b6758ab1ea72ed28b4f08ccbcac2e483125998662f9cf53d30bca1e03a8` | Met |
| video | finished file that lasts to the list tap (184.8 s) | 321.4 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `6c129767331606af7440c16f2b96c6aa873c870207c517d7c15eb90c73b718d6` | Met |

Part 4, `part4-6a`, 2026-12-28T22:22:04Z to 2026-12-28T22:25:36Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings · 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings · 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `8d9ab8cb32d8e4ae2ddc72e3715db9e0ba7ccb6872eaeff3a99a0ef199cf3085` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `90663a2c5d85f4489ff0e034e9c486340779b58e2e2e0fa08255c68bcb88ee6f` | Met |
| ok | seen:91 ratings · 8 photos missing, seen:Lounge 1/10 | seen:91 ratings · 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `58ea6557ef2992d06f72ad27f01ddd66f4b097b80fa754832961528a0df3da9b` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `ba98901b481b1cdf9eba8a9abe94d2763b499e646e605c3416685fd167271bee` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `58ea6557ef2992d06f72ad27f01ddd66f4b097b80fa754832961528a0df3da9b` | Met |
| fair | seen:91 ratings · 9 photos · 1 note missing, seen:Lounge 0/10, seen:Fair · Photo needed · Note needed, seen:Saved on this device, no:Poor | seen:91 ratings · 9 photos · 1 note missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed · Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `093e47419d4e77e3755b2d8f7e683f66c2be461f2867fbd6418309e787974b56` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `e564799589a83aacda1724fc4881e0c4f43238c07b486f62990eaa9932720bf0` | Met |
| kept | seen:91 ratings · 9 photos missing, seen:Lounge 0/10, seen:Fair · Photo needed, no:Fair · Photo needed · Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings · 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed=True, no:Fair · Photo needed · Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `7c790297013db2a2dd60457940c8305a9c83198a51480a967789d6ae20f20822` | Met |
| left | above:Property|1 Rimu Road 348987448, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348987448=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `fef9cff83399985dcb975829cbc454bfaceb3bb1c97781d7349ef29473d04e1e` | Met |
| video | finished file that lasts to the left tap (121.5 s) | 126.1 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `d484d706b48efdbba6737c1496711f48e47f07767b095eeb066ffd85f24612e8` | Met |

Part 5, `part5-6a`, 2026-12-28T22:25:37Z to 2026-12-28T22:29:27Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `bf9758720df0e7bfd1aaa27dded9eb8d0245e5eb3bf7df344238e56fc5ef95c6` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `15a8b5060547f00f08c13ecebc2858fdabc932a15c5d130656e0e6f48626a952` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `c0773ec54ca4b58f0d972b58c333043161cee5266fbb7d888c580fb19e715703` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair · , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair · =True, seen:Note=True | place.png sha256 `58f4d0dad15a53bbb772623f01d8ce9bc4c26676d1e264be80f4e0a584ae83de` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair · , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair · =True, seen:Note=True | restored.png sha256 `d3d83abfccb57e2e989ff9ada5b0e8be8882d7b67b6ee5db8cc8d3e5366e7f55` | Met |
| end | above:Property|1 Rimu Road 348987448, seen:Continue inspection | above:Property|1 Rimu Road 348987448=True, seen:Continue inspection=True | end.png sha256 `0220d24d9baa9a59f1b26bd9e37a2eec78ac9f49360aed6ea05673a06e2bd0d7` | Met |
| video | finished file that lasts to the end tap (137.5 s) | 146.4 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `829907d224140fdec62197701065e6552456a7ee08568a7d9c5a77d80a104655` | Met |

Part 6, `part6-6a`, 2026-12-28T22:29:28Z to 2026-12-28T22:33:45Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| needed | seen:90 ratings · 10 photos · 1 note missing, seen:Import photo | seen:90 ratings · 10 photos · 1 note missing=True, seen:Import photo=True | needed.png sha256 `f7bf662cd3767337e77afc7350b82e5dfc8231f8b36bba2fd16af808d4308391` | Met |
| room-photo | no:Import room photo, no:Couldn, seen:Saved on this device | no:Import room photo=True, no:Couldn=True, seen:Saved on this device=True | room-photo.png sha256 `844e1b2ddd4e9cddccd8256c26d20901889ee486b095cbcebe74faa95be16ab1` | Met |
| used | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., seen:Try again | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, seen:Try again=True | used.png sha256 `40def743408673682886aaca7f9218e82ed1d1333cd718dc98b205e293ce73aa` | Met |
| given-up | no:Couldn, seen:Import photo, seen:90 ratings · 9 photos · 1 note missing | no:Couldn=True, seen:Import photo=True, seen:90 ratings · 9 photos · 1 note missing=True | given-up.png sha256 `b0c439a0a121c8593b56a33264653f7f52690ba4bdb09435c4950fb908e28277` | Met |
| item-photo | no:Import photo, no:Couldn, seen:Saved on this device | no:Import photo=True, no:Couldn=True, seen:Saved on this device=True | item-photo.png sha256 `96dbc8d096aac72ab321fb0604d8f26316a3b23e4b842a7b16a1f38968d8ca18` | Met |
| left | above:Property|1 Rimu Road 348987448, seen:Continue inspection | above:Property|1 Rimu Road 348987448=True, seen:Continue inspection=True | left.png sha256 `9b3086dfc1c54ed042b9a7070b9cc33cff9403db684a75b755ce6fabecabe394` | Met |
| video | finished file that lasts to the left tap (157.3 s) | 168.8 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `8c9d707ff90734bb979d10fcd93b674bf56fefa61cef7ddf41d08273bc87fa22` | Met |
