---
id: T2-CAP2-UI-CAMERA-TAKE
title: Take photo and Take room photo open the camera from the capture page, and without the permission the import stays the way on
status: todo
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

## Attempt evidence
The RED commit is `fd3b59854`. The app code is in `31eeb020f`. `4cecc19ff` changes only part 9 of the flow and the skill. `86be9a008` adds one scroll to part 4. `e87f25935` and `f7ab3187f` merge master. The other commits change only this card.
The size is 91 changed lines by `git diff --numstat` against master `b4b9820ad`, the card file not counted.
The device rows ran on an APK with the base `c18d013c0`. Master brought only a probe activity of the debug build, its manifest line and one test after that, so the app code of this card is the same.

| Item | Proof | Result |
|---|---|---|
| A1 | `CapturePhotoTest` in the `dod_command` on `f7ab3187f`: exit 0, 86 tests in 11 classes, 0 failed, 0 skipped | pass |
| A2 | `PhotoAnswerTest` is unchanged and passes in the same run. `AppHost.kt` gives `CameraScreen` only `camera.problem`, which is `CameraPhotos.problem` | pass |
| A3 | Part 9 below: each edge of the preview fits the stored file, and each control fails at its side | exit 0 |
| A4 | Part 3 and part 9 below, on the APK of `31eeb020f` | exit 0, every row Met |
| A5 | `CaptureScreen.kt`: the button needs `FEATURE_CAMERA`. `OpenCamera` is a `CaptureStep`. The result of the settings calls `isAllowed`. Only `takePhoto`, which a tap calls, launches the question. `AppHost.kt`: the save runs on `Dispatchers.IO` | pass |
| A6 | The other tests of both packages pass in the same run. No answer of the import changed | pass |
| A7 | The `dod_command` on `fd3b59854`: exit 1, 86 tests, 1 failed, the new test of `CapturePhotoTest` | RED |

Guard sweep of `cameraTap`, one Gradle run each, with a green control. The first three are the field hygiene.

| Changed form | `CapturePhotoTest` |
|---|---|
| A tap with the permission asks | fails |
| A refusal asks without the reason | fails |
| The reason comes again and again | fails |
| The reason comes also when Android wants none | fails |

The guards in the composables have no unit test. The lane rows below show them on the device.

What the lane changed in the prototype:
- The name of the item takes the focus after the camera also when it was scrolled off the screen. The prototype gave the focus to another item then.
- The message takes the focus after each refusal, not only after the first one.
- When the open note cannot be stored, its message takes the focus. The message of the permission can scroll.

What the lane corrected in part 9. No limit, no strip coordinate and no control changed.
- The stored file came back empty: Android gives the process of the app no access to a file that the shell opened on the shared storage. The bytes now go through a pipe.
- `Grey` scaled the part of the screen with the pixels beside it. So the top strip held the white status bar, and it failed at each of 12 places where the camera looked. Every other band of the same pictures fits at a shift of 0. `Grey` now cuts the part out first.
- The virtual camera looked at a television whose picture moves, at the right edge. It now looks 30 degrees further left, without the sway.
- With these corrections, a photo with 2 percent less fails at its side too, at each of the four sides.

Lane rows beside part 9, run `partx-B2a`, same APK, driver exit 0, last line `job: 0 left`, on the draft of a new run of part 3:

| Row | Observed | Result |
|---|---|---|
| item | `Take photo` stands above `Import photo`. No message shows before a tap | Met |
| refused | The message has the focus. The database holds the typed note | Met |
| reason | The import takes the message away. The next tap shows the reason with the focus and asks nothing | Met |
| second refusal | The tap after the reason asks. After that refusal the message has the focus. Android then asks no more, and a tap gives the message the focus | Met |
| settings | Back without the permission the message stays. Back with it the message is gone | Met |
| name off the screen | At 200 percent text the name was off the screen at the tap. The database holds one more photo, `CAMERA LNG-WALL-01`. After Close the name has the focus, and the button is gone | Met |

Part 4 needed one scroll. The item is taller with the second button, so the open keyboard had moved its name off the screen, and the page kept that place as it should. The row `kept` looks for the text below the name.

Runs that did not end with exit 0:

| Run | Why | After it |
|---|---|---|
| `part9-A3a` | The stored file was empty | `4cecc19ff` |
| `part4-C4a` | The row `kept` was Not Met: the text below the name of the item was off the screen | `86be9a008`, and a new chain from part 3 |
| `part3-D1a` | The search in the property list did not find the card of the new property. The last dump shows older properties that come after it. This card does not change the list or the search | The same step passed in the next run, unchanged |

`:app:lintDebug` ends with exit 0 on `f7ab3187f`. Selftest gates 1 and 7 pass on `86be9a008`.
Not proven: a release build, a physical phone, a screen reader, and an API level other than 35.

Serial emulator-5580, API 35, APK sha256 `6ddc448b8086853dd4f852971236c6fdc46bf0fc5eef398e1c74a51efb85b2b1`. Part 2 ran before the two changes of the flow, which touch parts 4 and 9 only.

Part 3, `part3-C1a`, 2027-01-01T07:09:11Z to 2027-01-01T07:14:30Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 348696187, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|January 1, 2027, above:January 1, 2027|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 348696187=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|January 1, 2027=True, above:January 1, 2027|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `e24c841ecc1817ee6993a583efca31814b6d2909a442164f7b0bcc850e2fa831` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `d52ed5c85035736ebed7a4d9d086fd134d8727bf297500a465d4146db7975171` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `621c3d4fbc7cee75628c4e2feeda0598426615f1de35e2334bad06e75e7f710b` | Met |
| draft | above:Property|1 Rimu Road 348696187, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348696187=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `09b68455f4bfa11372057d3ec1acb4b2e01b62a6b63c9aea0a62e86bccd59a01` | Met |
| list | seen:1 Rimu Road 348696187, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 348696187=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `af7851c0019a871f599eccd0093d88ef7c7a689085443818107e4a5140d61026` | Met |
| video | finished file that lasts to the list tap (178.3 s) | 208 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `7aac95b7fa76a81c948c8912f29c910b3ae82fa0ea1bc4d8004538c466fab44f` | Met |

Part 9, `part9-C2a`, 2027-01-01T07:14:31Z to 2027-01-01T07:19:10Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| choice | seen:Take room photo, seen:Import room photo, seen:92 ratings · 8 photos missing | seen:Take room photo=True, seen:Import room photo=True, seen:92 ratings · 8 photos missing=True | choice.png sha256 `160c3b97c3e2c518de163754eaad63736b0ac4bebe4453e57d5230b42d75a778` | Met |
| denied | seen:Camera permission is off. Allow it in Settings or import a photo., seen:Open settings | seen:Camera permission is off. Allow it in Settings or import a photo.=True, seen:Open settings=True | denied.png sha256 `df570a698ecce49a7def0a4cb30088c0e8afe81a1cc733b429bb143ad5dd6046` | Met |
| camera | seen:Close, seen:Lounge, no:Save and exit, no:The camera can | seen:Close=True, seen:Lounge=True, no:Save and exit=True, no:The camera can=True | camera.png sha256 `6e7a25ba7e9966dc9af46c312b0d21eb6cc19e23872184fa3141ca5b0190a35e` | Met |
| added | seen:Close, seen:Lounge, no:Couldn | seen:Close=True, seen:Lounge=True, no:Couldn=True | added.png sha256 `b021ea33af3818dce5df857f18d2230b69860faaa40a8357421e41f517578626` | Met |
| stored | seen:Saved on this device, no:Take room photo, no:Camera permission is off | seen:Saved on this device=True, no:Take room photo=True, no:Camera permission is off=True | stored.png sha256 `1b9b50888aff937dbaaf2474b409b8540bb83941f089697fae3250006c6beb0c` | Met |
| video | finished file that lasts to the stored tap (153.8 s) | 167.2 s, recorder at stored alive, at the end gone, error:  | video.mp4 sha256 `21cbcade508b6eabda3d505a02b2b372c9551dcd4b7c45dad029a344b647b9ea` | Met |

Part 2, `part2-A1a`, 2027-01-01T06:25:12Z to 2027-01-01T06:29:41Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| form | above:Add property|Cancel, above:Address|Occupancy, above:Occupancy|Boarding house status, seen:Save property, no:Schedule, no:Enter the address | above:Add property|Cancel=True, above:Address|Occupancy=True, above:Occupancy|Boarding house status=True, seen:Save property=True, no:Schedule=True, no:Enter the address=True | form.png sha256 `18722582614a7ca0537afc112892fa13a0d412ee74bc8b0c6ecf47d27f84bb09` | Met |
| invalid | seen:Enter the address of the property., seen:Choose who lives in the property., seen:Choose whether the property is a boarding house. | seen:Enter the address of the property.=True, seen:Choose who lives in the property.=True, seen:Choose whether the property is a boarding house.=True | invalid.png sha256 `8b9b4eb4ff87dcf0604ef2a0d769c90e26fd50296d1115fe6eeeeb6da2a846dc` | Met |
| ask | seen:Discard your answers?, seen:This property is not saved., seen:Cancel | seen:Discard your answers?=True, seen:This property is not saved.=True, seen:Cancel=True | ask.png sha256 `bfdd2a2e6bf96da5515ac1ff4b20c8261035a1284409a0c67400ed98d7d2c6d4` | Met |
| again | seen:Address, no:Wrong, no:Enter the address | seen:Address=True, no:Wrong=True, no:Enter the address=True | again.png sha256 `6e1a7b41ebca7da441e7e2c3e2ada8fee9941e8477871ceca3911be1fd7c0636` | Met |
| dialog | seen:Discard your answers?, seen:Cancel, seen:Discard answers | seen:Discard your answers?=True, seen:Cancel=True, seen:Discard answers=True | dialog.png sha256 `2711b8687ca72c02fd3bb45990b2869cfe91465e1cf358ca143e8b9b09839f2b` | Met |
| large | seen:1 Rimu Road 348698832, seen:Cancel, seen:Save property | seen:1 Rimu Road 348698832=True, seen:Cancel=True, seen:Save property=True | large.png sha256 `050f4ca9a6ca4642014f54d484c157edcb50d2e63131fe785b4f84f128e5b870` | Met |
| saved | once:1 Rimu Road 348698832, seen:Rental, seen:Add property, no:Save property | once:1 Rimu Road 348698832=True, seen:Rental=True, seen:Add property=True, no:Save property=True | saved.png sha256 `4391666ba4add2f7c5b9bbd0aa568d9ab273e2c692d7c5970e45889508197cfd` | Met |
| hub | above:Property|1 Rimu Road 348698832, seen:Rental, seen:Not a boarding house, seen:Start inspection, seen:Schedule, no:Open property | above:Property|1 Rimu Road 348698832=True, seen:Rental=True, seen:Not a boarding house=True, seen:Start inspection=True, seen:Schedule=True, no:Open property=True | hub.png sha256 `e8c7f2712c019982a0f05290668e6ffb8e990ed3194f7cf128a6003ea3e2d1d8` | Met |
| list | seen:1 Rimu Road 348698832, seen:Open property, seen:Add property, no:Start inspection | seen:1 Rimu Road 348698832=True, seen:Open property=True, seen:Add property=True, no:Start inspection=True | list.png sha256 `0aeb181da9e6f87631027ef68f17d0faf518202f5d26bb378c018783abc0510a` | Met |
| schedule-row | seen:1 Rimu Road 348698832, no:Not available in this version, no:Open property | seen:1 Rimu Road 348698832=True, no:Not available in this version=True, no:Open property=True | schedule-row.png sha256 `92e162266801a84312c96d32bae9cc003cd52be8b20e2740041ee940b6413fdc` | Met |
| opened | above:Property|1 Rimu Road 348698832, seen:Property, seen:1 Rimu Road 348698832, seen:Rental, seen:Schedule, no:Routine | above:Property|1 Rimu Road 348698832=True, seen:Property=True, seen:1 Rimu Road 348698832=True, seen:Rental=True, seen:Schedule=True, no:Routine=True | opened.png sha256 `e8c7f2712c019982a0f05290668e6ffb8e990ed3194f7cf128a6003ea3e2d1d8` | Met |
| returned | seen:Add property, seen:Open property, no:Routine, no:Not a boarding house | seen:Add property=True, seen:Open property=True, no:Routine=True, no:Not a boarding house=True | returned.png sha256 `c492af907c776f0668bdb3ddd0531b839a99c7b2a4ef352daf05a415f280cb03` | Met |
| video | finished file that lasts to the returned tap (158.5 s) | 163.3 s, recorder at returned alive, at the end gone, error:  | video.mp4 sha256 `4e6fc6bebe6e0e0a2ce984e8ab4b799ddb233301869b4eb0704a541076eabf49` | Met |

Part 3, `part3-1a`, 2027-01-01T07:34:27Z to 2027-01-01T07:39:27Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| setup | above:New inspection|Cancel, seen:1 Rimu Road 348694693, above:Routine inspection|No tenancy is recorded, above:No tenancy is recorded|January 1, 2027, above:January 1, 2027|Routine checklist, above:Routine checklist|Photo for, above:Photo for|Every item, above:Every item|Issues only, above:Issues only|Ready to inspect, seen:Ready to inspect, seen:Start inspection, no:Schedule | above:New inspection|Cancel=True, seen:1 Rimu Road 348694693=True, above:Routine inspection|No tenancy is recorded=True, above:No tenancy is recorded|January 1, 2027=True, above:January 1, 2027|Routine checklist=True, above:Routine checklist|Photo for=True, above:Photo for|Every item=True, above:Every item|Issues only=True, above:Issues only|Ready to inspect=True, seen:Ready to inspect=True, seen:Start inspection=True, no:Schedule=True | setup.png sha256 `5c9a47734c31e47b90084984ffb3730655deab9aea541bdc732893ba3989da16` | Met |
| leave | seen:Discard your answers?, seen:The inspection is not started. | seen:Discard your answers?=True, seen:The inspection is not started.=True | leave.png sha256 `f102ec46fae823023db40872da4452fc27f6100dac24aea0c770743a4a9a926f` | Met |
| capture | above:Inspection|Save and exit, above:92 ratings · 8 photos missing|Lounge 0/10, seen:Lounge 0/10, seen:Walls & ceiling condition, seen:Not rated, seen:Next room, no:Previous room, no:Schedule | above:Inspection|Save and exit=True, above:92 ratings · 8 photos missing|Lounge 0/10=True, seen:Lounge 0/10=True, seen:Walls & ceiling condition=True, seen:Not rated=True, seen:Next room=True, no:Previous room=True, no:Schedule=True | capture.png sha256 `06b55a7c59ffebbeb2da2a5c2ddec7feb8ac1c46bd3ca1d50a6cca9820350d66` | Met |
| draft | above:Property|1 Rimu Road 348694693, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348694693=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | draft.png sha256 `ce83ed1f9bd5e48e3711bfefee9082b315e6654164431b5f410ef110a33d3631` | Met |
| list | seen:1 Rimu Road 348694693, seen:Draft inspection, seen:Open property, seen:Add property | seen:1 Rimu Road 348694693=True, seen:Draft inspection=True, seen:Open property=True, seen:Add property=True | list.png sha256 `2cafaf6585aee252cceb575f3c0ff14ae7f20271de2062e5383d02876a96b552` | Met |
| video | finished file that lasts to the list tap (169.8 s) | 208.1 s, recorder at list alive, at the end gone, error:  | video.mp4 sha256 `970ba28fc525251456d811a96a755bb00195cc765b755c99141d9d795eff3d65` | Met |

Part 4, `part4-1a`, 2027-01-01T07:39:28Z to 2027-01-01T07:43:54Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| resume | above:Inspection|Save and exit, seen:92 ratings · 8 photos missing, seen:Lounge 0/10, seen:Not rated, no:Schedule | above:Inspection|Save and exit=True, seen:92 ratings · 8 photos missing=True, seen:Lounge 0/10=True, seen:Not rated=True, no:Schedule=True | resume.png sha256 `492b2cf56a038bbb19757931adafde28fd2f14ece0a209cdf58af6dbf4009950` | Met |
| room | seen:Kitchen-dining 0/14, seen:Previous room, seen:Next room | seen:Kitchen-dining 0/14=True, seen:Previous room=True, seen:Next room=True | room.png sha256 `ee261ed309770d49e0b8107da84dde4d26a5ffe00dd81df7d425a594b5c68ce4` | Met |
| ok | seen:91 ratings · 8 photos missing, seen:Lounge 1/10 | seen:91 ratings · 8 photos missing=True, seen:Lounge 1/10=True | ok.png sha256 `9df1e4742f9cbf21872a2d49d08bb63f2952df92df987d18d714aee85a511cef` | Met |
| sheet | seen:Fair, seen:Poor, seen:Close, above:Close|Fair, no:Not applicable | seen:Fair=True, seen:Poor=True, seen:Close=True, above:Close|Fair=True, no:Not applicable=True | sheet.png sha256 `0a586761cfcb71fd3bc9db0d80279460231c10a3fb622f45face041fb7485f63` | Met |
| closed | seen:Lounge 1/10, no:Poor | seen:Lounge 1/10=True, no:Poor=True | closed.png sha256 `9df1e4742f9cbf21872a2d49d08bb63f2952df92df987d18d714aee85a511cef` | Met |
| fair | seen:91 ratings · 9 photos · 1 note missing, seen:Lounge 0/10, seen:Fair · Photo needed · Note needed, seen:Saved on this device, no:Poor | seen:91 ratings · 9 photos · 1 note missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed · Note needed=True, seen:Saved on this device=True, no:Poor=True | fair.png sha256 `d46e455977c3cbcf7381f8857d23f8e76c12a57f37e3e2d6556de1b78ff750b3` | Met |
| typed | seen:Crack near the door, seen:Saved on this device | seen:Crack near the door=True, seen:Saved on this device=True | typed.png sha256 `b492b6d1efd6875c62a342a4b3b5ee46b252c585a86fa80deb9d13722613b232` | Met |
| kept | seen:91 ratings · 9 photos missing, seen:Lounge 0/10, seen:Fair · Photo needed, no:Fair · Photo needed · Note needed, seen:Crack near the door, no:Edit note | seen:91 ratings · 9 photos missing=True, seen:Lounge 0/10=True, seen:Fair · Photo needed=True, no:Fair · Photo needed · Note needed=True, seen:Crack near the door=True, no:Edit note=True | kept.png sha256 `9d0ec1b35a29dc88da725b3c672c269cec6ca9ae31c0bd6549d0a30651f3a377` | Met |
| left | above:Property|1 Rimu Road 348694693, seen:Continue inspection, no:Start inspection, seen:Schedule | above:Property|1 Rimu Road 348694693=True, seen:Continue inspection=True, no:Start inspection=True, seen:Schedule=True | left.png sha256 `3dba70259e2185f858c5a4e0e87164c4b05cd17b33eb7aa1b5911f7c6d966aa6` | Met |
| video | finished file that lasts to the left tap (145.1 s) | 150.3 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `d782d033ec31130df755f2c2faec0bc8493a5bd10d6518cebf5f98f867870cd2` | Met |

Part 5, `part5-1a`, 2027-01-01T07:43:54Z to 2027-01-01T07:48:11Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| phrases | seen:Action needed, seen:Recommend monitoring, above:Close|Recommend monitoring, seen:Wear, no:Damage | seen:Action needed=True, seen:Recommend monitoring=True, above:Close|Recommend monitoring=True, seen:Wear=True, no:Damage=True | phrases.png sha256 `e93f77a3c0f70fca4c849f81a4bafbde30dc399fa8ea8cab7599dbdceb799ae7` | Met |
| wear | seen:Fair wear and tear, no:Recommend monitoring | seen:Fair wear and tear=True, no:Recommend monitoring=True | wear.png sha256 `8885a26d0d31417895b2698f9d05888297b4123aec1519eb9f86d45c93d698cf` | Met |
| undone | seen:Crack near the door, no:Crack near the door., no:Undo | seen:Crack near the door=True, no:Crack near the door.=True, no:Undo=True | undone.png sha256 `e756538035793f042c4a25efaae05a03e59ea442b20b384c84d0b0ba292d9e79` | Met |
| place | seen:Kitchen-dining 0/14, seen:Fair · , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair · =True, seen:Note=True | place.png sha256 `d2fefdf37988975202e208460a2fdeb0de30c73e8fc11f9a35b681cf0cf66b61` | Met |
| restored | seen:Kitchen-dining 0/14, seen:Fair · , seen:Note | seen:Kitchen-dining 0/14=True, seen:Fair · =True, seen:Note=True | restored.png sha256 `2ef17ce8a6eba1a0186bda64263f3de9eb028d583c0ce3f4a9cb7b58fdb7dac0` | Met |
| end | above:Property|1 Rimu Road 348694693, seen:Continue inspection | above:Property|1 Rimu Road 348694693=True, seen:Continue inspection=True | end.png sha256 `3d62e0427ee007a248ccec72be8effac890cd77a8c4232711a46b3e4e481d0ff` | Met |
| video | finished file that lasts to the end tap (156.1 s) | 164.7 s, recorder at end alive, at the end gone, error:  | video.mp4 sha256 `1bf24e03de0733febccde8563c67c7899ac4ae06f9b7ccb79ea57fdc9a2f95af` | Met |

Part 6, `part6-1a`, 2027-01-01T07:48:12Z to 2027-01-01T07:52:45Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| needed | seen:90 ratings · 10 photos · 1 note missing, seen:Import photo | seen:90 ratings · 10 photos · 1 note missing=True, seen:Import photo=True | needed.png sha256 `3572b9f3c914c3bdd288153d8085e23c4d6d8234f0886a0ef1da09fe1caf71b2` | Met |
| room-photo | no:Import room photo, no:Couldn, seen:Saved on this device | no:Import room photo=True, no:Couldn=True, seen:Saved on this device=True | room-photo.png sha256 `8db9fa7fc5eecb1e54ecb9f1f8d18fa83531df05edcf809313926fd9e4386a21` | Met |
| used | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., seen:Try again | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, seen:Try again=True | used.png sha256 `7b06814c46f2fdf3be3ae3a63ba63273962ec8b247c7ce225548912fd854ac7a` | Met |
| scrolled | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room., no:Doors & door furniture condition, seen:Overall kitchen & dining photo record | seen:Couldn't save the photo for Doors & door furniture condition in Kitchen-dining. This photo is already used in this room.=True, no:Doors & door furniture condition=True, seen:Overall kitchen & dining photo record=True | scrolled.png sha256 `3195c6f585eb9797197ce8e09254535e1f668ac0a9ff0cf9dc2f01be3ab466c5` | Met |
| given-up | no:Couldn, seen:Doors & door furniture condition, seen:Import photo, seen:90 ratings · 9 photos · 1 note missing | no:Couldn=True, seen:Doors & door furniture condition=True, seen:Import photo=True, seen:90 ratings · 9 photos · 1 note missing=True | given-up.png sha256 `e2157a6adb99b8fbd87a65d9ab39cabd985b3c2cd0595b4c837dc90ae03ed93c` | Met |
| item-photo | no:Import photo, no:Couldn, seen:Saved on this device | no:Import photo=True, no:Couldn=True, seen:Saved on this device=True | item-photo.png sha256 `b435255cbe950cd4abba4b84b327ab10c09495d2df60334b0bb27d4ff8c26910` | Met |
| left | above:Property|1 Rimu Road 348694693, seen:Continue inspection | above:Property|1 Rimu Road 348694693=True, seen:Continue inspection=True | left.png sha256 `6c3011d51fc9760e1b88a44c6bca739304d53cec15370f535f60e35d673a52e0` | Met |
| video | finished file that lasts to the left tap (173.2 s) | 181.6 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `566e8d155554f9390763c05a254ed4607d9b296ca057faef9a4d71b270578a63` | Met |

Part 7, `part7-1a`, 2027-01-01T07:52:45Z to 2027-01-01T07:58:18Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| dock | seen:Review 92 missing items, seen:Previous room, no:Next room | seen:Review 92 missing items=True, seen:Previous room=True, no:Next room=True | dock.png sha256 `f9833c5cadadf583a5391ef04cceb278d43c7e9bc822d8233ccc44cbe1169a8e` | Met |
| review | seen:Lounge, seen:Walls & ceiling condition, seen:Photo needed, seen:Fix, seen:Review 92 missing items, no:Finish inspection | seen:Lounge=True, seen:Walls & ceiling condition=True, seen:Photo needed=True, seen:Fix=True, seen:Review 92 missing items=True, no:Finish inspection=True | review.png sha256 `0749c7afd3047e0383fafc37d6a8142e074f224523e3c47b85c58e4adbe7ce89` | Met |
| back | seen:Review 92 missing items | seen:Review 92 missing items=True | back.png sha256 `c9ae86f65600852856cd60aa7bf6fafb108ce7f83f17bbbc4ef44457a03dc1cd` | Met |
| end | seen:Overall hallway photo record, no:Blinds and curtains, seen:Import room photo, seen:Review 92 missing items | seen:Overall hallway photo record=True, no:Blinds and curtains=True, seen:Import room photo=True, seen:Review 92 missing items=True | end.png sha256 `e0d5551c904ac49abe2e054a4aabf257f071d48b329d2d0aa2c5f6cd9b8c2c63` | Met |
| far | seen:Sink & benchtops, no:Cupboards & drawers, seen:Previous room | seen:Sink & benchtops=True, no:Cupboards & drawers=True, seen:Previous room=True | far.png sha256 `9e789c0f9dba72ce445d8beeecd8584af95f10052fb4c573f2f2e7f7fa23d6e8` | Met |
| fix | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | fix.png sha256 `7d3c95e8e676ff65eff0980e1d812d3d0fdda9310e5d23db7758bceaf1bdc89e` | Met |
| first | seen:Walls & ceiling condition, seen:Import photo, seen:Next room | seen:Walls & ceiling condition=True, seen:Import photo=True, seen:Next room=True | first.png sha256 `f511cc01c550b75a4eeca24b5cfd2aa5834777e5e89647fd3e2a49eb4fa0a76c` | Met |
| left | above:Property|1 Rimu Road 348694693, seen:Continue inspection | above:Property|1 Rimu Road 348694693=True, seen:Continue inspection=True | left.png sha256 `d354956c29acc4ba540c6aa35d7cab324d4a503d8371307fadb48c84869f5991` | Met |
| video | finished file that lasts to the left tap (264.1 s) | 272.6 s, recorder at left alive, at the end gone, error:  | video.mp4 sha256 `7df74d8ae48f932dbc64d0691a495484c9060b20a3a450798c22f2a0b1aa5603` | Met |

Part 8, `part8-1a`, 2027-01-01T07:58:18Z to 2027-01-01T08:02:37Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| ready | seen:92 of 92 items complete, seen:All required evidence captured, seen:Saved on this device, seen:1 item needs attention, no:Fix | seen:92 of 92 items complete=True, seen:All required evidence captured=True, seen:Saved on this device=True, seen:1 item needs attention=True, no:Fix=True | ready.png sha256 `ce1ca05485e9a4f76b1cec9f26f19701dd33531d18d297dd23229442768944f5` | Met |
| ask | seen:Make this inspection read-only?, seen:The routine inspection of 1 Rimu Road 348694693 becomes read-only, seen:Finish inspection | seen:Make this inspection read-only?=True, seen:The routine inspection of 1 Rimu Road 348694693 becomes read-only=True, seen:Finish inspection=True | ask.png sha256 `c06df60eb55a9c9c521c75912e8a8c63f89bc05e7f6e8d8fb8bbe8542ee26aa2` | Met |
| cancelled | seen:Finish inspection, no:Cancel | seen:Finish inspection=True, no:Cancel=True | cancelled.png sha256 `92ee33d7c68b75628b4092dc4301874172b723c5adf9e2a6578b584e81167669` | Met |
| finished | seen:Open property, no:Couldn, no:Finish inspection | seen:Open property=True, no:Couldn=True, no:Finish inspection=True | finished.png sha256 `598084ef7f589c04ec7edac6b20cffae3849aac60be07eb3287515a55d030ade` | Met |
| report | seen:Report ready, seen:PDF, Medium quality, , no:Generate PDF, no:Couldn | seen:Report ready=True, seen:PDF, Medium quality, =True, no:Generate PDF=True, no:Couldn=True | report.png sha256 `6208c5f4e7607b7bb5c0392fd01e65cf7de651355d69b72679a51ce16c2cc733` | Met |
| boundary | seen:A copy will leave MyInspection, seen:Select I understand, off:Open PDF, no:Share, no:Save | seen:A copy will leave MyInspection=True, seen:Select I understand=True, off:Open PDF=True, no:Share=True, no:Save=True | boundary.png sha256 `16603572b5d2ebfabfbe120b62d65dbfefd2bb2ffc243455c3e827c47d042199` | Met |
| agreed | on:Open PDF, no:I understand, no:Select | on:Open PDF=True, no:I understand=True, no:Select=True | agreed.png sha256 `abd96a550696175953b7c21bee8e7da222f9c8496e8089d3b43833e65cb6f994` | Met |
| open | seen:Routine inspection 2, no:1 Rimu Road 348694693, no:Report ready | seen:Routine inspection 2=True, no:1 Rimu Road 348694693=True, no:Report ready=True | open.png sha256 `f4bd4fb8ae64159a38f482c6236cb708a70a45d0e0925511308193e01a3d8529` | Met |
| other | seen:Generate PDF, no:Report ready, no:A copy will leave | seen:Generate PDF=True, no:Report ready=True, no:A copy will leave=True | other.png sha256 `06c9d60f8da77d91155a2776f50a48b9a5e6ce6bf83d2d1bb282d4dab7ab878c` | Met |
| property | seen:1 Rimu Road 348694693, seen:Start inspection, no:Continue inspection, once:Routine inspection | seen:1 Rimu Road 348694693=True, seen:Start inspection=True, no:Continue inspection=True, once:Routine inspection=True | property.png sha256 `0abb028a41de97437c3a2346635a456d8764b24faf2cd29415b7234a915f65a2` | Met |
| sheet | seen:Generate PDF, seen:Close, no:Report ready | seen:Generate PDF=True, seen:Close=True, no:Report ready=True | sheet.png sha256 `634f991d3a21fd5deb54f07845d6f5dbd7bae71d02080cf7f50378bfb3a89a5b` | Met |
| kept | seen:Report ready, no:Generate PDF | seen:Report ready=True, no:Generate PDF=True | kept.png sha256 `3b0d4cf2038f3de3a385d302a19e00c22872715eac73a933034abc5c20401a3e` | Met |
| closed | seen:Routine inspection, no:Report actions | seen:Routine inspection=True, no:Report actions=True | closed.png sha256 `4a84aa9754d8aacce26ecacd8bfe1270f7a8e7a328da6c074621b6caa6e86ce4` | Met |
| video | finished file that lasts to the closed tap (186.6 s) | 195.1 s, recorder at closed alive, at the end gone, error:  | video.mp4 sha256 `67ba4c1ac83b12675e26a845b73c64e85379d26d2a282b37a015d917c09757de` | Met |

Part 1, `part1-F1a`, 2027-01-01T08:02:37Z to 2027-01-01T08:05:46Z, driver exit 0, settle: 0 system dialogs answered with Wait, last line `job: 0 left`:

| Row | Expected | Observed | Capture | Result |
|---|---|---|---|---|
| root | has:Properties, has:Open the skeleton demo, seen:Add property, seen:Schedule, seen:Settings, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, seen:Add property=True, seen:Schedule=True, seen:Settings=True, no:Walking skeleton=True | root.png sha256 `d495c7cce6235a1b586c2714ec36fa4a4cf19e7c23a8cc4f5a479203d6d79ca8` | Met |
| schedule | no:Not available in this version, no:Couldn, once:Properties, once:Settings, no:Open the skeleton demo | no:Not available in this version=True, no:Couldn=True, once:Properties=True, once:Settings=True, no:Open the skeleton demo=True | schedule.png sha256 `9180fb4c19df4f2f731acd23e00e7c7ab1f1c9331d3ecd27e0c5278fe7106aeb` | Met |
| settings | seen:Photo quality, once:Photo quality, once:Properties, once:Schedule, no:Not available in this version, no:Open the skeleton demo, no:New photo quality | seen:Photo quality=True, once:Photo quality=True, once:Properties=True, once:Schedule=True, no:Not available in this version=True, no:Open the skeleton demo=True, no:New photo quality=True | settings.png sha256 `99724063f6d4c6ab97cb476096c25fad0caaffe9e659d38492d018f24b11eba6` | Met |
| quality-Low | above:Photo quality|New photo quality, seen:Low, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:Low=True, no:Schedule=True, no:Settings=True | quality-Low.png sha256 `1e0e537ff85fd1e022eda7bffdc2a3eab56da61aa87f35cb9b233f974e5d0fe3` | Met |
| left-Low | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-Low.png sha256 `d0c3039c6b11c5326d0e026a4f5c8341ee25ed339dc9fe96d1a9bf4c9dd66bfd` | Met |
| quality-High | above:Photo quality|New photo quality, seen:High, no:Schedule, no:Settings | above:Photo quality|New photo quality=True, seen:High=True, no:Schedule=True, no:Settings=True | quality-High.png sha256 `852a09c67f0ef2e263972d3076054e38c29b1b8ff943b00c812e35940ec32a7a` | Met |
| left-High | once:Photo quality, once:Properties, once:Schedule, no:New photo quality | once:Photo quality=True, once:Properties=True, once:Schedule=True, no:New photo quality=True | left-High.png sha256 `c337e43937a6de83e1f933d412c03a0c80bfef6d1fca7f44de7aee7e2709142e` | Met |
| demo | has:Skeleton demo, has:Walking skeleton, no:Open the skeleton demo, no:Schedule, no:Settings | has:Skeleton demo=True, has:Walking skeleton=True, no:Open the skeleton demo=True, no:Schedule=True, no:Settings=True | demo.png sha256 `4d7a7c3d32cf1794169f141c00cb6f7f13932334f0e64bb8af7cf15e7ca4ecc7` | Met |
| back | has:Properties, has:Open the skeleton demo, no:Walking skeleton | has:Properties=True, has:Open the skeleton demo=True, no:Walking skeleton=True | back.png sha256 `44b15457403c49b1ad08fedf2f1ece25d95609e9089eecb31c025ead4c736ec9` | Met |
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 `d5161b23b7b3bfa871ab3ee4753f2c46680e298613e8ccaf78b19d515d11f377` | Met |
| visible | seen:Skeleton demo, seen:Walking skeleton, seen:Address | seen:Skeleton demo=True, seen:Walking skeleton=True, seen:Address=True | visible.png sha256 `d5161b23b7b3bfa871ab3ee4753f2c46680e298613e8ccaf78b19d515d11f377` | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 `113fda0aceefb422e2b35d809059cb5155b9015bd03e24e2a27e2931f4807300` | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 `113fda0aceefb422e2b35d809059cb5155b9015bd03e24e2a27e2931f4807300` | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 `c9ae77876b4ed93aa4712d085ed2772aabb49353b7d50d8ac8cba03f509ce105` | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 `830fbd3b682db85c9a02c2716b824ab29ac5802d17b009052abd73f171df62b1` | Met |
| video | finished file that lasts to the step-3 tap (119.3 s) | 127.1 s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 `3e07497c9ca2855351cc3a93854754ceace02bd6d05b0d4f892e551a4fc15346` | Met |
