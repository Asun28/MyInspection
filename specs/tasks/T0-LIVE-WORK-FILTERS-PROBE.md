---
id: T0-LIVE-WORK-FILTERS-PROBE
title: The live-work probe runs no fsmonitor program and no filter driver of a worktree it summarises or checks for overlap
status: merged
depends_on: [T0-LIVE-WORK-FILTERS-HOOK]
parallelizable_with: []
allow_paths:
  - scripts/live-work.ps1
  - specs/tasks/T0-LIVE-WORK-FILTERS-PROBE.md
requirements:
  - R1. WHEN the probe runs git in its summary or -TaskId mode, git shall run no core.fsmonitor program and no filter command that git's configuration there defines.
  - R2. WHEN the summary's git status of one worktree is still running at the -BudgetSec deadline, the probe shall kill it and report that worktree [LIVE-WORK-UNKNOWN].
  - R3. WHEN the summary stops a git status at the deadline, the probe shall print no [LIVE-WORK-NONE].
  - R4. The probe's help shall state (a) that its own git commands write, fetch and push nothing, and (b) that none of them runs core.fsmonitor or a filter driver the repository configures.
  - R5. The probe's help shall state (a) that git can still run a filter driver that only a submodule's own configuration defines, and (b) that git can still fetch an object a partial clone lacks.
  - R6. The probe's help shall state that a file whose time changed counts as uncommitted when only its clean filter makes it match the commit.
forbid:
  - Adding a fetch, a push or another network call to the probe
  - Adding a write to a worktree, branch, ref or file to the probe
non_goals:
  - "The dirty-worktree hook (T0-LIVE-WORK-FILTERS-HOOK)"
  - "A filter driver that only a submodule's own configuration defines: the child git status still runs it (R5); issue 571"
  - "A lazy fetch in a partial clone: git fetches a missing object as before (R5); issue 572"
  - "The gpg program that log.showSignature runs for a signed commit in git log -1: it runs as before; issue 573"
acceptance:
  - "A1 [R1] The self-check case 'summary: no filter driver or core.fsmonitor program the repository configures runs (wtA is still listed)' passes (dod)."
  - "A2 [R1] The case 'overlap: no filter driver or core.fsmonitor program the repository configures runs (wtA still overlaps)' passes (dod)."
  - "A3 [R2] [R3] The summary's deadline case passes with a slow git status that no filter driver and no fsmonitor program causes (dod)."
  - "A4 [R1] RED first: with only the self-check part of the change on this card's base, the cases of A1 and A2 fail. Attempt evidence holds the failing lines."
  - "A5 [R4] [R5] [R6] The .SYNOPSIS of scripts/live-work.ps1 makes the statements of R4, R5 and R6 (reviewer-verified against the diff)."
  - "A6 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: pwsh -NoProfile -Command "if (-not (Select-String -LiteralPath scripts/live-work.ps1 -SimpleMatch -Quiet -Pattern 'summary: no filter driver or core.fsmonitor program the repository configures runs (wtA is still listed)')) { Write-Host '[DOD-FAIL] no self-check case for the summary and filter drivers'; exit 1 }; if (-not (Select-String -LiteralPath scripts/live-work.ps1 -SimpleMatch -Quiet -Pattern 'overlap: no filter driver or core.fsmonitor program the repository configures runs (wtA still overlaps)')) { Write-Host '[DOD-FAIL] no self-check case for the overlap check and filter drivers'; exit 1 }; exit 0" && pwsh -NoProfile -File scripts/live-work.ps1 -SelfCheck && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7,10,15 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The self-check prints [LIVE-WORK-SELF-CHECK-PASS], gates 1, 7, 10 and 15 print [SELFTEST-ONLY-PASS] gates=1,7,10,15, and the command prints [DOD-PASS]. On base it exits 1 at once with [DOD-FAIL] no self-check case for the summary and filter drivers.
review_gate: codex {verdict:pass}
budget: 32
tdd: true
hygiene: R4 guard sweep in scratch copies outside the repository, one mutant per copy, as the section Mutants lists; each must make the self-check fail on the case named there, and an unchanged copy must pass.
doc_sync: None after merge.
---

# T0-LIVE-WORK-FILTERS-PROBE

## Deliverable
The summary and `-TaskId` modes of `scripts/live-work.ps1` turn core.fsmonitor and every configured filter driver off for each git call.

## Why
The SessionStart hook runs the summary in every session (`.claude/settings.json:83`).
Each session runs `-TaskId` before it starts or edits a card (`CLAUDE.md:217`, `scripts/task.ps1:1043`).
Both modes run git status in every worktree, so a repository's filter or fsmonitor program ran because the probe looked.

## Supersedes
With T0-LIVE-WORK-FILTERS-HOOK, this card replaces T0-LIVE-WORK-GIT-FILTERS (owner ruling "split", 2026-12-13).
It takes the probe half of its A1, A2 and A3, and covers the `-TaskId` mode too.
Row 1 of Mutants is the legacy mutant for the probe.

## How
- The script sets `$script:LiveWorkNoFilter = $true` with the deadline (`scripts/live-work.ps1:370` on 46ec2052), so every git call of both modes gets the options.
- The summary's deadline case used a slow core.fsmonitor program (`:236-243`), which R1 turns off. It now uses the slow attributes file of T0-LIVE-WORK-FILTERS-HOOK on wtB.
- Two new cases set the marker programs of T0-LIVE-WORK-FILTERS-HOOK on wtA. They run the summary and then `-TaskId T9-DEMO`, and check the marker after each run.

## Size estimate
The prototype on top of T0-LIVE-WORK-FILTERS-HOOK changes 25 lines: 15 added and 10 deleted.
The budget of 32 is at least 1.25 times that count.

## DoD time
The DoD took 1639 s here on a loaded machine. Gate 15 alone took 803 s, and 537 s on base.
`loopDod.timeoutMs` in `aidlc.config.json` is 2700000, so aidlc stops a DoD after 45 minutes.

## Mutants (hygiene)

| Mutant | Case that must fail |
|---|---|
| the script does not set `$script:LiveWorkNoFilter` | A1 and A2 cases |
| the switch is set only for the summary | A2 case |
| the summary's deadline case sets no slow attributes file on wtB | the summary's deadline case |

## Selftest before merge
`CLAUDE.md:156` says that a targeted DoD does not replace the full selftest of Tier S acceptance. aidlc computes tier S for this card.
Run `pwsh -NoProfile -File scripts/selftest.ps1` from the card worktree on the candidate commit, with the PowerShell tool (L17).
The run is not part of `dod_command`, because it takes hours.
Start the run in the background and wait for its end.
If a gate fails, select that gate or its documented region with `-Only`.
Run the same selection on the candidate and the card's base commit in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only failures reproduced at the same check with matching diagnostic conditions; list any ignored timing or temporary-path differences.
Do not exempt an entire gate because one check already fails on base.
Record checks skipped after a failure as unverified.
Any other failure stops the card for an owner ruling.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `[LIVE-WORK-SELF-CHECK-PASS]`, `[SELFTEST-ONLY-PASS] gates=1,7,10,15` and `[DOD-PASS]`.

## PR summary

### What
The live-work probe turns core.fsmonitor and each configured filter driver off for every git call of its summary and `-TaskId` modes.

### Why / Intent
Both modes ran a repository's filter and fsmonitor programs by looking at a worktree.

### How / Behaviour
The script sets the switch that T0-LIVE-WORK-FILTERS-HOOK added. The summary's deadline case waits on an attributes file no one writes.

### System impact
A file whose time changed counts as uncommitted when only its clean filter makes it match the commit.
A worktree whose required filter fails is now read: before, the summary reported it unknown and `-TaskId` exited 2.

### Security
The probe runs fewer programs that a repository configures. A submodule's own filter drivers still run.

### Tests and review
Two new self-check cases and a rewritten deadline case. The full local selftest runs before merge, and R3 reviews the diff.

### Risk
Low. Each probed directory costs one more git process inside the summary's 10 s budget.

### Ownership
The aidlc loop delivers this card.

### Docs
The probe's `.SYNOPSIS` states the change. It also says what git can still run or fetch on its own.

## Attempt evidence

Base `dafb968d`. RED commit `b36b0be9` (self-check part only). Code commit `14a1de07`.
Windows 11, PowerShell 7. Logs: `_local/lanes/T0-LIVE-WORK-FILTERS-PROBE/` in the main checkout.

| Item | Proof | Result |
|---|---|---|
| A4 (RED) | `pwsh -NoProfile -File scripts/live-work.ps1 -SelfCheck` on `b36b0be9` | exit 1, `[LIVE-WORK-SELF-CHECK-FAIL] 2 of 178 cases failed`: only the A1 and A2 cases fail their assertions. The rewritten deadline case passes. Log `red.txt` |
| A1-A3 | `dod_command` in the card worktree, run by `aidlc card attempt` after the delegated ruling | attempt 1 on `ebfc92b0`: exit 0 in 1257 s, `[GATE-RESULT-SUMMARY] failed=none ran=4`, `[SELFTEST-ONLY-PASS] gates=1,7,10,15`, `[DOD-PASS]`. The repair attempt reruns it; its receipt records the result |
| A5 | `.SYNOPSIS` lines 4-8 of `scripts/live-work.ps1` | reviewer verifies against the diff |
| A6 full run 1 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` in the card worktree on `61aeea56` | exit 1 in 1699 s, `selftest: FAIL`. Only shard 17post failed: `T37-CIGATE/DEADLINE: git-fetch-hang ... (exit=1, tag=[CI-GATE-TIMEOUT], started=, completed=False, alive=False, hangSec=999, allSec=23.9, merge=False)`. The other four shards print `failed=none`. Log `selftest-1.txt` |
| A6 17post, candidate | `pwsh -NoProfile -File scripts/selftest.ps1 -Only 17post` in scratch clone `D:/k/lwfp-cand` on `61aeea56` | exit 1 in 807 s, `[GATE-RESULT] 17post FAIL 800s`: `T37-CIGATE/DEADLINE: git-revparse-hang ... (exit=1, tag=[CI-GATE-TIMEOUT], started=, completed=False, alive=False, hangSec=999, allSec=24.4, merge=False)`. Log `17post-cand.txt` |
| A6 17post, base | The same command in scratch clone `D:/k/lwfp-base` on base `dafb968d` | exit 0 in 1403 s, `[GATE-RESULT] 17post PASS 1396.4s`, `[SELFTEST-ONLY-PASS] gates=17post`; `T37-CIGATE/DEADLINE OK`. Log `17post-base.txt` |
| A6 17post, candidate rerun | `pwsh -NoProfile -File scripts/selftest.ps1 -Only 17post` in scratch clone `D:/k/lwfp-cand` on `61aeea56` (clean), alone under the Gradle gate, 05:59Z to 06:16Z | exit 0 in 984 s, `[GATE-RESULT] 17post PASS 978.8s`, `[GATE-RESULT-SUMMARY] failed=none`, `[SELFTEST-ONLY-PASS] gates=17post`. `T37-CIGATE/DEADLINE OK`, `T37-CIGATE/WORKFLOW-BINDING OK`, the five TD134 checks OK, both gate 15t checks OK. Explicit skips, the same as on base: 17aa(8) (`[SELFTEST-POSTINIT-R3-FIXTURE-SKIP]`), `[META-SKIP] 17ad`, `[META-SKIP] 17ad'`. Log `17post-rerun.txt` |
| A6 full run 2 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` in the card worktree on `ebfc92b0`, alone under the Gradle gate, 06:49Z to 07:10Z. `ebfc92b0` changes only this card file against `61aeea56` | exit 0 in 1255 s, `[SELFTEST-PARALLEL] 5 分片退出码全 0 · 并集恒等全 17 闸`, `selftest: PASS`. Each of the five shards prints `failed=none`; `[GATE-RESULT] 17post PASS 1217.2s` with `T37-CIGATE/DEADLINE OK` and `T37-CIGATE/WORKFLOW-BINDING OK`. It prints 27 explicit skip lines, the same count as full run 1. Log `selftest-2.txt` |

Mutants: one exact replacement per copy, in scratch copies under `D:/k/probe-mut/`, each run with `live-work.ps1 -SelfCheck` on `14a1de07`.
The unchanged copy passed: `[LIVE-WORK-SELF-CHECK-PASS] 178 cases`, exit 0.

| Mutant | Result |
|---|---|
| the script does not set `$script:LiveWorkNoFilter` | exit 1, 2 failed: the A1 and A2 cases |
| the switch is set only for the summary | exit 1, 1 failed: the A2 case |
| the summary's deadline case sets no slow attributes file on wtB (`core.attributesFile none`) | exit 1, 1 failed: the deadline case |

Guard sweep: the change adds one guard, the switch set with the deadline for both modes. Its two loosened forms are rows 1 and 2 above.

Base comparison of gate 17post:
- The candidate and base runs ran at the same time, 05:22Z to 05:46Z, under the Gradle gate.
- `T37-CIGATE/DEADLINE` failed on the candidate twice, at two different hang points (`git-fetch-hang`, `git-revparse-hang`). It passed on base.
- Ignored differences: run times and temporary fixture paths under `%TEMP%`.
- Unverified on the candidate runs: the checks after `T37-CIGATE/DEADLINE` in shard 17post.
- Result: the failure does not meet the base-comparison conditions. Under Selftest before merge, it stops the card for an owner ruling.
- The isolated candidate rerun passed afterwards (row "A6 17post, candidate rerun"). It is separate evidence and does not change the two failed runs or their unverified checks.

Owner ruling (delegated):
The owner delegated decisions on 2026-12-14 in session 462b5ede: "any decission disscuss with codex and go". Codex gpt-6-astra decided RERUN-FIRST under that delegation. Ruling text, verbatim:

> Under the owner's delegation of 2026-12-14, session 462b5ede, this ruling applies only after `pwsh -NoProfile -File scripts/selftest.ps1 -Only 17post` passes on candidate `61aeea56`, or its verified code-identical evidence head, alone under the shared gate. Record the actual commit, command, log, exit code and result lines. Upon that pass, accept the two recorded T37-CIGATE/DEADLINE failures as host-load fixture timeouts for proceeding to card attempt: full run `selftest-1.txt` failed at `git-fetch-hang` in 1699 s; `17post-cand.txt` failed at `git-revparse-hang` in 807 s; base `dafb968d` passed in `17post-base.txt` in 1403 s. Neither failure satisfies the matching-base conditions. Preserve both failed runs and their unverified checks, including WORKFLOW-BINDING, the five TD134 checks, both gate 15t checks, and every explicitly skipped check. A later pass supplies separate evidence; it does not change those historical results. This ruling resolves only these recorded failures. It neither declares the full selftest green nor replaces full Tier-S acceptance, DoD, R3, CI or integrated acceptance. If the isolated rerun fails, stop for the owner; no repeated retries or broader exemption is authorized.

Codex's basis: the card requires matching base diagnostics (Selftest before merge). HOOK's acceptance relied on passing full runs of its candidate code; this card had none, so one isolated rerun was needed.
The condition held: the rerun on `61aeea56` passed alone under the gate.

A6 result: full run 2 completed and passed on the candidate code, so it reports no failure to compare with base.
Full run 1 and the first 17post candidate run stay failed, with their unverified checks as recorded above.

R3 decision 1 (block, F1 `full-selftest-acceptance-gap`): A6 needed a full selftest that passed.
Repair: full run 2 above. The repair changes only this card file and adds no code, so it handles no new input form or failure path.
