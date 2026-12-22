---
id: T0-SELFTEST-GIT-DEADLINE
title: The git cases of T37-CIGATE/DEADLINE get a 90 s shared deadline and a 180 s hang, with startup headroom measured under load
status: todo
depends_on: [T0-SELFTEST-API-DEADLINE]
parallelizable_with: []
allow_paths:
  - scripts/selftest.ps1
  - specs/tasks/T0-SELFTEST-GIT-DEADLINE.md
requirements:
  - R1. The git cases of T37-CIGATE/DEADLINE shall run the ship with a 90 s CI deadline, a 12 s delay at the first PR read, and a git mock that hangs 180 s.
  - R2. T37-CIGATE/DEADLINE shall fail a git case whose hang lasted 79 s or more, or that ended 92.5 s or more after the first PR read.
  - R3. T37-CIGATE/DEADLINE shall keep its other git-case assertions: [CI-GATE-TIMEOUT] with a non-zero exit, a hang in the named git call, no completed hang, no live hang process, and no merge attempt.
  - R4. WHEN T37-CIGATE/DEADLINE passes, it shall print the hang seconds and the total seconds of each git case, and the deadline.
forbid:
  - A change to scripts/task.ps1 or another production script
  - A retry or rerun around a failed assertion
  - Removing or loosening an assertion of T37-CIGATE/DEADLINE, other than rescaling the two bounds of R2 with the deadline
  - A change to another check of region 17post
non_goals:
  - "TD134-CIAPIFAIL. Card T0-SELFTEST-API-DEADLINE (issue #663, card 1) changes it."
  - "The 17ib and 17t(t27) temp-file failures. Card T0-SELFTEST-ARTIFACT-DIAGNOSIS (issue #663, card 3) collects their evidence first."
  - "The deadline-slow gh case and the direct containment sub-checks of T37-CIGATE/DEADLINE, and the check-pending case of T37-CIGATE/WORKFLOW-BINDING. They stay as they are."
  - "Closing issue #663. It needs three consecutive full -Parallel runs under load after every repair."
diagnosis:
  root_cause: The git cases gave the CI path 25 s, of which the PR-read delay took 12 s. Under load the gh and git calls after the delay took longer than the 13 s left, so the hang never started.
  same_class: Both git cases run the same path. Loaded runs started the hang 18.9 s to 38.9 s after the first PR read, and the fetch case failed in the lane and in two base runs. This card changes both git cases.
acceptance:
  - "A1 [R1] [R4] The dod_command finds the 180 s git hang and the timed OK line of T37-CIGATE/DEADLINE in scripts/selftest.ps1, and gates 1 and 7 pass (dod)."
  - "A2 RED first: on this card's base the dod_command exits 1 at once with [DOD-FAIL] the git hang of T37-CIGATE/DEADLINE does not outlast a 90 s deadline. Attempt evidence also holds the loaded base failure of Measurements."
  - "A3 [R1] [R2] [R3] [R4] On the candidate commit, T37-CIGATE/DEADLINE prints an OK line with the times of both git cases. It prints it in region 17post, or in the harness run of Mutants when an earlier failure skipped the git cases. A base comparison never excuses a failure of these cases."
  - "A4 [R2] [R3] Each mutant of the section Mutants fails the git cases of T37-CIGATE/DEADLINE with its named message, and the unchanged copy passes. Attempt evidence records each result line."
  - "A5 The full local selftest completed on the candidate commit. Every failure of a check this card does not change meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: pwsh -NoProfile -Command "if (-not (Select-String -LiteralPath scripts/selftest.ps1 -SimpleMatch -Quiet -Pattern ('Start-Sleep -Seconds 180   ' + [char]35 + ' outlasts the 90 s shared deadline'))) { Write-Host '[DOD-FAIL] the git hang of T37-CIGATE/DEADLINE does not outlast a 90 s deadline'; exit 1 }; if (-not (Select-String -LiteralPath scripts/selftest.ps1 -SimpleMatch -Quiet -Pattern 'T37-CIGATE/DEADLINE OK (')) { Write-Host '[DOD-FAIL] the T37-CIGATE/DEADLINE OK line prints no git times'; exit 1 }; exit 0" && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7 && echo [DOD-PASS]
dod_exit: 0
dod_assert: Gates 1 and 7 print [SELFTEST-ONLY-PASS] gates=1,7, and the command prints [DOD-PASS]. On base it exits 1 at once with [DOD-FAIL] the git hang of T37-CIGATE/DEADLINE does not outlast a 90 s deadline.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants of scripts/task.ps1, one at a time in a scratch worktree, run through only the git cases of T37-CIGATE/DEADLINE as the section Mutants says. Each must fail with its named message. The unchanged copy must pass, and the file is restored byte for byte.
doc_sync: None after merge.
---

# T0-SELFTEST-GIT-DEADLINE

## Deliverable
The git cases of T37-CIGATE/DEADLINE reach both hanging git calls under machine load (issue #663, card 2 of 3).
They get a 90 s shared deadline and a 180 s hang. The 12 s delay stays.
The two time bounds keep their form: deadline minus delay plus 1 s, and deadline plus 2.5 s.
The OK line prints the measured times.

## Why
Issue #663: the full `selftest.ps1 -Parallel` failed `T37-CIGATE/DEADLINE: git-fetch-hang ... started=, completed=False, hangSec=999, allSec=22.1` on lane T0-BROWSER-SKILL-ROUTES.
`started=` means the hanging git call never ran. It does not show an escaped process.
The git cases run `$ciShip ... '25' '' '12000'` (`scripts/selftest.ps1:17022` on 57454115): a 25 s deadline and a 12 s delay at the first PR read.
After the delay, the gh calls and the git calls before the hang must start inside the 13 s left. Each call starts a pwsh process.
The mock git hang sleeps 25 s (`selftest.ps1:16975`), as long as the whole deadline.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides (#663, card 2 of 3).
Change only the selftest harness and this card.
Rebalance the delay, the deadline and the hang from loaded-run measurements.
Keep the bounds that tell one shared deadline from a fresh timeout per git call.
Both fetch and rev-parse must start, end, leave no live process and reach no merge.
Card 1, T0-SELFTEST-API-DEADLINE, comes first. Card 3 diagnoses 17ib and t27.

## How
- `$gitBudget = 90; $gitDelaySec = 12` name the deadline and the delay. `$ciShip` gets them as before.
- The hang bound is `$gitBudget - $gitDelaySec + 1` (79 s, was 14). The total bound is `$gitBudget + 2.5` (92.5 s, was 27.5).
- The mock git hang sleeps 180 s, twice the deadline.
- The OK line prints, for each git case, `hang <s>s, all <s>s` and the deadline.
- Why the delay stays 12 s: under a fresh timeout per git call, the total is at least the deadline plus the delay. 12 s against the 2.5 s slack leaves 9.5 s between pass and fail.

## Measurements
Runs of 2026-12-21 NZDT beside two AIDLC lanes and other drafters. "Start" is the time from the first PR read to the hang.
- Base 57454115, harness with timing records, deadline 25 s: the fetch hang started at 20.6 s and passed with hang 3.7 s, all 24.27 s.
- In the same run the rev-parse case failed: the final PR read timed out 25.0 s after the deadline started, so `started=` and `hangSec=999`.
- Base, `-Only 17post` five times at 90.8% to 99.5% mean CPU: four runs failed `git-fetch-hang ... started=` with allSec 24.2 to 25.
- Base, harness, deadline 90 s for timing only, 90% mean CPU: fetch start 23.2 s, rev-parse start 18.9 s.
- A 60 s prototype, harness at about 90% CPU: fetch start 22.4 s, rev-parse start 21.3 s.
- The 60 s prototype, `-Only 17post` at 92.8% mean CPU: fetch start 23.8 s, rev-parse start 38.9 s.
- One gh call took 0.5 to 7.3 s in the timed base runs. The gh calls after the delay took 8.4 to 12 s in one of them.
- The slowest start was 38.9 s. The 90 s deadline is 2.3 times that. A 60 s deadline left 21 s, so the card does not use it.
- In the timed base runs the ship ended 0.2 to 0.7 s after the deadline expired.
Load-proof runs of the 90 s candidate: section Attempt evidence.

## Overlap with other cards
- This card depends on T0-SELFTEST-API-DEADLINE. The #663 solution orders that card first, and this prototype was built on it.
- Its hunks also apply to 57454115 without card 1. The dependency fixes the order, not a conflict.
- Without card 1, the old TD134-CIAPIFAIL can fail under load in the full selftest of A5. It runs after this check.
- T1-SELFTEST-DOC-SEMANTICS and T1-SELFTEST-REVIEW-CONSUMERS (#604, todo) change gates 14a, 14b, 15s, 17z and a new 14r of `scripts/selftest.ps1`.
- Their prototypes change lines 67 to 15060 of base 57454115. This card changes lines 16973 to 17045.
- Both of their prototypes apply together with cards 1 and 2 to 57454115 without a conflict. So this card does not depend on them.
- T0-R3-DIFF-BUDGET-R3-CLOSURE (todo, held) also lists `scripts/selftest.ps1`. This card does not depend on it.
- Codex round 2 of this draft asks for a follow-up card before card 1. It would cover WORKFLOW-BINDING `nomerge-green` and `check-pending`, and deadline-slow.
- This card follows card 1, so it follows that card too.

## Size estimate
The prototype on card 1 (57454115 plus 34 lines) changes 12 lines of `scripts/selftest.ps1`: 8 added and 4 deleted.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 204 s here: gate 1 took 153 s and gate 7 46 s.
The 60 s prototype's DoD took 409 s under heavier load. Both ran beside two AIDLC lanes, a mutant run and two loaded 17post runs.
Region 17post took 15 to 45 minutes in the loaded runs here, so A3 and A5 run outside the DoD.

## Mutants (hygiene)
A mutant of `task.ps1` can fail an earlier check of 17post first, and `if (-not $fail)` then skips the check under test.
So each mutant runs only the git cases, through `_local/orch-2026-12-19/issue-663/h663.ps1` of the main checkout.
That harness extracts the T37 fixture setup and the integration part of T37-CIGATE/DEADLINE verbatim. The deadline-slow case runs first.
Its OK line prints the times of both git cases.
Run: `pwsh -NoProfile -File <h663.ps1> -Src <scratch>/scripts/selftest.ps1 -Root <scratch> -Cases git`.

| Mutant | Message that must appear |
|---|---|
| B0 unchanged `task.ps1` | `[H663-PASS]` |
| B1 each git call gets a fresh `SCAFFOLD_CI_TIMEOUT_SEC` deadline | `git-fetch-hang 未被统一 deadline 收口`, with hangSec and allSec over their bounds |
| B2 a timed-out call returns at once, and the job object no longer kills its process | `git-fetch-hang 未被统一 deadline 收口（exit=1, tag=[CI-GATE-TIMEOUT], started=git-fetch-hang`, with `alive=True` |
| B3 a `git fetch` timeout passes the CI gate | `git-fetch-hang 未被统一 deadline 收口（exit=0` |
| B4 the base refresh never runs `git fetch` | `git-fetch-hang 未被统一 deadline 收口（exit=0, tag=..., started=,` |
| B5 a `git fetch` timeout calls `gh pr merge` before it throws | `git-fetch-hang 未被统一 deadline 收口`, with `merge=True` |
| B6 git calls get a 1800 s deadline | `git-fetch-hang 未被统一 deadline 收口`, with `completed=True` |
| B7 the base refresh never runs `git rev-parse` | `git-revparse-hang 未被统一 deadline 收口（exit=0, tag=..., started=,` |

Guard sweep: B1 breaks the shared deadline, B2 the kill, B3 the non-zero exit requirement, B5 the no-merge rule, B4 and B7 the start of each hang, and B6 the hang's end.
`mutants.json` in the same folder holds the exact edit of each mutant.
B2 leaves a process behind. The check stops it by PID. Track the descendants of each harness run, and stop any left after it by PID.
IF the deadline-slow case fails in a mutant run, THEN the git cases did not run, and the run shows nothing about the mutant.
Record that run with its message, and run the mutant again. Two such runs in a row stop the lane before ship.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. `scripts/` is meta-layer.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit, with the PowerShell tool (L17).
The run is not part of `dod_command`: it can take longer than 30 minutes under load, and aidlc stops a DoD after 9 minutes.
T37-CIGATE/DEADLINE must print its OK line. A failure of its git cases stops the card, whatever base shows.
IF an earlier failure in 17post skips T37-CIGATE/DEADLINE, THEN run only its git cases on the candidate with the harness of Mutants, and record the result.
A failure of the deadline-slow case or a direct containment sub-check is a check this card does not change.
IF the deadline-slow case fails, THEN the git cases do not run (`if (-not $dlProblem)`). Run them with the harness of Mutants, as for a skipped check.
IF the git cases do not run in the harness run either, THEN the lane stops before ship and reports.
For a failure in a check this card does not change, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. List any ignored timing or temporary-path differences.
Do not exempt a whole gate because one check already fails on base. Record the checks skipped after a failure as unverified.
Any other failure stops the card for an owner ruling.
After an R3 repair that changes `scripts/selftest.ps1`, run the full selftest again before the next R3.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `[SELFTEST-ONLY-PASS] gates=1,7` and `[DOD-PASS]`.

## Attempt evidence
Prototype of 2026-12-21 in scratch worktrees: 7a0f1f35 on card 1's prototype b04b0fde, on master 57454115. Windows 11, PowerShell 7.6.
Records: `_local/orch-2026-12-19/issue-663/`. The records of the 60 s prototype f1d9685f carry the suffix `-v1-60s`.
- RED: on base and on card 1 the dod_command exits 1 at once with `[DOD-FAIL] the git hang of T37-CIGATE/DEADLINE does not outlast a 90 s deadline`.
- Loaded base: the failures of Measurements.
- GREEN: B0 passed with `git-fetch-hang hang 70.6s, all 89.7s; git-revparse-hang hang 68.3s, all 90.1s`.
- DoD: exit 0 in 204 s, `[SELFTEST-ONLY-PASS] gates=1,7` and `[DOD-PASS]`.
- Mutants B1 to B7 each exit 1 with the named message. B0 passes. Each restored `task.ps1` matched its HEAD blob, and no process was left.
- B1 printed `hangSec=89.1, allSec=118.6`, over the 79 s and 92.5 s bounds. B3, B4 and B7 printed `exit=0, tag=[CI-GATE-PASS]`.
- B5 printed `hangSec=69.9, allSec=90.1, merge=True`. B6 printed `exit=0, ... completed=True, hangSec=187, allSec=208.1`.
- B2 run 1 failed in deadline-slow first (`legs=checks|..., ciSec=12.7`). Run 2 printed `completed=False, alive=True, hangSec=63.7, allSec=89.2`.
- Final candidate 7a0f1f35, `-Only 17post` three times in a row at 97.0%, 94.5% and 99.9% mean CPU. Five base runs recorded 90.8% to 99.5% mean CPU.
- Runs 1 and 2 printed `git-fetch-hang hang 60.1s, all 89s; git-revparse-hang hang 59s, all 89.8s` and `hang 66.3s, all 87.8s; ... hang 64.7s, all 89.6s`.
- Runs 1 and 2 then failed T37-CIGATE/WORKFLOW-BINDING, a check this card does not change: `nomerge-green` git fetch timeout, and `check-pending` at 72.17 s.
- Run 3 failed the deadline-slow case first (`legs=checks|..., ciSec=13.7`), so the git cases did not run.
- lp-base runs 1 and 2 overlapped the 60 s prototype. lp-base run 3 overlapped both prototype versions. Both lp-base2 runs overlapped the final candidate.
- Base failed `git-fetch-hang ... started=` in four of the five runs. lp-base run 3 passed region 17post; the other four runs failed.
- The prototype did not run the full `-Parallel` selftest. A5 runs it.

Lane run of 2026-12-22 UTC: candidate 50c629e0 on base a6900a51, beside other lanes. Records: `_local/lanes/T0-SELFTEST-GIT-DEADLINE/`.
The OK line says `deadline 90s`, not the prototype's `budget 90s`. The git-case text is the same on 57454115 and a6900a51.

| Item | Proof | Result |
|---|---|---|
| A1 | dod_command on 50c629e0 (`dod-1.txt`) | exit 0 in 159.8 s, `[SELFTEST-ONLY-PASS] gates=1,7`, `[DOD-PASS]` |
| A2 | dod_command on a6900a51 (`red-dod.txt`); loaded base runs of Measurements | exit 1 in 0.7 s with the named `[DOD-FAIL]`; four base runs failed `git-fetch-hang ... started=, hangSec=999` |
| A3 | region 17post of the full run (`full1.txt`) | `T37-CIGATE/DEADLINE OK (git-fetch-hang hang 70.9s, all 89.5s; git-revparse-hang hang 69s, all 89.6s, deadline 90s)` |
| A4 | `mut.ps1` B0 to B7 on 50c629e0 (`mut1.txt`) | each as named; no process left; `task.ps1` restored to its blob |
| A5 | `selftest.ps1 -Parallel` on 50c629e0 (`full1.txt`) | 05:55:19Z to 06:17:49Z, exit 0, `selftest: PASS`; all five shards `failed=none` |

- A4: B0 `[H663-PASS]`, hang 73.5 s and 72.8 s, all 89.7 s and 89.5 s. B1 `hangSec=89.9, allSec=105.9`.
- A4: B2 `exit=1, tag=[CI-GATE-TIMEOUT]`, `alive=True`. B3 and B4 `exit=0, tag=[CI-GATE-PASS]`; B4 `started=`.
- A4: B5 `merge=True`. B6 `completed=True, hangSec=180.6`. B7 `git-revparse-hang ... exit=0, ... started=`.
- The harness on a6900a51 passed the old git cases once at 05:27Z. Base fails under heavier load only; Measurements holds those runs.
- A5 needed no base comparison: no check failed.
- Guard sweep: the rescaled bounds are 79 s and 92.5 s. B1 exceeds each one alone (89.9 s, 105.9 s).
- So B1 still fails with either bound loosened; by its times it would pass with both loosened (inferred, not run). No card mutant fails the 79 s bound alone.

## PR summary

### What
The git cases of T37-CIGATE/DEADLINE get a 90 s shared deadline and a 180 s hang, and the check prints their times.

### Why / Intent
Issue #663: under load the 25 s deadline expired before the hanging git call started, so the check failed with `started=`.

### How / Behaviour
The deadline and the delay are named. The two bounds keep their form, the hang outlasts the deadline, and the OK line reports the times.

### System impact
`scripts/selftest.ps1` only. `task.ps1` and every other check stay as they are.

### Security
Test fixture only. It writes in temporary directories and stops only the PID its own mock recorded.

### Tests and review
Gates 1 and 7 in the DoD, region 17post under load, seven `task.ps1` mutants and one unchanged control, and the full local selftest before merge. R3 reviews the diff.

### Risk
Low. Each git case waits about 65 s longer, so the check takes about 130 s more.

### Ownership
Card T0-SELFTEST-GIT-DEADLINE, issue #663, card 2 of 3.

### Docs
None.
