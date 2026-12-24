---
id: T2-NOTICE-CORRECTION-FORM
title: On a recorded notice the user can open Correct delivery, change the method or the time, and save it
status: todo
depends_on: [T2-NOTICE-CORRECTED-RESULT]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/notice/NoticeScreens.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/notice/NoticeBlockerTest.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/NoticeVerification.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeVerificationTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeScrollVerificationTest.kt
  - specs/tasks/T2-NOTICE-CORRECTION-FORM.md
plan_ref: plans/notice-follow-ups.md
sweep: "git grep under android/ on 04b0f735 with the prototypes of the cards before this one, for NoticeComposeActions(, DeliveryForm(, DeliveryTimePicker( and noticeStates. NoticeVerification.kt is the only file that builds NoticeComposeActions. DeliveryForm and DeliveryTimePicker have one caller each, both in NoticeScreens.kt."
requirements:
  - R1. WHILE the status is RECORDED and no correction is open, the screen shall show the tonal action Correct delivery directly below Done. WHEN the user activates it, the screen shall call onCorrectDelivery once.
  - R2. WHILE a correction is open, the screen shall show the delivery form with the heading Correct delivery, the sentence "The earlier record stays with this notice.", and the method and time of the correction.
  - R3. WHILE a correction is open, Save correction shall be the one filled action, Cancel shall be tonal, and Done, Correct delivery and Review inspection time shall be hidden.
  - R4. WHILE the method and the time of the correction equal the recorded ones, Save correction shall be disabled below the line "Change the method or the time." WHILE a time error is shown, it shall be disabled below "Correct the delivery time."
  - R5. WHEN the user activates Save correction, the screen shall call onSaveCorrection once with the method and the time of the correction. WHEN the user activates Cancel, it shall call onCancelCorrection once.
  - R6. WHILE a correction is open, the pickers shall start at the time of the correction. Otherwise they shall start at now.
  - R7. WHILE a correction is open, the status panel, the compliance result and the earlier records shall show the recorded values, not the entered ones.
  - R8. WHEN a correction opens, the first method row shall take the focus. WHEN it closes, the status panel shall take it.
  - R9. The first delivery form shall keep its heading, its sentence, its actions and its pickers.
forbid:
  - A change under android/core/, to a frozen path or to context/DESIGN.md
  - A dialog before the save, an Undo action, a way to clear the record, or a second copy of the delivery form
  - A new dependency
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK committed or written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The state holder that calls NoticeService.correctDelivery. No page opens this screen yet (issue 656). Section For the state holder states what it needs."
  - "A new sentence before the first Record delivery. The record is no longer final, and the form already says when to record."
  - "The steps of the verify-notice skill: T2-NOTICE-UI-VERIFY"
acceptance:
  - "A1 [R4] NoticeBlockerTest - the recorded values give Change the method or the time. Another method alone and another time alone give no line. A time error gives Correct the delivery time. (dod)."
  - "A2 [R2] NoticeVerificationTest and NoticeScrollVerificationTest - Notice correcting is Notice recorded with a correction to LETTER at the recorded time, and the index lists it directly after Notice corrected (dod)."
  - "A3 [R1][R5] NoticeVerificationTest - the three new actions report Correct delivery, Cancel and Save correction with the method and the time (dod)."
  - "A4 [R3][R6][R7][R8][R9] One DeliveryForm serves both uses. The panel, the result and the earlier records read state, and only the form reads state.correction. The pickers start at state.correction?.time or at now. The focus effect has the open correction as a key; it gives the focus to the first method row while a correction is open and to the status panel otherwise (reviewer-verified against the diff)."
  - "A5 [R4][R9] Save correction and Record delivery share one enabled expression: false while a save runs and false while the blocker line shows. That covers unchanged values and a time error. Without a correction, the form keeps the heading Record delivery, its sentence, onRecordDelivery and no Cancel (reviewer-verified against the diff)."
  - "A6 [R1][R2][R3][R6] Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0, every row Met. In correcting.png only Save correction is filled (reviewer-verified against the diff)."
  - "A7 RED first - with the test changes on the base of this card, the DoD exits 1 with Unresolved reference 'NoticeCorrectionUi' and 'correctionBlocker'. Attempt evidence holds the exit code and both lines."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.notice.*" --tests "nz.myinspection.app.verification.NoticeVerificationTest" --tests "nz.myinspection.app.verification.NoticeScrollVerificationTest"
dod_exit: 0
dod_assert: The main and debug sources of :app compile, and every test of the named package and classes passes. An unchanged correction and a refused time are blocked with their own line, and each new action reports. It runs no device.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - another time alone counts as unchanged (Save correction asks); the fixture corrects nothing (Notice correcting is); another method alone counts as unchanged (Save correction asks); Cancel reports another name (each action only); a refused time does not block (Save correction asks). No JVM test reaches a composable of this module; A4, A5 and A6 are the proof of the layout.
doc_sync: None after merge.
---

# T2-NOTICE-CORRECTION-FORM

## Deliverable
On a recorded notice, `Correct delivery` opens the delivery form in place. The user changes the method or the time and saves.
The screen then shows the new values under the status, and the replaced record in a line below the actions.

## Why
Issue #746. Question to the owner, 2026-12-23: "The first record is final, and the form does not say so. Do you want a warning, or a way to correct the record?" The owner chose a way to correct.

## The screen
| State | From top to bottom |
|---|---|
| Recorded | Status and `Delivery: {method}, {time}`; compliance result; `Done`; `Correct delivery`; earlier records; notice preview |
| Correcting | Status and the recorded delivery; compliance result; heading `Correct delivery`; `The earlier record stays with this notice.`; three method rows; delivery time field; the line that names what is missing; `Save correction`; `Cancel`; earlier records; notice preview |
| Saved | As Recorded, with the new values and one more earlier record |

## Design notes
- No dialog: a correction erases nothing, and the user can correct again. `context/DESIGN.md:1746` lists the four uses of the confirmation dialog, and this is none of them.
- The form states before the save that the earlier record stays. That is the one fact the user needs there.
- `Correct delivery` is tonal. `Done`, or `Review inspection time` on a fail, stays the one filled action (`context/DESIGN.md:1721`).
- The screen passes DeliveryForm a copy of the state with the entered values. The first form and its callbacks do not change.
- The first form still opens its pickers at now, as T2-NOTICE-DELIVERY-PICKER says. A correction is most often a small change, so its pickers open at the time it holds.
- While the save runs, the button reads `Recording…`, as the first form does. `Cancel` is then disabled.

## For the state holder (issue 656)
- `onCorrectDelivery` sets `correction` to the recorded method and time. `onCancelCorrection` and the system Back set it to null and clear `deliveryTimeError`.
- While `correction` is not null, `onDeliveryMethodChange` and `onDeliveryTimeChange` change `correction` only.
- `Recorded` and `AlreadyRecorded` set `correction` to null, and the method, the time, the check result and `earlierDeliveries` from the returned record.
- `Rejected` keeps `correction` and sets `deliveryTimeError`. A new time clears the error, or `Save correction` would stay disabled.
- That card needs a test for each of these points, with the sequence: refused, new time, saved.
- It also needs a public read in `NoticeService`, so that a reopened notice and the list show the newest correction.

## Device check (A6)
Run steps 1 to 5 of section Device check of T2-NOTICE-CORRECTED-RESULT with this flow:

```powershell
Tap 'Notice recorded'; Row 'recorded' 'has:Last event: Opened Notice recorded', 'above:Review inspection time|Done', 'above:Done|Correct delivery', 'above:Correct delivery|Notice preview', 'seen:Correct delivery', 'no:Save correction'
Tap 'Correct delivery'; Row 'open' 'has:Last event: Correct delivery'
Tap 'Back'; Tap 'Notice correcting'; Row 'correcting' 'has:Last event: Opened Notice correcting', 'above:Delivery: Email, 22 Dec 2026, 10:00|Compliance check: Fail', 'above:Correct delivery|The earlier record stays with this notice.', 'above:Delivery time|Save correction', 'above:Save correction|Cancel', 'no:Done', 'no:Review inspection time', 'no:Change the method or the time.'
Tap 'Save correction'; Row 'save' 'has:Last event: Save correction LETTER 2026-12-21T21:00:00Z'
Tap 'Cancel'; Row 'cancel' 'has:Last event: Cancel'
Tap 'Delivery time'; Row 'picker' 'has:Next'
```

Look at `picker.png`: the date picker shows 22 Dec 2026, the date of the correction. The fixture clock shows the same date, so A4 is the proof of R6.
The drafter ran no emulator, so this flow is untested on a device. The lane may correct a step, a scroll or a coordinate. It does not drop a row.

## Order
- T2-NOTICE-UI-VERIFY covers `NoticeScreens.kt` and `NoticeVerification.kt` with a Sync commit. It depends on this card. IF it merged first, THEN the lane stops before ship and asks the owner.
- T5-CLEAR-CONTACT-FIXTURE (todo) changes the same expected index in `NoticeScrollVerificationTest.kt`. The later card adds its name to the list that is then on master.

## Drafting evidence
Runs of 2026-12-23 in a scratch worktree on 04b0f735, with the prototypes of the earlier cards applied. The `dod_command` ran through cmd.exe.
- RED, the tests of this card on its base: exit 1 after 29 s, Unresolved reference 'NoticeCorrectionUi', 'correctionBlocker', 'onCancelCorrection', 'onSaveCorrection'.
- GREEN, the prototype: exit 0 after 29 s.
- Mutants: 5 of 5 failed their named test.

## Size estimate
A prototype on the prototypes of the cards before this one changes 94 lines by `git diff --numstat`, added/deleted: `NoticeVerification.kt` 9/0, `NoticeScreens.kt` 42/17, `NoticeBlockerTest.kt` 11/0, `NoticeScrollVerificationTest.kt` 1/1, `NoticeVerificationTest.kt` 12/1.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.

## Attempt evidence
Base: adb2d6c0. Tests: 7e4b9113 and 1e4a64f8. Code: fae6d321. Size: 98 changed lines by `git diff --numstat` (79 added, 19 deleted), the card file not counted. A later commit changes only this card file.
1e4a64f8 adds one assertion: with a time error, unchanged values also give `Correct the delivery time.`

| Item | Proof | Result |
|---|---|---|
| A1 | NoticeBlockerTest, `Save correction asks for a changed method or time, then a corrected time` | pass |
| A2 | NoticeVerificationTest, `Notice correcting is Notice recorded with another method in the open form`; NoticeScrollVerificationTest, the test of the host index | pass |
| A3 | NoticeVerificationTest, `each action only reports its name, ...` | pass |
| A4 | `NoticeComposeScreen`, `DeliveryForm`, `DeliveryTimeField` and `DeliveryTimePicker` in the diff | reviewer-verified |
| A5 | `DeliveryForm` in the diff: one `enabled` expression for both uses | reviewer-verified |
| A6 | Driver run on the candidate APK, table below | exit 0, every row Met |
| A7 | `dod_command` on 1e4a64f8, the test changes on the base | exit 1 at `:app:compileDebugUnitTestKotlin`; `NoticeBlockerTest.kt:34:20 Unresolved reference 'NoticeCorrectionUi'.` and `NoticeBlockerTest.kt:36:56 Unresolved reference 'correctionBlocker'.` |

GREEN: `dod_command` with `--rerun` on fae6d321 exits 0 with 18 tests, 0 failed, 0 skipped.

Behavioural RED: the tests of 1e4a64f8 ran against stubs. The stub blocker returns the text of its two inputs. The stub fixture stands before `Notice copied` and has no correction. The three stub actions report nothing. The `dod_command` exits 1 with 18 tests and 4 failures, each on an assertion:
- `Save correction asks for a changed method or time, then a corrected time`: expected `Change the method or the time.`, found the stub text.
- `Notice correcting is Notice recorded with another method in the open form`: the state without a correction.
- `the host index puts Notice scroll between the Schedule scenarios and the four Notice scenarios`: the wrong place of `Notice correcting`.
- `each action only reports its name, ...`: the three reports are missing.

Device: headless emulator, serial emulator-5580, API 35, font scale 1.0, density 420 with no override. APK of fae6d321, sha256 `d9ec658fc9b9d1b84a5ddcf55e366ecea3e8c56dd729ccd21e1854be99d68f8b`.

| Row | Checks | Result |
|---|---|---|
| recorded | the 6 checks of section Device check, all True | Met, recorded.png `e2f6918bfefcb245d323517c506c13169d4c7b5e730010117a8a211f14dabd3d` |
| open | the 1 check, True | Met, open.png `55ec385a875acd22c5ed506f19390538bbd1dfba4aed7dae039819102e77632b` |
| correcting | the 8 checks, all True | Met, correcting.png `8ca8c6ff1ff59958ff790e40bee0f45843952de07d3f08bcb0fa6c4560c93db7` |
| save | the 1 check, True | Met, save.png `173beabbf02854aff83ec53fec3235c2c7438fbf8af40cb03ea6b02a6eaa9a80` |
| cancel | the 1 check, True | Met, cancel.png `25e3c346ad6800bd77ab0261c7af39e210891b7bf9d5f945769c1879601f12b0` |
| picker | the 1 check, True | Met, picker.png `c3b6ae6f088b9a3b4d0a49b6dabe311c1c7898c18e0f400447ac9f098fb804e9` |
| video | 60.6 s, lasts to the `picker` tap at 53.4 s | Met, video.mp4 `5d231c91ca337e6f3d76d25992385d2d53618d2eeedd855893ab25d40ca61cdf` |
| exit code | | 0 |

The lane looked at all six pictures. In correcting.png, `Save correction` is the one filled action of the screen and `Cancel` is tonal. `Back` belongs to the debug host. picker.png shows 22 Dec 2026 as the selected date.
This was run 2, on the same APK as run 1. Run 1 ended with exit 1: `Cancel` lay below the visible part of the screen, so `above:Save correction|Cancel` was False and `Tap 'Cancel'` found no text.
Three steps were added to the flow, and no row or check was dropped:
- A scroll of about 250 px directly before the row `correcting`.
- `Mark 'picker'` before `Tap 'Delivery time'`. The driver needs a `Mark` before the last tap.
- At the start, a line that prints the font scale and the density and stops when one is not the default.

Not run on a device: the disabled `Save correction` with its two lines, the running save, the focus moves of R8, the time picker of a correction, the first delivery form, TalkBack and a large font. The diff is the proof of R8 and R9.

Mutants on fae6d321, all in one Gradle run. The unchanged copies passed. 9 of 9 failed their named test.
- `Save correction asks for a changed method or time, then a corrected time` fails on: another time alone counts as unchanged; another method alone counts as unchanged; a refused time does not block; unchanged values do not block; the line for unchanged values comes before the time error.
- `Notice correcting is Notice recorded with another method in the open form` fails on: the fixture corrects nothing.
- `each action only reports its name, ...` fails on: Cancel reports another name; Save correction reports no time; Correct delivery reports nothing.

Guard sweep:
- `correctionBlocker`: the time error and the two comparisons. Each loosened form is a mutant above and fails its test.
- The conditions on an open correction in the composables: no JVM test reaches them, so no loosened form was run. The rows `recorded` and `correcting` check that the two sets of actions exclude each other. The diff is the proof of the others.
