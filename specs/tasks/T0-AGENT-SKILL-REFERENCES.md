---
id: T0-AGENT-SKILL-REFERENCES
title: The CI context checker rejects an agent definition that names a skill path the checkout does not track, or writes a skill path in any form but a whole code span
status: todo
depends_on: [T0-BROWSER-SKILL-ROUTES]
parallelizable_with: []
allow_paths:
  - scripts/check-context.py
  - tests/test_context_gates.py
  - specs/tasks/T0-AGENT-SKILL-REFERENCES.md
requirements:
  - R1. WHEN a code span of an agent definition under .claude/agents is a path under .claude/skills/ that the checkout does not track, the context checker shall exit 1 and name the agent, the line and the path.
  - R2. WHEN every .claude/skills/ text of an agent definition is in a code span that is, as a whole, a tracked path, or that starts with ~/.claude/skills/ and has .claude/skills/ only there, the checker shall accept that file.
  - R3. IF an agent definition has the text .claude/skills/ in any other form, THEN the checker shall exit 1 and name the agent, the line, the text and the form to write.
  - R4. The checker shall apply the skill rule to agent definitions only, and its other rules shall keep their results.
  - R5. The checker shall take as a code span the text between the first and second backtick of one line, the third and fourth, and so on. Fences and escapes change nothing.
forbid:
  - A change to .github/workflows/ci.yml, scripts/selftest.ps1 or an agent definition
  - A network call, or a write outside a temporary directory, in the tests
non_goals:
  - "Skill references in skills, docs and entry files. Selftest gate 11 checks the entry files. A wider check becomes a follow-up issue."
  - "A skill named without a path, such as `web-devtools` in a sentence. Every agent definition names skills by path today."
  - "Judging whether the agent text calls an external install conditional, or whether a ~/.claude/skills/ path exists or is well formed. The checker accepts any span that starts so and has the text .claude/skills/ once."
  - "A skill path without the exact text .claude/skills/, such as .claude\\skills\\tdd\\SKILL.md, .Claude/Skills/ or an HTML character reference. No agent file writes one."
  - "Full Markdown. A tracked path in a span that wraps over a line end, uses two backticks or has a space at an edge fails under R3, also when Markdown shows it as code. The message names the form to write."
  - "The AIDLC templates and selftest gate 11. Issues 596 and 597 stay deferred."
acceptance:
  - "A1 [R1] [R2] [R5] The test test_agent_skill_targets of tests/test_context_gates.py passes. It accepts a tracked skill, and rejects an absent one and a present but untracked one, each by line and path (dod)."
  - "A2 [R2] [R3] [R5] Both skill tests pass. They accept a ~/.claude/skills/ path in a code span. They reject by line a tracked path in every other form, a ~/ path outside a span, an absolute path and a placeholder path (dod)."
  - "A3 [R4] The CI context command passes on the candidate: every context test passes, and check-context.py reports 0 context violations (dod)."
  - "A4 RED first: with only the new tests on this card's base, test_agent_skill_targets fails. Attempt evidence holds the failing lines."
  - "A5 [R1] Attempt evidence holds one run of the candidate checker on a checkout without T0-BROWSER-SKILL-ROUTES: exit 1, with one line for implementer.md and one for verifier.md."
  - "A6 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: python -B -m unittest discover -s tests -p test_context_gates.py -k skill -v && python -B -m unittest discover -s tests -p test_context*.py && python -B scripts/check-context.py && echo [DOD-PASS]
dod_exit: 0
dod_assert: The first run prints Ran 2 tests and OK, and the second prints OK. check-context.py prints 0 context violations, and the command prints [DOD-PASS]. On base the first run exits 5 with NO TESTS RAN.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: Mutants of the section Mutants, one at a time, in the card worktree or a copy of the checker and its test. Restore each file by bytes and check the tree clean before the next. Each mutant must make its named test or check fail with an assertion, and the unchanged tree must pass. A mutant that does not parse is void.
doc_sync: None after merge.
---

# T0-AGENT-SKILL-REFERENCES

## Deliverable
The CI context checker rejects an agent definition that names a skill path the checkout does not track (issue #600).
It also rejects a skill path in any form but the one that the agent files use: a whole code span.
- `scripts/check-context.py` reads each tracked `.md` file under `.claude/agents`, subdirectories included, for the text `.claude/skills/`.
- A file on disk that git does not track counts as missing.
- New tests in `tests/test_context_gates.py`, which CI runs in its existing context step (`ci.yml:91`).

| Text in an agent definition | Result |
|---|---|
| a tracked path as a whole code span, also inside bold or link text | accepted |
| a path that git does not track as a whole code span | exit 1 |
| a whole code span that starts with `~/.claude/skills/` and has `.claude/skills/` only there | accepted, not looked up |
| an absolute path, `$HOME/...` or `./.claude/skills/...` | exit 1: write the tracked path or the `~/` path |
| a placeholder such as `.claude/skills/verify-<surface>/SKILL.md` | exit 1: git tracks no such path |
| a path in a code block | the same rule: accepted only between two backticks on its line |
| any other text with `.claude/skills/`: plain text, a link target, a command, a longer path that git does not track | exit 1 |

## Why
Issue #600: the implementer and the verifier required two skills that a clean checkout lacks, and no check saw it.
Selftest gate 11 checks the links of four entry files, not the agent definitions (`selftest.ps1:6203-6206` on e235c145).
T0-BROWSER-SKILL-ROUTES fixes the two routes. This card makes CI fail when an agent names a missing skill again.
The AIDLC implementer template now names `.claude/skills/smallest-change/SKILL.md`, which this checkout lacks. A later template sync would bring that path in.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides.
This card is the second of its two cards: the checker and its tests, through the existing context CI.
The issue asks for three cases: a missing target, a valid target and a conditional external dependency.

Amendment of 2026-12-23. The owner ruled: "limit each rules to make down and then make some linter scripts if we can".
The session reads "make down" as "Markdown": limit the rule to the Markdown form the files use, and let the linter refuse every other form.
- Reason: the first text let the checker search free text. Three R3 decisions each found forms that its pattern misread.
- On master 04b0f735 the six agent definitions hold the text `.claude/skills/` five times. Each time it is in a tracked path that fills one code span.
- Changed result: an absolute path and a placeholder were left out before, and fail now.

## How
- The checker cuts a line at its backticks. Every second piece that a backtick closes is a code span (R5).
- A piece that contains `.claude/skills/` passes only as a code span that is a tracked path, or that starts with `~/.claude/skills/` and has `.claude/skills/` once.
- No pattern reads the text. `SKILL_REF` and its comment of the first run go away.
- `violation(path, tracked)` gains the tracked set. `main` builds it once from `git ls-files`.
- One message covers both faults: `write a skill only as <path>, alone in backticks, where git tracks the path or it starts with ~/.claude/skills/; wrong: line <n> '<text>'`, with one entry for each wrong text.
- The tests reuse the `check` helper of the file: a real temporary Git repository and the CI command.

## Size estimate
The prototype of the amendment on cecd3291 changes 63 lines against base: 23 in the checker and 40 in the tests.
With about 45 lines of run records in this card file, the card PR has about 110 changed lines.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Ordering
This card needs T0-BROWSER-SKILL-ROUTES merged first: before it, the real-tree check fails on two agent lines.
It shares no file with T0-NEW-WORK-ROUTE or T0-NEW-WORK-ENTRYPOINTS (issue #599). Their tests run in the same CI step.

## Mutants (hygiene)

| Mutant | Test or check that must fail |
|---|---|
| M1 the agent check is gone | `test_agent_skill_targets` |
| M2 a file on disk counts as shipped (`Path.exists` in place of the tracked set) | `test_agent_skill_targets` |
| M3 a `~/.claude/skills/` span fails too | `test_conditional_external_skill` |
| M4 every tracked Markdown file is checked, not only agent definitions | `test_agent_skill_targets` |
| M5 the message names only the first wrong text | `test_agent_skill_targets` |
| M6 `main` passes an empty tracked set | `test_agent_skill_targets` |
| M7 only `implementer.md` and `verifier.md` are checked | `test_agent_skill_targets` |
| M8 the message leaves out the wrong text | `test_agent_skill_targets` |
| M9 `verifier.md` names `web-devtools` again | the real-tree run of `check-context.py`, exit 1 with the verifier line |
| M10 only a span that starts with `.claude/skills/` is checked | `test_agent_skill_targets` |
| M11 a span without a closing backtick counts | `test_agent_skill_targets` |
| M12 text outside a span counts as a span | `test_agent_skill_targets` |
| M13 a space at the edge of a span is ignored | `test_agent_skill_targets` |
| M14 `~/.claude/skills/` is dropped anywhere in a span | `test_conditional_external_skill` |
| M15 a span that starts with `~/.claude/skills/` is not read further | `test_conditional_external_skill` |
| M16 any directory before `.claude/skills/` counts as `~/` | `test_conditional_external_skill` |
| M17 the line number starts at 0 | `test_agent_skill_targets` |
| M18 every file type under `.claude/agents` is checked | `test_agent_skill_targets` |
| M19 the message leaves out the `~/.claude/skills/` at the start of a wrong text | `test_conditional_external_skill` |
| M20 a file in a subdirectory of `.claude/agents` is not checked | `test_conditional_external_skill` |

Guard sweep: the change adds one branch, the choice of spans, two exceptions and one containment test. Each mutant loosens or widens one of them, or restores a retired route.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. `scripts/` is meta-layer.
No row of the selftest gate map names `scripts/*.py`, so the tiered run escalates to the full suite.
`check-cards.ps1` computes tier 1 for this card and aidlc computes tier S. Either way the full selftest runs.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
The run is not part of `dod_command`, because it takes 20 to 30 minutes here.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. List any ignored timing or temporary-path differences.
Do not exempt a whole gate because one check already fails on base. Record the checks skipped after a failure as unverified.
Any other failure stops the card for an owner ruling.
After an R3 repair that changes the checker, run the full selftest again before the next R3.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `Ran 2 tests`, `OK`, `0 context violations` and `[DOD-PASS]`.

## Attempt evidence
Prototype of 2026-12-20, of the text before the amendment, in a scratch worktree on 327977d6, Windows 11, Python 3.13, PowerShell 7.6.
- RED, new tests with the checker of the base: exit 1. Both subtests of `test_agent_skill_targets` fail with `0 != 1`. `test_conditional_external_skill` passes on base, as a control.
- GREEN: exit 0, `Ran 17 tests` and `OK` for the whole context suite. The checker reports `Checked 1179 tracked paths, 0 context violations.`
- Real tree without card 1 (master a76575f6): exit 1, with one line for `implementer.md` (`web-guidance`) and one for `verifier.md` (`web-devtools`).
- DoD: exit 0 in 33 s under load from other lanes, `Ran 2 tests`, `OK`, `0 context violations` and `[DOD-PASS]`.
- DoD on base: exit 5 at once, `NO TESTS RAN`.
- Mutants M1 to M10: each kills its named test or check. The unchanged tree M0 passes.

Card run of 2026-12-22 and 2026-12-23 on the amended text. RED commit d344d427, GREEN commit 02366887.

| Item | Proof | Result |
|---|---|---|
| A1 | `test_agent_skill_targets` | pass in the DoD |
| A2 | `test_agent_skill_targets` and `test_conditional_external_skill` | pass in the DoD |
| A3 | the `dod_command` | exit 0, `Ran 2 tests`, `OK`, `Ran 38 tests`, `OK`, `0 context violations`, `[DOD-PASS]` |
| A4 | the new tests with the checker of base e81f3981 | exit 1, `FAILED (failures=5)`: four in `test_agent_skill_targets`, one in `test_conditional_external_skill`, each `AssertionError: 0 != 1` |
| A5 | the checker of 02366887 on 5e24a7ae, the parent of T0-BROWSER-SKILL-ROUTES | exit 1, the two lines below |
| A6 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 02366887, 2026-12-23 05:22Z to 2026-12-23 06:00Z | exit 0, `selftest: PASS`; no gate failed, so no base comparison was needed |

A5 lines, each after `write a skill only as <path>, alone in backticks, where git tracks the path or it starts with ~/.claude/skills/; wrong:`
- `.claude/agents/implementer.md`: `line 15 '.claude/skills/web-guidance/SKILL.md'`
- `.claude/agents/verifier.md`: `line 21 '.claude/skills/web-devtools/SKILL.md'`

The commit after 02366887 changes only this card file. RED on d344d427, with the pattern of the first run: exit 1, `FAILED (failures=5)`.
Mutants on 02366887: M1 to M20 each fail their named test or check. The unchanged tree M0 passes.

First run, before the amendment: three R3 decisions blocked its pattern `SKILL_REF`, which searched free text.
- Decisions 1 and 2: it read longer paths, such as `SKILL.md.template` and `SKILL.md~`, as `SKILL.md`.
- Decision 3: it missed `*path*` and `[path][skill]`, and it counted `foo.claude/skills/...` and `SKILL.mdé`.
- The amended rule fails all these forms, and `test_agent_skill_targets` covers the class of each.

## PR summary

### What
The CI context checker rejects an agent definition that names a skill path the checkout does not track, or writes a skill path in another form than a whole code span.

### Why / Intent
Issue #600: two agents required skills that a clean checkout lacks, and no check saw it.

### How / Behaviour
`check-context.py` reads each tracked agent definition for paths under `.claude/skills/` and requires each one tracked. A path must fill one code span. A span that starts with `~/.claude/skills/` and has `.claude/skills/` only there is accepted and not looked up. Every other text with `.claude/skills/` fails, and the message names the line and the form to write.

### System impact
One new rule in the checker that CI already runs. The other rules and the workflow do not change.

### Security
No new input beyond tracked agent files. The tests write only to temporary repositories.

### Tests and review
Two tests in `tests/test_context_gates.py` cover tracked, absent, untracked, external and placeholder paths and the refused forms. The full local selftest runs before merge, and R3 reviews the diff.

### Risk
Low. The rule reads only tracked `.md` files under `.claude/agents`, subdirectories included, and the repository passes it after T0-BROWSER-SKILL-ROUTES.

### Ownership
Card T0-AGENT-SKILL-REFERENCES, issue #600.

### Docs
The checker's docstring and comment state the rule. No other document lists the checker's rules.
