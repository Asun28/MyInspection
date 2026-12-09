---
id: T0-MAIN-SCREEN-SEEN-EDGES
title: Two crafted nodes make the verify-main-screen seen test fail when the top or the right root-edge condition is dropped
status: merged
depends_on: []
parallelizable_with: []
allow_paths:
  - specs/tasks/T0-MAIN-SCREEN-SEEN-EDGES.md
requirements:
  - R1. WHEN the DoD runs from the checkout root, it shall load the function lines of the verify-main-screen driver block into pwsh and evaluate Check 'seen:<text>' on a crafted dump whose first node has bounds [0,0][1080,2400], with a status bar [0,0][1080,100] and a navigation bar [0,2300][1080,2400].
  - R2. The DoD shall expect seen False for a node above the root top that meets every other seen condition (Above, [10,-60][300,-10]), and for a node past the root right edge that meets every other seen condition (Wide, [1000,200][1200,260]).
  - R3. The DoD shall keep the seven node expectations of T0-MAIN-SCREEN-SEEN-API33 unchanged.
  - R4. IF the seen check of the driver drops its left, top, right or bottom root-edge condition, THEN the DoD shall exit 1 and name the crafted node that fails only that condition.
  - R5. The card shall change no file but this card file, so .claude/skills/verify-main-screen/SKILL.md stays byte-identical to the base.
forbid:
  - A change to .claude/skills/verify-main-screen/SKILL.md or to any other file outside allow_paths, or any change to the AIDLC repository; a finding against the driver becomes a follow-up issue
  - Writing a mutant into any worktree or the main checkout of this repository; each mutant lives in a scratch copy outside the repository
  - A device, emulator or adb call
non_goals:
  - "Running this check in CI, selftest or verify.ps1. No job runs a skill driver check today, and adding one is a separate decision."
  - "A replay on the retained API 35 dumps of T0-MAIN-SCREEN-INSETS. They live outside the repository, and none of their nodes lies above the root top or past the root right edge (see Facts)."
  - "Editing the merged card T0-MAIN-SCREEN-SEEN-API33. Its Known gap paragraph stays as history; the PR of this card closes issue 541."
acceptance:
  - "A1 [R1][R2][R3] The DoD on the candidate exits 0 and prints [DOD-PASS] seen holds on 9 crafted nodes; the driver parses (dod)."
  - "A2 [R2][R4] RED first - on the base, a scratch copy of SKILL.md without the top-edge condition makes this DoD exit 1 with [DOD-FAIL] seen on Above is True, expected False, and makes the DoD of T0-MAIN-SCREEN-SEEN-API33 exit 0. The unmutated base gives exit 0 under this DoD, because the driver already holds the condition. Attempt evidence states this and holds each exit code and line."
  - "A3 [R4] Guard sweep - each of the eight hygiene mutants, in a scratch copy of SKILL.md outside the repository, makes the DoD exit 1 with [DOD-FAIL] seen on <node> is True, expected False for the node the Mutants table names. An unchanged copy written by the same runner has the SHA-256 of the base file and exits 0. The SHA-256 of the worktree SKILL.md equals the base file before and after the sweep. Attempt evidence holds the table (reviewer-verified against the diff)."
  - "A4 [R5] git diff --name-only from the base to the candidate lists only specs/tasks/T0-MAIN-SCREEN-SEEN-EDGES.md (reviewer-verified against the diff)."
dod_command: node -e "const fs=require('fs'),os=require('os'),path=require('path'),cp=require('child_process');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const N=String.fromCharCode(10),D=String.fromCharCode(36),Q=String.fromCharCode(34),A=String.fromCharCode(39),F=String.fromCharCode(96).repeat(3);const t=fs.readFileSync('.claude/skills/verify-main-screen/SKILL.md','utf8').split(String.fromCharCode(13)).join('');const a=t.indexOf(F+'powershell'+N),z=t.indexOf(N+F,a+1);if(a<0||z<0)f('no powershell block in verify-main-screen');const drv=t.slice(a+14,z);const fn=drv.split(N).filter(l=>l.startsWith('function '));if(!fn.some(l=>l.includes('function Check('))||!fn.some(l=>l.includes('function Rect(')))f('the driver defines no Check or Rect function');const dir=fs.mkdtempSync(path.join(os.tmpdir(),'mi-seen-')),dp=path.join(dir,'drive.ps1'),hp=path.join(dir,'harness.ps1');const x='<hierarchy><node text=^^ bounds=^[0,0][1080,2400]^><node text=^Ok^ bounds=^[10,200][300,260]^/><node text=^Under^ bounds=^[10,20][300,80]^/><node text=^Zero^ bounds=^[10,200][10,260]^/><node text=^Flat^ bounds=^[10,200][300,200]^/><node text=^Neg^ bounds=^[-10,200][300,260]^/><node text=^Off^ bounds=^[10,2500][300,2560]^/><node text=^Flip^ bounds=^[10,260][300,200]^/><node text=^Above^ bounds=^[10,-60][300,-10]^/><node text=^Wide^ bounds=^[1000,200][1200,260]^/></node></hierarchy>'.split('^').join(Q);const W={Ok:'True',Under:'False',Zero:'False',Flat:'False',Neg:'False',Off:'False',Flip:'False',Above:'False',Wide:'False'};const h=['~e = ~null','~null = [System.Management.Automation.Language.Parser]::ParseFile('+A+dp+A+', [ref]~null, [ref]~e)',A+'PARSE-ERRORS '+A+' + ~e.Count','~script:sys = @(,[int[]](0,0,1080,100)) + @(,[int[]](0,2300,1080,2400))','~script:ui = [xml]'+A+x+A,'foreach (~c in '+Object.keys(W).map(s=>A+s+A).join(',')+') { '+A+'SEEN '+A+' + ~c + '+A+'='+A+' + (Check ('+A+'seen:'+A+' + ~c)) }'].join(N).split('~').join(D);let r;try{fs.writeFileSync(dp,drv);fs.writeFileSync(hp,fn.join(N)+N+h+N);r=cp.spawnSync('pwsh',['-NoProfile','-NonInteractive','-File',hp],{encoding:'utf8'})}finally{fs.rmSync(dir,{recursive:true,force:true})}if(r.error||r.status!==0)f('pwsh did not run the harness cleanly, status='+r.status+(r.error?' '+r.error.message:''));const L=((r.stdout||'')+(r.stderr||'')).split(N).map(s=>s.trim());if(!L.includes('PARSE-ERRORS 0'))f('the driver block does not parse: '+L.filter(s=>s.startsWith('PARSE')).join(' '));for(const k of Object.keys(W)){const g=L.find(s=>s.startsWith('SEEN '+k+'='));if(g!=='SEEN '+k+'='+W[k])f('seen on '+k+' is '+(g?g.slice(6+k.length):'missing')+', expected '+W[k])}console.log('[DOD-PASS] seen holds on 9 crafted nodes; the driver parses')"
dod_exit: 0
dod_assert: The node check reads the driver block of verify-main-screen, loads its function lines into pwsh, and on a crafted dump gets seen True for a clear node and False for a node under the status bar, a zero-width node, a zero-height node, a node with a negative left edge, a node below the root bounds, a node whose height is inverted, a node above the root top and a node past the root right edge; pwsh exits 0 and the whole driver block parses with 0 errors; prints [DOD-PASS]. With the top-edge condition dropped it exits 1 with [DOD-FAIL] seen on Above is True, expected False, and with the right-edge condition dropped it names Wide. It runs no device.
review_gate: codex {verdict:pass}
budget: 1
tdd: true
hygiene: R4 mutants in a scratch copy of SKILL.md outside the repository, each must make the DoD exit 1 and name its node - drop the top root-edge condition (Above); drop the right root-edge condition (Wide); drop the left root-edge condition (Neg); drop the bottom root-edge condition (Off); drop the minus sign from the Rect pattern (Neg); drop the positive-width condition (Zero); drop the positive-height condition (Flat); drop the Covered term (Under). An unchanged copy written by the same runner must keep the base SHA-256 and exit 0.
sweep: "verify-main-screen is the only file that defines Rect and Covered and the only Check that takes a has, no, on, off or seen condition; the Check functions under scripts/ are unrelated helpers. aidlc cards impact T0-MAIN-SCREEN-SEEN-API33 on 5d6c3033 (2026-12-10) lists no test file and one open card that declares .claude/skills/verify-main-screen/SKILL.md, T2-CAPTURE-UI (todo), which rewrites the screen and the flow and keeps the seen rule. This card changes no file it shares."
doc_sync: None after merge. The aidlc loop does not run post-merge.ps1 r5 or update docs/TASK-BOARD.md. The Sync commit of verify-main-screen stays, because this card changes no covered file.
---

# T0-MAIN-SCREEN-SEEN-EDGES

## Deliverable
The `dod_command` of this card is the test. It is the DoD of T0-MAIN-SCREEN-SEEN-API33 with two more crafted nodes:
- `Above` `[10,-60][300,-10]`: its top lies above the root top. It meets every other seen condition.
- `Wide` `[1000,200][1200,260]`: its right edge lies past the root right edge. It meets every other seen condition.

No other file changes. The PR adds the Attempt evidence to this card file.

## Why
GitHub issue 541. The guard sweep of T0-MAIN-SCREEN-SEEN-API33 (PR 540) left two mutants alive: the top-edge and the
right-edge root conditions. No crafted node failed only one of those conditions. That card could not add the nodes
without a DoD amend, so it recorded the gap. This card closes issue 541 through the aidlc loop.

## Decisions
1. Crafted nodes, not the replay dumps. The API 35 dumps live outside the repository, and no node in them lies above
   the root top or past the root right edge, so a replay cannot fail either condition.
2. The test stays in the `dod_command`, as in T0-MAIN-SCREEN-SEEN-API33. No CI job, selftest gate or test runner reads
   a skill driver today. A durable runner is a separate decision (non-goal).
3. RED uses a real mutant. The driver on the base already holds both conditions, so the unmutated base passes this DoD.
   RED first is the top-edge mutant on the base: this DoD exits 1, and the DoD of T0-MAIN-SCREEN-SEEN-API33 exits 0.
4. Each crafted node except Ok fails exactly one seen condition; Ok fails none (Node table). So each root-edge mutant turns exactly one node True.
   The DoD reports the first node in its order that differs, so each mutant has one expected line.

## Node table
Root `[0,0][1080,2400]`, status bar `[0,0][1080,100]`, navigation bar `[0,2300][1080,2400]`. DoD order as listed.

| Node | Bounds | Condition it fails | Expected seen |
|---|---|---|---|
| Ok | `[10,200][300,260]` | none | True |
| Under | `[10,20][300,80]` | not covered (status bar) | False |
| Zero | `[10,200][10,260]` | positive width | False |
| Flat | `[10,200][300,200]` | positive height | False |
| Neg | `[-10,200][300,260]` | left edge inside the root | False |
| Off | `[10,2500][300,2560]` | bottom edge inside the root | False |
| Flip | `[10,260][300,200]` | positive height | False |
| Above | `[10,-60][300,-10]` | top edge inside the root | False |
| Wide | `[1000,200][1200,260]` | right edge inside the root | False |

## Mutants (hygiene)
Each mutant changes one text in a copy of `.claude/skills/verify-main-screen/SKILL.md` from the base. The runner
refuses a text that does not occur exactly once in the file. A mutant counts as killed only when the DoD exits 1 with
`[DOD-FAIL] seen on <node> is True, expected False` for the node below; a parse failure does not count.

| Mutant | Change in the `Check` or `Rect` line | Node |
|---|---|---|
| top edge | remove ` -and $r[1] -ge $w[1]` | Above |
| right edge | remove ` -and $r[2] -le $w[2]` | Wide |
| left edge | remove ` -and $r[0] -ge $w[0]` | Neg |
| bottom edge | remove ` -and $r[3] -le $w[3]` | Off |
| Rect sign | replace `'-?\d+'` with `'\d+'` | Neg |
| positive width | remove `$r[2] -gt $r[0] -and ` | Zero |
| positive height | remove `$r[3] -gt $r[1] -and ` | Flat |
| not covered | remove ` -and -not (Covered $r)` | Under |

## Facts read on 2026-12-10
- The `seen` branch of `Check` at `5d6c3033` is
  `$r[2] -gt $r[0] -and $r[3] -gt $r[1] -and $r[0] -ge $w[0] -and $r[1] -ge $w[1] -and $r[2] -le $w[2] -and $r[3] -le $w[3] -and -not (Covered $r)`.
- The DoD of T0-MAIN-SCREEN-SEEN-API33 on `5d6c3033` exits 0 with `[DOD-PASS] seen holds on 7 crafted nodes; the driver parses`.
- Its Attempt evidence records the top-edge and the right-edge root mutants at exit 0.
- The retained dumps `D:/wt/MyInspection-captures/T0-MAIN-SCREEN-INSETS/after/ui.xml` (34 nodes, sha256
  `02fad6d1973f1284b1a8b9b76dad8d5539c57357e0f27774880fc93da1892db5`) and `.../before/ui.xml` (37 nodes, sha256
  `48bb114fac3f60fd082cac70967788b14d8a5ec7b92fedad7190b8d38509ff20`) each have the root `[0,0][1080,2400]` and no node
  above its top or past its right edge.

## Size estimate
No line outside this card file changes: 0 counted lines. Budget 1, the smallest value the field takes. The card file
does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: `dod_command` above, from the checkout root. It runs under cmd.exe as one `node -e` script whose payload
  holds no `"`, `%`, `$`, backtick or backslash; quotes, dollar signs and fences come from `String.fromCharCode`.
  It writes the harness and the driver copy to a new directory under the system temporary directory and deletes it.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## PR summary
### What
The seen test of the verify-main-screen driver gains two crafted nodes. One lies above the window root, one past its right edge.

### Why / Intent
Closes #541. The top-edge and the right-edge root mutants passed the DoD of T0-MAIN-SCREEN-SEEN-API33.

### How / Behaviour
The DoD runs `Check` on nine crafted nodes in pwsh. Each node fails at most one seen condition.

### System impact
Only this card file changes. The driver, app code, scripts and CI stay as they are.

### Security
No secrets, no real data, no device.

### Tests and review
Eight hygiene mutants each make the DoD exit 1 and name their node. R3 reviews the candidate.

### Risk
Low. No runtime file changes.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 541.

### Docs
None. The verify-main-screen skill text already states the seen rule.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A2 RED | Top-edge mutant of the base `eb3acef2` in a scratch copy of SKILL.md; both DoDs run from the copy root | This DoD: exit 1, `[DOD-FAIL] seen on Above is True, expected False`. DoD of T0-MAIN-SCREEN-SEEN-API33: exit 0, `[DOD-PASS] seen holds on 7 crafted nodes; the driver parses`. |
| A2 base | This DoD on the unmutated base `eb3acef2` (the identity copy and the worktree) | exit 0, `[DOD-PASS] seen holds on 9 crafted nodes; the driver parses`. The base cannot be RED, because its driver already holds both conditions; the gap was in the test. |
| A1 | DoD in the card worktree on the candidate | exit 0, `[DOD-PASS] seen holds on 9 crafted nodes; the driver parses` |
| A3 | Guard sweep below, one runner, eight mutants and one unchanged copy | 8 of 8 mutants exit 1 and name the node of the Mutants table. The unchanged copy keeps the base sha256 and exits 0. The worktree SKILL.md sha256 is the same before and after. |
| A4 | `git diff --name-only` from the base `eb3acef2` to the candidate | `specs/tasks/T0-MAIN-SCREEN-SEEN-EDGES.md` only |

Guard sweep. Runner: `C:\Users\Admin\AppData\Local\Temp\claude\s\788118187628\scratchpad\mi-541\sweep.mjs`. It only reads the
worktree SKILL.md. It writes each copy to
`C:\Users\Admin\AppData\Local\Temp\claude\s\788118187628\scratchpad\mi-541\build\sweep\<mutant>\.claude\skills\verify-main-screen\SKILL.md`
and runs each DoD under cmd.exe from that copy root. It refuses a change text that does not occur exactly once.
The worktree SKILL.md and the base blob both have sha256 `3de51a63b16bcabd35f8c825ca1b46ef89c50bb86e46b5594a1043a4881bbbfb`,
before and after the sweep.

| Mutant | Copy sha256 | DoD of T0-MAIN-SCREEN-SEEN-API33 | This DoD |
|---|---|---|---|
| unchanged copy | `3de51a63b16bcabd35f8c825ca1b46ef89c50bb86e46b5594a1043a4881bbbfb` | exit 0, 7 crafted nodes | exit 0, 9 crafted nodes |
| top edge | `e55733e96d17870210c9af54aedbdf4cf67d7b83efbf14c109aeca933d02ac67` | exit 0, 7 crafted nodes | exit 1, seen on Above is True |
| right edge | `0cf8ac661a49ff39ee4b1ba0e6999527c6433f3cedfc8779462189bdbbc65acf` | exit 0, 7 crafted nodes | exit 1, seen on Wide is True |
| left edge | `9fde2729fa0fb4c30421f749dc7ec89f81b778ab4b301470e84afa1ba1f33771` | exit 1, seen on Neg is True | exit 1, seen on Neg is True |
| bottom edge | `f6b206c12975f15c774ed346ee0987a6a6ecfabde9dc087ca49a4bd3f2f41a09` | exit 1, seen on Off is True | exit 1, seen on Off is True |
| Rect sign | `e42b3ae2d158baf023cae5683b36cf5df69d0fcccaa2918ef5f8060e0c36bb55` | exit 1, seen on Neg is True | exit 1, seen on Neg is True |
| positive width | `e1edf9df40e0298ede424e243cc982893831005a9c4bb435b5f2331690d7ae7e` | exit 1, seen on Zero is True | exit 1, seen on Zero is True |
| positive height | `e505de1ea22aabfb940787403426d0b21131ca564e6a76f53198a41fada4109b` | exit 1, seen on Flat is True | exit 1, seen on Flat is True |
| not covered | `37304545e9b623dbd0c83b0920d897aab92fe8138301c0dbc0759629073fe42c` | exit 1, seen on Under is True | exit 1, seen on Under is True |

Each `exit 1` line is `[DOD-FAIL] seen on <node> is True, expected False`. Each `exit 0` line is
`[DOD-PASS] seen holds on <n> crafted nodes; the driver parses`. Full output:
`C:\Users\Admin\AppData\Local\Temp\claude\s\788118187628\scratchpad\mi-541\build\sweep.txt`.

Processes: each DoD ran as a synchronous child (cmd.exe, node, pwsh) of the runner and ended before the next one. No
device, emulator or adb call was made.
