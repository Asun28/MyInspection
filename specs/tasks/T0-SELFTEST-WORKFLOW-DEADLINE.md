---
id: T0-SELFTEST-WORKFLOW-DEADLINE
title: Three T37-CIGATE fixture deadlines fit loaded runs - a 120 s ship default, check-pending timed from its first poll, deadline-slow reaching two legs
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - scripts/selftest.ps1
  - specs/tasks/T0-SELFTEST-WORKFLOW-DEADLINE.md
requirements:
  - R1. The CI fixture driver `$ciShip` of region 17post shall give a 120 s CI deadline to each ship that names no deadline, the nomerge-green case of T37-CIGATE/WORKFLOW-BINDING included.
  - R2. The deadline-slow case of T37-CIGATE/DEADLINE shall run the ship with a 40 s CI deadline and gh legs that each sleep 11 s.
  - R3. IF the deadline-slow ship exits 0, lacks [CI-GATE-TIMEOUT], starts fewer than two gh legs, attempts a merge, or returns 44 s or more after its first leg, THEN T37-CIGATE/DEADLINE shall fail the case.
  - R4. The check-pending case of T37-CIGATE/WORKFLOW-BINDING shall run the ship with a 30 s CI deadline, and the gh mock shall record the time of each check-runs call in that mode.
  - R5. IF the check-pending ship returns more than 39 s after its first check-runs call, THEN T37-CIGATE/WORKFLOW-BINDING shall fail the case. The ship startup before that call does not count.
  - R6. T37-CIGATE/WORKFLOW-BINDING shall keep the other check-pending assertions: a non-zero exit, [CI-GATE-TIMEOUT], at least two check-runs polls, a consumed check-runs endpoint, and no merge.
  - R7. WHEN the deadline-slow case or the check-pending case passes, the check shall print its leg or poll count, the seconds from its first leg or poll to the return of the ship, and its deadline.
forbid:
  - A change to scripts/task.ps1 or another production script
  - A retry or rerun around a failed assertion
  - Removing or loosening an assertion, other than the check-pending whole-ship bound that R5 replaces and the deadline-slow bound that R3 rescales with its deadline
  - A change to another check of region 17post, other than the 120 s default deadline that its `$ciShip` calls receive
non_goals:
  - "TD134-CIAPIFAIL. Card T0-SELFTEST-API-DEADLINE (issue #663, card 1) changes it after this card."
  - "The git cases of T37-CIGATE/DEADLINE. Card T0-SELFTEST-GIT-DEADLINE (issue #663, card 2) changes them."
  - "The 17ib and 17t(t27) temp-file failures. Card T0-SELFTEST-ARTIFACT-DIAGNOSIS (issue #663, card 3) collects their evidence first."
  - "The check-queued-once and check-missing-once cases of T37-CIGATE/WORKFLOW-BINDING. They already pass a 120 s deadline and stay as they are."
  - "Closing issue #663. It needs three consecutive full -Parallel runs under load after every repair."
diagnosis:
  root_cause: Three fixture deadlines or bounds timed machine load, not the CI gate. The 10 CI calls of nomerge-green outlasted the 30 s default deadline. The 55 s check-pending bound timed up to 57 s of ship startup. The 20 s deadline-slow deadline expired before the second gh leg started.
  same_class: Every `$ciShip` call that names no deadline shares the 30 s default with nomerge-green. These are the identity negatives, nomerge-blocked, base-moved and r3-head-move of WORKFLOW-BINDING. The new default covers them all. The -Local cases run no CI gate.
acceptance:
  - "A1 [R1] [R2] [R4] [R5] The dod_command finds the first-poll bound, the 30 s check-pending deadline, the 40 s deadline-slow deadline and the 120 s default in scripts/selftest.ps1, and gates 1 and 7 pass (dod)."
  - "A2 RED first: on this card's base the dod_command exits 1 at once with [DOD-FAIL] check-pending of T37-CIGATE/WORKFLOW-BINDING has no bound from the first check-runs call. Attempt evidence also holds the loaded base failures of Measurements."
  - "A3 [R1] [R3] [R5] [R6] [R7] On the candidate commit, the deadline-slow case and check-pending print their OK lines, and T37-CIGATE/WORKFLOW-BINDING prints its OK line. They print in region 17post, or in the harness run of Mutants when an earlier failure skipped them. A base comparison never excuses a failure of these cases."
  - "A4 [R3] [R5] [R6] Each mutant of the section Mutants fails its case with its named message, and the unchanged copy passes. Attempt evidence records each result line."
  - "A5 The full local selftest completed on the candidate commit. Every failure of a check this card does not change meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: pwsh -NoProfile -Command "if (-not (Select-String -LiteralPath scripts/selftest.ps1 -SimpleMatch -Quiet -Pattern 'from the first check-runs call (bound')) { Write-Host '[DOD-FAIL] check-pending of T37-CIGATE/WORKFLOW-BINDING has no bound from the first check-runs call'; exit 1 }; if (-not (Select-String -LiteralPath scripts/selftest.ps1 -SimpleMatch -Quiet -Pattern 'pendBudget = 30')) { Write-Host '[DOD-FAIL] check-pending has no 30 s deadline'; exit 1 }; if (-not (Select-String -LiteralPath scripts/selftest.ps1 -SimpleMatch -Quiet -Pattern 'slowBudget = 40')) { Write-Host '[DOD-FAIL] the deadline-slow case of T37-CIGATE/DEADLINE has no 40 s deadline'; exit 1 }; if (-not (Select-String -LiteralPath scripts/selftest.ps1 -SimpleMatch -Quiet -Pattern 'TimeoutSec = ''120''')) { Write-Host '[DOD-FAIL] the default CI deadline of the fixture driver is not 120 s'; exit 1 }; exit 0" && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7 && echo [DOD-PASS]
dod_exit: 0
dod_assert: Gates 1 and 7 print [SELFTEST-ONLY-PASS] gates=1,7, and the command prints [DOD-PASS]. On base it exits 1 at once with [DOD-FAIL] check-pending of T37-CIGATE/WORKFLOW-BINDING has no bound from the first check-runs call.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants of scripts/task.ps1, and two fixture mutants of the gh mock in scripts/selftest.ps1, one at a time in a scratch worktree, run through only the case set that the section Mutants names. Each must fail with its named message. The unchanged copy must pass, and the file is restored byte for byte.
doc_sync: None after merge.
---

# T0-SELFTEST-WORKFLOW-DEADLINE

## Deliverable
Three CI fixture cases of region 17post reach the state they test under machine load (issue #663, runs before card 1).
The `$ciShip` default deadline is 120 s, so nomerge-green reaches its git fetch.
check-pending gets a 30 s deadline and a bound from its first check-runs call, not from ship start.
deadline-slow gets a 40 s deadline, so a second 11 s gh leg starts. Its bound stays the deadline plus 4 s.
Both changed cases print their measured times when they pass.

## Why
Issue #663: the full `selftest.ps1 -Parallel` fails timing checks under load, and the same checks pass with `-Only`.
Cards 1 and 2 fix TD134-CIAPIFAIL and the git cases of T37-CIGATE/DEADLINE.
Their final candidate 7a0f1f35 failed three loaded `-Only 17post` runs in a row in checks neither card changes (`issue-663/lp-cand2-*.txt`):
- Run 1: WORKFLOW-BINDING `nomerge-green` failed `[CI-GATE-TIMEOUT] git fetch origin/master`. It runs `$ciShip $wbNeg '' @('-NoAutoMerge')` with the default `'30'` (`scripts/selftest.ps1:16159` on ce83761f).
- Run 2: WORKFLOW-BINDING `check-pending` failed `sec=72.17`. Its bound `$r.Sec -gt 55` (`selftest.ps1:17120`) times the whole ship, startup included, under a 15 s deadline.
- Run 3: deadline-slow failed `legs=checks|..., ciSec=13.7`. The 20 s deadline (`selftest.ps1:16992`) expired before the workflow leg started.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and Codex decides here.
Its #663 solution separates fixture startup from the deadline under test and keeps every assertion.
Its card agreement round 2 for cards 1 and 2 (`issue-663/answer-2.txt`, QUESTION G) asks for this card before card 1.
It names the three cases and asks: include the calls that share the `$ciShip` default.
For check-pending, separate startup from the deadline check. Keep endpoint consumption, poll count, timeout reason and no merge.
For deadline-slow, make at least two gh legs start; do not only raise the time bound.
Change only the selftest harness and this card.

## How
- `$ciShip` defaults to `'120'`. The check-queued-once and check-missing-once cases of the same block already pass `'120'`.
- The gh mock function `Wait-CiDeadlineLeg` also appends `checks|<UTC time>` to `deadline-legs` in mode `check-pending`. `$rmReset` already clears that file before each ship.
- check-pending: `$pendBudget = 30`. The case reads the first leg time and computes `ciSec` from it to the return of `$ciShip`.
- check-pending fails when `ciSec` exceeds `$pendBudget + 9` (39 s), the 9 s slack of card 1's 30 s hang case.
- deadline-slow: `$slowBudget = 40`. The bound is `$slowBudget + 4` (44 s), the old form 20 + 4.
- Four slow legs take 44 s, more than 40 s, so a shared deadline still stops the ship in a light run.
- Each passing case prints a line: `deadline-slow OK (<n> legs, first leg to return <s>s, budget 40s)` and `check-pending OK (<n> polls, first poll to return <s>s, budget 30s)`.

## Measurements
Base ce83761f (its `selftest.ps1` and `task.ps1` equal those of 57454115), 2026-12-21 NZDT.
Harness runs with timing records, through an instrumented `task.ps1` (measurement only), beside two AIDLC lanes, two drafters and two loaded 17post series.
Records: `issue-663/wf/m-base-1.log` (96.9% mean CPU), `wf/m-base-2.log` (97.7%), and card 2's `issue-663/m-base-1.log` and `m-base-2.log`. `wf/ana.txt` sums them up per ship.
"After the deadline" counts from the moment `task.ps1` set the CI deadline.
- deadline-slow at 20 s, five runs: the checks leg began 1.7 to 9.3 s after the deadline.
- In the two runs that began it at 7.1 s and 9.3 s, no second leg began. The case failed `legs=checks|..., ciSec=15.6` and `ciSec=11.6`.
- In the other three, the workflow leg began 0.8 to 2.7 s after the checks call returned, 13.8 to 19.1 s after the deadline.
- nomerge-green at 30 s, three runs: its 10 CI calls ended 9.5, 15.2 and 27.4 s after the deadline. One call took 7.0 s.
- check-pending at 15 s, three runs: the ship took 40.3, 65.4 and 68.2 s. Of that, 24.9 to 49.7 s came before the deadline.
- Two of those three runs failed the 55 s bound. The first check-runs call came 2.9 to 5.6 s after the deadline, and one run polled only twice.
- Card 1's records hold a check-runs call 8.8 s after the deadline. Card 2's records hold gh calls of up to 7.3 s.

Choices from these numbers:
- The 120 s default is 4.4 times the slowest CI path measured (27.4 s), and 4 times the 30 s that lp-cand2 run 1 exceeded.
- deadline-slow at 40 s: a first leg at 9.3 s, its 11 s sleep, about 1 s for the checks call to return and a 7.3 s call reach a second leg at about 28.6 s.
- check-pending at 30 s: a first poll at 9.3 s leaves 20.7 s for a second poll; 15 s left 5.7 s against calls of up to 7.3 s.
- A doubled check-pending deadline under that load still ends 60 - 9.3 = 50.7 s after the first poll, over the 39 s bound.
Load-proof runs of the candidate: section Attempt evidence.

## Overlap with other cards
- Card 1 T0-SELFTEST-API-DEADLINE depends on this card, and card 2 T0-SELFTEST-GIT-DEADLINE depends on card 1 (#663 card agreement round 2, QUESTION G).
- The hunks of this prototype cover lines 16155 to 16162, 16218 to 16223, 16989 to 17000 and 17116 to 17125 of base ce83761f.
- The hunks of card 1's prototype cover lines 16141 to 16147, 16317 to 16325 and 17235 to 17282. Card 2's cover 16973 to 16979 and 17018 to 17033.
- Both prototypes apply on top of this one without a conflict. The #604 prototypes of T1-SELFTEST-DOC-SEMANTICS and T1-SELFTEST-REVIEW-CONSUMERS apply with all three.
- Card 2's harness `issue-663/h663.ps1 -Cases git` runs deadline-slow before the git cases. After this card it runs with the 40 s deadline.
- T0-R3-DIFF-BUDGET-R3-CLOSURE (todo, held) also lists `scripts/selftest.ps1`. This card does not depend on it.
- The orchestrator serializes the cards that change `scripts/selftest.ps1`, as the #663 solution says.

## Size estimate
The prototype on ce83761f changes 23 lines of `scripts/selftest.ps1`: 18 added and 5 deleted.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 351 s here: gate 1 took 281 s and gate 7 58 s.
It ran beside two AIDLC lanes, two drafters, two loaded 17post series and a timed harness run.
Region 17post took 39 to 51 minutes in the loaded runs here, so A3 and A5 run outside the DoD.

## Mutants (hygiene)
A mutant of `task.ps1` usually fails an earlier check of 17post first, and `if (-not $fail)` then skips the case under test.
So each mutant runs only its case set, through `_local/orch-2026-12-19/issue-663/wf/h663w.ps1` of the main checkout.
That harness extracts the 17post fixture setup and the named case text from the given `selftest.ps1` verbatim.
Case sets: `slow` is the deadline-slow case alone. `green` and `pending` are the WORKFLOW-BINDING fixture with nomerge-green or check-pending. `wf` is the whole WORKFLOW-BINDING block.
Run: `pwsh -NoProfile -File <h663w.ps1> -Src <scratch>/scripts/selftest.ps1 -Root <scratch> -Cases <set>`.

| ID | Edit of `scripts/task.ps1`, or of the gh mock where marked | Set | Named failure |
|---|---|---|---|
| S0 | none (control) | slow | `[H663W-PASS]` and `deadline-slow OK (` |
| S1 | `Invoke-ExternalBeforeDeadline` gives each call a fresh `SCAFFOLD_CI_TIMEOUT_SEC` deadline | slow | `gh 多腿未共享同一 wall-clock deadline（exit=0,` |
| S2 | the CI deadline is `$ciTimeoutSec / 4` | slow | `（exit=1, legs=checks\|<time>, ciSec=` with one leg |
| S3 | a CI timeout returns 25 s late (contained run, early return, loop-top throw) | slow | two or more legs, `ciSec=` 44 or more, `merge=False）` |
| S4 | a CI timeout calls `gh pr merge 1 --squash` first (same three places) | slow | two or more legs and `merge=True）` |
| S5 | the ship catch block prints a `[CI-GATE-TIMEOUT]` message and exits 0 | slow | `（exit=0,`, two or more legs, `ciSec=` under 44, `merge=False）` |
| S6 | the ship catch block rethrows a `[CI-GATE-TIMEOUT]` message as `[CI-GATE-STALL]` | slow | `（exit=1,`, two or more legs, `ciSec=` under 44, `merge=False）` |
| P0 | none (control) | green,pending | `[H663W-PASS]`, `check-pending OK (` and `nomerge-green` passing |
| P1 | the CI deadline is `$ciTimeoutSec * 2` | pending | `check-pending：持续 queued 未由共享 deadline 收口（exit=1, checks=<n>, ciSec=` 39 or more ` from the first check-runs call (bound 39s)` |
| P2 | the retry wait is `[Math]::Min(3600000, ...)`, so a pending answer is not polled again | pending | `check-pending：持续 queued 未由共享 deadline 收口（exit=1, checks=1,` |
| P3 | a CI timeout returns 25 s late (as S3) | pending | as P1 |
| P4 | a CI timeout calls `gh pr merge 1 --squash` first (as S4) | pending | `check-pending：timeout 后仍触达 merge` |
| P5 | the loop-top throw and the checks timeout throw use `[CI-GATE-STALL]` | pending | `（exit=1, checks=` 2 or more, `ciSec=` under 39 |
| P6 | the ship catch block prints a `[CI-GATE-TIMEOUT]` message and exits 0 (as S5) | pending | `（exit=0, checks=` 2 or more, `ciSec=` under 39 |
| P7 | the loop reads an empty check-runs answer and never calls the endpoint | pending | `（exit=1, checks=0, ciSec=999 from the first check-runs call` |
| P8 | gh mock: the check-runs handler counts the call but does not write `ci-checked` | pending | `check-pending：未真实消费 check-runs endpoint` |
| G1 | the CI deadline is `$ciTimeoutSec / 30` | green | `nomerge-green：绿路未走通（exit 1）` |
| G2 | a -NoAutoMerge ship calls `gh pr merge` before it prints `[SHIP-MANUAL-RESUME]` | green | `-NoAutoMerge 却触达了合并腿` |
| G3 | a passing gate prints `[CI-GATE-OK]` in place of `[CI-GATE-PASS]` | green | `nomerge-green：缺 [CI-GATE-PASS]` |
| G4 | the resume command passes `-Base master` unquoted | green | `nomerge-green：接续命令未安全引用 TaskId/已解析的 master 基线` |
| G5 | the final jobs check reuses the first jobs answer | green | `nomerge-green：读计数 2/2/1 != 2/2/2` |
| G6 | both jobs reads ask for run attempt + 1 | green | `nomerge-green：绿路未走通（exit 1）`, with `[CI-GATE-API] jobs` in the tail |
| G7 | gh mock: the jobs handler records the read as run attempt + 1 | green | `nomerge-green：jobs 未按本夹具 run 身份取` |

S1 shows the shared deadline, S2 the second leg, and S3 and P1 to P3 the time bounds.
S4, P4 and G2 show no merge, and G1 the green path at the 120 s default.
Add targeted mutants for the remaining assertions. For deadline-slow, cover a zero exit and a missing timeout tag separately. For check-pending, cover a zero exit and an unconsumed check-runs endpoint. For nomerge-green, cover the missing CI-GATE-PASS marker, an invalid resume command, incorrect read counts, and an incorrect jobs run/attempt identity. Record the exact edit and named failure for each mutant. Other assertions must pass when demonstrating an individual guard.
S5 and P6 cover the zero exit, and S6 and P5 the missing tag. In their named failures every other clause is in range.
G3 to G5 cover the marker, the resume command and the read counts. The `elseif` order shows that each earlier guard passed.
The gh mock writes `ci-checked` in the same call that counts a check-runs read. It serves jobs only for the fixture run attempt, and records that attempt.
So no `task.ps1` mutant fails the `ci-checked` guard or the jobs identity guard alone.
P7 and G6 show that those `task.ps1` faults fail at the poll count or the exit. Fixture mutants P8 and G7 show that each guard fails alone.

`wf/mutantsw.json` holds the exact edit of each mutant, and `wf/mutw.ps1` runs them.
Track the descendants of each harness run, and stop any left after it by PID.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. `scripts/` is meta-layer.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit, with the PowerShell tool (L17).
The run is not part of `dod_command`: it can take longer than 30 minutes under load, and aidlc stops a DoD after 9 minutes.
The deadline-slow case, check-pending and T37-CIGATE/WORKFLOW-BINDING must print their OK lines. A failure of these cases stops the card, whatever base shows.
IF an earlier failure in 17post skips them, THEN run them on the candidate with the harness of Mutants (`-Cases slow` and `-Cases wf`), and record the result.
The git cases of T37-CIGATE/DEADLINE run after deadline-slow and before WORKFLOW-BINDING. A failure of a git case is a check this card does not change.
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
Prototype of 2026-12-21 in scratch worktree D:/k/d663f: 76dba7e1 on master ce83761f. Windows 11, PowerShell 7.6.
Records: `_local/orch-2026-12-19/issue-663/wf/`.
- RED (`wf/red-f.txt`): on master b8ac07ff (`selftest.ps1` as on ce83761f) the dod_command exits 1 in 0.8 s with `[DOD-FAIL] check-pending of T37-CIGATE/WORKFLOW-BINDING has no bound from the first check-runs call`.
- Loaded base failures (`wf/m-base-2.txt`, harness, 97.7% mean CPU): deadline-slow failed twice with one leg. check-pending failed twice, at `sec=65.37` and `sec=68.21`.
- Loaded base failures of the earlier final candidate 7a0f1f35 (`issue-663/lp-cand2.summary.txt`): one run failed each of the three cases.
- DoD (`wf/dod-f.txt`): exit 0 in 351 s, `[GATE-RESULT] 1 PASS 281s`, `[GATE-RESULT] 7 PASS 57.7s`, `[SELFTEST-ONLY-PASS] gates=1,7`, `[DOD-PASS]`.
- Harness on the candidate (`wf/g-cand-1.txt`, 91.4% mean CPU; `wf/g-cand-2.txt`, 95.7%): five runs, all `[H663W-PASS]`.
- deadline-slow printed `3 legs` each time, with first leg to return 36, 39 and 39.8 s (bound 44 s).
- check-pending printed `11 polls ... 25.2s` and `10 polls ... 26.9s` (bound 39 s), and `T37-CIGATE/WORKFLOW-BINDING OK` both times.
- Timed candidate runs (`wf/m-cand-1.log`, 90.6%): nomerge-green ended its 10 CI calls 11.6 and 11.8 s after the deadline.
- In those runs check-pending polled 14 and 9 times. deadline-slow began its checks leg 4.1 and 1.6 s after the deadline.
- Round 1 mutants (`wf/mutantsw.txt`, scratch D:/k/d663fx at 76dba7e1): all 13 lines show `expected=True`. Each failure message is in `wf/mut-<id>.txt`.
- S1 `exit=0`, 4 legs, `ciSec=55.1`. S2 one leg, `ciSec=6.5`. S3 3 legs, `ciSec=63.5, merge=False`. S4 3 legs, `merge=True`.
- P1 `checks=17, ciSec=56.76`. P2 `checks=1`. P3 `checks=12, ciSec=54.91`. P4 merge message. P5 `checks=12, ciSec=28.72` (tag failure only).
- After the last mutant, `git status` was clean and the `task.ps1` blob was f801f11e, as at 76dba7e1.
- Round 2 mutants (`wf/mutantsw2.txt`, after `wf/answer-f1.txt`): S0, P0, P5 to P8, S5, S6 and G3 to G7, all 13 `expected=True`. `git status` stayed clean.
- S5 `exit=0`, 3 legs, `ciSec=37.9, merge=False`. S6 `exit=1`, 3 legs, `ciSec=34.5, merge=False`. P5 `checks=13, ciSec=28.69`. P6 `exit=0, checks=5, ciSec=24.37`.
- P7 `checks=0, ciSec=999`. G6 tail `[CI-GATE-API] jobs: jobs p1/0:gh api exit 0 或空输出`. G7 `（7653503/9）`. P8, G3, G4 and G5 printed their named messages.
- Loaded `-Only 17post` runs through `issue-663/wf/lp.ps1`, the stack 59e2295a (this card, then cards 1 and 2), records `wf/lp-fs.*`:
- Run 1: `[SELFTEST-ONLY-PASS] gates=17post` (command elapsed 3050.8 s, gate time 3044.3 s) at 92% mean CPU. It printed `deadline-slow OK (3 legs, first leg to return 34.2s, budget 40s)`.
- It printed `check-pending OK (6 polls, first poll to return 25.5s, budget 30s)` and `T37-CIGATE/WORKFLOW-BINDING OK`.
- Run 2: `[SELFTEST-ONLY-PASS] gates=17post` (command elapsed 2368.8 s, gate time 2362.2 s) at 85.5% mean CPU. It printed `deadline-slow OK (4 legs, first leg to return 38s, budget 40s)`.
- It printed `check-pending OK (13 polls, first poll to return 28.9s, budget 30s)` and `T37-CIGATE/WORKFLOW-BINDING OK`.
- In run 2 the fourth leg started before the 40 s deadline and was stopped there. A full pass needs four legs (mutant S1).
- Run 3: `[SELFTEST-ONLY-PASS] gates=17post` (command elapsed 2331.2 s, gate time 2326.3 s) at 86.1% mean CPU. It printed `deadline-slow OK (3 legs, first leg to return 38s, budget 40s)`.
- It printed `check-pending OK (8 polls, first poll to return 23.9s, budget 30s)` and `T37-CIGATE/WORKFLOW-BINDING OK`.
- Comparison series `wf/lp-fr.*` on 11aa181a (cards 1 and 2 only), at the same time: runs 1 and 2 passed.
- Comparison run 3 failed at 90.2% mean CPU: `check-pending：持续 queued 未由共享 deadline 收口（exit=1, checks=2, sec=69.61）`, the 55 s whole-ship bound this card replaces.

Card run on candidate 5af9a7fe, base a9d5168f. Records: `_local/lanes/T0-SELFTEST-WORKFLOW-DEADLINE/` of the main checkout.
- The `scripts/selftest.ps1` hunks of 5af9a7fe equal those of prototype 76dba7e1. `scripts/` is the same on ce83761f and a9d5168f.
- So the prototype mutant and harness records above apply to this candidate.
- RED (`red.txt`): on base a9d5168f the dod_command exits 1 with `[DOD-FAIL] check-pending of T37-CIGATE/WORKFLOW-BINDING has no bound from the first check-runs call`.
- DoD (`dod-1.txt`): exit 0 in 153 s, `[GATE-RESULT] 1 PASS 120.6s`, `[GATE-RESULT] 7 PASS 28.9s`, `[SELFTEST-ONLY-PASS] gates=1,7`, `[DOD-PASS]`.
- Full selftest (`full-1.txt`): `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 5af9a7fe completed. Every gate passed except 17post.
- 17post printed `deadline-slow OK (3 legs, first leg to return 38.6s, budget 40s)`, then failed `git-fetch-hang` of T37-CIGATE/DEADLINE (`exit=1, tag=[CI-GATE-TIMEOUT], started=, completed=False, alive=False, hangSec=999, allSec=24.6, merge=False`).
- The checks of 17post after that failure were skipped and are unverified in the full run.
- Harness on 5af9a7fe (`h-wf.txt`, `h663w.ps1 -Cases wf`): `check-pending OK (14 polls, first poll to return 28.3s, budget 30s)`, `T37-CIGATE/WORKFLOW-BINDING OK`, `[H663W-PASS]`.
- Paired `-Only 17post` runs (`pair/RESULT.md`, `pair/lp.ps1`), in scratch checkouts D:/k/wm-base (a9d5168f) and D:/k/wm-cand (5af9a7fe):
- Base run 1 failed `git-fetch-hang` with the same diagnostics (`allSec=22.9`). Base run 2 failed TD134-CIAPIFAIL, card T0-SELFTEST-API-DEADLINE.
- Candidate run 1 printed `deadline-slow OK (3 legs, ... 38.5s ...)` and failed `git-fetch-hang` (same diagnostics, `allSec=26.5`).
- Candidate run 2 printed `deadline-slow OK (4 legs, ... 39.1s ...)` and failed `git-revparse-hang` (same diagnostics, `allSec=24.9`). Base did not reproduce `git-revparse-hang`.
- Ignored difference: `allSec` (timing). Both git cases are T37-CIGATE/DEADLINE git cases, which card T0-SELFTEST-GIT-DEADLINE fixes.
- Owner ruling (2026-12-21, option 1, this card only): `git-revparse-hang` is the same load failure as `git-fetch-hang`. The card continues without another full selftest.

| Item | Proof | Result |
|---|---|---|
| A1 | dod_command on 5af9a7fe (`dod-1.txt`) | pass: exit 0, `[SELFTEST-ONLY-PASS] gates=1,7`, `[DOD-PASS]` |
| A2 | dod_command on base a9d5168f (`red.txt`); loaded base failures above | pass: exit 1 with the named `[DOD-FAIL]` line |
| A3 | `full-1.txt` (deadline-slow OK); `h-wf.txt` (check-pending OK, WORKFLOW-BINDING OK) | pass |
| A4 | prototype mutant rounds 1 and 2 (`wf/mutantsw.txt`, `wf/mutantsw2.txt`), hunks equal to 5af9a7fe | pass: every line `expected=True` |
| A5 | `full-1.txt`, `pair/RESULT.md`, owner ruling of 2026-12-21 (option 1) | pass under the owner ruling: git-case failures only |

## PR summary

### What
Three T37-CIGATE fixture cases get deadlines that fit loaded runs: a 120 s `$ciShip` default, check-pending timed from its first poll, and deadline-slow reaching two legs.

### Why / Intent
Issue #663: under load, nomerge-green timed out its git fetch, check-pending timed ship startup, and deadline-slow started only one gh leg.

### How / Behaviour
The default deadline is 120 s. check-pending has a 30 s deadline and a 39 s bound from its first check-runs call. deadline-slow has a 40 s deadline and a 44 s bound from its first leg.

### System impact
`scripts/selftest.ps1` only. `task.ps1` and every other check stay as they are.

### Security
Test fixture only. It writes in temporary directories.

### Tests and review
Gates 1 and 7 in the DoD, the changed cases under load, 19 `task.ps1` mutants and 2 gh mock mutants with 2 unchanged controls, and the full local selftest before merge. R3 reviews the diff.
The full selftest failed only git cases of T37-CIGATE/DEADLINE, which card T0-SELFTEST-GIT-DEADLINE fixes. The owner accepted this on 2026-12-21.

### Risk
Low. check-pending takes about 15 s longer and deadline-slow about 20 s longer. A failing identity case can wait up to 120 s.

### Ownership
Card T0-SELFTEST-WORKFLOW-DEADLINE, issue #663, before card 1.

### Docs
None.
