---
id: T0-LIVE-WORK-SUBMODULE-DISCOVERY
title: The live-work probe lists the populated submodule repositories under a directory, nested ones included
status: todo
depends_on: [T0-LIVE-WORK-NO-LAZY-FETCH]
parallelizable_with: []
allow_paths:
  - scripts/live-work.ps1
  - specs/tasks/T0-LIVE-WORK-SUBMODULE-DISCOVERY.md
requirements:
  - R1. WHEN Get-LiveWorkSubmodules reads a directory, the probe shall take each gitlink (mode 160000) of that directory's index from NUL-delimited git ls-files -z --stage output.
  - R2. WHEN a gitlink directory is the top of its own repository, the probe shall return that directory, followed by the populated submodules inside it at any depth.
  - R3. IF a gitlink directory is missing, or git rev-parse --show-prefix there prints a path inside an enclosing repository, THEN the probe shall skip that gitlink.
  - R4. IF a discovery git call fails, THEN the probe shall throw [LIVE-WORK-PROBE-FAIL], and callers shall abort rather than use incomplete discovery output.
  - R5. WHILE $script:LiveWorkNoFilter is set, each git call of the discovery shall run with the options of Get-LiveWorkNoFilterArgs, so no core.fsmonitor program runs.
forbid:
  - Adding a fetch, a push or another network call to the probe
  - Adding a write to a worktree, branch, ref or file to the probe
  - Changing the git calls of the summary, the -TaskId mode or the dirty-worktree hook
  - Passing --ignore-submodules to a git call
non_goals:
  - "Turning off a submodule's filter drivers in git status, and the help and hook header. Card T0-LIVE-WORK-SUBMODULE-FILTERS does that (issue 571, card 2 of 2)."
  - "A nested repository that the index does not hold as a gitlink. The function does not list it, and git status shows it as untracked without a child git status."
  - "The time budgets of the -BudgetSec 6 kill case and the [LIVE-WORK-STALE] count=3 case (issue 661)."
acceptance:
  - "A1 [R1] [R2] [R5] The self-check case 'library: submodule discovery lists each populated submodule repository, a nested one included, and runs no core.fsmonitor program' passes (dod)."
  - "A2 [R3] The self-check case 'library: submodule discovery skips a gitlink whose directory is uninitialized or missing' passes (dod)."
  - "A3 [R4] The self-check case 'library: a git error in submodule discovery throws, so no partial list is returned' passes (dod)."
  - "A4 Every other self-check case passes (dod)."
  - "A5 [R1] [R2] [R3] [R4] RED first: with only the self-check part of the change on this card's base, the cases of A1, A2 and A3 fail. Attempt evidence holds the failing lines."
  - "A6 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: pwsh -NoProfile -Command "if (-not (Select-String -LiteralPath scripts/live-work.ps1 -SimpleMatch -Quiet -Pattern 'library: submodule discovery lists each populated submodule repository, a nested one included, and runs no core.fsmonitor program')) { Write-Host '[DOD-FAIL] no self-check case for submodule discovery'; exit 1 }; if (-not (Select-String -LiteralPath scripts/live-work.ps1 -SimpleMatch -Quiet -Pattern 'library: a git error in submodule discovery throws, so no partial list is returned')) { Write-Host '[DOD-FAIL] no self-check case for a submodule discovery error'; exit 1 }; exit 0" && pwsh -NoProfile -File scripts/live-work.ps1 -SelfCheck && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7,10 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The self-check prints [LIVE-WORK-SELF-CHECK-PASS], gates 1, 7 and 10 print [SELFTEST-ONLY-PASS] gates=1,7,10, and the command prints [DOD-PASS]. On base it exits 1 at once with [DOD-FAIL] no self-check case for submodule discovery.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in scratch copies outside the repository, one mutant per copy, as the section Mutants lists. Each must make a named self-check case fail, and an unchanged copy must pass.
doc_sync: None after merge.
---

# T0-LIVE-WORK-SUBMODULE-DISCOVERY

## Deliverable
`scripts/live-work.ps1` gains `Get-LiveWorkSubmodules`, which lists the populated submodule repositories under a directory, nested ones included (issue #571, card 1 of 2).
New: the function, a `Text` field on the result of `Invoke-LiveWorkGitRaw`, a nested-submodule fixture and three self-check cases.
No probe mode calls the function yet. Card T0-LIVE-WORK-SUBMODULE-FILTERS connects it to `git status`.

## Why
Issue #571 is a follow-up of T0-LIVE-WORK-FILTERS-HOOK and T0-LIVE-WORK-FILTERS-PROBE.
`Get-LiveWorkNoFilterArgs` reads the filter-driver names of the superproject only (`scripts/live-work.ps1:84` on 9178c5e0).
`git status` starts a child `git status` in each populated submodule, and that child runs the drivers that only the submodule configures.
To turn those drivers off, the probe first needs the list of submodule repositories that git status enters.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides.
The probe keeps the submodule's changes visible. Codex rejected `--ignore-submodules=all`, because it hides work the guard exists to find.
The probe discovers the indexed gitlinks recursively before the parent `git status`. This card builds that discovery.

## How
- `git ls-files -z --stage` lists the index of the directory. A record that starts with `160000 ` is a gitlink, and its path follows the tab.
- `Invoke-LiveWorkGitRaw` adds `Text`, the whole output. `Lines` splits at CR LF, so a path that holds one is read from `Text`.
- A gitlink in a merge conflict has one record per stage, so the function lists it once per stage.
- A missing gitlink directory is skipped. `git status` reports it as deleted and starts no child there.
- An uninitialized gitlink directory resolves to its enclosing repository. `git rev-parse --show-prefix` then prints a non-empty prefix, and the gitlink is skipped.
- Inside such a directory, `git ls-files` lists the gitlink itself as `./`, a drafter test on git 2.56.1 showed. Without the prefix check, the discovery would recurse there without end.
- A gitlink directory with an empty prefix is the top of its own repository. The function returns it, then recurses into it.
- Each call runs through `Invoke-LiveWorkGitRaw`: under the deadline, with `GIT_NO_LAZY_FETCH=1` and, with `$script:LiveWorkNoFilter` set, the options of `Get-LiveWorkNoFilterArgs`.
- A call past the deadline throws `[LIVE-WORK-PROBE-FAIL]` there. Card T0-LIVE-WORK-SUBMODULE-FILTERS tests that path through `git status`.
- A drafter test on git 2.56.1 showed that `git ls-files --stage` runs `core.fsmonitor` when no option turns it off.
- A failed `git ls-files` throws. `rev-parse` runs through `Invoke-LiveWorkGit`, which throws on any other exit than 0.
- The fixture: superproject `sp` holds gitlink `m1`. The index of `m1` holds `a.txt` and gitlink `m 2`, a clone of origin.
- The index of `m 2` adds gitlink `empty`, an uninitialized directory, and gitlink `gone`, which has no directory. `m 2` sets `core.fsmonitor` to `mark.sh`.
- The discovery case runs under a 60 s deadline, so mutant M2 fails it at the deadline instead of running without end.
- The error case replaces the index of `m1` with text for one call, then restores its bytes.

## Size estimate
The prototype changes 31 lines of `scripts/live-work.ps1`: 30 added and 1 deleted.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 844 s here, while two other self-checks and other lanes kept the CPU near 100%.
Gate 15 runs the probe inside its E2E fixture. It is left out of the DoD, and the full selftest of A6 runs it.

## Load-sensitive cases
Two self-check cases depend on time: the `-BudgetSec 6` kill case and the `[LIVE-WORK-STALE] count=3` case (issue #661).
This card does not change them.
IF either case fails while the machine is loaded, THEN the lane reruns the self-check before it treats the failure as its own defect.
If either failure repeats, the lane follows the base-comparison procedure in Selftest before merge. Repetition alone does not establish a candidate defect.

## Mutants (hygiene)

| Mutant | Case that must fail |
|---|---|
| M1 the exit check of `git ls-files` is deleted | A3 case |
| M2 the `rev-parse --show-prefix` check is deleted | A1 and A2 cases |
| M3 the `Test-Path` check of the gitlink directory is deleted | A1 and A2 cases |
| M4 the discovery does not recurse | A1, A2 and A3 cases |
| M5 `git ls-files` drops `-z` | A1 and A2 cases |
| M6 `git ls-files` runs with `-Plain` | A1 case |

Guard sweep: the change adds five guards: the `ls-files` exit check, the `Test-Path` check, the prefix check, `-z` and the `Get-LiveWorkNoFilterArgs` options. M1, M3, M2, M5 and M6 are their loosened forms.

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
Prototype of 2026-12-21 in a scratch worktree on origin/master 9178c5e0 plus the prototypes of T0-LIVE-WORK-CARD-FALLBACK and T0-LIVE-WORK-NO-LAZY-FETCH. Windows 11, git 2.56.1, PowerShell 7.6.
- RED, self-check part only: exit 1, `[LIVE-WORK-SELF-CHECK-FAIL] 3 of 190 cases failed`. Only the A1, A2 and A3 cases fail: `Get-LiveWorkSubmodules` does not exist there.
- GREEN: exit 0, `[LIVE-WORK-SELF-CHECK-PASS] 190 cases`.
- DoD: exit 0 in 844 s, `[LIVE-WORK-SELF-CHECK-PASS] 190 cases`, `[SELFTEST-ONLY-PASS] gates=1,7,10` and `[DOD-PASS]`.
- DoD on base: exit 1 at once, `[DOD-FAIL] no self-check case for submodule discovery`.
- Mutants: each of M1 to M6 exits 1, and exactly the cases the table names fail. The unchanged copy M0 passes 190 cases.

Card run of 2026-12-23, base f2d04314. RED commit 8b99fcd3, GREEN commit 37ec6369. Each self-check below ran on a scratch copy of the named commit.

| Item | Proof | Result |
|---|---|---|
| A1 | `live-work.ps1 -SelfCheck` on 37ec6369, submodule listing case | pass |
| A2 | `live-work.ps1 -SelfCheck` on 37ec6369, uninitialized or missing case | pass |
| A3 | `live-work.ps1 -SelfCheck` on 37ec6369, git error case | pass |
| A4 | `live-work.ps1 -SelfCheck` on 37ec6369 | exit 0, `[LIVE-WORK-SELF-CHECK-PASS] 190 cases` |
| A5 | `live-work.ps1 -SelfCheck` on 8b99fcd3 | exit 1, `[LIVE-WORK-SELF-CHECK-FAIL] 3 of 190 cases failed`: A1, A2 and A3 |
| A6 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 37ec6369 | exit 0 in 1768 s, `selftest: PASS` |

A5 failing lines, the same with an empty `Get-LiveWorkSubmodules` added to 8b99fcd3, so the assertions fail and not only the missing command:
- `LIVE-WORK-FAIL: library: submodule discovery lists each populated submodule repository, a nested one included, and runs no core.fsmonitor program`
- `LIVE-WORK-FAIL: library: submodule discovery skips a gitlink whose directory is uninitialized or missing`
- `LIVE-WORK-FAIL: library: a git error in submodule discovery throws, so no partial list is returned`

Mutants on copies of 37ec6369: M1 to M6 each exit 1, and exactly the cases the table names fail.
M7, a sixth guard: without the `160000 ` filter, the A2 case fails, because the index file `plain` of `m 2` has a repository in its place. The unchanged copy M0 passes 190 cases.
A6 detail: no gate failed, so the run needed no base comparison. The commit after 37ec6369 changes only this card file.

## PR summary

### What
The live-work probe can list the populated submodule repositories under a directory, nested ones included.

### Why / Intent
Issue #571: git status runs a filter driver that only a submodule configures. The probe needs the submodule list to turn it off.

### How / Behaviour
`git ls-files -z --stage` gives the gitlinks. A gitlink whose directory is the top of its own repository is listed, then searched.

### System impact
`scripts/live-work.ps1` only. No probe mode calls the new function yet.

### Security
The discovery runs no `core.fsmonitor` program and fetches nothing.

### Tests and review
Three new self-check cases on a nested-submodule fixture. The full local selftest runs before merge, and R3 reviews the diff.

### Risk
Low. A new function that nothing calls yet.

### Ownership
Card T0-LIVE-WORK-SUBMODULE-DISCOVERY, issue #571.

### Docs
None. Card T0-LIVE-WORK-SUBMODULE-FILTERS updates the probe's help and the hook's header.
