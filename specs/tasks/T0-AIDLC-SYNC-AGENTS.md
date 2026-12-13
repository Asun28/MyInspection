---
id: T0-AIDLC-SYNC-AGENTS
title: The five aidlc agent files equal the aidlc templates at 72c0efd5, and the implementer keeps model sonnet
status: merged
depends_on: [T0-AIDLC-SYNC-SKILLS]
parallelizable_with: [T0-AIDLC-SYNC-LOOP-SKILL, T0-AIDLC-SYNC-UI-VERIFY, T0-AIDLC-SYNC-REVIEW-POLICY]
allow_paths:
  - .claude/agents/planner.md
  - .claude/agents/implementer.md
  - .claude/agents/investigator.md
  - .claude/agents/reviewer.md
  - .claude/agents/verifier.md
  - specs/tasks/T0-AIDLC-SYNC-AGENTS.md
plan_ref: plans/aidlc-install-refresh.md
requirements:
  - R1. The files planner.md, investigator.md, reviewer.md and verifier.md under .claude/agents shall each equal, byte for byte, the template that section 6 of plans/aidlc-install-refresh.md names for it.
  - R2. The file .claude/agents/implementer.md shall equal its template at 72c0efd5 byte for byte, except that its model line names sonnet where the template names opus.
forbid:
  - Changes to scripts/, .claude/hooks/, android/, .claude/settings.json or the AIDLC repository
non_goals:
  - "A change to the template text; a point against it is a follow-up issue for the AIDLC repository"
  - "A change of the implementer's model; T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG set it to sonnet (R5), and the owner changes it with a later card"
  - "The file release-specialist.md, which equals its template already"
  - "The skills web-guidance and web-devtools, which the implementer and the verifier name for browser-facing code (item D3 of the plan)"
acceptance:
  - "A1 [R1] The DoD finds that each of the four files has the SHA-256 of its template at 72c0efd5 (dod)."
  - "A2 [R2] The DoD finds the line model: sonnet once in implementer.md and, with that line as model: opus, the SHA-256 of the template at 72c0efd5 (dod)."
  - "A3 [R1][R2] The planner asks for about 150 added plus deleted lines for each card, and the implementer stops at about 150 lines that the card does not mandate (reviewer-verified against the diff)."
  - "A4 [R1][R2] RED first - on base the DoD exits 1 with one [DOD-FAIL] line for each of the five files; the exit code and the lines are in Attempt evidence."
  - "A5 [R1][R2] The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: node -e "const fs=require('fs'),c=require('crypto');const h=s=>c.createHash('sha256').update(s,'latin1').digest('hex');const r=p=>{try{return fs.readFileSync(p,'latin1')}catch(e){return null}};let bad=0;const f=m=>{console.log('[DOD-FAIL] '+m);bad++};const W={'.claude/agents/planner.md':'e79b1d49fc349d8d07d28aaac8e0ad6bab72639e865e7ff30fdfc5fdef8cb3d9','.claude/agents/investigator.md':'7f78627e2281199c460d45cc9c6e7f974c262bb1be189ed34c017a51e4611551','.claude/agents/reviewer.md':'b042f8cbfb7911f9a020d41b85239a5415ee76181d988dd9ee862ba2d8b5f3dc','.claude/agents/verifier.md':'aa29c84d36c0f065e9ba5f29af0d5970b3d25b76c4f5dd44c3f7da5398a60b0a'};for(const p in W){const t=r(p);if(t===null)f(p+' is missing');else if(h(t)!==W[p])f(p+' differs from its aidlc template at 72c0efd5')}const P='.claude/agents/implementer.md',N=String.fromCharCode(10),K='model'+String.fromCharCode(58,32),t=r(P);if(t===null)f(P+' is missing');else{const L=t.split(N);if(L.filter(l=>l===K+'sonnet').length!==1)f(P+' does not hold the line model sonnet once');else{L[L.indexOf(K+'sonnet')]=K+'opus';if(h(L.join(N))!=='e94873c5d2836813b813f2cad9b80886af37875a2ff3789d20f09d666a187bae')f(P+' differs from its aidlc template at 72c0efd5 outside the model line')}}if(bad)process.exit(1);console.log('[DOD-PASS] five agent files equal the aidlc templates at 72c0efd5; implementer keeps model sonnet')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds the SHA-256 of each of the four files equal to that of its template at 72c0efd5, and the same for implementer.md once it reads the sonnet line as the opus line of the template. On base it exits 1 with five [DOD-FAIL] lines, one for each file.
review_gate: codex {verdict:pass}
budget: 105
sweep: "git ls-files .claude/agents lists six files. Five differ from the template at 72c0efd5 and are in allow_paths. release-specialist.md equals its template."
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the DoD exit 1 with its line, and an unchanged copy must exit 0.
doc_sync: None after merge.
---

# T0-AIDLC-SYNC-AGENTS

## Deliverable
The agent files `planner.md`, `implementer.md`, `investigator.md`, `reviewer.md` and `verifier.md` equal the aidlc templates at commit 72c0efd5.
The implementer keeps its line `model: sonnet`. The card copies five files and writes no text of its own.

## Why
`aidlc init` installed the five files on 2026-11-06, and a later run overwrites no file that exists.
The installed planner asks for "budgets about <= 400 net lines per card". The installed implementer stops at "about 200 lines".
At the pin the planner asks for about 150 added plus deleted lines, and the implementer stops at about 150.
The installed implementer does not say how to run `aidlc card attempt` within its time bound, and it has no rule against a process left running.
`plans/aidlc-install-refresh.md` section 1 holds the owner's words and the measured facts.

## Facts read on 5c2d44c7 (2026-12-12)
- `planner.md`, `investigator.md` and `verifier.md` equal the templates at AIDLC 3b2e57f8 (2026-10-23). The templates changed nine times, once and twice after that commit.
- `reviewer.md` equals the template at AIDLC 594e70ca (2026-10-24). The template changed twice after that commit.
- `implementer.md` equals the template at AIDLC 3b2e57f8 with `model: sonnet` in place of `model: inherit`. The template changed ten times after that commit, and it holds `model: opus` at the pin.
- One commit of this repository changed one of the five files after the install commit 518a806c: 9241f258 set `model: sonnet` (T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG, R5).
- `arc.md` at the pin says that the agent file of an implementer names its model.
- Claude Code loads the agent files of the checkout that a session starts in. A session that starts in the AIDLC checkout uses the agent files of that checkout.
- No card with status `todo` lists one of the five files in `allow_paths`.
- No file under `scripts/`, `.github/` or `.claude/hooks/` names `.claude/agents`. The GATE-MAP of `scripts/selftest.ps1` has no row for these files.
- `.gitattributes` gives the five files `eol=lf`.

## What changes

| File | Lines (added, deleted) | What the template at the pin changes |
|---|---|---|
| `.claude/agents/planner.md` | 36 (34, 2) | A card budget is about 150 added plus deleted lines outside the card file, and was about 400 net lines. The planner checks each card against the lessons that the directive carries, and reads `aidlc cards impact` for each card. It gains rules for `forbid`, for requirements of at most 40 words, for documentation requirements and for acceptance items. |
| `.claude/agents/implementer.md` | 31 (29, 2) | The implementer starts fresh on one card. GREEN means the general behaviour of each acceptance item. It stops at about 150 lines that the card does not mandate, and stopped at about 200. It sweeps each guard that the change adds. It runs `aidlc card attempt` within the time bound of the loop DoD, feeds no script to an interpreter on standard input and leaves no process running. Its report names each check that it did not run. |
| `.claude/agents/investigator.md` | 4 (4, 0) | The report names each assumption and is written for a reader who saw none of the work. |
| `.claude/agents/reviewer.md` | 4 (2, 2) | The agent reviews only where `formalReview.command` is empty. Its standards pass covers every dimension of `REVIEW.md` other than 1, 6 and 14. |
| `.claude/agents/verifier.md` | 8 (8, 0) | The verifier names the skill `web-devtools` for a web page, and it gains the report rules of the investigator. |

The planner at the pin also holds a rule for report scripts under `bench/`. This repository has no such directory, so the rule applies to nothing here.

## How to write the files
For each file, write the bytes of its template blob at the pin:
`git -C D:/Projects/AIDLC show 72c0efd5182ea0d08e7ac295c7158a5301ad8945:<template path> > <file>`, in Git Bash.
A PowerShell redirection rewrites the line endings, and the DoD then fails.
Then, in `implementer.md`, replace the line `model: opus` with `model: sonnet` and change nothing else.

| File | Template path in the AIDLC repository | SHA-256 of the template at 72c0efd5 |
|---|---|---|
| `.claude/agents/planner.md` | `templates/claude/agents/planner.md` | `e79b1d49fc349d8d07d28aaac8e0ad6bab72639e865e7ff30fdfc5fdef8cb3d9` |
| `.claude/agents/investigator.md` | `templates/claude/agents/investigator.md` | `7f78627e2281199c460d45cc9c6e7f974c262bb1be189ed34c017a51e4611551` |
| `.claude/agents/reviewer.md` | `templates/claude/agents/reviewer.md` | `b042f8cbfb7911f9a020d41b85239a5415ee76181d988dd9ee862ba2d8b5f3dc` |
| `.claude/agents/verifier.md` | `templates/claude/agents/verifier.md` | `aa29c84d36c0f065e9ba5f29af0d5970b3d25b76c4f5dd44c3f7da5398a60b0a` |
| `.claude/agents/implementer.md` | `templates/claude/agents/implementer.md` | `e94873c5d2836813b813f2cad9b80886af37875a2ff3789d20f09d666a187bae` |

## Mutants (hygiene)
Each mutant changes one file of a copy of the candidate. The DoD must exit 1 with the line shown.

| Mutant | Expected line |
|---|---|
| one character added to `.claude/agents/planner.md` | `[DOD-FAIL] .claude/agents/planner.md differs from its aidlc template at 72c0efd5` |
| `.claude/agents/verifier.md` with CRLF line endings | `[DOD-FAIL] .claude/agents/verifier.md differs from its aidlc template at 72c0efd5` |
| `implementer.md` is the template, with its line `model: opus` | `[DOD-FAIL] .claude/agents/implementer.md does not hold the line model sonnet once` |
| `implementer.md` holds the line `model: sonnet` twice | `[DOD-FAIL] .claude/agents/implementer.md does not hold the line model sonnet once` |
| one character added to another line of `implementer.md` | `[DOD-FAIL] .claude/agents/implementer.md differs from its aidlc template at 72c0efd5 outside the model line` |

All five gave these lines on a copy of this card's candidate on 5c2d44c7 (2026-12-12). The unchanged copy exited 0.
The planning sweep ran ten more mutants of this DoD: each of the five files as on base, one character added to each of the other three exact files, a missing file, and `implementer.md` with the template line kept and a sonnet line added at its end. Each made the DoD exit 1 with the line of its file.

## Selftest before merge
`CLAUDE.md` asks for a full local selftest before a meta-layer change merges, besides the DoD and R3.
Run `pwsh -NoProfile -File scripts/selftest.ps1` from the card worktree on the candidate commit, with the PowerShell tool (lesson L17).
The run is not part of `dod_command`: aidlc stops a DoD after 9 minutes, and the header of `scripts/selftest.ps1` gives 537 seconds for gate 15 alone.
Start the run in the background and wait for its end.
If a gate fails, select that gate or its documented region with `-Only`.
Run the same selection on the candidate and the card's base commit in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only failures reproduced at the same check with matching diagnostic conditions; list any ignored timing or temporary-path differences.
Do not exempt an entire gate because one check already fails on base.
Record checks skipped after a failure as unverified.
On 2026-12-12 a planning run of the full selftest covered a sketch commit with the changes of all five cards.
16 of 17 gates passed in 3 hours 24 minutes, on a machine at full load from other work.
Gate 17 failed in one check, `T37-CIGATE/DEADLINE`, with the tag `[CI-GATE-TIMEOUT]`.
The checks of gate 17 that follow it in `scripts/selftest.ps1` did not run, so they are unverified.
Both `-Only 17post` runs reported the same failing check and diagnostic conditions.
Their `allSec` values differed: 25.1 on base `5c2d44c7`, and 24.9 on sketch `82e2560f`.

## Size estimate
A copy on 5c2d44c7 changes 83 lines: 36 in the planner, 31 in the implementer, 4 in the investigator, 4 in the reviewer and 8 in the verifier.
The budget of 105 is at least 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] five agent files equal the aidlc templates at 72c0efd5; implementer keeps model sonnet`

## Attempt evidence

Base `13039c61`. Candidate agent commit `f0b25dda`, merged with origin/master `64e03260` as `359ada6f`.

| Item | Proof | Result |
|---|---|---|
| A1 | `dod_command` in the card worktree on `f0b25dda` and on `359ada6f` | exit 0, `[DOD-PASS] five agent files equal the aidlc templates at 72c0efd5; implementer keeps model sonnet` |
| A2 | The same DoD run reads `implementer.md` | line 5 is `model: sonnet`, once; with that line as `model: opus` the SHA-256 is that of the template |
| A3 | `planner.md` line 22 and `implementer.md` line 22 | the planner asks for "budgets about <= 150 added plus" deleted lines; the implementer stops at "about 150 lines not mandated by the card"; reviewer verifies against the diff |
| A4 | `dod_command` on base `13039c61`, before any change | exit 1, five lines: `[DOD-FAIL] .claude/agents/planner.md differs from its aidlc template at 72c0efd5`, the same for `investigator.md`, `reviewer.md` and `verifier.md`, and `[DOD-FAIL] .claude/agents/implementer.md differs from its aidlc template at 72c0efd5 outside the model line` |
| A5 | Full run 3 of the selftest on merge candidate `359ada6f` | all 17 gates pass: `[GATE-TIME-TOTAL] 1455.2s (parallel wall)`, `selftest: PASS`, exit 0; no failure is waived |
| Hygiene | The five mutants of section Mutants, in scratch copies outside the repository | unchanged copy exit 0; each mutant exit 1 with the line that section Mutants names |

Selftest evidence (command `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel`, from the card worktree; the parallel mode runs all 17 gates in shards):
- Acceptance run 3 on `359ada6f`, the merge of origin/master `64e03260` into the agent commit `f0b25dda`, 11:40Z to 12:04Z: every shard PASS, `T37-CIGATE/DEADLINE OK`, `T37-CIGATE/WORKFLOW-BINDING OK`, `selftest: PASS`, exit 0.
- Run 1 on `f0b25dda`, 10:03Z to 10:31Z: `selftest: FAIL`, exit 1. Only failing check: `T37-CIGATE/DEADLINE: git-fetch-hang ... (exit=1, tag=[CI-GATE-TIMEOUT], started=, completed=False, alive=False, hangSec=999, allSec=24.9, merge=False)`. The 17post checks after it did not run in that run.
- Run 2 on `f0b25dda`, 10:31Z to 11:10Z: the same check failed with the same conditions and `allSec=24.1`; all other shards PASS.
- `-Only 17post` in two detached scratch checkouts, 11:10Z to 11:39Z, run at the same time: candidate `f0b25dda` PASS 1743.4 s, exit 0, with `T37-CIGATE/DEADLINE OK`. Base `13039c61` exit 1 with `T37-CIGATE/DEADLINE OK` and a different failing check, `T37-CIGATE/WORKFLOW-BINDING: check-pending ... (exit=1, checks=5, sec=59.51)`.
- No base run reproduced the DEADLINE failure, so runs 1 and 2 are not accepted. Run 3 is the acceptance run and needs no waiver.

Guard sweep: the card adds no code guard. The DoD hash check is the only guard. The five mutants loosen each of its checks: an exact-file hash, the line-ending bytes, the sonnet line count (absent and twice), and the implementer hash outside the model line.

Diff: planner 36 lines (34, 2), implementer 31 (29, 2), investigator 4 (4, 0), reviewer 4 (2, 2), verifier 8 (8, 0). Total 83, inside the budget of 105.

## PR summary

### What
The agent files planner, implementer, investigator, reviewer and verifier now equal the aidlc templates at commit 72c0efd5. The implementer keeps `model: sonnet`.

### Why / Intent
aidlc init does not overwrite files that exist. The installed planner asked for 400 net lines per card, and the implementer stopped at 200 lines.

### How / Behaviour
Each file holds the bytes of its template blob at the pin. In the implementer, the line `model: opus` is `model: sonnet`. The card writes no text of its own.

### System impact
Only agent instruction text changes. No code, script, hook or setting changes.

### Security
No security surface changes. The implementer now leaves no process running and feeds no script to an interpreter on standard input.

### Tests and review
The DoD compares the SHA-256 of each file with its template. A full local selftest ran on the candidate. R3 reviews the diff.

### Risk
Low. A wrong line ending makes the DoD fail, and `.gitattributes` keeps LF.

### Ownership
The aidlc loop owns this card. The template text stays owned by the AIDLC repository.

### Docs
No doc change. The plan aidlc-install-refresh holds the facts.
