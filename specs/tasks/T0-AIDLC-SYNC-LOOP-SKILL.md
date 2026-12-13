---
id: T0-AIDLC-SYNC-LOOP-SKILL
title: SKILL.md, arc.md and card-loop.md of the aidlc-loop skill equal the aidlc templates at 72c0efd5
status: merged
depends_on: []
parallelizable_with: [T0-AIDLC-SYNC-SKILLS, T0-AIDLC-SYNC-UI-VERIFY, T0-AIDLC-SYNC-REVIEW-POLICY, T0-AIDLC-SYNC-AGENTS]
allow_paths:
  - .claude/skills/aidlc-loop/SKILL.md
  - .claude/skills/aidlc-loop/arc.md
  - .claude/skills/aidlc-loop/card-loop.md
  - specs/tasks/T0-AIDLC-SYNC-LOOP-SKILL.md
plan_ref: plans/aidlc-install-refresh.md
requirements:
  - R1. The files SKILL.md, arc.md and card-loop.md of the skill aidlc-loop shall each equal, byte for byte, the template that section 6 of plans/aidlc-install-refresh.md names for it.
forbid:
  - Changes to scripts/, .claude/hooks/, android/, .claude/settings.json or the AIDLC repository
non_goals:
  - "A change to the template text; a point against it is a follow-up issue for the AIDLC repository"
  - "The files migrate.md and release.md of the skill, which equal their templates already"
  - "The other skills (T0-AIDLC-SYNC-SKILLS, T0-AIDLC-SYNC-UI-VERIFY) and the agent files (T0-AIDLC-SYNC-AGENTS)"
acceptance:
  - "A1 [R1] The DoD finds that each of the three files has the SHA-256 of its template at 72c0efd5 (dod)."
  - "A2 [R1] RED first - on base the DoD exits 1 with one [DOD-FAIL] line for each of the three files; the exit code and the lines are in Attempt evidence."
  - "A3 [R1] card-loop.md states the stop-and-ask limit as about 150 lines outside the card file, where it stated about 200 lines (reviewer-verified against the diff)."
  - "A4 [R1] The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: node -e "const fs=require('fs'),c=require('crypto');const h=s=>c.createHash('sha256').update(s,'latin1').digest('hex');const r=p=>{try{return fs.readFileSync(p,'latin1')}catch(e){return null}};let bad=0;const f=m=>{console.log('[DOD-FAIL] '+m);bad++};const W={'.claude/skills/aidlc-loop/SKILL.md':'ce90290d5150eabc09720d354987321118d74a0ec1a167ddaccf4f4656fe4de0','.claude/skills/aidlc-loop/arc.md':'6847f3c74cf2c40fbdec80a92a2993c51eef06eadc42e8993f73d4e02e79e998','.claude/skills/aidlc-loop/card-loop.md':'3be46f1cf64c2218da0dfab982bb68c5e323466878191c6eacefcd1fc6588718'};for(const p in W){const t=r(p);if(t===null)f(p+' is missing');else if(h(t)!==W[p])f(p+' differs from its aidlc template at 72c0efd5')}if(bad)process.exit(1);console.log('[DOD-PASS] three aidlc-loop files equal the aidlc templates at 72c0efd5')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds the SHA-256 of each of the three files equal to that of its template at 72c0efd5. On base it exits 1 with three [DOD-FAIL] lines, one for each file.
review_gate: codex {verdict:pass}
budget: 110
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the DoD exit 1 with its line, and an unchanged copy must exit 0.
doc_sync: None after merge.
---

# T0-AIDLC-SYNC-LOOP-SKILL

## Deliverable
`SKILL.md`, `arc.md` and `card-loop.md` of the skill `aidlc-loop` equal the aidlc templates at commit 72c0efd5.
The card copies three files and writes no text of its own.

## Why
`aidlc init` installed the three files on 2026-11-06, and a later run overwrites no file that exists.
The installed `card-loop.md` stops a card at "about 200 lines". The template at the pin stops it at about 150 lines outside the card file.
The installed `card-loop.md` names `aidlc card red` for the RED receipt and has no CI wait state. The aidlc command that this repository runs is the current one.
`plans/aidlc-install-refresh.md` section 1 holds the owner's words and the measured facts.

## Facts read on 5c2d44c7 (2026-12-12)
- `SKILL.md` equals the template at AIDLC c2340138 (2026-10-07). The template changed twice after that commit.
- `arc.md` equals the template at AIDLC 3b2e57f8 (2026-10-23). The template changed three times after that commit.
- `card-loop.md` equals the template at AIDLC a7519596 (2026-10-23). The template changed ten times after that commit.
- No commit of this repository changed one of the three files after the install commit 518a806c.
- `migrate.md` and `release.md` of the skill equal their templates at the pin.
- No card with status `todo` lists one of the three files in `allow_paths`.
- `scripts/selftest.ps1` gate 9j reads SKILL.md front matter, and gate 16 reads skill Markdown for lesson references; neither proves equality with the pinned templates.
- `.gitattributes` gives the three files `eol=lf`.

## What changes

| File | Lines (added, deleted) | What the template at the pin changes |
|---|---|---|
| `.claude/skills/aidlc-loop/SKILL.md` | 19 (10, 9) | With no `aidlc` on PATH, a session runs `node <aidlc checkout>/bin/aidlc.js`. Helpers start as named agents at effort `medium`, not as forks. |
| `.claude/skills/aidlc-loop/arc.md` | 6 (5, 1) | An implementer starts fresh for each card, and its agent file names its model. After VERIFY-ARC a new card enters only by `aidlc goal repair` or a user revision. |
| `.claude/skills/aidlc-loop/card-loop.md` | 63 (33, 30) | Item 11 is a new CI wait state. The stop-and-ask limit is about 150 lines outside the card file. RED is recorded with `card attempt --red-receipt`. An implementer reads the skill file of each name in `skills`. Closure ends with `card close --all`. |

## How to write the files
For each file, write the bytes of its template blob at the pin:
`git -C D:/Projects/AIDLC show 72c0efd5182ea0d08e7ac295c7158a5301ad8945:<template path> > <file>`, in Git Bash.
A PowerShell redirection rewrites the line endings, and the DoD then fails.

| File | Template path in the AIDLC repository | SHA-256 of the template at 72c0efd5 |
|---|---|---|
| `.claude/skills/aidlc-loop/SKILL.md` | `templates/claude/skills/aidlc-loop/SKILL.md` | `ce90290d5150eabc09720d354987321118d74a0ec1a167ddaccf4f4656fe4de0` |
| `.claude/skills/aidlc-loop/arc.md` | `templates/claude/skills/aidlc-loop/arc.md` | `6847f3c74cf2c40fbdec80a92a2993c51eef06eadc42e8993f73d4e02e79e998` |
| `.claude/skills/aidlc-loop/card-loop.md` | `templates/claude/skills/aidlc-loop/card-loop.md` | `3be46f1cf64c2218da0dfab982bb68c5e323466878191c6eacefcd1fc6588718` |

## Mutants (hygiene)
Each mutant changes one file of a copy of the candidate. The DoD must exit 1 with the line shown.

| Mutant | Expected line |
|---|---|
| one character added to `.claude/skills/aidlc-loop/SKILL.md` | `[DOD-FAIL] .claude/skills/aidlc-loop/SKILL.md differs from its aidlc template at 72c0efd5` |
| `.claude/skills/aidlc-loop/arc.md` with CRLF line endings | `[DOD-FAIL] .claude/skills/aidlc-loop/arc.md differs from its aidlc template at 72c0efd5` |
| `.claude/skills/aidlc-loop/card-loop.md` as on base | `[DOD-FAIL] .claude/skills/aidlc-loop/card-loop.md differs from its aidlc template at 72c0efd5` |

All three gave these lines on a copy of this card's candidate on 5c2d44c7 (2026-12-12). The unchanged copy exited 0.
The planning sweep ran five more mutants of this DoD: the other two files as on base, one character added to `arc.md` and to `card-loop.md`, and a missing file. Each made the DoD exit 1 with the line of its file.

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
A copy on 5c2d44c7 changes 88 lines: 19 in `SKILL.md`, 6 in `arc.md` and 63 in `card-loop.md`.
The budget of 110 is at least 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] three aidlc-loop files equal the aidlc templates at 72c0efd5`

## Attempt evidence

| Item | Proof | Result |
|---|---|---|
| A1 | `dod_command` from the worktree root on the candidate | exit 0, `[DOD-PASS] three aidlc-loop files equal the aidlc templates at 72c0efd5` |
| A2 | `dod_command` on base b4c490d5, before the copy | exit 1, three lines: `[DOD-FAIL] .claude/skills/aidlc-loop/SKILL.md differs from its aidlc template at 72c0efd5`, the same for `arc.md` and for `card-loop.md` |
| A3 | `git diff b4c490d5 -- .claude/skills/aidlc-loop/card-loop.md` | The BUILD section deletes "A diff over about 200 lines the card" and adds "A diff over about 150 lines outside" (reviewer-verified) |
| A4 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on candidate 6022d30c, then `-Only 17post` on candidate and base | Full run completed, exit 1: 16 of 17 gates passed, gate 17post failed at `T37-CIGATE/DEADLINE`. The same check failed on base. The candidate `-Only 17post` rerun passed. Details below. |

Selftest before merge (A4). Candidate commit 6022d30c holds the three copied files; the later candidate changes only this card file.
- Full run: `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` in the card worktree, 2026-12-13 07:36 to 08:13 UTC, 2226.6 s parallel wall, `selftest: FAIL`, exit 1.
- Shard results: light (gates 1-14 and 16) `[SELFTEST-ONLY-PASS]`; e2e (15) PASS; seed-pre (17pre) PASS; seed-b (17t, 17ac) PASS; seed-post (17post) FAIL.
- 17post diagnostic: `T37-CIGATE/DEADLINE: git-fetch-hang ... (exit=1, tag=[CI-GATE-TIMEOUT], started=, completed=False, alive=False, hangSec=999, allSec=24.1, merge=False)`.
- Base comparison: `pwsh -NoProfile -File scripts/selftest.ps1 -Only 17post` in separate scratch clones, both started 08:14 UTC.
- Base b4c490d5: exit 1, `[GATE-RESULT] 17post FAIL 613.1s`, `T37-CIGATE/DEADLINE: git-revparse-hang ... (exit=1, tag=[CI-GATE-TIMEOUT], started=, completed=False, alive=False, hangSec=999, allSec=24.3, merge=False)`.
- Candidate 6022d30c: exit 0, `T37-CIGATE/DEADLINE OK`, `[GATE-RESULT] 17post PASS 1487.7s`. The checks after DEADLINE ran and passed, so none is unverified.
- Comparison: the same check and tag fail on base. The hang case differs (git-fetch-hang against git-revparse-hang), and allSec differs by 0.2 s. The candidate rerun of the whole gate passed.
- The plan records the same check failing on base 5c2d44c7 with `[CI-GATE-TIMEOUT]`.

Diff: 88 lines outside the card file (`git diff --numstat`: SKILL.md 10/9, arc.md 5/1, card-loop.md 33/30), within the budget of 110.

Guard sweep (hygiene), in copies outside the repository, one mutant per copy:

| Mutant | DoD result |
|---|---|
| unchanged copy | exit 0, `[DOD-PASS]` |
| one character added to `SKILL.md` | exit 1, `[DOD-FAIL] .claude/skills/aidlc-loop/SKILL.md differs from its aidlc template at 72c0efd5` |
| `arc.md` with CRLF line endings | exit 1, `[DOD-FAIL] .claude/skills/aidlc-loop/arc.md differs from its aidlc template at 72c0efd5` |
| `card-loop.md` as on base | exit 1, `[DOD-FAIL] .claude/skills/aidlc-loop/card-loop.md differs from its aidlc template at 72c0efd5` |

## PR summary

### What
The files `SKILL.md`, `arc.md` and `card-loop.md` of the skill `aidlc-loop` now equal the aidlc templates at commit 72c0efd5.

### Why / Intent
The installed copies were older template versions. The old `card-loop.md` stopped a card at about 200 lines and named the old RED command.

### How / Behaviour
The card copies the template bytes with `git show` in Git Bash. It writes no text of its own.

### System impact
Sessions that run the aidlc loop here read the new rules. The stop-and-ask limit is about 150 lines outside the card file.

### Security
No code, secret or permission changes. The change touches only three Markdown skill files.

### Tests and review
The DoD compares the SHA-256 of each file with its template. On base it failed for all three files. Three mutants each made it fail.

### Risk
Low. The text changes loop guidance only. The full local selftest failed one timing check that also fails on base; a rerun of that gate passed.

### Ownership
The aidlc loop owns these files. Template changes go to the AIDLC repository, not here.

### Docs
No other document changes. Plan `plans/aidlc-install-refresh.md` section 6 names the templates.
