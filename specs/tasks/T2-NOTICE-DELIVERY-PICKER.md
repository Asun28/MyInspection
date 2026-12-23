---
id: T2-NOTICE-DELIVERY-PICKER
title: The delivery time of a notice is chosen in a date picker and then a time picker, and the form passes it on as an instant
status: todo
depends_on: [T2-NOTICE-TOUCH-SIZE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/notice/NoticeScreens.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/notice/NoticeBlockerTest.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/NoticeVerification.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeVerificationTest.kt
  - specs/tasks/T2-NOTICE-DELIVERY-PICKER.md
plan_ref: plans/notice-follow-ups.md
requirements:
  - R1. The delivery form shall hold the delivery time as an Instant or as nothing, and onDeliveryTimeChange and onRecordDelivery shall pass an Instant.
  - R2. WHEN the user activates the delivery time field by touch, by the Enter key or by a screen reader, the form shall open a date picker, and after Next a time picker.
  - R3. WHEN the pickers open, they shall start at the current date and time in the zone of the clock, which is Pacific/Auckland by default.
  - R4. WHEN the user sets the time, the form shall report deliveryInstant of the two choices once. WHEN the user cancels either picker, the form shall report nothing.
  - R5. The delivery time field shall take no typed text, and neither picker shall offer its typed input mode.
  - R6. The field shall show the delivery time with deliveryTimeText, and shall be one control with the role button that states its label, its value and its helper or error.
  - R7. WHILE a delivery is being recorded, the delivery time field shall open no picker.
forbid:
  - A change under android/core/, to a frozen path, to context/DESIGN.md or to a control of T2-NOTICE-TOUCH-SIZE
  - A new dependency or version
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK committed or written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The code that calls NoticeService.recordDelivery and maps its refusal to deliveryTimeError. No page opens this form yet (issue 656)."
  - "A picker that hides a future date or a time before the notice. NoticeService.recordDelivery refuses both, and the field shows deliveryTimeError."
  - "Seconds. The pickers give whole minutes. When the picked minute starts before generatedAt, core refuses it as BEFORE_GENERATION, and the user picks the next minute."
  - "The picker icon that the date-time-field contract names. The app has no icon asset yet."
  - "A shared date-time-field for the inspection setup and import pages. The card of the second page that needs one extracts it."
acceptance:
  - "A1 [R1] NoticeVerificationTest - onDeliveryTimeChange reports the Instant it gets, onRecordDelivery takes an Instant, and Notice copied starts with no delivery time (dod)."
  - "A2 [R1] NoticeBlockerTest - a missing delivery time gives Add the delivery time, and a chosen one gives no line (dod)."
  - "A3 [R4] NoticeDeliveryTimeTest passes unchanged in the same Gradle run, and NoticeScreens.kt gives deliveryInstant the date and the time of the two pickers and the zone of the clock (dod, and reviewer-verified against the diff)."
  - "A4 [R2][R3][R4][R5] Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0. The pickers open from the field, a cancel in either picker leaves Last event unchanged, mInputShown is false in both, and the two confirms report 2026-12-21T21:00:00Z (reviewer-verified against the diff)."
  - "A5 [R5] The field is readOnly, the date picker sets showModeToggle = false, and the time picker is the dial TimePicker with no mode button (reviewer-verified against the diff)."
  - "A6 [R2][R6][R7] One clickable with Role.Button covers the field and is disabled while a delivery is being recorded. The field below it has no focus and no semantics of its own. The visible value and the text of the clickable both hold deliveryTimeText of the delivery time and clock.zone. The clickable also states label, helper and error (reviewer-verified against the diff)."
  - "A7 [R4] Set delivery time calls onPick once. Both Cancel buttons and the dismiss request of both dialogs call onDismiss only (reviewer-verified against the diff)."
  - "A8 RED first - with the test changes on the base of this card, the DoD exits 1 at :app:compileDebugUnitTestKotlin with an argument type mismatch for Instant. Attempt evidence holds the exit code and the first error line."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.notice.NoticeDeliveryTimeTest" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.notice.NoticeBlockerTest" --tests "nz.myinspection.app.verification.NoticeVerificationTest" --tests "nz.myinspection.app.verification.NoticeScrollVerificationTest"
dod_exit: 0
dod_assert: The main and debug sources of :app compile, and every test of the four named classes passes. The form state and both callbacks hold an Instant, and a missing time still blocks Record delivery. It runs no device.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - a missing time does not block (A2); the fixture reports the time without its value, and Notice copied starts with a time (A1, two mutants). No JVM test reaches the composables of this card; A4 is their proof on the emulator.
doc_sync: None after merge. The registration commit adds the three cards of issue 707 to plans/notice-follow-ups.md.
---

# T2-NOTICE-DELIVERY-PICKER

## Deliverable
The user chooses the delivery time in two pickers and types nothing (issue #707, option A, item 2).
- Changed: the delivery time field of `NoticeScreens.kt`, the type of `deliveryTime`, `onDeliveryTimeChange` and `onRecordDelivery`, and a `clock` parameter of `NoticeComposeScreen`.
- New in the same file: the private composables `DeliveryTimeField` and `DeliveryTimePicker`.

This is card 3 of 3 for issue #707. It uses `deliveryInstant` and `deliveryTimeText` of T2-NOTICE-MISSING-INPUT.

## Why
Issue #707, fact 1.
- The field is an editable text field with the helper `Use local date and time`. It names no format, and no code parses the text.
- `context/DESIGN.md:1779`, `date-time-field`: "Read-only text launches the Android/Material picker", with "Role `button`, not editable text".
- `NoticeService.recordDelivery` takes an `Instant`.

## Design notes
- The pickers are `DatePickerDialog` and `TimePickerDialog` of the pinned Material 3 1.4.0. They need `@OptIn(ExperimentalMaterial3Api::class)` and no new dependency.
- A read-only text field takes the tap itself and opens nothing on Enter or on a screen reader action. So one transparent `clickable` lies over it and does all three.
- The field below gives up its focus and its semantics, so a keyboard and a screen reader find one control.
- `showModeToggle = false` and the dial `TimePicker` leave no text input, so no keyboard opens.
- The time picker follows the 12 or 24 hour setting of the phone. The field always shows `HH:mm`, as issue #707 asks.
- Both pickers start at now each time they open, also when a time is already chosen, as issue #707 asks.
- `clock` holds the instant and the zone in one value. Its default is the system clock in Pacific/Auckland, the default zone of `NoticeService`. The fixture passes a fixed clock.
- `rememberSaveable` keeps an open picker and the chosen date through a rotation.
- Daylight saving: `deliveryInstant` moves a skipped time one hour later, and the field then shows the moved time.

## Device check (A4)
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
2. Build the candidate debug APK: `cmd /c android\gradlew.bat -p android --offline --no-daemon -q :app:assembleDebug`.
3. Write the flow below to `flow.ps1` in a new directory outside every worktree. It is not committed.
4. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow <flow.ps1>`.
5. Look at the screenshots of both pickers. Record in Attempt evidence the serial, API level, APK sha256, each output row and the exit code.

```powershell
# Device check of T2-NOTICE-DELIVERY-PICKER. The fixture clock is 22 Dec 2026, 10:00 in Auckland.
function NoKeyboard([string]$id) { $v = ([regex]::Matches("$(Dev shell dumpsys input_method)", 'mInputShown=\w+').Value | Sort-Object -Unique) -join ','; $ok = $v -eq 'mInputShown=false'; if (-not $ok) { $script:bad++ }; "| $id | no keyboard | '$v' | $(if ($ok) { 'Met' } elseif ($v -match 'true') { 'Not Met' } else { 'Unverified' }) |" }
Tap 'Notice copied'; Dev shell input motionevent DOWN 540 2200; Dev shell input motionevent MOVE 540 600; Dev shell input motionevent UP 540 600; Start-Sleep 2
Row 'copied' 'has:Last event: Opened Notice copied', 'seen:Delivery time. Choose when you sent it'
Tap 'Delivery time'; Row 'date' 'has:Next', 'has:Cancel'; NoKeyboard 'date-keyboard'
Tap 'Cancel'; Row 'cancelled' 'has:Last event: Opened Notice copied', 'no:Next'
Tap 'Delivery time'; Tap 'Next'; Row 'time' 'has:Set delivery time', 'no:Next'; NoKeyboard 'time-keyboard'
Tap 'Cancel'; Row 'time-cancelled' 'has:Last event: Opened Notice copied', 'no:Set delivery time'
Tap 'Delivery time'; Tap 'Next'
Mark 'picked'; Tap 'Set delivery time'; Row 'picked' 'has:Last event: Delivery time 2026-12-21T21:00:00Z', 'no:Set delivery time'
```

The drafter ran no emulator, so this flow is untested. The lane may correct a step, a text or a coordinate of the flow. It does not drop a row.
The state of the fixture is fixed, so the field stays empty after a pick. The line `Last event:` shows the instant.

## Order
- T2-NOTICE-UI-VERIFY (todo) covers `NoticeScreens.kt` and `NoticeVerification.kt` with a Sync commit. This card merges before it. IF it merged first, THEN the lane stops before ship and asks the owner.
- `NoticeScrollVerification.kt` of T2-NOTICE-SCROLL-FIXTURE calls `NoticeComposeScreen` with two arguments. The default of `clock` keeps that call valid.
- T2-CAPTURE-UI (todo) lists `feature/`. The two cards do not run in parallel.

## Size estimate
A prototype on the prototype of T2-NOTICE-TOUCH-SIZE changes 118 lines by `git diff --numstat`.
Added/deleted: `NoticeVerification.kt` 4/2, `NoticeScreens.kt` 82/16, `NoticeBlockerTest.kt` 3/2, `NoticeVerificationTest.kt` 6/3.
The budget of 120 is the stop limit of issue #707. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the four classes passes.

## Attempt evidence
Base: 637da3fd. Tests: 1f5ae471. Code: 61f41983. Size: 120 changed lines by `git diff --numstat` (95 added, 25 deleted). A later commit changes only this card file. The `date-time-field` row of `context/DESIGN.md` is now line 1783.

| Item | Proof | Result |
|---|---|---|
| A1, A2 | `dod_command` on the code of 61f41983, with `--rerun` on both test tasks | exit 0; NoticeBlockerTest 2, NoticeVerificationTest 6, NoticeScrollVerificationTest 2, NoticeDeliveryTimeTest 2, 0 failed, 0 skipped |
| A3 | Same run; `DeliveryTimePicker` calls `deliveryInstant(day, time.hour, time.minute, clock.zone)` | NoticeDeliveryTimeTest unchanged and passed |
| A4 | Driver run on the candidate APK, table below | exit 0, every row Met |
| A5 | `DeliveryTimeField`: `readOnly = true`; `DeliveryTimePicker`: `showModeToggle = false` and `TimePicker` with no mode button | reviewer-verified; `mInputShown=false` in both pickers |
| A6 | `DeliveryTimeField`: one `clickable` with `Role.Button` over the field; the field has `canFocus = false` and `clearAndSetSemantics {}` | reviewer-verified; rows `refused`, `recording` and `recording-tap` below |
| A7 | `DeliveryTimePicker`: `pick` calls `onPick` once; both Cancel buttons and both dismiss requests get `onDismiss` | reviewer-verified; Back, Escape and Cancel in the date picker, and Cancel in the time picker, left `Last event` unchanged |
| A8 | `dod_command` on 1f5ae471, the test changes on the base | exit 1 at `:app:compileDebugUnitTestKotlin`; `NoticeBlockerTest.kt:22:97 Argument type mismatch: actual type is 'Instant!', but 'String' was expected.` |

Device: headless AVD Pixel_6, serial emulator-5580, API 35. The flow is the one in section Device check, unchanged (sha256 `4b610f8c6b9d3e29605bcbbcae1574f8d81ece33cf1f368dee7fa74ea7d9022c`).
The base APK comes from 4d2fcfad. Its Notice files are equal to those of the base 637da3fd. After each run no process of the driver was left.

| Row | Base APK | Candidate APK |
|---|---|---|
| apk sha256 | `20499e83d180e8d7c6f554d5e36b3e1aaf943ba3130a4059dc4a09d4900a674c` | `ef8cf2afccda75059e7a6eef91712de38e8a7888f44d6e7ae22697888cce59d4` |
| copied | Not Met | Met, copied.png `ea088684c2151f3513fd980b285da9d3275550a01c3966517036f2eba5b88805` |
| date | Not Met, no picker opens | Met, date.png `dacf94fef106fa8717b82ea451ed0aa10f1275cd8b8ce48739910d88693c8053` |
| date-keyboard | Not Met, `mInputShown=true` | Met, `mInputShown=false` |
| cancelled | not reached: no text Cancel | Met, cancelled.png `a20f2482f1466dff11112eef73fac8839ed3b9f6e12b813e1ca10d33bf93d852` |
| time | not reached | Met, time.png `8cd2271b10ba043fd62cdfae7a3194422bf45dc1de468d9077f0db3a360b2579` |
| time-keyboard | not reached | Met, `mInputShown=false` |
| time-cancelled | not reached | Met, time-cancelled.png `611d9fd3d42b8eb2f6d2692f0963bc447309fbaee851668bce5d0ce5ef43c1c5` |
| picked | not reached | Met, `Last event: Delivery time 2026-12-21T21:00:00Z`, picked.png `74ad20a4a8d8aac40afdeacf1b2288e97f65b10a8291f62ba577b2cf5b10584b` |
| video | not checked | Met, 80.1 s, `9f349d296d13a0602545b035588638e8c55406440d81b18c8c5aee8750e3fc8a` |
| exit code | 1 | 0 |

Extra device runs, not asked for by A4:
- Keyboard, candidate APK, exit 0: Tab reaches the field as one stop, and Enter opens the date picker. After Back and after Escape the focus is on the field again.
- Rotation, candidate APK, exit 0: the date picker stays open in landscape, and the time picker stays open from landscape to portrait. The date picker scrolls, because a landscape phone is lower than a month.
- Probe APK `6212db9516c6aa3cbeee9214d3acda161a717c50e36254e97e99c6fbf33a67ba`, the candidate with two changed fixture states, exit 0. Refused time: the button text is `Delivery time. 22 Dec 2026, 10:00. Sent before the notice`. Recording: the button is disabled, and a tap opens no picker.
- Not run on a device: TalkBack itself, and the dismiss request of the time picker.

Mutants on the code of 61f41983, each with the whole `dod_command` and `--rerun`, each restored by SHA-256, each exit 1:
- M1, a missing time does not block: `NoticeBlockerTest.Record delivery asks for the method, then the time, then a corrected time`.
- M2, the fixture reports the time without its value: `NoticeVerificationTest.each action only reports its name, the delivery time adds its value, and Copy returns no notice`.
- M3, Notice copied starts with a time: `NoticeVerificationTest.Notice copied shows the delivery form with no method and no time`.

Guard sweep:
- `deliveryTime == null` in `recordDeliveryBlocker`: M1.
- `clickable(!state.isRecordingDelivery)`: a second probe APK with `clickable(true)`, sha256 `1b50c9802f7d60d9ea805243b6ed9d03936e5db52d8fdea3bbd435d26e0cf915`. The driver exits 2: row `recording-tap` is Not Met, because the date picker opens.
- `day != null` on Next, and `day == null` in `DeliveryTimePicker`: equivalent. The picker starts with a date, and a tap on a day only replaces it.
- The filter of empty parts in the button text: read from the code, not run. Without it the empty field would read `Delivery time. . Choose when you sent it`, and row `copied` would be Not Met.
