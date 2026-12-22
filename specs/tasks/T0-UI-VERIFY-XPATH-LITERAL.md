---
id: T0-UI-VERIFY-XPATH-LITERAL
title: Find and FindAll of the Android verify driver share one XPath literal function, so a check or tap text may hold quotes
status: todo
depends_on: [T0-UI-VERIFY-ORDER-COUNT]
parallelizable_with: []
allow_paths:
  - scripts/ui-verify-android.ps1
  - scripts/ui-verify-android-checks.ps1
  - .claude/skills/verify-main-screen/SKILL.md
  - specs/tasks/T0-UI-VERIFY-XPATH-LITERAL.md
requirements:
  - R1. The driver shall write the text of Find and FindAll into its XPath query through one function, XPathLiteral, in single quotes, else in double quotes, else as concat.
  - R2. WHEN a check, Control, Tap or Enter passes a text with an apostrophe, a double quote or both, the driver shall look it up as any other text, with no XPath error.
  - R3. The driver shall keep prefix matching and first-match selection in Find, and the node list of FindAll for once and above.
  - R4. scripts/ui-verify-android-checks.ps1 shall keep its 21 cases, add the six quote cases of section Design through -Assert, print one line per case, and exit 1 when a case fails.
  - R5. The checks script shall load the driver functions from its AST without a start-up line, replace Dump, Dev and Start-Sleep by mocks, and check the tap that Tap sends.
  - R6. verify-main-screen shall state the XPath literal rule and what the checks script runs, and its Sync commit shall name the commit of the skeleton run.
  - R7. The device run shall use the headless Pixel_6 AVD as emulator-5580, name that serial on every adb device call, keep captures outside every worktree, and stop each process it starts by pid.
forbid:
  - A change under android/, .github/, .claude/hooks/, .claude/agents/, another skill, another card or CLAUDE.md, or any change to the AIDLC repository
  - A driver change beyond the two lines of section Design, or a change to scripts/ui-verify-main-screen.ps1
  - adb uninstall, pm clear, adb kill-server, an adb device call without -s, or any use of the physical phone RFCW50M8MXA; real property, tenant or account data
  - Committing a capture or an APK, or writing one inside any worktree of this repository (the ignored Gradle output under android/app/build is allowed)
non_goals:
  - "A device flow on a quoted text. No app screen shows one; the checks run the real Find, FindAll and Tap without a device"
  - "Quote cases for on, off, seen, Enter and the settle loop. They call the same Find as has, no and Tap"
  - "A lookup by content-desc or resource id"
  - "Changing T2-CAPTURE-UI, whose allow_paths name this SKILL.md; whichever card runs later merges the other's edit"
acceptance:
  - "A1 [R1][R2][R3][R4][R5] The DoD runs scripts/ui-verify-android-checks.ps1. Its 28 case lines are those of section Design in order, each PASS, and it ends with [UI-CHECKS-PASS] 28 cases (dod)."
  - "A2 [R1] The driver defines XPathLiteral once, Find and FindAll each call it, and no other driver function holds concat (dod)."
  - "A3 [R4][R5] The checks script holds the three dumps and the AST load line of section Design, and defines no function but Dump, Dev and NoSleep. Both scripts parse, and PSScriptAnalyzer finds no Error or Warning under the exclusions of selftest gate 7 (dod)."
  - "A4 [R6] Drive states the literal rule and the checks script sentence of section Design. The Sync commit is an ancestor of HEAD, and no covered file changed after it (dod)."
  - "A5 [R6][R7] Attempt evidence holds the skeleton run from the run commit: exit 0, the rows base, visible, step-1, negative, step-2, step-3 and video Met, job: 0 left, and a note on each screenshot (reviewer-verified against the diff)."
  - "A6 [R7] Attempt evidence names the serial, API level, capture directory, APK sha256, the adb server state before and after the run, and the processes it ended; git ls-files lists no capture or APK (reviewer-verified against the diff)."
  - "A7 The full local selftest passes on the candidate commit. Attempt evidence records the commit, the command and the result lines. A failing gate stops the card for an owner decision."
  - "A8 RED first - with scripts/ui-verify-android-checks.ps1 of this card on its base, the DoD exits 1 with [DOD-FAIL] line 22 is QUOTE has single quote | has:Owner's | exit 1 and the XPath error of the real Find; the exit code and the line are in Attempt evidence."
dod_command: node -e "const fs=require('fs'),os=require('os'),path=require('path'),cp=require('child_process');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const C=String.fromCharCode,N=C(10),D=C(36),B=C(92),A=C(39),Q=C(34),T=C(96),q=s=>A+s+A,k=s=>T+s+T,u=(s,a,b)=>s.split(a).join(b),w=s=>u(u(s,'^',Q),'#',A),rd=t=>u(t,C(13),''),g=a=>cp.spawnSync('git',a,{encoding:'utf8'});const dp='scripts/ui-verify-android.ps1',xp='scripts/ui-verify-android-checks.ps1',fp='scripts/ui-verify-main-screen.ps1',sp='.claude/skills/verify-main-screen/SKILL.md';for(const p of [dp,xp,sp])if(!fs.existsSync(p))f('missing '+p);const xs=rd(fs.readFileSync(xp,'utf8'));if(!xs.includes(D+'driver = Join-Path '+D+'PSScriptRoot '+q('ui-verify-android.ps1')))f('the checks script does not run the driver beside it');const NS=[['Top','[0,100][500,200]'],['Bottom','[0,300][500,400]'],['Touch','[0,400][500,500]'],['Overlap','[0,350][500,450]'],['Twin','[0,600][500,700]'],['Twin','[0,800][500,900]'],['Flat','[0,1000][500,1000]'],['Row 1','[0,1100][500,1200]'],['Row 10','[0,1300][500,1400]'],['Thin','[100,1500][100,1600]'],['End','[0,1700][500,1800]']];if(!xs.includes(N+D+'nodes = @('+NS.map(([n,b])=>'('+q(n)+', '+q(b)+')').join(', ')+')'+N))f('the checks script does not hold the once and above dump');const QX=w('#<hierarchy><node text=^^ bounds=^[0,0][1080,2400]^><node text=^Owner##s room^ bounds=^[0,100][500,200]^/><node text=^It##s &quot;ok&quot;^ bounds=^[0,300][500,400]^/><node text=^Say &quot;hi&quot;^ bounds=^[0,500][500,600]^/></node></hierarchy>#'),TX=w('function Dump { ')+D+w('script:ui = [xml]#<hierarchy><node text=^^ bounds=^[0,0][1080,2400]^><node clickable=^true^ bounds=^[0,1000][1080,1200]^><node text=^Owner##s room^ bounds=^[40,1050][500,1150]^/></node><node clickable=^true^ bounds=^[0,1300][1080,1500]^><node text=^Owner##s room 2^ bounds=^[40,1350][500,1450]^/></node></node></hierarchy># }; function Dev { ')+D+'script:taps += , '+Q+D+'args'+Q+' }; function NoSleep { }; Set-Alias Start-Sleep NoSleep',LX='foreach (~s in [Management.Automation.Language.Parser]::ParseFile(~driver, [ref]~null, [ref]~null).EndBlock.Statements) { if (~s -is [Management.Automation.Language.FunctionDefinitionAst]) { . ([scriptblock]::Create(~s.Extent.Text)) } }'.split('~').join(D);for(const [n,t] of [['the quoted dump',QX],['the clickable dump and the mocks',TX],['the AST load of the driver functions',LX]])if(!xs.includes(t))f('the checks script does not hold '+n);const W=[['above ordered','above:Top|Bottom',0],['above touching','above:Bottom|Touch',0],['above reversed','above:Bottom|Top',1],['above overlapping','above:Bottom|Overlap',1],['above first missing','above:Gone|Bottom',1],['above second missing','above:Top|Gone',1],['above first ambiguous','above:Twin|Row 10',1],['above second ambiguous','above:Top|Twin',1],['above first flat','above:Flat|Row 10',1],['above first thin','above:Thin|End',1],['above second flat','above:Top|Flat',1],['above second thin','above:Top|Thin',1],['once one','once:Top',0],['once zero','once:Gone',1],['once two','once:Twin',1],['once prefix','once:Row 1',1],['once longer prefix','once:Row 10',0],['seen refused','seen:Top',3]].map(([n,c,e])=>'CASE '+n+' | '+c+' | exit '+e+' | PASS').concat([['single quote','once:Owner#s',0],['both quotes','above:It#s ^ok^|Say ^hi^',0],['double quote','above:Say ^hi^|Owner#s',1],['has single quote','has:Owner#s',0],['has double quote','has:Say ^hi^',0],['has both quotes','has:It#s ^ok^',0],['has missing quoted prefix','has:Owner#s hall',1],['no present','no:Owner#s',1],['no missing','no:It#s ^bad^',0]].map(([n,c,e])=>w('QUOTE '+n+' | '+c+' | exit '+e+' | PASS')),[w('TAP first match, clickable ancestor | Tap Owner#s room | shell input tap 540 1100 | PASS')]);const r=cp.spawnSync('pwsh',['-NoProfile','-NonInteractive','-File',xp],{encoding:'utf8',timeout:300000});if(r.error)f('pwsh did not run the checks script: '+r.error.message);const L=((r.stdout||'')+(r.stderr||'')).split(N).map(s=>s.trim()).filter(s=>s),cs=L.filter(s=>/^(CASE|QUOTE|TAP) /.test(s));for(let i=0;i<Math.max(cs.length,W.length);i++)if(cs[i]!==W[i])f('line '+(i+1)+' is '+(cs[i]||'missing')+', expected '+(W[i]||'nothing'));if(r.status!==0||L[L.length-1]!=='[UI-CHECKS-PASS] 28 cases')f('the checks script ended with exit '+r.status+': '+L[L.length-1]);const ad=path.resolve(dp),ax=path.resolve(xp),dir=fs.mkdtempSync(path.join(os.tmpdir(),'mi-xl-')),hp=path.join(dir,'harness.ps1');const h=['foreach (~s in '+q(ad)+', '+q(ax)+') { ~e = ~null; ~null = [System.Management.Automation.Language.Parser]::ParseFile(~s, [ref]~null, [ref]~e); '+q('PARSE ')+' + ~e.Count }','~lint = foreach (~s in '+q(ad)+', '+q(ax)+') { Invoke-ScriptAnalyzer -Path ~s -Severity Error, Warning -ExcludeRule PSAvoidUsingWriteHost, PSUseSingularNouns, PSUseApprovedVerbs, PSAvoidUsingEmptyCatchBlock, PSUseShouldProcessForStateChangingFunctions }; '+q('LINT ')+' + @(~lint).Count','~fd = @([System.Management.Automation.Language.Parser]::ParseFile('+q(ad)+', [ref]~null, [ref]~null).FindAll({ param(~n) ~n -is [System.Management.Automation.Language.FunctionDefinitionAst] }, ~true))',q('HELPER ')+' + @(~fd | Where-Object Name -eq '+q('XPathLiteral')+').Count','foreach (~m in '+q('Find')+', '+q('FindAll')+') { '+q('CALLS ')+' + ~m + '+q(' ')+' + @((~fd | Where-Object Name -eq ~m).Body.FindAll({ param(~n) ~n -is [System.Management.Automation.Language.CommandAst] -and ~n.GetCommandName() -eq '+q('XPathLiteral')+' }, ~true)).Count }',q('CONCAT ')+' + (@(~fd | Where-Object { ~_.Extent.Text -like '+q('*concat(*')+' } | ForEach-Object Name) -join '+q(',')+')',q('MOCKS ')+' + (@([System.Management.Automation.Language.Parser]::ParseFile('+q(ax)+', [ref]~null, [ref]~null).FindAll({ param(~n) ~n -is [System.Management.Automation.Language.FunctionDefinitionAst] }, ~true) | ForEach-Object Name) -join '+q(',')+')'].join(N).split('~').join(D);let z;try{fs.writeFileSync(hp,h+N);z=cp.spawnSync('pwsh',['-NoProfile','-NonInteractive','-File',hp],{encoding:'utf8',timeout:300000})}finally{fs.rmSync(dir,{recursive:true,force:true})}if(z.error||z.status!==0)f('pwsh did not run the harness cleanly, status='+z.status);const H=((z.stdout||'')+(z.stderr||'')).split(N).map(s=>s.trim()).filter(s=>/^(PARSE|LINT|HELPER|CALLS|CONCAT|MOCKS) /.test(s)).join(', ');if(H!=='PARSE 0, PARSE 0, LINT 0, HELPER 1, CALLS Find 1, CALLS FindAll 1, CONCAT XPathLiteral, MOCKS Dump,Dev,NoSleep')f('expected PARSE 0, PARSE 0, LINT 0, HELPER 1, CALLS Find 1, CALLS FindAll 1, CONCAT XPathLiteral, MOCKS Dump,Dev,NoSleep; the harness said '+H);const sk=rd(fs.readFileSync(sp,'utf8')),dr=(sk.split('## Drive')[1]||'').split('## Flows')[0];for(const t of ['Every text lookup writes its text as an XPath literal, so a text may hold '+k(A)+' and '+k(Q),k('scripts'+B+'ui-verify-android-checks.ps1')+' runs their cases and texts with quotes through '+k('-Assert')+' on crafted dumps, and runs '+k('Tap')+' with its device calls mocked'])if(!dr.includes(t))f('Drive does not state: '+t);const s1=(sk.match(/Sync commit: .([0-9a-f]{40})./)||[])[1];if(!s1)f('no Sync commit');if(g(['merge-base','--is-ancestor',s1,'HEAD']).status)f('Sync commit '+s1+' is not an ancestor of HEAD');if(g(['diff','--quiet',s1,'HEAD','--',dp,fp,'android/app/src/main/AndroidManifest.xml','android/app/src/main/res/values/themes.xml','android/app/src/main/kotlin/nz/myinspection/app/MainActivity.kt','android/app/src/main/kotlin/nz/myinspection/app/skeleton']).status)f('a covered file changed after Sync commit '+s1);console.log('[DOD-PASS] the 28 checks pass: the 18 once and above cases, has, no, once and above on texts with quotes, and the driver Tap on the first clickable ancestor; both scripts parse and lint clean; Find and FindAll share XPathLiteral; Drive states the literal rule; no covered file changed after the Sync commit')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] only when all of these hold. The checks script runs the driver beside it and holds the three dumps and the AST load line of section Design. Its 28 case lines equal those of section Design, each PASS, and its last line is [UI-CHECKS-PASS] 28 cases. Both scripts parse, and PSScriptAnalyzer finds nothing in them. The driver defines XPathLiteral once, Find and FindAll call it, and only XPathLiteral holds concat. The checks script defines only Dump, Dev and NoSleep. Drive states the literal rule and the checks script sentence. The Sync commit is an ancestor of HEAD, and no covered file changed after it. On base, with the checks script added, the check exits 1 at line 22. It runs no device.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in the card worktree, one at a time. Restore each file by SHA-256 before the next mutant. The unchanged files must pass. Each mutant must parse and make the DoD exit 1 with its [DOD-FAIL] line. The mutants - Find or FindAll puts the text in raw; XPathLiteral double-quotes a text with no apostrophe, drops concat, or drops the apostrophe from concat; Find matches the whole text or takes the last match; Control takes the text node; Find keeps its own literal code; the driver gains a lint finding; the checks script drops a quote case, moves a quoted node, defines its own Tap, loads no driver function or runs another driver; Drive drops the literal rule; the Sync commit stays old or names the base commit.
sweep: "git grep on 17a5d114 for SelectSingleNode, SelectNodes and starts-with(@text: only Find and FindAll of scripts/ui-verify-android.ps1 put a flow text into an XPath query. Bars and Control use fixed queries, and scripts/check-licenses.ps1 uses fixed POM element names. Only verify-main-screen/SKILL.md and plans/schedule-notice-ui-verification.md name the checks script. aidlc cards impact: T2-CAPTURE-UI (todo) for the SKILL.md. T4-SCHEDULE-UI-VERIFY and T2-NOTICE-UI-VERIFY (todo) cover the driver in their DoD, not in allow_paths."
doc_sync: None after merge. The aidlc loop does not run post-merge.ps1 r5 or update docs/TASK-BOARD.md.
---

# T0-UI-VERIFY-XPATH-LITERAL

## Deliverable
The Android verify driver looks up a text with quotes as any other text, through one XPath literal function shared by `Find` and `FindAll`.
- `XPathLiteral` writes a text in single quotes, else in double quotes, else as `concat`. It is the rule of the base `FindAll`, moved.
- `Find` keeps prefix matching and the first match. `FindAll` keeps its node list for `once` and `above`.
- `scripts/ui-verify-android-checks.ps1` covers `has`, `no` and `Tap` on texts with quotes, with no device.
- The skeleton check of `verify-main-screen` runs on the new driver, and its Sync commit moves to that run.

## Why
GitHub issue 678. `Find` puts its text into the XPath query raw. A text such as `Owner's` makes `SelectSingleNode` throw, so the step fails with an error instead of a result.
T0-UI-VERIFY-ORDER-COUNT gave `FindAll` the literal rule after its R3 decision 1. Its non-goals kept `Find` unchanged. `docs/LESSONS.md` records the rule.
The owner delegated the decision to Codex. Its answer of 2026-12-22, posted on the issue, is this card.

## Facts read on 17a5d114
- Line 8: `Find` runs `SelectSingleNode` on `//node[starts-with(@text,'<text>')]`, with the text raw.
- `Find` serves `has`, `no`, `on`, `off`, `seen`, `Control`, `Tap`, `Enter` and the settle loop. `once` and `above` use `FindAll`.
- Line 14: `FindAll` builds the literal itself, then runs `SelectNodes`.
- The checks script runs 18 `CASE` and 3 `QUOTE` cases through `-Assert`. Its last line is `[UI-CHECKS-PASS] 18 cases`.
- `T4-SCHEDULE-UI-VERIFY` and `T2-NOTICE-UI-VERIFY` (todo) cover the driver under their own Sync commits.

## Design
Driver, two lines and nothing else:
1. Line 8 gains `XPathLiteral` before `Find`, with the literal rule of the base `FindAll` unchanged. `Find` runs `//node[starts-with(@text,<literal>)]`.
2. `FindAll` runs the same query with `SelectNodes`, through `XPathLiteral`.

The checks script keeps its 18 `CASE` lines and the quoted dump `Owner's room`, `It's "ok"`, `Say "hi"`. It runs nine `QUOTE` cases on that dump, the three old ones first.

| Case | Check | Exit |
|---|---|---|
| single quote, both quotes | `once:Owner's`, `above:It's "ok"\|Say "hi"` | 0 |
| double quote | `above:Say "hi"\|Owner's` | 1 |
| has single quote, has double quote, has both quotes | `has:Owner's`, `has:Say "hi"`, `has:It's "ok"` | 0 |
| has missing quoted prefix | `has:Owner's hall` | 1 |
| no present | `no:Owner's` | 1 |
| no missing | `no:It's "bad"` | 0 |

Then it parses the driver and dot-sources each top-level function definition, so no start-up line runs.
Mocks follow: `Dump` loads a clickable dump, `Dev` records its arguments, and an alias sends `Start-Sleep` to `NoSleep`. A function named `Start-Sleep` fails PSScriptAnalyzer rule PSAvoidOverwritingBuiltInCmdlets.
In the clickable dump, the clickable node `[0,1000][1080,1200]` holds the text node `Owner's room`. The clickable node `[0,1300][1080,1500]` holds `Owner's room 2`.
The case `TAP first match, clickable ancestor` runs `Tap "Owner's room"` and expects `shell input tap 540 1100`.
Each case line reads `<tag> <case> | <check> | exit <n> | PASS`. The tap line reads `TAP first match, clickable ancestor | Tap Owner's room | shell input tap 540 1100 | PASS`.
The last line counts all 28 cases.

Skill: Drive gains one sentence: every text lookup writes its text as an XPath literal, so a text may hold an apostrophe and a double quote.
Its checks script sentence adds the texts with quotes and `Tap` with its device calls mocked. The DoD holds both texts exactly.
The Sync commit moves to the run commit, as in T0-UI-VERIFY-ORDER-COUNT.

## Order
This card runs before T2-NOTICE-SCROLL-FIXTURE, T4-SCHEDULE-UI-VERIFY and T2-NOTICE-UI-VERIFY, as Codex's answer orders.
- At registration, the orchestrator adds this card to the depends_on of those three cards and keeps their other entries. The lane edits no other card.
- T4-SCHEDULE-UI-VERIFY and T2-NOTICE-UI-VERIFY cover the driver under their own Sync commits. A later driver change would make both stale.
- T2-NOTICE-SCROLL-FIXTURE runs its device check through the driver, so its evidence then comes from the final driver.
- IF one of the three cards merged before this card ships, THEN the lane stops before ship and asks the owner.

## Device run (A5, A6)
1. Before the run, check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
2. Build once from the card worktree with the Launch build command of verify-main-screen.
3. Commit the driver, the checks script and the skill as the run commit C.
4. Skeleton run: the Drive command of verify-main-screen with `-Out <out>\skeleton`, outside every worktree. It must exit 0 with `job: 0 left`.
5. In a later commit, set the Sync commit to C, with C in the commit subject. No covered file changes after C.
6. Look at each screenshot. After `aidlc card attempt` records the success, keep the captures with `aidlc evidence retain`, as ui-verify says.

## Selftest before merge
`CLAUDE.md` asks for a full local selftest before a meta-layer change merges. `scripts/` and `.claude/` are meta layer.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit, with the PowerShell tool (L17).
It is not part of `dod_command`: aidlc stops a DoD after 9 minutes.
A7 needs `selftest: PASS`. If a gate fails, run that gate with `-Only` on the candidate and on the base commit, in separate scratch checkouts.
Record both results, then stop for an owner decision. A failure that the base also shows is evidence for that decision, not a pass.

## Drafting evidence
On 17a5d114 with the prototype, the DoD passed in 16 s. With only the checks script on the base, it exited 1 at line 22 with the XPath error of `Find`.
All 18 mutants of `hygiene` made the DoD exit 1 with their own `[DOD-FAIL]` line.
The skeleton run was not done in drafting, because another lane ran a full selftest. The lane runs it on its run commit.

## Size estimate
The prototype changes 28 lines against 17a5d114: 4 in the driver, 20 in the checks script and 4 in the skill.
The orchestrator registers this card on master before the run. The PR diff then holds the prototype lines and the run edits of this file.
The whole PR counts, run records included, against the budget of 150. Keep Attempt evidence and PR summary to at most 60 added lines.
IF the whole PR exceeds 150 added plus deleted lines, THEN the lane stops before ship and asks the owner.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: `dod_command` above, from the checkout root. aidlc runs it under cmd.exe as one `node -e` script.
  Its payload holds no `"`, `%`, `$`, backtick or backslash; those come from `String.fromCharCode`.
  It runs the checks script, then writes a parse, lint and AST harness to a new directory under the system temporary directory, and deletes it. It needs PSScriptAnalyzer, which this host has (1.25.0).
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
Base 23430162. RED commit 1d226079, run commit C 1d2adf77, Sync commit 23a6cc43.

| Item | Proof | Result |
|---|---|---|
| A1 | DoD: 28 case lines in order, each PASS, last line `[UI-CHECKS-PASS] 28 cases` | exit 0, `[DOD-PASS]` |
| A2 | DoD harness: `HELPER 1, CALLS Find 1, CALLS FindAll 1, CONCAT XPathLiteral` | pass |
| A3 | DoD: three dumps and AST load line present; `PARSE 0, PARSE 0, LINT 0, MOCKS Dump,Dev,NoSleep` | pass |
| A4 | DoD: Drive holds both sentences; Sync commit 1d2adf77 is an ancestor; no covered file changed after it | pass |
| A5 | Skeleton run on C, below | exit 0, all rows Met, `job: 0 left` |
| A6 | Device run facts, below; `git ls-files` lists no png, mp4 or apk | pass |
| A7 | Full local selftest on the candidate, below | `selftest: PASS` on 53eb46a4 |
| A8 | DoD with only the new checks script on base 23430162 | exit 1, line below |

A8 RED: `[DOD-FAIL] line 22 is QUOTE has single quote | has:Owner's | exit 1 | FAIL, expected exit 0: ui-verify-android.ps1: Exception calling "SelectSingleNode" with "1" argument(s): "'//node[starts-with(@text,'Owner's')]' has an invalid token."`, exit 1.

Device run (A5, A6): serial emulator-5580, headless Pixel_6, API 35, ro.kernel.qemu 1. Capture directory `D:\k\ui-verify\T0-UI-VERIFY-XPATH-LITERAL\skeleton`. APK sha256 0f2a5e1b9b665814fa846b16629f36696ef24983fa7d405b71b58a83e9798e25, installed bytes equal.
- adb server before: nothing listened on 5037, 5580 or 5581 at 23:01:05Z, and no adb, emulator or qemu process ran. After: the same at 23:04:06Z.
- The driver exited 0 after 179 s. Rows base, visible, step-1, negative, step-2, step-3 and video Met; video 64.4 s, to the step-3 tap at 54.1 s. One System UI dialog was answered with Wait.
- The driver ended adb 15760, emulator 13604, conhost 25672 and 42588, qemu-system-x86_64-headless 35196, crashpad_handler 44096 and netsimd 14424; last line `job: 0 left`.
- Screenshots: base and visible (same file) show the title, the Address field and Start inspection clear of both bars. step-1 and negative (same file) show the address, the Started button, Item, the three conditions and Export PDF disabled. step-2 shows Sample wall with Export PDF disabled. step-3 shows the first condition chosen and Export PDF enabled.
- An earlier run on C exited 1 at settle because the lane had not created the `-Out` directory. It ended all seven of its processes and left `job: 0 left`.

Guard sweep: 18 hygiene mutants, one at a time, restored by SHA-256. The unchanged files passed the DoD first. All 18 parsed and made the DoD exit 1 with their own `[DOD-FAIL]` line.

Selftest run (A7): `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 040bf82e, 23:12Z to 23:38Z. Result lines:
- `[SELFTEST-ONLY-PASS]` for gates 1 to 14, 16, 15, 17pre and 17t,17ac. `[GATE-RESULT] 17post FAIL 1016.5s`, then `selftest: FAIL`, exit 1.
- The 17post failure is the timing check `T37-CIGATE/DEADLINE` of the CI gate of scripts/task.ps1: the root wait missed deadline plus one grace (5.02 s).
- `-Only 17post` in scratch checkouts, beside another lane's full selftest: candidate 040bf82e exit 1, base 23430162 exit 1. Both fail `T37-CIGATE/DEADLINE` on leg git-fetch-hang (hangSec=999).
- The failing check runs scripts/task.ps1, which this card does not change. The card stopped here for an owner decision.
- T0-SELFTEST-GIT-DEADLINE (PR 702) then repaired that check. The branch merged origin/master 5ec6c51d as 53eb46a4; the DoD passed again.

Selftest rerun (A7): the same command on 53eb46a4, under D:\k\selftest.lock, 11:34Z to 11:54Z. Result lines:
- `[SELFTEST-ONLY-PASS]` for gates 1 to 14, 16, 15, 17pre, 17post and 17t,17ac. Then `selftest: PASS`, exit 0.
- `T37-CIGATE/DEADLINE OK (git-fetch-hang hang 73.3s, all 89.7s; git-revparse-hang hang 72.7s, all 89.7s, deadline 90s)`.

## PR summary
### What
Find and FindAll of the Android verify driver write their text through one function, XPathLiteral. A check or tap text may now hold quotes.
### Why / Intent
GitHub issue 678. Find put its text into the XPath query raw, so a text such as `Owner's` made the step fail with an XPath error.
### How / Behaviour
XPathLiteral is the literal rule of the old FindAll, moved: single quotes, else double quotes, else concat. Find keeps prefix matching and the first match.
### System impact
Only the verify driver, its checks script and the verify-main-screen skill change. The app does not change.
### Security
No secret, network call or permission changes. Not applicable.
### Tests and review
The checks script gains six quote cases and a Tap case with the device calls mocked: 28 cases. A skeleton run on the emulator passed, and R3 reviews the candidate.
### Risk
Low. The skeleton run shows that texts without quotes still match as before.
### Ownership
The verify skills of this repository own the driver.
### Docs
verify-main-screen states the literal rule and the new checks. Its Sync commit moves to the run commit.
