---
id: T4-SCHEDULE-UI-VERIFY
title: The verify-schedule skill drives the Schedule scenarios of the debug host on the emulator in two short flows
status: todo
depends_on: [T0-UI-VERIFY-ORDER-COUNT, T4-SCHEDULE-VERIFY-FIXTURES, T0-UI-VERIFY-XPATH-LITERAL, T5-CLEAR-CONTACT-FIXTURE, T4-SCHEDULE-RETRYABLE-RETRY, T4-SCHEDULE-NO-RETRY-BANNER, T4-SCHEDULE-LAYOUT-HOST-EDGE]
parallelizable_with: []
allow_paths:
  - .claude/skills/verify-schedule/SKILL.md
  - scripts/ui-verify-schedule.ps1
  - scripts/ui-verify-schedule-banners.ps1
  - docs/DELIVERY-CHAINS.md
  - specs/tasks/T4-SCHEDULE-UI-VERIFY.md
plan_ref: plans/schedule-notice-ui-verification.md
requirements:
  - R1. The skill verify-schedule shall name its covered files, a Sync commit, and the driver command of each of its two flows with -Activity .verification.UiVerificationActivity and -Ready 'UI verification'.
  - R2. WHEN flow 1 runs, it shall check the count above three rows in order, two row routes, the Back button, the empty message above Add a property and its report, and system Back.
  - R3. WHEN flow 2 runs, it shall check that the blocked banner and its recovery, then the failure banner and Retry, each precede the first row, and that the recovery reports.
  - R4. WHEN the first Retry fails, flow 2 shall check one failure banner, the rows on screen and a row route. WHEN the second Retry succeeds, flow 2 shall check that the failure banner is gone.
  - R5. Each flow shall hold one Negative with a reversed above check, which must be false on the screen it reads.
  - R6. Each flow shall end well before the 180 s limit of the recorder, with its video row Met and its video at most 120 s long.
  - R7. The skill row of docs/DELIVERY-CHAINS.md shall name verify-schedule, so that selftest gate 9j indexes the new skill.
  - R8. The device runs shall use the headless Pixel_6 AVD as emulator-5580 through scripts/ui-verify-android.ps1, keep captures outside every worktree, and stop each process they start by pid.
  - R9. WHEN flow 2 opens Schedule no retry, it shall check that the message stands above the first row and that the screen holds no Retry.
forbid:
  - A change under android/, scripts/ other than the two flow files, .github/, .claude/hooks/, .claude/agents/, another skill, another card or CLAUDE.md, or any change to the AIDLC repository
  - A change to docs/DELIVERY-CHAINS.md other than the name verify-schedule in the brace list of the skill row
  - adb uninstall, pm clear, adb kill-server, an adb device call without -s, or any use of the physical phone RFCW50M8MXA; real property, tenant or account data
  - Committing a capture or an APK, or writing one inside any worktree of this repository (the ignored Gradle output under android/app/build is allowed)
non_goals:
  - "The Notice skill and flows: T2-NOTICE-UI-VERIFY"
  - "Production navigation to the Schedule screen: T4-SCHEDULE-PAGE"
  - "The filter, loading and filtered-empty states, which no fixture of T4-SCHEDULE-VERIFY-FIXTURES provides"
  - "The glyphs of T4-SCHEDULE-UI-SYMBOL-CHROME and a driver lookup by content-desc; section Later cards states the order"
  - "A device run on a mutant APK; each flow's Negative shows that its order checks can fail"
acceptance:
  - "A1 [R1][R7] The DoD reads the skill: its front matter names verify-schedule, Drive holds both flow commands and the 120 s limit, Coverage names each covered file, the Sync commit is an ancestor of HEAD, and no covered file changed after it. The skill row of docs/DELIVERY-CHAINS.md names verify-schedule (dod)."
  - "A2 [R2][R3][R4][R5][R9] The DoD parses both flows, finds no PSScriptAnalyzer Error or Warning in them, and finds the commands of section Flows in order (dod)."
  - "A3 [R2][R5][R6] Attempt evidence holds the flow 1 run on the candidate APK: exit 0, the rows list, route, route-2, back, empty, negative, next, system-back and video Met, and a video of at most 120 s (reviewer-verified against the diff)."
  - "A4 [R3][R4][R5][R6][R9] Attempt evidence holds the flow 2 run on the candidate APK: exit 0, the rows permission, settings, no-retry, retry-1, retry-2, negative, retry-row, retry-3 and video Met, and a video of at most 120 s (reviewer-verified against the diff)."
  - "A5 [R8] Attempt evidence names the serial, API level, APK sha256, capture directories, the adb server state before and after each run, and the processes each run ended; git ls-files lists no capture or APK (reviewer-verified against the diff)."
  - "A6 [R1] Flows states the end state of each flow and its negative row. Not covered names production navigation, the filter and loading states, real registration, API levels other than 35 and a physical phone (reviewer-verified against the diff)."
  - "A7 The full local selftest passes on the candidate commit. Attempt evidence records the commit, the command and the result lines. A failing gate stops the card for an owner decision."
  - "A8 RED first - on the base of this card the DoD exits 1 with [DOD-FAIL] missing .claude/skills/verify-schedule/SKILL.md; the exit code and the line are in Attempt evidence."
dod_command: node -e "const fs=require('fs'),os=require('os'),path=require('path'),cp=require('child_process');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const C=String.fromCharCode,N=C(10),D=C(36),Q=C(34),A=C(39),B=C(92),T=C(96),F=C(96,96,96),H=C(35,35)+' ',q=s=>A+s+A,u=(s,a,b)=>s.split(a).join(b),rd=t=>u(t,C(13),''),g=a=>cp.spawnSync('git',a,{encoding:'utf8'});const sp='.claude/skills/verify-schedule/SKILL.md',f1='scripts/ui-verify-schedule.ps1',f2='scripts/ui-verify-schedule-banners.ps1',dp='scripts/ui-verify-android.ps1',ch='docs/DELIVERY-CHAINS.md';for(const p of [sp,f1,f2,ch])if(!fs.existsSync(p))f('missing '+p);const sk=rd(fs.readFileSync(sp,'utf8'));if(!sk.startsWith('---'+N+'name: verify-schedule'+N+'description: '))f('the front matter does not open with name verify-schedule and a description');if(sk.includes(F+'powershell'))f('the skill holds a driver block');const br=(rd(fs.readFileSync(ch,'utf8')).match(/[.]claude[/]skills[/][{]([^}]*)[}]/)||[])[1]||'';if(!br.split(',').map(s=>s.trim()).includes('verify-schedule'))f('the skill row of docs/DELIVERY-CHAINS.md does not name verify-schedule');const dr=(sk.split(H+'Drive')[1]||'').split(H+'Flows')[0],run=w=>'pwsh -NoProfile -File scripts'+B+'ui-verify-android.ps1 -Out '+D+'out -Apk android'+B+'app'+B+'build'+B+'outputs'+B+'apk'+B+'debug'+B+'app-debug.apk -Activity .verification.UiVerificationActivity -Ready '+q('UI verification')+' -Flow scripts'+B+w;for(const t of [run('ui-verify-schedule.ps1'),run('ui-verify-schedule-banners.ps1'),'a video row of more than 120 s fails the check'])if(!dr.includes(t))f('Drive does not state: '+t);const cov=(sk.split(H+'Launch')[0].split(H+'Coverage')[1]||'');const CV=['android/app/src/main/kotlin/nz/myinspection/app/feature/schedule','android/core/src/main/kotlin/nz/myinspection/core/schedule/SchedulePlanner.kt','android/app/src/debug/AndroidManifest.xml','android/app/src/debug/kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt','android/app/src/debug/kotlin/nz/myinspection/app/verification/ScheduleVerification.kt','android/app/src/main/AndroidManifest.xml','android/app/src/main/res/values/themes.xml',dp,f1,f2];for(const p of CV){if(g(['cat-file','-e','HEAD:'+p]).status)f('HEAD holds no '+p);const n=p.endsWith('/schedule')?'feature/schedule/':path.basename(p);if(!cov.includes(n))f('Coverage does not name '+n)}const s1=(sk.match(/Sync commit: .([0-9a-f]{40})./)||[])[1];if(!s1)f('no Sync commit');if(g(['merge-base','--is-ancestor',s1,'HEAD']).status)f('Sync commit '+s1+' is not an ancestor of HEAD');if(g(['diff','--quiet',s1,'HEAD','--'].concat(CV)).status)f('a covered file changed after Sync commit '+s1);const W={FLOW1:['Tap '+A+'Schedule list'+A,'Row '+A+'list'+A+' '+A+'has:Last event: Opened Schedule list'+A+', '+A+'above:3 inspections listed|1 Sample Lane'+A+', '+A+'above:1 Sample Lane|2 Example Road'+A+', '+A+'above:2 Example Road|3 Test Street'+A+', '+A+'seen:1 Sample Lane'+A+', '+A+'seen:3 Test Street'+A+', '+A+'has:27 December 2026'+A+', '+A+'has:in 5 days'+A,'Tap '+A+'2 Example Road'+A,'Row '+A+'route'+A+' '+A+'has:Last event: Route sample-b ANNUAL'+A,'Tap '+A+'3 Test Street'+A,'Row '+A+'route-2'+A+' '+A+'has:Last event: Route sample-c INGOING'+A,'Tap '+A+'Back'+A,'Row '+A+'back'+A+' '+A+'has:Last event: Back from Schedule list'+A+', '+A+'has:Schedule empty'+A+', '+A+'no:1 Sample Lane'+A,'Tap '+A+'Schedule empty'+A,'Row '+A+'empty'+A+' '+A+'above:No inspections are scheduled yet|Add a property'+A+', '+A+'seen:Add a property'+A+', '+A+'no:1 Sample Lane'+A,'Negative '+A+'above:Add a property|No inspections are scheduled yet'+A,'Tap '+A+'Add a property'+A,'Row '+A+'next'+A+' '+A+'has:Last event: Add a property'+A,'Mark '+A+'system-back'+A,'Dev shell input keyevent 4','Start-Sleep 2','Row '+A+'system-back'+A+' '+A+'has:Last event: Back from Schedule empty'+A+', '+A+'has:Schedule list'+A+', '+A+'no:No inspections are scheduled yet'+A],FLOW2:['Tap '+A+'Schedule permission'+A,'Row '+A+'permission'+A+' '+A+'above:Reminders are turned off|Open notification settings'+A+', '+A+'above:Open notification settings|1 Sample Lane'+A+', '+A+'seen:Reminders are turned off'+A+', '+A+'seen:1 Sample Lane'+A+', '+A+'seen:3 Test Street'+A,'Tap '+A+'Open notification settings'+A,'Row '+A+'settings'+A+' '+A+'has:Last event: Notification settings'+A+', '+A+'seen:1 Sample Lane'+A,'Tap '+A+'Back'+A,'Tap '+A+'Schedule no retry'+A,'Row '+A+'no-retry'+A+' '+A+'has:Last event: Registration 1 failed'+A+', '+A+'above:That reminder cannot be set|1 Sample Lane'+A+', '+A+'no:Retry registering this reminder'+A+', '+A+'seen:1 Sample Lane'+A+', '+A+'seen:3 Test Street'+A,'Tap '+A+'Back'+A,'Tap '+A+'Schedule retry'+A,'Row '+A+'retry-1'+A+' '+A+'has:Last event: Registration 1 failed'+A+', '+A+'above:That reminder did not go through|Retry registering this reminder'+A+', '+A+'above:Retry registering this reminder|1 Sample Lane'+A+', '+A+'seen:1 Sample Lane'+A,'Tap '+A+'Retry registering this reminder'+A,'Row '+A+'retry-2'+A+' '+A+'has:Last event: Registration 2 failed'+A+', '+A+'once:That reminder did not go through'+A+', '+A+'above:Retry registering this reminder|1 Sample Lane'+A+', '+A+'seen:1 Sample Lane'+A+', '+A+'seen:3 Test Street'+A,'Negative '+A+'above:1 Sample Lane|That reminder did not go through'+A,'Tap '+A+'1 Sample Lane'+A,'Row '+A+'retry-row'+A+' '+A+'has:Last event: Route sample-a ROUTINE'+A+', '+A+'has:That reminder did not go through'+A,'Mark '+A+'retry-3'+A,'Tap '+A+'Retry registering this reminder'+A,'Row '+A+'retry-3'+A+' '+A+'has:Last event: Registration 3 admitted'+A+', '+A+'no:That reminder did not go through'+A+', '+A+'no:Retry registering this reminder'+A+', '+A+'seen:1 Sample Lane'+A]};const a1=path.resolve(f1),a2=path.resolve(f2),dir=fs.mkdtempSync(path.join(os.tmpdir(),'mi-sch-')),hp=path.join(dir,'harness.ps1');const h=[['FLOW1',a1],['FLOW2',a2]].map(([k,p])=>'~e = ~null; ~fa = [System.Management.Automation.Language.Parser]::ParseFile('+q(p)+', [ref]~null, [ref]~e); '+q('PARSE '+k+' ')+' + ~e.Count; foreach (~c in ~fa.FindAll({ param(~n) ~n -is [System.Management.Automation.Language.CommandAst] }, ~true)) { '+q(k+' ')+' + ~c.Extent.Text }').concat(['~lint = foreach (~s in '+q(a1)+', '+q(a2)+') { Invoke-ScriptAnalyzer -Path ~s -Severity Error, Warning -ExcludeRule PSAvoidUsingWriteHost, PSUseSingularNouns, PSUseApprovedVerbs, PSAvoidUsingEmptyCatchBlock, PSUseShouldProcessForStateChangingFunctions }; '+q('LINT ')+' + @(~lint).Count']).join(N).split('~').join(D);let r;try{fs.writeFileSync(hp,h+N);r=cp.spawnSync('pwsh',['-NoProfile','-NonInteractive','-File',hp],{encoding:'utf8',timeout:300000})}finally{fs.rmSync(dir,{recursive:true,force:true})}if(r.error||r.status!==0)f('pwsh did not run the harness cleanly, status='+r.status);const L=((r.stdout||'')+(r.stderr||'')).split(N).map(s=>s.trim());for(const k of ['PARSE FLOW1 0','PARSE FLOW2 0','LINT 0'])if(!L.includes(k))f('expected '+k+'; the harness said '+L.filter(s=>/^(PARSE|LINT) /.test(s)).join(', '));for(const k of ['FLOW1','FLOW2']){const fl=L.filter(s=>s.startsWith(k+' ')).map(s=>s.slice(k.length+1)),w=W[k];for(let i=0;i<Math.max(fl.length,w.length);i++)if(fl[i]!==w[i])f(k+' command '+(i+1)+' is '+(fl[i]||'missing')+', expected '+(w[i]||'nothing'))}console.log('[DOD-PASS] verify-schedule names both flow commands, its coverage and the 120 s video limit; no covered file changed after the Sync commit; both flows parse, lint clean and hold the pinned steps; the skill row names verify-schedule')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] only when all of these hold. The skill opens with name verify-schedule and a description, and holds no driver block. Drive holds both flow commands and the 120 s limit. Coverage names each covered file, and HEAD holds each. The Sync commit is an ancestor of HEAD, and no covered file changed after it. Both flows parse, PSScriptAnalyzer finds nothing in them, and their commands equal those of section Flows. The skill row of docs/DELIVERY-CHAINS.md names verify-schedule. On base the check exits 1 with [DOD-FAIL] missing .claude/skills/verify-schedule/SKILL.md. It runs no device.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in the card worktree, one at a time. Restore each file by SHA-256 before the next mutant. The unchanged files must pass. Each mutant must make the DoD exit 1 with its [DOD-FAIL] line. The mutants - drop a row, drop an above check or change a route report in either flow; drop the Negative or the Mark of either flow; add a lint finding to a flow; drop -Ready or a flow command from Drive; drop the 120 s limit; drop ScheduleVerification.kt from Coverage; keep a placeholder Sync commit; change a covered file after the Sync commit; drop verify-schedule from the skill row; change the skill name.
sweep: "git grep on the drafting base for verify-schedule, ui-verify-schedule and verify-main-screen: the plan and the fixture cards name card 5; docs/DELIVERY-CHAINS.md holds the skill row that gate 9j reads. aidlc cards impact: only T0-RECEIPT-LOSS-FAIL-CLOSED and T0-RECEIPT-LOSS-FOUNDATION list docs/DELIVERY-CHAINS.md, and both are retired. T4-SCHEDULE-UI-SYMBOL-CHROME (todo) changes covered files; see Later cards."
doc_sync: At CLOSE, the closing commit on master sets the Sync commit of verify-schedule to the squash merge commit. First run git diff --quiet from the old Sync commit to the merge commit over the covered paths of the DoD. IF it does not exit 0, THEN leave the Sync commit and report it. The aidlc loop does not run post-merge.ps1 r5 or update docs/TASK-BOARD.md.
---

# T4-SCHEDULE-UI-VERIFY

## Deliverable
The skill `verify-schedule` drives the five Schedule scenarios of the debug host on the emulator, in two flows of one run each.
- Flow 1, `scripts/ui-verify-schedule.ps1`: the count and the three rows in order, two routes, Back, the empty state and system Back.
- Flow 2, `scripts/ui-verify-schedule-banners.ps1`: the blocked banner, the message without a Retry and the failure banner above the rows, Retry twice, a row route between them, and recovery.
- Each flow holds a reversed `above` check as its `Negative`, which must fail.
- Each flow ends well inside the 180 s limit of the recorder.
- `docs/DELIVERY-CHAINS.md` indexes the skill, as selftest gate 9j requires.

## Why
GitHub issue 656: no device check covers the Schedule and Notice screens, because the app cannot open them.
The owner asked Codex to design the solution on 2026-12-20. This card is card 5 of its six cards; T0-UI-VERIFY-ORDER-COUNT runs before it.
Codex's later answer of 2026-12-20 runs Schedule and Notice apart, each flow ending well before 180 s, and splits a flow further where needed.
A combined prototype of both features reached its last step at 229.4 s, and its video stopped at 178.5 s.

## Facts read on the drafting base
The drafting base is 566bea7c with the prototypes of cards 1 to 4 and of T0-UI-VERIFY-ORDER-COUNT applied.
- `ScheduleScreen` draws the failure banner, then the feedback banner, then the count line, then a `LazyColumn` of rows. Each banner holds its text, then its button.
- The feedback banner of Schedule permission says Reminders are turned off, with the button Open notification settings.
- The fixtures of card 3 report each route, registration and settings call to the host line `Last event:`.
- The labels `Add a property`, `Open notification settings` and `Retry registering this reminder` are visible text today. The driver finds a node by its text attribute only.
- On API 35, uiautomator lists each Compose `Text` as its own node with its own bounds. The rows of Schedule list end above the navigation bar.
- Selftest gate 9j fails when a skill directory is missing from the brace list of the `触发层 skill/hook` row of `docs/DELIVERY-CHAINS.md`.
- On this host, one driver step took 4 to 8 s, and an adb restart inside a dump once cost 25 s. The skeleton flow took 74 s for card 1 and 112.6 s on a busier host.

## Flows
Both flows start on the host index. The pinned files, which the DoD reads command by command:

```powershell
# Flow 1 of .claude/skills/verify-schedule: the rows in order, two routes, Back, the empty state and system Back. scripts/ui-verify-android.ps1 dot-sources it once UiVerificationActivity shows UI verification.
Tap 'Schedule list'; Row 'list' 'has:Last event: Opened Schedule list', 'above:3 inspections listed|1 Sample Lane', 'above:1 Sample Lane|2 Example Road', 'above:2 Example Road|3 Test Street', 'seen:1 Sample Lane', 'seen:3 Test Street', 'has:27 December 2026', 'has:in 5 days'
Tap '2 Example Road'; Row 'route' 'has:Last event: Route sample-b ANNUAL'; Tap '3 Test Street'; Row 'route-2' 'has:Last event: Route sample-c INGOING'
Tap 'Back'; Row 'back' 'has:Last event: Back from Schedule list', 'has:Schedule empty', 'no:1 Sample Lane'
Tap 'Schedule empty'; Row 'empty' 'above:No inspections are scheduled yet|Add a property', 'seen:Add a property', 'no:1 Sample Lane'; Negative 'above:Add a property|No inspections are scheduled yet'
Tap 'Add a property'; Row 'next' 'has:Last event: Add a property'
Mark 'system-back'; Dev shell input keyevent 4; Start-Sleep 2; Row 'system-back' 'has:Last event: Back from Schedule empty', 'has:Schedule list', 'no:No inspections are scheduled yet'
```

```powershell
# Flow 2 of .claude/skills/verify-schedule: the permission and failure banners above the rows, Retry and its recovery. scripts/ui-verify-android.ps1 dot-sources it once UiVerificationActivity shows UI verification.
Tap 'Schedule permission'; Row 'permission' 'above:Reminders are turned off|Open notification settings', 'above:Open notification settings|1 Sample Lane', 'seen:Reminders are turned off', 'seen:1 Sample Lane', 'seen:3 Test Street'
Tap 'Open notification settings'; Row 'settings' 'has:Last event: Notification settings', 'seen:1 Sample Lane'
Tap 'Back'; Tap 'Schedule no retry'; Row 'no-retry' 'has:Last event: Registration 1 failed', 'above:That reminder cannot be set|1 Sample Lane', 'no:Retry registering this reminder', 'seen:1 Sample Lane', 'seen:3 Test Street'
Tap 'Back'; Tap 'Schedule retry'; Row 'retry-1' 'has:Last event: Registration 1 failed', 'above:That reminder did not go through|Retry registering this reminder', 'above:Retry registering this reminder|1 Sample Lane', 'seen:1 Sample Lane'
Tap 'Retry registering this reminder'; Row 'retry-2' 'has:Last event: Registration 2 failed', 'once:That reminder did not go through', 'above:Retry registering this reminder|1 Sample Lane', 'seen:1 Sample Lane', 'seen:3 Test Street'
Negative 'above:1 Sample Lane|That reminder did not go through'
Tap '1 Sample Lane'; Row 'retry-row' 'has:Last event: Route sample-a ROUTINE', 'has:That reminder did not go through'
Mark 'retry-3'; Tap 'Retry registering this reminder'; Row 'retry-3' 'has:Last event: Registration 3 admitted', 'no:That reminder did not go through', 'no:Retry registering this reminder', 'seen:1 Sample Lane'
```

Flow 1 ends on the index after system Back from Schedule empty. Its `negative` asserts Add a property above the empty message.
Flow 2 ends on Schedule retry with no failure banner after the third registration. Its `negative` asserts the first row above the failure banner.

## Device runs (A3, A4, A5)
1. Before each run, check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
2. Build once from the card worktree with the Launch build command. Both runs install this APK.
3. Commit the skill, the flows and the index row as the run commit C. Run both Drive commands from C, each with a new `$out`.
4. In a later commit, set the Sync commit to C, with C in the commit subject. No covered file changes after C. C is on the branch only. At CLOSE, follow doc_sync.
5. Look at each screenshot. After `aidlc card attempt` records the success, keep the captures with `aidlc evidence retain`, as ui-verify says.
6. IF a video row is Unverified or a video lasts more than 120 s, THEN the lane stops and asks the owner. A further split changes allow_paths.
The Schedule screen has no before run: the app had no way to open it.

## Drafting evidence
On the drafting base, emulator-5580, API 35, debug APK sha256 c629376b40f78b486bc49797565c99bd52061c2c491d7c375da7b22e0c2282ea:
- Flow 1 exited 0 after 212 s, with all nine rows Met, the video row included. Its video lasted 88.5 s; the system-back mark came at 68.3 s.
- Flow 2 exited 0 after 233 s, with all eight rows Met, the video row included. Its video lasted 76.4 s; the retry-3 mark came at 65.7 s.
- The row no-retry came later, with T4-SCHEDULE-NO-RETRY-BANNER, and has not run. At 4 to 8 s a step, its three steps add an estimated 12 to 24 s to the video of flow 2.
- Each run booted its own emulator, in 63 s and 77 s. Boot, install and recorder start come before the first step.
- A combined Schedule and Notice prototype reached its last mark at 229.4 s, and its video stopped at 178.5 s.
- The DoD passed in 7 s. On the base it failed with the missing skill file. All 19 mutants of `hygiene` made it exit 1, and an unchanged rewrite passed.
- `selftest.ps1 -Only 9` passed, 9j with 27 skills. With verify-schedule left out of the skill row, 9j failed.

## Later cards
- T4-SCHEDULE-UI-SYMBOL-CHROME (todo) replaces the three labels of Facts with glyphs. Each glyph carries its words as an accessible name, which uiautomator reports as content-desc.
- That card changes `ScheduleScreen.kt` and `ScheduleModels.kt`, which this skill covers. So it must rerun both flows, and their taps and checks on those labels would fail.
- Order: this card first. T4-SCHEDULE-UI-SYMBOL-CHROME waits for it, and its own scope must take the flow edits and a driver lookup by content-desc.
- That card cannot run now: `aidlc cards validate` refuses its plan_ref ([CARD-PLAN-REF]), and its size estimate of 850 to 1200 lines asks for a split first.
- T2-NOTICE-UI-VERIFY (card 6) also adds its skill to the row of `docs/DELIVERY-CHAINS.md`, so it depends on this card.

## Selftest before merge
`CLAUDE.md` asks for a full local selftest before a meta-layer change merges. `scripts/` and `.claude/` are meta layer.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit, with the PowerShell tool (L17).
It is not part of `dod_command`: aidlc stops a DoD after 9 minutes.
A7 needs `selftest: PASS`. If a gate fails, run that gate with `-Only` on the candidate and on the base commit, in separate scratch checkouts.
Record both results, then stop for an owner decision. A failure that the base also shows is evidence for that decision, not a pass.

## Size estimate
The prototype changes 52 lines against the drafting base: 35 in the skill, 15 in the two flows and 2 in docs/DELIVERY-CHAINS.md.
The orchestrator registers this card on master before the run. The PR diff against its merge base then holds only the run edits of this file.
The whole PR counts, run records included, against the budget of 150. Keep Attempt evidence to at most 40 appended lines.
IF the whole PR exceeds 150 added plus deleted lines, THEN the lane stops before ship and asks the owner.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: `dod_command` above, from the checkout root. aidlc runs it under cmd.exe as one `node -e` script.
  Its payload holds no `"`, `%`, `$`, backtick or backslash; those come from `String.fromCharCode`.
  It writes a parse and lint harness to a new directory under the system temporary directory, and deletes it. It needs PSScriptAnalyzer, which this host has (1.25.0).
- Expected exit code: 0
- Assertion: see `dod_assert`.

## PR summary
### What
A new skill, `verify-schedule`, drives the Schedule scenarios of the debug host on the emulator in two flows.

### Why / Intent
GitHub issue 656, card 5 of 6. No device check covered the Schedule screen, because the app could not open it.

### How / Behaviour
Flow 1 checks the rows in order, two routes, the empty state and Back. Flow 2 checks that both banners and the message without a Retry precede the rows, Retry twice and recovery. Each flow holds a negative check that must fail.

### System impact
One skill, two flow scripts and one index row. No app code, workflow or hook changes.

### Security
No secrets or real data. The fixtures hold made-up rows, and no fake port registers work or opens settings.

### Tests and review
The DoD pins the skill, its coverage, the index row and every flow step. Two emulator runs exit 0 well inside the recorder limit. R3 reviews the candidate.

### Risk
Low. The change adds files that only a verify run reads.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 656.

### Docs
The skill states its coverage, launch, both flows and cleanup. `docs/DELIVERY-CHAINS.md` indexes it.

## Attempt evidence
Run commit C is 31ccd5e0dd1dae617841ee401a8a0d56c93e1520. The base is ec2505dd8c4e48a7fe67860625a42bede5cc8209. The changed files outside this card file count 53 lines.

| Item | Proof | Result |
|---|---|---|
| A1, A2 | `dod_command` on e558134e, whose Sync commit is C | Exit 0, `[DOD-PASS]` |
| A3 | Flow 1, run flow1-2: list, route, route-2, back, empty, negative, next, system-back, video | Exit 0, nine rows Met, video 61.4 s, system-back mark at 56.4 s |
| A4 | Flow 2, run flow2-2: permission, settings, no-retry, retry-1, retry-2, negative, retry-row, retry-3, video | Exit 0, nine rows Met, video 72.7 s, retry-3 mark at 65.7 s |
| A5 | The device facts below | Recorded; `git ls-files` lists no capture or APK of this card |
| A6 | Flows and Not covered of the skill | For the reviewer |
| A7 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on e558134e1951775e65bd39c8d7c96f7ba0703622. After that commit only this card file changed | Exit 0, `selftest: PASS`. The shards light, e2e, seed-pre, seed-post and seed-b each exited 0, for all 17 gates. 06:01Z to 06:48Z on 2026-12-24 |
| A8 | `dod_command` on the base ec2505dd | Exit 1, `[DOD-FAIL] missing .claude/skills/verify-schedule/SKILL.md` |

Device facts:
- Headless Pixel_6 AVD, serial emulator-5580, API 35. A probe run before the first run read font scale 1.0, density 420 and no override. No phone was used.
- APK built from C, sha256 `26c48287fc2125bde33488d935ced6b18a22f0662c2b5befffcc7d583d29337f`. The driver found the same bytes installed in each run.
- Captures: `D:/k/ui-verify/T4-SCHEDULE-UI-VERIFY/flow1-2` and `flow2-2`, outside every worktree. Each screenshot was looked at and shows what its row states.
- Video sha256: flow 1 `b5ce85388c7263c0eeb255e17bd5be2f05c56b102145661ac2f9b597f2b8d475`, flow 2 `fba4fd634708115d9d4ab3ae8d1bd8dd70545706eadac5284c242009bb44542f`.
- Before and after each run, no adb, emulator or qemu process ran and nothing listened on 5037, 5580 or 5581.
- Flow 1 ended by pid: adb 14444, emulator 37136, conhost 29732 and 3428, qemu 8656, crashpad_handler 4008, netsimd 3080. Last line `job: 0 left`.
- Flow 2 ended by pid: adb 6828, emulator 22132, conhost 23400 and 26632, qemu 8060, crashpad_handler 20000, netsimd 35184. Last line `job: 0 left`.
- The processes of each run had Windows priority AboveNormal, because the host was at 98 to 100 % CPU load.
- These are the second runs. The first runs, on C, also exited 0 with every row Met and videos of 64.3 s and 84.8 s. The lane wrote their captures into the ignored `_local/` of the main checkout, which `forbid` does not allow. It moved them out and repeated both runs.
- The second runs started from e558134e. It differs from C only in the Sync commit line of the skill.

Breach of `forbid`, and the owner's decision:
- The first captures of both flows were written inside the main checkout, which `forbid` does not allow. The cause was a wrong capture folder in the orchestrator's prompt for the lane.
- No capture was committed. The lane moved the captures out and repeated both flows with a folder outside every worktree. A3, A4 and A5 rest on the repeated runs only.
- R3 decision 1 blocked on this breach and asked for the owner's decision. On 2026-12-24, in the orchestrator session, the owner was asked: "do you accept this breach, since the check now rests on the repeated runs?" The owner answered: "yes to all".
- The same answer allowed more time for this goal. Its deadline is now 2026-12-24T19:30Z.

Mutants of `hygiene`, on e558134e: 21 of 21 made the DoD exit 1 with a `[DOD-FAIL]` line, and the unchanged control passed. For the change after the Sync commit, the mutant named the base as Sync commit, so that both flows changed after it. Each file was restored by SHA-256.
