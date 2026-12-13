---
id: T0-AIDLC-SYNC-UI-VERIFY
title: The ui-verify skill equals the aidlc template at 72c0efd5
status: todo
depends_on: []
parallelizable_with: [T0-AIDLC-SYNC-SKILLS, T0-AIDLC-SYNC-LOOP-SKILL, T0-AIDLC-SYNC-REVIEW-POLICY, T0-AIDLC-SYNC-AGENTS]
allow_paths:
  - .claude/skills/ui-verify/SKILL.md
  - specs/tasks/T0-AIDLC-SYNC-UI-VERIFY.md
plan_ref: plans/aidlc-install-refresh.md
requirements:
  - R1. The file .claude/skills/ui-verify/SKILL.md shall equal, byte for byte, the template that section 6 of plans/aidlc-install-refresh.md names for it.
forbid:
  - Changes to scripts/, .claude/hooks/, android/, .claude/settings.json or the AIDLC repository
non_goals:
  - "A change to the template text; a point against it is a follow-up issue for the AIDLC repository"
  - "A change to .claude/skills/verify-main-screen/SKILL.md; whether it meets what the template now asks of a verify skill is a follow-up issue"
  - "The skill web-devtools, which the template names for a web page with no browser harness (item D3 of the plan)"
acceptance:
  - "A1 [R1] The DoD finds that the file has the SHA-256 of its template at 72c0efd5 (dod)."
  - "A2 [R1] RED first - on base the DoD exits 1 with the [DOD-FAIL] line of the file; the exit code and the line are in Attempt evidence."
  - "A3 [R1] The skill asks a verify skill to stop each process that the check started, and asks the evidence note for the commit and the build SHA-256 of a capture (reviewer-verified against the diff)."
  - "A4 [R1] The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: node -e "const fs=require('fs'),c=require('crypto');const h=s=>c.createHash('sha256').update(s,'latin1').digest('hex');const r=p=>{try{return fs.readFileSync(p,'latin1')}catch(e){return null}};let bad=0;const f=m=>{console.log('[DOD-FAIL] '+m);bad++};const W={'.claude/skills/ui-verify/SKILL.md':'25def0535e8596dea014657fc6c9499cdcd15a2e7e27772de23e46cfc777c0d0'};for(const p in W){const t=r(p);if(t===null)f(p+' is missing');else if(h(t)!==W[p])f(p+' differs from its aidlc template at 72c0efd5')}if(bad)process.exit(1);console.log('[DOD-PASS] the ui-verify skill equals the aidlc template at 72c0efd5')"
dod_exit: 0
dod_assert: The node check prints [DOD-PASS] after it finds the SHA-256 of the file equal to that of its template at 72c0efd5. On base it exits 1 with the [DOD-FAIL] line of the file.
review_gate: codex {verdict:pass}
budget: 105
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the DoD exit 1 with its line, and an unchanged copy must exit 0.
doc_sync: None after merge.
---

# T0-AIDLC-SYNC-UI-VERIFY

## Deliverable
The skill `ui-verify` equals the aidlc template at commit 72c0efd5.
The card copies one file and writes no text of its own.

## Why
The installed file is the template of 2026-11-25, which T0-UI-VERIFY-PILOT brought in on 2026-11-26.
The template changed twice after that. It gained rules on which processes a check must stop and on which host data must stay off the screen.
`plans/aidlc-install-refresh.md` section 1 holds the owner's words and the measured facts.

## Facts read on 5c2d44c7 (2026-12-12)
- `.claude/skills/ui-verify/SKILL.md` equals the template at AIDLC 0ef9ae77 (2026-11-25). The template changed twice after that commit.
- One commit of this repository changed the file after the install commit 518a806c: b62c9762, T0-UI-VERIFY-PILOT.
- `.claude/skills/verify-main-screen/SKILL.md` is this repository's own verify skill. It has no template. T2-CAPTURE-UI lists it in `allow_paths`.
- No card with status `todo` lists `.claude/skills/ui-verify/SKILL.md` in `allow_paths`.
- `scripts/selftest.ps1` gate 9j reads SKILL.md front matter, and gate 16 reads skill Markdown for lesson references; neither proves equality with the pinned templates.
- `.gitattributes` gives the file `eol=lf`.

## What changes

| File | Lines (added, deleted) | What the template at the pin changes |
|---|---|---|
| `.claude/skills/ui-verify/SKILL.md` | 84 (45, 39) | The text is shorter. A verify skill stops each process that the check started, with its children and the servers a tool started, and stops a device recorder on the device. A present element is not proof that it is visible. Host data stays off the screen. The evidence note names the capture's commit and the SHA-256 of the installed build. A capture of an earlier commit is kept only when no covered file changed since. |

## How to write the file
Write the bytes of the template blob at the pin:
`git -C D:/Projects/AIDLC show 72c0efd5182ea0d08e7ac295c7158a5301ad8945:<template path> > <file>`, in Git Bash.
A PowerShell redirection rewrites the line endings, and the DoD then fails.

| File | Template path in the AIDLC repository | SHA-256 of the template at 72c0efd5 |
|---|---|---|
| `.claude/skills/ui-verify/SKILL.md` | `templates/claude/skills/ui-verify/SKILL.md` | `25def0535e8596dea014657fc6c9499cdcd15a2e7e27772de23e46cfc777c0d0` |

## Mutants (hygiene)
Each mutant changes the file in a copy of the candidate. The DoD must exit 1 with the line shown.

| Mutant | Expected line |
|---|---|
| one character added to the file | `[DOD-FAIL] .claude/skills/ui-verify/SKILL.md differs from its aidlc template at 72c0efd5` |
| the file with CRLF line endings | `[DOD-FAIL] .claude/skills/ui-verify/SKILL.md differs from its aidlc template at 72c0efd5` |
| the file removed | `[DOD-FAIL] .claude/skills/ui-verify/SKILL.md is missing` |

All three gave these lines on a copy of this card's candidate on 5c2d44c7 (2026-12-12). The unchanged copy exited 0.
The planning sweep ran one more mutant of this DoD: the file as on base. It made the DoD exit 1 with the first line of the table.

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
A copy on 5c2d44c7 changes 84 lines of the file: 45 added and 39 deleted.
The budget of 105 is at least 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] the ui-verify skill equals the aidlc template at 72c0efd5`

## PR summary

### What
This change replaces `.claude/skills/ui-verify/SKILL.md` with the aidlc template at commit 72c0efd5.
The file is a byte copy of the template blob.

### Why / Intent
The installed skill was the template of 2026-11-25.
The template changed twice after that date.

### How / Behaviour
A verify skill now stops each process that its check started, and a device recorder on the device.
The evidence note names the capture commit and the SHA-256 of the installed build.

### System impact
Only the text of one skill file changes.
No script, hook, setting or app code changes.

### Security
The template adds a rule that keeps host data off the screen.
The change adds no secret, endpoint or permission.

### Tests and review
The DoD compares the SHA-256 of the file with the template hash.
A full local selftest ran on the candidate commit, and R3 reviews the diff.

### Risk
Low. The DoD fails on any byte difference, including CRLF line endings.

### Ownership
The aidlc loop delivers this card under plan `plans/aidlc-install-refresh.md`.

### Docs
No other document changes. The card file records the evidence.

## Attempt evidence
