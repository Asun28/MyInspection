---
id: T0-UI-VERIFY-HOST-THEME
title: The debug verification host draws the scenarios in FieldLedgerTheme, in light and in dark mode
status: merged
depends_on: [T0-UI-VERIFY-HOST, T2-LOOK2-THEME-WRAPPER]
parallelizable_with: []
allow_paths:
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt
  - specs/tasks/T0-UI-VERIFY-HOST-THEME.md
plan_ref: plans/schedule-notice-ui-verification.md
requirements:
  - R1. The debug host shall draw its content in FieldLedgerTheme, in the light or dark mode of the device.
  - R2. WHILE the device is in light or in dark mode, each present scenario shall pass its row of section Device check.
  - R3. The index, the scenarios, their fixtures and their reports shall stay as they are.
forbid:
  - A change to a scenario, a fixture, a test, the driver, or a file under android/app/src/main/ or android/core/
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK committed or written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "PlatformSpikeActivity, which shows no app screen"
  - "A repair of a screen that the new theme shows to be wrong. The lane reports it."
  - "A new run of the device checks of merged cards"
acceptance:
  - "A1 [R1] The DoD reads the host without its comments: setContent calls FieldLedgerTheme with no argument around Surface, and no call of MaterialTheme is left (dod)."
  - "A2 [R3] ScheduleVerificationTest, NoticeVerificationTest and NoticeScrollVerificationTest pass unchanged (dod). The candidate diff outside this card file holds only the theme call and its import, so the index, the scenarios, the fixtures and the text of each Last event report stay as they are (reviewer-verified against the diff)."
  - "A3 [R1][R2] Attempt evidence holds the four runs of section Device check on the candidate APK, each with exit 0. Each scenario row, each paper row and each mode row is Met (reviewer-verified against the diff)."
  - "A4 [R2] Attempt evidence states for each of the 24 screenshots whether a text is cut off, covered or unreadable (reviewer-verified against the diff)."
  - "A5 RED first - on the base the DoD exits 1 with [DOD-FAIL] the host does not draw its Surface in FieldLedgerTheme. Attempt evidence holds the exit code and the line."
dod_command: node -e "const fs=require('fs'),f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)},p='android/app/src/debug/kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt';const s=fs.readFileSync(p,'utf8').replace(/[/][*][^]*?[*][/]/g,' ').replace(/[/][/].*/g,' ').replace(/[^#-~]+/g,' ');if(!/setContent [{] FieldLedgerTheme [{] Surface[(]/.test(s))f('the host does not draw its Surface in FieldLedgerTheme');if(/MaterialTheme ?[({]/.test(s))f('the host still calls MaterialTheme');console.log('[DOD-PASS] the host draws in FieldLedgerTheme')" && cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.verification.NoticeScrollVerificationTest" --tests "nz.myinspection.app.verification.NoticeVerificationTest" --tests "nz.myinspection.app.verification.ScheduleVerificationTest"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] when the host calls FieldLedgerTheme directly around its Surface and calls MaterialTheme nowhere. Then the debug sources of :app compile, and the three verification test classes pass. It runs no device.
review_gate: codex {verdict:pass}
budget: 10
hygiene: Mutants, each must make the DoD exit 1 - a bare MaterialTheme with the new import kept; a MaterialTheme inside FieldLedgerTheme; FieldLedgerTheme(isDark = false); the right line only in a comment.
sweep: "git grep on 043542c2 for MaterialTheme under android/app/src/debug: UiVerificationActivity.kt and PlatformSpikeActivity.kt. Open cards with UiVerificationActivity.kt in allow_paths: T5-CLEAR-CONTACT-FIXTURE."
doc_sync: None after merge. The registration commit updates plans/schedule-notice-ui-verification.md and T5-CLEAR-CONTACT-FIXTURE.
---

# T0-UI-VERIFY-HOST-THEME

## Deliverable
The debug host shows each scenario in the look of the app, in both modes of the device.
In `UiVerificationActivity.kt`, `setContent` calls `FieldLedgerTheme` in place of `MaterialTheme`. This is one changed line and one import.

## Why
`MainActivity` draws in `FieldLedgerTheme`. The host draws in the default Material theme, which has other text sizes and colors and no dark mode.
The `MaterialTheme.typography` read of the host title stays. It then gives the app value.

## Device check (A3, A4)
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
2. Build the candidate debug APK: `cmd /c android\gradlew.bat -p android --offline --no-daemon -q :app:assembleDebug`.
3. Write the flow below to `flow.ps1` in a new directory outside every worktree. It is not committed.
4. Run it four times, one after the other: `foreach ($s in 'schedule', 'notice') { foreach ($m in 'light', 'dark') { $env:THEME_SET = $s; $env:THEME_MODE = $m; $null = New-Item -ItemType Directory "$dir\$s-$m"; pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out "$dir\$s-$m" -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow "$dir\flow.ps1"; "exit $LASTEXITCODE" } }`
5. Look at each screenshot. Record in Attempt evidence the serial, API level, APK sha256, each output row and the four exit codes.

The flow switches the mode with `adb shell cmd uimode night yes` and `no`, and reads it back. Android then creates the activity again on the index.
The emulator keeps this setting after a reboot. So the flow sets it to `no` in a `finally` block, also when a step or the first read-back fails.
IF the driver is killed during a dark run, THEN the lane starts a light run next, which sets it back.

```powershell
# Device check of T0-UI-VERIFY-HOST-THEME: one screen of each scenario in one mode. THEME_MODE is light or dark, THEME_SET is schedule or notice.
$night = if ($env:THEME_MODE -eq 'dark') { 'yes' } else { 'no' }; $want = if ($night -eq 'yes') { 15, 21, 19 } else { 247, 249, 247 }
Add-Type -AssemblyName System.Drawing
function Night([string]$id, [string]$v) { $null = Dev shell cmd uimode night $v; Start-Sleep 3; $o = "$(Dev shell cmd uimode night)".Trim(); $ok = $o -eq "Night mode: $v"; if (-not $ok) { $script:bad++ }; "| $id | Night mode: $v | $o | $(if ($ok) { 'Met' } else { 'Not Met' }) |" }
function Paper([string]$id) { $r = Rect (Find 'UI verification'); $b = [Drawing.Bitmap]::new("$Out\$id.png"); try { $c = $b.GetPixel($b.Width - 24, [int](($r[1] + $r[3]) / 2)) } finally { $b.Dispose() }; $got = $c.R, $c.G, $c.B; $ok = -not (0..2 | Where-Object { [Math]::Abs($got[$_] - $want[$_]) -gt 2 }); if (-not $ok) { $script:bad++ }; "| paper | $id.png beside the title is $($want -join ',') | $($got -join ',') | $(if ($ok) { 'Met' } else { 'Not Met' }) |" }
function Scene([string]$id, [string]$name, [string[]]$checks, [switch]$swipe) { Tap $name; if ($swipe) { Dev shell input motionevent DOWN 540 2200; Dev shell input motionevent MOVE 540 600; Dev shell input motionevent UP 540 600; Start-Sleep 2 }; Row $id $checks; Paper $id; Dev shell input keyevent 4; Start-Sleep 2 }
try { Night 'mode' $night
if ($env:THEME_SET -eq 'schedule') {
Scene 'host' 'Host check' 'has:Last event: Opened Host check', 'seen:Back', 'seen:Host row 1', 'no:Host check'
Scene 'list' 'Schedule list' 'has:Last event: Opened Schedule list', 'above:3 inspections listed|1 Sample Lane', 'above:1 Sample Lane|2 Example Road', 'above:2 Example Road|3 Test Street', 'seen:1 Sample Lane', 'seen:3 Test Street', 'has:27 December 2026', 'has:in 5 days'
Scene 'empty' 'Schedule empty' 'above:No inspections are scheduled yet|Add a property', 'seen:Add a property', 'no:1 Sample Lane'
Scene 'permission' 'Schedule permission' 'above:Reminders are turned off|Open notification settings', 'above:Open notification settings|1 Sample Lane', 'seen:Reminders are turned off', 'seen:1 Sample Lane', 'seen:3 Test Street'
Mark 'retry-1'; Scene 'retry-1' 'Schedule retry' 'has:Last event: Registration 1 failed', 'above:That reminder did not go through|Retry registering this reminder', 'above:Retry registering this reminder|1 Sample Lane', 'seen:1 Sample Lane'
} else {
Scene 'scroll' 'Notice scroll' 'has:Last event: Opened Notice scroll', 'has:Compliance check: Fail', 'no:Review inspection time'
Scene 'center' 'Notice center' 'has:Last event: Opened Notice center', 'seen:New notice'
Scene 'copied' 'Notice copied' 'has:Last event: Opened Notice copied', 'seen:Delivery time. Choose when you sent it' -swipe
Scene 'blocked' 'Notice blocked' 'has:Last event: Opened Notice blocked', 'above:The required notice period|Entered inspection time: 23 Dec 2026, 16:00.', 'above:Entered inspection time|First available date', 'above:First available date|Review inspection time', 'once:Entered inspection time', 'seen:Review inspection time'
Scene 'two' 'Notice two reasons' 'has:Last event: Opened Notice two reasons', 'above:The required notice period|The inspection is outside', 'above:The inspection is outside|Entered inspection time: 23 Dec 2026, 20:00.', 'above:Entered inspection time|Review inspection time', 'once:Entered inspection time', 'no:First available date'
Scene 'valid' 'Notice valid' 'has:Last event: Opened Notice valid', 'has:Compliance check: Pass', 'has:Notice preview', 'no:Entered inspection time', 'no:First available date', 'no:Review inspection time'
Mark 'recorded'; Scene 'recorded' 'Notice recorded' 'has:Last event: Opened Notice recorded', 'above:The required notice period|Review inspection time', 'seen:Review inspection time', 'no:Entered inspection time', 'no:First available date'
} } finally { Night 'mode-restored' 'no' }
```

- The Schedule rows of the merged fixture are `1 Sample Lane`, `2 Example Road` and `3 Test Street` (`ScheduleVerification.kt:61-63`). The flow uses these names. T4-SCHEDULE-UI-VERIFY still pins `1 Sample Street`, `2 Sample Street` and `3 Sample Street`; it needs an amendment before it runs, outside this card.
- With these names, the check lists are those of T0-UI-VERIFY-HOST, T4-SCHEDULE-UI-VERIFY, T2-NOTICE-SCROLL-FIXTURE, T2-NOTICE-DELIVERY-PICKER and T2-NOTICE-UI-VERIFY. `center` had none.
- `recorded` leaves out the delivery line and `Done`. IF T2-NOTICE-RECORDED-RESULT is in the base, THEN the lane adds its three checks from T2-NOTICE-UI-VERIFY.
- A `paper` row reads one pixel beside the host title. The default theme gives 254,247,255 there, so the row then fails in both modes.
- The drafter ran no emulator. The flow ran on stubs of the driver functions, and the `paper` check on a screenshot of the old theme, where it failed.
- The lane may correct a step, a coordinate or a wait. It does not change or drop a check. IF a check fails because the larger text moves a node off the screen, THEN the lane stops and reports: the pinned flow of the later verify card has the same problem.

## Order
- T2-NOTICE-RECORDED-RESULT runs now and shares no file with this card. Best: this card merges first, and that lane takes master before its device check. If its device check is done, it merges first and this card checks its screen in the new theme. It needs no second run.
- T5-CLEAR-CONTACT-FIXTURE edits `UiVerificationActivity.kt`. It runs after this card; the registration adds the `depends_on`.
- T4-SCHEDULE-UI-VERIFY depends on that card, and T2-NOTICE-UI-VERIFY on T4-SCHEDULE-UI-VERIFY. So both take their Sync commit after this card.
- One emulator check runs at a time.

## Size estimate
The prototype changes 3 lines by `git diff --numstat`, 2 added and 1 deleted.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.
