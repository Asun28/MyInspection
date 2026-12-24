---
id: T4-SCHEDULE-BUTTON-SIZE
title: Each action of the schedule is a shared button of at least 56dp, with its words visible
status: todo
depends_on: [T4-SCHEDULE-UI-VERIFY, T4-SCHEDULE-FIRST-INSPECTION]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleScreen.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleModels.kt
  - specs/tasks/T4-SCHEDULE-BUTTON-SIZE.md
plan_ref: plans/schedule-retry-visibility.md
requirements:
  - R1. The one action of a schedule state shall be a FieldLedgerPrimaryButton inside the 16dp gutter.
  - R2. The recovery of a banner shall be a FieldLedgerSecondaryButton, 8dp below the text of the banner.
  - R3. Each of these buttons shall be at least 56dp high and as wide as the gutter allows, also at 200% text.
  - R4. Each button shall keep its visible words, its place in the order of the screen and its report.
  - R5. No comment in the two files shall say that a glyph will replace the words.
forbid:
  - A change to a text, a state, a route, a test, a scenario, a flow file, FieldLedgerControls.kt or context/DESIGN.md
  - A change of code in ScheduleModels.kt. Only the comment of ScheduleActionName changes
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK committed or written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The surface and the icon of a banner"
  - "A glyph in place of a word or beside it"
  - "The busy state of a button, also while a registration runs"
  - "A device check of the action that clears a filter. It goes through the same ActionButton, and no page and no scenario shows it"
acceptance:
  - "A1 [R1][R2][R4][R5] The DoD reads ScheduleScreen.kt without its comments. ActionButton calls the primary button with the gutter, FeedbackBanner calls the secondary button, the banner has a gap of 8dp, and no other Button is left. Each button calls perform with its own slot and the four callbacks. No comment in the two files names T4-SCHEDULE-UI-SYMBOL-CHROME or keeps one of its two sentences about the glyphs (dod)."
  - "A2 [R4] ScheduleUiTest and ScheduleVerificationTest pass unchanged (dod)."
  - "A3 [R3][R4] Attempt evidence holds the run of the flow of section Device check on the candidate APK: exit 0, and each row Met, the row restored included. The flow stops unless the device reports the text scale that it set. In no picture is a text cut off or covered (reviewer-verified against the diff)."
  - "A4 [R4] Attempt evidence holds both flows of verify-schedule, each video at most 120 s, and each part of the main screen flow that verify-main-screen names, on the same APK and with their files unchanged: exit 0, each row Met. The flows of verify-schedule tap the three actions and check their reports (reviewer-verified against the diff)."
  - "A5 [R1][R3] RED first - on the base the DoD exits 1 and prints [DOD-FAIL] a button is lower than 56dp. The flow of section Device check on the base APK exits 2. Attempt evidence holds both."
dod_command: node -e "const fs=require('fs'),d='android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/',raw=['ScheduleScreen.kt','ScheduleModels.kt'].map(p=>fs.readFileSync(d+p,'utf8')),s=raw[0].replace(/[/][*][^]*?[*][/]/g,' ').replace(/[/][/].*/g,' ').replace(/[^!-~]+/g,' '),part=n=>(s.split('fun '+n+'(')[1]||'').split(' fun ')[0],n=(t,x)=>t.split(x).length-1,bad=[[!/[^A-Za-z]Button ?[(]/.test(s),'a button is lower than 56dp'],[n(s,'FieldLedgerPrimaryButton(')===1&&part('ActionButton').includes('FieldLedgerPrimaryButton(onClick = { perform(action.slot, onEvent, onRetry, onNext, onOpenSettings) }, modifier = screenGutter)'),'the action of a state is not one primary button in the gutter with its own report'],[n(s,'FieldLedgerSecondaryButton(')===1&&part('FeedbackBanner').includes('if (banner.recovery != null) FieldLedgerSecondaryButton( onClick = { perform(banner.recovery.slot, onEvent, onRetry, onNext, onOpenSettings) }'),'the recovery of a banner is not one secondary button with its own report'],[part('FeedbackBanner').includes('verticalArrangement = Arrangement.spacedBy(8.dp)'),'the recovery has no gap of 8dp to the text of its banner'],[!raw.some(t=>/SYMBOL-CHROME|labels with glyphs|becomes a glyph/.test(t.replace(/[^A-Za-z-]+/g,' '))),'a comment says that a glyph will replace the words']].find(x=>!x[0]);console.log(bad?'[DOD-FAIL] '+bad[1]:'[DOD-PASS] each action of the schedule is a shared button of at least 56dp');const g=require('child_process').spawnSync('android\\gradlew.bat',['-p','android','--offline','--no-daemon','--no-watch-fs','-q','--continue','-Pkotlin.compiler.execution.strategy=in-process',':app:testDebugUnitTest','--tests','nz.myinspection.app.feature.schedule.ScheduleUiTest','--tests','nz.myinspection.app.verification.ScheduleVerificationTest'],{shell:true,stdio:'inherit'});console.log('[DOD-GRADLE] exit '+g.status);process.exit(bad||g.status!==0?1:0)"
dod_exit: 0
dod_assert: The node check prints one [DOD-PASS] or [DOD-FAIL] line for the buttons. Then the Gradle run compiles the main and debug sources of :app and runs ScheduleUiTest and ScheduleVerificationTest, and [DOD-GRADLE] gives its exit code. The command exits 0 only when both pass. It runs no device.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants of the source, each must make the DoD exit 1 with its [DOD-FAIL] line - the action is a plain Button; the recovery is a plain Button; the recovery is a primary button; the action loses the gutter; the banner has no gap; the right call stands only in a comment; the action opens the next page in place of its own report; the recovery does so; a comment names the old card; a comment keeps its sentence without the name of the card.
sweep: "git grep on 3112ae53 under android/app/src for Button( in feature/schedule, FieldLedgerPrimaryButton and FieldLedgerSecondaryButton: ScheduleScreen.kt holds the only two plain Buttons of the feature. Both shared buttons take onClick, modifier, enabled and content, fill the width and are at least 56dp high. The three labels stand in ScheduleModels.kt and in the flows of verify-schedule. The main screen flow only looks for Add a property when the list is empty."
doc_sync: In the closing commit, set the Sync commit of .claude/skills/verify-schedule/SKILL.md and of .claude/skills/verify-main-screen/SKILL.md to the squash merge commit of this card. IF a covered path of a skill differs between the candidate of the runs and that commit, THEN leave the Sync commit of that skill and report it.
---

# T4-SCHEDULE-BUTTON-SIZE

## Deliverable
Follows T2-NOTICE-TOUCH-SIZE (#707). The actions `Add a property`, `Retry registering this reminder` and `Open notification settings` get the size that `context/DESIGN.md` asks for.
- Replaced: the two plain Material `Button` calls, by the two shared buttons of `FieldLedgerControls.kt`.
- Added: a gap of 8dp between the text of a banner and its button.
- Changed: two comments that announce T4-SCHEDULE-UI-SYMBOL-CHROME.

## Why
The buttons are 40dp high and as wide as their words. T2-NOTICE-TOUCH-SIZE repaired the same fault on the Notice screens and left these three open (`plans/notice-follow-ups.md`).

## Rules of context/DESIGN.md
| Rule | Line | Now | This card |
|---|---|---|---|
| A primary action is at least 56dp high | 1560 | 40dp | 56dp |
| `button-primary` and `button-secondary` have a text label; an icon is optional | 1725, 1726 | text | text |
| A symbol without words never overrides a row that asks for visible text | 1684 on | - | the words stay |
| One primary action in each region, and the secondary form for an alternative | 1725, 1726 | two filled buttons | the banner uses the secondary form |
| `interaction.adjacentTargetGap` is 8dp | 166 | 0dp | 8dp |

## Owner ruling
The owner ruled on 2026-12-24: the three buttons of the schedule page keep their words and do not become symbols.
The ruling agrees with `context/DESIGN.md`, which asks for a text label on both kinds of button. It ends the plan of T4-SCHEDULE-UI-SYMBOL-CHROME. The registration commit marks that card as superseded.

## Flow rows
None changes. `scripts/ui-verify-schedule*.ps1` finds the three actions by their texts, which stay. `scripts/ui-verify-main-screen.ps1` looks for `Add a property` only when the list is empty, and does not tap it.
Both skills cover `ScheduleScreen.kt`. So both run on the candidate, and both Sync commits move (`doc_sync`).

## Device check (A3 to A5)
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build one debug APK on the base and one on the candidate. Copy each to a new directory outside every worktree. Write the flow below to `buttons.ps1` there. It is not committed.
3. Run it on both APKs: `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory> -Apk <apk> -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow <directory>\buttons.ps1`.
4. Run each command of verify-schedule, Drive, and of verify-main-screen, Drive, on the candidate APK. Each gets a new output directory.
5. Look at each picture. The pictures of the base run are the ones before the change. Record in Attempt evidence the emulator serial, the API level, both APK sha256, each output row and each exit code.

```powershell
# One-off flow of T4-SCHEDULE-BUTTON-SIZE on Pixel_6: the size of each action of the schedule, at normal and at 200% text.
$px = [int][regex]::Match("$(Dev shell wm density)", '\d+(?=\D*$)').Value / 160
function Size([string]$id, [string]$label) { $r = Rect (Control $label); $h = ($r[3] - $r[1]) / $px; $x = $r[0] / $px; $w = ($r[2] - $r[0]) / $px; $page = (Rect $script:ui.SelectSingleNode('//node'))[2] / $px
  $ok = $h -ge 55.9 -and [Math]::Abs($x - 16) -lt 0.5 -and [Math]::Abs($w - $page + 32) -lt 0.5; if (-not $ok) { $script:bad++ }
  "| $id | $label is at least 56 dp high, from 16 dp to 16 dp before the edge | $([Math]::Round($h, 1)) dp high, $([Math]::Round($w, 1)) of $([Math]::Round($page, 1)) dp wide, at $([Math]::Round($x, 1)) dp | $(if ($ok) { 'Met' } else { 'Not Met' }) |" }
$scenes = ('Schedule empty', 'No inspections are scheduled yet', 'Add a property'), ('Schedule permission', 'Reminders are turned off', 'Open notification settings'), ('Schedule retry', 'That reminder did not go through', 'Retry registering this reminder')
function Scale { "$(Dev shell settings get system font_scale)".Trim() }
$kept = Scale; "font_scale before: $kept"
try { foreach ($scale in '1.0', '2.0') { Dev shell settings put system font_scale $scale; Start-Sleep 3; if ((Scale) -ne $scale) { throw "font_scale is $(Scale) and not $scale" }
    foreach ($s in $scenes) { $id = "$($s[0])-$scale" -replace '\W+', '-'; $last = $id -eq 'Schedule-retry-2-0'; if ($last) { Mark $id }
      Tap $s[0]; Row $id "above:$($s[1])|$($s[2])", "seen:$($s[1])", "seen:$($s[2])"; Size $id $s[2]; if (-not $last) { Tap 'Back' } } }
} finally { if ($kept -eq 'null') { Dev shell settings delete system font_scale } else { Dev shell settings put system font_scale $kept }; $ok = (Scale) -eq $kept; if (-not $ok) { $script:bad++ }; "| restored | font_scale $kept | $(Scale) | $(if ($ok) { 'Met' } else { 'Not Met' }) |" }
```

- The flow prints the font scale first, restores it in `finally` and compares it. IF the driver is killed, THEN set `font_scale` to the printed value, because the emulator keeps it.
- The production page shows only `Add a property`. The two banners show only in the debug host.
- The lane may correct a step or a wait. It does not change a limit or drop a row.

## Order
- After T4-SCHEDULE-FIRST-INSPECTION, which changes `ScheduleModels.kt`.
- T4-SCHEDULE-UI-SYMBOL-CHROME lists the same two files. It is superseded and does not run.
- T2-CAP2-UI-BACK-ARROW shares no code file with this card. Both closing commits set the Sync commit of verify-main-screen, so the two cards run one after the other, in either order.
- One emulator check runs at a time.

## Size estimate
The prototype changes 19 lines by `git diff --numstat`: `ScheduleScreen.kt` 16 and `ScheduleModels.kt` 3. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
2026-12-24, one Gradle run on 10a4b5f4 with the prototypes of this card, T4-SCHEDULE-FIRST-INSPECTION and T2-CAP2-UI-BACK-ARROW together: `:app` compiled, `ScheduleUiTest` passed with 81 tests and `ScheduleVerificationTest` with 6.
- The whole `dod_command` ran under `cmd.exe` with a stub in the place of `gradlew.bat`. On the base it exited 1 with the line of A5. On the prototype it exited 0. With a failing stub it exited 1.
- Each of the ten mutants of `hygiene` made it exit 1 with the line of its rule.
- The flow parsed, had no lint finding, and ran against a small model of the three scenarios without a device. With buttons of 56dp each row was Met. With buttons of 40dp, or without the gutter, the six size rows were Not Met. With a device that keeps the old text scale the flow stopped. Each run restored the font scale.
- On e20396ef no file of `allow_paths` differs from 10a4b5f4. The prototype applies there. The node check of the DoD, with the same stub, printed the line of A5 on the base and [DOD-PASS] on the prototype.
- Not run: the emulator, and the DoD with the real Gradle.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root. aidlc runs it under `cmd.exe`.
- Expected exit code: 0
- Assertion: see `dod_assert`.
