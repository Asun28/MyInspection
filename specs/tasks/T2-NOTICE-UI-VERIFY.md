---
id: T2-NOTICE-UI-VERIFY
title: The verify-notice skill drives the five Notice scenarios of the debug host on the emulator in two short flows, one of them a scroll
status: todo
depends_on: [T0-UI-VERIFY-ORDER-COUNT, T2-NOTICE-VERIFY-FIXTURES, T2-NOTICE-SCROLL-FIXTURE, T4-SCHEDULE-UI-VERIFY, T0-UI-VERIFY-XPATH-LITERAL, T2-NOTICE-DELIVERY-PICKER, T2-NOTICE-RECORDED-RESULT, T2-NOTICE-CORRECTION-FORM]
parallelizable_with: []
allow_paths:
  - .claude/skills/verify-notice/SKILL.md
  - scripts/ui-verify-notice.ps1
  - scripts/ui-verify-notice-scroll.ps1
  - docs/DELIVERY-CHAINS.md
  - specs/tasks/T2-NOTICE-UI-VERIFY.md
plan_ref: plans/schedule-notice-ui-verification.md
requirements:
  - R1. The skill verify-notice shall name its covered files, a Sync commit, and the driver command of each of its two flows with -Activity .verification.UiVerificationActivity and -Ready 'UI verification'.
  - R2. WHEN flow 1 opens Notice blocked, it shall check the reason, the entered time, the suggestion and Review inspection time in this order, and the entered time once.
  - R3. WHEN flow 1 opens Notice two reasons, it shall check both reasons above the entered time, then Review inspection time, the entered time once and no suggestion.
  - R4. WHEN flow 1 opens Notice valid or Notice recorded, it shall check that the screen shows neither the entered time nor the suggestion. WHEN it opens Notice recorded, it shall also check the delivery line and Done, then swipe up once and see Copy notice, disabled.
  - R5. Flow 1 shall check the report of Review inspection time, the host Back button and system Back.
  - R6. WHEN flow 2 opens Notice scroll, it shall find no Review inspection time in the dump, swipe up once, then see Review inspection time once on screen and check the report of its tap.
  - R7. Flow 1 shall hold one Negative with a reversed above check, and flow 2 one Negative with the once check of Review inspection time before the swipe. Each must be false on the screen it reads.
  - R8. Each flow shall end well before the 180 s limit of the recorder, with its video row Met and its video at most 120 s long.
  - R9. The skill row of docs/DELIVERY-CHAINS.md shall name verify-notice, so that selftest gate 9j indexes the new skill.
  - R10. The device runs shall use the headless Pixel_6 AVD as emulator-5580 through scripts/ui-verify-android.ps1, keep captures outside every worktree, and stop each process they start by pid.
forbid:
  - A change under android/, scripts/ other than the two flow files, .github/, .claude/hooks/, .claude/agents/, another skill, another card or CLAUDE.md, or any change to the AIDLC repository
  - A change to docs/DELIVERY-CHAINS.md other than the name verify-notice in the brace list of the skill row
  - adb uninstall, pm clear, adb kill-server, an adb device call without -s, a change to a device setting, or any use of the physical phone RFCW50M8MXA; real property, tenant or account data
  - Committing a capture or an APK, or writing one inside any worktree of this repository (the ignored Gradle output under android/app/build is allowed)
non_goals:
  - "The Schedule skill and flows: T4-SCHEDULE-UI-VERIFY"
  - "Production navigation to the Notice screens, which stays with T2-CAPTURE-UI"
  - "The DRAFT and COPIED states, the delivery form and the clipboard, which no fixture of T2-NOTICE-VERIFY-FIXTURES provides"
  - "Notice corrected and Notice correcting: the device checks of T2-NOTICE-CORRECTED-RESULT and T2-NOTICE-CORRECTION-FORM drive them"
  - "A driver check for a node off screen: Review inspection time starts wholly below the box of Notice scroll, and the API 35 dump lists no node there"
  - "Font scales other than 1 and screens other than Pixel_6"
  - "A device run on a mutant APK; the Negative of each flow shows that its checks can fail"
acceptance:
  - "A1 [R1][R9] The DoD reads the skill: its front matter names verify-notice, Drive holds both flow commands and the 120 s limit, Coverage names each covered file, the Sync commit is an ancestor of HEAD, and no covered file changed after it. The skill row of docs/DELIVERY-CHAINS.md names verify-notice (dod)."
  - "A2 [R2][R3][R4][R5][R6][R7] The DoD parses both flows, finds no PSScriptAnalyzer Error or Warning in them, and finds the commands of section Flows in order (dod)."
  - "A3 [R2][R3][R4][R5][R7][R8] Attempt evidence holds the flow 1 run on the candidate APK: exit 0, the rows blocked, negative, correct, back, two, valid, recorded, recorded-copy, system-back and video Met, and a video of at most 120 s (reviewer-verified against the diff)."
  - "A4 [R6][R7][R8] Attempt evidence holds the flow 2 run on the candidate APK: exit 0, the rows scroll-before, negative, scroll-after, scroll-tap and video Met, and a video of at most 120 s. scroll-before.png and scroll-after.png show the content moved. IF the dump of scroll-before holds Review inspection time, THEN A4 fails; never replace no with off (reviewer-verified against the diff)."
  - "A5 [R10] Attempt evidence names the serial, API level, APK sha256, capture directories, the adb server state before and after each run, and the processes each run ended; git ls-files lists no capture or APK (reviewer-verified against the diff)."
  - "A6 [R1] Section Flows of the skill states the end state of each flow and its negative row. Not covered names production navigation, the DRAFT and COPIED states, the delivery form, the correction form, font scales other than 1, API levels other than 35 and a physical phone (reviewer-verified against the diff)."
  - "A7 The full local selftest passes on the candidate commit. Attempt evidence records the commit, the command and the result lines. A failing gate stops the card for an owner decision."
  - "A8 RED first - on the base of this card the DoD exits 1 with [DOD-FAIL] missing .claude/skills/verify-notice/SKILL.md; the exit code and the line are in Attempt evidence."
dod_command: node -e "const fs=require('fs'),os=require('os'),path=require('path'),cp=require('child_process');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const C=String.fromCharCode,N=C(10),D=C(36),Q=C(34),A=C(39),B=C(92),T=C(96),F=C(96,96,96),H=C(35,35)+' ',q=s=>A+s+A,u=(s,a,b)=>s.split(a).join(b),rd=t=>u(t,C(13),''),g=a=>cp.spawnSync('git',a,{encoding:'utf8'});const sp='.claude/skills/verify-notice/SKILL.md',f1='scripts/ui-verify-notice.ps1',f2='scripts/ui-verify-notice-scroll.ps1',dp='scripts/ui-verify-android.ps1',ch='docs/DELIVERY-CHAINS.md';for(const p of [sp,f1,f2,ch])if(!fs.existsSync(p))f('missing '+p);const sk=rd(fs.readFileSync(sp,'utf8'));if(!sk.startsWith('---'+N+'name: verify-notice'+N+'description: '))f('the front matter does not open with name verify-notice and a description');if(sk.includes(F+'powershell'))f('the skill holds a driver block');const br=(rd(fs.readFileSync(ch,'utf8')).match(/[.]claude[/]skills[/][{]([^}]*)[}]/)||[])[1]||'';if(!br.split(',').map(s=>s.trim()).includes('verify-notice'))f('the skill row of docs/DELIVERY-CHAINS.md does not name verify-notice');const dr=(sk.split(H+'Drive')[1]||'').split(H+'Flows')[0],run=w=>'pwsh -NoProfile -File scripts'+B+'ui-verify-android.ps1 -Out '+D+'out -Apk android'+B+'app'+B+'build'+B+'outputs'+B+'apk'+B+'debug'+B+'app-debug.apk -Activity .verification.UiVerificationActivity -Ready '+q('UI verification')+' -Flow scripts'+B+w;for(const t of [run('ui-verify-notice.ps1'),run('ui-verify-notice-scroll.ps1'),'a video row of more than 120 s fails the check'])if(!dr.includes(t))f('Drive does not state: '+t);const cov=(sk.split(H+'Launch')[0].split(H+'Coverage')[1]||'');const CV=['android/app/src/main/kotlin/nz/myinspection/app/feature/notice','android/core/src/main/kotlin/nz/myinspection/core/notice/NoticeReasonText.kt','android/app/src/debug/AndroidManifest.xml','android/app/src/debug/kotlin/nz/myinspection/app/verification/UiVerificationActivity.kt','android/app/src/debug/kotlin/nz/myinspection/app/verification/NoticeVerification.kt','android/app/src/debug/kotlin/nz/myinspection/app/verification/NoticeScrollVerification.kt','android/app/src/main/AndroidManifest.xml','android/app/src/main/res/values/themes.xml',dp,f1,f2];for(const p of CV){if(g(['cat-file','-e','HEAD:'+p]).status)f('HEAD holds no '+p);const n=p.endsWith('/notice')?'feature/notice/':path.basename(p);if(!cov.includes(n))f('Coverage does not name '+n)}const s1=(sk.match(/Sync commit: .([0-9a-f]{40})./)||[])[1];if(!s1)f('no Sync commit');if(g(['merge-base','--is-ancestor',s1,'HEAD']).status)f('Sync commit '+s1+' is not an ancestor of HEAD');if(g(['diff','--quiet',s1,'HEAD','--'].concat(CV)).status)f('a covered file changed after Sync commit '+s1);const W={FLOW1:['Tap '+A+'Notice blocked'+A,'Row '+A+'blocked'+A+' '+A+'has:Last event: Opened Notice blocked'+A+', '+A+'above:The required notice period|Entered inspection time: 23 Dec 2026, 16:00.'+A+', '+A+'above:Entered inspection time|First available date'+A+', '+A+'above:First available date|Review inspection time'+A+', '+A+'once:Entered inspection time'+A+', '+A+'seen:Review inspection time'+A,'Negative '+A+'above:First available date|Entered inspection time'+A,'Tap '+A+'Review inspection time'+A,'Row '+A+'correct'+A+' '+A+'has:Last event: Review inspection time'+A+', '+A+'once:Entered inspection time'+A+', '+A+'has:First available date'+A,'Tap '+A+'Back'+A,'Row '+A+'back'+A+' '+A+'has:Last event: Back from Notice blocked'+A+', '+A+'seen:Notice two reasons'+A+', '+A+'no:Prepare inspection notice'+A,'Tap '+A+'Notice two reasons'+A,'Row '+A+'two'+A+' '+A+'has:Last event: Opened Notice two reasons'+A+', '+A+'above:The required notice period|The inspection is outside'+A+', '+A+'above:The inspection is outside|Entered inspection time: 23 Dec 2026, 20:00.'+A+', '+A+'above:Entered inspection time|Review inspection time'+A+', '+A+'once:Entered inspection time'+A+', '+A+'no:First available date'+A,'Tap '+A+'Back'+A,'Tap '+A+'Notice valid'+A,'Row '+A+'valid'+A+' '+A+'has:Last event: Opened Notice valid'+A+', '+A+'has:Compliance check: Pass'+A+', '+A+'has:Notice preview'+A+', '+A+'no:Entered inspection time'+A+', '+A+'no:First available date'+A+', '+A+'no:Review inspection time'+A,'Tap '+A+'Back'+A,'Tap '+A+'Notice recorded'+A,'Row '+A+'recorded'+A+' '+A+'has:Last event: Opened Notice recorded'+A+', '+A+'above:Delivery: Email, 22 Dec 2026, 10:00|Compliance check: Fail'+A+', '+A+'above:The required notice period|Review inspection time'+A+', '+A+'above:Review inspection time|Done'+A+', '+A+'seen:Review inspection time'+A+', '+A+'seen:Done'+A+', '+A+'no:Entered inspection time'+A+', '+A+'no:First available date'+A,'Dev shell input motionevent DOWN 540 2200','Dev shell input motionevent MOVE 540 600','Dev shell input motionevent UP 540 600','Start-Sleep 2','Row '+A+'recorded-copy'+A+' '+A+'seen:Copy notice'+A+', '+A+'off:Copy notice'+A,'Mark '+A+'system-back'+A,'Dev shell input keyevent 4','Start-Sleep 2','Row '+A+'system-back'+A+' '+A+'has:Last event: Back from Notice recorded'+A+', '+A+'seen:Notice valid'+A+', '+A+'no:Prepare inspection notice'+A],FLOW2:['Tap '+A+'Notice scroll'+A,'Row '+A+'scroll-before'+A+' '+A+'has:Last event: Opened Notice scroll'+A+', '+A+'has:Compliance check: Fail'+A+', '+A+'no:Review inspection time'+A,'Negative '+A+'once:Review inspection time'+A,'Dev shell input motionevent DOWN 540 2200','Dev shell input motionevent MOVE 540 600','Dev shell input motionevent UP 540 600','Start-Sleep 2','Row '+A+'scroll-after'+A+' '+A+'has:Last event: Opened Notice scroll'+A+', '+A+'once:Review inspection time'+A+', '+A+'seen:Review inspection time'+A,'Mark '+A+'scroll-tap'+A,'Tap '+A+'Review inspection time'+A,'Row '+A+'scroll-tap'+A+' '+A+'has:Last event: Review inspection time'+A]};const a1=path.resolve(f1),a2=path.resolve(f2),dir=fs.mkdtempSync(path.join(os.tmpdir(),'mi-ntc-')),hp=path.join(dir,'harness.ps1');const h=[['FLOW1',a1],['FLOW2',a2]].map(([k,p])=>'~e = ~null; ~fa = [System.Management.Automation.Language.Parser]::ParseFile('+q(p)+', [ref]~null, [ref]~e); '+q('PARSE '+k+' ')+' + ~e.Count; foreach (~c in ~fa.FindAll({ param(~n) ~n -is [System.Management.Automation.Language.CommandAst] }, ~true)) { '+q(k+' ')+' + ~c.Extent.Text }').concat(['~lint = foreach (~s in '+q(a1)+', '+q(a2)+') { Invoke-ScriptAnalyzer -Path ~s -Severity Error, Warning -ExcludeRule PSAvoidUsingWriteHost, PSUseSingularNouns, PSUseApprovedVerbs, PSAvoidUsingEmptyCatchBlock, PSUseShouldProcessForStateChangingFunctions }; '+q('LINT ')+' + @(~lint).Count']).join(N).split('~').join(D);let r;try{fs.writeFileSync(hp,h+N);r=cp.spawnSync('pwsh',['-NoProfile','-NonInteractive','-File',hp],{encoding:'utf8',timeout:300000})}finally{fs.rmSync(dir,{recursive:true,force:true})}if(r.error||r.status!==0)f('pwsh did not run the harness cleanly, status='+r.status);const L=((r.stdout||'')+(r.stderr||'')).split(N).map(s=>s.trim());for(const k of ['PARSE FLOW1 0','PARSE FLOW2 0','LINT 0'])if(!L.includes(k))f('expected '+k+'; the harness said '+L.filter(s=>/^(PARSE|LINT) /.test(s)).join(', '));for(const k of ['FLOW1','FLOW2']){const fl=L.filter(s=>s.startsWith(k+' ')).map(s=>s.slice(k.length+1)),w=W[k];for(let i=0;i<Math.max(fl.length,w.length);i++)if(fl[i]!==w[i])f(k+' command '+(i+1)+' is '+(fl[i]||'missing')+', expected '+(w[i]||'nothing'))}console.log('[DOD-PASS] verify-notice names both flow commands, its coverage and the 120 s video limit; no covered file changed after the Sync commit; both flows parse, lint clean and hold the pinned steps; the skill row names verify-notice')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] only when all of these hold. The skill opens with name verify-notice and a description, and holds no driver block. Drive holds both flow commands and the 120 s limit. Coverage names each covered file, and HEAD holds each. The Sync commit is an ancestor of HEAD, and no covered file changed after it. Both flows parse, PSScriptAnalyzer finds nothing in them, and their commands equal those of section Flows. The skill row of docs/DELIVERY-CHAINS.md names verify-notice. On base the check exits 1 with [DOD-FAIL] missing .claude/skills/verify-notice/SKILL.md. It runs no device.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in the card worktree, one at a time. Restore each file by SHA-256 before the next mutant. The unchanged files must pass. Each mutant must make the DoD exit 1 with its [DOD-FAIL] line. The mutants - drop a row, an above check, the once check of Notice two reasons or its no suggestion check; change the entered time; drop a hidden-field check of Notice valid or Notice recorded; drop the delivery line check of Notice recorded, the swipe of flow 1 or its recorded-copy row; drop the swipe of flow 2, its no check or its seen check; drop the Negative or the Mark of either flow; add a lint finding to a flow; drop -Ready or a flow command from Drive; drop the 120 s limit; drop NoticeVerification.kt, NoticeScrollVerification.kt or NoticeReasonText.kt from Coverage; keep a placeholder Sync commit; change a covered file after the Sync commit; drop verify-notice from the skill row; change the skill name.
sweep: "git grep on the drafting base for verify-notice, ui-verify-notice and T2-NOTICE-UI-VERIFY: the plan names card 6 and scripts/ui-verify-notice*.ps1. Cards 2, 4, 5 and T0-UI-VERIFY-ORDER-COUNT name card 6, and so does the drafted T2-NOTICE-SCROLL-FIXTURE. aidlc cards impact: T4-SCHEDULE-UI-VERIFY, a prerequisite, and the retired T0-RECEIPT-LOSS-FAIL-CLOSED and T0-RECEIPT-LOSS-FOUNDATION list docs/DELIVERY-CHAINS.md. T2-CAPTURE-UI (todo) lists feature/ and res/, which hold covered files; see Later cards."
doc_sync: At CLOSE, the closing commit on master sets the Sync commit of verify-notice to the squash merge commit. First run git diff --quiet from the old Sync commit to the merge commit over the covered paths of the DoD. IF it does not exit 0, THEN leave the Sync commit and report it. The aidlc loop does not run post-merge.ps1 r5 or update docs/TASK-BOARD.md.
---

# T2-NOTICE-UI-VERIFY

## Deliverable
The skill `verify-notice` drives the five Notice scenarios of the debug host on the emulator, in two flows of one run each.
- Flow 1, `scripts/ui-verify-notice.ps1`: Notice blocked shows the reason, the entered time, the suggestion and Review inspection time in this order.
- Flow 1: Notice blocked shows the entered time once. The correction reports, and Back works.
- Flow 1: Notice two reasons shows both reasons above the one entered time, and no suggestion. Notice valid and Notice recorded show neither field.
- Flow 1: Notice recorded shows the delivery line and Done. One swipe up brings its disabled Copy notice on screen.
- Flow 2, `scripts/ui-verify-notice-scroll.ps1`: in Notice scroll, Review inspection time is absent from the dump before one swipe up and on screen after it. Its tap reports.
- Each flow holds a `Negative` that must fail. Each ends well inside the 180 s limit of the recorder.
- `docs/DELIVERY-CHAINS.md` indexes the skill, as selftest gate 9j requires.

## Why
GitHub issue 656: no device check covers the Schedule and Notice screens, because the app cannot open them.
The owner asked Codex to design the solution on 2026-12-20. This card is card 6 of its six cards; T0-UI-VERIFY-ORDER-COUNT runs before cards 5 and 6.
Codex's later answer of 2026-12-20 runs Schedule and Notice apart, each flow ending well before 180 s, and splits a flow further where needed.
Item 6 of the design asks this card to check scrolling to relevant content. Every scenario of card 4 fits the Pixel_6 screen.
So Codex's answer M9 adds T2-NOTICE-SCROLL-FIXTURE before card 5: Notice scroll, which is taller than the screen.
The flows check the panel that T2-NOTICE-BLOCK-ENTERED-TIME (issue 627) made: reasons, then the entered time once, then the optional suggestion.

## Facts read on the drafting base
The drafting base is bfe3d25b with the prototypes of cards 1 to 5, T0-UI-VERIFY-ORDER-COUNT and T2-NOTICE-SCROLL-FIXTURE applied.
- `NoticeComposeScreen` draws its title and the status banner, then `ComplianceResult`.
- `ComplianceResult` draws the check line, one item per reason, the entered time, the suggestion, the correction text and Review inspection time.
- `NoticeComposeScreen` passes the entered time and the suggestion to `ComplianceResult` only while the status is BLOCKED. It shows the correction while BLOCKED or while the check failed.
- The fixtures of card 4 build the copy with `noticeEnteredTimeText` and `noticeSuggestionText` at `FixtureClock`, and report each action to the host line `Last event:`.
- On API 35, uiautomator lists each Compose `Text` as its own node with its own bounds. The driver finds a node by a prefix of its text attribute.
- `NoticeComposeScreen` scrolls with `verticalScroll` inside the bounded box of the host. On Pixel_6 at font scale 1, the four scenarios of card 4 fit that box.
- T2-NOTICE-RECORDED-RESULT makes Notice recorded taller. Computed from the bounds of the drafting dumps, its Copy notice then starts 50 to 115 px below the box.
- The dump lists no node there, so `off:Copy notice` would stop the flow. Flow 1 swipes up first. The content is short, so the swipe ends at its bottom, with Copy notice on screen.
- No dump shows the panel with two lines yet. The drafter assumes that the dump lists the delivery line as a node of its own, as it lists the text of a button.
- IF A7 of T2-NOTICE-RECORDED-RESULT shows otherwise, THEN the owner amends the pinned row recorded before this card runs.
- T2-NOTICE-CORRECTION-FORM adds Correct delivery below Done, about 68dp. The swipe of 1579 px still ends at the bottom of Notice recorded, so no pinned row changes. This is computed, not run.
- In Notice scroll the same line moves Review inspection time down by 63 px. By the same computation flow 2 needs no change.
- Notice scroll is Notice recorded with all eight reasons. Its Review inspection time starts more than 800 px below the screen. RECORDED focuses the top, so nothing scrolls on open.
- The dump lists no node wholly outside the box, so `no:` holds before the swipe. `off:` checks a disabled control, not a place.
- The swipe of flow 2 is one drag in three `input motionevent` calls: DOWN at y 2200, MOVE to y 600, UP. It moved the content 1579 px in each probe.
- A 400 ms `input swipe` moved it 1104 or 1136 px, and once, on a loaded host, about 630 px. That run left the target off screen.
- One flow of all five scenarios gave a video of 98.8 s on a loaded host. Two flows keep each well under 120 s.
- Selftest gate 9j fails when a skill directory is missing from the brace list of the `触发层 skill/hook` row of `docs/DELIVERY-CHAINS.md`.

## Flows
Both flows start on the host index. The pinned files, which the DoD reads command by command:

```powershell
# Flow 1 of .claude/skills/verify-notice: the blocked panel in order, the entered time once, both fields hidden outside BLOCKED, the correction and Back. scripts/ui-verify-android.ps1 dot-sources it once UiVerificationActivity shows UI verification.
Tap 'Notice blocked'; Row 'blocked' 'has:Last event: Opened Notice blocked', 'above:The required notice period|Entered inspection time: 23 Dec 2026, 16:00.', 'above:Entered inspection time|First available date', 'above:First available date|Review inspection time', 'once:Entered inspection time', 'seen:Review inspection time'
Negative 'above:First available date|Entered inspection time'
Tap 'Review inspection time'; Row 'correct' 'has:Last event: Review inspection time', 'once:Entered inspection time', 'has:First available date'
Tap 'Back'; Row 'back' 'has:Last event: Back from Notice blocked', 'seen:Notice two reasons', 'no:Prepare inspection notice'
Tap 'Notice two reasons'; Row 'two' 'has:Last event: Opened Notice two reasons', 'above:The required notice period|The inspection is outside', 'above:The inspection is outside|Entered inspection time: 23 Dec 2026, 20:00.', 'above:Entered inspection time|Review inspection time', 'once:Entered inspection time', 'no:First available date'
Tap 'Back'; Tap 'Notice valid'; Row 'valid' 'has:Last event: Opened Notice valid', 'has:Compliance check: Pass', 'has:Notice preview', 'no:Entered inspection time', 'no:First available date', 'no:Review inspection time'
Tap 'Back'; Tap 'Notice recorded'; Row 'recorded' 'has:Last event: Opened Notice recorded', 'above:Delivery: Email, 22 Dec 2026, 10:00|Compliance check: Fail', 'above:The required notice period|Review inspection time', 'above:Review inspection time|Done', 'seen:Review inspection time', 'seen:Done', 'no:Entered inspection time', 'no:First available date'
Dev shell input motionevent DOWN 540 2200; Dev shell input motionevent MOVE 540 600; Dev shell input motionevent UP 540 600; Start-Sleep 2; Row 'recorded-copy' 'seen:Copy notice', 'off:Copy notice'
Mark 'system-back'; Dev shell input keyevent 4; Start-Sleep 2; Row 'system-back' 'has:Last event: Back from Notice recorded', 'seen:Notice valid', 'no:Prepare inspection notice'
```

```powershell
# Flow 2 of .claude/skills/verify-notice: one swipe brings Review inspection time of Notice scroll on screen. scripts/ui-verify-android.ps1 dot-sources it once UiVerificationActivity shows UI verification.
Tap 'Notice scroll'; Row 'scroll-before' 'has:Last event: Opened Notice scroll', 'has:Compliance check: Fail', 'no:Review inspection time'
Negative 'once:Review inspection time'
Dev shell input motionevent DOWN 540 2200; Dev shell input motionevent MOVE 540 600; Dev shell input motionevent UP 540 600; Start-Sleep 2; Row 'scroll-after' 'has:Last event: Opened Notice scroll', 'once:Review inspection time', 'seen:Review inspection time'
Mark 'scroll-tap'; Tap 'Review inspection time'; Row 'scroll-tap' 'has:Last event: Review inspection time'
```

Flow 1 ends on the index after system Back from Notice recorded. Its `negative` asserts the suggestion above the entered time in Notice blocked.
Flow 2 ends on Notice scroll after the tap. Its `negative` asserts Review inspection time once before the swipe, and must fail. So `scroll-after` holds only after the swipe.

## Device runs (A3, A4, A5)
1. Before each run, check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
2. Build once from the card worktree with the Launch build command. Both runs install this APK.
3. Commit the skill, the flows and the index row as the run commit C. Run both Drive commands from C, each with a new `$out`.
4. In a later commit, set the Sync commit to C, with C in the commit subject. No covered file changes after C. C is on the branch only. At CLOSE, follow doc_sync.
5. Look at each screenshot. scroll-before.png shows the reasons and no correction button; scroll-after.png shows the button.
6. IF the dump of scroll-before holds Review inspection time, THEN A4 fails. The lane stops and asks the owner; it never replaces `no` with `off`.
7. After `aidlc card attempt` records the success, keep the captures with `aidlc evidence retain`, as ui-verify says.
8. IF a video row is Unverified or a video lasts more than 120 s, THEN the lane stops and asks the owner. A further split changes allow_paths.
The Notice screens have no before run: the app had no way to open them.

## Drafting evidence
These runs are older than T2-NOTICE-RECORDED-RESULT. No run shows the present row recorded or the row recorded-copy.
On the drafting base, emulator-5580, API 35, debug APK sha256 5b24a6e1c5a43d94f66ed89e0823c6483fe28cbea93ae4f9a9828cc9e337d10e:
- Flow 1 exited 0 after 187 s, with the rows blocked, negative, correct, back, two, valid, recorded, system-back and video Met. Its video lasted 66.8 s; the system-back mark came at 62.4 s.
- Flow 2 exited 0 after 129 s, with the rows scroll-before, negative, scroll-after, scroll-tap and video Met. Its video lasted 32.2 s; the scroll-tap mark came at 24.2 s.
- In flow 2 the dump before the swipe held no Review inspection time. After the swipe the button had bounds [105,1644][483,1697]. scroll-before.png shows reasons only; scroll-after.png shows the button.
- Flow 2 without its swipe: scroll-after was Not Met, with once and seen False. The tap then failed with no text Review inspection time, exit 1 after 195 s.
- An earlier one-flow run with a 400 ms input swipe moved the content about 630 px on a loaded host. scroll-after was Not Met there too.
- Each run booted its own emulator in 49 to 94 s, before the first step. The DoD passed in 9 s. On the base it failed with the missing skill file.
- All 26 mutants of `hygiene` made the DoD exit 1, and an unchanged rewrite passed.
- `selftest.ps1 -Only 9` passed on the candidate in 14 s, 9j with 28 skills.

## Later cards
- T2-NOTICE-SCROLL-FIXTURE (todo, a prerequisite) adds Notice scroll and `NoticeScrollVerification.kt`, which this skill covers.
- T2-CAPTURE-UI (todo) lists `feature/` and `res/` under `android/app/src/main/`, so it may change files this skill covers.
- A card that changes a covered file reruns both flows, as the skill says. Codex's design leaves the Notice acceptance of T2-CAPTURE-UI to its own preparation.

## Selftest before merge
`CLAUDE.md` asks for a full local selftest before a meta-layer change merges. `scripts/` and `.claude/` are meta layer.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit, with the PowerShell tool (L17).
It is not part of `dod_command`: aidlc stops a DoD after 9 minutes.
A7 needs `selftest: PASS`. If a gate fails, run that gate with `-Only` on the candidate and on the base commit, in separate scratch checkouts.
Record both results, then stop for an owner decision. A failure that the base also shows is evidence for that decision, not a pass.

## Size estimate
The prototype changes 59 lines against the drafting base: 42 in the skill, 10 in flow 1, 5 in flow 2 and 2 in docs/DELIVERY-CHAINS.md.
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
A new skill, `verify-notice`, drives the five Notice scenarios of the debug host on the emulator in two flows.

### Why / Intent
GitHub issue 656, card 6 of 6. No device check covered the Notice screens, because the app could not open them.

### How / Behaviour
Flow 1 checks the blocked panel in order and the entered time once, with and without a suggestion. It checks that both fields hide outside BLOCKED, the correction and Back.
Flow 2 checks that one swipe brings the correction of Notice scroll on screen. Each flow holds a negative check that must fail.

### System impact
One skill, two flow scripts and one index row. No app code, workflow or hook changes.

### Security
No secrets or real data. The fixtures hold made-up names, and no action sends a notice, writes the clipboard or records a delivery.

### Tests and review
The DoD pins the skill, its coverage, the index row and every flow step. Two emulator runs exit 0 well inside the recorder limit. R3 reviews the candidate.

### Risk
Low. The change adds files that only a verify run reads. The drag of flow 2 uses fixed Pixel_6 coordinates; another screen needs new ones.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 656.

### Docs
The skill states its coverage, launch, both flows and cleanup. `docs/DELIVERY-CHAINS.md` indexes it.

## Attempt evidence
