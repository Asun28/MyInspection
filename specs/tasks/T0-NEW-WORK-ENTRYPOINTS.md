---
id: T0-NEW-WORK-ENTRYPOINTS
title: The loop guides, AGENTS.md, the card lifecycle and CLAUDE.md send new cards through the aidlc loop and R3 through aidlc review r3
status: todo
depends_on: [T0-NEW-WORK-ROUTE]
parallelizable_with: []
allow_paths:
  - .claude/skills/aidlc-loop/arc.md
  - .claude/skills/aidlc-loop/card-loop.md
  - AGENTS.md
  - CLAUDE.md
  - specs/README.md
  - tests/test_context_new_work.py
  - specs/tasks/T0-NEW-WORK-ENTRYPOINTS.md
requirements:
  - R1. The arc and card guides of the aidlc-loop skill shall send Tier S and scaffold-core cards through this loop on the configured shipPath and name no task-loop.
  - R2. The SHIP section of card-loop.md shall name aidlc card next as the SHIP command for the configured shipPath, and shall not name aidlc card ship.
  - R3. AGENTS.md shall name aidlc review r3, formalReview and the policy file of reviewPolicyVersion as the R3 entry point, and name neither scripts/review.ps1 nor docs/QUALITY-RUBRIC.md.
  - R4. The Tier S bullet of CLAUDE.md shall state that Tier S and scaffold-core cards run through the aidlc loop on the configured ship path, without the task-loop override.
  - R5. specs/README.md shall list the aidlc commands of a card in its lifecycle section, with no task.ps1 command line, and its dod_command row shall name aidlc card attempt and no task.ps1.
  - R6. WHEN an entry point of R1 to R5 restores the retired route, ship command or reviewer, the CI context step shall fail.
forbid:
  - A change to aidlc.config.json, REVIEW.md, the configured reviewer or its fallback
  - A network call, or a write outside a temporary directory, in the tests
non_goals:
  - "The hook and line 12 of CLAUDE.md. T0-NEW-WORK-ROUTE changes them."
  - "Scaffold references that still describe the scaffold tools: specs/README.md lines 4, 20, 32 and 37, and CLAUDE.md lines 75, 82, 107 and 121. They stay."
  - "Other skills that name task-loop or task.ps1, such as planning-with-files and triage. Issues 596 and 597 stay deferred."
  - "The AIDLC templates of the loop guides. An upstream change is a separate AIDLC issue."
sweep: "On 2ba75360 (54215cf3 plus the T0-NEW-WORK-ROUTE prototype), a grep for task-loop, task.ps1, review.ps1 and QUALITY-RUBRIC covered AGENTS.md, CLAUDE.md, README.md, specs/README.md and .claude/{skills/aidlc-loop,agents,hooks,rules,commands}. The faces that direct new work are arc.md:32, card-loop.md:47 and 76-77, AGENTS.md:55 and 59, specs/README.md:64 and 118-124, and CLAUDE.md:108. The other hits describe the scaffold tools, are history, or lie outside the bound of issue 599."
acceptance:
  - "A1 [R1] [R6] The test test_loop_guides_keep_tier_s_cards_in_the_loop of tests/test_context_new_work.py passes for both guides (dod)."
  - "A2 [R2] [R6] The test test_card_guide_ships_through_card_next passes (dod)."
  - "A3 [R3] [R6] The test test_r3_entry_points_follow_the_review_policy passes for AGENTS.md and CLAUDE.md (dod)."
  - "A4 [R4] [R6] The test test_claude_md_sends_tier_s_cards_to_the_ship_path passes (dod)."
  - "A5 [R5] [R6] The test test_specs_readme_runs_cards_through_aidlc passes (dod)."
  - "A6 The CI context command and the selftest gates of dod_command pass on the candidate (dod)."
  - "A7 [R6] RED first: with only the new tests on this card's base, the tests of A1 to A5 fail. Attempt evidence holds the failing lines."
  - "A8 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: python -B -m unittest discover -s tests -p test_context_new_work.py -k ActiveEntryPoints -v && python -B -m unittest discover -s tests -p test_context*.py && pwsh -NoProfile -File scripts/selftest.ps1 -Only 8,9,10,11,16 && echo [DOD-PASS]
dod_exit: 0
dod_assert: The first run prints Ran 5 tests and OK, and the second prints OK. The gates print [SELFTEST-ONLY-PASS] gates=8,9,10,11,16, and the command prints [DOD-PASS]. On base the first run exits 5 with NO TESTS RAN.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants in scratch copies outside the repository, one mutant per copy, as the section Mutants lists. Each must make the named test fail, and an unchanged copy must pass.
doc_sync: None after merge.
---

# T0-NEW-WORK-ENTRYPOINTS

## Deliverable
The remaining entry points of issue #599 send new cards through the aidlc loop and R3 through `aidlc review r3`.
Changed: the Tier S rules and the SHIP command of the aidlc-loop guides, two lines of `AGENTS.md`, and one bullet of `CLAUDE.md`.
Also changed: the card lifecycle and the `dod_command` row of `specs/README.md`.
New: the test class `ActiveEntryPoints` in `tests/test_context_new_work.py`, which CI runs in its existing context step.

## Why
Issue #599 lists the entry points that contradict `CLAUDE.md:106-112` on 54215cf3.
- `.claude/skills/aidlc-loop/arc.md:32-33` and `card-loop.md:47` send Tier S and scaffold-core cards to task-loop.
- `card-loop.md:76-77` names `aidlc card ship <id>` as the ship command. `aidlc card --help` says that command runs the scaffold phase only.
- `AGENTS.md:55` and `:59` send Codex R3 to `scripts/review.ps1` and `docs/QUALITY-RUBRIC.md`.
- `specs/README.md:118-124` teaches `task.ps1` for start, ship and cleanup.
- `specs/README.md:64` defines `dod_command` as the command `task.ps1 -Phase ship` runs.
- `CLAUDE.md:108` explains which skill rule to ignore. That explanation is obsolete once the guides change.
T0-NEW-WORK-ROUTE fixes the hook and `CLAUDE.md:12` first.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides.
This card is the second of its two cards: the remaining instructions plus CI regression coverage.
Historical scaffold references stay where they still describe the scaffold tools. The configured reviewer and fallback stay unchanged.

## How
- `arc.md`: Tier S and scaffold-core cards run through this loop under the same admission and ship on the configured `shipPath`.
- `card-loop.md` PREPARE: `Tier S / scaffold-core => this loop on shipPath, same admission.` Both guides stay ASCII.
- `card-loop.md` SHIP: for this project's `shipPath=github`, `aidlc card next <id>` advances SHIP.
- `specs/README.md:64`: the aidlc loop runs `dod_command` through the platform shell, and `aidlc card attempt` records the result.
- `AGENTS.md:55`: the R3 reviewer starts through `aidlc review r3` and `formalReview`, and reads `REVIEW.md`. `:59` names `aidlc review r3` as the R3 gate.
- `CLAUDE.md:108`: Tier S and scaffold-core cards run through the aidlc loop like every new card and ship on the `github` path.
- `specs/README.md`: the lifecycle lists `aidlc goal new`, `aidlc card next`, `aidlc card attempt`, `aidlc review r3` and `aidlc card close`.
- On the `github` path `aidlc card next` performs SHIP. `aidlc card ship` runs the scaffold phase only, so the lifecycle does not list it.
- One sentence after the block keeps the scaffold phases as history in `docs/DEVOPS-WORKFLOW.md`.
- The tests read `shipPath`, `formalReview` and `reviewPolicyVersion` from `aidlc.config.json`. The policy file is the part of `reviewPolicyVersion` before `@`.
- The tests compare ASCII tokens and command lines only. The lifecycle test anchors on the section heading and fails when the section is missing.

## Local delta from the aidlc templates
`plans/aidlc-install-refresh.md` made `arc.md` and `card-loop.md` equal the aidlc templates at AIDLC 72c0efd5.
After this card, `arc.md` differs in its Tier S rule. `card-loop.md` differs in its Tier S rule and SHIP command.
`aidlc init` overwrites no existing file, so a later run keeps these lines.
A later template sync must keep the lines. The tests of A1 and A2 fail if a sync restores the template text.

## Size estimate
The prototype on 2ba75360 changes 86 lines: 72 added and 14 deleted.
The guides take 6 added and 5 deleted lines, `AGENTS.md` 2 and 2, `CLAUDE.md` 1 and 1, `specs/README.md` 9 and 6.
The test class takes 54 added lines.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 154 s here: 10 s for both test runs and 140 s for the five gates.
Gate 10 took 135 s of that. An earlier run under load from another lane took 245 s. Gates 12, 14 and 15 of the gate map are left to the full selftest of A8.

## Mutants (hygiene)

| Mutant | Test that must fail |
|---|---|
| M1 `arc.md` routes Tier S cards to task-loop again | `test_loop_guides_keep_tier_s_cards_in_the_loop` |
| M2 `card-loop.md` routes Tier S cards to task-loop again | `test_loop_guides_keep_tier_s_cards_in_the_loop` |
| M3 `arc.md` drops the Tier S rule | `test_loop_guides_keep_tier_s_cards_in_the_loop` |
| M4 `AGENTS.md:59` names `scripts/review.ps1` and the scaffold rubric again | `test_r3_entry_points_follow_the_review_policy` |
| M5 `AGENTS.md:55` sends the reviewer to `docs/QUALITY-RUBRIC.md` again | `test_r3_entry_points_follow_the_review_policy` |
| M6 neither `AGENTS.md` line names `formalReview` | `test_r3_entry_points_follow_the_review_policy` |
| M7 the Tier S bullet of `CLAUDE.md` restores the task-loop override | `test_claude_md_sends_tier_s_cards_to_the_ship_path` |
| M8 the R3 bullet of `CLAUDE.md` names `docs/QUALITY-RUBRIC.md` in place of `REVIEW.md` | `test_r3_entry_points_follow_the_review_policy` |
| M9 the lifecycle teaches `task.ps1 -TaskId X -Phase ship` again | `test_specs_readme_runs_cards_through_aidlc` |
| M10 the lifecycle drops the `aidlc review r3` line | `test_specs_readme_runs_cards_through_aidlc` |
| M11 `card-loop.md` names `aidlc card ship <id>` as the ship command again | `test_card_guide_ships_through_card_next` |
| M12 the SHIP line of `card-loop.md` names `shipPath=scaffold` | `test_card_guide_ships_through_card_next` |
| M13 the `dod_command` row of `specs/README.md` names `task.ps1 -Phase ship` again | `test_specs_readme_runs_cards_through_aidlc` |
| M14 the lifecycle SHIP line names `aidlc card ship X` again | `test_specs_readme_runs_cards_through_aidlc` |
| M15 the lifecycle SHIP line drops `shipPath=github` | `test_specs_readme_runs_cards_through_aidlc` |
| M16 the lifecycle SHIP line names `shipPath=scaffold` | `test_specs_readme_runs_cards_through_aidlc` |

Guard sweep: each changed entry point has a mutant that restores the retired text. Where the test reads a positive token, a second mutant removes it.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. `.claude/skills/` is meta-layer.
`check-cards.ps1` computes tier 1 for this card and aidlc computes tier S. Either way the full selftest runs.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
The run is not part of `dod_command`, because it takes 20 to 30 minutes here.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. List any ignored timing or temporary-path differences.
Do not exempt a whole gate because one check already fails on base. Record the checks skipped after a failure as unverified.
Any other failure stops the card for an owner ruling.
After an R3 repair that changes a guide, `AGENTS.md`, `CLAUDE.md` or `specs/README.md`, run the full selftest again before the next R3.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `Ran 5 tests`, `OK`, `[SELFTEST-ONLY-PASS] gates=8,9,10,11,16` and `[DOD-PASS]`.

## Attempt evidence
Card run on base c312c283, RED commit 01fb2c74, candidate 6998c7d9.

| Item | Proof | Result |
|---|---|---|
| A1, A2, A3, A4, A5 | `test_context_new_work.py -k ActiveEntryPoints` in `dod_command` | `Ran 5 tests`, `OK` |
| A6 | `test_context*.py` and `selftest.ps1 -Only 8,9,10,11,16` in `dod_command` | `Ran 17 tests`, `OK`, `[SELFTEST-ONLY-PASS] gates=8,9,10,11,16`, `[DOD-PASS]`, exit 0 in 147 s |
| A7 | test class on 01fb2c74, base entry points | exit 1, `Ran 5 tests`, `FAILED (failures=7)`, every test on an assertion |
| A8 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 6998c7d9 | exit 0 in 1170 s, 5 shards exit 0, `selftest: PASS`, no failure to compare |

- RED A7, failing lines: `arc.md` `- Tier S / scaffold-core cards go through task-loop under the same shared`; `card-loop.md` `=> STOP/capability. Tier S / scaffold-core => task-loop, same admission.`
- RED A7, failing lines: `card-loop.md` ``disputed. Ship command: `aidlc card ship <id>` (scaffold: task.ps1 -Phase``; `CLAUDE.md` `"Tier S / scaffold-core => task-loop"`.
- RED A7, failing lines: `AGENTS.md` names no `aidlc review r3` line and still names `scripts/review.ps1`; `specs/README.md` `` `dod_command` `` row lacks `aidlc card attempt`.
- Mutants on the candidate, copies outside the repository: M1 to M16 each fail their named test; M0 passes.
- R3 decision 1 on fdd2c7fa blocked F1 and F2: a lifecycle SHIP line with `aidlc card ship X` passed. The lifecycle test now rejects it and checks the SHIP line.

## PR summary

### What
The loop guides, `AGENTS.md`, the card lifecycle and `CLAUDE.md` send new cards through the aidlc loop and R3 through `aidlc review r3`.

### Why / Intent
Issue #599: these entry points still sent new cards to task-loop and Codex R3 to `scripts/review.ps1`.

### How / Behaviour
Each entry point names the aidlc route, the SHIP command of the `github` path or the configured R3 gate. A CI test reads `aidlc.config.json` and fails on the retired text.

### System impact
Instruction text in five files. The review gate, its reviewer and the configuration do not change.

### Security
No new input is read. The tests read tracked files and write nothing.

### Tests and review
`ActiveEntryPoints` runs in the existing CI context step. The full local selftest runs before merge, and R3 reviews the diff.

### Risk
Low. Three guide rules now differ from the aidlc templates, and the tests guard them.

### Ownership
Card T0-NEW-WORK-ENTRYPOINTS, issue #599.

### Docs
`AGENTS.md`, `CLAUDE.md`, `specs/README.md` and the aidlc-loop guides are the change.
