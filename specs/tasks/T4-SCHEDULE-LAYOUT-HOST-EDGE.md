---
id: T4-SCHEDULE-LAYOUT-HOST-EDGE
title: The schedule screen keeps a 16dp gutter with one list row for each inspection, and the debug host shows a readable status bar in light mode
status: todo
depends_on: [T0-UI-VERIFY-HOST-THEME]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleScreen.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt
  - specs/tasks/T4-SCHEDULE-LAYOUT-HOST-EDGE.md
plan_ref: plans/schedule-retry-visibility.md
requirements:
  - R1. The count line, each message, each banner text and the left edge of each button of ScheduleScreen shall be 16dp from the left edge of the screen.
  - R2. The screen shall keep 16dp above its first and below its last part, and 12dp between its parts.
  - R3. Each inspection shall be one Material ListItem, as wide as the screen and at least 56dp high. The property name is its headline. The type and the due lines are its supporting content, 4dp apart. Its texts start 16dp from the left edge.
  - R4. Two rows shall stand 8dp apart.
  - R5. Each text, their order, the count, the banners, the reports of the buttons and the one route of a tap anywhere in a row shall stay as they are.
  - R6. UiVerificationActivity shall call enableEdgeToEdge() before super.onCreate, as MainActivity does.
  - R7. WHILE the device is in light or in dark mode, the clock in the status bar of the host shall differ from the paper behind it by at least 100 of 255.
  - R8. The index, the scenarios, their fixtures, their reports and the insets of the host shall stay as they are.
forbid:
  - A change to ScheduleModels.kt, a test, a scenario, a fixture, the driver, context/DESIGN.md or FieldLedgerControls.kt
  - A change to UiVerificationActivity.kt other than the call and its import
  - A Card, a divider, a colour, a shape, a text style or an icon set by ScheduleScreen
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK committed or written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The size and kind of the buttons: T4-SCHEDULE-UI-SYMBOL-CHROME"
  - "The surface and the icon of a banner, the badge of a due inspection and the date headings"
  - "A shared row component FieldLedgerResultRow: the card that adds a second caller"
  - "The accessibility role of a row, which this card leaves as it is (section What stays open)"
  - "Production navigation to the Schedule screen"
  - "PlatformSpikeActivity, and a margin for the title, the Last event line and the index of the host. No user sees them."
  - "The theme in themes.xml. MainActivity uses the same one and is right."
acceptance:
  - "A1 [R1][R2][R3][R4] The DoD reads ScheduleScreen.kt without its comments. It holds one gutter of 16dp with four uses, the vertical padding of 16dp and the gaps of 12dp. The rows are ListItems with one clickable and supporting lines 4dp apart, in a LazyColumn with gaps of 8dp (dod)."
  - "A2 [R6] The DoD reads the host without its comments: onCreate calls enableEdgeToEdge() directly before super.onCreate (dod)."
  - "A3 [R5][R8] ScheduleUiTest, ScheduleVerificationTest, NoticeVerificationTest and NoticeScrollVerificationTest pass unchanged (dod). The diff of UiVerificationActivity.kt holds only the call and its import (reviewer-verified against the diff)."
  - "A4 [R1][R3][R4] Attempt evidence holds the run of flow 1 on the candidate APK: exit 0, and each row Met (reviewer-verified against the diff)."
  - "A5 [R5] In that run the rows list, route, empty, permission and retry-1 are Met. Without its bounds, the node list of list.xml equals the one of the base run. The candidate leaves the action of each button and the event of a row tap as they are on the base (reviewer-verified against the diff)."
  - "A6 [R1][R3] Attempt evidence states for each of the five screenshots of flow 1 whether a text is cut off, covered or unreadable (reviewer-verified against the diff)."
  - "A7 [R7][R8] Attempt evidence holds the run of flow 2 on the candidate APK: exit 0, and each row Met (reviewer-verified against the diff)."
  - "A8 [R1] RED first, the layout - on the base the DoD exits 1 and prints [DOD-FAIL] the screen has no gutter of 16dp. Flow 1 on the base APK exits 2. Attempt evidence holds both."
  - "A9 [R6] RED first, the host - the same run of the DoD on the base also prints [DOD-FAIL] the host does not call enableEdgeToEdge() before super.onCreate. Attempt evidence holds the line."
dod_command: node -e "const fs=require('fs');let bad=0;const read=p=>{try{return fs.readFileSync('android/app/src/'+p,'utf8').replace(/[/][*][^]*?[*][/]/g,' ').replace(/[/][/].*/g,' ').replace(/[^!-~]+/g,' ')}catch(e){console.error(e.message);return ''}},part=(ok,rules)=>{const r=rules.find(x=>!x[0]);if(r)bad=1;console.log(r?'[DOD-FAIL] '+r[1]:'[DOD-PASS] '+ok)};const s=read('main/kotlin/nz/myinspection/app/feature/schedule/ScheduleScreen.kt'),h=read('debug/kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt'),n=s.split('screenGutter').length-1,r=s.slice(s.indexOf('fun ScheduleRows('));part('the schedule has its gutter, its gaps and its rows',[[s.includes('val screenGutter = Modifier.padding(horizontal = 16.dp)'),'the screen has no gutter of 16dp'],[n===5,'the gutter has '+(n-1)+' uses, not 4'],[s.includes('Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)'),'the screen has no padding of 16dp above and below, or no gaps of 12dp'],[/LazyColumn[(][^{]*Arrangement[.]spacedBy[(]8[.]dp[)]/.test(r),'the rows have no gap of 8dp'],[/ListItem[(] headlineContent = /.test(r)&&r.split('modifier = Modifier.clickable {').length===2,'a row is not one clickable ListItem'],[r.includes('supportingContent = { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {'),'the supporting lines of a row are not 4dp apart']]);part('the host is edge-to-edge as MainActivity is',[[h.includes('savedInstanceState: Bundle?) { enableEdgeToEdge() super.onCreate('),'the host does not call enableEdgeToEdge() before super.onCreate']]);process.exit(bad)" && cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.schedule.ScheduleUiTest" --tests "nz.myinspection.app.verification.ScheduleVerificationTest" --tests "nz.myinspection.app.verification.NoticeVerificationTest" --tests "nz.myinspection.app.verification.NoticeScrollVerificationTest"
dod_exit: 0
dod_assert: The node check prints one [DOD-PASS] or [DOD-FAIL] line for the layout and one for the host, and exits 0 only when both pass. Then the main and debug sources of :app compile, and the four test classes of A3 pass. It runs no device.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must make the DoD exit 1 with the [DOD-FAIL] line of its own part. Layout - the gutter is 8dp; the banner, the count, a message or the button loses the gutter (four mutants); the parts have no gaps; the screen has no vertical padding; the rows have no gap; the supporting lines have no gap; a row is a Column again; a row takes no tap; the right lines only in a comment. Host - no call, the import kept; the call after super.onCreate; the call only in a comment.
sweep: "git grep on ae7d15f9 under android/app/src, specs/tasks and plans for ScheduleScreen, ListItem and result-list-row, and under android for enableEdgeToEdge, windowLightStatusBar and isAppearanceLightStatusBars. Only the debug host calls ScheduleScreen. NoticeDeliveryRow already uses ListItem with its supporting lines 4dp apart. MainActivity.kt holds the only call of enableEdgeToEdge, and no theme sets the bar icons. Open cards that change one of the two files: section Order."
doc_sync: None after merge. The registration commit updates both plans and the depends_on of T4-SCHEDULE-UI-VERIFY.
---

# T4-SCHEDULE-LAYOUT-HOST-EDGE

## Deliverable
Closes two issues. Each has its own requirements, checks and mutants.
| Issue | Result | Requirements | Acceptance |
|---|---|---|---|
| #767 | The schedule reads as separate inspections, with a margin at the left | R1 to R5 | A1, A3 to A6, A8 |
| #768 | The status bar of the debug host is readable in light mode, as in the app | R6 to R8 | A2, A3, A7, A9 |

- Changed: `ScheduleScreen` gets the padding and the gaps that the Notice and retention screens use.
- Replaced: the bare `Column` of an inspection by one `ListItem`.
- Changed: the KDoc sentence that says this file applies no spacing.
- Added: one call and one import in `UiVerificationActivity.kt`.

They are one card because both wait only for T0-UI-VERIFY-HOST-THEME, both are small, and one DoD run and one candidate APK prove both. Both issues come from the device check of that card (PR 762).

## Why
- **Schedule:** every line starts at the left edge of the screen. The count line and the eight lines of three inspections stand in one block with equal distances.
- **Host:** `themes.xml` uses `Theme.Material.Light.NoActionBar`, which leaves the bar icons white. On API 35 the bar is transparent, so light paper lies behind them. `enableEdgeToEdge()` sets dark icons in light mode and light icons in dark mode. `MainActivity` calls it. The host does not.

## The rules of context/DESIGN.md
| Rule | Line | Now | This card |
|---|---|---|---|
| Use a `16dp` screen gutter | 154, 1559 | 0dp | 16dp |
| `result-list-row` has the variant `SCHEDULE` and the base `ListItem` | 473 to 478, 1763 | `Column` | `ListItem` |
| `result-list-row` is at least `spacing.action`, 56dp, high | 477 | 54dp for a row of two lines | 72dp for a row of two lines |
| `interaction.adjacentTargetGap` is 8dp | 166 | 0dp between two rows | 8dp |
| Grouping comes from spacing and tonal layers first, not from cards | 1999 | no grouping | spacing only |

`itemGap` belongs to `room-progress-strip` only, so it is no rule for this list. Its value is also 8dp.

## The form that the DoD reads
The DoD compares source text, with each run of blanks and line breaks as one blank. It needs these pieces:
```kotlin
// ScheduleScreen.kt
Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
) // the screen
private val screenGutter = Modifier.padding(horizontal = 16.dp) // used by the count line, the messages, the banner column and the action button
LazyColumn(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) // the rows
ListItem(
    headlineContent = { /* the property name */ },
    modifier = Modifier.clickable { /* the event of the base */ },
    supportingContent = { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { /* the other lines */ } },
)
// UiVerificationActivity.kt
override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)
```
A row does not use `screenGutter`, because `ListItem` insets its content by 16dp on its own.

## Visible choices that context/DESIGN.md leaves open
The card takes the plainest answer to each:
1. **Text style of a row.** The file names none for `result-list-row`. The card keeps the defaults of `ListItem`: the name in `bodyLarge`, the other lines in `bodyMedium` in the quieter `onSurfaceVariant`. `NoticeDeliveryRow` does the same.
2. **A line between two rows.** The file calls `divider` decorative and says that it never replaces spacing. The card draws none.
3. **The distance between the parts of the screen.** The file names no value. The card uses the 16dp and 12dp of the Notice and retention screens.
4. **The count line.** `data-lg` is for a count that drives the decision of the screen. This count does not, so it stays body text.
5. **The distance of 4dp between the supporting lines.** The file names no value. `NoticeDeliveryRow` and the rows of the retention screen use 4dp.

## What stays
- The two lines of a due date stay apart, first the absolute date, then the relative one.
- The rows keep their keys.
- A pressed row still shows its state across the full width, because the row and not its text holds the tap.

## What stays open
- `context/DESIGN.md:1763` asks for the role `button` and a label with the destination on a row. The row has neither today. T4-SCHEDULE-UI-SYMBOL-CHROME owns the accessibility declarations of this screen, but it does not name this rule. It needs a follow-up issue or a line in that card.
- The buttons are 40dp high inside a touch area of 48dp. `context/DESIGN.md:1560` asks for 56dp for a primary action. T2-NOTICE-TOUCH-SIZE left the Schedule actions to T4-SCHEDULE-UI-SYMBOL-CHROME.

## Device check (A4 to A8)
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
2. Build a debug APK on the base and one on the candidate: `cmd /c android\gradlew.bat -p android --offline --no-daemon -q :app:assembleDebug`. Copy each to a new directory outside every worktree.
3. Write the flows below to `flow-1.ps1` and `flow-2.ps1` in that directory. They are not committed.
4. Run flow 1 on both APKs and flow 2 on the candidate APK, one after the other: `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory> -Apk <apk> -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow <flow>`.
5. Look at each screenshot. Record in Attempt evidence the serial, API level, APK sha256, each output row and the exit code of the three runs.

```powershell
# Flow 1 of T4-SCHEDULE-LAYOUT-HOST-EDGE on Pixel_6: the gutter, the rows and the gaps in dp, then the texts, the order and the reports.
$px = [int][regex]::Match("$(Dev shell wm density)", '\d+(?=\D*$)').Value / 160; $w = (Rect $script:ui.SelectSingleNode('//node'))[2]; "| density | px per dp | $px |"
function Is([string]$id, [string]$what, $got, [bool]$ok) { if (-not $ok) { $script:bad++ }; "| $id | $what | $got | $(if ($ok) { 'Met' } else { 'Not Met' }) |" }
function Dp([int]$v) { [Math]::Round($v / $px, 1) }
function Gutter([string]$id, [string[]]$texts, [string]$button) { foreach ($t in $texts) { $x = Dp (Rect (Find $t))[0]; Is $id "$t starts at 16 dp" $x ($x -eq 16) }; if ($button) { $x = Dp (Rect (Control $button))[0]; Is $id "the button $button starts at 16 dp" $x ($x -eq 16) } }
function Rows([string]$id) { $r = '1 Sample Lane', '2 Example Road', '3 Test Street' | ForEach-Object { , (Rect (Control $_)) }; foreach ($n in 0..2) { $h = Dp ($r[$n][3] - $r[$n][1]); Is $id "row $($n + 1) is as wide as the screen and at least 56 dp high" "x $($r[$n][0]) to $($r[$n][2]) px, $h dp" ($r[$n][0] -eq 0 -and $r[$n][2] -eq $w -and $h -ge 56) }; foreach ($n in 0, 1) { $g = Dp ($r[$n + 1][1] - $r[$n][3]); Is $id "gap of 8 dp under row $($n + 1)" $g ($g -eq 8) } }
Tap 'Schedule list'; Row 'list' 'above:3 inspections listed|1 Sample Lane', 'above:1 Sample Lane|Routine', 'above:Routine|27 December 2026', 'above:27 December 2026|in 5 days', 'above:in 5 days|2 Example Road', 'above:2 Example Road|Annual home check', 'above:Annual home check|3 Test Street', 'above:3 Test Street|Ingoing', 'seen:3 inspections listed', 'seen:Ingoing'
Copy-Item "$Out\ui.xml" "$Out\list.xml"; Gutter 'list' '3 inspections listed', '1 Sample Lane', 'Routine', '27 December 2026', 'in 5 days'; Rows 'list'
Tap '2 Example Road'; Row 'route' 'has:Last event: Route sample-b ANNUAL'; Tap 'Back'
Tap 'Schedule empty'; Row 'empty' 'above:No inspections are scheduled yet|Add a property', 'seen:Add a property', 'no:1 Sample Lane'; Gutter 'empty' 'No inspections are scheduled yet' 'Add a property'; Tap 'Back'
Tap 'Schedule permission'; Row 'permission' 'above:Reminders are turned off|Open notification settings', 'above:Open notification settings|3 inspections listed', 'above:3 inspections listed|1 Sample Lane', 'seen:Reminders are turned off', 'seen:Ingoing'
Gutter 'permission' 'Reminders are turned off', '3 inspections listed' 'Open notification settings'; Rows 'permission'; Tap 'Back'
Mark 'retry-1'; Tap 'Schedule retry'; Row 'retry-1' 'has:Last event: Registration 1 failed', 'above:That reminder did not go through|Retry registering this reminder', 'above:Retry registering this reminder|3 inspections listed', 'seen:Ingoing'; Gutter 'retry-1' 'That reminder did not go through' 'Retry registering this reminder'
```

```powershell
# Flow 2 of T4-SCHEDULE-LAYOUT-HOST-EDGE on Pixel_6: the status bar differs from the paper in light and in dark mode, and the host stays below it.
Add-Type -AssemblyName System.Drawing
function Night([string]$id, [string]$v) { $null = Dev shell cmd uimode night $v; Start-Sleep 3; $o = "$(Dev shell cmd uimode night)".Trim(); $ok = $o -eq "Night mode: $v"; if (-not $ok) { $script:bad++ }; "| $id | Night mode: $v | $o | $(if ($ok) { 'Met' } else { 'Not Met' }) |" }
function Icons([string]$id) { $top = $script:sys | Where-Object { $_[1] -eq 0 } | Select-Object -First 1; $y = (Rect (Find 'UI verification'))[1]; $b = [Drawing.Bitmap]::new("$Out\$id.png"); try { $p = $b.GetPixel(4, $top[3] - 4); $d = 0; foreach ($i in 40..179) { foreach ($j in 30..($top[3] - 10)) { $c = $b.GetPixel($i, $j); $d = [Math]::Max($d, [Math]::Abs($c.G - $p.G)) } } } finally { $b.Dispose() }; $ok = $d -ge 100 -and $y -ge $top[3]; if (-not $ok) { $script:bad++ }; "| icons | the clock of $id.png differs from the paper by at least 100 of 255, and the title starts below the bar of $($top[3]) px | paper $($p.R),$($p.G),$($p.B), difference $d, title at $y | $(if ($ok) { 'Met' } else { 'Not Met' }) |" }
try { Night 'mode-light' 'no'; Row 'light' 'seen:UI verification', 'seen:Host check'; Icons 'light'
Tap 'Schedule list'; Row 'open-light' 'seen:Back', 'seen:3 Test Street'; Icons 'open-light'
Mark 'dark'; Night 'mode-dark' 'yes'; Row 'dark' 'seen:UI verification'; Icons 'dark' } finally { Night 'mode-restored' 'no' }
```

- Flow 1 measures R1, R3 and R4 in dp on the screen. The DoD reads R2 in the source.
- The emulator keeps the night mode after a reboot, so flow 2 sets it back to `no` in a `finally` block. IF the driver is killed in dark mode, THEN the lane runs flow 2 again, which starts with `no`.
- The status bar of this emulator is 63 or 128 px high, from run to run. Flow 2 reads its height from the device. It samples the paper at column 4 and searches columns 40 to 179 for the clock, because a gray notification icon could otherwise pass in place of the clock.
- The lane may correct a step or a wait. It does not change a limit or drop a row.
- IF the scenario Schedule no retry is in the base, THEN the lane adds one row for it to flow 1: its message starts at 16dp and stands above the first row.

## Order
- This card can run now. It shares no file with T4-SCHEDULE-RETRYABLE-RETRY, so it can run beside it.
- **Neighbour T5-CLEAR-CONTACT-FIXTURE** also edits `UiVerificationActivity.kt`, in the `scenarios` line and two comments. It starts after this card. Neither needs a result of the other, so the registration adds no `depends_on`.
- T4-SCHEDULE-NO-RETRY-BANNER also changes `ScheduleScreen.kt`. A three-way merge of the two prototypes is clean in both orders and gives the same file. That card waits for T5-CLEAR-CONTACT-FIXTURE, so it comes later.
- It merges before T4-SCHEDULE-UI-VERIFY, whose Sync commit covers both files. The registration adds the `depends_on`. The flows of that card need no change; see Drafting evidence.
- T4-SCHEDULE-UI-SYMBOL-CHROME comes later. It replaces the dp values of this card with its typed token values.
- One emulator check runs at a time.

## Size estimate
The prototype changes 62 lines by `git diff --numstat`: 35 added and 25 deleted in `ScheduleScreen.kt`, and 2 added in `UiVerificationActivity.kt`.
The card file does not count. IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
On ae7d15f9, emulator-5580 (Pixel_6, API 35), 2026-12-23. One prototype APK (sha256 6dba8bda...) held both parts. It held an older wording of the KDoc sentence. The flows above differ from those of the successful prototype runs only in their first comment line. The base host run used the earlier form described below.

Layout:
- **Base APK** (sha256 7e0c2ddc...): flow 1 exited 2. Every start was at 0dp. The two rows of two lines were 54.1dp high. Both gaps were 0dp. The rows list, route, empty, permission and retry-1 were Met.
- **Prototype APK:** flow 1 exited 0 with each row Met. Every start was at 16dp, the rows were 131.4, 72 and 72dp high, and both gaps were 8dp. The video lasted 67.3 s.
- **Accessibility nodes:** `list.xml` held 24 nodes in both runs. Without their bounds the two lists are equal, the clickable flags included.
- **Pictures:** in none of the five is a text cut off, covered or unreadable.
- **T4-SCHEDULE-UI-VERIFY:** its pinned flow 1 ran unchanged on the prototype APK. It exited 0 with all nine rows Met, and its video lasted 100.1 s. Its flow 2 did not run on the prototype. The run of flow 1 above shows the order that it checks for Schedule permission, and for Schedule retry up to the first failure.
- Not run: a larger font scale of the device.

Host:
- **Base APK:** a first form of flow 2 exited 2. It also read the columns 180 to 400, where the notification icons stand. The `Icons` function above then read the three saved pictures of that run again. In light mode the clock differed from the paper by 6 of 255 on the index and in Schedule list. In dark mode it differed by 234.
- **Prototype APK:** flow 2 ran as it stands above and exited 0 with each row Met. The clock differed from the paper by 149 in light mode, on the index and in Schedule list, and by 234 in dark mode.
- An earlier run on the prototype ended before its first step, because the system UI of that emulator boot did not respond (`driver failed: the device does not settle`). It says nothing about the host.

DoD:
- The node part on the base exited 1 with both lines, the one of A8 and the one of A9. With only one part of the prototype it exited 1 with the line of the other part. The same holds when one of the two files cannot be read.
- Each of the 15 mutants of `hygiene` made the node part exit 1 with the line of its own part.
- The whole `dod_command` exited 0 on ae7d15f9 with both prototypes, in 140 s. It printed both [DOD-PASS] lines and ran 91 tests. After that run only the node part changed: a file that cannot be read now counts as a failed part. The new node part exited 0 on the prototypes.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
Base: 029dd65e. Code: f07e647c. A later commit changes only this card file.
Size: 62 changed lines by `git diff --numstat`, 37 added and 25 deleted. The card file does not count.

| Item | Proof | Result |
|---|---|---|
| A1 | `dod_command` on f07e647c | exit 0; `[DOD-PASS] the schedule has its gutter, its gaps and its rows` |
| A2 | Same run | `[DOD-PASS] the host is edge-to-edge as MainActivity is` |
| A3 | Same run. The diff of `UiVerificationActivity.kt` holds only the call and its import | ScheduleUiTest 78, ScheduleVerificationTest 5, NoticeVerificationTest 6, NoticeScrollVerificationTest 2; 0 failed, 0 skipped |
| A4 | Flow 1 on the candidate APK, rows below | exit 0; each row Met |
| A5 | Same run; `list.xml` of the base run and the candidate run compared without `bounds`; the code diff | list, route, empty, permission and retry-1 Met; 24 nodes in both, equal; the button calls and `RowActivated` are unchanged |
| A6 | The table of the five screenshots below; the lane looked at each picture | stated for each |
| A7 | Flow 2 on the candidate APK, rows below | exit 0; each row Met |
| A8 | `dod_command` on the base; flow 1 on the base APK, rows below | exit 1, `[DOD-FAIL] the screen has no gutter of 16dp`; flow 1 exit 2 |
| A9 | The same run of `dod_command` on the base | `[DOD-FAIL] the host does not call enableEdgeToEdge() before super.onCreate` |

Device: headless AVD Pixel_6, serial emulator-5580, API 35, one run at a time.
Nothing listened on 5037, 5580 or 5581 before and after each run. The driver ended its processes.
Base APK sha256 `5a54c5a3aaf381231557ac3c10bd2cdf1a792a9baf87834c35ff7a6acf63c2ba`.
Candidate APK sha256 `2be80f1d2100ec961a522fbb70962d8e2096001dba1eef8c26bc932ae280cc0e`, built on f07e647c.
The flows are the ones of section Device check, unchanged. "each True" stands for the list of the checks of that row, each with `=True`.

### The five screenshots of flow 1 on the candidate
| Screenshot | Text cut off | Text covered | Text unreadable |
|---|---|---|---|
| list.png | No | No | No |
| route.png | No | No | No |
| empty.png | No | No | No |
| permission.png | No; the first sentence wraps to two lines | No | No |
| retry-1.png | No | No | No |

### Flow 1 on the candidate APK: exit 0
```text
| density | px per dp | 2.625 |
| list | above:3 inspections listed|1 Sample Lane, above:1 Sample Lane|Routine, above:Routine|27 December 2026, above:27 December 2026|in 5 days, above:in 5 days|2 Example Road, above:2 Example Road|Annual home check, above:Annual home check|3 Test Street, above:3 Test Street|Ingoing, seen:3 inspections listed, seen:Ingoing | each True | list.png sha256 `2336ee9d13f86a4ecf1eb819685ad13bbaec316c1e67de01580fb787a941e0a5` | Met |
| list | 3 inspections listed starts at 16 dp | 16 | Met |
| list | 1 Sample Lane starts at 16 dp | 16 | Met |
| list | Routine starts at 16 dp | 16 | Met |
| list | 27 December 2026 starts at 16 dp | 16 | Met |
| list | in 5 days starts at 16 dp | 16 | Met |
| list | row 1 is as wide as the screen and at least 56 dp high | x 0 to 1080 px, 131.4 dp | Met |
| list | row 2 is as wide as the screen and at least 56 dp high | x 0 to 1080 px, 72 dp | Met |
| list | row 3 is as wide as the screen and at least 56 dp high | x 0 to 1080 px, 72 dp | Met |
| list | gap of 8 dp under row 1 | 8 | Met |
| list | gap of 8 dp under row 2 | 8 | Met |
| route | has:Last event: Route sample-b ANNUAL | each True | route.png sha256 `8ef22b4d27e453d2108bd23967cb8e691a75ca383590d9a88bcb5cb5626d84cc` | Met |
| empty | above:No inspections are scheduled yet|Add a property, seen:Add a property, no:1 Sample Lane | each True | empty.png sha256 `8e836b4ccdb5d0ca2395bf5ea2785a3ff77413d7ff82341522135ad54789747e` | Met |
| empty | No inspections are scheduled yet starts at 16 dp | 16 | Met |
| empty | the button Add a property starts at 16 dp | 16 | Met |
| permission | above:Reminders are turned off|Open notification settings, above:Open notification settings|3 inspections listed, above:3 inspections listed|1 Sample Lane, seen:Reminders are turned off, seen:Ingoing | each True | permission.png sha256 `194c4ef0cd5e800807efa10685fded3a4e77c1a03c8b596481550ac1c86ee6bc` | Met |
| permission | Reminders are turned off starts at 16 dp | 16 | Met |
| permission | 3 inspections listed starts at 16 dp | 16 | Met |
| permission | the button Open notification settings starts at 16 dp | 16 | Met |
| permission | row 1 is as wide as the screen and at least 56 dp high | x 0 to 1080 px, 131.4 dp | Met |
| permission | row 2 is as wide as the screen and at least 56 dp high | x 0 to 1080 px, 72 dp | Met |
| permission | row 3 is as wide as the screen and at least 56 dp high | x 0 to 1080 px, 72 dp | Met |
| permission | gap of 8 dp under row 1 | 8 | Met |
| permission | gap of 8 dp under row 2 | 8 | Met |
| retry-1 | has:Last event: Registration 1 failed, above:That reminder did not go through|Retry registering this reminder, above:Retry registering this reminder|3 inspections listed, seen:Ingoing | each True | retry-1.png sha256 `eff026424b22fa642596fdabc23c3b95c36afd1de5e5e0cd64c48c2c463217e7` | Met |
| retry-1 | That reminder did not go through starts at 16 dp | 16 | Met |
| retry-1 | the button Retry registering this reminder starts at 16 dp | 16 | Met |
| video | finished file that lasts to the retry-1 tap (49 s) | 55.5 s, recorder at retry-1 alive, at the end gone, error:  | video.mp4 sha256 `524c88b47102308c371d7f0fa45585854f2a996e812ad3d86890f4a8efa332f8` | Met |
```

### Flow 2 on the candidate APK: exit 0
```text
| mode-light | Night mode: no | Night mode: no | Met |
| light | seen:UI verification, seen:Host check | each True | light.png sha256 `17d036552ca6eecc2f107b6c637bef97df25a4cfafc1a88dc3889fc4807dab03` | Met |
| icons | the clock of light.png differs from the paper by at least 100 of 255, and the title starts below the bar of 128 px | paper 247,249,247, difference 149, title at 128 | Met |
| open-light | seen:Back, seen:3 Test Street | each True | open-light.png sha256 `5b5dc9956ff6175cb6a171c1b218f22fc0ec477a9230a4cf07616b08ae82d02b` | Met |
| icons | the clock of open-light.png differs from the paper by at least 100 of 255, and the title starts below the bar of 128 px | paper 247,249,247, difference 149, title at 128 | Met |
| mode-dark | Night mode: yes | Night mode: yes | Met |
| dark | seen:UI verification | each True | dark.png sha256 `6d92b650ee9ef4711c52fe42d39600fd7c0f1a25d32fe78faf27562377699b4b` | Met |
| icons | the clock of dark.png differs from the paper by at least 100 of 255, and the title starts below the bar of 128 px | paper 15,21,19, difference 234, title at 128 | Met |
| mode-restored | Night mode: no | Night mode: no | Met |
| video | finished file that lasts to the dark tap (15.5 s) | 23.2 s, recorder at dark alive, at the end gone, error:  | video.mp4 sha256 `53e5486c9d4263ae66db145aa489ba151967b3c9b2381850a35ec8e6d03ee73a` | Met |
```

### RED: flow 1 on the base APK: exit 2
```text
| density | px per dp | 2.625 |
| list | above:3 inspections listed|1 Sample Lane, above:1 Sample Lane|Routine, above:Routine|27 December 2026, above:27 December 2026|in 5 days, above:in 5 days|2 Example Road, above:2 Example Road|Annual home check, above:Annual home check|3 Test Street, above:3 Test Street|Ingoing, seen:3 inspections listed, seen:Ingoing | each True | list.png sha256 `60cf9151519b431a08383ed53f7059fa519d1c5e455d5260cc9d8436e2ce904f` | Met |
| list | 3 inspections listed starts at 16 dp | 0 | Not Met |
| list | 1 Sample Lane starts at 16 dp | 0 | Not Met |
| list | Routine starts at 16 dp | 0 | Not Met |
| list | 27 December 2026 starts at 16 dp | 0 | Not Met |
| list | in 5 days starts at 16 dp | 0 | Not Met |
| list | row 1 is as wide as the screen and at least 56 dp high | x 0 to 1080 px, 108.2 dp | Met |
| list | row 2 is as wide as the screen and at least 56 dp high | x 0 to 1080 px, 54.1 dp | Not Met |
| list | row 3 is as wide as the screen and at least 56 dp high | x 0 to 1080 px, 54.1 dp | Not Met |
| list | gap of 8 dp under row 1 | 0 | Not Met |
| list | gap of 8 dp under row 2 | 0 | Not Met |
| route | has:Last event: Route sample-b ANNUAL | each True | route.png sha256 `90929e6dbc72410e1596f0984a509d678d98a4cc704f44e078bd4c358f346e99` | Met |
| empty | above:No inspections are scheduled yet|Add a property, seen:Add a property, no:1 Sample Lane | each True | empty.png sha256 `6351b6c89a361247ed2669dd20b156f511578e2514c78809e99ce4c4b3d73efb` | Met |
| empty | No inspections are scheduled yet starts at 16 dp | 0 | Not Met |
| empty | the button Add a property starts at 16 dp | 0 | Not Met |
| permission | above:Reminders are turned off|Open notification settings, above:Open notification settings|3 inspections listed, above:3 inspections listed|1 Sample Lane, seen:Reminders are turned off, seen:Ingoing | each True | permission.png sha256 `dff7576e88635452a67447fde3c6d43edb56ce39d13fe6d0bf8f743f0ce2ba1b` | Met |
| permission | Reminders are turned off starts at 16 dp | 0 | Not Met |
| permission | 3 inspections listed starts at 16 dp | 0 | Not Met |
| permission | the button Open notification settings starts at 16 dp | 0 | Not Met |
| permission | row 1 is as wide as the screen and at least 56 dp high | x 0 to 1080 px, 108.2 dp | Met |
| permission | row 2 is as wide as the screen and at least 56 dp high | x 0 to 1080 px, 54.1 dp | Not Met |
| permission | row 3 is as wide as the screen and at least 56 dp high | x 0 to 1080 px, 54.1 dp | Not Met |
| permission | gap of 8 dp under row 1 | 0 | Not Met |
| permission | gap of 8 dp under row 2 | 0 | Not Met |
| retry-1 | has:Last event: Registration 1 failed, above:That reminder did not go through|Retry registering this reminder, above:Retry registering this reminder|3 inspections listed, seen:Ingoing | each True | retry-1.png sha256 `7d0a30f40ccc95de6046fca42448731e5e610002490f4d1bf0c48bfd337d3a89` | Met |
| retry-1 | That reminder did not go through starts at 16 dp | 0 | Not Met |
| retry-1 | the button Retry registering this reminder starts at 16 dp | 0 | Not Met |
| video | finished file that lasts to the retry-1 tap (64.7 s) | 72.4 s, recorder at retry-1 alive, at the end gone, error:  | video.mp4 sha256 `64adcbfd034bb1fdfe87268971723ee4f230e652d2fa66d3fbfbcdde1a5007e6` | Met |
```

### RED: flow 2 on the base APK: exit 2
The card does not ask for this run. It shows the fault of issue 768 on the screen.
```text
| mode-light | Night mode: no | Night mode: no | Met |
| light | seen:UI verification, seen:Host check | each True | light.png sha256 `95040689cb23c11bb6482681a91096559c494c5b9b5b771b0e025edaf95857f2` | Met |
| icons | the clock of light.png differs from the paper by at least 100 of 255, and the title starts below the bar of 128 px | paper 247,249,247, difference 6, title at 128 | Not Met |
| open-light | seen:Back, seen:3 Test Street | each True | open-light.png sha256 `deafa892f499efb275ab7565fa93c7d19ff44b6097e0cc66d56ad8e6fd4855d8` | Met |
| icons | the clock of open-light.png differs from the paper by at least 100 of 255, and the title starts below the bar of 128 px | paper 247,249,247, difference 6, title at 128 | Not Met |
| mode-dark | Night mode: yes | Night mode: yes | Met |
| dark | seen:UI verification | each True | dark.png sha256 `da0cdefb421ff1596f8ba4cf49d6176e27aa5d695051bdc168c4f97f7e0d11bd` | Met |
| icons | the clock of dark.png differs from the paper by at least 100 of 255, and the title starts below the bar of 128 px | paper 15,21,19, difference 234, title at 128 | Met |
| mode-restored | Night mode: no | Night mode: no | Met |
| video | finished file that lasts to the dark tap (14.1 s) | 23 s, recorder at dark alive, at the end gone, error:  | video.mp4 sha256 `2ef5e4916b89d479ef0dba8c7363419dc86de79175dc9a6c9c9c9d1ef7353f83` | Met |
```

### Mutants and guard sweep
Each of the 15 mutants of `hygiene` ran against the node part of the `dod_command`, on copies of the two files of f07e647c.
Each exited 1 with the [DOD-FAIL] line of its own part and the [DOD-PASS] line of the other part. The unchanged copies exited 0.
Guard sweep: the change adds no guard.

### Not run
A larger font scale, another API level, a physical phone, and flow 1 in dark mode. Flow 2 shows only Schedule list in dark mode, with no text cut off, covered or unreadable.
