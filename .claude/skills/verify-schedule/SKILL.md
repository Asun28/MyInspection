---
name: verify-schedule
description: >-
  Project verify skill for the Android Schedule screen (ScheduleScreen and SchedulePresenter), driven on an
  emulator through the debug UiVerificationActivity. Use when a card changes a covered file or asks for ui-verify on that screen.
---
# verify-schedule

## Coverage
Under `android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/`: every file. Under `android/core/src/main/kotlin/nz/myinspection/core/schedule/`: `SchedulePlanner.kt`, which holds the inspection types and the advice of a row.
Under `android/app/src/debug/`: `AndroidManifest.xml`, `kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt`, the host, and `ScheduleVerification.kt` beside it, the fixtures. Under `android/app/src/main/`: `AndroidManifest.xml` and `res/values/themes.xml`, which set the window theme of the host.
Under `scripts/`: `ui-verify-android.ps1`, the driver, and `ui-verify-schedule.ps1` and `ui-verify-schedule-banners.ps1`, the two flows.

Sync commit: `de98195ad2380e453d01a437dc1e60be02912dc3`

## Launch
As verify-main-screen, Launch: the same build command, and a new `$out` outside every worktree for each flow. The driver boots the emulator itself.

## Drive
Run the two flows one after the other, each with its own `$out` and a limit of at least 10 min:
`pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out $out -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow scripts\ui-verify-schedule.ps1`
`pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out $out -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow scripts\ui-verify-schedule-banners.ps1`
The same command with `-Flow scripts\ui-verify-camera.ps1` checks the longest message of the camera page on this host: on two screens, upright and sideways, at 100, 130 and 200 percent text. Its 12 cases are one run of about 15 min, so give it a limit of at least 25 min. The limit of 120 s below is for the videos of the two Schedule flows, not for this one. Look at its pictures too: a dump does not show what the fade hides.
Exit codes, checks, `Negative`, `Mark`, the device rules and the job: verify-main-screen, Drive. A video row of more than 120 s fails the check, like an Unverified one.

## Flows
Both start on the host index, whose line `Last event:` shows each report of a fixture.
1. `ui-verify-schedule.ps1`: open Schedule list, check the count above the three rows and the rows in order, tap two rows and check each route, Back, open Schedule empty, check its message above Add a property and tap it, then system Back. End state: the index. `negative` asserts Add a property above the message and must fail.
2. `ui-verify-schedule-banners.ps1`: open Schedule permission, check the blocked banner and Open notification settings above the rows, tap it, Back, open Schedule no retry, check its message above the rows and that no Retry shows, Back, open Schedule retry, check the failure banner and Retry above the rows, tap Retry, check one banner and the rows, tap a row, and tap Retry again. End state: Schedule retry with its rows and no failure banner. `negative` asserts the first row above the failure banner and must fail.
Look at each picture as well: the dump lists nodes that another view covers.

## Not covered
Production navigation to the Schedule screen with `SchedulePage.kt` and `ScheduleRead.kt` (verify-main-screen opens that page), the filter and loading states, real reminder registration, the system notification settings, API levels other than 35, and a physical phone.

## Cleanup
As verify-main-screen, Cleanup.
