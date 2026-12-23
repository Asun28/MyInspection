---
id: T0-LIVE-WORK-SELFCHECK-LOAD
title: The live-work self-check gives its kill case and its [LIVE-WORK-STALE] case time budgets that hold on a loaded machine
status: merged
depends_on: [T0-LIVE-WORK-SUBMODULE-FILTERS]
parallelizable_with: []
allow_paths:
  - scripts/live-work.ps1
  - specs/tasks/T0-LIVE-WORK-SELFCHECK-LOAD.md
plan_ref: plans/live-work-selfcheck-load.md
requirements:
  - R1. WHEN the self-check runs its kill case, it shall pass a budget of 30 s to -BudgetSec and require the run to end within that budget plus 10 s.
  - R2. WHEN the self-check runs its [LIVE-WORK-STALE] count=3 case, it shall pass -BudgetSec 120 to the summary.
  - R3. WHEN the self-check runs the kill case or the [LIVE-WORK-STALE] case, it shall print one [LIVE-WORK-SELF-CHECK-TIME] line with the case, its budget, its run time and its start, and a failure line of the case shall carry the same.
  - R4. The kill case shall keep wtB's git status blocked until the probe kills it, and shall still require exit 0, exactly one [LIVE-WORK-UNKNOWN] line for that killed status and no [LIVE-WORK-NONE].
  - R5. The [LIVE-WORK-STALE] case shall still require no [LIVE-WORK] line and exactly one [LIVE-WORK-STALE] count=3 line.
forbid:
  - Changing the probe's default budgets, its deadline or how it kills a git call
  - Changing the dirty-worktree hook or its 10 s deadline
  - Removing or loosening a predicate of a self-check case
  - Adding a retry to a self-check case or to the self-check
non_goals:
  - "The six other summary runs of the self-check that take the 10 s default budget. Issue 661 names only the two cases of this card."
  - "The hook's 10 s deadline and its self-check case."
diagnosis:
  root_cause: The kill case gives the git calls before wtB's blocked git status 6 s. The STALE case gives four worktree probes the 10 s default. On a loaded machine those calls can outlast the budget.
  same_class: Six other summary runs of the self-check take the 10 s default for three or four worktrees. They stay as they are (non_goals, and the Risks of the plan).
acceptance:
  - "A1 [R1] [R4] The self-check case 'summary: a git status a slow attributes file holds past -BudgetSec is killed at the deadline and reported [LIVE-WORK-UNKNOWN], no [LIVE-WORK-NONE] follows, and the run ends within the budget plus 10 s' passes (dod)."
  - "A2 [R2] [R5] The self-check case 'summary: work older than -SinceHours collapses into one [LIVE-WORK-STALE] line' passes (dod)."
  - "A3 Every other self-check case passes (dod)."
  - "A4 [R1] [R2] RED first: on this card's base the dod_command exits 1 at once with [DOD-FAIL] the kill case has no 30 s budget. Attempt evidence holds the line."
  - "A5 [R1] [R2] [R3] Three consecutive complete self-check runs pass on one candidate commit, and each counts as loaded by the section Loaded runs. Attempt evidence records what that section lists."
  - "A6 [R3] [R4] [R5] Each mutant of the section Mutants fails the case that the table names. Each failure line of the A1 or A2 case carries the details of R3. Attempt evidence holds the lines."
  - "A7 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: pwsh -NoProfile -Command "if (-not (Select-String -LiteralPath scripts/live-work.ps1 -SimpleMatch -Quiet -Pattern 'slowBudget = 30;')) { Write-Host '[DOD-FAIL] the kill case has no 30 s budget'; exit 1 }; if (-not (Select-String -LiteralPath scripts/live-work.ps1 -Quiet -Pattern 'SinceHours.{1,6}0.{1,6}BudgetSec.{1,6}120')) { Write-Host '[DOD-FAIL] the STALE case has no -BudgetSec 120'; exit 1 }; exit 0" && pwsh -NoProfile -File scripts/live-work.ps1 -SelfCheck && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7,10 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The self-check prints [LIVE-WORK-SELF-CHECK-PASS], gates 1, 7 and 10 print [SELFTEST-ONLY-PASS] gates=1,7,10, and the command prints [DOD-PASS]. On base it exits 1 at once with [DOD-FAIL] the kill case has no 30 s budget.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in scratch copies outside the repository, one mutant per copy, as the section Mutants lists. Each must make a named self-check case fail, and an unchanged copy must pass.
doc_sync: None after merge.
---

# T0-LIVE-WORK-SELFCHECK-LOAD

## Deliverable
The kill case and the `[LIVE-WORK-STALE] count=3` case of the live-work self-check pass on a loaded machine, and both keep every predicate (issue #661).
Changed: the budgets and comments of the two cases, and the self-check helper `Check`, which prints their time line.

## Why
On integrated master 6b21a806 the self-check failed these two cases at 100% CPU. A rerun of the same `scripts/` tree passed all 180 cases.
The kill case runs the summary with `-BudgetSec 6` (`scripts/live-work.ps1:280` on c74a6a72). The git calls before wtB's blocked `git status` share those 6 s.
The STALE case passes no budget (`:296`), so its four worktree probes share the 10 s default (`:429`).
T0-LIVE-WORK-SUBMODULE-DISCOVERY adds one `git ls-files` call to each worktree probe.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides. The plan `plans/live-work-selfcheck-load.md` records it.
The kill case's invocation and its elapsed bound both use the fixed budget of 30 s, so the allowance after the deadline stays 10 s.
The STALE case passes `-BudgetSec 120`, the default of `-TaskId`.

## What each case still proves
- Kill case: wtB's `git status` reads a named pipe (a FIFO elsewhere) that no one writes, so it never ends by itself.
- The case passes only if the probe kills that call at the deadline and prints exactly one `[LIVE-WORK-UNKNOWN]` line for it. It also needs exit 0, no `[LIVE-WORK-NONE]` and an end within the budget plus 10 s.
- The 10 s still covers the pwsh start-up and the work after the kill.
- STALE case: with `-SinceHours 0`, the three worktrees that hold work collapse into one `[LIVE-WORK-STALE] count=3` line, and no `[LIVE-WORK]` line is printed.
- A worktree whose probe fails is `[LIVE-WORK-UNKNOWN]` and not stale, so the count drops and the case fails.
- Neither case checks the 10 s default of the summary. The six other summary runs still take it.

## How
- `Check` takes an optional third argument, the detail. It prints `[LIVE-WORK-SELF-CHECK-TIME] <detail>`, and a failure line appends the detail in parentheses.
- The kill case sets `$slowBudget = 30`, passes it to `-BudgetSec` and bounds `$slowSec` by `$slowBudget + 10`.
- The STALE case restarts the same stopwatch and passes `-BudgetSec 120`.
- Each detail reads `<case>, budget <b> s, took <t> s, started <UTC start in ISO 8601>`.
- The comment above each case names issue 661 and says why the case sets its budget.

## Size estimate
The prototype changes 15 lines of `scripts/live-work.ps1`: 9 added and 6 deleted.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Loaded runs
A5 runs `pwsh -NoProfile -File scripts/live-work.ps1 -SelfCheck` three times in a row, from the card worktree on one candidate commit.
- Load: processes that the lane starts at normal priority, beside the work of other sessions.
- The prototype used a loop of `scripts/selftest.ps1 -Only 15` from a scratch checkout and ten one-thread busy loops. Six were not enough.
- Sampling: `Get-Counter '\Processor(_Total)\% Processor Time' -SampleInterval 2`, one UTC time per sample, from before the first run to after the last.
- The sampler runs at High priority from before the first run. At normal priority the load delayed its samples by up to 9 s here.
- Keep the raw samples in a file under `_local/`, and name that file in Attempt evidence. The card PR does not carry them.
- A run's window spans its start to its end. A case window starts at the `started` time of the case's time line and lasts `took` seconds.
- A run counts as loaded when the mean sample is 95% or more in each of its three windows.
- A window does not count if it holds no sample, or if more than 5 s pass without a sample, window edges included.
- Record for each run: the commit, the SHA-256 of `scripts/live-work.ps1`, the UTC start and end, the exit code and the result line.
- Record also both time lines, and the mean, minimum, sample count and longest gap of the three windows.
- Record the logical CPU count, and the affinity of the self-check if the lane sets one.
- Record each load process: its command and arguments, its pid, its priority and its affinity. Name the load processes of other sessions where known.
- A failed run breaks the sequence. Keep its receipt and its `LIVE-WORK-FAIL` lines, and start a new sequence of three.
- A run that passes but does not count as loaded also breaks the sequence. It is not a failure.
- IF a run fails in a second sequence, THEN the lane stops before ship and reports for an owner ruling.
- No retry may turn a failed run into a pass. The base comparison of the section Selftest before merge does not apply to A5.
- After the runs, stop each load process by pid and record that.

## DoD time
The prototype's DoD took 949 s to 1051 s here, beside two lanes and three mutant runs. The 30 s budget adds about 24 s to each self-check run.
Gate 15 is left out of the DoD. The full selftest of A7 runs it.

## Mutants (hygiene)

| Mutant | Case that must fail |
|---|---|
| M1 the probe kills a git call 15 s after the deadline | A1 case (the elapsed bound) |
| M2 a git call killed at the deadline returns empty output | A1 case |
| M3 `[LIVE-WORK-NONE]` ignores a worktree whose probe failed | A1 case, and the missing-directory and partial-clone cases |
| M4 the summary lists a stale worktree as held | A2 case |
| M5 the summary prints no `[LIVE-WORK-STALE]` line | A2 case |

Guard sweep: the change adds no guard. M1 to M5 loosen the probe behaviour that the two cases guard.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. aidlc computes tier S for this card; `check-cards.ps1` computes tier 1.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
The run is not part of `dod_command`, because it takes 20 to 35 minutes here.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. List any ignored timing or temporary-path differences.
Do not exempt a whole gate because one check already fails on base. Record the checks skipped after a failure as unverified.
Any other failure stops the card for an owner ruling.
After an R3 repair that changes `scripts/live-work.ps1`, run the full selftest again before the next R3.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `[LIVE-WORK-SELF-CHECK-PASS]`, `[SELFTEST-ONLY-PASS] gates=1,7,10` and `[DOD-PASS]`.
