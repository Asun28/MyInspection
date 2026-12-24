---
id: T5-RETENTION-LARGE-TEXT
title: The retention page is one scrolling list, and the clear-contact dialog scrolls its title, field, messages and actions above the keyboard
status: todo
depends_on: [T5-CLEAR-CONTACT-RESULT, T5-CLEAR-CONTACT-FIXTURE, T0-UI-VERIFY-HOST-THEME]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/settings/retention/RetentionSettingsScreen.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/RetentionVerification.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/RetentionVerificationTest.kt
  - specs/tasks/T5-RETENTION-LARGE-TEXT.md
diagnosis:
  root_cause: "The page puts a fixed text above its list, and the dialog puts a text that does not scroll between a fixed title and fixed buttons. At 200% text these fixed parts can take the whole height, and the dialog does not say how it shares that height with the keyboard."
  same_class: "RetentionSettingsScreen holds the only AlertDialog of the app and the only text field in a dialog."
requirements:
  - R1. The retention page shall be one scrolling list that holds the title, the explanation, the empty text and the tenancy rows.
  - R2. WHILE the keyboard is open, the user shall be able to scroll the dialog title, the field, the mismatch message, the result message and both actions into view above the keyboard.
  - R3. The dialog shall keep its safeguards - the confirm is enabled only on the typed word, a tap outside does nothing, Back acts as Cancel, and a running clear cannot be dismissed.
  - R4. The debug scenario Retention clear shall show a tenancy label that wraps to several lines in the dialog title.
forbid:
  - A change to PurgeUiState, ClearContactConfirmation, core, a text of the screen, or context/DESIGN.md
  - A smaller or clamped text size, or a cut text
  - A new dependency
non_goals:
  - "The device check of the clear itself - the busy state, the rejection and a rotation. Its verify card is not registered"
  - "Landscape with the keyboard open"
  - "The heading and the focus order of the page: the card that wires the settings page"
acceptance:
  - "A1 [R1] The DoD reads the screen without its comments: one LazyColumn and no Column hold the page, and the page title and the empty text are inside that list (dod)."
  - "A2 [R2][R3] The DoD reads the dialog without its comments: the title, the field, the result message and both actions stand inside the scrolling content. The keyboard inset and the blocked tap outside are present. Back calls onDismiss and is blocked while busy. The confirm needs ui.confirmEnabled, and the field and Cancel are each blocked while busy (dod)."
  - "A3 [R3][R4] RetentionVerificationTest passes with the long label. PurgeUiStateTest and ClearContactConfirmationTest pass unchanged (dod)."
  - "A4 [R1][R3] The diff keeps the row button that opens the dialog, the saved word per tenancy, the mismatch text, the capitals keyboard, the confirm that sets attempted and calls onConfirm, and the announced result message (reviewer-verified against the diff)."
  - "A5 [R1][R2][R3][R4] Attempt evidence holds the runs of section Device check on the candidate APK at 1.0 and 2.0, each with exit 0 and each row Met, the rows video and restored included. No screenshot shows a cut text in the row that names it (reviewer-verified against the diff)."
  - "A6 [R1][R2] Attempt evidence holds the two before runs at 200% on the base APK, each with its rows as they came out (reviewer-verified against the diff)."
  - "A7 RED first - on the base the DoD exits 1 with [DOD-FAIL] the page is not one list that holds its title and its empty text. Attempt evidence holds the exit code and the line."
dod_command: node -e "const fs=require('fs'),f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)},p='android/app/src/main/kotlin/nz/myinspection/app/feature/settings/retention/RetentionSettingsScreen.kt';const s=fs.readFileSync(p,'utf8').replace(/[/][*][^]*?[*][/]/g,' ').replace(/[/][/].*/g,' ').replace(/ +/g,' ').split(String.fromCharCode(13)).join('').split(String.fromCharCode(10)).join(' ').replace(/ +/g,' '),a=(s.split('fun RetentionSettingsScreen(')[1]||'').split('private fun RetentionRow(')[0],d=s.split('private fun PurgeConfirmDialog(')[1]||'',l=a.indexOf('LazyColumn('),v=d.indexOf('.verticalScroll('),e=d.indexOf('confirmButton = {}');if(l<0||a.split('LazyColumn(').length!==2||/[^y]Column ?[({]/.test(a)||a.indexOf('Tenant contact retention')<l||a.indexOf('No tenancies on record.')<l)f('the page is not one list that holds its title and its empty text');for(const t of ['Clear contact info for','OutlinedTextField(','ui.message','onClick = onDismiss','onConfirm()']){const i=d.indexOf(t);if(v<0||i<v||i>e)f('outside the scrolling dialog content: '+t)}for(const t of ['Modifier.imePadding()','decorFitsSystemWindows = false','dismissOnClickOutside = false','dismissOnBackPress = !ui.busy','onDismissRequest = onDismiss','enabled = ui.confirmEnabled'])if(!d.includes(t))f('the dialog does not hold '+t);if(d.split('enabled = !ui.busy').length!==3)f('a running clear does not block both the field and Cancel');console.log('[DOD-PASS] one list holds the page, and the dialog scrolls its title, field and actions above the keyboard')" && cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.verification.RetentionVerificationTest" --tests "nz.myinspection.app.feature.settings.retention.PurgeUiStateTest" --tests "nz.myinspection.app.feature.settings.retention.ClearContactConfirmationTest"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] only when one list holds the page with its title and its empty text, the dialog scrolls its title, field, message and actions, and its keyboard inset and safeguards are present. Then the debug sources of :app compile and the three retention test classes pass. It runs no device.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must make the DoD exit 1 - the page title above the list; a column around the list; a dialog content that does not scroll; the actions in the fixed slot; no keyboard inset; the default inset handling of the window; a tap outside that closes the dialog; Back that closes a running clear; a confirm that ignores the typed word; the keyboard inset only in a comment; no empty text; a field or a Cancel that stays open while busy; a Back that does nothing
sweep: "git grep on 043542c2 for AlertDialog( and OutlinedTextField( under android/app/src/main. AlertDialog has one use. The other text fields stand on pages, not in a dialog. Open cards with RetentionSettingsScreen.kt or RetentionVerification.kt in allow_paths: T5-CLEAR-CONTACT-RESULT and T5-CLEAR-CONTACT-FIXTURE."
doc_sync: None after merge. context/DESIGN.md already asks for 200% text.
---

# T5-RETENTION-LARGE-TEXT

## Deliverable
At 200% text the user can reach every tenancy on the retention page and every part of the clear-contact dialog, also with the keyboard open.
- Changed: the page is one `LazyColumn`. The dialog puts its title and its two actions into the scrolling content and takes the keyboard inset itself.
- Changed: the debug label `Sample Tenant` becomes `Sample Tenant-Exampleton and Placeholder Partner-Longname`, in the fixture and in its test.
- Removed: the `title` and `dismissButton` slots of the `AlertDialog`. Its `confirmButton` slot stays empty, because the component requires it.

## Why
The issue holds the facts and the estimated heights. Both parts are readings of the code; no device ran.
`context/DESIGN.md:1982` asks that at 200% no required action or message is cut off.

## Design notes
- A fixed title and fixed buttons can fill the height above the keyboard alone: the label can take several lines, and at 200% the two buttons stand below each other. So nothing in the dialog is fixed.
- The component stays `AlertDialog`, as `context/DESIGN.md` names it for `confirmation-dialog`.
- `decorFitsSystemWindows = false` with `imePadding` gives the content the keyboard inset. With the default, Compose UI 1.11.4 leaves the soft input mode of the dialog window unspecified, and Android can shift the window instead of shrinking it.
- The title keeps the style and the color of the `AlertDialog` title and becomes a heading for TalkBack.
- The list rows and the texts do not change.

## Device check (A5, A6)
The scenario `Retention clear` of the debug host opens the screen. `wm density 480` gives the Pixel_6 emulator a screen of 360 x 800 dp.
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
2. Build two debug APKs with `cmd /c android\gradlew.bat -p android --offline --no-daemon -q :app:assembleDebug`: the candidate in the card worktree, and the base in a scratch worktree.
3. Write the flow below to `flow.ps1` in a new directory outside every worktree. It is not committed.
4. Before runs: `RET_SCALE` 2.0 with `RET_PART` screen, then dialog, on the base APK.
5. Candidate runs: `RET_SCALE` 1.0 and 2.0, each with `RET_PART` screen and dialog.
6. Each run: `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory> -Apk <apk> -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow <dir>\flow.ps1`.
7. Look at each screenshot. Record in Attempt evidence the serial, the API level, both APK sha256, each output row and the six exit codes. Remove the scratch worktree.

```powershell
# Device check of the retention screen at one text size. RET_SCALE is 1.0 or 2.0, RET_PART is screen or dialog. Pixel_6 at density 480 is 360 x 800 dp.
# dialog1 and dialog2 split the dialog when one run needs more time than the recorder has.
$scale = $env:RET_SCALE; $skip = @{ dialog1 = 'cancel', 'action', 'outside'; dialog2 = 'field', 'mismatch', 'title-again' }[$env:RET_PART]; $kept = "$PSScriptRoot\settings.txt"
function Settings { "$(Dev shell settings get system font_scale)".Trim(); "$(Dev shell settings get secure show_ime_with_hard_keyboard)".Trim(); [regex]::Match("$(Dev shell wm density)", 'Override density: (\d+)').Groups[1].Value }
function Restore { $f, $k, $d = @(Get-Content $kept); Dev shell $(if ($f -eq 'null') { 'settings delete system font_scale' } else { "settings put system font_scale $f" }); Dev shell $(if ($k -eq 'null') { 'settings delete secure show_ime_with_hard_keyboard' } else { "settings put secure show_ime_with_hard_keyboard $k" }); Dev shell "wm density $(if ($d) { $d } else { 'reset' })"; Start-Sleep 1; $now = @(Settings) -join ','; $ok = $now -eq "$f,$k,$d"; if ($ok) { Remove-Item $kept } else { $script:bad++ }; "| restored | text size, keyboard setting, density as before | $now, before $f,$k,$d | $(if ($ok) { 'Met' } else { 'Not Met' }) |" }
function Find([string]$t) { # the title of the dialog starts with the text of the action, so that text matches as a whole
  if ($t -eq 'action of sample-b') { $b = $script:ui.SelectSingleNode("//node[@text='Tenancy sample-b']"); return $script:ui.SelectNodes("//node[@text='Clear contact info']") | Where-Object { $b -and (Rect $_)[1] -ge (Rect $b)[3] } | Select-Object -First 1 }
  $x = XPathLiteral $t; $n = $script:ui.SelectSingleNode("//node[@text=$x]"); if ($n -or $t -eq 'Clear contact info') { $n } else { $script:ui.SelectSingleNode("//node[starts-with(@text,$x)]") } }
function Swipe([int]$from, [int]$to) { if ($sw.Elapsed.TotalSeconds -gt 165) { throw 'the time of the recorder is used up' }; Dev shell input swipe 540 $from 540 $to 600; Start-Sleep 1 }
function Reach([string]$t, [int]$from, [int]$to) { foreach ($n in 1..6) { Dump; if (Check "seen:$t") { return }; Swipe $from $to } }
function Ime { SysBars | Out-Null; $m = [regex]::Match("$(Dev shell dumpsys window)", 'InsetsSource id=\S+ type=ime frame=\[(\d+),(\d+)\]\[(\d+),(\d+)\] visible=true'); if ($m.Success) { $script:sys += , [int[]](1..4 | ForEach-Object { [int]$m.Groups[$_].Value }) }; $m.Success } # Covered then treats the keyboard as a bar
function View { $n = $script:ui.SelectSingleNode("//node[@scrollable='true' and @class!='android.widget.EditText']"); Rect $(if ($n) { $n } else { $script:ui.SelectSingleNode('//node') }) } # the visible part of the scrolling content, or the window when nothing scrolls
function Whole([string]$id, [string]$t, [string]$check = '', [int]$height = 0) { # the full text is in view above the open keyboard: inside the view, or as high as before the keyboard opened
  if ($id -in $skip) { return }
  foreach ($n in 1..6) { $open = Ime; Dump; $v = View; $x = Find $t; $r = if ($x) { Rect $x }
    $ok = $open -and $x -and -not (Covered $r) -and $(if ($height) { $r[3] - $r[1] -eq $height } else { $r[1] -gt $v[1] -and $r[3] -lt $v[3] }); if ($ok -or $n -eq 6) { break }
    $mid = [int](($v[1] + $v[3]) / 2); $step = [Math]::Min(160, [int](($v[3] - $v[1]) / 3)); if ($height -or ($x -and $r[1] -le $v[1])) { Swipe ($mid - $step) ($mid + $step) } else { Swipe ($mid + $step) ($mid - $step) } }
  if ($ok -and $check) { $ok = Check $check }; if (-not $ok) { $script:bad++ }; "| $id | keyboard open, whole text in view: $t $check | keyboard $open, text $($r -join ','), view $($v -join ',') | $id.png sha256 ``$(Shot $id)`` | $(if ($ok) { 'Met' } else { 'Not Met' }) |" }
if (-not (Test-Path $kept)) { Settings | Set-Content $kept }; "settings before: $((Get-Content $kept) -join ',')"
try {
Dev shell "settings put secure show_ime_with_hard_keyboard 1; wm density 480; settings put system font_scale $scale"; Start-Sleep 6; SysBars
$got = (Settings)[0]; if ($got -ne $scale) { $script:bad++ }; "| text size | font_scale $scale | $got | $(if ($got -eq $scale) { 'Met' } else { 'Not Met' }) |"
Reach 'Retention clear' 1900 700; Tap 'Retention clear'
if ($env:RET_PART -eq 'screen') {
Row 'top' 'has:Last event: Opened Retention clear', 'seen:Tenant contact retention', 'seen:Contact details can be cleared'
Reach 'Sample Tenant' 1800 900; Row 'first' 'seen:Sample Tenant'
Reach 'Tenancy sample-b' 1800 900; Row 'last' 'seen:Tenancy sample-b'
Swipe 1800 600; Swipe 1800 600; $last = 'seen:action of sample-b', 'on:action of sample-b'; if ($scale -eq '2.0') { $last += 'no:Tenant contact retention' }; Mark 'last-action'; Row 'last-action' $last # at 200% the whole page is one list, so its title has scrolled away
} else {
Reach 'Clear contact info' 1800 1200; Tap 'Clear contact info'; Row 'open' 'seen:Clear contact info for Sample Tenant'
$r = Rect (Find 'Clear contact info for Sample Tenant'); $h = $r[3] - $r[1]; $ok = $h -gt 192 -and $r[3] -lt (View)[3]; if (-not $ok) { $script:bad++ }; "| title | the whole title takes more than one line, 192 px at 200% | $h px | $(if ($ok) { 'Met' } else { 'Not Met' }) |"
Reach 'Type CLEAR to confirm.' 1500 1000; $r = Rect ($script:ui.SelectSingleNode("//node[@class='android.widget.EditText']")); Dev shell input tap ([int](($r[0] + $r[2]) / 2)) ([int](($r[1] + $r[3]) / 2)); Start-Sleep 3
Enter 'CLEX'
Whole 'field' 'CLEX'
Whole 'mismatch' 'The text does not match'
Whole 'cancel' 'Cancel' 'on:Cancel'
Whole 'action' 'Clear contact info' 'off:Clear contact info'
if ('outside' -notin $skip) { Dev shell input tap 20 300; Start-Sleep 1; Row 'outside' 'has:Clear contact info', 'no:Last event' } # the page behind the dialog shows the last event
Whole 'title-again' 'Clear contact info for Sample Tenant' '' $h
Reach 'Cancel' 1000 700; Mark 'closed'; Tap 'Cancel'; Row 'closed' 'no:Clear contact info for Sample Tenant', 'has:Last event: Opened Retention clear', 'no:Contact info cleared'
} } finally { Restore }
```

- A row that says "whole text in view" passes only while the keyboard is open. The text must lie inside the visible part of the scrolling content and above the keyboard. For the dialog title, its height must equal the height before the keyboard opened.
- The row `title` proves that the long title takes more than one line at each scale.
- The emulator keeps these settings after a reboot. The flow writes the values that it finds to `settings.txt` beside `flow.ps1`, restores them in `finally` and compares them (row `restored`).
- IF a run is killed, THEN the next run finds `settings.txt` and restores the values from it. The lane does not end the check while that file exists.
- The driver records 180 s. The flow stops with an error when a swipe starts after 165 s. The simulation counts about 121 s for the dialog part, with an assumed 2.5 s for each dump.
- IF the dialog part of the candidate needs more time, THEN the lane runs `RET_PART` dialog1 and dialog2 at that scale instead. Together they hold each row.
- The before runs record the defect on a device. The estimates expect `last-action` Not Met on the page, because the title stays. In the dialog they expect at least one of `field`, `mismatch`, `cancel`, `action` and `title-again` Not Met, or an error after a refused tap or 165 s.
- IF every row of the before run of the dialog is Met, THEN the lane records it, finishes the card and says in the PR that the dialog defect did not show at 360 x 800 dp on this API level.
- The drafter ran no emulator. The flow ran on a simulated device with the check functions of the driver. A scrolling page and dialog gave 0 bad rows at both scales. A fixed page title and a dialog that does not scroll gave Not Met rows. The settings came back in each case, also after a simulated kill.
- The lane may correct a step, a coordinate or a wait. It does not change or drop a check.
- IF the emulator shows that the inset handling leaves an action behind the keyboard, THEN the lane may change that handling within the budget, and it changes the DoD text only through an amendment.

## Order
- Not into T5-CLEAR-CONTACT-RESULT: its prototype has 117 of 120 lines. Not before it: it edits the same dialog and is ready.
- After T5-CLEAR-CONTACT-FIXTURE, whose scenario opens the screen for the device check.
- No verify skill covers these files, so no Sync commit changes. T4-SCHEDULE-UI-VERIFY covers `UiVerificationActivity.kt`, which this card does not touch.
- The long label keeps the prefix `Sample Tenant`, so a flow that searches for that prefix still finds the row.

## Size estimate
The prototype on the prototypes of T5-CLEAR-CONTACT-RESULT and T5-CLEAR-CONTACT-FIXTURE changes 71 lines by `git diff --numstat`: 65 in `RetentionSettingsScreen.kt`, 2 in `RetentionVerification.kt` and 4 in its test.
The budget of 120 is the owner's limit. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
- RED: the source check exited 1 on the prototypes of the two cards before this one, with `[DOD-FAIL] the page is not one list that holds its title and its empty text`.
- Green: the full DoD exited 0 on the prototype in 103 s, with 9 tests.
- All 14 mutants of `hygiene` made the source check exit 1. An unmutated file passed.
- The prototype stands on 043542c2 with the prototypes of T5-CLEAR-CONTACT-RESULT and T5-CLEAR-CONTACT-FIXTURE.
- No device and no emulator ran.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1, A2 | the `node` part of the DoD | [DOD-PASS]; each of the 14 mutants of `hygiene` exits 1 |
| A3 | RetentionVerificationTest (3, long label), PurgeUiStateTest (3) and ClearContactConfirmationTest (3), the last two unchanged | 9 tests pass, 0 failed |
| A4 | read in the diff: the row button, the saved word under the key of the tenancy, the mismatch text, the capitals keyboard, the confirm, the announced message | for the reviewer; on this base the variable that the confirm sets is `confirmed`, not `attempted` (T5-CLEAR-CONTACT-RESULT) |
| A5 | the candidate runs below | each exit 0, each row Met; I looked at the pictures and saw no cut text in the row that names it |
| A6 | the two before runs below | both exit 1 |
| A7 | the DoD on 753248d4, the base plus the test with the long label | exit 1, `[DOD-FAIL] the page is not one list that holds its title and its empty text` |

- RED of the label on 753248d4, run without the `node` part: `a clear of the named tenancy runs, then clears only its row` fails, expected `Sample Tenant-Exampleton and Placeholder Partner-Longname`, found `Sample Tenant`. 3 tests, 1 failed.
- DoD on 056c5370: exit 0, 9 tests, 0 failed, [DOD-PASS].
- Mutants: the `node` part reads only the source of the screen. So it ran alone on a changed copy for each mutant, without the Gradle part. The unchanged copy exits 0.
- Guards: this change adds no early return, bound or filter. The blocks of the dialog moved or stayed, and each has a mutant in `hygiene`.
- Changed lines by `git diff --numstat` without the card file: 69 of 120.

### Device check
Pixel_6 emulator, serial emulator-5580, API 35, density 480. Base APK sha256 `9b075d586bff6cb995be84461f69e4ac51767542a5ac6c8a35c9bf6b986669a6`, built from 753248d4, which changes only a unit test against master 19c392cb. Candidate APK sha256 `a470984b6be6cdc539f8196100a01d254449641e8aee7c43a4341463a656bca2`, built from 056c5370.

Three steps of the flow were corrected. No check was dropped or loosened.
1. Reading of the keyboard. API 35 prints `visibleFrame=` between `frame=` and `visible=true`, so the flow never saw the open keyboard. The first candidate run at 1.0 gave `keyboard False` on four rows while its picture shows the keyboard. The pattern now accepts that field: `type=ime frame=(?:\S+ visibleFrame=)?\[...`. With the keyboard closed the device prints `visible=false`, and the pattern does not match.
2. At 200% the field was below the edge when `Type CLEAR to confirm.` came into view, and the first run stopped there. The flow now scrolls on until the field is in the dump.
3. At 200% `title-again` stopped 268 px below the top after its 5 swipes (Not Met in the first run of dialog1). The flow now swipes twice before that check.

The two before runs and both screen runs used the flow of the card. The 1.0 dialog run and dialog2 used corrections 1 and 2, and dialog1 used all three. Final flow sha256 `cfd5c50bc506ee1f630f39c8f382d454d470dd3ff41c6f42b6126ab33af8b6b1`. At 200% the dialog ran as dialog1 and dialog2.

**Before, base APK, 2.0, screen**: exit 1, ended 2026-12-24 04:33:34Z.

| Row | Check | Observed | Screenshot | Result |
|---|---|---|---|---|
| text size | font_scale 2.0 | 2.0 |  | Met |
| top | has:Last event: Opened Retention clear, seen:Tenant contact retention, seen:Contact details can be cleared | has:Last event: Opened Retention clear=True, seen:Tenant contact retention=True, seen:Contact details can be cleared=True | top.png sha256 `33a253234c1a37dd15d690b1886dbf867138fe5100f011ddac8570279ad36eac` | Met |
| first | seen:Sample Tenant | seen:Sample Tenant=False | first.png sha256 `3305951014174f7fbacb2f50a4b0da382ada53bd13a61702b887038610032d8f` | Not Met |
| last | seen:Tenancy sample-b | seen:Tenancy sample-b=False | last.png sha256 `a765b41fe693a6b3da47435405f8bae6a183d38fa08c0b1019c1fa19dcfeaea8` | Not Met |
| restored | text size, keyboard setting, density as before | 1.0,1,, before 1.0,1, |  | Met |
| (driver) | driver failed: no text action of sample-b (line 10) |  |  | Not Met |

The explanation fills the page and nothing scrolls, so no tenancy can be reached.

**Before, base APK, 2.0, dialog**: exit 1, ended 2026-12-24 04:36:08Z.

| Row | Check | Observed | Screenshot | Result |
|---|---|---|---|---|
| text size | font_scale 2.0 | 2.0 |  | Met |
| restored | text size, keyboard setting, density as before | 1.0,1,, before 1.0,1, |  | Met |
| (driver) | driver failed: no text Clear contact info (line 10) |  |  | Not Met |

The button that opens the dialog cannot be reached at 200%, so this run says nothing about the dialog. An extra run, which the card does not ask for, opened the dialog at 1.0 and then set the text size to 2.0.

**Extra, base APK, dialog opened at 1.0 and grown to 2.0**: exit 1, ended 2026-12-24 05:06:53Z.

| Row | Check | Observed | Screenshot | Result |
|---|---|---|---|---|
| text size | font_scale 2.0 | 2.0 |  | Met |
| open | seen:Clear contact info for Sample Tenant | seen:Clear contact info for Sample Tenant=True | open.png sha256 `9e46763a43faf37cdb3f252b88744e718833f3762c009b210cde0198b9f273be` | Met |
| title | the whole title takes more than one line, 192 px at 200% | 399 px |  | Met |
| field | keyboard open, whole text in view: CLEX  | keyboard True, text 132,1406,948,1550, view 60,0,1020,1999 | field.png sha256 `a8400b77515e318c3edddad701c5054ecfa4f88bf35be438d67434e15937493a` | Not Met |
| mismatch | keyboard open, whole text in view: The text does not match  | keyboard True, text , view 60,0,1020,1999 | mismatch.png sha256 `913c2cd2e61590ac23fe4cc8903484c5cde5265e5fa346d4e633b27ff3f42ca2` | Not Met |
| cancel | keyboard open, whole text in view: Cancel on:Cancel | keyboard True, text 654,1787,912,1903, view 60,0,1020,1999 | cancel.png sha256 `c22c9ef608fcd21222810dfe95c67e847921be36a5934eebb4a122dbde5c1a8b` | Not Met |
| restored | text size, keyboard setting, density as before | 1.0,1,, before 1.0,1, |  | Met |
| (driver) | driver failed: the time of the recorder is used up (line 10) |  |  | Not Met |

The keyboard covers the mismatch message, Cancel and the confirm, and the dialog does not scroll.

**Candidate, 1.0, screen**: exit 0, ended 2026-12-24 04:38:42Z.

| Row | Check | Observed | Screenshot | Result |
|---|---|---|---|---|
| text size | font_scale 1.0 | 1.0 |  | Met |
| top | has:Last event: Opened Retention clear, seen:Tenant contact retention, seen:Contact details can be cleared | has:Last event: Opened Retention clear=True, seen:Tenant contact retention=True, seen:Contact details can be cleared=True | top.png sha256 `8bdf07b0ecc4a06c0f6a4dfadf651bbb57f65ef3645b388a653ba2478bd40363` | Met |
| first | seen:Sample Tenant | seen:Sample Tenant=True | first.png sha256 `8bdf07b0ecc4a06c0f6a4dfadf651bbb57f65ef3645b388a653ba2478bd40363` | Met |
| last | seen:Tenancy sample-b | seen:Tenancy sample-b=True | last.png sha256 `ce45a734a192949524c9fe665569a47763cebb9ddfe5985388bd0d7a7e454dfb` | Met |
| last-action | seen:action of sample-b, on:action of sample-b | seen:action of sample-b=True, on:action of sample-b=True | last-action.png sha256 `ce45a734a192949524c9fe665569a47763cebb9ddfe5985388bd0d7a7e454dfb` | Met |
| restored | text size, keyboard setting, density as before | 1.0,1,, before 1.0,1, |  | Met |
| video | finished file that lasts to the last-action tap (37.3 s) | 43.2 s, recorder at last-action alive, at the end gone, error:  | video.mp4 sha256 `cad6cbac1eb21af209a8cc67de96a98eb3a782931e500df2f2e4dfb6ee0c6c53` | Met |

**Candidate, 1.0, dialog**: exit 0, ended 2026-12-24 04:53:01Z.

| Row | Check | Observed | Screenshot | Result |
|---|---|---|---|---|
| text size | font_scale 1.0 | 1.0 |  | Met |
| open | seen:Clear contact info for Sample Tenant | seen:Clear contact info for Sample Tenant=True | open.png sha256 `a385afd501525495a990d4a79fade9b18a0194109a9f1c94890185c7478f0477` | Met |
| title | the whole title takes more than one line, 192 px at 200% | 305 px |  | Met |
| field | keyboard open, whole text in view: CLEX  | keyboard True, text 132,886,948,1186, view 132,172,948,1347 | field.png sha256 `4080075c7245d9048d099b035213e983384b780b3276a7f68fadb2d47d612b93` | Met |
| mismatch | keyboard open, whole text in view: The text does not match  | keyboard True, text 180,1066,900,1186, view 132,172,948,1347 | mismatch.png sha256 `042e86658d887e5a86c059a30ad1e3e885b3e84ae39b8a20a57e61a9d01b37c6` | Met |
| cancel | keyboard open, whole text in view: Cancel on:Cancel | keyboard True, text 216,1249,363,1315, view 132,172,948,1347 | cancel.png sha256 `042e86658d887e5a86c059a30ad1e3e885b3e84ae39b8a20a57e61a9d01b37c6` | Met |
| action | keyboard open, whole text in view: Clear contact info off:Clear contact info | keyboard True, text 495,1249,876,1315, view 132,172,948,1347 | action.png sha256 `4080075c7245d9048d099b035213e983384b780b3276a7f68fadb2d47d612b93` | Met |
| outside | has:Clear contact info, no:Last event | has:Clear contact info=True, no:Last event=True | outside.png sha256 `90317da5e4b8ee6bf94b8607d2b25fb253c8c4447346d5754fc193120e651482` | Met |
| title-again | keyboard open, whole text in view: Clear contact info for Sample Tenant  | keyboard True, text 132,172,948,477, view 132,172,948,1347 | title-again.png sha256 `90317da5e4b8ee6bf94b8607d2b25fb253c8c4447346d5754fc193120e651482` | Met |
| closed | no:Clear contact info for Sample Tenant, has:Last event: Opened Retention clear, no:Contact info cleared | no:Clear contact info for Sample Tenant=True, has:Last event: Opened Retention clear=True, no:Contact info cleared=True | closed.png sha256 `584f7f4f2a8795857bea848d62ee5b5b031ebe7d6512fcce6ea002bbf4914c6a` | Met |
| restored | text size, keyboard setting, density as before | 1.0,1,, before 1.0,1, |  | Met |
| video | finished file that lasts to the closed tap (86 s) | 97.1 s, recorder at closed alive, at the end gone, error:  | video.mp4 sha256 `dc45a25bbfcc65ad0ccb97acb172a91b420afc3c5971ff0bdf304738b9e383d5` | Met |

**Candidate, 2.0, screen**: exit 0, ended 2026-12-24 04:45:48Z.

| Row | Check | Observed | Screenshot | Result |
|---|---|---|---|---|
| text size | font_scale 2.0 | 2.0 |  | Met |
| top | has:Last event: Opened Retention clear, seen:Tenant contact retention, seen:Contact details can be cleared | has:Last event: Opened Retention clear=True, seen:Tenant contact retention=True, seen:Contact details can be cleared=True | top.png sha256 `c5252cc5055143f5faca495fc084bfe4a7e340c2e9fd5889adaa20fa1f86df6c` | Met |
| first | seen:Sample Tenant | seen:Sample Tenant=True | first.png sha256 `6a0354f7127084190a29940e2d5b51216420ec9efd3fdcd113a26655cb040342` | Met |
| last | seen:Tenancy sample-b | seen:Tenancy sample-b=True | last.png sha256 `d3c2189b1cd8f7ad21a7be434be65e37262e3e8226b0d099f8188dd4c6ba9ecd` | Met |
| last-action | seen:action of sample-b, on:action of sample-b, no:Tenant contact retention | seen:action of sample-b=True, on:action of sample-b=True, no:Tenant contact retention=True | last-action.png sha256 `0260ae0f3e80a7ccc51e290a446a818c6b918e9880169c14aaf1540b786e56ed` | Met |
| restored | text size, keyboard setting, density as before | 1.0,1,, before 1.0,1, |  | Met |
| video | finished file that lasts to the last-action tap (42.2 s) | 46.8 s, recorder at last-action alive, at the end gone, error:  | video.mp4 sha256 `c75ca808cbc6212c5234910e71ab5c2d43d2e5f89951e4d4ca39460b2c58c62f` | Met |

**Candidate, 2.0, dialog1**: exit 0, ended 2026-12-24 05:11:51Z.

| Row | Check | Observed | Screenshot | Result |
|---|---|---|---|---|
| text size | font_scale 2.0 | 2.0 |  | Met |
| open | seen:Clear contact info for Sample Tenant | seen:Clear contact info for Sample Tenant=True | open.png sha256 `2c7a212ee574fa3aeb58b1a43ca63ce215478ee7694ae4db0d135c2d4a172c73` | Met |
| title | the whole title takes more than one line, 192 px at 200% | 918 px |  | Met |
| field | keyboard open, whole text in view: CLEX  | keyboard True, text 132,553,948,1123, view 132,144,948,1347 | field.png sha256 `4b09f0eabd1891005f7db5ea4e777ae9605273b0def6d3674714aea9e36feb32` | Met |
| mismatch | keyboard open, whole text in view: The text does not match  | keyboard True, text 180,787,900,1123, view 132,144,948,1347 | mismatch.png sha256 `f49332be161aa66cc0803fb1b36e8476df7506e3c30b1197bc310fccd9d6f2cf` | Met |
| title-again | keyboard open, whole text in view: Clear contact info for Sample Tenant  | keyboard True, text 132,144,948,1062, view 132,144,948,1347 | title-again.png sha256 `bd2c38abfe238080f695efba0e3f35a46bd66ca442ecbdc64cbbae8255c08da6` | Met |
| closed | no:Clear contact info for Sample Tenant, has:Last event: Opened Retention clear, no:Contact info cleared | no:Clear contact info for Sample Tenant=True, has:Last event: Opened Retention clear=True, no:Contact info cleared=True | closed.png sha256 `82f9260ae9f3b03fe924f748d8fbcbce7e5ef28ae1c3136ea9bdef0e89d55468` | Met |
| restored | text size, keyboard setting, density as before | 1.0,1,, before 1.0,1, |  | Met |
| video | finished file that lasts to the closed tap (125 s) | 137 s, recorder at closed alive, at the end gone, error:  | video.mp4 sha256 `4fbd2f731de1f29e52bae7248dd99f93f6a774383b9cc6c6ea55c28028e5ae09` | Met |

**Candidate, 2.0, dialog2**: exit 0, ended 2026-12-24 05:01:30Z.

| Row | Check | Observed | Screenshot | Result |
|---|---|---|---|---|
| text size | font_scale 2.0 | 2.0 |  | Met |
| open | seen:Clear contact info for Sample Tenant | seen:Clear contact info for Sample Tenant=True | open.png sha256 `1dc4884ffc8900625ae338b4c160b1645ea9b9462eb880c05ae56d910d6a8536` | Met |
| title | the whole title takes more than one line, 192 px at 200% | 918 px |  | Met |
| cancel | keyboard open, whole text in view: Cancel on:Cancel | keyboard True, text 654,1172,912,1288, view 132,172,948,1347 | cancel.png sha256 `64aefb05c3c922363d08be76425022b0a5ff447f15057484660638d315f83c97` | Met |
| action | keyboard open, whole text in view: Clear contact info off:Clear contact info | keyboard True, text 206,1207,876,1323, view 132,172,948,1347 | action.png sha256 `531658aa65f01a746bdac9f07747ba7b74cefe7333a722975b46b29d0cf29199` | Met |
| outside | has:Clear contact info, no:Last event | has:Clear contact info=True, no:Last event=True | outside.png sha256 `33fd67703912c30e5dac7e49026e373693195b709cb879756e17d9043daf0db6` | Met |
| closed | no:Clear contact info for Sample Tenant, has:Last event: Opened Retention clear, no:Contact info cleared | no:Clear contact info for Sample Tenant=True, has:Last event: Opened Retention clear=True, no:Contact info cleared=True | closed.png sha256 `3994da1ff502413a40b9bf84fcc52fc0943dbb335ef7abee2a3a1e0e9b8c13ff` | Met |
| restored | text size, keyboard setting, density as before | 1.0,1,, before 1.0,1, |  | Met |
| video | finished file that lasts to the closed tap (101.4 s) | 114.8 s, recorder at closed alive, at the end gone, error:  | video.mp4 sha256 `b4a9492d3e70813099eb121341cf5c72d8165efda8a83f9fb1789ff526123cff` | Met |

After the last run the device reads font_scale 1.0 and no density override, as before the first run (row `restored`).
