---
id: T0-LIVE-WORK-SELFCHECK-LOAD
title: The live-work self-check gives its kill case and its [LIVE-WORK-STALE] case time budgets that hold on a loaded machine
status: todo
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

## Attempt evidence
Prototype of 2026-12-21 in a scratch worktree on origin/master c74a6a72 plus the prototypes of the four cards before this one. Windows 11, 16 logical CPUs, git 2.56.1, PowerShell 7.6.11.
- RED: on base the dod_command exits 1 at once with `[DOD-FAIL] the kill case has no 30 s budget`.
- Loaded runs: three consecutive prototype runs passed 194 cases each. They are prototype evidence, not A5. The candidate was uncommitted.
- Their load: a loop of `selftest.ps1 -Only 15`, ten one-thread busy loops at normal priority, and the work of two lanes.
- Under the rules of Loaded runs only run 3 counts as loaded: run window 99.3%, kill case 96.8%, STALE case 95.6% from two samples.
- Runs 1 and 2 had run-window gaps of up to 9.0 s and 7.5 s. All came before the sampler changed to High priority, 239 s into run 2.
- In runs 1 and 2 the case windows held 99.3% to 100.0%, with no gap over 5 s.
- The kill case took 31.6 s, 31.8 s and 31.3 s of its 40 s. The STALE case took 9.1 s, 7.1 s and 2.7 s.
- An earlier sequence, with six busy loops, had no run that counted as loaded. Run 1's STALE case window held 93.6%.
- Its run 2 held 94.9% in the run window and 89.0% in the kill case window, so it was stopped there.
- Base passed 3 of 3 runs at 80% to 98% mean CPU beside an earlier candidate, so the issue's failure did not reproduce there.
- A timing copy at 99.5% CPU showed the margins. Base reached wtB's `git status` at 5.5 s of its 6 s budget.
- The candidate reached it at 7.5 s of 30 s and ended at 35.3 s of 40 s. Base's STALE run started its last git call at 4.7 s of 10 s.
- Pinned load, with eight busy loops and both timing copies on CPUs 0-7: base failed both cases, and the candidate passed both.
- There the six summary runs with the 10 s default ran out of time on base and on the candidate alike.
- Mutants: M1 to M5 each exit 1, and exactly the cases that the table names fail. The unchanged copy M0 passes 194 cases.
- M1's failure line ends `(kill case, budget 30 s, took 45.8 s, started <UTC>)`. M4's ends `(STALE case, budget 120 s, took 2.4 s, started <UTC>)`.
- DoD: exit 0 in 1051 s, with both time lines, `[LIVE-WORK-SELF-CHECK-PASS] 194 cases`, `[SELFTEST-ONLY-PASS] gates=1,7,10` and `[DOD-PASS]`.

Card run of 2026-12-23, base 30713e99, candidate commit 3a4f9806. A later commit changes this card file only. The receipts are under `_local/lanes/T0-LIVE-WORK-SELFCHECK-LOAD/`.

| Item | Proof | Result |
|---|---|---|
| A1 | `live-work.ps1 -SelfCheck` on 3a4f9806, kill case | pass |
| A2 | `live-work.ps1 -SelfCheck` on 3a4f9806, STALE case | pass |
| A3 | `live-work.ps1 -SelfCheck` on 3a4f9806 | exit 0, `[LIVE-WORK-SELF-CHECK-PASS] 194 cases` |
| A4 | the `dod_command` on 30713e99 | exit 1 at once, `[DOD-FAIL] the kill case has no 30 s budget` |
| A5 | three loaded runs in a row on 3a4f9806 | 3 of 3 pass and count as loaded; see A5 detail |
| A6 | M1 to M5 on copies of 3a4f9806 | each exits 1, exactly the cases of the table fail; see A6 detail |
| A7 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 3a4f9806, 2026-12-23T01:49:29Z to 2026-12-23T02:21:57Z | exit 0 in 1948 s, `selftest: PASS`; no gate failed, so no base comparison |

Behavioural RED: in copies of 30713e99 and 3a4f9806, each git call of the two cases started 1200 ms late.
- Base: exit 1, `[LIVE-WORK-SELF-CHECK-FAIL] 2 of 194 cases failed`: the kill case and the STALE case.
- Candidate: exit 0, 194 cases. The kill case took 31.1 s, and the STALE case took 32.2 s of its 120 s.

A5 detail: `scripts/live-work.ps1` has SHA-256 6fc8b537b8e98315c9e34643bb8f6e60344bf7990fbf3e8e1785a208aba62288. Windows cells: mean / minimum / samples / longest gap.

| Run | UTC | Result | Run window | Kill case window | STALE case window |
|---|---|---|---|---|---|
| 1 | 2026-12-23T01:07:46Z to 2026-12-23T01:17:33Z | exit 0, `[LIVE-WORK-SELF-CHECK-PASS] 194 cases` | 99.6% / 88.6% / 292 / 2.1 s | 96.8% / 88.6% / 15 / 2.0 s | 97.3% / 97.3% / 1 / 1.3 s |
| 2 | 2026-12-23T01:18:57Z to 2026-12-23T01:32:20Z | exit 0, `[LIVE-WORK-SELF-CHECK-PASS] 194 cases` | 100.0% / 100.0% / 399 / 2.1 s | 100.0% / 100.0% / 16 / 2.0 s | 100.0% / 100.0% / 2 / 2.0 s |
| 3 | 2026-12-23T01:33:02Z to 2026-12-23T01:49:16Z | exit 0, `[LIVE-WORK-SELF-CHECK-PASS] 194 cases` | 100.0% / 99.9% / 484 / 2.1 s | 100.0% / 99.9% / 16 / 2.0 s | 100.0% / 100.0% / 4 / 2.0 s |

- Time lines, runs 1 to 3: `kill case, budget 30 s, took 31.2 s, started 2026-12-23T01:07:59Z`; `STALE case, budget 120 s, took 2.4 s, started 2026-12-23T01:08:34Z`; `kill case, budget 30 s, took 32.2 s, started 2026-12-23T01:19:44Z`; `STALE case, budget 120 s, took 5.8 s, started 2026-12-23T01:20:25Z`; `kill case, budget 30 s, took 33.5 s, started 2026-12-23T01:33:30Z`; `STALE case, budget 120 s, took 7.3 s, started 2026-12-23T01:34:12Z`.
- 16 logical CPUs. The self-check had no affinity set. Raw samples: `_local/lanes/T0-LIVE-WORK-SELFCHECK-LOAD/cpu-A.csv`, from a sampler at High priority.
- Each load process ran at normal priority on all CPUs, with `pwsh -NoProfile -File _local/lanes/T0-LIVE-WORK-SELFCHECK-LOAD/<script>`. The lane stopped each by pid after its run.
- `g15loop.ps1 -Tree D:/k/lwsl/g15 -Until <UTC> -Out <file>` repeats `selftest.ps1 -Only 15`. `burner.ps1 -StopFile <file> -Until <UTC>` is a one-thread busy loop.
- Load of run 1: `g15loop.ps1` pid 14952; 10 `burner.ps1` pids 2340, 16968, 28448, 23340, 8144, 31704, 28872, 30296, 21388, 31388.
- Load of run 2: `g15loop.ps1` pid 31700; 13 `burner.ps1` pids 30752, 35552, 34812, 15376, 30980, 31548, 30220, 23772, 6500, 33624, 4968, 8584, 24232.
- Load of run 3: `g15loop.ps1` pid 2952; 13 `burner.ps1` pids 31544, 26396, 23264, 28596, 8524, 26448, 18192, 10520, 33352, 31140, 6892, 19924, 35692.
- Other sessions: a claude-mem `bun` embedding host and worker, and `node` test files of another repository at the start of run 2.

A6 detail, the end of each failure line of the A1 or A2 case:
- M1: `(kill case, budget 30 s, took 46.7 s, started 2026-12-23T00:48:47Z)`. M2: `(kill case, budget 30 s, took 31 s, started 2026-12-23T00:48:47Z)`.
- M3: `(kill case, budget 30 s, took 30.9 s, started 2026-12-23T00:56:58Z)`. The missing-directory and partial-clone cases fail too.
- M4: `(STALE case, budget 120 s, took 2.6 s, started 2026-12-23T00:57:34Z)`. M5: `(STALE case, budget 120 s, took 2.6 s, started 2026-12-23T00:57:34Z)`.
- The unchanged copy M0 exits 0 with 194 cases.

## PR summary

### What
The live-work self-check gives its kill case and its `[LIVE-WORK-STALE]` case time budgets that hold on a loaded machine.

### Why / Intent
Issue #661: both cases failed at 100% CPU and passed on a rerun of the same tree.

### How / Behaviour
The kill case uses a 30 s budget and a 40 s bound. The STALE case passes `-BudgetSec 120`. Each prints a time line with its budget, run time and start.

### System impact
The self-check part of `scripts/live-work.ps1` only. A self-check run takes about 24 s longer.

### Security
None. The probe and the hook are unchanged.

### Tests and review
No predicate changes. Three loaded self-check runs in a row passed, and five mutants failed as named.
With each git call 1200 ms late, base failed both cases and the candidate passed. The full local selftest passed on 3a4f9806. R3 reviews the diff.

### Risk
Low. Two test budgets and two time lines.

### Ownership
Card T0-LIVE-WORK-SELFCHECK-LOAD, issue #661.

### Docs
None.
