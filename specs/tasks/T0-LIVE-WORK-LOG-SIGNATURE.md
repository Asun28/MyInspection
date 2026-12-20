---
id: T0-LIVE-WORK-LOG-SIGNATURE
title: The live-work probe dates a worktree by its HEAD commit time without running a signature program
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - scripts/live-work.ps1
  - specs/tasks/T0-LIVE-WORK-LOG-SIGNATURE.md
requirements:
  - R1. WHEN the summary or -TaskId mode dates a worktree by its HEAD commit time, the probe's git log call shall run no signature program, even where log.showSignature is true.
  - R2. WHEN the HEAD commit of such a worktree carries a signature, the probe shall still report that commit's time as newest, in its [LIVE-WORK] and [LIVE-WORK-OVERLAP] lines.
  - R3. The probe's help shall state that its git log call passes --no-show-signature, so log.showSignature runs no gpg.program.
forbid:
  - Adding a fetch, a push or another network call to the probe
  - Adding a write to a worktree, branch, ref or file to the probe
non_goals:
  - "The dirty-worktree hook. It runs no git log."
  - "Signature checks outside the probe. They stay as they are."
  - "A filter driver that only a submodule's own configuration defines (issue 571)."
  - "A lazy fetch in a partial clone (issue 572)."
diagnosis:
  root_cause: The fallback runs git log, which reads log.showSignature from the configuration of the probed worktree.
  same_class: The probe's other git calls show no commit, so none checks a signature. The hook runs no git log.
acceptance:
  - "A1 [R1] [R2] The self-check case 'summary: no gpg.program runs for a signed HEAD under log.showSignature (wtB keeps its HEAD commit time)' passes (dod)."
  - "A2 [R1] [R2] The self-check case 'overlap: no gpg.program runs for a signed HEAD under log.showSignature (wtB still overlaps at its HEAD commit time)' passes (dod)."
  - "A3 Every other self-check case passes, the deletion case 'summary: a worktree holding only a deletion gets its HEAD commit time as newest' included (dod)."
  - "A4 [R1] RED first: with only the self-check part of the change on this card's base, the cases of A1 and A2 fail. Attempt evidence holds the failing lines."
  - "A5 [R3] The .SYNOPSIS of scripts/live-work.ps1 makes the statement of R3 (reviewer-verified against the diff)."
  - "A6 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: pwsh -NoProfile -Command "if (-not (Select-String -LiteralPath scripts/live-work.ps1 -SimpleMatch -Quiet -Pattern 'summary: no gpg.program runs for a signed HEAD under log.showSignature (wtB keeps its HEAD commit time)')) { Write-Host '[DOD-FAIL] no self-check case for the summary and a signed HEAD'; exit 1 }; if (-not (Select-String -LiteralPath scripts/live-work.ps1 -SimpleMatch -Quiet -Pattern 'overlap: no gpg.program runs for a signed HEAD under log.showSignature (wtB still overlaps at its HEAD commit time)')) { Write-Host '[DOD-FAIL] no self-check case for the overlap check and a signed HEAD'; exit 1 }; exit 0" && pwsh -NoProfile -File scripts/live-work.ps1 -SelfCheck && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7,10 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The self-check prints [LIVE-WORK-SELF-CHECK-PASS], gates 1, 7 and 10 print [SELFTEST-ONLY-PASS] gates=1,7,10, and the command prints [DOD-PASS]. On base it exits 1 at once with [DOD-FAIL] no self-check case for the summary and a signed HEAD.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in scratch copies outside the repository, one mutant per copy, as the section Mutants lists. Each must make a named self-check case fail, and an unchanged copy must pass.
doc_sync: None after merge.
---

# T0-LIVE-WORK-LOG-SIGNATURE

## Deliverable
The live-work probe dates a deletion-only worktree by its HEAD commit time and runs no signature program (issue #573).
Changed: the `git log -1` fallback of `Get-LiveWorkHolding` and one `.SYNOPSIS` sentence. New: two self-check cases.

## Why
Issue #573 is a follow-up of T0-LIVE-WORK-FILTERS-PROBE, which left it as a non-goal.
A worktree whose changed paths do not exist, such as one deletion, is dated by `git log -1 --format=%ct HEAD` (`scripts/live-work.ps1:144` on d004c004).
With `log.showSignature=true`, that call runs `gpg.program` for a signed HEAD commit.
The SessionStart hook runs the summary in every session (`.claude/settings.json:83`). Before a session starts or edits a card, it runs `-TaskId`, as `CLAUDE.md:217` requires.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides: pass `--no-show-signature` to this one `git log` call.

## How
- `--no-show-signature` turns off the check for every signature format, so `gpg.ssh.program` and `gpg.x509.program` do not run either.
- The new cases follow the deletion case of wtB (`:323-325`). wtB's HEAD becomes a commit with a synthetic `gpgsig` header, one hour old, written by `git hash-object`.
- wtB's worktree configuration sets `log.showSignature` and names the marker script `mark.sh` as `gpg.program`.
- The summary and `-TaskId T9-FREE` then run. Each case checks that the marker is absent and that wtB's line shows the commit's exact time.

## Size estimate
The prototype on d004c004 changes 13 lines of `scripts/live-work.ps1`: 11 added and 2 deleted.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 343 s here: about 136 s for the self-check and 207 s for gates 1, 7 and 10.
Gate 15 is left out of the DoD. The full selftest of A6 runs it.

## Mutants (hygiene)

| Mutant | Case that must fail |
|---|---|
| M1 the `git log` fallback drops `--no-show-signature` | A1 and A2 cases |
| M2 the fallback dates the worktree by the current time, without `git log` | A1 and A2 cases |
| M3 the fallback reads the commit time of the base, not of HEAD | A1 and A2 cases |

Guard sweep: the change adds one guard, the option on the `git log` call. M1 is its loosened form.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. aidlc computes tier S for this card.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
The run is not part of `dod_command`, because it takes 20 to 30 minutes here.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. List any ignored timing or temporary-path differences.
Do not exempt a whole gate because one check already fails on base. Record the checks skipped after a failure as unverified.
Any other failure stops the card for an owner ruling.
After an R3 repair that changes `scripts/live-work.ps1`, run the full selftest again before the next R3.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `[LIVE-WORK-SELF-CHECK-PASS]`, `[SELFTEST-ONLY-PASS] gates=1,7,10` and `[DOD-PASS]`.

## Attempt evidence
Prototype of 2026-12-20 in a scratch worktree on origin/master d004c004, Windows 11, git 2.56.1, PowerShell 7.6.
- RED, self-check part only: exit 1, `[LIVE-WORK-SELF-CHECK-FAIL] 2 of 180 cases failed`. Only the A1 and A2 cases fail.
- A diagnostic run of the base probe on a fixture of the same shape showed the cause: the marker exists, and the timestamp is right.
- GREEN: exit 0, `[LIVE-WORK-SELF-CHECK-PASS] 180 cases`.
- DoD: exit 0 in 343 s, `[LIVE-WORK-SELF-CHECK-PASS] 180 cases`, `[SELFTEST-ONLY-PASS] gates=1,7,10` and `[DOD-PASS]`.
- DoD on base: exit 1 at once, `[DOD-FAIL] no self-check case for the summary and a signed HEAD`.
- Mutants M1, M2 and M3: each exits 1, and only the A1 and A2 cases fail. The unchanged copy passes 180 cases.

Card run of 2026-12-20 in the card worktree on base a76575f6, the same tools.
- RED (A4), commit 54a6ef8d with the self-check part only: exit 1, `[LIVE-WORK-SELF-CHECK-FAIL] 2 of 180 cases failed`.
- The failing lines were `LIVE-WORK-FAIL:` and the A1 case name, then `LIVE-WORK-FAIL:` and the A2 case name.
- The diagnostic on the base probe printed `gpg.program ran: True` and the commit's exact time as newest.
- DoD through cmd.exe on 2098b9aa: exit 0 in 478 s, `[LIVE-WORK-SELF-CHECK-PASS] 180 cases`, `[SELFTEST-ONLY-PASS] gates=1,7,10` and `[DOD-PASS]`.
- Mutants on 2098b9aa, one scratch copy each outside the repository: M0 passes 180 cases. M1, M2 and M3 each exit 1, and only the A1 and A2 cases fail.
- Guard sweep: the one guard is `--no-show-signature`. Its loosened form M1 fails the A1 and A2 cases.
- Full selftest (A6) on 2098b9aa: `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel`, exit 0 in 1955 s.
- Its result lines: `[GATE-RESULT-SUMMARY] failed=none` in each of the 5 shards, the union of all 17 gates, and `selftest: PASS`. No gate failed, so no base comparison ran.

## PR summary

### What
The live-work probe no longer runs `gpg.program` when it dates a worktree by its HEAD commit.

### Why / Intent
Issue #573: with `log.showSignature=true`, the probe's `git log -1` fallback verified a signed HEAD commit.

### How / Behaviour
The fallback passes `--no-show-signature`. Two self-check cases use a signed HEAD and a marker `gpg.program`.

### System impact
`scripts/live-work.ps1` only. The reported times do not change.

### Security
The probe runs one fewer program that a repository configures.

### Tests and review
Two new self-check cases. The full local selftest runs before merge, and R3 reviews the diff.

### Risk
Low. One option on one git call.

### Ownership
Card T0-LIVE-WORK-LOG-SIGNATURE, issue #573.

### Docs
The probe's `.SYNOPSIS` states the change.
