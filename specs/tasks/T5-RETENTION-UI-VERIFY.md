---
id: T5-RETENTION-UI-VERIFY
title: The verify-retention skill drives a clear that runs, a clear that is rejected and a rotation in the middle on the emulator
status: todo
depends_on: [T4-SCHEDULE-UI-VERIFY]
parallelizable_with: []
allow_paths:
  - .claude/skills/verify-retention/SKILL.md
  - scripts/ui-verify-retention.ps1
  - docs/DELIVERY-CHAINS.md
  - specs/tasks/T5-RETENTION-UI-VERIFY.md
plan_ref: plans/schedule-notice-ui-verification.md
requirements:
  - R1. The skill verify-retention shall name its covered files, a Sync commit, and the driver command of each of its two parts with -Activity .verification.UiVerificationActivity.
  - R2. WHILE the clear of sample-a runs, part 1 shall press system Back and then check that the dialog is open, says Clearing contact info, and has Cancel and Clear contact info off.
  - R3. WHEN that clear ends, part 1 shall check that the dialog is closed and that the whole page is as before, except that sample-a has lost its name and its action and says Contact info cleared.
  - R4. WHILE the clear of sample-b runs, part 2 shall turn the screen to landscape and then check that the dialog still says Clearing contact info with both buttons off.
  - R5. WHEN that clear is rejected, part 2 shall check the whole reason and that both buttons are on. WHEN the screen turns back, it shall check the exact typed word, the reason and both buttons.
  - R6. WHEN Cancel is tapped after the rejection, part 2 shall check that the dialog is closed and that the whole page is as before the clear.
  - R7. IF the dump of a running clear ends more than 14 s after the flow sends the confirm, THEN the part shall stop with an error that does not judge the app, before any check of that dump.
  - R8. Part 2 shall print both rotation settings, restore each by itself at its end, also after a failure, and compare them. IF a setting cannot be read or restored, THEN the part shall end with an error, and the row restored shall not be Met.
  - R9. Each part shall hold one Negative, a Mark before its last tap, and a video row that is Met.
  - R10. The skill row of docs/DELIVERY-CHAINS.md shall name verify-retention, so that selftest gate 9j indexes the new skill.
  - R11. Before each confirm, the flow shall close an open keyboard and check that the action is on and in view. IF dumpsys window does not say whether the keyboard is open, THEN the part shall stop with an error.
  - R12. scripts/ui-verify-retention.ps1 shall equal the powershell block of section Flow of this card, line by line.
forbid:
  - A change under android/, .github/, .claude/hooks/ or .claude/agents/, to another skill, another script, another card or CLAUDE.md
  - A change to docs/DELIVERY-CHAINS.md other than the name verify-retention in the brace list of the skill row
  - Any use of the physical phone, adb kill-server, an adb device call without -s, adb uninstall or pm clear; real tenant data
  - A capture or an APK committed or written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "A caller that clears real contact data: the card that wires the settings page"
  - "200% text and an open keyboard, which T5-RETENTION-LARGE-TEXT checked"
  - "The exact time that is left after a turn, and the other three reasons of a rejection: JVM tests cover them"
acceptance:
  - "A1 [R1][R10] The DoD reads the skill: its front matter names verify-retention, Drive holds both commands, Coverage names each covered file, the Sync commit is an ancestor of HEAD, and no covered file changed after it. The skill row of docs/DELIVERY-CHAINS.md names verify-retention (dod)."
  - "A2 [R2][R3][R4][R5][R6][R7][R8][R9][R11][R12] The DoD compares each line of the flow with section Flow of this card. The flow parses, and PSScriptAnalyzer finds no Error and no Warning in it (dod). A change of section Flow after the registration drops no row, no check and no guard (reviewer-verified against the diff)."
  - "A3 [R2][R3][R7][R9][R11] Attempt evidence holds part 1 on the candidate APK: exit 0, the rows open, typed, busy, cleared, cleared-page, negative and video Met (reviewer-verified against the diff)."
  - "A4 [R4][R5][R6][R7][R8][R9][R11] Attempt evidence holds part 2 on the same APK: exit 0, the rows open, typed, turned, rejected, upright, negative, closed, closed-page, restored and video Met (reviewer-verified against the diff)."
  - "A5 [R2][R4][R5] Attempt evidence states for the pictures busy, turned, rejected and upright whether a text is cut off or covered. A fault of the screen becomes an issue and not a weaker check (reviewer-verified against the diff)."
  - "A6 The full local selftest passes on the candidate commit. Attempt evidence records the commit, the command and the result lines. A failing gate stops the card for an owner decision."
  - "A7 RED first - on the base of this card the DoD exits 1 with [DOD-FAIL] missing .claude/skills/verify-retention/SKILL.md; the exit code and the line are in Attempt evidence."
dod_command: node -e "const fs=require('fs'),os=require('os'),path=require('path'),cp=require('child_process');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const C=String.fromCharCode,N=C(10),D=C(36),A=C(39),B=C(92),H=C(35,35)+' ',rd=p=>fs.readFileSync(p,'utf8').split(C(13,10)).join(N),g=a=>cp.spawnSync('git',a,{encoding:'utf8'});const sp='.claude/skills/verify-retention/SKILL.md',fp='scripts/ui-verify-retention.ps1',dp='scripts/ui-verify-android.ps1',ch='docs/DELIVERY-CHAINS.md',cd='specs/tasks/T5-RETENTION-UI-VERIFY.md';for(const p of [sp,fp,ch,cd])if(!fs.existsSync(p))f('missing '+p);const sk=rd(sp);if(!sk.startsWith('---'+N+'name: verify-retention'+N+'description: '))f('the front matter does not open with name verify-retention and a description');const br=(rd(ch).match(/[.]claude[/]skills[/][{]([^}]*)[}]/)||[])[1]||'';if(!br.split(',').map(s=>s.trim()).includes('verify-retention'))f('the skill row of docs/DELIVERY-CHAINS.md does not name verify-retention');const dr=(sk.split(H+'Drive')[1]||'').split(H+'Flows')[0];for(const r of ['UI verification','Last event: none']){const t='pwsh -NoProfile -File scripts'+B+'ui-verify-android.ps1 -Out '+D+'out -Apk android'+B+'app'+B+'build'+B+'outputs'+B+'apk'+B+'debug'+B+'app-debug.apk -Activity .verification.UiVerificationActivity -Ready '+A+r+A+' -Flow scripts'+B+'ui-verify-retention.ps1';if(!dr.includes(t))f('Drive does not state: '+t)}const cov=sk.split(H+'Launch')[0].split(H+'Coverage')[1]||'',m='android/app/src/main/',v='android/app/src/debug/',k='android/core/src/main/kotlin/nz/myinspection/core/retention/',CV=[m+'kotlin/nz/myinspection/app/feature/settings/retention',k+'TenancyRetentionStatus.kt',k+'ContactRetentionPolicy.kt',v+'AndroidManifest.xml',v+'kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt',v+'kotlin/nz/myinspection/app/verification/RetentionVerification.kt',m+'AndroidManifest.xml',m+'res/values/themes.xml',dp,fp];for(const p of CV){if(g(['cat-file','-e','HEAD:'+p]).status)f('HEAD holds no '+p);const n=p.endsWith('/retention')?'feature/settings/retention/':path.basename(p);if(!cov.includes(n))f('Coverage does not name '+n)}const s1=(sk.match(/Sync commit: .([0-9a-f]{40})./)||[])[1];if(!s1)f('no Sync commit');if(g(['merge-base','--is-ancestor',s1,'HEAD']).status)f('Sync commit '+s1+' is not an ancestor of HEAD');if(g(['diff','--quiet',s1,'HEAD','--'].concat(CV)).status)f('a covered file changed after Sync commit '+s1);const dir=fs.mkdtempSync(path.join(os.tmpdir(),'mi-ret-')),hp=path.join(dir,'harness.ps1'),h=['~p = '+A+path.resolve(fp)+A,'~e = ~null; ~null = [System.Management.Automation.Language.Parser]::ParseFile(~p, [ref]~null, [ref]~e); '+A+'PARSE '+A+' + ~e.Count','~l = Invoke-ScriptAnalyzer -Path ~p -Severity Error, Warning -ExcludeRule PSAvoidUsingWriteHost, PSUseSingularNouns, PSUseApprovedVerbs, PSAvoidUsingEmptyCatchBlock, PSUseShouldProcessForStateChangingFunctions; '+A+'LINT '+A+' + @(~l).Count'].join(N).split('~').join(D);const T=C(96,96,96),bl=((rd(cd).split(N+H+'Flow'+N)[1]||'').split(N+H)[0]).split(N+T+'powershell'+N);if(bl.length!==2)f('section Flow of the card does not hold one powershell block');const W=(bl[1].split(N+T+N)[0]+N).split(N),G=rd(fp).split(N);for(let i=0;i<Math.max(W.length,G.length);i++)if(G[i]!==W[i])f('line '+(i+1)+' of the flow is not that of section Flow: '+(G[i]===undefined?'missing':G[i].slice(0,120)));let r;try{fs.writeFileSync(hp,h+N);r=cp.spawnSync('pwsh',['-NoProfile','-NonInteractive','-File',hp],{encoding:'utf8',timeout:300000})}finally{fs.rmSync(dir,{recursive:true,force:true})}if(r.error||r.status!==0)f('pwsh did not run the harness cleanly, status='+r.status);const L=((r.stdout||'')+(r.stderr||'')).split(N).map(s=>s.trim());for(const w of ['PARSE 0','LINT 0'])if(!L.includes(w))f('expected '+w+'; the harness said '+L.filter(s=>/^(PARSE|LINT) /.test(s)).join(', '));console.log('[DOD-PASS] verify-retention names its two commands and its coverage; no covered file changed after the Sync commit; the flow equals section Flow of the card, parses and lints clean; the skill row names it')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] only when all of these hold. The skill opens with name verify-retention and a description. Drive holds both commands. Coverage names each covered file, and HEAD holds each. The Sync commit is an ancestor of HEAD, and no covered file changed after it. Each line of the flow equals that of section Flow of this card, the flow parses, and PSScriptAnalyzer finds nothing in it. The skill row of docs/DELIVERY-CHAINS.md names verify-retention. It runs no device.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants in the card worktree, one at a time, each must make the DoD exit 1 with a [DOD-FAIL] line. In the flow only - a row is gone; a check of a row is gone; the second guard on the keyboard is gone; the first WaitFor is gone; the limit is 60 s; a line is added at the end. In section Flow only - a line is gone. In both - a lint finding; a syntax error. In the skill - Drive has one command; Coverage drops the fixture; a placeholder Sync commit; another skill name. Also - the skill row drops the skill; a covered file changed after the Sync commit.
sweep: "git grep on 3112ae53 for verify-retention, Retention clear and RetentionVerification: no skill and no script drives the scenario. T5-CLEAR-CONTACT-FIXTURE and T5-RETENTION-LARGE-TEXT leave this check to a verify card that is not registered. docs/DELIVERY-CHAINS.md holds the skill row that gate 9j reads."
doc_sync: At CLOSE, the closing commit on master sets the Sync commit of verify-retention to the squash merge commit. First run git diff --quiet from the old Sync commit to the merge commit over the covered paths of the DoD. IF it does not exit 0, THEN leave the Sync commit and report it.
---

# T5-RETENTION-UI-VERIFY

## Deliverable
Closes issue #708. Its last open point is a device check of a running clear, a rejected clear and a rotation.
- Added: the skill `verify-retention` and its flow `scripts/ui-verify-retention.ps1`, in two parts of one run each.
- Changed: the skill row of `docs/DELIVERY-CHAINS.md`.
- The debug host stays as it is. Its scenario `Retention clear` shows all three states: `sample-a` clears after 15 s, `sample-b` is rejected after 15 s, and a saved run goes on after a rotation.

## Why a skill and not one evidence run
- `.claude/skills/ui-verify/SKILL.md` asks for one verify skill for each interface that has none.
- T5-CLEAR-CONTACT-FIXTURE leaves this check to its own verify card.
- The clear cannot be undone, and the app does not open this screen yet. The card that wires it changes these files and can run the same check again.
- The run records leave a card when it closes. T5-RETENTION-LARGE-TEXT kept its flow in its card only, so no skill tells a later change of this screen to run it.

## Facts read on 3112ae53
- The dialog of `RetentionSettingsScreen` enables the confirm only on the typed word `CLEAR`. While a clear runs, the field, `Cancel` and the confirm are off, and Back does nothing.
- The fixture keeps the open dialog, the typed word and the start of the run in `rememberSaveable`. A turn creates the activity again, and the run keeps its end time.
- While the dialog is open, a dump holds the dialog only. So the flow reads `Last event:` after the dialog has closed.
- The title of the dialog starts with the text of its action. So the flow replaces `Find` of the driver by one that takes whole texts, and the start of a text only where it ends with `*`. `Negative` runs the driver in its own process, which still takes the start of a text.
- One driver step takes 3 to 8 s, so the read of the running clear must be the first dump after the confirm. The clock of the flow starts just before it sends the tap, so a slow tap cannot extend the limit. The flow compares the time as soon as this dump has ended.
- `Enter` of the driver leaves an open keyboard open. System Back would then close the keyboard and not reach the dialog.
- On API 35, `dumpsys window` names a source `type=ime` with `visible=true` or `visible=false`, for an open and for a closed keyboard. The runs of T5-RETENTION-LARGE-TEXT recorded both. So an answer without this source is an error and not a closed keyboard.

## Flow
`scripts/ui-verify-retention.ps1`. The DoD compares the file with this block, line by line:

```powershell
# Flow of .claude/skills/verify-retention. Part 1, -Ready 'UI verification': a clear that succeeds. Part 2, -Ready 'Last event: none': a clear that is rejected, and the screen turns while it runs. scripts/ui-verify-android.ps1 dot-sources it on the index of UiVerificationActivity.
function Find([string]$t) { # a whole text, or its start with * at the end: the title of the dialog starts with the text of its action
  if ($t -eq 'action of sample-b') { $b = $script:ui.SelectSingleNode("//node[@text='Tenancy sample-b']"); return $script:ui.SelectNodes("//node[@text='Clear contact info']") | Where-Object { $b -and (Rect $_)[1] -ge (Rect $b)[3] } | Select-Object -First 1 }
  $x = XPathLiteral $t.TrimEnd('*'); $script:ui.SelectSingleNode($(if ($t.EndsWith('*')) { "//node[starts-with(@text,$x)]" } else { "//node[@text=$x]" })) }
$read = ${function:Dump}; $script:due = 0
function Dump { & $read; if ($script:due -and $sw.Elapsed.TotalSeconds -gt $script:due) { $script:due = 0; throw 'the running clear was read too late, which does not judge the app: run the part again' } } # checked before any check of a row
function Page { Dump; ($script:ui.SelectNodes("//node[@text!='']") | ForEach-Object { $_.text } | Where-Object { $_ -notlike 'Last event: *' }) -join ' / ' } # each text of the page in order, so both tenancies with their state and their action
function Same([string]$id, [string]$want) { $got = Page; $ok = $got -ceq $want; if (-not $ok) { $script:bad++ }; "| $id | $want | $got | $(if ($ok) { 'Met' } else { 'Not Met' }) |" }
function WaitFor([string]$check, [bool]$swipe) { foreach ($n in 1..12) { if ($swipe) { Up }; Dump; if (Check $check) { return }; Start-Sleep 1 }; throw "not reached: $check" }
function Up { Dev shell input swipe 1200 800 1200 300 300; Start-Sleep 1 } # the lower part of the dialog can lie below its edge in landscape
function Ime { # an answer that does not name the keyboard is an error and not a closed keyboard
  $all = [regex]::Matches("$(Dev shell dumpsys window)", 'InsetsSource id=\S+ type=ime frame=\S+(?: visibleFrame=\S+)? visible=(true|false)')
  if (-not $all.Count) { throw 'dumpsys window does not say whether the keyboard is open' }; [bool]($all | Where-Object { $_.Groups[1].Value -eq 'true' }) }
function Confirm([string]$button, [string]$name, [string]$row) { # opens the dialog of one tenancy, types the word and starts its clear, which the fixture ends after 15 s
  Tap $button; Row 'open' "seen:Clear contact info for $name", 'seen:Type CLEAR to confirm.', 'on:Cancel', 'off:Clear contact info'
  $r = Rect $script:ui.SelectSingleNode("//node[@class='android.widget.EditText']"); Dev shell input tap ([int](($r[0] + $r[2]) / 2)) ([int](($r[1] + $r[3]) / 2)); Start-Sleep 1; Enter 'CLEAR'
  if (Ime) { Dev shell input keyevent 4; Start-Sleep 1; if (Ime) { throw 'the keyboard stays open, so Back would close it and not the dialog' } }
  Row 'typed' 'seen:CLEAR', 'seen:Clear contact info', 'on:Clear contact info'; $r = Rect (Find 'Clear contact info'); Mark $row; $script:due = $sw.Elapsed.TotalSeconds + 14; Dev shell input tap ([int](($r[0] + $r[2]) / 2)) ([int](($r[1] + $r[3]) / 2)); Start-Sleep 2 } # the clock starts before the tap, so a slow tap cannot extend the limit
function Turn([int]$to) { Dev shell "settings put system accelerometer_rotation 0; settings put system user_rotation $to"; foreach ($n in 1..8) { Start-Sleep 1; try { SysBars | Out-Null } catch { continue }; if ([bool]($script:sys | Where-Object { $_[2] -eq 2400 }) -eq [bool]$to) { return } }; throw "the screen did not turn to $to" } # Pixel_6 is 1080 x 2400 px, and the bars change their place when it turns
function Rotation { foreach ($k in 'accelerometer_rotation', 'user_rotation') { $v = "$(Dev shell settings get system $k)".Trim(); if ($v -notmatch '^(\d+|null)$') { throw "$k has no value: '$v'" }; "$k $v" } }
if ($Ready -eq 'UI verification') {
  Tap 'Retention clear'; $start = Page; Confirm 'Clear contact info' 'Sample Tenant*' 'busy'; Dev shell input keyevent 4
  Row 'busy' 'seen:Clearing contact info', 'seen:Clear contact info for Sample Tenant*', 'off:Cancel', 'off:Clear contact info'; $script:due = 0
  WaitFor 'has:Last event: Clear sample-a ended'; Row 'cleared' 'no:Clear contact info for*', 'seen:Contact info cleared', 'seen:Tenancy sample-b'
  Same 'cleared-page' ($start -replace 'Sample Tenant[^/]*/ [^/]*/ Clear contact info', 'Tenancy sample-a / Contact info cleared'); Negative 'has:Clearing contact info'; return
}
$kept = @(Rotation); "rotation before: $($kept -join ', ')"; $stop = @(); $lost = @()
try {
  Turn 0; Tap 'Retention clear'; $start = Page; Confirm 'action of sample-b' 'Tenancy sample-b?' 'turned'; Turn 1; Up
  Row 'turned' 'seen:Clearing contact info', 'off:Cancel', 'off:Clear contact info'; $script:due = 0
  WaitFor 'has:Contact info was not cleared. 12 months have not passed since this tenancy ended.' $true
  Row 'rejected' 'seen:Contact info was not cleared. 12 months have not passed since this tenancy ended.', 'no:Clearing contact info', 'on:Cancel', 'on:Clear contact info'
  Turn 0; Row 'upright' 'seen:Clear contact info for Tenancy sample-b?', 'seen:CLEAR', 'seen:Contact info was not cleared. 12 months have not passed since this tenancy ended.', 'on:Cancel', 'on:Clear contact info'; Negative 'no:Clear contact info for'
  Mark 'closed'; Tap 'Cancel'; Row 'closed' 'has:Last event: Clear sample-b ended', 'no:Clear contact info for*'; Same 'closed-page' $start
} catch { $stop = @("$_"); throw } finally { # each setting by itself, so that one failure does not keep the other one changed
  foreach ($s in $kept) { try { Dev shell "settings $(if ($s -like '* null') { "delete system $(($s -split ' ')[0])" } else { "put system $s" })" } catch { $lost += "$s is not restored: $_" } }
  Start-Sleep 1; $now = try { @(Rotation) -join ', ' } catch { $lost += "$_"; 'unknown' }
  if ($now -ne ($kept -join ', ')) { $lost += "the settings are $now" }; $ok = -not $lost; if (-not $ok) { $script:bad++ }; "| restored | $($kept -join ', ') | $now | $(if ($ok) { 'Met' } else { 'Not Met' }) |"
  if ($lost) { throw ($stop + $lost -join '; ') }
}
```

| Part | `-Ready` | End state | Its `negative` |
|---|---|---|---|
| 1 | `UI verification` | `Contact info cleared` on the first tenancy | claims `Clearing contact info` after the end |
| 2 | `Last event: none` | No dialog, and both tenancies unchanged | claims that no dialog is open |

## Device runs (A3 to A5)
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. If an adb server runs, stop and ask its owner. Do not run `adb devices`: it starts a server.
2. Build once from the card worktree with the Launch build command of verify-main-screen. Both parts install this APK.
3. Run both Drive commands, each with a new output directory outside every worktree. When both exit 0, commit the skill, the flow and the skill row as the commit C, without a change after the runs.
4. In the next commit, set the Sync commit to C. No covered file changes after C. At CLOSE, follow `doc_sync`.
5. Look at each picture. Record in Attempt evidence the serial, the API level, the APK sha256, each output row and both exit codes.

This card changes no code of the app, so the screen has no state before and after. One APK is enough.

The drafter ran no emulator, so no row has run on a device. The lane may correct a step, a wait or the point of a swipe, and then changes section Flow in the same commit. It does not drop a row, a check or a guard, and it does not raise the limit of 14 s.
IF a part stops because the running clear was read too late, THEN run it again when the host is less busy. IF it stops three times, THEN the lane stops and reports.

## Order
- After T4-SCHEDULE-UI-VERIFY, which changes the same skill row. T2-NOTICE-UI-VERIFY also changes that row, so this card runs before or after it.
- It shares no file with T4-SCHEDULE-FIRST-INSPECTION, T4-SCHEDULE-BUTTON-SIZE or T2-CAP2-UI-BACK-ARROW.
- One emulator check runs at a time.

## Selftest before merge
`CLAUDE.md` exempts only the skill files and `scripts/ui-verify-main-screen.ps1` from the full selftest. `scripts/ui-verify-retention.ps1` is not exempt.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit. It is not part of `dod_command`, because aidlc stops a DoD after 9 minutes.
IF the owner extends the exemption to this file before the start, THEN A6 follows the new text of `CLAUDE.md`.

## Size estimate
The prototype changes 78 lines by `git diff --numstat`: the skill 36, the flow 40 and `docs/DELIVERY-CHAINS.md` 2. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
2026-12-24, without a device:
- The whole DoD ran in a scratch clone of 335a660e with this card. On the base it exited 1 with the line of A7. With the skill, the flow, the skill row and a real Sync commit it exited 0. Each of 38 mutants made it exit 1, those of `hygiene` included.
- The flow ran against a small model of the scenario, with the functions of the driver except `Dump`, `Dev`, `Shot`, `SysBars`, `Mark` and `Negative`. Both parts ended with each row Met, with dumps of 3, 5 and 8 s, with an open keyboard, and part 2 also from landscape. With dumps of 14 s both parts stopped with the error of R7. They also did so with dumps of 8 s and a confirm that returned 5 s late. The model says nothing about the real time of a step.
- On a faulty model a part ended with a Not Met row or an error. The faults: `Cancel` stays on, Back closes the running dialog, the keyboard stays open, the screen does not turn, the turn closes the dialog, loses the run or changes the typed word, the rejection clears the contact or gives another reason, the other tenancy changes, and the settings are not restored.
- Part 2 restored the rotation settings of the model also after an error. When one restore failed, it still set the other one. After a failed restore, and after one that the device ignored, the row `restored` was Not Met, and the part ended with an error.
- With an empty answer of `dumpsys window` both parts stopped. A recorded answer of API 35 with a closed keyboard passed, and one with an open keyboard stopped the part.
- Not run: the emulator and the selftest.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root. aidlc runs it under `cmd.exe` as one `node -e` script. It writes a parse and lint harness to a new directory under the system temporary directory and deletes it. It needs PSScriptAnalyzer.
- Expected exit code: 0
- Assertion: see `dod_assert`.
