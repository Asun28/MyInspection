---
id: T0-SELFTEST-API-DEADLINE
title: TD134-CIAPIFAIL times the check-runs call to the end of ship and gives the hang case a 30 s deadline, with startup headroom measured under load
status: todo
depends_on: [T0-SELFTEST-WORKFLOW-DEADLINE]
parallelizable_with: []
allow_paths:
  - scripts/selftest.ps1
  - specs/tasks/T0-SELFTEST-API-DEADLINE.md
requirements:
  - R1. The TD134-CIAPIFAIL hang case shall run the ship with a 30 s CI deadline against a check-runs mock that sleeps 360 s.
  - R2. TD134-CIAPIFAIL shall fail a case whose time from the mock check-runs entry to the end of ship exceeds 30 s for malformed or 39 s for hang.
  - R3. IF the ship of a TD134-CIAPIFAIL case still runs after 300 s, THEN the check shall stop the job and fail the case.
  - R4. IF the hanging check-runs process is alive after the ship returns, or the hang completed, THEN TD134-CIAPIFAIL shall stop the process and fail the hang case.
  - R5. TD134-CIAPIFAIL shall keep its other assertions: a non-zero exit, a consumed check-runs endpoint, no merge attempt, and the API or timeout reason of each case.
  - R6. WHEN TD134-CIAPIFAIL passes, it shall print, for each case, the seconds from the check-runs entry to the end of ship and the seconds of the whole ship.
forbid:
  - A change to scripts/task.ps1 or another production script
  - A retry or rerun around a failed assertion
  - Removing or loosening an assertion other than the whole-ship bound that R2 replaces
  - A change to another check of region 17post
non_goals:
  - "The git cases of T37-CIGATE/DEADLINE. Card T0-SELFTEST-GIT-DEADLINE (issue #663, card 2) changes them."
  - "The 17ib and 17t(t27) temp-file failures. Card T0-SELFTEST-ARTIFACT-DIAGNOSIS (issue #663, card 3) collects their evidence first."
  - "Other wall-time bounds of 17post: the check-pending case of T37-CIGATE/WORKFLOW-BINDING (55 s, L386) and the deadline-slow case of T37-CIGATE/DEADLINE. They stay as they are."
  - "Closing issue #663. It needs three consecutive full -Parallel runs under load after every repair."
diagnosis:
  root_cause: The hang case gave the whole CI path 3 s, and two pwsh launches took up to 8.8 s under load before the check-runs mock ran. The 60 s case bound and the 90 s watchdog also timed fixture and ship startup.
  same_class: The malformed case shares the 60 s whole-ship bound and the 90 s watchdog. L386 records it at 60.19 s, and T0-SCRIPTS-ORPHAN-CLEANUP records it past 90 s. This card changes both cases.
acceptance:
  - "A1 [R1] [R2] [R3] [R4] The dod_command finds the 30 s hang case, the entry-to-end bound, the live-process check and the 300 s watchdog in scripts/selftest.ps1, and gates 1 and 7 pass (dod)."
  - "A2 RED first: on this card's base the dod_command exits 1 at once with [DOD-FAIL] TD134-CIAPIFAIL has no bound from the check-runs call to the end of ship. Attempt evidence also holds the loaded base failures of Measurements."
  - "A3 [R1] [R2] [R5] [R6] On the candidate commit, TD134-CIAPIFAIL prints its OK line with both settle times. It prints it in region 17post, or in the harness run of Mutants when an earlier 17post failure skipped it. A base comparison never excuses a failure of this check."
  - "A4 [R3] [R4] [R5] Each mutant of the section Mutants fails TD134-CIAPIFAIL with its named message, and the unchanged copy passes. Attempt evidence records each result line."
  - "A5 The full local selftest completed on the candidate commit. Every failure of a check this card does not change meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: pwsh -NoProfile -Command "if (-not (Select-String -LiteralPath scripts/selftest.ps1 -SimpleMatch -Quiet -Pattern 'from the check-runs call to the end of ship')) { Write-Host '[DOD-FAIL] TD134-CIAPIFAIL has no bound from the check-runs call to the end of ship'; exit 1 }; if (-not (Select-String -LiteralPath scripts/selftest.ps1 -SimpleMatch -Quiet -Pattern 'Mode = ''apihang''; Timeout = ''30''; Max = 39')) { Write-Host '[DOD-FAIL] the TD134-CIAPIFAIL hang case has no 30 s deadline'; exit 1 }; if (-not (Select-String -LiteralPath scripts/selftest.ps1 -SimpleMatch -Quiet -Pattern 'did not stop the real hanging endpoint (completed=')) { Write-Host '[DOD-FAIL] no live-process check for the hanging check-runs endpoint'; exit 1 }; if (-not (Select-String -LiteralPath scripts/selftest.ps1 -SimpleMatch -Quiet -Pattern 'ship still running after 300s')) { Write-Host '[DOD-FAIL] no 300 s outer watchdog'; exit 1 }; exit 0" && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7 && echo [DOD-PASS]
dod_exit: 0
dod_assert: Gates 1 and 7 print [SELFTEST-ONLY-PASS] gates=1,7, and the command prints [DOD-PASS]. On base it exits 1 at once with [DOD-FAIL] TD134-CIAPIFAIL has no bound from the check-runs call to the end of ship.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants of scripts/task.ps1, one at a time in a scratch worktree, run through only TD134-CIAPIFAIL as the section Mutants says. Each must fail with its named message. The unchanged copy must pass, and the file is restored byte for byte.
doc_sync: None after merge.
---

# T0-SELFTEST-API-DEADLINE

## Deliverable
TD134-CIAPIFAIL proves the shared CI deadline under machine load (issue #663, card 1 of 3).
It times each case from the check-runs call to the end of ship, not from fixture startup.
The hang case gets a 30 s deadline, a 360 s hang and a 300 s outer watchdog.
The check now also requires that the hanging process is dead after the ship returns.

## Why
Issue #663: the full `selftest.ps1 -Parallel` failed `TD134-CIAPIFAIL/hang: check-runs endpoint was not actually consumed (count=0)` on two lanes.
`-Only 17post` passed on the same commits, and the candidates did not touch the code this check runs.
The hang case set `SCAFFOLD_CI_TIMEOUT_SEC=3` (`scripts/selftest.ps1:17240` on 57454115).
`task.ps1` starts that deadline before the first PR read (`scripts/task.ps1:1725`).
The PR read and the check-runs call each start a pwsh process, and the mock writes its count only after both (`selftest.ps1:16319`).
The case bound `Max = 60` and the 90 s `Wait-Job` timed the whole ship, fixture and R3 stub included.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides (#663, card 1 of 3).
Change only the selftest harness and this card.
Adjust the deadline, the injected hang and the outer watchdog together.
Keep the proof that the real check-runs endpoint was consumed and killed by the configured deadline.
Measure the endpoint entry and the end of ship apart from ship startup.
Card 2, T0-SELFTEST-GIT-DEADLINE, follows. Card 3 diagnoses 17ib and t27.

## How
- The mock check-runs endpoint writes `ci-api-entered` (`<UTC time>|<PID>`) in both modes, after its count. The name replaces `ci-api-hang-started` in `$rmSentinels`.
- The hang mode then sleeps 360 s. That outlasts the 30 s deadline and the 300 s watchdog.
- The job returns `End`, the UTC time when `task.ps1` returned. The check computes `End` minus the entry time.
- `Max` is now that time: 30 s for malformed (its deadline) and 39 s for hang (the deadline plus the 9 s slack of the old 12 s bound).
- The `Wait-Job` watchdog is 300 s. It bounds the ship job, its startup included. Fixture creation and the red step come before the job.
- The hang case reads the PID of the entry line. A live process fails the case, and the check stops that PID.
- The OK line prints both settle times. A loaded prototype run printed `malformed 0.2s of 27.4s, hang 25.4s of 51.1s`.

## Measurements
Base 57454115, harness runs of TD134-CIAPIFAIL only, 2026-12-21 NZDT, at 90% mean CPU beside two AIDLC lanes and other drafters:
- Hang case at 3 s: the check-runs mock started 2.89 s after the deadline started, 0.11 s before it expired. The whole ship took 60.88 s, so the case failed `bounded failure took 60.88s (> 60s)`.
- Hang case at 90 s, timing only: the PR read took 7.26 s. The check-runs mock started 8.82 s after the deadline started.
- Ship startup before the CI gate took about 57 s. Malformed ships took 19.6 s and 52.7 s in all.
- The 30 s deadline is 3.4 times the slowest entry measured. The 300 s watchdog is more than 3 times a 57 s startup plus the 30 s deadline.
Load-proof runs of the candidate: section Attempt evidence.

## Overlap with other cards
- T1-SELFTEST-DOC-SEMANTICS and T1-SELFTEST-REVIEW-CONSUMERS (#604, todo) change gates 14a, 14b, 15s, 17z and a new 14r of `scripts/selftest.ps1`.
- Their prototypes change lines 67 to 15060 of base 57454115. This card changes lines 16141 to 17290.
- Both of their prototypes and this card's prototype apply together to 57454115 without a conflict. So this card does not depend on them.
- T0-R3-DIFF-BUDGET-R3-CLOSURE (todo, held) also lists `scripts/selftest.ps1`. This card does not depend on it.
- The orchestrator serializes the cards that change `scripts/selftest.ps1`, as the #663 solution says.
- Codex round 2 of this draft asks for a follow-up card before this one. It would cover WORKFLOW-BINDING `nomerge-green` and `check-pending`, and deadline-slow.
- Those unchanged checks failed all three loaded final-candidate runs.

## Size estimate
The prototype on 57454115 changes 34 lines of `scripts/selftest.ps1`: 21 added and 13 deleted.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 386 s here: gate 1 took 308 s and gate 7 70 s.
It ran beside two AIDLC lanes, a mutant run and two loaded 17post runs.
Region 17post took 15 to 45 minutes in the loaded runs here, so A3 and A5 run outside the DoD.

## Mutants (hygiene)
A mutant of `task.ps1` usually fails an earlier check of 17post first, and `if (-not $fail)` then skips TD134-CIAPIFAIL.
So each mutant runs only TD134-CIAPIFAIL, through `_local/orch-2026-12-19/issue-663/h663.ps1` of the main checkout.
That harness extracts the T37 fixture setup and the TD134-CIAPIFAIL block from the given `selftest.ps1` verbatim.
Run: `pwsh -NoProfile -File <h663.ps1> -Src <scratch>/scripts/selftest.ps1 -Root <scratch> -Cases api`.

| Mutant | Message that must appear |
|---|---|
| A0 unchanged `task.ps1` | `[H663-PASS]` |
| A1 `task.ps1` ignores `SCAFFOLD_CI_TIMEOUT_SEC` and keeps 1800 s | `TD134-CIAPIFAIL/hang: ship still running after 300s` |
| A2 a check-runs timeout calls `gh pr merge` before it throws | `TD134-CIAPIFAIL/hang: unverifiable CI reached merge` |
| A3 an unreadable check-runs answer calls `gh pr merge` before it throws | `TD134-CIAPIFAIL/malformed: unverifiable CI reached merge` |
| A4 a timed-out call returns at once, and the job object no longer kills its process | `TD134-CIAPIFAIL/hang: 30s deadline did not stop the real hanging endpoint (completed=False, alive=True` |
| A5 the CI deadline is one thirtieth of the configured value | `check-runs endpoint was not actually consumed (count=0)` |
| A6 the CI deadline is twice the configured value | `TD134-CIAPIFAIL/hang: bounded failure took <s>s from the check-runs call to the end of ship (> 39s` |
| A7 an unreadable check-runs answer waits 40 s before it throws | `TD134-CIAPIFAIL/malformed: bounded failure took <s>s from the check-runs call to the end of ship (> 30s` |

Guard sweep: the card adds the entry-to-end bound, the live-process check and the 300 s watchdog.
A1 breaks the watchdog's bound, A4 the kill, and A6 and A7 the entry-to-end bound of each case. A2, A3 and A5 break kept assertions.
`mutants.json` in the same folder holds the exact edit of each mutant.
Under A4 the check itself stops the live hang process. Track the descendants of each harness run, and stop any left after it by PID.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. `scripts/` is meta-layer.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit, with the PowerShell tool (L17).
The run is not part of `dod_command`: it can take longer than 30 minutes under load, and aidlc stops a DoD after 9 minutes.
TD134-CIAPIFAIL must print its OK line. A failure of this check stops the card, whatever base shows.
IF an earlier failure in 17post skips TD134-CIAPIFAIL, THEN run only TD134-CIAPIFAIL on the candidate with the harness of Mutants, and record the result.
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
Prototype of 2026-12-21 in scratch worktrees on master 57454115 (b04b0fde), Windows 11, PowerShell 7.6. Records: `_local/orch-2026-12-19/issue-663/`.
- RED: on base the dod_command exits 1 in 0.7 s with `[DOD-FAIL] TD134-CIAPIFAIL has no bound from the check-runs call to the end of ship`.
- Loaded base, harness run at 90% mean CPU: `TD134-CIAPIFAIL/hang: bounded failure took 60.88s (> 60s)`.
- Base, `-Only 17post` five times at 90.8% to 99.5% mean CPU: lp-base run 3 passed TD134-CIAPIFAIL. The other four failed T37-CIGATE/DEADLINE before it.
- GREEN: the harness passed in 149 s at 97% mean CPU. The rerun A0 printed `malformed 0.2s of 27.4s, hang 25.4s of 51.1s`.
- DoD: exit 0 in 386 s, `[SELFTEST-ONLY-PASS] gates=1,7` and `[DOD-PASS]`.
- Mutants A1 to A7 each exit 1 with the named message. A0 passes. Each restored `task.ps1` matched its HEAD blob, and no process was left.
- A4 printed `(completed=False, alive=True, elapsed=28.53s)`. A1 failed at the 300 s watchdog.
- A6 printed `took 57.39s ... (> 39s, entered=True, ship=88.68s)`. A7 printed `took 40.37s ... (> 30s, entered=True, ship=74.39s)`.
- Loaded `-Only 17post` with the 60 s card 2 prototype f1d9685f on top, 92.8% mean CPU: 17post gate PASS in 2667 s, command elapsed 2673.1 s, `malformed 0.3s of 16.6s, hang 28.5s of 44.3s`.
- Final candidate 7a0f1f35, `-Only 17post` three times in a row at 97.0%, 94.5% and 99.9% mean CPU: all three exit 1 in checks this card does not change.
- Run 1 failed T37-CIGATE/WORKFLOW-BINDING `nomerge-green` with `[CI-GATE-TIMEOUT] git fetch origin/master` under the default 30 s deadline.
- Run 2 failed T37-CIGATE/WORKFLOW-BINDING `check-pending` with `sec=72.17` over its 55 s bound. Run 3 failed the deadline-slow case of T37-CIGATE/DEADLINE.
- So TD134-CIAPIFAIL did not run in those three runs. lp-base runs 1 and 2 overlapped the 60 s prototype. lp-base run 3 overlapped both prototype versions. Both lp-base2 runs overlapped the final candidate.
- The harness ran TD134-CIAPIFAIL on 7a0f1f35 at 100% CPU: PASS, `malformed 0.6s of 80.3s, hang 26.2s of 86.5s`. The old whole-ship bound of 60 s fails this malformed ship of 80.3 s.
- The prototype did not run the full `-Parallel` selftest. A5 runs it.

Lane run of 2026-12-22 UTC on base 640d3e9d and candidate f452ffeb. Records: `_local/lanes/T0-SELFTEST-API-DEADLINE/`.
- RED: on 640d3e9d the dod_command exits 1 in 1.1 s with `[DOD-FAIL] TD134-CIAPIFAIL has no bound from the check-runs call to the end of ship`.
- Behavioural RED: the base check failed `TD134-CIAPIFAIL/hang: check-runs endpoint was not actually consumed (count=0)` in a loaded harness run (A4 tree, 189.5 s). A base A0 run passed.
- DoD on f452ffeb: exit 0 in 309 s, `[SELFTEST-ONLY-PASS] gates=1,7` and `[DOD-PASS]`.
- Full `selftest.ps1 -Parallel` on f452ffeb: exit 1 in 1397 s. Shards light, e2e, seed-pre and seed-b passed. seed-post failed only T37-CIGATE/DEADLINE `git-fetch-hang` (`started=, completed=False, alive=False, hangSec=999, allSec=24.9`).
- `-Only 17post`, in parallel: candidate f452ffeb (`D:/k/a663c`) failed `git-fetch-hang` (`started=`, `allSec=24.5`). Base 640d3e9d (`D:/k/a663b`) failed `git-revparse-hang` (`started=`, `allSec=27`) and passed `git-fetch-hang`.
- Base did not reproduce `git-fetch-hang`. The rule of Selftest before merge does not cover this failure: the card stops for an owner ruling.
- Unverified after that failure in 17post: WORKFLOW-BINDING, TD134-CIMANUAL, -CIWFMISS, -CIHEADMOVE, -CIMATRIX and T37-REMOTEMX/4. The harness covers TD134-CIAPIFAIL.
- Ruling (Codex, owner's delegation; `_local/orch-2026-12-19/answer-ruling-663-card2.txt`): run the full selftest with no other lane active; the six checks must pass. No amendment.
- Isolated rerun, `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on d5279f25 (selftest.ps1 as f452ffeb), 2026-12-22 03:22:54Z to 03:42:51Z: exit 0 in 1196.6 s, `selftest: PASS`. Record: `full-2.txt`.
- Every shard passed with `failed=none`: light, e2e, seed-pre, seed-post (17post PASS 1169.8 s) and seed-b.
- TD134-CIAPIFAIL OK in 17post: `malformed 0.3s of 11s, hang 29s of 39.8s`. T37-CIGATE/DEADLINE OK.
- The six checks printed OK: WORKFLOW-BINDING, TD134-CIMANUAL, -CIWFMISS, -CIHEADMOVE, -CIMATRIX and T37-REMOTEMX/4.
- DoD on d1f3809b: exit 0 in 161.2 s, `[SELFTEST-ONLY-PASS] gates=1,7` and `[DOD-PASS]`.
- R3 decision 1 blocked: the hang process stop ran only at the end of the elseif chain, so an earlier failure or the watchdog left it alive.
- Repair b26316e4: the case `finally` stops that process on every path before the fixture goes. A start time after the entry excludes a reused PID.
- Mutants on b26316e4 (03:57:35Z to 04:13:26Z, lock held): A0 PASS; A1 to A7 each fail with the named message; no run left a process.
- New A8 = A2 plus A4: an early failure while the hang lives. It fails `unverifiable CI reached merge` and leaves no process. On d1f3809b, A8 left the hang process 4508.
- The harness copy now also takes the helper line above the loop. Records: `r1/`, `r1pre/`.
- Second isolated full run on b26316e4, 04:15:08Z to 04:31:52Z after a 0.8 s lock wait: exit 0 in 1003.4 s, `selftest: PASS`, every shard `failed=none`. Record: `full-3.txt`.
- TD134-CIAPIFAIL OK: `malformed 0.2s of 8.5s, hang 29.3s of 37.5s`. The six checks and T37-CIGATE/DEADLINE printed OK again.

| Item | Proof | Result |
|---|---|---|
| A1 | dod_command on f452ffeb | pass, exit 0 |
| A2 | dod_command on 640d3e9d, harness run on base | pass, exit 1 with the named line; base count=0 failure |
| A3 | 17post of the isolated full runs on d5279f25 and b26316e4 | pass, `malformed 0.2s of 8.5s, hang 29.3s of 37.5s` on b26316e4 |
| A4 | mutants A0 to A8 through `h663.ps1` on b26316e4 | pass: A0 PASS; A1 300 s watchdog; A2, A3, A8 merge; A4 `alive=True`; A5 count=0; A6 59.04 s > 39 s; A7 40.25 s > 30 s; no process left |
| A5 | isolated full `-Parallel` on d5279f25 and b26316e4 | pass, exit 0, `selftest: PASS` both times, no failure to compare with base |

## PR summary

### What
TD134-CIAPIFAIL times the check-runs call to the end of ship, and its hang case gets a 30 s deadline.

### Why / Intent
Issue #663: under load the 3 s deadline expired before the check-runs mock ran, and the 60 s bound timed ship startup.

### How / Behaviour
The mock records its entry time and PID. The check bounds entry to end, requires a dead hang process, and waits 300 s at most.
The check stops a live hang process on every path before it removes the fixture.

### System impact
`scripts/selftest.ps1` only. `task.ps1` and every other check stay as they are.

### Security
Test fixture only. It writes in temporary directories and stops only the PID its own mock recorded.

### Tests and review
Gates 1 and 7 in the DoD, region 17post under load, seven `task.ps1` mutants and one unchanged control, and the full local selftest before merge. R3 reviews the diff.

### Risk
Low. The hang case takes about 27 s longer, and a failing ship now waits up to 300 s.

### Ownership
Card T0-SELFTEST-API-DEADLINE, issue #663. Card T0-SELFTEST-WORKFLOW-DEADLINE came first.

### Docs
None.
