---
id: T2-NOTICE-DELIVERY-PICKER
title: The delivery time of a notice is chosen in a date picker and then a time picker, and the form passes it on as an instant
status: merged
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
