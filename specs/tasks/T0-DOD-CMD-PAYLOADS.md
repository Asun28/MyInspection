---
id: T0-DOD-CMD-PAYLOADS
title: The 21 todo cards whose dod_command is a PowerShell program run it from scripts/dod/<ID>.ps1, unchanged, so cmd.exe can start it
status: todo
depends_on: [T0-DOD-CMD-CHAINS]
parallelizable_with: []
allow_paths:
  - specs/tasks/T0-DECOMPOSE-NULL-GUARDS.md
  - specs/tasks/T0-LIVE-WORK-GIT-FILTERS.md
  - specs/tasks/T0-MAIN-CHECKOUT-READONLY.md
  - specs/tasks/T0-PREREVIEW-FACTPACK-SLICES.md
  - specs/tasks/T0-PREREVIEW-FACTPACK.md
  - specs/tasks/T0-PREREVIEW-FACTS-EXTRACT.md
  - specs/tasks/T0-PREREVIEW-FACTS.md
  - specs/tasks/T0-PREREVIEW-LINK-RECALL.md
  - specs/tasks/T0-PREREVIEW-PROMPT.md
  - specs/tasks/T0-PREREVIEW-RUN.md
  - specs/tasks/T0-PREREVIEW-RUNNER.md
  - specs/tasks/T0-PREREVIEW-WORKERS-CLAUDE.md
  - specs/tasks/T0-PREREVIEW-WORKERS-DEEPSEEK.md
  - specs/tasks/T0-PREREVIEW-WORKERS.md
  - specs/tasks/T0-RECEIPT-LOSS-FAIL-CLOSED.md
  - specs/tasks/T0-RECEIPT-LOSS-FOUNDATION.md
  - specs/tasks/T0-RECEIPT-LOSS-SOURCE-CONTRACT.md
  - specs/tasks/T3-FIELD-UX-ACCEPTANCE.md
  - specs/tasks/T3-PDF-ANDROID-TEXT-MEASURER.md
  - specs/tasks/T4-SCHEDULE-UI-SYMBOL-CHROME.md
  - specs/tasks/T7-SMOKE-POLISH.md
  - scripts/dod/T0-DECOMPOSE-NULL-GUARDS.ps1
  - scripts/dod/T0-LIVE-WORK-GIT-FILTERS.ps1
  - scripts/dod/T0-MAIN-CHECKOUT-READONLY.ps1
  - scripts/dod/T0-PREREVIEW-FACTPACK-SLICES.ps1
  - scripts/dod/T0-PREREVIEW-FACTPACK.ps1
  - scripts/dod/T0-PREREVIEW-FACTS-EXTRACT.ps1
  - scripts/dod/T0-PREREVIEW-FACTS.ps1
  - scripts/dod/T0-PREREVIEW-LINK-RECALL.ps1
  - scripts/dod/T0-PREREVIEW-PROMPT.ps1
  - scripts/dod/T0-PREREVIEW-RUN.ps1
  - scripts/dod/T0-PREREVIEW-RUNNER.ps1
  - scripts/dod/T0-PREREVIEW-WORKERS-CLAUDE.ps1
  - scripts/dod/T0-PREREVIEW-WORKERS-DEEPSEEK.ps1
  - scripts/dod/T0-PREREVIEW-WORKERS.ps1
  - scripts/dod/T0-RECEIPT-LOSS-FAIL-CLOSED.ps1
  - scripts/dod/T0-RECEIPT-LOSS-FOUNDATION.ps1
  - scripts/dod/T0-RECEIPT-LOSS-SOURCE-CONTRACT.ps1
  - scripts/dod/T3-FIELD-UX-ACCEPTANCE.ps1
  - scripts/dod/T3-PDF-ANDROID-TEXT-MEASURER.ps1
  - scripts/dod/T4-SCHEDULE-UI-SYMBOL-CHROME.ps1
  - scripts/dod/T7-SMOKE-POLISH.ps1
  - CLAUDE.md
  - specs/tasks/T0-DOD-CMD-PAYLOADS.md
requirements:
  - R1. The dod_command of each of the 21 cards shall be "pwsh -NoProfile -File scripts/dod/<ID>.ps1", where <ID> is the card id.
  - R2. Each scripts/dod/<ID>.ps1 shall be UTF-8 with a BOM and LF line ends, and shall hold one comment line and one payload line.
  - R3. The payload line shall be the scaffold DoD prefix of scripts/_cards.ps1:1003-1004, followed by the card's dod_command at commit ad2ad82f, byte for byte.
  - R4. WHERE that dod_command contains "cmd /c ", the payload line shall hold it inside "if ($IsWindows) { ... } else { throw 'This DoD runs cmd, so it needs Windows.' }", after the prefix.
  - R5. WHEN cmd.exe runs a new dod_command, the script shall give the same pass or fail, child argv lists and stdout as the base dod_command on the scaffold path.
  - R6. IF the last native command of a payload exits non-zero, THEN the new dod_command shall exit non-zero.
  - R7. The card edit shall change only the dod_command line of each of the 21 cards.
  - R8. The naming table of CLAUDE.md shall state (a) the form scripts/dod/<card id>.ps1, one per card, (b) that the card's dod_command runs it with pwsh -NoProfile -File, and (c) its checks.
forbid:
  - A change to a payload's text, such as a string, a regex, a count check, a hash, a cleanup step or an exit
  - A change to another card, to scripts/check-cards.ps1, to scripts/_cards.ps1, to scripts/selftest.ps1 or to aidlc
  - A change to a field of the 21 cards other than dod_command
  - A committed conversion or dry-run tool, or a step that evaluates registry text at run time
  - A Gradle build or a child self-check run as proof of equivalence
non_goals:
  - "The 24 simple chains (T0-DOD-CMD-CHAINS)."
  - "A readable multi-line layout of each payload. The payload stays on one line, so the byte comparison stays exact. A later card may reformat it with its own proof."
  - "Whether each payload still proves its card's acceptance. Each card's own run decides that."
  - "A check-cards or aidlc rule for scripts/dod/. A separate card may add one."
  - "The console code page. Three receipt-loss payloads match Chinese text in child output, decoded under the host code page, as on base."
acceptance:
  - "A1 [R1] [R2] [R3] [R4] The DoD reads the 21 ids from this card's allow_paths. Each dod_command, script path and script text matches R1 to R4 against ad2ad82f (dod)."
  - "A2 [R7] Each of the 21 card files equals its ad2ad82f text apart from the dod_command line. The DoD also runs git diff --check against ad2ad82f over every allow_paths entry (dod)."
  - "A3 [R5] [R6] The dry run of section Equivalence proof passes for the 21 cards in every scenario. Both forms give the same pass or fail, argv lists, stdout and diagnostics."
  - "A4 [R5] Each payload passes in its ok fixture, and fail-k covers every call of that passing run. Each negative fixture fails in both forms with the same diagnostics."
  - "A5 The dry run also runs each base dod_command through cmd.exe. The defect shows: cmd.exe cannot start the first statement, or the first command receives PowerShell words."
  - "A6 The compatibility check flags 21 todo cards on this card's base and none on the candidate."
  - "A7 [R2] [R4] Gates 1 and 7 of scripts/selftest.ps1 pass. Gate 7 prints no PSScriptAnalyzer or 7p [XPLAT-SHELL] line for a file under scripts/dod/ (dod)."
  - "A8 [R7] check-cards passes (dod). On the card base and the candidate, check-cards and aidlc cards validate --worktree run over the whole registry."
  - "A9 Every card on both sides keeps the same findings and blocking strings. The exceptions are the [CARD-ID-REUSE] list this new T0 card joins and the six [CARD-DOD-SUITE] advisories."
  - "A10 Before the edit, no goal of aidlc goal list holds one of the 21 cards, and each card's status is todo."
  - "A11 Before the edit, each of the 21 card files at the card base equals its ad2ad82f text byte for byte. On any difference the run stops for the owner to re-pin."
  - "A12 [R8] The DoD finds one CLAUDE.md naming-table row for scripts/dod/ that names pwsh -NoProfile -File (dod). The row makes the three statements of R8 (reviewer-verified)."
  - "A13 git diff --check from the card base commit to the candidate commit exits 0."
  - "A14 RED first: on the card's base the DoD exits 1 and prints [DOD-FAIL] T0-DECOMPOSE-NULL-GUARDS dod_command does not run scripts/dod/T0-DECOMPOSE-NULL-GUARDS.ps1."
  - "A15 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions of section Selftest before merge."
  - "A16 Attempt evidence for A3 to A15 holds commands, per-card or aggregate counts and result lines. Each complete output stays outside the tree, named with its SHA-256."
dod_command: node -e "const fs=require('fs'),cp=require('child_process');const C=String.fromCharCode,D=C(36),A=C(39),N=C(10),K='dod_command: ';const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const B='ad2ad82f946e875ca1832f750474006e0e14ee5f',own='specs/tasks/T0-DOD-CMD-PAYLOADS.md';const P=D+'ErrorActionPreference='+A+'Stop'+A+'; '+D+'PSNativeCommandUseErrorActionPreference='+D+'true; ',W='if ('+D+'IsWindows) { ',E=' } else { throw '+A+'This DoD runs cmd, so it needs Windows.'+A+' }';const dod=t=>{const l=t.split(N).filter(x=>x.startsWith(K));if(l.length!==1)f('not one dod_command line');return l[0].slice(13)};const fm=fs.readFileSync(own,'utf8').split(N);let i=fm.indexOf('allow_paths:');const ap=[];while(fm[++i]&&fm[i].startsWith('  - '))ap.push(fm[i].slice(4));const ids=ap.filter(p=>p.startsWith('specs/tasks/')&&p!==own).map(p=>p.slice(12,-3));if(ids.length!==21)f('allow_paths names '+ids.length+' cards, not 21');for(const id of ids){const s='scripts/dod/'+id+'.ps1';if(!ap.includes(s))f(id+' has no allow_paths entry '+s);const bt=cp.execFileSync('git',['show',B+':specs/tasks/'+id+'.md'],{encoding:'utf8'}),wt=fs.readFileSync('specs/tasks/'+id+'.md','utf8');if(dod(wt)!=='pwsh -NoProfile -File '+s)f(id+' dod_command does not run '+s);const bl=bt.split(N),wl=wt.split(N);if(bl.length!==wl.length||bl.some((l,j)=>l!==wl[j]&&!l.startsWith(K)))f(id+' changes a line other than dod_command');if(!fs.existsSync(s))f(s+' is missing');const o=dod(bt),g=o.includes('cmd /c ');const t=fs.readFileSync(s,'utf8').split(N);const c=C(65279)+'# DoD of specs/tasks/'+id+'.md (issue 679). Line 2 is the scaffold DoD prefix, then the card'+A+'s former dod_command, unchanged'+(g?', inside the Windows guard of selftest gate 7p.':'.');if(t.length!==3||t[2]!==''||t[0]!==c)f(s+' is not a BOM comment line and one payload line');if(t[1]!==(g?P+W+o+E:P+o))f(s+' line 2 is not the scaffold prefix and the base dod_command of R3 and R4')}const cl=fs.readFileSync('CLAUDE.md','utf8').split(N).filter(l=>l.includes('scripts/dod/<'));if(cl.length!==1||!cl[0].startsWith('| ')||!cl[0].includes('pwsh -NoProfile -File'))f('CLAUDE.md has no single naming-table row for scripts/dod/');const r=cp.spawnSync('git',['diff','--check',B,'--',...ap],{encoding:'utf8'});if(r.status!==0)f('git diff --check: '+(r.stdout+r.stderr).trim().split(N)[0]);console.log('[DOD-PAYLOADS-OK] '+ids.length)" && pwsh -NoProfile -File scripts/check-cards.ps1 && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The node check prints [DOD-PAYLOADS-OK] 21, check-cards exits 0, gates 1 and 7 pass, and the command prints [DOD-PASS]. On base the node check prints [DOD-FAIL] T0-DECOMPOSE-NULL-GUARDS dod_command does not run scripts/dod/T0-DECOMPOSE-NULL-GUARDS.ps1 and exits 1.
review_gate: codex {verdict:pass}
budget: 110
tdd: true
sweep: "node compat.mjs over specs/tasks: after T0-DOD-CMD-CHAINS, 21 todo cards hold ';', '$', '{', '}' or a single quote outside double quotes. The parser classifies all 21 as payloads. CLAUDE.md:44 asks for a naming-table row for a new artifact form. Selftest gates 1 and 7 read scripts/**/*.ps1, so they cover scripts/dod/. Gate 7p flags 4 of the 21 payloads, those that run cmd /c."
hygiene: R4 mutants M1 to M12 of section Mutants, one at a time in the card worktree. Each must make the DoD print its named [DOD-FAIL] line and exit 1. The unchanged tree must pass, and each mutated file is restored by bytes.
doc_sync: None after merge.
---

# T0-DOD-CMD-PAYLOADS

## Deliverable
21 todo cards get a dod_command that cmd.exe can run (issue #679, card 2 of 2).
Each card's PowerShell program moves, unchanged, into `scripts/dod/<ID>.ps1`. The new dod_command runs that file with `pwsh -NoProfile -File`.
CLAUDE.md gets one naming-table row for the new file form. No other line of the 21 cards changes.

## Why
- aidlc runs a dod_command on the github ship path through cmd.exe (`CLAUDE.md:112`, AIDLC `src/review/mutants.ts:182`).
- These 21 dod_commands are PowerShell programs: variables, `if`, `foreach`, `try`/`finally`, functions and cmdlets.
- cmd.exe cannot start them. For example, it reports that `'$o' is not recognized` and exits non-zero, 255 in the dry run.
- `&&` cannot express them. Each needs PowerShell, as the scaffold ship path ran it.

## Decision
Codex's solution for #679 decides, under the owner's standing delegation (answer-W3, section #679).
- Each payload goes into an explicit PowerShell entry point, run with `pwsh -NoProfile -File`.
- Strings, regexes, count checks, hashes, cleanup and failure handling stay as they are.
- A final native command's failure must not be lost by the file form.
- The AIDLC shell and the card checkers stay unchanged. The tools stay outside the tracked tree.

## Script form
Each `scripts/dod/<ID>.ps1` is UTF-8 with a BOM and LF line ends. It has two lines:
1. `# DoD of specs/tasks/<ID>.md (issue 679). Line 2 is the scaffold DoD prefix, then the card's former dod_command, unchanged.`
2. `$ErrorActionPreference='Stop'; $PSNativeCommandUseErrorActionPreference=$true; ` followed by the base dod_command.

In 17 scripts, line 2 is the exact text the scaffold ship path ran with `pwsh -NoProfile -Command`.
That prefix is `Get-ScaffoldDodPayload` of `scripts/_cards.ps1:995` and `SCAFFOLD_DOD_PREFIX` of AIDLC `src/review/mutants.ts:169`.

Why the prefix stays:
- The payloads were written and checked for that regime (T270, `scripts/_cards.ps1:965-994`).
- Without `Stop`, a missing file can give a vacuous pass. T0-DECOMPOSE-NULL-GUARDS calls `.Contains` on the result of `Get-Content`.
- `pwsh -File` drops the exit code of a script's last native command. Measured on pwsh 7.6: a script ending in `cmd /c exit 5` exits 0.
- With the prefix the same script exits 1, as `pwsh -Command` does. So the prefix also meets the rule about a final native command.
- The BOM keeps PSScriptAnalyzer rule PSUseBOMForUnicodeEncodedFile quiet. Four payloads hold non-ASCII text.

Four base dod_commands run `cmd /c android\gradlew.bat`: T3-FIELD-UX-ACCEPTANCE, T3-PDF-ANDROID-TEXT-MEASURER, T4-SCHEDULE-UI-SYMBOL-CHROME and T7-SMOKE-POLISH.
In those four scripts, line 2 is the prefix, then `if ($IsWindows) { <base dod_command> } else { throw 'This DoD runs cmd, so it needs Windows.' }`.
Their comment line ends with `unchanged, inside the Windows guard of selftest gate 7p.`

Why the guard:
- Gate 7p (`scripts/selftest.ps1:2276-2335`) fails on a `cmd` command in `scripts/**/*.ps1` outside a direct `if ($IsWindows)` branch.
- Card text was never in that scan. The prototype without the guard failed gate 7 with six 7p hits in these four files.
- An `if` block opens no new scope, so the prefix, the variables and each `exit` act as before.
- Without the `else` branch, a run off Windows would pass without running anything. The `throw` makes it exit 1, as a missing `cmd` did on base.
- Measured on pwsh 7.6 (`probe-exit.txt`): the guarded form exits 1 for `cmd /c exit 5`, 0 for `cmd /c exit 0`, and 1 in the `else` branch.

## Equivalence proof
No Gradle build and no child self-check runs. The drafter's tools are in the main checkout at `_local/orch-2026-12-19/issue-679/`.
1. Capture: the run reads the 21 base lines at ad2ad82f and asserts the ids, status todo, A10 and A11.
2. Compatibility check (as in T0-DOD-CMD-CHAINS): this card's base flags 21 todo cards, the candidate none.
3. Text: line 2 of each script equals the prefix plus the base line, byte for byte. The guard wraps a base line that runs `cmd /c`. The DoD checks both, and both forms parse.
4. Dry run: `dodCall` of AIDLC runs the base line on the scaffold path and the new line on the github path, from one fixture.
   - Recording substitutes stand for git, Gradle (`android\gradlew.bat`) and each child script that a payload runs with `pwsh -File`.
   - A child pwsh resolves to `$PSHOME`, so the child scripts are substituted by path in the fixture.
   - Scenarios: ok (each substitute prints the payload's quoted strings and exits 0), dup (prints them twice), none (prints nothing).
   - Further scenarios: empty (a fixture without the repository files) and fail-k, where call k exits 7, for each call k of ok.
   - Four payloads need files that a card run creates. Their ok fixture adds them:
     - T0-MAIN-CHECKOUT-READONLY: the two hook registrations in `.claude/settings.json` and the `.gitignore` entry.
     - T3-FIELD-UX-ACCEPTANCE: `docs/ux/FIELD-UX-ACCEPTANCE.md` without a pending marker.
     - T3-PDF-ANDROID-TEXT-MEASURER: debug and release `output-metadata.json`, and APK ZIPs built from the repository's font and NOTICE files.
     - T7-SMOKE-POLISH: `docs/SMOKE-CHECKLIST.md`. Its fail-2 makes the final `verify.ps1` call fail.
   - Negative fixtures: a wrong hook matcher, a missing `.gitignore` entry, a pending marker, a missing document and a missing checklist.
   - APK negative fixtures: a NOTICE entry with a wrong SHA-256, a missing NOTICE entry and a missing APK file. No Gradle build runs.
   - Both forms must agree on pass or fail, the argv list of each call in order, stdout and stderr. Any difference fails.
   - Stderr is compared with each PowerShell error record reduced to its type and message. The file form adds a script path, line and excerpt.
   - The receipt-budget ref name of T0-RECEIPT-LOSS-SOURCE-CONTRACT holds a new GUID per run. It is the only normalised value.
   - Its fail-14 makes the final cleanup call fail.
5. Text and registry: the DoD compares each card file with its ad2ad82f text and runs `git diff --check` against ad2ad82f.
   check-cards and aidlc cards validate run over the whole registry on the card base and the candidate. Their findings must match per A9. `git diff --check <card base> <candidate>` must exit 0 (A13).

ad2ad82f is pinned because the 21 base lines come from it. A11 stops the run before the edit if the card base holds other text for one of the 21 files.
The owner then re-pins the commit. On 2026-12-22 all 45 issue card files at origin/master 74b34581 equalled ad2ad82f.

Known differences, each by design:
- An error record of the file form names the script path and line 2. The base form named no file. The message line is the same.
- Off Windows, the four guarded scripts throw their own message. The base form failed at `cmd` with a CommandNotFound error. Both exit 1.
- check-cards no longer sees the `scripts/selftest.ps1 -Shard` runs of six dod_commands. Its advisory `[CARD-DOD-SUITE]` warning for them goes. A9 records it.
  The six: T0-PREREVIEW-FACTS, T0-PREREVIEW-FACTS-EXTRACT, T0-PREREVIEW-RUNNER and the three T0-RECEIPT-LOSS cards.

The drafter's prototype ran steps 1 to 5 on ad2ad82f. It wrote 21 scripts, and the compatibility count went from 21 to 0.
No scenario differed in pass or fail, argv, stdout or diagnostics. No registry finding changed beyond A9's exceptions.

## Mutants
- M1: delete the prefix from `scripts/dod/T0-PREREVIEW-RUN.ps1`. Expected: `[DOD-FAIL] scripts/dod/T0-PREREVIEW-RUN.ps1 line 2 is not the scaffold prefix and the base dod_command of R3 and R4`.
- M2: change `OK（` to `Ok（` in `scripts/dod/T0-RECEIPT-LOSS-FOUNDATION.ps1`. Expected: the same line for that script.
- M3: drop the BOM of `scripts/dod/T3-FIELD-UX-ACCEPTANCE.ps1`. Expected: `[DOD-FAIL] scripts/dod/T3-FIELD-UX-ACCEPTANCE.ps1 is not a BOM comment line and one payload line`.
- M4: add the line `exit 0` to `scripts/dod/T7-SMOKE-POLISH.ps1`. Expected: the same line for that script.
- M5: point the dod_command of T4-SCHEDULE-UI-SYMBOL-CHROME at `scripts/dod/T4-SCHEDULE-UI.ps1`. Expected: `[DOD-FAIL] T4-SCHEDULE-UI-SYMBOL-CHROME dod_command does not run scripts/dod/T4-SCHEDULE-UI-SYMBOL-CHROME.ps1`.
- M6: delete `scripts/dod/T0-PREREVIEW-FACTS.ps1`. Expected: `[DOD-FAIL] scripts/dod/T0-PREREVIEW-FACTS.ps1 is missing`.
- M7: delete the allow_paths entry `scripts/dod/T0-MAIN-CHECKOUT-READONLY.ps1`. Expected: `[DOD-FAIL] T0-MAIN-CHECKOUT-READONLY has no allow_paths entry scripts/dod/T0-MAIN-CHECKOUT-READONLY.ps1`.
- M8: remove the guard from `scripts/dod/T7-SMOKE-POLISH.ps1` (keep the prefix and the payload). Expected: the line-2 `[DOD-FAIL]` line for that script. Gate 7p would also fail.
- M9: add the guard to `scripts/dod/T0-PREREVIEW-PROMPT.ps1`, which runs no `cmd`. Expected: the line-2 `[DOD-FAIL]` line for that script.
- M10: append ` x` to the title line of T7-SMOKE-POLISH. Expected: `[DOD-FAIL] T7-SMOKE-POLISH changes a line other than dod_command`.
- M11: append a space to the last line of this card. Expected: a line starting `[DOD-FAIL] git diff --check: specs/tasks/T0-DOD-CMD-PAYLOADS.md:`.
- M12: delete the `scripts/dod/` row of CLAUDE.md. Expected: `[DOD-FAIL] CLAUDE.md has no single naming-table row for scripts/dod/`.

## Overlap
- No running lane holds one of these paths. T0-SELFTEST-API-DEADLINE changes `scripts/selftest.ps1`, which this DoD only runs.
- CLAUDE.md is in the allow_paths of four todo cards: T0-MAIN-CHECKOUT-READONLY, T0-RECEIPT-LOSS-FOUNDATION, T1-CARD-VALIDATION-CI and T1-CONTEXT-PRUNE. None may run beside this card.
- A branch `T0-RECEIPT-LOSS-FAIL-CLOSED` of 2026-09 exists, 0 commits ahead of master.
- An orch hold on one of the 21 cards stays. This card changes no hold, status or dependency.

## Size estimate
The prototype changes 85 lines: 42 in the 21 card files, 42 in the 21 new scripts and 1 in CLAUDE.md.
The budget is 110. With the run records of this card file, the whole PR is about 125 to 145 changed lines.

## Selftest before merge
`CLAUDE.md:117` asks for a full local selftest before merge of a meta-layer change. This card adds files under `scripts/` and changes CLAUDE.md.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit. It is not part of `dod_command`, because it takes 20 to 30 minutes.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. Any other failure stops the card for an owner ruling.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the node check prints `[DOD-PAYLOADS-OK] 21`, check-cards exits 0, gates 1 and 7 pass, and the command prints `[DOD-PASS]`.

## PR summary
### What
21 todo cards get a dod_command that cmd.exe can start: `pwsh -NoProfile -File scripts/dod/<ID>.ps1`.
Each new script holds a comment line and the card's former dod_command after the scaffold DoD prefix.
CLAUDE.md gets one naming-table row for `scripts/dod/<card id>.ps1`.

### Why / Intent
GitHub issue 679, card 2 of 2. aidlc runs a dod_command through cmd.exe, and cmd.exe cannot start these PowerShell programs.

### How / Behaviour
Each payload moves byte for byte from the card at ad2ad82f into line 2 of its script.
Line 2 starts with the prefix that the scaffold ship path ran, so `Stop` and the native exit check act as before.
The four payloads that run `cmd /c` sit inside `if ($IsWindows) { ... } else { throw ... }`, as selftest gate 7p asks.
Only the dod_command line of each card changes.

### System impact
21 card files, 21 new scripts under `scripts/dod/`, one CLAUDE.md row and this card file change. No checker, workflow or app code changes.
check-cards no longer sees the `selftest.ps1 -Shard` runs of six dod_commands, so their advisory `[CARD-DOD-SUITE]` warnings go.

### Security
No secrets, endpoints or data. The scripts run the same commands as the former dod_commands.

### Tests and review
The DoD compares each card and script with its ad2ad82f text, runs check-cards and selftest gates 1 and 7.
A dry run with recording substitutes compares the base and new forms. R3 reviews the candidate.

### Risk
Low. A wrong move shows when a card's own run starts its DoD.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 679.

### Docs
CLAUDE.md naming table. This card closes issue 679.

## Attempt evidence
Tools and full outputs are in the main checkout under `_local/lanes/T0-DOD-CMD-PAYLOADS/`, outside the tracked tree. Hashes are SHA-256.
Card base: 90e6e7f5. Implementation commit: 7118fe2d.

| Item | Proof | Result |
|---|---|---|
| A1, A2, A12 | DoD node check | `[DOD-PAYLOADS-OK] 21`; diff check against ad2ad82f exit 0 |
| A3 | `node harness/equiv.mjs` through aidlc `dodCall`, 21 cards | `[EQUIV] cards=21 scenarios=135 differing=0` |
| A4 | same run, `summarize.mjs` | ok passes in both forms for 21 of 21; 43 fail-k scenarios cover the 43 calls of the ok runs; 8 of 8 negative fixtures fail in both forms with the same diagnostics |
| A5 | same run, base form through cmd.exe | 16 cards: cmd.exe could not start the first statement (exit 255); 5 cards: the first command got PowerShell words |
| A6 | `node compat.mjs` on base and candidate dods | base flags 21 todo cards (the 21 ids of allow_paths); candidate 0 |
| A7 | DoD, `selftest.ps1 -Only 1,7` | gates 1 and 7 PASS; `7p [XPLAT-SHELL] OK`; no gate line names a file under `scripts/dod/` |
| A8, A9 | check-cards and `aidlc cards validate --worktree`, base and candidate; `compare-checkcards.mjs`, `compare-validate.mjs` | check-cards PASS 303 cards on both; validate 530 cards, 165 blocking strings on both; 0 cards with changed findings; check-cards loses only the six `[CARD-DOD-SUITE]` advisories; `[CARD-ID-REUSE]` lines 303 on both |
| A10, A11 | `prep.mjs` before the edit, `aidlc goal list` | 21 of 21 byte equal to ad2ad82f at 90e6e7f5; 21 of 21 status todo; 0 of 142 goals hold one |
| A13 | `git diff --check 90e6e7f5 7118fe2d` | exit 0 |
| A14 | DoD node check on 90e6e7f5 through `dodCall` | exit 1, `[DOD-FAIL] T0-DECOMPOSE-NULL-GUARDS dod_command does not run scripts/dod/T0-DECOMPOSE-NULL-GUARDS.ps1`. Behaviour: the base dod_command of T0-DECOMPOSE-NULL-GUARDS through cmd.exe exits 255, `'$o' is not recognized` |
| A15 | `selftest.ps1 -Parallel` on the candidate | On d543bdfa: exit 0, `[SELFTEST-PARALLEL] 5 分片退出码全 0`, `selftest: PASS`, failed=none in every shard, wall 1547.5 s; no base comparison needed |

Mutants M1 to M12, one at a time with byte restore: 12 of 12 killed with the named `[DOD-FAIL]` line and exit 1. The unmutated tree prints `[DOD-PAYLOADS-OK] 21`.
Dry-run note: the drafter's marker files are used. A copy with Chinese markers saved under code page 850 made the three receipt-loss ok runs fail in both forms.

Evidence files:
- `red-full.txt` 0f1ca4c6608148baaffa2421d6ba69372ec286aafb46c90f75ee7ee79c22d314
- `red-behaviour-full.txt` a063fac8601d526d6cc8a29de6343e8f62e08ad8a431ea26f529074570dbbf59
- `prep.txt` efed542adf1d09489429e2afed01c65cdba027e906880ad175983063e972f93d
- `goal-list.json` c5ea3346c445bac739121618cae99ad1e2da06d506690ae7d5ab5e1aaf4c21df
- `compat-base.txt` e653c1f00b46fcfd17331a198d765addc82380e7344c4524ee513e1f70e1996a
- `compat-cand.txt` 7bfc6da99dd335da08254ce85b590957c08b5c852a34f307e9718f9a6094989f
- `equiv-run3.log` cb1954179ee1f0e49de1c61e1a6ae1047aeed65ab990328d407815d342551b44
- `equiv-out3/summary.txt` 53ac12d22efd62b8dea16e4d2e1fae8018bc33322bc663c388e385328e640f34
- `equiv-out3/results.jsonl` 664cb2e93c3e85f9ec22294a9f3c5b05d7eaf58009bf68a022ee3e1579d17086
- `equiv-summary.txt` 23fb6249b26bc988dc3cbd5b1d4e27d66609f11f9c7d533485c05bf6ffa877ad
- `check-cards-base.txt` c838889cfda16392191868e67708cae399069fc88f5c5b4f59f40a83a9a716e5
- `check-cards-cand.txt` b11c041d2bf266cdd0988676b2fe01daf5677a90d72a544698be1ca11789a138
- `validate-base.json` e545bd97cc8e5c0445045eae6e797863f883acdb19b2b9ccf7e67a1703fbad9e
- `validate-cand.json` b6fba62db34fbfbfa4db4e986097cf52eaac48a2c7f6f85331cbe6a56f60e0ce
- `compare-checkcards.txt` 3fdc4caf4f36c2a7bf10af46d2ede409750f576782957f0eb2fbdd10cfacce2b
- `compare-validate.txt` 62dbdb660f09f08a27164bc9f91bab2f41be0cf1c9fa752eeb6a70ab0b0dc86e
- `mutants.txt` 733db6f5fe66a11381c11f83ef7105a42e978643030f45957200c47982f1fc3a
- `dod-full-pre.txt` 452bbcdb6ddc5ef822e875878cb0f84e24e2108a8987e3fc800ad66a0e6146b0
- `selftest-full.txt` d67b509830b7c6630fb940210665b4b1660427c9a41066fdc84960cbe200f617
