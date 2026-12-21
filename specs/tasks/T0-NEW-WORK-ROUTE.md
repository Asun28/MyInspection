---
id: T0-NEW-WORK-ROUTE
title: The new-work hook sends every new card through the aidlc loop on the ship path that aidlc.config.json sets
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - .claude/hooks/route-new-work.ps1
  - CLAUDE.md
  - tests/test_context_new_work.py
  - specs/tasks/T0-NEW-WORK-ROUTE.md
requirements:
  - R1. WHEN a prompt carries a launch phrase, the hook shall name aidlc goal new on its T0 and T1 lines and print none of task-loop, R1–R5, R1-R5 or task.ps1.
  - R2. WHEN a prompt carries a launch phrase, the hook shall print one line that sends new cards, Tier S and scaffold-core included, to the aidlc-loop skill on the configured shipPath.
  - R3. WHEN a prompt carries no launch phrase, the hook shall print nothing and exit 0.
  - R4. The entry pointer of CLAUDE.md shall state that the injected text sends every new card, Tier S and scaffold-core included, through the aidlc loop on the configured shipPath.
forbid:
  - A network call, or a write outside a temporary directory, in the tests
  - A change to the hook's launch phrases, its exit code or its registration in .claude/settings.json
non_goals:
  - "The aidlc-loop guides, AGENTS.md, specs/README.md and the Tier S bullet of CLAUDE.md. T0-NEW-WORK-ENTRYPOINTS changes them."
  - "The size question, the tier line and the T2 funnel text of the hook. They stay as they are."
  - "The task-loop skill and the scaffold scripts. They stay as scaffold tools."
  - "Broad pruning of agent guidance. Issues 596 and 597 stay deferred."
diagnosis:
  root_cause: The hook text predates the aidlc loop. Its T0 and T1 lines still name task-loop and R1–R5, which CLAUDE.md overrides by hand.
  same_class: The hook is the only registered hook that names a delivery route. The other entry points of issue 599 are the second card's scope.
acceptance:
  - "A1 [R1] [R2] The test test_route_follows_project_configuration of tests/test_context_new_work.py passes for the Chinese and the English launch phrase (dod)."
  - "A2 [R3] The test test_prompt_without_trigger_gets_no_text passes (dod)."
  - "A3 The CI context command and selftest gates 1, 7, 8, 9, 11 and 16 pass on the candidate (dod)."
  - "A4 [R1] RED first: with only the test file on this card's base, A1's test fails on the T0 line. Attempt evidence holds the failing lines."
  - "A5 [R4] Line 12 of CLAUDE.md makes the statement of R4 (reviewer-verified against the diff)."
  - "A6 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: python -B -m unittest discover -s tests -p test_context_new_work.py -v && python -B -m unittest discover -s tests -p test_context*.py && pwsh -NoProfile -File scripts/selftest.ps1 -Only 1,7,8,9,11,16 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The first run prints Ran 2 tests and OK, and the second prints OK. Gates 1, 7, 8, 9, 11 and 16 print [SELFTEST-ONLY-PASS] gates=1,7,8,9,11,16, and the command prints [DOD-PASS]. On base the first run exits 5 with NO TESTS RAN.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in scratch copies outside the repository, one mutant per copy, as the section Mutants lists. Each must make the named test fail, and an unchanged copy must pass.
doc_sync: None after merge.
---

# T0-NEW-WORK-ROUTE

## Deliverable
The `UserPromptSubmit` hook `route-new-work` sends every new card through the aidlc loop on the configured ship path (issue #599).
Changed: the T0 and T1 lines of the injected text, one new route line, two comment lines and line 12 of `CLAUDE.md`.
New: `tests/test_context_new_work.py`, which CI runs in its existing context step.

## Why
Issue #599 found that the registered hook prints `task-loop R1–R5` for T0 and `task-loop` for T1.
The lines are `.claude/hooks/route-new-work.ps1:34-35` on 54215cf3. `.claude/settings.json:94` registers the hook.
`CLAUDE.md:106-108` sends every new card through the aidlc loop on the `github` ship path.
`CLAUDE.md:12` tells the reader to ignore the hook's route. That line becomes false when the hook changes, so this card rewrites it.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides.
It splits issue #599 into this card and then T0-NEW-WORK-ENTRYPOINTS.
This card changes the hook and adds behavioural tests through the existing `test_context*.py` CI entry point.

## How
- The T0 line names `aidlc goal new "<需求>"`. The T1 line names `aidlc goal new` after the optional `shape-idea` step.
- One new line sends every new card, T0 to T2 with Tier S and scaffold-core, to `.claude/skills/aidlc-loop/SKILL.md`.
- That line names `shipPath=github`. The hook does not read `aidlc.config.json`.
- Selftest gate 9h requires `Limit-InjectedText` for a hook that reads a file and prints. A literal value avoids that requirement.
- The test reads `shipPath` from `aidlc.config.json` and requires the same value on the route line. A configuration change therefore fails CI until the hook follows.
- The test runs the hook with `pwsh -NoProfile -File` and a JSON prompt on standard input, as Claude Code does.
- The test locates each tier line by its bullet and tier token. It compares only ASCII tokens: commands, paths and `shipPath=<value>`.
- Selftest sub-gate 9i keeps passing. It checks the sentinel, the three tier tokens and the stubbed `ProjectTier`.

## Size estimate
The prototype on 54215cf3 changes 50 lines: 47 added and 3 deleted.
The hook takes 5 added and 2 deleted lines, `CLAUDE.md` 1 and 1, and the new test file 41.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 221 s here: 15 s for both test runs and 202 s for the six gates, under load from another lane.
Gate 1 took 159 s of that. Gates 3, 4, 5 and 14 of the `CLAUDE.md` row are left to the full selftest of A6.

## Mutants (hygiene)

| Mutant | Test that must fail |
|---|---|
| M1 the T0 line routes to `task-loop R1–R5` again | `test_route_follows_project_configuration` |
| M2 the T1 line projects cards to `task-loop` again | `test_route_follows_project_configuration` |
| M3 the route line for Tier S and scaffold-core is dropped | `test_route_follows_project_configuration` |
| M4 the route line names `shipPath=scaffold`, which the configuration does not set | `test_route_follows_project_configuration` |
| M5 the route line names `task-loop` in place of the aidlc loop | `test_route_follows_project_configuration` |
| M6 the hook prints its text for a prompt without a launch phrase | `test_prompt_without_trigger_gets_no_text` |

Guard sweep: the change adds no branch to the hook. Each mutant restores the retired route or loosens one checked token.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. The hook path makes this card Tier S.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
The run is not part of `dod_command`, because it takes 20 to 30 minutes here.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. List any ignored timing or temporary-path differences.
Do not exempt a whole gate because one check already fails on base. Record the checks skipped after a failure as unverified.
Any other failure stops the card for an owner ruling.
After an R3 repair that changes the hook, run the full selftest again before the next R3.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `Ran 2 tests`, `OK`, `[SELFTEST-ONLY-PASS] gates=1,7,8,9,11,16` and `[DOD-PASS]`.

## Attempt evidence
Prototype of 2026-12-20 in a scratch worktree on origin/master 54215cf3, Windows 11, Python 3.13.13, PowerShell 7.6.11.
- RED, test file with the base hook: exit 1. Both subtests of `test_route_follows_project_configuration` fail on the T0 line, which names `task-loop R1–R5`.
- GREEN: exit 0, `Ran 12 tests` and `OK` for the whole context suite.
- DoD: exit 0 in 221 s, `Ran 2 tests`, `OK`, `[SELFTEST-ONLY-PASS] gates=1,7,8,9,11,16` and `[DOD-PASS]`.
- DoD on base: exit 5 at once, `NO TESTS RAN`.
- Mutants M1 to M6: each kills its named test with an assertion failure. The unchanged copy M0 passes.

Card run on base 88b66382, RED commit 4c40ad95, candidate 8ac5fdb3.

| Item | Proof | Result |
|---|---|---|
| A1, A2 | `test_context_new_work.py` in `dod_command` | `Ran 2 tests`, `OK` |
| A3 | `test_context*.py` and `selftest.ps1 -Only 1,7,8,9,11,16` in `dod_command` | `Ran 12 tests`, `OK`, `[SELFTEST-ONLY-PASS] gates=1,7,8,9,11,16`, `[DOD-PASS]`, exit 0 in 173 s |
| A4 | test file on 4c40ad95, base hook | exit 1, `FAILED (failures=2)`, both subtests on the T0 line |
| A5 | R3 against the diff | pending R3 |
| A6 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 8ac5fdb3 | exit 0 in 1175 s, 5 shards exit 0, `selftest: PASS`, no failure to compare |

- RED A4, each subtest: `AssertionError: 'aidlc goal new' not found in '    · T0 极简（脚本/玩具/一次性/单文件改）→ **跳过漏斗**，直接写一张任务卡 → task-loop R1–R5。最轻。'`
- Mutants on 8ac5fdb3, copies outside the repository: M1 to M6 each fail their named test; M0 passes.

## PR summary

### What
The new-work hook sends every new card through the aidlc loop on the configured ship path.

### Why / Intent
Issue #599: the hook still printed `task-loop R1–R5` for T0 and `task-loop` for T1.

### How / Behaviour
The T0 and T1 lines name `aidlc goal new`. One line names the aidlc-loop skill and `shipPath=github`.

### System impact
The hook text and one `CLAUDE.md` line. The launch phrases, the exit code and the registration do not change.

### Security
No new input is read. The tests run the hook on fixed prompts and write nothing.

### Tests and review
`tests/test_context_new_work.py` runs in the existing CI context step. The full local selftest runs before merge, and R3 reviews the diff.

### Risk
Low. Text in one hook, checked against `aidlc.config.json`.

### Ownership
Card T0-NEW-WORK-ROUTE, issue #599.

### Docs
`CLAUDE.md` line 12 states the new route.
