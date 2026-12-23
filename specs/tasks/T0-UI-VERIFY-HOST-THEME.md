---
id: T0-UI-VERIFY-HOST-THEME
title: The debug verification host draws the scenarios in FieldLedgerTheme, in light and in dark mode
status: todo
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

## Attempt evidence
Base: 37fed7cd. Code: c3c6196c. Size: 3 changed lines by `git diff --numstat` (2 added, 1 deleted). A later commit changes only this card file.

| Item | Proof | Result |
|---|---|---|
| A1 | `dod_command` with `--rerun` on c3c6196c | exit 0; `[DOD-PASS] the host draws in FieldLedgerTheme` |
| A2 | Same run. The code diff holds the theme call and its import | ScheduleVerificationTest 5, NoticeVerificationTest 6, NoticeScrollVerificationTest 2; 0 failed, 0 skipped |
| A3 | The four runs below on the candidate APK | each exit 0, every row Met |
| A4 | The table of the 24 screenshots below; the lane looked at each picture | stated for each |
| A5 | `dod_command` on the base 37fed7cd | exit 1; `[DOD-FAIL] the host does not draw its Surface in FieldLedgerTheme` |

Behavioural RED: the schedule set ran in dark mode on the APK of the base (sha256 `9130dba37560f5dc82d2ec504c825f6850976adb600eb4ca290c30ce074ed046`). It exits 2. The scenario rows are Met, and all 5 paper rows are Not Met: 254,247,255 in place of 15,21,19.

### The four runs
Device: headless AVD Pixel_6, serial emulator-5580, API 35. Candidate APK sha256 `7e0c2ddcea2c20f54f4f467f0175daf54b4f4220c4de18b28f0374c33a62b51f`.
Flow: the one of section Device check plus the three checks of `recorded` from T2-NOTICE-UI-VERIFY, because T2-NOTICE-RECORDED-RESULT is in the base: `above:Delivery: Email, 22 Dec 2026, 10:00|Compliance check: Fail`, `above:Review inspection time|Done` and `seen:Done`. No check is changed or dropped. sha256 `8af6b4d599a9e0a6a278a3e81c76e75b387f13e7c582ef3fd2c7228624039638`.
Nothing listened on 5037, 5580 or 5581 before the first run and after each run. No process of the driver was left.

| Run | Exit | mode | Scenario rows | paper rows | mode-restored | Bars (left, top, right, bottom) | video |
|---|---|---|---|---|---|---|---|
| schedule-light | 0 | Night mode: no, Met | 5 of 5 Met | 5 of 5 Met, each 247,249,247 | Night mode: no, Met | 0,0,1080,128 0,2337,1080,2400 | Met, `10cc2fd796261f68ec6816c5aea26e08c414b0b9e3e3f3d2720fe5ef20703403` |
| schedule-dark | 0 | Night mode: yes, Met | 5 of 5 Met | 5 of 5 Met, each 15,21,19 | Night mode: no, Met | 0,0,1080,128 0,2337,1080,2400 | Met, `38cb56a35280c893f2664ce4eabef1196d3bf5bd74834f98a191dc8a4c3a3738` |
| notice-light | 0 | Night mode: no, Met | 7 of 7 Met | 7 of 7 Met, each 247,249,247 | Night mode: no, Met | 0,0,1080,128 0,2337,1080,2400 | Met, `ad732668e503c142c27c64ec4ddc8bc1b34974cf183a88a2e281feb6e84d8901` |
| notice-dark | 0 | Night mode: yes, Met | 7 of 7 Met | 7 of 7 Met, each 15,21,19 | Night mode: no, Met | 0,0,1080,63 0,2337,1080,2400 | Met, `fcef9786ec3f071010025ef8993f43c631f32d420b56b83adf6a522770e12c5d` |

The emulator reported a status bar of 63 px in notice-dark and of 128 px in the other runs. The driver reads the bars in each run, and the content of notice-dark starts 65 px higher. With 128 px the same screens pass in notice-light.

### The 24 screenshots
"Status bar only": the clock and the icons of the system status bar are white on the light paper, so nobody can read them. Each text of the host and of the app screen is readable. The words on a disabled button are pale by design (`disabledContentOpacity` 0.38 in `context/DESIGN.md`).

| Screenshot | Row | sha256 | Text cut off | Text covered | Text unreadable |
|---|---|---|---|---|---|
| schedule-light/host.png | Met | `b38ad1196f333d0f0d30ec34e0abc774b5d21a0418a7a7b3dcc0c952c5d3ef7d` | `Host row 16` is cut by the lower edge of the scroll area. A scroll shows it. | No | Status bar only |
| schedule-light/list.png | Met | `6de77a798a4d5b6e40f5e7711fefefa4d5f2e2fcc70be6baf64f97ba93c512b3` | None | No | Status bar only |
| schedule-light/empty.png | Met | `6259daddee48272131bbd55f119da3a059759f8bf5c9c0f2fba042ed73c18681` | None | No | Status bar only |
| schedule-light/permission.png | Met | `8fe1a473b7cdccd06b1622d1bab3e6dc524901ec0ac4eea486396911196ec979` | None; the first sentence wraps to two lines | No | Status bar only |
| schedule-light/retry-1.png | Met | `288bc1f214ae3b5b341cb12c5218557a08c518e89240f8fcffa80ea187e8c736` | None | No | Status bar only |
| schedule-dark/host.png | Met | `8651ad1dcd1774e95629a3c0bb1827cef4e16ce0e5c477403e31f8bdd5998649` | `Host row 16` is cut by the lower edge of the scroll area. A scroll shows it. | No | No |
| schedule-dark/list.png | Met | `e68e6e13e8ffc2fe9333d7f9c0afb18d6f33d23e8531a1f4663f120bfc88780d` | None | No | No |
| schedule-dark/empty.png | Met | `66cf999b870a256436bf051e278e1a057142a53e5e07c9a7f85866850c58602a` | None | No | No |
| schedule-dark/permission.png | Met | `a4b85181780875b3d6df2b0a43072e02f651fcee50e437d66daf1ff04018b8b8` | None; the first sentence wraps to two lines | No | No |
| schedule-dark/retry-1.png | Met | `02b5771b464e8e2ab2bf2d6c3652da014f66edd1e46ad405115c548be7b6a725` | None | No | No |
| notice-light/scroll.png | Met | `8de08043fac3ec613a995724356bb1ca487c592f637b4eff55a588303472e17a` | The Chinese line of the fifth reason is cut by the lower edge of the scroll area. A scroll shows it. | No | Status bar only |
| notice-light/center.png | Met | `e9d01640f7828a3449e65fea5615a30bd05dcb827a2c5c21967da9d4e653158c` | None | No | Status bar only |
| notice-light/copied.png | Met | `27adebcd433ef7896b180a6cd3acf32ebc92aa5597e029f76856ff923e48eef9` | The title `Copy boundary acknowledged` is cut by the upper edge of the scroll area, because the flow swipes. | No | Status bar only |
| notice-light/blocked.png | Met | `433faec6dda3b6d61e6351e5f860f6743ece25355057530ea0e3026655d90d07` | None; the entered time wraps before `16:00.` | No | Status bar only |
| notice-light/two.png | Met | `958cfaea9d41c0b83a8544d5e504c306d6bdaef4257480ce7ae45f67cc206b33` | None; the entered time wraps before `20:00.` | No | Status bar only |
| notice-light/valid.png | Met | `ec4b01f1065e4577e7b411d900eae827428492d382d17521c567346928f0a711` | None | No | Status bar only |
| notice-light/recorded.png | Met | `3abf8dea55cdfa9148bbee6049e5d3d6bf80dbc215c3269baa416404a1f9ea5d` | No line is cut. The copy boundary panel goes on below the lower edge of the scroll area, and a scroll shows the rest. | No | Status bar only |
| notice-dark/scroll.png | Met | `05ce204e9469101c74f84dc014bbace164782f24b74c1eed0449417fd331ff33` | The Chinese line of the fifth reason is cut by the lower edge of the scroll area. A scroll shows it. | No | No |
| notice-dark/center.png | Met | `8f0f7cc959f66ddc98f112533578163b3ec5576edc4c80f464d897b6b12405cb` | None | No | No |
| notice-dark/copied.png | Met | `def91b5b2e62f139ed985b080f61ef26c055af176209367d25b3fbcd9b425b4b` | None | No | No |
| notice-dark/blocked.png | Met | `6830e84b3e6b11418bba2f95f6feecf32367885af28bc89896265da518d48a72` | None; the entered time wraps before `16:00.` | No | No |
| notice-dark/two.png | Met | `7a607184b244695538fa4b2ecfd14d8d372b81cb79690a368d87d950a333639f` | None; the entered time wraps before `20:00.` | No | No |
| notice-dark/valid.png | Met | `c230710a187e729bbb46c1f8b718e45199e26bcef6848fddc4e5a760e4507456` | None | No | No |
| notice-dark/recorded.png | Met | `7fbf93f3ff6203339f9839b92f0d2e29cbe5d52e01db74904765e81a2fa5220a` | No line is cut. The copy boundary panel goes on below the lower edge of the scroll area, and a scroll shows the rest. | No | No |

### Findings, not repaired here
- In light mode the host shows a white clock and white icons in the status bar. The old theme had the same fault. `MainActivity` calls `enableEdgeToEdge()`, and the host does not. This is a fault of the debug host. No light run of `MainActivity` was made here.
- The Schedule screen has no side margin and no space between two inspections, so the rows of three inspections read as one list of lines. This comes from the layout, not from the theme.

Mutants of the host file, each with the node check of the `dod_command`, which stops the command on exit 1. Each exits 1 with `the host does not draw its Surface in FieldLedgerTheme`: a bare `MaterialTheme` with the import kept; a `MaterialTheme` inside `FieldLedgerTheme`; `FieldLedgerTheme(isDark = false)`; the right line only in a comment. The unchanged file written the same way exits 0.

Guard sweep: the change adds no guard.
