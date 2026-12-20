---
id: T0-LIVE-WORK-CARD-FALLBACK
title: The live-work probe reads a card from the checkout only when the base tree lists no such card
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - scripts/live-work.ps1
  - specs/tasks/T0-LIVE-WORK-CARD-FALLBACK.md
requirements:
  - R1. WHEN the -TaskId mode reads the card, the probe shall read the copy in -RepoPath only after git ls-tree of the base succeeds and lists no specs/tasks/<id>.md.
  - R2. IF the base tree lists the card but git cannot read its blob, THEN the probe shall print a [LIVE-WORK-PROBE-FAIL] line naming the card and exit 2.
  - R3. IF git cannot read the base tree that would list the card, THEN the probe shall print a [LIVE-WORK-PROBE-FAIL] line and exit 2.
  - R4. WHILE -RepoPath is a subdirectory of the checkout, the probe shall look up specs/tasks/<id>.md from the root of the base tree.
  - R5. The probe's help shall state that the card is read from the base, and from -RepoPath only when the base tree lists no such file.
forbid:
  - Adding a fetch, a push or another network call to the probe
  - Adding a write to a worktree, branch, ref or file to the probe
  - Changing the summary mode or the dirty-worktree hook
non_goals:
  - "A lazy fetch in a partial clone. Card T0-LIVE-WORK-NO-LAZY-FETCH sets GIT_NO_LAZY_FETCH=1 (issue 572)."
  - "A filter driver that only a submodule's own configuration defines (issue 571)."
  - "The time budgets of the -BudgetSec 6 kill case and the [LIVE-WORK-STALE] count=3 case."
diagnosis:
  root_cause: The card read takes any failed git show of the base as absence and then reads the copy in -RepoPath.
  same_class: No other probe call falls back to the checkout. Every other git error fails the probe.
acceptance:
  - "A1 [R2] The self-check case 'overlap: a card on the base whose blob git cannot read exits 2, and the copy in -RepoPath is not read' passes (dod)."
  - "A2 [R3] The self-check case 'overlap: a base whose tree git cannot read exits 2, and the copy in -RepoPath is not read' passes (dod)."
  - "A3 [R4] The self-check case 'overlap: run in a subdirectory, the probe reads the card from the base' passes (dod)."
  - "A4 [R1] Every other self-check case passes, 'overlap: a card the base lacks is read from the caller's tree' included (dod)."
  - "A5 [R2] [R3] RED first: with only the self-check part of the change on this card's base, the cases of A1 and A2 fail. Attempt evidence holds the failing lines."
  - "A6 [R5] The help of scripts/live-work.ps1 makes the statement of R5 (reviewer-verified against the diff)."
  - "A7 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: pwsh -NoProfile -Command "if (-not (Select-String -LiteralPath scripts/live-work.ps1 -SimpleMatch -Quiet -Pattern 'overlap: a card on the base whose blob git cannot read exits 2, and the copy in -RepoPath is not read')) { Write-Host '[DOD-FAIL] no self-check case for an unreadable card blob on the base'; exit 1 }; if (-not (Select-String -LiteralPath scripts/live-work.ps1 -SimpleMatch -Quiet -Pattern 'overlap: a base whose tree git cannot read exits 2, and the copy in -RepoPath is not read')) { Write-Host '[DOD-FAIL] no self-check case for an unreadable base tree'; exit 1 }; exit 0" && pwsh -NoProfile -File scripts/live-work.ps1 -SelfCheck && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7,10 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The self-check prints [LIVE-WORK-SELF-CHECK-PASS], gates 1, 7 and 10 print [SELFTEST-ONLY-PASS] gates=1,7,10, and the command prints [DOD-PASS]. On base it exits 1 at once with [DOD-FAIL] no self-check case for an unreadable card blob on the base.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in scratch copies outside the repository, one mutant per copy, as the section Mutants lists. Each must make a named self-check case fail, and an unchanged copy must pass.
doc_sync: None after merge.
---

# T0-LIVE-WORK-CARD-FALLBACK

## Deliverable
The `-TaskId` mode of `scripts/live-work.ps1` reads a checkout card only after a successful base-tree lookup proves absence (issue #572, card 1 of 2).
A card or base tree that git cannot read fails the probe with exit 2.
Changed: the card read of `Get-LiveWorkOverlap` and one help sentence. New: three self-check cases.

## Why
Issue #572 is a follow-up of T0-LIVE-WORK-FILTERS-HOOK and T0-LIVE-WORK-FILTERS-PROBE.
The probe reads the card with `git show <base>:specs/tasks/<id>.md` (`scripts/live-work.ps1:196` on 2c7b3571).
Any failure of that call sends it to the copy in `-RepoPath` (`:198`), and that copy can differ from the base.
In a partial clone, `git show` fails when git cannot fetch the card's missing blob or tree. A damaged object store fails it too.
Without the base tree, `git show` reports the path as absent, so its exit code cannot tell absence from a read failure.
Before a session starts or edits a card, it runs `scripts/live-work.ps1 -TaskId <id>`, as `CLAUDE.md:217` requires.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides.
A successful base-tree lookup must show the card absent before the probe reads the checkout copy.
A card blob or tree that git cannot read gives the existing probe failure: `[LIVE-WORK-PROBE-FAIL]` and exit 2.
This card comes first. T0-LIVE-WORK-NO-LAZY-FETCH then sets `GIT_NO_LAZY_FETCH=1`.

## How
- `git ls-tree --full-tree --object-only <base> -- specs/tasks/<id>.md` reads trees only. It exits 0 with no line when the card is absent.
- `Invoke-LiveWorkGit` runs it, so a tree that git cannot read throws the usual probe failure.
- `--full-tree` matches the path from the root of the base tree, as `git show <base>:<path>` did. Without it, a subdirectory as `-RepoPath` finds no card.
- `git cat-file blob <id>` reads the blob that `ls-tree` named, so the read uses the object that the lookup identified.
- A failed `cat-file` throws `[LIVE-WORK-PROBE-FAIL] the card specs/tasks/<id>.md on <base> cannot be read in <dir>`.
- The fixture adds base `lw-lost` to the self-check: origin/master plus a card T9-LOST whose blob git never stored.
- It writes that tree through a temporary index (`update-index --cacheinfo`, `write-tree --missing-ok`), then `commit-tree`.
- `$main` holds another T9-LOST that names `src/app.txt`, which wtA changes. The base probe reads it and exits 3.
- The second run follows the removal of the `specs/tasks` tree object of `lw-lost`. The fixture then deletes the branch.
- The third case runs `-TaskId T9-DEMO` with `-RepoPath $main/src` and expects the wtA overlap.

## Size estimate
The prototype on 2c7b3571 changes 26 lines of `scripts/live-work.ps1`: 22 added and 4 deleted.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 625 s here, while other lanes kept the CPU near 94%.
Gate 15 is left out of the DoD. The full selftest of A7 runs it.

## Load-sensitive cases
Two self-check cases depend on time: the `-BudgetSec 6` kill case and the `[LIVE-WORK-STALE] count=3` case.
On master 6b21a806 both failed once at 100% CPU and passed on a rerun (issue #572, comment of 2026-12-20).
This card does not change them.
IF either case fails while the machine is loaded, THEN the lane reruns the self-check before it treats the failure as its own defect.
If either failure repeats, the lane follows the base-comparison procedure in Selftest before merge. Repetition alone does not establish a candidate defect.

## Mutants (hygiene)

| Mutant | Case that must fail |
|---|---|
| M1 a failed `git ls-tree` of the base counts as no card (`Invoke-LiveWorkGitRaw`, exit code ignored) | A2 case |
| M2 the throw on a failed `git cat-file` of the card is deleted | A1 case |
| M3 `git ls-tree` drops `--full-tree` | A3 case |

Guard sweep: the change adds three guards, the `ls-tree` exit check, the `cat-file` exit check and `--full-tree`. M1, M2 and M3 are their loosened forms.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. aidlc computes tier S for this card.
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
Prototype of 2026-12-20 in a scratch worktree on origin/master 2c7b3571, Windows 11, git 2.56.1, PowerShell 7.6.
- RED, self-check part only: exit 1, `[LIVE-WORK-SELF-CHECK-FAIL] 2 of 183 cases failed`. Only the A1 and A2 cases fail.
- A diagnostic fixture of the same shape showed the cause. The base probe read the checkout copy and exited 3 in both runs.
- GREEN: exit 0, `[LIVE-WORK-SELF-CHECK-PASS] 183 cases`.
- DoD: exit 0 in 625 s, `[LIVE-WORK-SELF-CHECK-PASS] 183 cases`, `[SELFTEST-ONLY-PASS] gates=1,7,10` and `[DOD-PASS]`.
- DoD on base: exit 1 at once, `[DOD-FAIL] no self-check case for an unreadable card blob on the base`.
- Mutants M1, M2 and M3: each exits 1, and only its own case of the Mutants table fails. The unchanged copy passes 183 cases.

Card run of 2026-12-20 on base origin/master 6cff900f, Windows 11, git 2.56.1, PowerShell 7.6.
- RED, commit 48e5532d (self-check part only): `pwsh -NoProfile -File scripts/live-work.ps1 -SelfCheck` exit 1 in 245 s.
  `LIVE-WORK-FAIL: overlap: a card on the base whose blob git cannot read exits 2, and the copy in -RepoPath is not read`
  `LIVE-WORK-FAIL: overlap: a base whose tree git cannot read exits 2, and the copy in -RepoPath is not read`
  `[LIVE-WORK-SELF-CHECK-FAIL] 2 of 183 cases failed`
- Full selftest, commit d0c43356: `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` exit 0 in 1680 s.
  `[SELFTEST-PARALLEL] 5 分片退出码全 0` and `selftest: PASS`. No gate failed, so no base comparison ran.
- Later commits change only this card file.
- Mutants on a copy of d0c43356 outside the repository: the unchanged copy passes 183 cases. M1 fails only the A2 case, M2 only the A1 case, M3 only the A3 case.

| Item | Proof | Result |
|---|---|---|
| A1, A2, A3, A4 | `dod_command`, self-check part | exit 0 in 560 s: `[LIVE-WORK-SELF-CHECK-PASS] 183 cases`, `[SELFTEST-ONLY-PASS] gates=1,7,10`, `[DOD-PASS]` |
| A5 | RED run above, commit 48e5532d | the A1 and A2 cases fail, 2 of 183 |
| A6 | help line in `scripts/live-work.ps1`, reviewer-verified | R3 |
| A7 | full selftest above, commit d0c43356 | `selftest: PASS` |

## PR summary

### What
The live-work probe reads a card from the checkout only when the base tree lists no such card.

### Why / Intent
Issue #572: a failed `git show` of the base card, as in a partial clone, made the probe read a checkout copy that can differ.

### How / Behaviour
`git ls-tree --full-tree` decides absence. `git cat-file blob` reads the card. A failure of either exits 2.

### System impact
`scripts/live-work.ps1` only. The summary mode does not change.

### Security
The probe no longer substitutes card text that the base does not hold.

### Tests and review
Three new self-check cases. The full local selftest runs before merge, and R3 reviews the diff.

### Risk
Low. One read path of the `-TaskId` mode.

### Ownership
Card T0-LIVE-WORK-CARD-FALLBACK, issue #572.

### Docs
The probe's help states the change.
