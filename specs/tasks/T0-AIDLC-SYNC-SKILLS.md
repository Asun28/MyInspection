---
id: T0-AIDLC-SYNC-SKILLS
title: The diagnose, secure-api-review and tdd skills equal the aidlc templates at 72c0efd5
status: merged
depends_on: []
parallelizable_with: [T0-AIDLC-SYNC-LOOP-SKILL, T0-AIDLC-SYNC-UI-VERIFY, T0-AIDLC-SYNC-REVIEW-POLICY]
allow_paths:
  - .claude/skills/diagnose/SKILL.md
  - .claude/skills/secure-api-review/SKILL.md
  - .claude/skills/tdd/SKILL.md
  - specs/tasks/T0-AIDLC-SYNC-SKILLS.md
plan_ref: plans/aidlc-install-refresh.md
requirements:
  - R1. The file SKILL.md of each of the skills diagnose, secure-api-review and tdd shall equal, byte for byte, the template that section 6 of plans/aidlc-install-refresh.md names for it.
forbid:
  - Changes to scripts/, .claude/hooks/, android/, .claude/settings.json or the AIDLC repository
non_goals:
  - "A change to the template text; a point against it is a follow-up issue for the AIDLC repository"
  - "The ui-verify skill (T0-AIDLC-SYNC-UI-VERIFY) and the loop skill (T0-AIDLC-SYNC-LOOP-SKILL)"
  - "The skills orch, web-devtools and web-guidance, which aidlc init would add (item D3 of the plan)"
acceptance:
  - "A1 [R1] The DoD finds that each of the three files has the SHA-256 of its template at 72c0efd5 (dod)."
  - "A2 [R1] RED first - on base the DoD exits 1 with one [DOD-FAIL] line for each of the three files; the exit code and the lines are in Attempt evidence."
  - "A3 [R1] The tdd skill holds the section Guards, and rules 1 and 5 of secure-api-review read the scheme and the classification that the project declares (reviewer-verified against the diff)."
  - "A4 [R1] The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: node -e "const fs=require('fs'),c=require('crypto');const h=s=>c.createHash('sha256').update(s,'latin1').digest('hex');const r=p=>{try{return fs.readFileSync(p,'latin1')}catch(e){return null}};let bad=0;const f=m=>{console.log('[DOD-FAIL] '+m);bad++};const W={'.claude/skills/diagnose/SKILL.md':'ff1da8509c123f92fb2e1330ccd606d51a4ad4df6597801b8c9970fc6d1be70b','.claude/skills/secure-api-review/SKILL.md':'15f0466bc712be200427305e6096b8bb921f401cc01c9c223db27f692590f83b','.claude/skills/tdd/SKILL.md':'0dc646b52c5cb916e5c9321258416fdf8dd7102c1b68b7acf0a2c0e0b8aaebbf'};for(const p in W){const t=r(p);if(t===null)f(p+' is missing');else if(h(t)!==W[p])f(p+' differs from its aidlc template at 72c0efd5')}if(bad)process.exit(1);console.log('[DOD-PASS] three skill files equal the aidlc templates at 72c0efd5')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds the SHA-256 of each of the three files equal to that of its template at 72c0efd5. On base it exits 1 with three [DOD-FAIL] lines, one for each file.
review_gate: codex {verdict:pass}
budget: 60
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the DoD exit 1 with its line, and an unchanged copy must exit 0.
doc_sync: None after merge.
---

# T0-AIDLC-SYNC-SKILLS

## Deliverable
The skills `diagnose`, `secure-api-review` and `tdd` equal the aidlc templates at commit 72c0efd5.
The card copies three files and writes no text of its own.

## Why
`aidlc init` installed the three files on 2026-11-06, and a later run overwrites no file that exists.
Each file is an unedited copy of a template from September 2026.
The implementer text at the pin names the Guards section of the tdd skill. The installed tdd skill has no such section.
`plans/aidlc-install-refresh.md` section 1 holds the owner's words and the measured facts.

## Facts read on 5c2d44c7 (2026-12-12)
- `diagnose/SKILL.md` equals the template at AIDLC 38b0d0a1 (2026-09-14). The template changed once after that commit.
- `secure-api-review/SKILL.md` equals the template at AIDLC b9457c9e (2026-09-11). The template changed once after that commit.
- `tdd/SKILL.md` equals the template at AIDLC 38b0d0a1 (2026-09-14). The template changed twice after that commit.
- No commit of this repository changed one of the three files after the install commit 518a806c.
- No card with status `todo` lists one of the three files in `allow_paths`.
- `scripts/selftest.ps1` gate 9j reads SKILL.md front matter, and gate 16 reads skill Markdown for lesson references; neither proves equality with the pinned templates.
- `.gitattributes` gives the three files `eol=lf`.

## What changes

| File | Lines (added, deleted) | What the template at the pin changes |
|---|---|---|
| `.claude/skills/diagnose/SKILL.md` | 9 (5, 4) | The description also covers a request to explain a failing or flaky test, or the source of an error. |
| `.claude/skills/secure-api-review/SKILL.md` | 22 (16, 6) | The description names the seven checks. Rules 1 and 5 read the authentication scheme, the public routes and the data classification that the project declares. The earlier values stay as defaults. |
| `.claude/skills/tdd/SKILL.md` | 16 (12, 4) | The description also covers a request to add or change a test. A new section Guards asks for a loosened form of each guard that a change adds, and for a test that fails on it. |

## How to write the files
For each file, write the bytes of its template blob at the pin:
`git -C D:/Projects/AIDLC show 72c0efd5182ea0d08e7ac295c7158a5301ad8945:<template path> > <file>`, in Git Bash.
A PowerShell redirection rewrites the line endings, and the DoD then fails.

| File | Template path in the AIDLC repository | SHA-256 of the template at 72c0efd5 |
|---|---|---|
| `.claude/skills/diagnose/SKILL.md` | `templates/claude/skills/diagnose/SKILL.md` | `ff1da8509c123f92fb2e1330ccd606d51a4ad4df6597801b8c9970fc6d1be70b` |
| `.claude/skills/secure-api-review/SKILL.md` | `templates/claude/skills/secure-api-review/SKILL.md` | `15f0466bc712be200427305e6096b8bb921f401cc01c9c223db27f692590f83b` |
| `.claude/skills/tdd/SKILL.md` | `templates/claude/skills/tdd/SKILL.md` | `0dc646b52c5cb916e5c9321258416fdf8dd7102c1b68b7acf0a2c0e0b8aaebbf` |

## Mutants (hygiene)
Each mutant changes one file of a copy of the candidate. The DoD must exit 1 with the line shown.

| Mutant | Expected line |
|---|---|
| one character added to `.claude/skills/diagnose/SKILL.md` | `[DOD-FAIL] .claude/skills/diagnose/SKILL.md differs from its aidlc template at 72c0efd5` |
| one character added to `.claude/skills/secure-api-review/SKILL.md` | `[DOD-FAIL] .claude/skills/secure-api-review/SKILL.md differs from its aidlc template at 72c0efd5` |
| `.claude/skills/tdd/SKILL.md` with CRLF line endings | `[DOD-FAIL] .claude/skills/tdd/SKILL.md differs from its aidlc template at 72c0efd5` |

All three gave these lines on a copy of this card's candidate on 5c2d44c7 (2026-12-12). The unchanged copy exited 0.
The planning sweep ran five more mutants of this DoD: each file as on base, a missing file, and one character added to the tdd skill. Each made the DoD exit 1 with the line of its file.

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
A copy on 5c2d44c7 changes 47 lines: 9 in the diagnose skill, 22 in the secure-api-review skill and 16 in the tdd skill.
The budget of 60 is at least 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] three skill files equal the aidlc templates at 72c0efd5`

## Attempt evidence

Base `b4c490d5`. Candidate skill commit `86f7dea6`.

| Item | Proof | Result |
|---|---|---|
| A1 | `dod_command` in the card worktree on the candidate | exit 0, `[DOD-PASS] three skill files equal the aidlc templates at 72c0efd5` |
| A2 | `dod_command` on base `b4c490d5`, before any change | exit 1, three lines: `[DOD-FAIL] .claude/skills/diagnose/SKILL.md differs from its aidlc template at 72c0efd5`, the same for `secure-api-review` and for `tdd` |
| A3 | `.claude/skills/tdd/SKILL.md` line 33 is `## Guards`; rules 1 and 5 of secure-api-review come from the template bytes | reviewer verifies against the diff |
| A4 | `pwsh -NoProfile -File scripts/selftest.ps1` in the card worktree on `86f7dea6` | exit 0, `[GATE-RESULT-SUMMARY] failed=none ran=17 wall=5306.3s`, `selftest: PASS`; no failure, so no base comparison was needed; 22 META-SKIP checks are skipped by the script design |
| Hygiene | Mutants in scratch copies outside the repository | unchanged copy exit 0; diagnose plus one character exit 1 with its line; secure-api-review plus one character exit 1 with its line; tdd with CRLF exit 1 with its line |

Guard sweep: the card adds no code guard. The DoD hash check is the only guard, and the three mutants above loosen each file it checks.

Diff: diagnose 9 lines (5, 4), secure-api-review 22 (16, 6), tdd 16 (12, 4). Total 47, inside the budget of 60.

## PR summary

### What
The skills diagnose, secure-api-review and tdd now equal the aidlc templates at commit 72c0efd5.

### Why / Intent
aidlc init does not overwrite files that exist. The three files were copies of templates from September 2026.

### How / Behaviour
Each file holds the bytes of its template blob at the pin. The card writes no text of its own.

### System impact
Only agent skill text changes. No code, script, hook or setting changes.

### Security
secure-api-review rules 1 and 5 now read the scheme and data classification that the project declares. The earlier values stay as defaults.

### Tests and review
The DoD compares the SHA-256 of each file with its template. R3 reviews the diff.

### Risk
Low. A wrong line ending makes the DoD fail, and `.gitattributes` keeps LF.

### Ownership
The aidlc loop owns this card. The template text stays owned by the AIDLC repository.

### Docs
No doc change. The plan aidlc-install-refresh holds the facts.
