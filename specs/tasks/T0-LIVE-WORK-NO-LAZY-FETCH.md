---
id: T0-LIVE-WORK-NO-LAZY-FETCH
title: The live-work probe and the dirty-worktree hook make git fetch no object that a partial clone lacks
status: todo
depends_on: [T0-LIVE-WORK-CARD-FALLBACK]
parallelizable_with: []
allow_paths:
  - scripts/live-work.ps1
  - .claude/hooks/guard-dirty-worktree.ps1
  - specs/tasks/T0-LIVE-WORK-NO-LAZY-FETCH.md
requirements:
  - R1. WHEN Invoke-LiveWorkGitRaw starts git, the probe shall set GIT_NO_LAZY_FETCH=1 in that process, a plain configuration lookup included.
  - R2. IF a git call of the summary needs an object that a partial clone lacks, THEN the probe shall report that worktree [LIVE-WORK-UNKNOWN] and print no [LIVE-WORK-NONE].
  - R3. IF the -TaskId mode needs the blob of a card that the base of a partial clone lists, THEN the probe shall print [LIVE-WORK-PROBE-FAIL] naming the card and exit 2.
  - R4. WHEN the base tree of a partial clone lists no card, the -TaskId mode shall read the card from -RepoPath.
  - R5. IF the hook's git status of a worktree needs an object that a partial clone lacks, THEN the hook shall leave that command unasked and still print each ask found before it.
  - R6. The probe's help and the hook's header shall state that git fetches no object a partial clone lacks, and that a git call that needs one fails.
forbid:
  - Adding a fetch, a push or another network call to the probe or the hook
  - Adding a write to a worktree, branch, ref or file to the probe or the hook
  - Changing which git commands the hook asks about, or making the hook deny
non_goals:
  - "The card read of the -TaskId mode. T0-LIVE-WORK-CARD-FALLBACK changes it."
  - "A filter driver that only a submodule's own configuration defines (issue 571)."
  - "The time budgets of the -BudgetSec 6 kill case and the [LIVE-WORK-STALE] count=3 case."
diagnosis:
  root_cause: Invoke-LiveWorkGitRaw starts git without GIT_NO_LAZY_FETCH, so git fetches a missing object from the promisor remote.
  same_class: The hook runs git only through Invoke-LiveWorkGitRaw. The self-check fixture's own git commands are not probe calls.
acceptance:
  - "A1 [R1] [R2] The self-check case 'summary: a partial clone whose git status needs a tree it lacks is [LIVE-WORK-UNKNOWN], and git fetches nothing' passes (dod)."
  - "A2 [R1] [R3] The self-check case 'overlap: a card whose blob a partial clone lacks exits 2, and git fetches nothing' passes (dod)."
  - "A3 [R4] The self-check case 'overlap: a card the base of a partial clone lacks is read from -RepoPath, and git fetches nothing' passes (dod)."
  - "A4 [R1] [R5] The self-check case 'hook: a partial clone whose git status needs a tree it lacks is left unasked, the earlier ask is printed, and git fetches nothing' passes (dod)."
  - "A5 Every other self-check case passes (dod)."
  - "A6 [R1] RED first: with only the self-check part of the change on this card's base, the cases of A1, A2 and A4 fail. Attempt evidence holds the failing lines."
  - "A7 [R6] The .SYNOPSIS of scripts/live-work.ps1 and the header of .claude/hooks/guard-dirty-worktree.ps1 make the statement of R6 (reviewer-verified against the diff)."
  - "A8 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: pwsh -NoProfile -Command "if (-not (Select-String -LiteralPath scripts/live-work.ps1 -SimpleMatch -Quiet -Pattern 'summary: a partial clone whose git status needs a tree it lacks is [LIVE-WORK-UNKNOWN], and git fetches nothing')) { Write-Host '[DOD-FAIL] no self-check case for the summary and a partial clone'; exit 1 }; if (-not (Select-String -LiteralPath scripts/live-work.ps1 -SimpleMatch -Quiet -Pattern 'hook: a partial clone whose git status needs a tree it lacks is left unasked, the earlier ask is printed, and git fetches nothing')) { Write-Host '[DOD-FAIL] no self-check case for the hook and a partial clone'; exit 1 }; exit 0" && pwsh -NoProfile -File scripts/live-work.ps1 -SelfCheck && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7,10 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The self-check prints [LIVE-WORK-SELF-CHECK-PASS], gates 1, 7 and 10 print [SELFTEST-ONLY-PASS] gates=1,7,10, and the command prints [DOD-PASS]. On base it exits 1 at once with [DOD-FAIL] no self-check case for the summary and a partial clone.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in scratch copies outside the repository, one mutant per copy, as the section Mutants lists. Each must make a named self-check case fail, and an unchanged copy must pass.
doc_sync: None after merge.
---

# T0-LIVE-WORK-NO-LAZY-FETCH

## Deliverable
Every git call of the live-work probe and the dirty-worktree hook sets `GIT_NO_LAZY_FETCH=1` (issue #572, card 2 of 2).
Git then fetches no object that a partial clone lacks, and a git call that needs one fails.
Changed: one line of `Invoke-LiveWorkGitRaw`, the probe's `.SYNOPSIS` and the hook's header. New: four self-check cases.

## Why
Issue #572 is a follow-up of T0-LIVE-WORK-FILTERS-HOOK and T0-LIVE-WORK-FILTERS-PROBE.
In a partial clone, git fetches a missing object from the promisor remote when a command needs it.
The probe's `git status`, `git diff --name-only` and card read can need such objects, and so can the hook's `git status`.
Those two cards forbid adding a network call, and this fetch is one that git starts on its own.
The SessionStart hook runs the summary in every session (`.claude/settings.json:83`).

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides.
Every subprocess of `Invoke-LiveWorkGitRaw` sets `GIT_NO_LAZY_FETCH=1`, the plain configuration lookups included.
A worktree whose git call needs a missing object is `[LIVE-WORK-UNKNOWN]` in the summary, and `-TaskId` exits 2.
The hook keeps its best-effort error rule: a failed check adds no ask, and the asks found before it are printed.
The probe reads the card from `-RepoPath` only when the base tree lists no card, as T0-LIVE-WORK-CARD-FALLBACK makes it.

## How
- `$psi.Environment['GIT_NO_LAZY_FETCH'] = '1'` joins `LIVE_WORK_NO_FILTER` in `Invoke-LiveWorkGitRaw` (`scripts/live-work.ps1:57` on 2c7b3571).
- The hook dot-sources the probe and runs git only through `Invoke-LiveWorkGitRaw`, so its code does not change.
- Git 2.45 and later read `GIT_NO_LAZY_FETCH` (`RelNotes/2.45.0`). A child git process inherits it.
- A drafter test on git 2.56.1 showed that the child `git status` of a submodule then fetches nothing either.
- The fixture clones the self-check's bare origin twice without a checkout: pcB with `--filter=blob:none`, pcT with `--filter=tree:0`.
- The origin sets `uploadpack.allowFilter`. Each clone names `mark.sh` as `remote.origin.uploadpack`, so a lazy fetch writes the marker and fails.
- The summary runs on pcT with `-BudgetSec 60`, so the case does not depend on the 10 s default.
- `-TaskId T9-DEMO` runs on pcB, whose base tree lists the card but lacks its blob.
- `-TaskId T9-PCL` runs on pcB with a copy of the card in pcB, which the base does not list.
- The hook gets `git -C <wtA> reset --hard; git -C <pcT> reset --hard`. It must ask about wtA only.

## Size estimate
The prototype on top of T0-LIVE-WORK-CARD-FALLBACK changes 25 lines: 21 added and 4 deleted.
`scripts/live-work.ps1` takes 19 added and 4 deleted lines, and the hook header takes 2 added lines.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 991 s here, while another session ran a full selftest and the CPU stayed near 94%.
Gate 15 is left out of the DoD. The full selftest of A8 runs it.

## Load-sensitive cases
Two self-check cases depend on time: the `-BudgetSec 6` kill case and the `[LIVE-WORK-STALE] count=3` case.
On master 6b21a806 both failed once at 100% CPU and passed on a rerun (issue #572, comment of 2026-12-20).
This card does not change them.
IF either case fails while the machine is loaded, THEN the lane reruns the self-check before it treats the failure as its own defect.
If either failure repeats, the lane follows the base-comparison procedure in Selftest before merge. Repetition alone does not establish a candidate defect.

## Mutants (hygiene)

| Mutant | Case that must fail |
|---|---|
| M1 `Invoke-LiveWorkGitRaw` drops `GIT_NO_LAZY_FETCH` | A1, A2 and A4 cases |
| M2 `GIT_NO_LAZY_FETCH` is `0` | A1, A2 and A4 cases |

Guard sweep: the change adds one guard, the environment variable. M1 is its loosened form.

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
Prototype of 2026-12-20 in a scratch worktree on origin/master 2c7b3571 plus the T0-LIVE-WORK-CARD-FALLBACK prototype, Windows 11, git 2.56.1, PowerShell 7.6.
- RED, self-check part only: exit 1, `[LIVE-WORK-SELF-CHECK-FAIL] 3 of 187 cases failed`. Only the A1, A2 and A4 cases fail.
- The A3 case passes on base too: there the base tree lists no card, so git needs no missing object.
- A diagnostic fixture of the same shape showed the cause. The base probe and hook wrote the fetch marker in the A1, A2 and A4 runs.
- GREEN: exit 0, `[LIVE-WORK-SELF-CHECK-PASS] 187 cases`.
- DoD: exit 0 in 991 s, `[LIVE-WORK-SELF-CHECK-PASS] 187 cases`, `[SELFTEST-ONLY-PASS] gates=1,7,10` and `[DOD-PASS]`.
- DoD on base: exit 1 at once, `[DOD-FAIL] no self-check case for the summary and a partial clone`.
- Mutants M1 and M2: each exits 1, and only the A1, A2 and A4 cases fail. The unchanged copy passes 187 cases.

Card run of 2026-12-22. RED commit 25c25b54, GREEN commit 8d60fd9d, base sync merge 4b866419 of origin/master 5ec6c51d.

| Item | Proof | Result |
|---|---|---|
| A1 | `live-work.ps1 -SelfCheck`, summary partial-clone case | pass in the DoD |
| A2 | `live-work.ps1 -SelfCheck`, overlap blob case | pass in the DoD |
| A3 | `live-work.ps1 -SelfCheck`, overlap -RepoPath case | pass in the DoD |
| A4 | `live-work.ps1 -SelfCheck`, hook partial-clone case | pass in the DoD |
| A5 | the `dod_command` | exit 0, `[LIVE-WORK-SELF-CHECK-PASS] 187 cases`, `[SELFTEST-ONLY-PASS] gates=1,7,10`, `[DOD-PASS]` |
| A6 | `live-work.ps1 -SelfCheck` on 25c25b54 | exit 1, `[LIVE-WORK-SELF-CHECK-FAIL] 3 of 187 cases failed`: A1, A2 and A4 |
| A7 | diff of the `.SYNOPSIS` and the hook header | reviewer-verified in R3 |
| A8 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 4b866419, 08:45Z to 09:58Z | exit 0 in 4362 s, `selftest: PASS` |

A8 detail: all 5 shards exit 0, and each gate prints `[GATE-RESULT] <gate> PASS`.
The 17post shard prints `T37-CIGATE/DEADLINE OK (git-fetch-hang hang 61.7s, all 90.6s; git-revparse-hang hang 52.6s, all 88.6s, deadline 90s)`.
No gate failed, so the run needed no base comparison. The commit after 4b866419 changes only this card file.

## PR summary

### What
The live-work probe and the dirty-worktree hook no longer make git fetch an object that a partial clone lacks.

### Why / Intent
Issue #572: git fetched a missing object from the promisor remote when a probe or hook git call needed it.

### How / Behaviour
Every git call sets `GIT_NO_LAZY_FETCH=1`. A call that needs a missing object fails, as other git errors do.

### System impact
`scripts/live-work.ps1` and the hook's header. In a partial clone, a worktree can now be `[LIVE-WORK-UNKNOWN]` or go unasked.

### Security
The probe and the hook disable the automatic fetch of missing objects by git.

### Tests and review
Four new self-check cases with local partial clones. The full local selftest runs before merge, and R3 reviews the diff.

### Risk
Low. One environment variable on each git call.

### Ownership
Card T0-LIVE-WORK-NO-LAZY-FETCH, issue #572.

### Docs
The probe's `.SYNOPSIS` and the hook's header state the change.
