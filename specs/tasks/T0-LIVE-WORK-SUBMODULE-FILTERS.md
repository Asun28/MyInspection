---
id: T0-LIVE-WORK-SUBMODULE-FILTERS
title: The live-work probe and the dirty-worktree hook keep a submodule's own filter drivers from running in git status
status: todo
depends_on: [T0-LIVE-WORK-SUBMODULE-DISCOVERY]
parallelizable_with: []
allow_paths:
  - scripts/live-work.ps1
  - .claude/hooks/guard-dirty-worktree.ps1
  - specs/tasks/T0-LIVE-WORK-SUBMODULE-FILTERS.md
requirements:
  - R1. WHEN the summary, the -TaskId mode or the hook runs git status in a worktree, no filter driver that a populated submodule's own configuration defines shall run, nested submodules included.
  - R2. WHILE a populated submodule holds a change, the probe and the hook shall still count that submodule as an uncommitted path of its superproject.
  - R3. IF the submodule discovery for a git status throws, as when the deadline passes during it, THEN the probe shall not run that git status and shall pass the error on.
  - R4. The probe's help and the hook's header shall state (a) that the filter drivers of each populated submodule, nested ones included, are off for git status, and (b) that a change in a submodule still counts as uncommitted.
forbid:
  - Adding a fetch, a push or another network call to the probe or the hook
  - Adding a write to a worktree, branch, ref or file to the probe or the hook
  - Passing --ignore-submodules to a git call
  - Changing which git commands the hook asks about, or making the hook deny
non_goals:
  - "A gitlink whose directory is missing or uninitialized. Get-LiveWorkSubmodules skips it, and git status starts no child git status there."
  - "The probe's and the hook's git calls other than git status. None of them starts a child git process in a submodule."
  - "The time budgets of the -BudgetSec 6 kill case and the [LIVE-WORK-STALE] count=3 case (issue 661)."
diagnosis:
  root_cause: Get-LiveWorkUncommitted passes git status the filter-driver options of the superproject only, and each child git status in a submodule inherits only those.
  same_class: Only git status starts a child git process in a submodule. git diff --name-only <base>...HEAD compares commits, git log reads no worktree, and git ls-files --others does not recurse.
acceptance:
  - "A1 [R1] [R2] The self-check case 'summary: no filter driver that only a nested submodule configures runs, and the superproject still lists the submodule as uncommitted' passes (dod)."
  - "A2 [R1] [R2] The self-check case 'overlap: no filter driver that only a nested submodule configures runs, and the changed submodule still overlaps' passes (dod)."
  - "A3 [R1] [R2] The self-check case 'hook: no filter driver that only a nested submodule configures runs (the superproject still asks)' passes (dod)."
  - "A4 [R3] The self-check case 'library: a deadline that passes during submodule discovery fails git status before it runs' passes (dod)."
  - "A5 Every other self-check case passes, the three cases of T0-LIVE-WORK-SUBMODULE-DISCOVERY included (dod)."
  - "A6 [R1] [R3] RED first: with only the self-check part of the change on this card's base, the cases of A1, A2, A3 and A4 fail. Attempt evidence holds the failing lines."
  - "A7 [R4] The .SYNOPSIS of scripts/live-work.ps1 and the header of .claude/hooks/guard-dirty-worktree.ps1 make the statements of R4 (reviewer-verified against the diff)."
  - "A8 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: pwsh -NoProfile -Command "if (-not (Select-String -LiteralPath scripts/live-work.ps1 -SimpleMatch -Quiet -Pattern 'summary: no filter driver that only a nested submodule configures runs, and the superproject still lists the submodule as uncommitted')) { Write-Host '[DOD-FAIL] no self-check case for the summary and a nested submodule'; exit 1 }; if (-not (Select-String -LiteralPath scripts/live-work.ps1 -SimpleMatch -Quiet -Pattern 'hook: no filter driver that only a nested submodule configures runs (the superproject still asks)')) { Write-Host '[DOD-FAIL] no self-check case for the hook and a nested submodule'; exit 1 }; exit 0" && pwsh -NoProfile -File scripts/live-work.ps1 -SelfCheck && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7,10 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The self-check prints [LIVE-WORK-SELF-CHECK-PASS], gates 1, 7 and 10 print [SELFTEST-ONLY-PASS] gates=1,7,10, and the command prints [DOD-PASS]. On base it exits 1 at once with [DOD-FAIL] no self-check case for the summary and a nested submodule.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in scratch copies outside the repository, one mutant per copy, as the section Mutants lists. Each must make a named self-check case fail, and an unchanged copy must pass.
doc_sync: None after merge.
---

# T0-LIVE-WORK-SUBMODULE-FILTERS

## Deliverable
The probe's and the hook's `git status` turns off the filter drivers of each populated submodule, nested ones included (issue #571, card 2 of 2).
A change in a submodule still counts as uncommitted in its superproject.
Changed: `Get-LiveWorkUncommitted`, the probe's `.SYNOPSIS` and the hook's header. New: four self-check cases.

## Why
Issue #571 is a follow-up of T0-LIVE-WORK-FILTERS-HOOK and T0-LIVE-WORK-FILTERS-PROBE.
`git status` starts a child `git status` in each populated submodule. The child inherits the `--config-env` options of its parent.
The probe passes only the driver names of the superproject (`Get-LiveWorkNoFilterArgs`), so the child runs a driver that only the submodule defines.
The summary, the `-TaskId` mode and the hook all run `git status` through `Get-LiveWorkUncommitted`.
The owner ruled this a non-goal of both earlier cards on 2026-12-14, and the probe's help and the hook's header name the gap.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides.
Before `git status`, the probe lists the populated submodules with `Get-LiveWorkSubmodules` (card T0-LIVE-WORK-SUBMODULE-DISCOVERY).
`git status` gets the union of the driver options of those repositories. Every child `git status` inherits them.
Codex rejected `--ignore-submodules=all`, because it hides work the guard exists to find.
A discovery error, or a deadline that passes during discovery, fails that probe. `git status` then does not run with incomplete options.

## How
- `Get-LiveWorkUncommitted` calls `Get-LiveWorkSubmodules`, then `Get-LiveWorkNoFilterArgs` for each listed repository. Both run only with `$script:LiveWorkNoFilter` set.
- It keeps each `--config-env` option once and passes them before `status`. The parent already passes `-c core.fsmonitor=`.
- The discovery calls already read each submodule's drivers, so the options come from the cache and add no git process.
- Each probed worktree costs one more git process, `git ls-files -z --stage`, and three more for each populated submodule.
- An uninitialized gitlink directory costs two more: the configuration lookup and `git rev-parse --show-prefix`.
- A drafter test on git 2.56.1 showed the options reach the child `git status` two levels down.
- The fixture reuses `sp`, `m1` and `m 2` of T0-LIVE-WORK-SUBMODULE-DISCOVERY. `sp` adds card `T9-SUB` with `allow_paths: m1`.
- `m 2` configures the programs of `$marked`: the empty name, a name holding `=`, a required process filter, a driver with only `required`, and `core.fsmonitor`.
- The staged gitlinks of `m 2` are a change, so `sp` holds `m1` as its one uncommitted path.
- The summary, `-TaskId T9-SUB` and the hook run on `sp`. Each must print its line for `m1` and leave no marker.
- The summary runs with `-BudgetSec 60`, so its case does not depend on the 10 s default. The hook keeps its 10 s deadline.
- The deadline case runs in-process. A stub of `Get-LiveWorkNoFilterArgs` moves the deadline to now when discovery reads `m1`.
- The help and the header lose the sentence that a submodule's own filter driver still runs.

## Size estimate
The prototype on top of T0-LIVE-WORK-SUBMODULE-DISCOVERY changes 30 lines: 23 added and 7 deleted.
`scripts/live-work.ps1` takes 19 added and 4 deleted lines, and the hook header takes 4 added and 3 deleted lines.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 652 s here, while another self-check and other lanes kept the CPU above 90%.
Gate 15 runs the probe inside its E2E fixture. It is left out of the DoD, and the full selftest of A8 runs it.

## Load-sensitive cases
Two self-check cases depend on time: the `-BudgetSec 6` kill case and the `[LIVE-WORK-STALE] count=3` case (issue #661).
This card does not change them. Discovery adds one `git ls-files` call to each worktree probe before them.
IF either case fails while the machine is loaded, THEN the lane reruns the self-check before it treats the failure as its own defect.
If either failure repeats, the lane follows the base-comparison procedure in Selftest before merge. Repetition alone does not establish a candidate defect.

## Mutants (hygiene)

| Mutant | Case that must fail |
|---|---|
| M1 `git status` drops the submodule options | A1, A2 and A3 cases |
| M2 a discovery error is swallowed instead of propagated | A4 case |
| M3 only the first listed submodule gives options | A1, A2 and A3 cases |

Guard sweep: the change adds two guards, the submodule options on `git status` and the error path of the discovery. M1, M2 and M3 are their loosened forms.
The `$script:LiveWorkNoFilter` test, the `--config-env` filter and `Select-Object -Unique` change no case. Without them, `git status` gets the same drivers turned off.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. aidlc and `check-cards.ps1` compute tier S for this card.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
The run is not part of `dod_command`, because it takes 20 to 35 minutes here.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. List any ignored timing or temporary-path differences.
Do not exempt a whole gate because one check already fails on base. Record the checks skipped after a failure as unverified.
Any other failure stops the card for an owner ruling.
After an R3 repair that changes `scripts/live-work.ps1` or the hook, run the full selftest again before the next R3.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `[LIVE-WORK-SELF-CHECK-PASS]`, `[SELFTEST-ONLY-PASS] gates=1,7,10` and `[DOD-PASS]`.

## Attempt evidence
Prototype of 2026-12-21 in a scratch worktree on origin/master 9178c5e0 plus the prototypes of T0-LIVE-WORK-CARD-FALLBACK, T0-LIVE-WORK-NO-LAZY-FETCH and T0-LIVE-WORK-SUBMODULE-DISCOVERY. Windows 11, git 2.56.1, PowerShell 7.6.
- RED, self-check part only: exit 1, `[LIVE-WORK-SELF-CHECK-FAIL] 4 of 194 cases failed`. Only the A1, A2, A3 and A4 cases fail.
- A drafter fixture of the same shape showed the cause. On base, the drivers of `m 2` ran in the summary, `-TaskId` and the hook.
- There, the required process filter also made `git status` exit 128: the summary printed `[LIVE-WORK-UNKNOWN]`, `-TaskId` exited 2 and the hook did not ask.
- GREEN: exit 0, `[LIVE-WORK-SELF-CHECK-PASS] 194 cases`.
- DoD: exit 0 in 652 s, `[LIVE-WORK-SELF-CHECK-PASS] 194 cases`, `[SELFTEST-ONLY-PASS] gates=1,7,10` and `[DOD-PASS]`.
- DoD on base: exit 1 at once, `[DOD-FAIL] no self-check case for the summary and a nested submodule`.
- Mutants: each of M1 to M3 exits 1, and exactly the cases the table names fail. The unchanged copy M0 passes 194 cases.

Card run of 2026-12-23, base f0090b49. RED commit 18959820, GREEN commit b6838d2b. Each self-check below ran on a scratch copy of the named commit.

| Item | Proof | Result |
|---|---|---|
| A1 | `live-work.ps1 -SelfCheck` on b6838d2b, summary case | pass |
| A2 | `live-work.ps1 -SelfCheck` on b6838d2b, overlap case | pass |
| A3 | `live-work.ps1 -SelfCheck` on b6838d2b, hook case | pass |
| A4 | `live-work.ps1 -SelfCheck` on b6838d2b, library deadline case | pass |
| A5 | `live-work.ps1 -SelfCheck` on b6838d2b | exit 0, `[LIVE-WORK-SELF-CHECK-PASS] 194 cases` |
| A6 | `live-work.ps1 -SelfCheck` on 18959820 | exit 1, `[LIVE-WORK-SELF-CHECK-FAIL] 4 of 194 cases failed`: A1, A2, A3 and A4 |
| A7 | The `.SYNOPSIS` and the hook's header in the diff | both statements of R4 are present |
| A8 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on b6838d2b | run 1 exit 1 (gate 15), run 2 exit 0, `selftest: PASS`; see A8 detail |

A6 failing lines:
- `LIVE-WORK-FAIL: summary: no filter driver that only a nested submodule configures runs, and the superproject still lists the submodule as uncommitted`
- `LIVE-WORK-FAIL: overlap: no filter driver that only a nested submodule configures runs, and the changed submodule still overlaps`
- `LIVE-WORK-FAIL: hook: no filter driver that only a nested submodule configures runs (the superproject still asks)`
- `LIVE-WORK-FAIL: library: a deadline that passes during submodule discovery fails git status before it runs`

Mutants on copies of b6838d2b: M1, M2 and M3 each exit 1, and exactly the cases the table names fail. The unchanged copy M0 passes 194 cases.

A8 detail, both runs on b6838d2b. The commit after it changes only this card file.
- Run 1, 2026-12-22 20:41:43Z to 21:08:45Z: exit 1. Four of five shards passed. Gate 15 failed after 434.4 s with one failure line: `15b' setup: required-review worktree was not created (exit 1).`
- The cause of the run 1 failure is not known. The selftest discards the output of the failing start call. That call runs `live-work.ps1`, which this card changes, so the change is not fully excluded.
- Run 1 lacks 29 result lines of gate 15 that a passing run has: the line of 15b' and those of 17 later checks (15c, 15d, 15d4, 15g(T68), 15g4, 15g9, 15h1 to 15h5, 15lw, 15m, 15w1 to 15w4).
- Comparison, three runs of `selftest.ps1 -Only 15` started together: b6838d2b gave exit 0, `[GATE-RESULT] 15 PASS 1172.3s`. The runs on base f0090b49, and on a copy of b6838d2b that kept the start output, passed the 15b' start call. The lane then stopped both, so they have no gate result.
- The 15b' start call in a rebuilt fixture, outside the selftest, passed 9 of 9 times on b6838d2b and 9 of 9 times on f0090b49. The base did not reproduce the failure.
- Ruling D9, by a fresh agent under the owner's delegation of 2026-12-22: the failure is not accepted as unrelated. One more full run on b6838d2b must be green, with no third run.
- Run 2, 2026-12-22 22:24:43Z to 22:53:01Z (1698 s): exit 0, `selftest: PASS`, all five shards exit 0, and the 15b' line passed.
- Follow-up issue: #723.

## PR summary

### What
The live-work probe and the dirty-worktree hook keep a submodule's own filter drivers from running in `git status`.

### Why / Intent
Issue #571: the child `git status` of a submodule ran a filter driver that only that submodule configures.

### How / Behaviour
`git status` gets the driver options of each populated submodule, nested ones included. A submodule's change still counts.

### System impact
`scripts/live-work.ps1` and the hook's header. Each worktree probe runs one more git call, and three more per populated submodule.

### Security
The probe and the hook no longer run a filter program that a submodule's configuration defines.

### Tests and review
Four new self-check cases on a nested-submodule fixture. R3 reviews the diff. The full local selftest ran twice on b6838d2b:

- Run 1, 2026-12-22 20:41:43Z to 21:08:45Z: exit 1. Four of five shards passed. Gate 15 failed after 434.4 s with one failure line: `15b' setup: required-review worktree was not created (exit 1).`
- The cause of the run 1 failure is not known. The selftest discards the output of the failing start call. That call runs `live-work.ps1`, which this card changes, so the change is not fully excluded.
- Run 1 lacks 29 result lines of gate 15 that a passing run has: the line of 15b' and those of 17 later checks (15c, 15d, 15d4, 15g(T68), 15g4, 15g9, 15h1 to 15h5, 15lw, 15m, 15w1 to 15w4).
- Comparison, three runs of `selftest.ps1 -Only 15` started together: b6838d2b gave exit 0, `[GATE-RESULT] 15 PASS 1172.3s`. The runs on base f0090b49, and on a copy of b6838d2b that kept the start output, passed the 15b' start call. The lane then stopped both, so they have no gate result.
- The 15b' start call in a rebuilt fixture, outside the selftest, passed 9 of 9 times on b6838d2b and 9 of 9 times on f0090b49. The base did not reproduce the failure.
- Ruling D9, by a fresh agent under the owner's delegation of 2026-12-22: the failure is not accepted as unrelated. One more full run on b6838d2b must be green, with no third run.
- Run 2, 2026-12-22 22:24:43Z to 22:53:01Z (1698 s): exit 0, `selftest: PASS`, all five shards exit 0, and the 15b' line passed.
- Follow-up issue: #723.

### Risk
Low. One more option list on one git call.
One of two full selftest runs failed once in gate 15 at a step that calls the changed script. The cause is unknown. See Attempt evidence A8.

### Ownership
Card T0-LIVE-WORK-SUBMODULE-FILTERS, issue #571.

### Docs
The probe's `.SYNOPSIS` and the hook's header state the change.
