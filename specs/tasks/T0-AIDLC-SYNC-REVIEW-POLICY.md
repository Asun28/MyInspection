---
id: T0-AIDLC-SYNC-REVIEW-POLICY
title: REVIEW.md equals the aidlc template at 72c0efd5, and aidlc.config.json names it REVIEW.md@9
status: merged
depends_on: []
parallelizable_with: [T0-AIDLC-SYNC-SKILLS, T0-AIDLC-SYNC-LOOP-SKILL, T0-AIDLC-SYNC-UI-VERIFY, T0-AIDLC-SYNC-AGENTS]
allow_paths:
  - REVIEW.md
  - aidlc.config.json
  - specs/tasks/T0-AIDLC-SYNC-REVIEW-POLICY.md
plan_ref: plans/aidlc-install-refresh.md
requirements:
  - R1. The file REVIEW.md shall equal, byte for byte, the template that section 6 of plans/aidlc-install-refresh.md names for it.
  - R2. The key reviewPolicyVersion of aidlc.config.json shall hold REVIEW.md@9, with every other key and value of the file unchanged.
forbid:
  - Changes to scripts/, .claude/hooks/, android/, .claude/settings.json or the AIDLC repository
non_goals:
  - "A change to the template text; a point against it is a follow-up issue for the AIDLC repository"
  - "The keys of aidlc.config.json that item D5 of the plan lists"
  - "A new review of a candidate that already holds a recorded pass; aidlc keeps that pass valid"
acceptance:
  - "A1 [R1] The DoD finds that REVIEW.md has the SHA-256 of its template at 72c0efd5 (dod)."
  - "A2 [R2] The DoD parses aidlc.config.json and finds reviewPolicyVersion equal to REVIEW.md@9 (dod)."
  - "A3 [R2] The diff of aidlc.config.json changes the one line that holds reviewPolicyVersion and no other line (reviewer-verified against the diff)."
  - "A4 [R1][R2] RED first - on base the DoD exits 1 with one [DOD-FAIL] line for REVIEW.md and one for reviewPolicyVersion; the exit code and the lines are in Attempt evidence."
  - "A5 [R1][R2] The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: node -e "const fs=require('fs'),c=require('crypto');const h=s=>c.createHash('sha256').update(s,'latin1').digest('hex');const r=p=>{try{return fs.readFileSync(p,'latin1')}catch(e){return null}};let bad=0;const f=m=>{console.log('[DOD-FAIL] '+m);bad++};const W={'REVIEW.md':'e835dbefc515b3d8cafaaccb723ec3253abfb800858fe55c0c333a994bc1da8f'};for(const p in W){const t=r(p);if(t===null)f(p+' is missing');else if(h(t)!==W[p])f(p+' differs from its aidlc template at 72c0efd5')}try{const v=JSON.parse(fs.readFileSync('aidlc.config.json','utf8')).reviewPolicyVersion;if(v!=='REVIEW.md@9')f('aidlc.config.json reviewPolicyVersion is '+v+', not REVIEW.md@9')}catch(e){f('aidlc.config.json does not parse')}if(bad)process.exit(1);console.log('[DOD-PASS] REVIEW.md equals the aidlc template at 72c0efd5; reviewPolicyVersion is REVIEW.md@9')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds the SHA-256 of REVIEW.md equal to that of its template at 72c0efd5 and reviewPolicyVersion equal to REVIEW.md@9. On base it exits 1 with two [DOD-FAIL] lines.
review_gate: codex {verdict:pass}
budget: 55
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the DoD exit 1 with its line, and an unchanged copy must exit 0.
doc_sync: None after merge.
---

# T0-AIDLC-SYNC-REVIEW-POLICY

## Deliverable
`REVIEW.md` equals the aidlc template at commit 72c0efd5, and `aidlc.config.json` names that text `REVIEW.md@9`.
The card copies one file and changes one configuration value.

## Why
The R3 prompt carries the `REVIEW.md` text of the main checkout. The text here is the template of 2026-10-24.
That text says that `standards` findings "never become a silent merge bar". `aidlc.config.json` sets `gateRequired: true`, and the template at the pin says that this setting makes every block merge-blocking.
AIDLC `docs/OPERATIONS.md` gives the procedure for a new `REVIEW.md` in an existing repository: copy the text and change `reviewPolicyVersion`.
`plans/aidlc-install-refresh.md` section 1 holds the owner's words and the measured facts.

## Facts read on 5c2d44c7 (2026-12-12)
- `REVIEW.md` equals the template at AIDLC 7176aa48 (2026-10-24). The template changed five times after that commit.
- No commit of this repository changed `REVIEW.md` after the install commit 518a806c.
- Line 13 of `aidlc.config.json` is `  "reviewPolicyVersion": "REVIEW.md@5",`. `templates/aidlc.config.json` at the pin holds `REVIEW.md@9`.
- `reviewPolicyVersion` is part of the review admission key. A pass that is recorded for a candidate stays valid, and only a changed candidate is reviewed under the new text (AIDLC `docs/OPERATIONS.md`).
- aidlc reads the policy from `REVIEW.md` of the main checkout (AIDLC `src/loop/card-review-common.ts`). The new text applies after the main checkout holds the merge.
- No file under `scripts/`, `.github/` or `.claude/hooks/` holds the value `REVIEW.md@5`. `scripts/selftest.ps1` names `REVIEW.md` as an allowed root entry, and its GATE-MAP has no row for `REVIEW.md` or `aidlc.config.json`.
- No card with status `todo` lists `REVIEW.md` or `aidlc.config.json` in `allow_paths`.
- `.gitattributes` gives both files `eol=lf`.

## Merge timing
aidlc reads `REVIEW.md` from the main checkout at each review dispatch.
An R3 dispatch keeps the policy text captured when it prepares its inputs.
After the main checkout takes this merge, a later dispatch reads the new text.
AIDLC card `T1-REVIEW-POLICY-PIN` (status `todo` on 2026-12-13) changes that: with it, a `REVIEW.md` merge applies only to a run whose candidate is built on the merge.
That card asks to land first, and asks that this repository runs that aidlc before this card merges `REVIEW.md`.
When both hold, this merge alone changes no existing candidate's review policy, and the rule below does not apply.
A later base sync can change the policy for that run's next review.
Until then, the orchestrator waits until no other R3 command is running and no previously reviewed run awaits another R3 decision.
Pause new R3 dispatches while checking this condition and taking the merge.
If no such moment comes, the owner decides whether to accept the change of text within a run.

## What changes

| File | Lines (added, deleted) | What changes |
|---|---|---|
| `REVIEW.md` | 42 (38, 4) | A code owner approves where the branch rules require a human approval. `gateRequired: true` makes every block merge-blocking. Dimension 18 covers performance and resource lifetime, and dimension 19 covers state recovery. New sections: Review areas, Severity, Impact bar and Report scripts. |
| `aidlc.config.json` | 2 (1, 1) | `reviewPolicyVersion` holds `REVIEW.md@9`. |

The section Report scripts applies to scripts under `bench/`. This repository has no such directory, so the section applies to nothing here.

## How to write the files
Write `REVIEW.md` with the bytes of the template blob at the pin:
`git -C D:/Projects/AIDLC show 72c0efd5182ea0d08e7ac295c7158a5301ad8945:<template path> > <file>`, in Git Bash.
A PowerShell redirection rewrites the line endings, and the DoD then fails.
In `aidlc.config.json`, replace `REVIEW.md@5` with `REVIEW.md@9` on line 13 and change nothing else.

| File | Template path in the AIDLC repository | SHA-256 of the template at 72c0efd5 |
|---|---|---|
| `REVIEW.md` | `templates/REVIEW.md` | `e835dbefc515b3d8cafaaccb723ec3253abfb800858fe55c0c333a994bc1da8f` |

## Mutants (hygiene)
Each mutant changes one file of a copy of the candidate. The DoD must exit 1 with the line shown.

| Mutant | Expected line |
|---|---|
| one character added to `REVIEW.md` | `[DOD-FAIL] REVIEW.md differs from its aidlc template at 72c0efd5` |
| `aidlc.config.json` keeps `REVIEW.md@5` | `[DOD-FAIL] aidlc.config.json reviewPolicyVersion is REVIEW.md@5, not REVIEW.md@9` |
| `aidlc.config.json` holds no key `reviewPolicyVersion` | `[DOD-FAIL] aidlc.config.json reviewPolicyVersion is undefined, not REVIEW.md@9` |
| `aidlc.config.json` holds the value `null` for `reviewPolicyVersion` | `[DOD-FAIL] aidlc.config.json reviewPolicyVersion is null, not REVIEW.md@9` |
| `aidlc.config.json` ends after its first 20 lines | `[DOD-FAIL] aidlc.config.json does not parse` |

All five gave these lines on a copy of this card's candidate on 5c2d44c7 (2026-12-12). The unchanged copy exited 0.
The planning sweep ran four more mutants of this DoD: `REVIEW.md` as on base, with CRLF line endings and removed, and the value `REVIEW.md@10`. Each made the DoD exit 1 with the line of its file.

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
A copy on 5c2d44c7 changes 44 lines: 42 in `REVIEW.md` (38 added, 4 deleted) and 2 in `aidlc.config.json`.
The budget of 55 is at least 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] REVIEW.md equals the aidlc template at 72c0efd5; reviewPolicyVersion is REVIEW.md@9`

## Attempt evidence

| Item | Proof | Result |
|---|---|---|
| A1 | `dod_command` on the candidate | `[DOD-PASS]`, exit 0 |
| A2 | `dod_command` on the candidate | `[DOD-PASS]`, exit 0 |
| A3 | `git diff b4c490d5 -- aidlc.config.json` | One line changed: `"reviewPolicyVersion": "REVIEW.md@5"` to `"REVIEW.md@9"` (numstat 1 1) |
| A4 | `dod_command` on base b4c490d5 | exit 1; `[DOD-FAIL] REVIEW.md differs from its aidlc template at 72c0efd5`; `[DOD-FAIL] aidlc.config.json reviewPolicyVersion is REVIEW.md@5, not REVIEW.md@9` |
| A5 | `pwsh -NoProfile -File scripts/selftest.ps1` on the candidate commit | Commit 41f075cc, exit 0. `[GATE-RESULT-SUMMARY] failed=none ran=17 wall=5305.8s`; `selftest: PASS`. No failure, so no base comparison ran. The later card commit changes only this card file. |

Diff: `REVIEW.md` 38 added, 4 deleted; `aidlc.config.json` 1 added, 1 deleted. Total 44 of budget 55.
`REVIEW.md` was written with `git -C D:/Projects/AIDLC show 72c0efd5182ea0d08e7ac295c7158a5301ad8945:templates/REVIEW.md > REVIEW.md` in Git Bash.

Guard sweep (hygiene), in scratch copies outside the repository, one mutant per copy:

| Mutant | DoD exit | Line |
|---|---|---|
| unchanged copy | 0 | `[DOD-PASS] REVIEW.md equals the aidlc template at 72c0efd5; reviewPolicyVersion is REVIEW.md@9` |
| one character added to `REVIEW.md` | 1 | `[DOD-FAIL] REVIEW.md differs from its aidlc template at 72c0efd5` |
| `aidlc.config.json` keeps `REVIEW.md@5` | 1 | `[DOD-FAIL] aidlc.config.json reviewPolicyVersion is REVIEW.md@5, not REVIEW.md@9` |
| no key `reviewPolicyVersion` | 1 | `[DOD-FAIL] aidlc.config.json reviewPolicyVersion is undefined, not REVIEW.md@9` |
| value `null` | 1 | `[DOD-FAIL] aidlc.config.json reviewPolicyVersion is null, not REVIEW.md@9` |
| first 20 lines only | 1 | `[DOD-FAIL] aidlc.config.json does not parse` |

## PR summary

### What
`REVIEW.md` now equals the aidlc template at commit 72c0efd5. `aidlc.config.json` sets `reviewPolicyVersion` to `REVIEW.md@9`.

### Why / Intent
The old `REVIEW.md` was the template of 2026-10-24. It said that standards findings never block a merge, but `gateRequired: true` makes every block merge-blocking.

### How / Behaviour
The file is a byte copy of the template blob. One configuration line changes. R3 reads the new text from the main checkout after the merge.

### System impact
Later R3 reviews use the new policy text and version. A pass that is already recorded stays valid.

### Security
No code, secret or permission changes. The review policy now names dimension 18 and dimension 19 and a severity scale.

### Tests and review
The DoD checks the SHA-256 of `REVIEW.md` and the configuration value. Five mutants each made the DoD fail. R3 reviews the candidate.

### Risk
Low. The merge time is gated so that no running R3 changes policy text within a run.

### Ownership
The aidlc loop owns this card. The AIDLC repository owns the template text.

### Docs
Not applicable. No other document names the old version.
