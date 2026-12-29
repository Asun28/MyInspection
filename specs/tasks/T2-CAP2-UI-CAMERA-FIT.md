---
id: T2-CAP2-UI-CAMERA-FIT
title: Close, Try again and the shutter stay whole on the camera page, upright and sideways, up to 200 percent text
status: todo
depends_on: [T2-CAP2-UI-CAMERA-SCREEN]
parallelizable_with: [T2-CAP2-SVC-PHOTO-ANSWER]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/inspection/CameraScreen.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/CameraVerification.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/CameraVerificationTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeScrollVerificationTest.kt
  - scripts/ui-verify-camera.ps1
  - .claude/skills/verify-schedule/SKILL.md
  - specs/tasks/T2-CAP2-UI-CAMERA-FIT.md
plan_ref: plans/capture-2.md
sweep: "git grep -n 'CameraScreen(\\|UiVerificationScenario(\\|scenarios.map' 8eef544b2 -- android (2026-12-30): nothing calls CameraScreen yet. Each other scenario keeps the lines of the host, because fillsWindow is false."
requirements:
  - R1. The page shall show Close, the shutter and Try again whole, clear of the message, of each other and of the bars of Android. This holds upright and sideways, at 100, 130 and 200 percent text, on 360 x 640 dp and larger.
  - R2. IF a message does not fit between the bar and the shutter, THEN it shall scroll inside its own region. The page shall not scroll.
  - R3. WHILE a message has more text than its region shows, it shall fade at each edge where it goes on. With Try again it shall start at its end, so the button and readable words above it show.
  - R4. One text node shall hold all words of the message. It shall stay the same live region with the same mode as before.
  - R5. The bar shall show the name of the item or room in at most two lines with an ellipsis. Its text node shall hold the whole name.
  - R6. The preview shall keep its rectangle, its clip and the part that a photo stores.
  - R7. The focus shall go from Close to the message and then to the shutter, as before.
forbid:
  - A change to a frozen path or context/DESIGN.md, or a new dependency
  - A change to CameraPage, the words of a message, the camera controller, the PreviewView or the modifiers of the preview
  - Any use of the physical phone, adb kill-server, or an adb device call without -s
  - A capture or an APK in a commit, or a copy of one inside a worktree. The output of the build is allowed
non_goals:
  - "The route, the buttons and the permission: T2-CAP2-UI-CAMERA-TAKE. It waits for this card"
  - "A preview behind the system bars, or with the whole photo beside black bars: open questions for the owner"
  - "A window lower than 312 dp, such as a split screen held sideways"
acceptance:
  - "A1 [R1] CameraVerificationTest - the message of the debug page is at least as long as the longest one that routine-v2 can give (dod)."
  - "A2 [R1][R2][R4][R5] The flow of section Device check ends with exit 0 and every row Met in 12 cases. It measures the rectangles, taps the shutter, Try again and Close, and finds all words of the message and of the name in the dump (Attempt evidence)."
  - "A3 RED on the device - the same flow on a build without the change of CameraScreen.kt stops with an error on the message over Close or on a control that is not whole (Attempt evidence)."
  - "A4 [R3] The picture of 360 x 640 dp sideways at 200 percent shows a word above Try again that a person can read. A word that the edge or the fade hides fails it. The pictures at 100 and 130 percent show the fade (Attempt evidence)."
  - "A5 [R4][R6][R7] The diff shows it: no line of the preview, of its modifiers or of the camera controller changes, and the preview stays the first child of the same Box. The live region stays on the same text, and the order stays Close, message, shutter (reviewer-verified against the diff)."
  - "A6 The other tests of both packages pass. The index test only gains the new name (dod)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and the debug page with a short item name."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.verification.*" --tests "nz.myinspection.app.feature.inspection.*" :app:assembleDebug
dod_exit: 0
dod_assert: CameraVerificationTest passes, so the device check uses the longest message. The other tests of both packages pass, and the debug app is built. The DoD drives no composable; A2 to A5 cover the layout.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail CameraVerificationTest - a shorter item name; a room with a shorter name; a problem with fewer words.
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-schedule/SKILL.md to the squash merge commit, after confirming that the skill still describes the merged code. Its section Drive names the new flow, which runs on the same debug host.
---

# T2-CAP2-UI-CAMERA-FIT

## Deliverable
The user can always reach Close, Try again and the shutter of the camera page.

## Why
The merged page draws a long message over the bar with Close. The name in the bar has no limit either.
For 18 of the 92 items of routine-v2 the message covers Close at the normal text size, on 360 x 640 dp held sideways (computed).

## Design notes
- The bar and the shutter take their size first, and the message gets the room between them.
- **`context/DESIGN.md`, line 977:** no scroll owner, so the page does not scroll.
- **Line 1982:** no required action, status or missing-evidence message has an ellipsis. So a message that does not fit scrolls. The name of the item is not in that list.
- **No button beside the scroll.** Line 1984 asks for a visible control beside a swipe between rooms or photos or on a sheet. Vertical scrolling has none (854, 978, 1565), as in the failure messages of `CaptureScreen.kt`.
- **The narrowest case,** 360 x 640 dp sideways at 200 percent: the message has 112 dp. Above Try again 36 dp show the last line, and the fade covers 10 dp of them (computed). The flow stops at less than 32 dp.
- The debug page `Camera message` shows `CameraScreen` in the whole window. Its save always fails.

## Device check
Run the flow twice: first with a build without the change of `CameraScreen.kt` (A3), then with the APK of the `dod_command`.
`pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out $out -Apk <apk> -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow scripts\ui-verify-camera.ps1`
1. The flow sets two screens, two turns and three text sizes. It first reads size, density, text size, turn and `accelerometer_rotation`, and it restores the five at its end, also after an error.
2. Run `scripts\ui-verify-schedule.ps1` once, because this card changes its host.
3. Record the serial, the API level, the APK sha256, each row, the exit codes and the 6 pictures held sideways.

**Not proven:** the announcement of the message. TalkBack makes it, and the flow does not run TalkBack.
The card adds a flow script, so the lane runs the full `scripts/selftest.ps1` before merge (`CLAUDE.md`).

## Order
- It can start now, beside T2-CAP2-SVC-PHOTO-ANSWER. T2-CAP2-UI-CAMERA-TAKE waits for it.

## Size estimate
A prototype changes 104 lines: `CameraScreen.kt` 35, the debug page 30, its tests 18, the flow 20, the skill 1.
Drafter, without Gradle or a device: the tests pass, and the RED stub and each mutant fail. On simulated dumps the flow passes its 12 cases, and the page of today stops it.
The limit is 120 lines by `git diff --numstat`, without the card file.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the tests of both packages pass, and the debug app is built.

## Attempt evidence
Candidate code: commit `e35221b69`. After it, only this card file changes. Changed lines: 107 of 120.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | `CameraVerificationTest` in the `dod_command` | Passes. Three mutants each fail it: a shorter item, a shorter room, a problem with fewer words. The unchanged copy passes. |
| A2 | `scripts/ui-verify-camera.ps1` on the APK of the candidate | Exit 0. 24 rows of 12 cases and the video row are Met. |
| A3 | The same flow on commit `19c46f8f0`, which has the old `CameraScreen.kt` | Exit 1: `1080x2400-upright-2.0 does not show the whole of Close (0 479 42 623)`. |
| A4 | The pictures of 1080x1920 (360 x 640 dp) sideways, looked at by the lane | At 200 percent "needs more memory than is free now." is readable above Try again. The fade shows at 100, 130 and 200 percent. |
| A5 | `git diff origin/master -- CameraScreen.kt` | No line of the preview or of the camera controller changes. The preview stays the first child of the Box. The live region stays on the same text. The order stays Close, message, shutter. |
| A6 | The `dod_command` | Exit 0 on `e35221b69`: 93 tests, 0 failed, each report newer than the start of the run. The index test gains one name. |
| A7 | The `dod_command` on test commit `405d0e997` | Exit 1: 90 tests, 1 failed, an AssertionError of `CameraVerificationTest`. |

**Device:** emulator-5580, API 35. APK sha256 of A3 `db1cf91bb002dc77`, of A2 and A4 `6592abd54e5251c4`.
**Pictures held sideways (sha256, first 16 digits):** 1080x2400-sideways-1.0.png `1552e299b3261058`, 1080x2400-sideways-1.3.png `aaef17614edcca7c`, 1080x2400-sideways-2.0.png `642f46c2e792d40c`, 1080x1920-sideways-1.0.png `5f9de00e308adb9e`, 1080x1920-sideways-1.3.png `9734aec1aa6d88d3`, 1080x1920-sideways-2.0.png `48f93263d3d98643`. They stay outside the repository.
**A repair after the first device run:** the flow passed, but the picture of 360 x 640 dp sideways at 100 percent showed no fade. The cut fell between two lines, and the fade was one tenth of the region. It is 32 dp now.
**Settings of the screen:** read after a new boot at the end: no override of size or density, text size 1.0, turn 0, `accelerometer_rotation` 1. On a simulated device the flow restores the five in 12 of 12 error cases. Without its restore, 10 of the 12 fail.
**verify-schedule:** both flows exit 0, 9 rows Met each, on the APK `d1df1152cf526258` of commit `00c73777c`. That APK is older than the repair of the fade and the last merge of master. Neither changes the host or a Schedule file.
**Full selftest:** started on `e35221b69` with an empty `git status --porcelain`. The lane ships only after it passes. An earlier full run passed on `ce56d8309`.
**Guards without a test of their own:** no device run loosened the line limit of the name, the scroll to the end, its condition `page.failed != null`, or the limit of the fade to half of the region. A3 covers the layout as a whole.
**Not proven:** the announcement by TalkBack, a real phone, and a long message without Try again.
