---
id: T0-UI-VERIFY-DRIVER
title: The verify-main-screen emulator driver runs from scripts/ui-verify-android.ps1 with explicit activity, readiness and flow inputs, and the skeleton check keeps its rows
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - scripts/ui-verify-android.ps1
  - scripts/ui-verify-main-screen.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T0-UI-VERIFY-DRIVER.md
requirements:
  - R1. The driver scripts/ui-verify-android.ps1 shall take -Apk, -Activity, -Ready and -Flow as mandatory inputs of a run, and -Assert as the mandatory input of an assert call.
  - R2. WHEN a run starts, the driver shall start nz.myinspection.app/<Activity>, wait until three dumps in a row show the -Ready text, and then dot-source the -Flow script.
  - R3. The driver shall keep every line of the base driver block of verify-main-screen, except the parameter line and the seven flow lines, with only the changes that section Design lists.
  - R4. The flow file scripts/ui-verify-main-screen.ps1 shall run the 13 steps of the base flow in their order, with the negative check through Negative and the video mark through Mark.
  - R5. WHEN a flow calls Negative <check>, the driver shall run itself with -Assert <check> on the last dump, and shall report the row negative Met only for exit 1 with ASSERT FALSE <check>.
  - R6. IF a flow never calls Mark, THEN the driver shall report the video row as Unverified.
  - R7. verify-main-screen shall run the driver script with the skeleton inputs, shall hold no copy of the driver, shall name both scripts under Coverage, and shall name the after-run commit as Sync commit.
  - R8. WHEN the skeleton check runs with the base driver block and with the candidate scripts on one APK, both runs shall exit 0, with equal row checks and observations, every row Met and job 0 left.
  - R9. The two new scripts shall add no PSScriptAnalyzer finding of Error or Warning severity under the rule exclusions of selftest gate 7.
  - R10. The device runs shall use the headless Pixel_6 AVD as emulator-5580, name that serial on every adb device call, keep captures outside every worktree, and stop each process they start by pid.
forbid:
  - A change under android/, .github/, .claude/hooks/, .claude/agents/, another skill, another card or CLAUDE.md, or any change to the AIDLC repository
  - A driver behaviour beyond the inputs, Negative and Mark of section Design; a finding against other driver code becomes a follow-up issue
  - adb uninstall, pm clear, adb kill-server, an adb device call without -s, or any use of the physical phone RFCW50M8MXA; real property, tenant or account data
  - Committing a capture or an APK, or writing one inside any worktree of this repository (the ignored Gradle output under android/app/build is allowed)
non_goals:
  - "The debug host activity, the Schedule and Notice fixtures and their verify skills: cards 2 to 6 of the issue 656 solution"
  - "Moving the Drive paragraph that describes the driver out of verify-main-screen; later verify skills point to it"
  - "A device-free test of the device guards (adb server, port, installed hash, qemu ownership, cleanup); the DoD pins their text and the device pair runs them"
  - "Changing T2-CAPTURE-UI, whose allow_paths name this SKILL.md but not scripts/ui-verify-main-screen.ps1; that becomes a follow-up issue"
  - "The DoDs of the merged cards T0-MAIN-SCREEN-SEEN-EDGES and T0-MAIN-SCREEN-SEEN-API33, which read the driver block that this card deletes"
acceptance:
  - "A1 [R1][R3][R4][R7][R9] The DoD passes. The driver keeps the base block text of section Design in order, takes the four run inputs as mandatory, and holds no flow text. The flow file holds the 13 steps. Both scripts parse and lint clean, and the skill names the script, Coverage and Sync commit (dod)."
  - "A2 [R5] The DoD runs the driver with -Assert on a crafted dump: on:Export PDF exits 1 with ASSERT FALSE on:Export PDF, off:Export PDF exits 0, and seen:Export PDF exits 3 (dod)."
  - "A3 [R8] Attempt evidence holds the before run (base block of commit d0343f5b) and the after run (the Drive command), each with its exit code, APK sha256, row results and job line; row lines are equal with hashes and seconds masked (reviewer-verified against the diff)."
  - "A4 [R6] The after run shows the video row Met with the step-3 mark; a flow without Mark is Unverified by the video check text of the driver (reviewer-verified against the diff)."
  - "A5 [R10] Attempt evidence names the serial, API level, capture directory, the adb server state before and after, and the processes each run ended; git ls-files lists no capture or APK (reviewer-verified against the diff)."
  - "A6 [R2][R7] Drive states (a) the run command with -Activity, -Ready and -Flow, (b) that the driver starts the activity, waits for the -Ready text and dot-sources the flow, (c) the flow functions Row, Tap, Enter, Negative and Mark, (d) that no Mark makes the video row Unverified, (e) that only Row, Negative or a thrown error changes the exit code (reviewer-verified against the diff)."
  - "A7 The full local selftest passes on the candidate commit. Attempt evidence records the commit, the command and the result lines. A failing gate stops the card for an owner decision."
  - "A8 RED first - on base the DoD exits 1 with [DOD-FAIL] missing scripts/ui-verify-android.ps1; the exit code and the line are in Attempt evidence."
dod_command: node -e "const fs=require('fs'),os=require('os'),path=require('path'),cp=require('child_process');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const C=String.fromCharCode,N=C(10),D=C(36),Q=C(34),A=C(39),B=C(92),F=C(96,96,96),q=s=>A+s+A,u=(s,a,b)=>s.split(a).join(b);const dp='scripts/ui-verify-android.ps1',fp='scripts/ui-verify-main-screen.ps1',sp='.claude/skills/verify-main-screen/SKILL.md';for(const p of [dp,fp,sp])if(!fs.existsSync(p))f('missing '+p);const rd=t=>u(t,C(13),''),drv=rd(fs.readFileSync(dp,'utf8')),sk=rd(fs.readFileSync(sp,'utf8')),g=a=>cp.spawnSync('git',a,{encoding:'utf8'});if(sk.includes(F+'powershell'))f('the skill still holds a powershell block');if(!sk.includes('pwsh -NoProfile -File scripts'+B+'ui-verify-android.ps1 -Out '+D+'out -Apk android'+B+'app'+B+'build'+B+'outputs'+B+'apk'+B+'debug'+B+'app-debug.apk -Activity .MainActivity -Ready '+q('Walking skeleton')+' -Flow scripts'+B+'ui-verify-main-screen.ps1'))f('Drive does not name the driver command with -Activity, -Ready and -Flow');const cov=(sk.split('## Launch')[0].split('## Coverage')[1]||'');for(const p of [dp,fp])if(!cov.includes(path.basename(p)))f('Coverage does not name '+p);const s1=(sk.match(/Sync commit: .([0-9a-f]{40})./)||[])[1];if(!s1)f('no Sync commit');if(g(['merge-base','--is-ancestor',s1,'HEAD']).status||g(['cat-file','-e',s1+':'+dp]).status)f('Sync commit '+s1+' is not an ancestor of HEAD that holds '+dp);if(g(['diff','--quiet',s1,'HEAD','--',dp,fp,'android/app/src/main/AndroidManifest.xml','android/app/src/main/res/values/themes.xml','android/app/src/main/kotlin/nz/myinspection/app/MainActivity.kt','android/app/src/main/kotlin/nz/myinspection/app/skeleton']).status)f('a covered file changed after Sync commit '+s1);for(const s of ['Walking skeleton','MainActivity','Export PDF','Example Street','Sample wall','597D'])if(drv.includes(s))f('the driver holds flow text '+s);const o0=g(['show','d0343f5bccb3efd259665f250cbc39e4811a3f2d:'+sp]);if(o0.status)f('git cannot read the base skill');const b=rd(o0.stdout).split(F+'powershell'+N)[1].split(N+F)[0].split(N).map(l=>u(u(l,'| ? ','| Where-Object '),'| '+C(37)+' ','| ForEach-Object '));if(b.length!==46)f('the base block has '+b.length+' lines, expected 46');b[24]=u(b[24],'nz.myinspection.app/.MainActivity',Q+'nz.myinspection.app/'+D+'Activity'+Q);b[25]=u(b[25],q('Walking skeleton'),D+'Ready');b[41]=u(b[41],D+'ok = -not',D+'ok = '+D+'mark -and -not');b[42]=u(u(b[42],'step-3 tap',D+'mark tap'),'at step-3 ','at '+D+'mark ');const ng=[u(u(u(b[33],q('ASSERT FALSE on:Export PDF'),Q+'ASSERT FALSE '+D+'c'+Q),q('on:Export PDF'),D+'c'),'{ '+D+'bad++ }','{ '+D+'script:bad++ }'),u(b[34],'on:Export PDF must',D+'c must'),'script:at = [Math]::Round('+D+'sw.Elapsed.TotalSeconds, 1)'];const ex=[].concat(b.slice(1,11),ng,b.slice(11,13),[D+'Flow = (Resolve-Path -LiteralPath '+D+'Flow).Path'],b.slice(13,30),['. '+D+'Flow; '+D+'cut = Rec'],b.slice(37));let at=0;for(const e of ex){const i=drv.indexOf(e,at);if(i<0)f('the driver lost or moved this base text: '+e.slice(0,90));at=i+e.length}const W=['Row '+q('base')+' '+[q('has:Walking skeleton'),q('has:Address'),q('has:Start inspection'),q('no:Export PDF')].join(', '),'Row '+q('visible')+' '+[q('seen:Walking skeleton'),q('seen:Address')].join(', '),'Tap '+q('Address'),'Enter '+q('1 Example Street'),'Tap '+q('Start inspection'),'Row '+q('step-1')+' '+[q('has:1 Example Street'),q('has:Started '),q('has:Item'),q('has:Take photo'),q('off:Export PDF')].join(', '),'Negative '+q('on:Export PDF'),'Tap '+q('Item'),'Enter '+q('Sample wall'),'Row '+q('step-2')+' '+[q('has:Sample wall'),q('off:Export PDF')].join(', '),'Mark '+q('step-3'),'Tap '+Q+D+'([char]0x597D)'+Q,'Row '+q('step-3')+' '+[q('has:Sample wall'),q('on:Export PDF')].join(', ')];const ad=path.resolve(dp),af=path.resolve(fp),dir=fs.mkdtempSync(path.join(os.tmpdir(),'mi-drv-')),hp=path.join(dir,'harness.ps1');const h=['~e = ~null; ~null = [System.Management.Automation.Language.Parser]::ParseFile('+q(ad)+', [ref]~null, [ref]~e); '+q('PARSE-DRIVER ')+' + ~e.Count','~e = ~null; ~fa = [System.Management.Automation.Language.Parser]::ParseFile('+q(af)+', [ref]~null, [ref]~e); '+q('PARSE-FLOW ')+' + ~e.Count','~cm = Get-Command -Name '+q(ad),'foreach (~p in '+['Apk','Activity','Ready','Flow'].map(q).join(', ')+') { '+q('MAND ')+' + ~p + '+q('=')+' + ~cm.Parameters[~p].ParameterSets['+q('Run')+'].IsMandatory }',q('MAND Assert=')+' + ~cm.Parameters['+q('Assert')+'].ParameterSets['+q('Assert')+'].IsMandatory','foreach (~k in ~fa.FindAll({ param(~n) ~n -is [System.Management.Automation.Language.CommandAst] }, ~true)) { '+q('FLOW ')+' + ~k.Extent.Text }','~lint = foreach (~s in '+q(ad)+', '+q(af)+') { Invoke-ScriptAnalyzer -Path ~s -Severity Error, Warning -ExcludeRule PSAvoidUsingWriteHost, PSUseSingularNouns, PSUseApprovedVerbs, PSAvoidUsingEmptyCatchBlock, PSUseShouldProcessForStateChangingFunctions }; '+q('LINT ')+' + @(~lint).Count'].join(N).split('~').join(D);const x=u('<hierarchy><node text=^^ bounds=^[0,0][1080,2400]^><node text=^Export PDF^ clickable=^true^ enabled=^false^ bounds=^[10,300][300,360]^/></node></hierarchy>','^',Q);let r,as=[];try{fs.writeFileSync(hp,h+N);fs.writeFileSync(path.join(dir,'ui.xml'),x);r=cp.spawnSync('pwsh',['-NoProfile','-NonInteractive','-File',hp],{encoding:'utf8',timeout:300000});for(const c of ['on:Export PDF','off:Export PDF','seen:Export PDF'])as.push(cp.spawnSync('pwsh',['-NoProfile','-NonInteractive','-File',ad,'-Out',dir,'-Assert',c],{encoding:'utf8',timeout:60000}))}finally{fs.rmSync(dir,{recursive:true,force:true})}if(r.error||r.status!==0)f('pwsh did not run the harness cleanly, status='+r.status+(r.error?' '+r.error.message:''));const L=((r.stdout||'')+(r.stderr||'')).split(N).map(s=>s.trim());for(const k of ['PARSE-DRIVER 0','PARSE-FLOW 0','MAND Apk=True','MAND Activity=True','MAND Ready=True','MAND Flow=True','MAND Assert=True','LINT 0'])if(!L.includes(k))f('expected '+k+'; the harness said '+L.filter(s=>/^(PARSE|MAND|LINT)/.test(s)).join(', '));const fl=L.filter(s=>s.startsWith('FLOW ')).map(s=>s.slice(5));for(let i=0;i<Math.max(fl.length,W.length);i++)if(fl[i]!==W[i])f('flow command '+(i+1)+' is '+(fl[i]||'missing')+', expected '+(W[i]||'nothing'));const o=a=>((a.stdout||'')+(a.stderr||'')).trim();if(as[0].status!==1||o(as[0])!=='ASSERT FALSE on:Export PDF')f('-Assert on:Export PDF gave exit '+as[0].status+', '+o(as[0]));if(as[1].status!==0)f('-Assert off:Export PDF gave exit '+as[1].status+', '+o(as[1]));if(as[2].status!==3||!o(as[2]).startsWith('ASSERT REFUSED seen:Export PDF'))f('-Assert seen:Export PDF gave exit '+as[2].status+', '+o(as[2]));console.log('[DOD-PASS] the driver keeps the base block apart from the named inputs, parses and lints clean, takes -Activity, -Ready and -Flow as mandatory, and answers -Assert; the flow file holds the 13 skeleton steps; the skill runs the script')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] only when all of these hold. The skill holds no driver block and names the driver command. Coverage names both scripts. The Sync commit is an ancestor of HEAD, holds the driver, and no covered file changed after it. The driver holds no flow text. It keeps the base block lines of commit d0343f5b, with the changes of section Design, in order. Both scripts parse, and PSScriptAnalyzer finds nothing in them. -Apk, -Activity, -Ready, -Flow and -Assert are mandatory. The flow file holds the 13 steps. -Assert gives exit 1, 0 and 3. On base the check exits 1 with [DOD-FAIL] missing scripts/ui-verify-android.ps1. It runs no device.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in the card worktree, one at a time. Restore each file by SHA-256 before the next mutant. The unchanged files must pass. Each mutant must make the DoD exit 1 with its [DOD-FAIL] line. The mutants - hard-code the activity; hard-code the readiness text; drop Mandatory from -Activity, -Ready or -Flow; drop the adb server refusal, the port refusal, the installed-APK hash check, the qemu ownership check, the per-call emulator check, the Covered term or one root edge of seen, KILL_ON_JOB_CLOSE, StopJob, the job-left probe or the settle throw; make Negative accept any exit; drop the Mark term of the video check; drop the flow path resolution or the dot-source; let -Assert take seen; add a lint finding; drop or change a flow step; put a driver block back in the skill; drop -Ready from Drive; drop the driver from Coverage; keep the old Sync commit; change a covered file after the Sync commit.
sweep: "rg over the checkout on 54215cf3 for verify-main-screen, drive.ps1 and Sync commit: only this SKILL.md teaches the driver (Launch, Drive, Flows, Cleanup). docs/DELIVERY-CHAINS.md and docs/TASK-BOARD.md name the skill only. No script, test or workflow reads the driver block. aidlc cards impact: T2-CAPTURE-UI (todo) declares the SKILL.md."
doc_sync: None after merge. The aidlc loop does not run post-merge.ps1 r5 or update docs/TASK-BOARD.md.
---

# T0-UI-VERIFY-DRIVER

## Deliverable
The emulator driver of verify-main-screen runs from `scripts/ui-verify-android.ps1`, and the skeleton check keeps every row.
- The driver takes `-Activity`, `-Ready` and `-Flow` as explicit inputs, beside `-Out`, `-Serial` and `-Apk`.
- `scripts/ui-verify-main-screen.ps1` holds the skeleton flow.
- `verify-main-screen` runs the script and holds no copy of the driver.
- A before and after pair on the emulator shows equal rows.

## Why
GitHub issue 656: no device check covers the Schedule and Notice screens. The owner asked Codex to design the solution on 2026-12-20.
That solution has six cards in order. This card is card 1: later verify skills reuse this driver with their own activity, readiness text and flow.
Today the driver is a code block inside `.claude/skills/verify-main-screen/SKILL.md`, and its activity, readiness text and flow are fixed.

## Facts read on 54215cf3
- The Drive block of `SKILL.md` is 46 lines, unchanged since `d0343f5b` (T0-MAIN-SCREEN-SEEN-API33).
- Launch asks to save that block as `$out\drive.ps1`. Drive runs it with `-Out` and `-Apk`.
- The block starts `nz.myinspection.app/.MainActivity` and waits for `Walking skeleton`. Its lines 31 to 37 are the flow.
- Line 34 runs the negative check through `$PSCommandPath -Assert`. Line 37 sets `$at` for the video check.
- `scripts/` holds no `ui-verify-*` file. Selftest gates 1 and 7 parse and lint every `scripts/*.ps1`.
- The base block has 11 `PSAvoidUsingCmdletAliases` warnings (`?` and `%`), and no Error.
- `T2-CAPTURE-UI` (todo) lists `verify-main-screen/SKILL.md` in its allow_paths. It replaces the skeleton screen and its flow.

## Design
The driver is the base block with these changes, and no other change:
1. A `#requires -Version 7` line and two comment lines open the file. They name no flow text.
2. The parameter line has two sets. `Run` makes `-Apk`, `-Activity`, `-Ready` and `-Flow` mandatory. `Assert` makes `-Assert` mandatory.
3. The aliases `?` and `%` read `Where-Object` and `ForEach-Object`, so the file adds no lint warning.
4. After `Row`, a new line defines `Negative` and `Mark`.
   `Negative <check>` holds base lines 34 and 35, with `$c` for the check and `$script:bad`.
   `Mark <row>` sets `$script:at` from `$sw` as line 37 did, and `$script:mark`.
5. `$Flow = (Resolve-Path -LiteralPath $Flow).Path; ` precedes the adb server check. A wrong path stops the run before the job starts. An assert call that falls through stops there too.
6. `am start -W -n "nz.myinspection.app/$Activity"` replaces the fixed activity.
7. The settle loop reads `Find $Ready` in place of `Find 'Walking skeleton'`.
8. `. $Flow; $cut = Rec` replaces the seven flow lines.
9. The video check reads `$ok = $mark -and -not $recErr ...`. The video row reads `the $mark tap` and `recorder at $mark`.

`ui-verify` defines the Sync commit as the base-branch commit of the last confirmed check.
Card PRs are squash-merged here, so the after-run commit C never reaches master. As in T0-MAIN-SCREEN-INSETS, the Sync commit names C.
The squash commit on master carries the covered files of C unchanged. The DoD's ancestor check holds before merge only.
The commit that sets the Sync commit names C in its subject. The squash commit message then records C on master.

The flow file holds a comment line, base lines 31 to 33, `Negative 'on:Export PDF'`, base line 36, and base line 37.
In line 37, `Mark 'step-3'` replaces the `$at` statement, and `$cut = Rec` moves to the driver.
A flow may also call `Dev`, `Dump` and `Check`. Cards 5 and 6 of the issue 656 solution can send Back with `Dev shell input keyevent 4`.

The skill changes in four places. Coverage gains one line for both scripts. Launch drops the save step.
Drive gives the run command and one line on the inputs and the flow functions. Flows names the flow file.
The Sync commit becomes the commit of the after run.

## Device pair (A3, A4, A5)
1. Before each run, check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
2. Build once, from the card worktree: the Launch build command of the skill. No app file changes, so both runs install this one APK.
3. Before: save the Drive block of `git show d0343f5b:.claude/skills/verify-main-screen/SKILL.md`, without its fences, as `<out>\before\drive.ps1`. Run it with `-Out <out>\before -Apk <apk>`.
4. Commit the scripts and the skill edits as commit C. After: run the Drive command of the candidate skill with `-Out <out>\after`.
5. In a later commit, set the Sync commit to C, with C in the commit subject. No covered file changes after C.
6. Compare the row lines of the two run logs, with sha256 values and seconds masked. Look at each screenshot.
7. After `aidlc card attempt` records the success, keep the captures with `aidlc evidence retain`, as ui-verify says.
The skeleton check refuses a running adb server, so A3 cannot run while another lane holds the emulator.

## Selftest before merge
`CLAUDE.md` asks for a full local selftest before a meta-layer change merges. `scripts/` and `.claude/` are meta layer.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit, with the PowerShell tool (L17).
It is not part of `dod_command`: aidlc stops a DoD after 9 minutes.
A7 needs `selftest: PASS`. If a gate fails, run that gate with `-Only` on the candidate and on the base commit, in separate scratch checkouts.
Record both results, then stop for an owner decision. A failure that the base also shows is evidence for that decision, not a pass.

## Size estimate
The prototype on 54215cf3 changes 109 lines: 58 in `SKILL.md` (6 added, 52 deleted), 44 in the driver, 7 in the flow.
The orchestrator registers this card on master before the run. The PR diff against its merge base then holds only the run edits of this file.
The whole PR counts, run records included, against the budget of 150. That leaves 41 lines for the run edits of this card file.
Keep Attempt evidence to at most 35 appended lines: one item table, one row table for both runs, and short lines.
IF the whole PR exceeds 150 added plus deleted lines, THEN the lane stops before ship and asks the owner.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: `dod_command` above, from the checkout root. aidlc runs it under cmd.exe as one `node -e` script.
  Its payload holds no `"`, `%`, `$`, backtick or backslash; those come from `String.fromCharCode`.
  It writes a harness and a crafted `ui.xml` to a new directory under the system temporary directory, and deletes it.
  It reads the base block from commit `d0343f5b` with `git show`. It needs PSScriptAnalyzer, which this host has (1.25.0).
- Expected exit code: 0
- Assertion: see `dod_assert`.

## PR summary
### What
The verify-main-screen emulator driver moves into `scripts/ui-verify-android.ps1`. Its activity, readiness text and flow become inputs.

### Why / Intent
GitHub issue 656, card 1 of 6. The Schedule and Notice verify skills reuse the driver with their own inputs.

### How / Behaviour
The flow moves to `scripts/ui-verify-main-screen.ps1`. `Negative` and `Mark` carry the negative check and the video mark. Every other driver line is unchanged.

### System impact
Two new scripts and the skill change. No app code, workflow or hook changes.

### Security
No secrets or real data. The emulator runs use made-up text.

### Tests and review
The DoD pins the base driver text, the inputs, the flow and `-Assert`. A before and after emulator pair shows equal rows. R3 reviews the candidate.

### Risk
Low. The base and candidate runs gave the same rows on one APK.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 656.

### Docs
Launch, Drive, Flows and Coverage of verify-main-screen state the script, its inputs and the flow file.

## Attempt evidence

| Item | Proof | Result |
|---|---|---|
| A1, A2 | `dod_command` from the worktree root on the candidate | exit 0, `[DOD-PASS] the driver keeps the base block ...` |
| A3 | Device pair below: base block of `d0343f5b`, then the Drive command at C `b1654662`, one APK | both exit 0; both logs give the 7 row lines below, byte-equal (diff exit 0) with sha256 values and seconds masked as H and N |
| A4 | After run video row; driver line `$ok = $mark -and -not $recErr ...` | Met, recorder at step-3 alive, 47.7 s against the 39.6 s mark; no `Mark` leaves `$mark` empty, so the row reads Unverified |
| A5 | Device facts below; `git ls-files` on the candidate | no png, mp4 or apk tracked |
| A6 | Drive section of `SKILL.md` | (a) to (e) stated in its second paragraph |
| A7 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on `b7ef5af4` | `selftest: PASS`, 5 shards exit 0, all 17 gates, 1100.2 s wall |
| A8 | `dod_command` on base `f23b4ded` | exit 1, `[DOD-FAIL] missing scripts/ui-verify-android.ps1` |
| A8 behavioural | The `dod_command` text from `const W=[` on, with the earlier asserts cut. It runs the harness (parse, parameter sets, lint, flow commands) and the three `-Assert` driver runs. Stubs in a scratch worktree at `d0cada59`: the base block of `d0343f5b` as the driver, an empty flow file | stubs: exit 1, `[DOD-FAIL] expected MAND Apk=True; the harness said PARSE-DRIVER 0, PARSE-FLOW 0, MAND Apk=, MAND Assert=, LINT 11`; candidate: exit 0 |
| hygiene | 31 mutants of field `hygiene`, one at a time, each file restored by SHA-256 (M31 as a commit in a scratch worktree) | 31 killed with their `[DOD-FAIL]` line; the unchanged files pass |

| Run | Exit | APK sha256 | Rows | Job | Processes ended by the run |
|---|---|---|---|---|---|
| before | 0 in 117 s | `42228df9a4284609b1dc60fa114e8e8bb82cf61fc154de320f7da78aa2a13bc9` | base, visible, step-1, negative, step-2, step-3, video: Met | 0 left | adb 26288, emulator 39076, conhost 41548 and 32332, qemu-system-x86_64-headless 25124, crashpad_handler 38656, netsimd 2984 |
| after | 0 in 114 s | same file, installed hash equal | the same 7 rows Met | 0 left | adb 42160, emulator 14972, conhost 35468 and 16000, qemu-system-x86_64-headless 16908, crashpad_handler 30160, netsimd 2284; cmd 9956 ended before cleanup |

| Row | Checks | Observations | Capture | Result |
|---|---|---|---|---|
| base | has:Walking skeleton, has:Address, has:Start inspection, no:Export PDF | has:Walking skeleton=True, has:Address=True, has:Start inspection=True, no:Export PDF=True | base.png sha256 H | Met |
| visible | seen:Walking skeleton, seen:Address | seen:Walking skeleton=True, seen:Address=True | visible.png sha256 H | Met |
| step-1 | has:1 Example Street, has:Started , has:Item, has:Take photo, off:Export PDF | has:1 Example Street=True, has:Started =True, has:Item=True, has:Take photo=True, off:Export PDF=True | step-1.png sha256 H | Met |
| negative | on:Export PDF must exit 1 | exit 1, ASSERT FALSE on:Export PDF | negative.png sha256 H | Met |
| step-2 | has:Sample wall, off:Export PDF | has:Sample wall=True, off:Export PDF=True | step-2.png sha256 H | Met |
| step-3 | has:Sample wall, on:Export PDF | has:Sample wall=True, on:Export PDF=True | step-3.png sha256 H | Met |
| video | finished file that lasts to the step-3 tap (N s) | N s, recorder at step-3 alive, at the end gone, error:  | video.mp4 sha256 H | Met |

Device: emulator-5580, headless Pixel_6 AVD, API 35, cold boot in 37 s and 34 s. The APK was built once at C with the Launch build command.
Captures: `%TEMP%\claude\s\153027194210\scratchpad\uvd\before` and `...\after`, outside every worktree. The before driver is `before\drive.ps1`, sha256 `607e9730`.
adb server: nothing listened on 5037, 5580 or 5581 before and after each run.
