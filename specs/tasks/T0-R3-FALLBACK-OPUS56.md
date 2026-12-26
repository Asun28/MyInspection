---
id: T0-R3-FALLBACK-OPUS56
title: The R3 fallback of this repository runs claude-opus-5-6 instead of claude-opus-5-5, with the same arguments and effort policy
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - aidlc.config.json
  - CLAUDE.md
  - specs/tasks/T0-R3-FALLBACK-OPUS56.md
requirements:
  - R1. In aidlc.config.json, the value after `--model` in formalReview.fallback.command and the value of formalReview.fallback.reviewer shall be claude-opus-5-6. Every other byte of the file shall stay.
  - R2. The two sentences of CLAUDE.md that name the model of the R3 fallback shall name Opus 5.6. Every other line shall stay.
forbid:
  - A change of the first R3 reviewer, of the base-sync reviewer, of the arguments, the time limit, the size limit or the effort policy
  - A change outside allow_paths
non_goals:
  - "The other texts that name Opus 5.5: the model roles of CLAUDE.md, the skills task-loop and improve-prompt, scripts/_config.ps1 and docs/references. They are about daily work and prompt texts, not about the reviewer that aidlc starts."
  - "A review by the fallback: it runs only while Codex is held on quota"
acceptance:
  - "A1 [R1] The node check of the DoD parses aidlc.config.json, finds claude-opus-5-6 once after --model in the fallback command and as its reviewer, and finds no claude-opus-5-5 in the file (dod)."
  - "A2 [R2] The node check finds in CLAUDE.md the text `claude-opus-5-6` only while Codex is held on quota, and the text fallback, Claude Opus 5.6, review instead, each once, and neither text with 5.5 (dod)."
  - "A3 [R1][R2] git diff --numstat from the base shows 2 added and 2 removed lines for aidlc.config.json and the same for CLAUDE.md (reviewer-verified against the diff)."
  - "A4 [R1][R2] RED first: on the base the DoD exits 1 with one [DOD-FAIL] line for each of the four texts; the exit code and the lines are in Attempt evidence."
  - "A5 [R2] pwsh -NoProfile -File scripts/selftest.ps1 -Only 11 and -Only 14 each exit 0 (dod)."
dod_command: node -e "const fs=require('fs');let bad=0;const f=m=>{console.log('[DOD-FAIL] '+m);bad++};const t=fs.readFileSync('aidlc.config.json','utf8'),b=JSON.parse(t).formalReview.fallback,c=b.command,n=(s,x)=>s.split(x).length-1;if(c.filter(x=>x==='--model').length!==1||c[c.indexOf('--model')+1]!=='claude-opus-5-6')f('fallback --model is '+c[c.indexOf('--model')+1]);if(b.reviewer!=='claude-opus-5-6')f('fallback reviewer is '+b.reviewer);if(!bad&&n(t,'claude-opus-5-5'))f('aidlc.config.json still names claude-opus-5-5');const m=fs.readFileSync('CLAUDE.md','utf8'),q=String.fromCharCode(96);const W=v=>[q+'claude-opus-5-'+v+q+' only while Codex is held on quota','fallback, Claude Opus 5.'+v+', review instead'];W(6).forEach((x,i)=>{if(n(m,x)!==1||n(m,W(5)[i]))f('CLAUDE.md does not name Opus 5.6 in the sentence '+(i+1))});if(bad)process.exit(1);console.log('[DOD-PASS]')" && pwsh -NoProfile -File scripts/selftest.ps1 -Only 11 && pwsh -NoProfile -File scripts/selftest.ps1 -Only 14
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds the two values of the config and the two sentences of CLAUDE.md. Selftest gates 11 and 14 exit 0. On the base it exits 1 with four [DOD-FAIL] lines.
review_gate: codex {verdict:pass}
budget: 12
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the node check exit 1, and an unchanged copy must exit 0.
doc_sync: None after merge.
---

# T0-R3-FALLBACK-OPUS56

## Deliverable
R3 falls back to Claude Opus 5.6 when Codex is held on quota.

## Why
The owner decided it in the session on 2026-12-26: "2 move from Opus 5.5 to 5.6".

## Facts read on 0285706d6 (2026-12-26)
- `aidlc.config.json` names `claude-opus-5-5` twice, both in `formalReview.fallback`. `formalReview` and its `baseSync` run Codex.
- The aidlc repository runs its R3 fallback with the same arguments, limits and effort policy and the model `claude-opus-5-6`.
- `CLAUDE.md` names the model of the fallback in the item R3 review of the Delivery workflow and in the item on the independent review gate.

## Mutants
Each value of the config back to `claude-opus-5-5`; each sentence of `CLAUDE.md` back to 5.5; the model name in the config with another ending.

## Merge timing
aidlc reads `aidlc.config.json` of the main checkout at each review dispatch, so this card's own R3 runs with the old fallback.

## Attempt evidence
RED on 6c7da5359, before a change of the two files: the `dod_command` exits 1 in its node check and prints:
```text
[DOD-FAIL] fallback --model is claude-opus-5-5
[DOD-FAIL] fallback reviewer is claude-opus-5-5
[DOD-FAIL] CLAUDE.md does not name Opus 5.6 in the sentence 1
[DOD-FAIL] CLAUDE.md does not name Opus 5.6 in the sentence 2
```
