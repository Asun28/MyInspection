---
id: T0-UI-VERIFY-ORDER-COUNT
title: The Android verify driver gains the checks once and above, for Row and -Assert
status: todo
depends_on: [T0-UI-VERIFY-DRIVER, T0-UI-VERIFY-HOST]
parallelizable_with: []
allow_paths:
  - scripts/ui-verify-android.ps1
  - scripts/ui-verify-android-checks.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - plans/schedule-notice-ui-verification.md
  - specs/tasks/T0-UI-VERIFY-ORDER-COUNT.md
plan_ref: plans/schedule-notice-ui-verification.md
requirements:
  - R1. WHEN a check once:<text> runs, the driver shall hold it true only when exactly one node of the dump has a text that starts with <text>.
  - R2. WHEN a check above:<first>|<second> runs, the driver shall hold it true only when each operand starts exactly one node text, both nodes have positive width and height, and the first bottom is at or above the second top.
  - R3. The driver shall answer once and above in Row and in -Assert, so that Negative can assert either one false.
  - R4. The driver shall keep the checks has, no, on, off and seen unchanged, and -Assert shall still refuse seen with exit 3.
  - R5. scripts/ui-verify-android-checks.ps1 shall run the 18 cases of section Design through -Assert on one crafted dump, print one CASE line per case, and exit 1 when a case fails.
  - R6. verify-main-screen shall state once, above, the kinds -Assert takes and the checks script, and its Sync commit shall name the commit of the skeleton run on this driver.
  - R7. The plan shall name this card between cards 4 and 5 of its Order of work, keep the six cards in their order, and list the files of this card.
  - R8. WHEN the proof flow of section Device runs drives Host check, its true rows and its negative row shall be Met and its row reversed Not Met, so that the run exits 2.
  - R9. The device runs shall use the headless Pixel_6 AVD as emulator-5580, name that serial on every adb device call, keep captures outside every worktree, and stop each process they start by pid.
forbid:
  - A change under android/, .github/, .claude/hooks/, .claude/agents/, another skill, another card or CLAUDE.md, or any change to the AIDLC repository
  - A change to scripts/ui-verify-main-screen.ps1, or a driver change beyond the three lines of section Design
  - adb uninstall, pm clear, adb kill-server, an adb device call without -s, or any use of the physical phone RFCW50M8MXA; real property, tenant or account data
  - Committing a capture, an APK or the proof flow, or writing one inside any worktree of this repository (the ignored Gradle output under android/app/build is allowed)
non_goals:
  - "The Schedule and Notice flows that use the new checks: T4-SCHEDULE-UI-VERIFY and T2-NOTICE-UI-VERIFY"
  - "A lookup by content-desc or resource id. Find, once and above read the text attribute only"
  - "A visibility test inside once or above. A flow adds seen where visibility matters"
  - "A device-free test of Row. The proof flow drives Row on the emulator"
  - "Changing T2-CAPTURE-UI, whose allow_paths name this SKILL.md; whichever card runs later merges the other's edit"
acceptance:
  - "A1 [R1][R2][R3][R4][R5] The DoD runs scripts/ui-verify-android-checks.ps1 on the crafted dump of section Design. Its 18 CASE lines are the cases of section Design in order, each PASS, and it ends with [UI-CHECKS-PASS] 18 cases (dod)."
  - "A2 [R5] The driver and the checks script parse, and PSScriptAnalyzer finds no Error or Warning in them under the rule exclusions of selftest gate 7 (dod)."
  - "A3 [R6] Drive states once, above, the kinds -Assert takes and the checks script. The Sync commit is an ancestor of HEAD, and no covered file changed after it (dod)."
  - "A4 [R7] The Order of work names the seven card ids in order (dod). Files that change and Proof name this card (reviewer-verified against the diff)."
  - "A5 [R3][R8] Attempt evidence holds the proof flow run on the candidate APK: exit 2, the rows order, rows, negative and video Met, and the row reversed Not Met with above:Host row 3|Host row 2=False (reviewer-verified against the diff)."
  - "A6 [R4][R6] Attempt evidence holds the skeleton run from the run commit: exit 0, and row lines equal to the after run of T0-UI-VERIFY-DRIVER with hashes and seconds masked (reviewer-verified against the diff)."
  - "A7 [R9] Attempt evidence names the serial, API level, capture directories, the proof flow sha256, the adb server state before and after each run, and the processes each run ended; git ls-files lists no capture or APK (reviewer-verified against the diff)."
  - "A8 The full local selftest passes on the candidate commit. Attempt evidence records the commit, the command and the result lines. A failing gate stops the card for an owner decision."
  - "A9 RED first - with scripts/ui-verify-android-checks.ps1 on the base of this card, the DoD exits 1 with [DOD-FAIL] case 1 is CASE above ordered | above:Top|Bottom | exit 3; the exit code and the line are in Attempt evidence."
dod_command: node -e "const fs=require('fs'),os=require('os'),path=require('path'),cp=require('child_process');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const C=String.fromCharCode,N=C(10),D=C(36),B=C(92),A=C(39),T=C(96),q=s=>A+s+A,k=s=>T+s+T,u=(s,a,b)=>s.split(a).join(b),rd=t=>u(t,C(13),''),g=a=>cp.spawnSync('git',a,{encoding:'utf8'});const dp='scripts/ui-verify-android.ps1',xp='scripts/ui-verify-android-checks.ps1',fp='scripts/ui-verify-main-screen.ps1',sp='.claude/skills/verify-main-screen/SKILL.md',pl='plans/schedule-notice-ui-verification.md';for(const p of [dp,xp])if(!fs.existsSync(p))f('missing '+p);const xs=rd(fs.readFileSync(xp,'utf8'));if(!xs.includes(D+'driver = Join-Path '+D+'PSScriptRoot '+q('ui-verify-android.ps1')))f('the checks script does not run the driver beside it');const NS=[['Top','[0,100][500,200]'],['Bottom','[0,300][500,400]'],['Touch','[0,400][500,500]'],['Overlap','[0,350][500,450]'],['Twin','[0,600][500,700]'],['Twin','[0,800][500,900]'],['Flat','[0,1000][500,1000]'],['Row 1','[0,1100][500,1200]'],['Row 10','[0,1300][500,1400]'],['Thin','[100,1500][100,1600]'],['End','[0,1700][500,1800]']];if(!xs.includes(N+D+'nodes = @('+NS.map(([n,b])=>'('+q(n)+', '+q(b)+')').join(', ')+')'+N))f('the checks script does not hold the crafted dump of section Design');const W=[['above ordered','above:Top|Bottom',0],['above touching','above:Bottom|Touch',0],['above reversed','above:Bottom|Top',1],['above overlapping','above:Bottom|Overlap',1],['above first missing','above:Gone|Bottom',1],['above second missing','above:Top|Gone',1],['above first ambiguous','above:Twin|Row 10',1],['above second ambiguous','above:Top|Twin',1],['above first flat','above:Flat|Row 10',1],['above first thin','above:Thin|End',1],['above second flat','above:Top|Flat',1],['above second thin','above:Top|Thin',1],['once one','once:Top',0],['once zero','once:Gone',1],['once two','once:Twin',1],['once prefix','once:Row 1',1],['once longer prefix','once:Row 10',0],['seen refused','seen:Top',3]].map(([n,c,e])=>'CASE '+n+' | '+c+' | exit '+e+' | PASS');const r=cp.spawnSync('pwsh',['-NoProfile','-NonInteractive','-File',xp],{encoding:'utf8',timeout:300000});if(r.error)f('pwsh did not run the checks script: '+r.error.message);const L=((r.stdout||'')+(r.stderr||'')).split(N).map(s=>s.trim()).filter(s=>s),cs=L.filter(s=>s.startsWith('CASE '));for(let i=0;i<Math.max(cs.length,W.length);i++)if(cs[i]!==W[i])f('case '+(i+1)+' is '+(cs[i]||'missing')+', expected '+(W[i]||'nothing'));if(r.status!==0||L[L.length-1]!=='[UI-CHECKS-PASS] 18 cases')f('the checks script ended with exit '+r.status+': '+L[L.length-1]);for(const p of [sp,pl])if(!fs.existsSync(p))f('missing '+p);const ad=path.resolve(dp),ax=path.resolve(xp),dir=fs.mkdtempSync(path.join(os.tmpdir(),'mi-oc-')),hp=path.join(dir,'harness.ps1');const h=['foreach (~s in '+q(ad)+', '+q(ax)+') { ~e = ~null; ~null = [System.Management.Automation.Language.Parser]::ParseFile(~s, [ref]~null, [ref]~e); '+q('PARSE ')+' + ~e.Count }','~lint = foreach (~s in '+q(ad)+', '+q(ax)+') { Invoke-ScriptAnalyzer -Path ~s -Severity Error, Warning -ExcludeRule PSAvoidUsingWriteHost, PSUseSingularNouns, PSUseApprovedVerbs, PSAvoidUsingEmptyCatchBlock, PSUseShouldProcessForStateChangingFunctions }; '+q('LINT ')+' + @(~lint).Count'].join(N).split('~').join(D);let z;try{fs.writeFileSync(hp,h+N);z=cp.spawnSync('pwsh',['-NoProfile','-NonInteractive','-File',hp],{encoding:'utf8',timeout:300000})}finally{fs.rmSync(dir,{recursive:true,force:true})}if(z.error||z.status!==0)f('pwsh did not run the harness cleanly, status='+z.status);const H=((z.stdout||'')+(z.stderr||'')).split(N).map(s=>s.trim()).filter(s=>/^(PARSE|LINT) /.test(s)).join(', ');if(H!=='PARSE 0, PARSE 0, LINT 0')f('expected PARSE 0, PARSE 0, LINT 0; the harness said '+H);const sk=rd(fs.readFileSync(sp,'utf8')),dr=(sk.split('## Drive')[1]||'').split('## Flows')[0];for(const t of [k('once:<text>')+' holds when exactly one node',k('above:<first>|<second>')+' holds when each text starts exactly one node with positive bounds','takes '+['has','no','on','off'].map(k).join(', ')+', '+k('once')+' and '+k('above')+' and refuses '+k('seen'),k('scripts'+B+'ui-verify-android-checks.ps1')])if(!dr.includes(t))f('Drive does not state: '+t);const s1=(sk.match(/Sync commit: .([0-9a-f]{40})./)||[])[1];if(!s1)f('no Sync commit');if(g(['merge-base','--is-ancestor',s1,'HEAD']).status)f('Sync commit '+s1+' is not an ancestor of HEAD');if(g(['diff','--quiet',s1,'HEAD','--',dp,fp,'android/app/src/main/AndroidManifest.xml','android/app/src/main/res/values/themes.xml','android/app/src/main/kotlin/nz/myinspection/app/MainActivity.kt','android/app/src/main/kotlin/nz/myinspection/app/skeleton']).status)f('a covered file changed after Sync commit '+s1);const ow=(rd(fs.readFileSync(pl,'utf8')).split('## Order of work')[1]||'').split('## ')[0];let at=-1;for(const c of ['T0-UI-VERIFY-DRIVER','T0-UI-VERIFY-HOST','T4-SCHEDULE-VERIFY-FIXTURES','T2-NOTICE-VERIFY-FIXTURES','T0-UI-VERIFY-ORDER-COUNT','T4-SCHEDULE-UI-VERIFY','T2-NOTICE-UI-VERIFY']){const i=ow.indexOf(c+':');if(i<=at)f('Order of work does not name '+c+': after the cards before it');at=i}console.log('[DOD-PASS] the 18 once and above cases pass on the crafted dump, seen stays refused, both scripts parse and lint clean, Drive states both checks and the checks script, no covered file changed after the Sync commit, and the plan orders seven cards')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] only when all of these hold. The checks script runs the driver beside it and holds the crafted dump of section Design. Its 18 CASE lines equal the cases of section Design, each PASS, and its last line is [UI-CHECKS-PASS] 18 cases. The driver and the checks script parse, and PSScriptAnalyzer finds nothing in them. Drive states once, above, the -Assert kinds and the checks script. The Sync commit is an ancestor of HEAD, and no covered file changed after it. The Order of work names the seven cards in order. On base, with the checks script added, the check exits 1 at case 1. It runs no device.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in the card worktree, one at a time. Restore each file by SHA-256 before the next mutant. The unchanged files must pass. Each mutant must make the DoD exit 1 with its [DOD-FAIL] line. The mutants - once accepts two or more; above takes an ambiguous first operand, or an ambiguous second one; above takes a missing first operand, or a missing second one; above drops one of its four bound terms (four mutants); above needs a gap; above compares the tops; FindAll matches the whole text; -Assert refuses once; -Assert takes seen; Drive drops the once and above line, keeps the old -Assert kinds or drops the checks script; the old Sync commit stays; the plan puts this card after card 5; the checks script moves a node, drops a case or runs another driver.
sweep: "git grep on the drafting base (566bea7c with the prototypes of cards 1 to 4) for ui-verify-android, -Assert and Sync commit: only verify-main-screen/SKILL.md teaches the driver, and the plan names its cards. aidlc cards impact: T0-UI-VERIFY-DRIVER and T0-UI-VERIFY-HOST (todo, the prerequisites) and T2-CAPTURE-UI (todo) for the SKILL.md."
doc_sync: None after merge. The aidlc loop does not run post-merge.ps1 r5 or update docs/TASK-BOARD.md.
---

# T0-UI-VERIFY-ORDER-COUNT

## Deliverable
The emulator driver of the Android verify skills gains two checks, `once` and `above`, for the Schedule and Notice flows of issue 656.
- `once:<text>` is true when exactly one node of the dump has a text that starts with `<text>`.
- `above:<first>|<second>` is true when each text starts exactly one node with positive bounds, and the first node ends at or above the top of the second.
- `Row` and `-Assert` take both, so `Negative` can assert either one false. `-Assert` still refuses `seen`.
- `scripts/ui-verify-android-checks.ps1` runs 18 cases of both checks through `-Assert` on a crafted dump, with no device.
- The skeleton check of `verify-main-screen` runs on the new driver, and its Sync commit moves to that run.

## Why
GitHub issue 656: no device check covers the Schedule and Notice screens. Codex designed six cards on 2026-12-20.
Card 5 must show that the failure and permission banners precede the rows. Card 6 must show that the entered time precedes the suggestion and shows once.
The driver of card 1 cannot check either. `Find` returns the first match only, and a bare lookup in a flow changes no exit code.
On 2026-12-20 the owner asked Codex for solutions to all open issues. Its answer adds this card between cards 4 and 5 and leaves cards 1 to 4 unchanged.

## Facts read on the drafting base
The drafting base is 566bea7c with the prototypes of cards 1 to 4 applied.
- `Find` runs `SelectSingleNode` on `//node[starts-with(@text,'<text>')]`. `Check` takes `has`, `no`, `on`, `off` and `seen`.
- `-Assert` takes `has`, `no`, `on` and `off` and answers exit 0, or exit 1 with `ASSERT FALSE <check>`. It refuses any other kind with exit 3.
- `Row` is Met only when every check is True. `Negative` is Met only for exit 1 with `ASSERT FALSE <check>`. Each failed row adds to the exit code 2.
- On API 35, uiautomator lists each Compose `Text` as its own node with its own bounds. A button node holds no text; its `Text` child does.
- On Pixel_6, the dump of Host check (card 2) holds `Host row 1` to `Host row 16`. `Host row 16` is clipped at the navigation bar.
- No file outside `verify-main-screen/SKILL.md` and the plan names the driver checks.

## Design
Driver, three lines and nothing else:
1. A new line after `Check` defines `FindAll`, which runs `SelectNodes` with the XPath of `Find`, and `Above`.
   `Above` splits its text at the first `|`, needs exactly one match for each part, then compares the bounds of the two nodes.
   With no `|`, the second operand is empty. That empty prefix matches every node with a text attribute, so the check is false.
2. `Check` gains `'once' { @(FindAll $t).Count -eq 1 }` and `'above' { Above $t }`. `Row` and `-Assert` call `Check`, so both take them.
3. The `-Assert` line takes `^(has|no|on|off|once|above):`. Its refusal text names the six kinds.

The checks script writes one dump to a new directory under the system temporary directory, and deletes it. Its nodes, as text and bounds:
`Top [0,100][500,200]`, `Bottom [0,300][500,400]`, `Touch [0,400][500,500]`, `Overlap [0,350][500,450]`, `Twin [0,600][500,700]`, `Twin [0,800][500,900]`, `Flat [0,1000][500,1000]`, `Row 1 [0,1100][500,1200]`, `Row 10 [0,1300][500,1400]`, `Thin [100,1500][100,1600]`, `End [0,1700][500,1800]`.
It runs the driver once per case. Exit 0 must print nothing; exit 1 must print exactly `ASSERT FALSE <check>`; exit 3 must start with `ASSERT REFUSED <check> `.

| Case | Check | Exit |
|---|---|---|
| above ordered | `above:Top\|Bottom` | 0 |
| above touching | `above:Bottom\|Touch` | 0 |
| above reversed | `above:Bottom\|Top` | 1 |
| above overlapping | `above:Bottom\|Overlap` | 1 |
| above first missing, second missing | `above:Gone\|Bottom`, `above:Top\|Gone` | 1 |
| above first ambiguous, second ambiguous | `above:Twin\|Row 10`, `above:Top\|Twin` | 1 |
| above first flat, first thin | `above:Flat\|Row 10`, `above:Thin\|End` | 1 |
| above second flat, second thin | `above:Top\|Flat`, `above:Top\|Thin` | 1 |
| once one | `once:Top` | 0 |
| once zero, once two, once prefix | `once:Gone`, `once:Twin`, `once:Row 1` | 1 |
| once longer prefix | `once:Row 10` | 0 |
| seen refused | `seen:Top` | 3 |

The DoD holds the case lines in this order, as `CASE <case> | <check> | exit <n> | PASS`.

Skill: Drive gains one line on `once`, `above` and the checks script, and its `-Assert` sentence names the six kinds. The Sync commit moves to the run commit, as in T0-UI-VERIFY-DRIVER.
Plan: one line on this card under item 4 of Order of work, so the six cards keep their numbers and order. Files that change and Proof gain one line each.
The line of cards 5 and 6 under Files that change gains their second flow files and the skill row of `docs/DELIVERY-CHAINS.md`. Selftest gate 9j checks that row.

## Device runs (A5, A6, A7)
1. Before each run, check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
2. Build once from the card worktree with the Launch build command of verify-main-screen. Both runs install this APK.
3. Commit the driver, the checks script, the skill and the plan as the run commit C.
4. Proof run: save the flow below as `<out>\proof-flow.ps1`, outside every worktree. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <out>\proof -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow <out>\proof-flow.ps1`. It must exit 2, with only the row `reversed` Not Met.
5. Skeleton run: the Drive command of verify-main-screen with `-Out <out>\skeleton`. It must exit 0.
6. In a later commit, set the Sync commit to C, with C in the commit subject. No covered file changes after C.
7. Compare the skeleton row lines with the after run of T0-UI-VERIFY-DRIVER, with sha256 values and seconds masked. Look at each screenshot.
8. After `aidlc card attempt` records the success, keep the captures with `aidlc evidence retain`, as ui-verify says.

```powershell
# Order and count proof of T0-UI-VERIFY-ORDER-COUNT; scripts/ui-verify-android.ps1 dot-sources it once UiVerificationActivity shows UI verification.
Row 'order' 'above:UI verification|Last event: none', 'above:Last event: none|Host check', 'once:UI verification', 'once:Host check'
Tap 'Host check'; Row 'rows' 'above:Back|Host row 2', 'above:Host row 2|Host row 3', 'once:Host row 2', 'once:Host row 3'
Negative 'once:Host row 1'
Mark 'reversed'; Tap 'Host row 3'; Row 'reversed' 'has:Last event: Host row 3', 'above:Host row 3|Host row 2'
```

The row `reversed` is false by design: it shows that a false `above` in a `Row` fails the run. `Negative 'once:Host row 1'` is false because `Host row 10` to `Host row 16` share the prefix.
The flow needs card 2 only, so the Schedule and Notice fixtures need not be merged.

## Drafting evidence
On the drafting base, emulator-5580, API 35, debug APK sha256 c629376b40f78b486bc49797565c99bd52061c2c491d7c375da7b22e0c2282ea:
- The proof flow exited 2 after 167 s. The rows order, rows, negative and video were Met, and reversed was Not Met. The video lasted 56.1 s.
- The skeleton run exited 0 after 251 s, with all seven rows Met. The video lasted 112.6 s. Its row lines equal those of the card 1 after run.
- The DoD passed in 42 s. With the checks script on the base, it failed at case 1, exit 3.

## Selftest before merge
`CLAUDE.md` asks for a full local selftest before a meta-layer change merges. `scripts/` and `.claude/` are meta layer.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit, with the PowerShell tool (L17).
It is not part of `dod_command`: aidlc stops a DoD after 9 minutes.
A8 needs `selftest: PASS`. If a gate fails, run that gate with `-Only` on the candidate and on the base commit, in separate scratch checkouts.
Record both results, then stop for an owner decision. A failure that the base also shows is evidence for that decision, not a pass.

## Size estimate
The prototype changes 37 lines against the drafting base: 5 in the driver, 21 in the checks script, 5 in the skill and 6 in the plan.
The orchestrator registers this card on master before the run. The PR diff against its merge base then holds only the run edits of this file.
The whole PR counts, run records included, against the budget of 150. Keep Attempt evidence to at most 40 appended lines.
IF the whole PR exceeds 150 added plus deleted lines, THEN the lane stops before ship and asks the owner.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: `dod_command` above, from the checkout root. aidlc runs it under cmd.exe as one `node -e` script.
  Its payload holds no `"`, `%`, `$`, backtick or backslash; those come from `String.fromCharCode`.
  It runs the checks script, then writes a parse and lint harness to a new directory under the system temporary directory, and deletes it. It needs PSScriptAnalyzer, which this host has (1.25.0).
- Expected exit code: 0
- Assertion: see `dod_assert`.

## PR summary
### What
The Android verify driver gains the checks `once` and `above`. A device-free script tests both.

### Why / Intent
GitHub issue 656. The Schedule and Notice flows must prove the order of banners and fields, and that a field shows once.

### How / Behaviour
`once` counts the nodes whose text starts with a text. `above` needs one node per operand and compares their bounds. `Row` and `-Assert` take both, so `Negative` can test them.

### System impact
Three driver lines, one new script, the skill and the plan. No app code, workflow or hook changes.

### Security
No secrets or real data. The crafted dump and the emulator runs use made-up text.

### Tests and review
The DoD runs 18 cases through `-Assert`. A Host check flow on the emulator drives both checks through `Row` and `Negative`, and the skeleton check stays green. R3 reviews the candidate.

### Risk
Low. The existing checks are unchanged, and the skeleton rows equal those of card 1.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 656.

### Docs
Drive of verify-main-screen states both checks and the checks script. The plan orders this card after card 4.

## Attempt evidence

| Item | Proof | Result |
|---|---|---|
| A1, A2, A3, A4 (dod) | `dod_command` from the worktree root on the evidence commit (HEAD of the PR branch) | exit 0, `[DOD-PASS] the 18 once and above cases pass on the crafted dump, ...` |
| A4 (diff) | Plan: Files that change and Proof | each gains one line that names this card |
| A5 | Proof run below, at run commit C `28e09873` | exit 2; order, rows, negative and video Met; reversed Not Met with `above:Host row 3\|Host row 2=False` |
| A6 | Skeleton run below, the Drive command of verify-main-screen at C | exit 0; its 7 row lines equal the after rows in the Attempt evidence of T0-UI-VERIFY-DRIVER (`8f0a9d26^`), sha256 values and seconds masked as H and N (diff exit 0) |
| A7 | Device facts below; `git ls-files` on the candidate | no png, mp4, apk or proof flow tracked |
| A8 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on `674ce2aa` | `selftest: PASS`, 5 shards exit 0, all 17 gates, exit 0 after 1107 s |
| A9 | `dod_command` on base `84a8f2b3` with only the checks script added (RED commit `451b375e`) | exit 1, `[DOD-FAIL] case 1 is CASE above ordered \| above:Top\|Bottom \| exit 3 \| FAIL, ...` |
| R3 decision 1 | `FindAll` writes the text as an XPath literal: single quotes, else double quotes, else `concat`. The checks script adds 3 QUOTE lines on a second dump. | the 3 QUOTE lines PASS; the unescaped `FindAll` of the first candidate fails all 3 |
| hygiene | The 22 mutants of field `hygiene` and 4 more (3 on the quote encoding, the first run commit as Sync commit), one at a time on `674ce2aa`, each file restored by SHA-256 | 26 killed with their `[DOD-FAIL]` line; the unchanged files pass |

| Run | Exit | Rows | Processes ended by the run |
|---|---|---|---|
| proof | 2 in 86 s | order, rows, negative, video Met (21 s against the 13.6 s mark); reversed Not Met | adb 4528, emulator 41816, conhost 42900 and 1872, qemu-system-x86_64-headless 39028, crashpad_handler 39032, netsimd 25560; job 0 left |
| skeleton | 0 in 111 s | base, visible, step-1, negative, step-2, step-3, video Met | adb 27804, emulator 11336, conhost 40836 and 39176, qemu-system-x86_64-headless 40312, crashpad_handler 35304, netsimd 42252; job 0 left |

Device: emulator-5580, headless Pixel_6 AVD, API 35, cold boot in 33 s for each run. One APK, built from the card worktree with the Launch build command (no file under android/ changed since), sha256 `6e766332610c10d3c724d2c7235f5ba43d0183318b82ea6fcced74868cb7aa24`.
Captures: `%TEMP%\claude\s\153027194210\scratchpad\oc656-lane\proof2` and `...\skeleton2`, outside every worktree. Proof flow: `...\oc656-lane\proof-flow.ps1`, the flow of section Device, sha256 `60cca83256735625030cde7725f33273e5b8893abe3ed32aefe3d4bec15e5787`.
adb server: before and after each run, nothing listened on 5037, 5580 or 5581, and no adb, emulator or qemu process ran.
