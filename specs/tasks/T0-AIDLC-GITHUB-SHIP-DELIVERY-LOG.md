---
id: T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG
title: Cards ship through the aidlc github ship path, and the per-card delivery history moves from CLAUDE.md to docs/DELIVERY-LOG.md
status: merged
branch: T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG
worktree: D:\wt\MyInspection\T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG
depends_on: []
parallelizable_with: []
allow_paths:
  - aidlc.config.json
  - CLAUDE.md
  - docs/DELIVERY-LOG.md
  - .claude/agents/implementer.md
  - specs/tasks/T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG.md
requirements:
  - R1. The candidate shall hold the delivery-history block of CLAUDE.md at f9a47d3e (the lines between the current-stage heading and the authoritative-documents heading, 523 non-blank lines) in docs/DELIVERY-LOG.md, verbatim, in order and once, after an English heading and introduction, with nothing after it.
  - R2. The candidate CLAUDE.md shall hold no line of that block, one English pointer line under the current-stage heading, and an English list item 26 for docs/DELIVERY-LOG.md, and shall otherwise equal its f9a47d3e text.
  - R3. The new English text shall not name docs/TASK-BOARD.md or scripts/post-merge.ps1.
  - R4. The candidate aidlc.config.json shall equal its f9a47d3e value except shipPath github, github.requiredChecks [required] and preReview.command [].
  - R5. The candidate .claude/agents/implementer.md shall equal its f9a47d3e text except model sonnet in place of model inherit.
  - R6. The card shall pass scripts/check-cards.ps1 and aidlc cards validate --worktree --card for its own id.
acceptance:
  - "A1 [R1] docs/DELIVERY-LOG.md starts with the heading line '# Delivery log' and the agreed introduction of the section Agreed English text (equal after whitespace is collapsed), then holds the base block verbatim exactly once with only whitespace after it; the base block has 523 non-blank lines (dod arm 3)."
  - "A2 [R2] CLAUDE.md, with the block put back in place of the pointer section and list item 26 removed, equals CLAUDE.md at f9a47d3e line for line; the pointer and item 26 equal the agreed strings of the section Agreed English text, after whitespace is collapsed (dod arm 3)."
  - "A3 [R3] The DELIVERY-LOG.md introduction, the pointer and item 26 contain neither TASK-BOARD nor post-merge, which holds because dod arm 3 pins them to the agreed strings. The historical entries keep their original Chinese text."
  - "A4 [R4] aidlc.config.json parses to the f9a47d3e object with exactly the three keys changed; formalReview, github.requireVerdict, base, mode, repository and worktreeRoot are unchanged, and formalReview has no secondPass (dod arm 3)."
  - "A5 [R5] .claude/agents/implementer.md equals its f9a47d3e text with the one line model inherit replaced by model sonnet (dod arm 3)."
  - "A6 [R6] scripts/check-cards.ps1 exits 0 (dod arm 1) and aidlc cards validate --worktree --card T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG exits 0 (dod arm 2)."
dod_command: pwsh -NoProfile -File scripts/check-cards.ps1 && node D:/Projects/AIDLC/bin/aidlc.js cards validate --worktree --card T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG && node -e "const fs=require('fs'),cp=require('child_process'),u=require('util');const B='f9a47d3e84b5f4d0c17c5c84f525f0a0b0b8caee';const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const n=s=>s.replace(/^﻿/,'').replace(/\r\n/g,'\n');const g=p=>n(cp.execFileSync('git',['show',B+':'+p],{encoding:'utf8',maxBuffer:1<<26}));const r=p=>fs.existsSync(p)?n(fs.readFileSync(p,'utf8')):f('missing '+p);const w=s=>s.trim().split(/\s+/).join(' ');const Q='\x60',HIST='Per-card delivery history up to 2026-11-17';const INTRO='# Delivery log > '+HIST+', newest first, moved verbatim from '+Q+'CLAUDE.md'+Q+'. The entries keep their original wording, mostly Chinese.';const PTR=HIST+' (merge commits, PRs, R3 rounds, lessons) is in '+Q+'docs/DELIVERY-LOG.md'+Q+', newest first. Each card under '+Q+'specs/tasks/'+Q+' records its own status.';const I26='26. '+Q+'docs/DELIVERY-LOG.md'+Q+':\x20per-card delivery history up to 2026-11-17 (merge commits, PRs, R3 rounds, lessons), newest first, moved verbatim out of this file.';const H='## 当前阶段';const L=g('CLAUDE.md').split('\n');const a=L.indexOf(H),b=L.findIndex(x=>x.startsWith('## 权威文档'));if(a<0||b<a)f('base CLAUDE.md headings not found');const k=L.slice(a+1,b);const nb=k.filter(x=>x.trim()).length;if(nb!==523)f('base block has '+nb+' non-blank lines, expected 523');const blk=k.join('\n').trim();const D=r('docs/DELIVERY-LOG.md');const i=D.indexOf(blk);if(i<0||i!==D.lastIndexOf(blk))f('the base block is not in docs/DELIVERY-LOG.md exactly once, verbatim and in order');if(!D.startsWith('# Delivery log\n')||w(D.slice(0,i))!==INTRO)f('docs/DELIVERY-LOG.md heading or introduction is not the agreed English text');if(D.slice(i+blk.length).trim())f('docs/DELIVERY-LOG.md has text after the block');const C=r('CLAUDE.md').split('\n');const c=C.indexOf(H);let e=c+1;while(c>=0&&e<C.length&&!C[e].startsWith('## '))e++;const P=C.slice(c+1,e).filter(x=>x.trim());if(c<0||P.length!==1||w(P[0])!==PTR)f('CLAUDE.md has no single agreed English pointer under the current-stage heading');const j=C.findIndex(x=>x.startsWith('26. '+Q+'docs/DELIVERY-LOG.md'+Q));if(j<e||w(C[j])!==I26)f('CLAUDE.md has no agreed English list item 26 for docs/DELIVERY-LOG.md');if(C.slice(0,c+1).concat(k,C.slice(e,j),C.slice(j+1)).join('\n')!==L.join('\n'))f('CLAUDE.md differs from base beyond the block and the two pointers');const X=JSON.parse(g('aidlc.config.json'));X.shipPath='github';X.github.requiredChecks=['required'];X.preReview.command=[];if(!u.isDeepStrictEqual(JSON.parse(r('aidlc.config.json')),X))f('aidlc.config.json is not base plus shipPath, github.requiredChecks and preReview.command');const I=g('.claude/agents/implementer.md');const m0='\nmodel:\x20inherit\n',m1='\nmodel:\x20sonnet\n';if(!I.includes(m0)||r('.claude/agents/implementer.md')!==I.replace(m0,m1))f('.claude/agents/implementer.md is not base with model sonnet');console.log('[DOD-PASS] block 523 non-blank lines moved; pointers, config and model hold')"
dod_exit: 0
dod_assert: check-cards passes, aidlc cards validate passes for this card, and the node check prints [DOD-PASS] after it reads the base block from pinned commit f9a47d3e and finds it moved verbatim, CLAUDE.md otherwise unchanged apart from two English pointers, the config changed in exactly three keys and the implementer on model sonnet. On f9a47d3e the node check exits 1 with [DOD-FAIL] missing docs/DELIVERY-LOG.md.
review_gate: codex {verdict:pass}
budget: 1400
tdd: true
forbid:
  - A change outside allow_paths, to another card, to scripts/, .github/ or docs/TASK-BOARD.md, or to the AIDLC repository
  - A translation, reorder or edit of any historical entry of the delivery log
  - aidlc init, formalReview.secondPass, or any configuration key beyond the three named in R4
non_goals:
  - "Translating the Chinese records of CLAUDE.md or the delivery log"
  - "Removing or rewriting the old workflow text of CLAUDE.md (scripts/task.ps1 phases, post-merge.ps1 r5, TASK-BOARD sync); a follow-up card does that"
  - "CI workflow changes, branch protection, selftest gate changes"
hygiene: R4 by hand, one at a time in a scratch copy, each must make the node check exit 1 - change one character of one historical entry in docs/DELIVERY-LOG.md; append a line after the block; put one block line back into CLAUDE.md; delete the introduction; add TASK-BOARD to the pointer; change one word of item 26; set requiredChecks to [required, verify]; add formalReview.secondPass; set model inherit.
doc_sync: None after merge. The aidlc loop does not run post-merge.ps1 r5 or update docs/TASK-BOARD.md.
---

# T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG

## Deliverable
One commit on master that switches aidlc delivery to the github ship path and moves the per-card delivery history out of
CLAUDE.md. After it, `aidlc` ships a card by opening and merging its PR when the CI check `required` passes. Every session
loads about 640 fewer lines of CLAUDE.md.

## Why
- Owner instruction 1 (2026-12-09): check the uncommitted edits of 2026-11-18 in the main checkout and commit them if all
  checks pass. The edits move 638 lines of delivery history from CLAUDE.md to an untracked docs/DELIVERY-LOG.md, add two
  Chinese pointer lines, and change `.claude/agents/implementer.md` from `model: inherit` to `model: sonnet`.
- Owner instruction 2: new work is in English. Old records stay Chinese and change only when edited.
- Owner instruction 3: cards use the aidlc loop, not scripts/task.ps1 phases, post-merge.ps1 r5 or TASK-BOARD sync.
- The scaffold ship path runs `scripts/task.ps1 -Phase ship`. The github ship path opens the PR with `gh` and merges it
  after the configured checks pass and an R3 verdict binds the candidate.

## Owner authority for the diff size
CLAUDE.md, Execution limits, asks for confirmation before one commit of more than about 200 lines. Owner instruction 1 is
that confirmation for this card. About 1290 changed lines fall outside this card file: 637 deleted from CLAUDE.md, about
641 added in docs/DELIVERY-LOG.md, 10 in aidlc.config.json and 2 in implementer.md. The budget of 1400 covers them.

## Facts read at f9a47d3e (2026-12-09)
- CLAUDE.md lines 71-709 lie between `## 当前阶段` (line 70) and `## 权威文档（按序读）` (line 710). They hold 523
  non-blank lines of delivery history. The newest entry is dated 2026-11-17.
- The owner's docs/DELIVERY-LOG.md holds that block verbatim and contiguous. Its heading is Chinese, and its introduction
  names docs/TASK-BOARD.md as status truth. The owner's CLAUDE.md pointer says post-merge.ps1 r5 still inserts entries.
  This card replaces both texts with English that names neither.
- aidlc.config.json has shipPath scaffold, github.requiredChecks [] and a preReview command (deepseek-v4-pro).
- `.github/workflows/ci.yml` has job `verify` and job `required`, which needs `verify` to succeed. Listing `required`
  alone covers both.
- The aidlc github ship path reads aidlc.config.json from the main checkout's working file. The bootstrap therefore applies
  the same config change there, uncommitted, before `aidlc goal new`, and this card ships through the github path too.

## Agreed English text
The DoD asserts these three texts. Each is ASCII and names neither docs/TASK-BOARD.md nor scripts/post-merge.ps1.
- docs/DELIVERY-LOG.md, before the block:
  ```
  # Delivery log

  > Per-card delivery history up to 2026-11-17, newest first, moved verbatim from `CLAUDE.md`. The entries keep their original wording, mostly Chinese.
  ```
- CLAUDE.md, the only line under `## 当前阶段`:
  ```
  Per-card delivery history up to 2026-11-17 (merge commits, PRs, R3 rounds, lessons) is in `docs/DELIVERY-LOG.md`, newest first. Each card under `specs/tasks/` records its own status.
  ```
- CLAUDE.md, the list item after item 25 under `## 权威文档（按序读）`:
  ```
  26. `docs/DELIVERY-LOG.md`: per-card delivery history up to 2026-11-17 (merge commits, PRs, R3 rounds, lessons), newest first, moved verbatim out of this file.
  ```

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
pwsh -NoProfile -File scripts/check-cards.ps1 && node D:/Projects/AIDLC/bin/aidlc.js cards validate --worktree --card T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG && node -e "const fs=require('fs'),cp=require('child_process'),u=require('util');const B='f9a47d3e84b5f4d0c17c5c84f525f0a0b0b8caee';const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const n=s=>s.replace(/^﻿/,'').replace(/\r\n/g,'\n');const g=p=>n(cp.execFileSync('git',['show',B+':'+p],{encoding:'utf8',maxBuffer:1<<26}));const r=p=>fs.existsSync(p)?n(fs.readFileSync(p,'utf8')):f('missing '+p);const w=s=>s.trim().split(/\s+/).join(' ');const Q='\x60',HIST='Per-card delivery history up to 2026-11-17';const INTRO='# Delivery log > '+HIST+', newest first, moved verbatim from '+Q+'CLAUDE.md'+Q+'. The entries keep their original wording, mostly Chinese.';const PTR=HIST+' (merge commits, PRs, R3 rounds, lessons) is in '+Q+'docs/DELIVERY-LOG.md'+Q+', newest first. Each card under '+Q+'specs/tasks/'+Q+' records its own status.';const I26='26. '+Q+'docs/DELIVERY-LOG.md'+Q+':\x20per-card delivery history up to 2026-11-17 (merge commits, PRs, R3 rounds, lessons), newest first, moved verbatim out of this file.';const H='## 当前阶段';const L=g('CLAUDE.md').split('\n');const a=L.indexOf(H),b=L.findIndex(x=>x.startsWith('## 权威文档'));if(a<0||b<a)f('base CLAUDE.md headings not found');const k=L.slice(a+1,b);const nb=k.filter(x=>x.trim()).length;if(nb!==523)f('base block has '+nb+' non-blank lines, expected 523');const blk=k.join('\n').trim();const D=r('docs/DELIVERY-LOG.md');const i=D.indexOf(blk);if(i<0||i!==D.lastIndexOf(blk))f('the base block is not in docs/DELIVERY-LOG.md exactly once, verbatim and in order');if(!D.startsWith('# Delivery log\n')||w(D.slice(0,i))!==INTRO)f('docs/DELIVERY-LOG.md heading or introduction is not the agreed English text');if(D.slice(i+blk.length).trim())f('docs/DELIVERY-LOG.md has text after the block');const C=r('CLAUDE.md').split('\n');const c=C.indexOf(H);let e=c+1;while(c>=0&&e<C.length&&!C[e].startsWith('## '))e++;const P=C.slice(c+1,e).filter(x=>x.trim());if(c<0||P.length!==1||w(P[0])!==PTR)f('CLAUDE.md has no single agreed English pointer under the current-stage heading');const j=C.findIndex(x=>x.startsWith('26. '+Q+'docs/DELIVERY-LOG.md'+Q));if(j<e||w(C[j])!==I26)f('CLAUDE.md has no agreed English list item 26 for docs/DELIVERY-LOG.md');if(C.slice(0,c+1).concat(k,C.slice(e,j),C.slice(j+1)).join('\n')!==L.join('\n'))f('CLAUDE.md differs from base beyond the block and the two pointers');const X=JSON.parse(g('aidlc.config.json'));X.shipPath='github';X.github.requiredChecks=['required'];X.preReview.command=[];if(!u.isDeepStrictEqual(JSON.parse(r('aidlc.config.json')),X))f('aidlc.config.json is not base plus shipPath, github.requiredChecks and preReview.command');const I=g('.claude/agents/implementer.md');const m0='\nmodel:\x20inherit\n',m1='\nmodel:\x20sonnet\n';if(!I.includes(m0)||r('.claude/agents/implementer.md')!==I.replace(m0,m1))f('.claude/agents/implementer.md is not base with model sonnet');console.log('[DOD-PASS] block 523 non-blank lines moved; pointers, config and model hold')"
```
- Expected exit code: 0
- Assertion: see `dod_assert`. The DoD runs from cmd.exe on the github ship path and parses in PowerShell, so the node
  payload holds no `$`, no backtick and no double quote. It reads the base block with `git show` from the pinned commit,
  so a pass does not depend on the branch base.
- RED (2026-12-09, a scratch clone at f9a47d3e): the node check exits 1 with `[DOD-FAIL] missing docs/DELIVERY-LOG.md`.

## PR summary

### What
The aidlc loop now ships cards through the github ship path. The per-card delivery history moves from CLAUDE.md to docs/DELIVERY-LOG.md.

### Why / Intent
The owner asked to commit the uncommitted edits of 2026-11-18 if all checks pass. The owner also asked to use the aidlc loop, not the old task.ps1 workflow.

### How / Behaviour
aidlc.config.json sets shipPath github, requires the CI check required and clears the R2 pre-review command. The history block moves verbatim, and two English lines point to it.

### System impact
Every session loads about 640 fewer lines of CLAUDE.md. The implementer agent runs on the sonnet model. The formal R3 review is unchanged.

### Security
No secret, credential or network rule changes. The github ship path still needs a passing R3 verdict bound to the candidate.

### Tests and review
The DoD runs check-cards, aidlc cards validate and a content check against pinned commit f9a47d3e. Sixteen hand mutants each make the content check fail.

### Risk
Low. Only documentation and configuration change. A wrong config would stop the next ship, and a revert of this commit restores the scaffold path.

### Ownership
The repository owner owns the change. The aidlc loop delivered it as card T0-AIDLC-GITHUB-SHIP-DELIVERY-LOG.

### Docs
CLAUDE.md and docs/DELIVERY-LOG.md change. The old workflow sections of CLAUDE.md stay, and a follow-up issue covers them.

## Attempt evidence

| Item | Proof | Result |
| --- | --- | --- |
| A1 | DoD arm 3: block of f9a47d3e found once, verbatim, after the agreed introduction, nothing after it | pass |
| A2 | DoD arm 3: CLAUDE.md equals f9a47d3e with the block restored and item 26 removed; pointer and item 26 equal the agreed strings | pass |
| A3 | DoD arm 3 pins the three texts; none names TASK-BOARD or post-merge | pass |
| A4 | DoD arm 3: config deep-equals f9a47d3e with three keys changed | pass |
| A5 | DoD arm 3: implementer.md equals f9a47d3e with model sonnet | pass |
| A6 | DoD arm 1 check-cards exit 0; arm 2 cards validate exit 0 | pass |

- RED: commit 2ae9c7b3 (card only, on f9a47d3e): arms 1 and 2 pass, arm 3 exits 1 with `[DOD-FAIL] missing docs/DELIVERY-LOG.md`.
- Mutants (hygiene), each alone on a scratch copy of the candidate, all make arm 3 exit 1: edit one historical entry; append after the block; put a block line back into CLAUDE.md; TASK-BOARD in the pointer; Chinese pointer; item 26 removed; another CLAUDE.md edit; requiredChecks plus verify; formalReview.secondPass; shipPath scaffold; model inherit; post-merge in the introduction; introduction deleted; one word changed in the introduction, the pointer and item 26.
- Extra evidence, not DoD: `scripts/selftest.ps1 -Only 3,4,5,8,11,14,16` on commit f4cc7605 exits 0 with `[SELFTEST-ONLY-PASS] gates=3,4,5,8,11,14,16` and `failed=none ran=7 wall=266.4s`. The full 17-gate run was not made; CI job `required` runs on the PR.
