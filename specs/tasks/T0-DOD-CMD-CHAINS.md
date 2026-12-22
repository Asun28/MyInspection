---
id: T0-DOD-CMD-CHAINS
title: The 24 todo cards whose dod_command is two guarded commands chain them with && for cmd.exe, with the same commands and arguments
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - specs/tasks/T0-POST-MERGE-LESSONS.md
  - specs/tasks/T1-APP-BOUNDARY-ASSEMBLY.md
  - specs/tasks/T2-AUDIO-EVIDENCE.md
  - specs/tasks/T2-BULK-PHOTO-ASSIGNMENT.md
  - specs/tasks/T2-CAPTURE-UI.md
  - specs/tasks/T2-GHOST-EDGE-OVERLAY.md
  - specs/tasks/T2-MEDIA-ACCESS-BOUNDARY.md
  - specs/tasks/T2-ONDEVICE-DICTATION.md
  - specs/tasks/T3-HISTORY-COMPARE.md
  - specs/tasks/T3-PDF-RENDER-DEVICE.md
  - specs/tasks/T3-REPORT-EXPORT-CORE.md
  - specs/tasks/T3-REPORT-IMPORT-COMMIT.md
  - specs/tasks/T4-COMPLIANCE-OVERRIDE-IMPORT.md
  - specs/tasks/T5-BACKUP-IO.md
  - specs/tasks/T5-DIAGNOSTIC-EXPORT.md
  - specs/tasks/T5-LOCAL-DATA-ERASURE.md
  - specs/tasks/T5-LOCAL-MEDIA-RETENTION.md
  - specs/tasks/T5-OPERATION-EVENT-STORE.md
  - specs/tasks/T5-PROPERTY-RESTORE-INTEGRATION.md
  - specs/tasks/T5-PROPERTY-SNAPSHOT-CLOSURE.md
  - specs/tasks/T6-HHC.md
  - specs/tasks/T6-TEMPLATES-REST.md
  - specs/tasks/T7-REMEDIATION-PROVIDER-DECISION.md
  - specs/tasks/T7-REMEDIATION.md
  - specs/tasks/T0-DOD-CMD-CHAINS.md
requirements:
  - R1. The dod_command of each of the 24 cards shall be the two commands of its dod_command at commit ad2ad82f, each text copied unchanged, in the same order, joined by " && ".
  - R2. WHEN cmd.exe runs one of the 24 new dod_commands, each command shall receive the argument list that PowerShell passed to it from the base form.
  - R3. IF the first command exits non-zero, THEN the dod_command shall exit non-zero without starting the second command.
  - R4. WHEN the first command exits 0, the dod_command shall exit with the exit code of the second command.
  - R5. The card edit shall change only the dod_command line of each of the 24 cards.
forbid:
  - A change to another card, to scripts/check-cards.ps1, to scripts/_cards.ps1 or to aidlc
  - A change to a field of the 24 cards other than dod_command, such as status, depends_on, dod_exit, dod_assert or acceptance
  - A committed conversion or dry-run tool. The tool stays outside the tracked tree.
  - A Gradle build run as proof of equivalence
non_goals:
  - "The 21 todo cards whose dod_command needs PowerShell (T0-DOD-CMD-PAYLOADS)."
  - "Whether each card's two commands still prove that card's acceptance. Each card's own run decides that."
  - "Merged, superseded and archived cards that hold the PowerShell form. They do not run again."
  - "A check-cards or aidlc rule that refuses a dod_command cmd.exe cannot run. A separate card may add one."
  - "The scaffold-era sentence of specs/README.md:36 that says pwsh -Command runs a dod_command. T1-CARD-VALIDATION-CI owns specs/README.md."
acceptance:
  - "A1 [R1] [R5] The DoD reads the 24 card ids from this card's allow_paths and each card text at ad2ad82f. Each dod_command equals its two base commands joined by ' && ' (dod)."
  - "A2 [R5] Each of the 24 card files equals its ad2ad82f text apart from the dod_command line. The DoD also runs git diff --check against ad2ad82f over every allow_paths entry (dod)."
  - "A3 [R2] The DoD finds no ';', '$', '{', '}' or single quote outside double quotes in any of the 24 dod_command lines (dod)."
  - "A4 [R2] [R3] [R4] The dry run of section Equivalence proof passes for the 24 cards in every scenario. Both forms give the same pass or fail, argv lists, stdout and child diagnostics."
  - "A5 [R3] [R4] In the dry run the new form exits 0 after both calls in ok. In fail-k it exits 7, the failing call's code, after exactly k calls."
  - "A6 [R2] The dry run also runs each base dod_command through cmd.exe. The defect shows: the first command receives PowerShell words as arguments, or cmd.exe cannot start it."
  - "A7 The compatibility check of section Equivalence proof flags 45 todo cards on base and 21 on the candidate. The 21 are the cards of T0-DOD-CMD-PAYLOADS."
  - "A8 Before the edit, no goal of aidlc goal list holds one of the 24 cards, and each card's status is todo."
  - "A9 Before the edit, each of the 24 card files at the card base equals its ad2ad82f text byte for byte. On any difference the run stops for the owner to re-pin."
  - "A10 [R5] check-cards passes (dod). On the card base and the candidate, check-cards and aidlc cards validate --worktree run over the whole registry."
  - "A11 Every card on both sides keeps the same findings and blocking strings. The one exception is the check-cards [CARD-ID-REUSE] list that this new T0 card joins."
  - "A12 git diff --check from the card base commit to the candidate commit exits 0."
  - "A13 RED first: on the card's base the DoD exits 1 and prints [DOD-FAIL] T0-POST-MERGE-LESSONS holds PowerShell syntax outside double quotes."
  - "A14 Attempt evidence for A4 to A13 holds commands, per-card or aggregate counts and result lines. Each complete output stays outside the tree, named with its SHA-256."
dod_command: node -e "const fs=require('fs'),cp=require('child_process');const C=String.fromCharCode,D=C(36),Q=C(34),N=C(10),K='dod_command: ';const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const B='ad2ad82f946e875ca1832f750474006e0e14ee5f',G='; if ('+D+'LASTEXITCODE -ne 0) { exit 1 }',own='specs/tasks/T0-DOD-CMD-CHAINS.md';const dod=t=>{const l=t.split(N).filter(x=>x.startsWith(K));if(l.length!==1)f('not one dod_command line');return l[0].slice(13)};const fm=fs.readFileSync(own,'utf8').split(N);let i=fm.indexOf('allow_paths:');const ap=[];while(fm[++i]&&fm[i].startsWith('  - '))ap.push(fm[i].slice(4));const ids=ap.filter(p=>p.startsWith('specs/tasks/')&&p!==own).map(p=>p.slice(12,-3));if(ids.length!==24)f('allow_paths names '+ids.length+' cards, not 24');for(const id of ids){const bt=cp.execFileSync('git',['show',B+':specs/tasks/'+id+'.md'],{encoding:'utf8'}),wt=fs.readFileSync('specs/tasks/'+id+'.md','utf8');let o=dod(bt);if(o.endsWith('; exit 0'))o=o.slice(0,-8);if(o.endsWith(G))o=o.slice(0,-G.length);const p=o.split(G+'; ');if(p.length!==2)f(id+' base dod_command is not two guarded commands');const n=dod(wt);let q=0;for(const c of n){if(c===Q)q=1-q;else if(!q&&(c===D||c===C(39)||';{}'.includes(c)))f(id+' holds PowerShell syntax outside double quotes')}if(n!==p.join(' && '))f(id+' dod_command is not its two base commands joined by &&');const bl=bt.split(N),wl=wt.split(N);if(bl.length!==wl.length||bl.some((l,j)=>l!==wl[j]&&!l.startsWith(K)))f(id+' changes a line other than dod_command')}const r=cp.spawnSync('git',['diff','--check',B,'--',...ap],{encoding:'utf8'});if(r.status!==0)f('git diff --check: '+(r.stdout+r.stderr).trim().split(N)[0]);console.log('[DOD-CHAINS-OK] '+ids.length)" && pwsh -NoProfile -File scripts/check-cards.ps1 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The node check prints [DOD-CHAINS-OK] 24, check-cards exits 0, and the command prints [DOD-PASS]. On base the node check prints [DOD-FAIL] T0-POST-MERGE-LESSONS holds PowerShell syntax outside double quotes and exits 1.
review_gate: codex {verdict:pass}
budget: 60
tdd: true
sweep: "node compat.mjs over specs/tasks at ad2ad82f flags 45 todo cards, the 45 ids of issue 679. The parser puts 24 in this card and 21 in T0-DOD-CMD-PAYLOADS. Outside specs/tasks/, only archived cards hold 'LASTEXITCODE -ne 0) { exit 1 }'. No live guide teaches that form."
hygiene: R4 mutants M1 to M6 of section Mutants, one at a time in the card worktree. Each must make the DoD print its named [DOD-FAIL] line and exit 1. The unchanged tree must pass, and each mutated file is restored by bytes.
doc_sync: None after merge.
---

# T0-DOD-CMD-CHAINS

## Deliverable
24 todo cards get a dod_command that cmd.exe can run (issue #679, card 1 of 2).
Each new dod_command is the two base commands joined by `&&`, each copied unchanged from the base text.
No other line of the 24 cards changes.

## Why
- aidlc runs a dod_command on the github ship path through the platform shell (`aidlc.config.json:11`, AIDLC `src/review/mutants.ts:182`, `CLAUDE.md:112`).
- On Windows, Node runs it as `cmd.exe /d /s /c "<dod_command>"`.
- 45 todo cards still hold the PowerShell form of the scaffold era, for example `A; if ($LASTEXITCODE -ne 0) { exit 1 }; B`.
- cmd.exe does not split at `;`. The first command receives `;`, `if`, `($LASTEXITCODE` and the rest as arguments, and the second never starts.
- T3-PDF-DEVICE-ACCEPTANCE had the same defect and was fixed in 77f4d2f0 with `&&`. This card applies that fix to 24 more cards.

## Decision
Codex's solution for #679 decides, under the owner's standing delegation (answer-W3, section #679).
- Two registry cards. This card converts the 24 simple chains. T0-DOD-CMD-PAYLOADS moves the 21 PowerShell payloads into scripts.
- The AIDLC shell and the card checkers stay unchanged.
- The conversion and the proof tools stay outside the tracked tree. No step evaluates registry text dynamically.

## The 24 cards
22 cards run two Gradle commands. T0-POST-MERGE-LESSONS runs two pwsh -File commands. T7-REMEDIATION-PROVIDER-DECISION runs check-cards and then `git diff --check`.
The PowerShell parser classifies a base dod_command as a chain only in this form:
- a native command, then `if ($LASTEXITCODE -ne 0) { exit 1 }`, then a native command;
- then optionally one more guard, then optionally `exit 0`.
Each native command is `cmd`, `pwsh` or `git`, with bare words, parameters and double-quoted constants only.
Each command text has no `$`, backtick, single quote, `;`, brace, parenthesis, `@`, `&`, `|`, `<`, `>`, `^` or `%` outside double quotes.

## Conversion
- New dod_command: the parser extent text of command 1, then ` && `, then the parser extent text of command 2.
- The trailing guard and the trailing `exit 0` go: `&&` already gives the exit code of the second command.
- A failing chain now exits with the failing command's own code, not with 1. aidlc compares the exit code with `dod_exit` 0 only (`src/loop/card-attempt.ts:130`).
- Each card file is read as UTF-8, and only its one `dod_command:` line is replaced.

## Equivalence proof
No Gradle build runs. The run writes a temporary tool outside the tracked tree, for example under `_local/`.
The drafter's tools are in the main checkout at `_local/orch-2026-12-19/issue-679/`: `convert.ps1`, `compat.mjs` and `harness/`.
1. Capture: the run reads the 45 base lines at ad2ad82f and asserts the 45 ids of the issue, status todo, A8 and A9.
2. Compatibility check: outside double quotes, a dod_command with `;`, `$`, `{`, `}` or a single quote is flagged. Base flags 45 todo cards, the candidate 21.
3. Static argv: for each command, the argv that the PowerShell AST passes equals the C runtime split of the new text.
4. Dry run: `dodCall` of AIDLC runs the base line on the scaffold path (`pwsh -NoProfile -Command` with the scaffold DoD prefix) and the new line on the github path.
   - Recording substitutes stand for Gradle (`android\gradlew.bat`), git and each pwsh -File script.
   - Scenarios: ok (all calls exit 0), dup (marker output twice), none (no marker output) and empty (no repository files).
   - Further scenarios: fail-k, where call k exits 7, for each call k of ok.
   - Both forms must agree on pass or fail, the argv list of each call in order, stdout and the child diagnostics on stderr.
   - The base form's own NativeCommandExitException record is left out of that comparison. It is the scaffold wrapper; cmd.exe prints none.
   - The new form must exit 0 after both calls in ok, and 7 after exactly k calls in fail-k.
5. Text and registry: the DoD compares each card file with its ad2ad82f text and runs `git diff --check` against ad2ad82f.
   check-cards and aidlc cards validate run over the whole registry on the card base and the candidate. Their findings must match per A11. `git diff --check <card base> <candidate>` must exit 0 (A12).

ad2ad82f is pinned because the 24 base lines come from it. A9 stops the run before the edit if the card base holds other text for one of the 24 files.
The owner then re-pins the commit. On 2026-12-22 all 45 issue card files at origin/master 74b34581 equalled ad2ad82f.

Known differences, each by design:
- On a failure the base form printed a PowerShell NativeCommandExitException line on stderr. cmd.exe prints none, and the failing command's own output stays.
- A `--tests "pattern.*"` argument now reaches `android\gradlew.bat` with its quotes. By quoting rules, the JVM launcher then expands no wildcard. The dry run shows equal argv at the substitute; it does not observe the JVM.

The drafter's prototype ran steps 1 to 5 on ad2ad82f. It converted 24 cards, and the compatibility count went from 45 to 21.
No scenario differed in pass or fail, argv, stdout, diagnostics or the new form's exit code. No registry finding changed.

## Mutants
- M1: set the dod_command of T6-HHC back to its base line. Expected: `[DOD-FAIL] T6-HHC holds PowerShell syntax outside double quotes`.
- M2: swap the two commands of T2-CAPTURE-UI. Expected: `[DOD-FAIL] T2-CAPTURE-UI dod_command is not its two base commands joined by &&`.
- M3: remove the quotes around the `--tests` pattern of T5-BACKUP-IO. Expected: the same line for T5-BACKUP-IO.
- M4: delete the allow_paths entry of T7-REMEDIATION. Expected: `[DOD-FAIL] allow_paths names 23 cards, not 24`.
- M5: append ` x` to the title line of T6-HHC. Expected: `[DOD-FAIL] T6-HHC changes a line other than dod_command`.
- M6: append a space to the last line of this card. Expected: a line starting `[DOD-FAIL] git diff --check: specs/tasks/T0-DOD-CMD-CHAINS.md:`.

## Overlap
- No running lane holds one of the 24 card files. T7-REMEDIATION-PROVIDER-DECISION lists `specs/tasks/T7-REMEDIATION.md` in its allow_paths, so the two cards run apart.
- A branch `T2-GHOST-EDGE-OVERLAY` of 2026-09 exists. It does not change that card file.
- An orch hold on one of the 24 cards stays. This card changes no hold, status or dependency.

## Size estimate
The prototype changes 48 lines: one deleted and one added line in each of the 24 card files.
The budget is 60. With the run records of this card file, the whole PR is about 90 to 105 changed lines.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the node check prints `[DOD-CHAINS-OK] 24`, check-cards exits 0, and the command prints `[DOD-PASS]`.

## PR summary
### What
24 todo cards get a dod_command that cmd.exe can run. Each joins its two base commands with `&&`.

### Why / Intent
GitHub issue 679, card 1 of 2. aidlc runs a dod_command through cmd.exe, which cannot run the PowerShell guard form.

### How / Behaviour
Only the dod_command line of each card changes. Each command text stays byte for byte as at ad2ad82f.
The second command now runs only when the first exits 0. A failing chain exits with the failing command's code.

### System impact
24 card files and this card file change. No script, checker, workflow or app code changes.

### Security
No secrets, endpoints or data. The change touches card text only.

### Tests and review
The DoD compares each card with its ad2ad82f text and runs check-cards. A dry run with recording substitutes compares both forms. R3 reviews the candidate.

### Risk
Low. A wrong conversion shows when a card's own run starts its DoD.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 679.

### Docs
None. T0-DOD-CMD-PAYLOADS converts the other 21 cards, and issue 679 stays open until it merges.

## Attempt evidence
Tools and full outputs are in the main checkout under `_local/lanes/T0-DOD-CMD-CHAINS/`, outside the tracked tree. Hashes are SHA-256.

| Item | Proof | Result |
|---|---|---|
| A1 | DoD, node check | `[DOD-CHAINS-OK] 24` |
| A2 | DoD, node check: line compare with ad2ad82f, then `git diff --check` | 24 of 24 cards differ only in dod_command; diff check exit 0 |
| A3 | DoD, node check: quote scan of each new dod_command | 0 cards hold `;`, `$`, `{`, `}` or `'` outside double quotes |
| A4 | `node harness/equiv.mjs` through aidlc `dodCall`, 24 cards | `[EQUIV] cards=24 scenarios=144 differing=0` |
| A5 | same run, chain exit check | 72 of 72 ok and fail-k scenarios: exit 0 after 2 calls, exit 7 after k calls |
| A6 | same run, base form through cmd.exe | 23 first commands got PowerShell words; T7-REMEDIATION-PROVIDER-DECISION could not start (exit 64) |
| A7 | `node compat.mjs` on base and candidate dods | base flagged 45 (the issue ids); candidate 21, equal to the T0-DOD-CMD-PAYLOADS allow_paths |
| A8 | `aidlc goal list` before the edit | 141 goals; 0 hold one of the 24 cards; 24 of 24 status todo |
| A9 | `git show ad2ad82f:<card>` and `cmp` before the edit | 24 of 24 byte equal at card base 50981ade |
| A10 | check-cards and `aidlc cards validate --worktree`, base and candidate | check-cards PASS 303 cards on both; validate 530 cards, 165 blocking strings on both |
| A11 | `compare-checkcards.mjs`, `compare-validate.mjs` | 0 changed lines; 0 cards with changed findings or blocking strings |
| A12 | `git diff --check 50981ade <candidate>` | exit 0 |
| A13 | DoD on card base 50981ade through `dodCall` | exit 1, `[DOD-FAIL] T0-POST-MERGE-LESSONS holds PowerShell syntax outside double quotes` |
| A14 | `hash-evidence.mjs` over the files below | listed below |

Mutants M1 to M6, one at a time with byte restore: 6 of 6 killed with the named `[DOD-FAIL]` line and exit 1. The unmutated tree prints `[DOD-CHAINS-OK] 24`.
Static argv: convert.ps1 found the PowerShell AST argv equal to the C runtime split for 48 of 48 commands.

Evidence files:
- `red-full.txt` b96093740a85f83191af717d6c45cbf1a29807ab496e7fdd0b580394c1983cc3
- `convert.txt` bf33b5913c1034a974ad4d7b7c8cf82a9db595f3fb2ed9dd6c68e12c3f7df9ad
- `convert-report.json` 76745b29a1764a9f93403d8fd30e68b8d0e85b9ea592c8d5c22908a67f691c8a
- `chains.diff` c516bb39d008d0654827543859a76088bf123df556cc3da9221b339a17b9c241
- `equiv-run.log` da9f1abe4eeccf560bc79b9296b631b5acacb87a342c0801d7890415a325c8d1
- `equiv-out/summary.txt` f2ff15e15563aba6abc6f5101029bee7824086510e0721e86af4ab818838d8df
- `equiv-out/results.jsonl` 5246be6fb5680f706018e6f5cc6f166146069031e5b209c54933d8773b4e5036
- `a6.txt` 190e64180eaba6b03f4f0ff15493873763cbb4cf07947a78dee3fa0f6a64f288
- `compat-base.txt` 70293469453ddf5029cde0dc486da5e839e79c507329616c1c79dafe20bfd1d1
- `compat-cand.txt` 6d21d60053d53e75780be3594121af9b983257ade750c37862176499be3541fb
- `goal-list.json` 321ef22cad2ad3834287727c4390375354b3d4de8a3f0f7391e32a55de438a73
- `check-cards-base.txt` c838889cfda16392191868e67708cae399069fc88f5c5b4f59f40a83a9a716e5
- `check-cards-cand.txt` c838889cfda16392191868e67708cae399069fc88f5c5b4f59f40a83a9a716e5
- `compare-checkcards.txt` 72a6482ea773f9afbd4a6aee53931e83a55053e1f56447e8489431aae8f891ec
- `validate-base.json` a4c0990afc4066d51237dacef6a744519dfdc2a30302ff749f301bc4adff4eac
- `validate-cand.json` cd93b94a60c672e7139dcbdb39937f0dad009ac650931f0a916f5586d493a060
- `compare-validate.txt` 3cc308b29a7f27ebb8f9ca106bde03b767f76ea2298f2d2c451da2eb0802446e
- `mutants.txt` 0d06213fa59d07624451d469604f6316c8c7a4f9430632885f02bab0b8ba9627
- `a12-worktree.txt` 41cbe7a9ad5b6c043eb12017b5724f94ffacc55e3cd99bbdec3db0e9853a5e41
