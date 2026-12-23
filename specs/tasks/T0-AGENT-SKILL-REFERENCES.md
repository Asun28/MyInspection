---
id: T0-AGENT-SKILL-REFERENCES
title: The CI context checker rejects an agent definition that names a skill path the checkout does not track, and leaves out skill paths under another directory
status: todo
depends_on: [T0-BROWSER-SKILL-ROUTES]
parallelizable_with: []
allow_paths:
  - scripts/check-context.py
  - tests/test_context_gates.py
  - specs/tasks/T0-AGENT-SKILL-REFERENCES.md
requirements:
  - R1. WHEN an agent definition under .claude/agents names a path .claude/skills/<name>/<file>.md that the checkout does not track, the context checker shall exit 1 and name the agent and each such path.
  - R2. WHEN the checkout tracks every skill path that an agent definition names, the checker shall accept that file.
  - R3. The checker shall not count a skill path under another directory, such as ~/.claude/skills, or a placeholder path as a local skill reference.
  - R4. The checker shall apply the skill rule to agent definitions only, and its other rules shall keep their results.
forbid:
  - A change to .github/workflows/ci.yml, scripts/selftest.ps1 or an agent definition
  - A network call, or a write outside a temporary directory, in the tests
non_goals:
  - "Skill references in skills, docs and entry files. Selftest gate 11 checks the entry files. A wider check becomes a follow-up issue."
  - "A skill named without a path, such as `web-devtools` in a sentence. Every agent definition names skills by path today."
  - "Judging whether the agent text calls an external install conditional. The checker only leaves such paths out."
  - "The AIDLC templates and selftest gate 11. Issues 596 and 597 stay deferred."
acceptance:
  - "A1 [R1] [R2] The test test_agent_skill_targets of tests/test_context_gates.py passes. It accepts a tracked skill, and rejects an absent one and a present but untracked one, each by path (dod)."
  - "A2 [R3] The test test_conditional_external_skill passes for a home-directory path, an absolute path and a placeholder path (dod)."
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
hygiene: R4 mutants in the card worktree, one at a time, as the section Mutants lists. Restore each file by bytes and check the tree clean before the next. Each mutant must make its named test or check fail with an assertion, and the unchanged tree must pass. A mutant that does not parse is void.
doc_sync: None after merge.
---

# T0-AGENT-SKILL-REFERENCES

## Deliverable
The CI context checker rejects an agent definition that names a skill path the checkout does not track (issue #600).
- `scripts/check-context.py` reads each tracked `.claude/agents/*.md` for paths `.claude/skills/<name>/<file>.md`.
- Each such path must be a tracked file. A file on disk that git does not track counts as missing.
- The checker leaves out a path under another directory, such as `~/.claude/skills/...`. It does not read the wording around a path.
- New tests in `tests/test_context_gates.py`, which CI runs in its existing context step (`ci.yml:91`).

## Why
Issue #600: the implementer and the verifier required two skills that a clean checkout lacks, and no check saw it.
Selftest gate 11 checks the links of four entry files, not the agent definitions (`selftest.ps1:6203-6206` on e235c145).
T0-BROWSER-SKILL-ROUTES fixes the two routes. This card makes CI fail when an agent names a missing skill again.
The AIDLC implementer template now names `.claude/skills/smallest-change/SKILL.md`, which this checkout lacks. A later template sync would bring that path in.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides.
This card is the second of its two cards: the checker and its tests, through the existing context CI.
The issue asks for three cases: a missing target, a valid target and a conditional external dependency.

## How
- `SKILL_REF` matches `.claude/skills/<name>/<path>.md` where no `/` comes before `.claude`.
- `<name>` takes letters, digits, `_` and `-` only, so a placeholder such as `verify-<surface>` does not match.
- `violation(path, tracked)` gains the tracked set. `main` builds it once from `git ls-files`.
- The reason line reads `names a skill the checkout does not track: <path>[, <path>]`, sorted and without repeats.
- The tests reuse the `check` helper of the file: a real temporary Git repository and the CI command.

## Size estimate
The prototype on 327977d6 (e235c145 plus the T0-BROWSER-SKILL-ROUTES prototype) changes 32 lines: 29 added and 3 deleted.
The checker takes 11 added and 3 deleted lines, and the tests 18 added lines.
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
| M3 the lookbehind is gone, so a home-directory skill counts as local | `test_conditional_external_skill` |
| M4 every tracked Markdown file is checked, not only agent definitions | `test_agent_skill_targets` |
| M5 only the first skill path of a file is checked | `test_agent_skill_targets` |
| M6 `main` passes an empty tracked set | `test_agent_skill_targets` |
| M7 only `implementer.md` and `verifier.md` are checked | `test_agent_skill_targets` |
| M8 the reason names no missing path | `test_agent_skill_targets` |
| M9 `verifier.md` names `web-devtools` again | the real-tree run of `check-context.py`, exit 1 with the verifier line |
| M10 a skill name may hold any character, so a placeholder counts | `test_conditional_external_skill` |

Guard sweep: the change adds one branch and one pattern. Each mutant loosens or widens one of them, or restores a retired route.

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
Prototype of 2026-12-20 in a scratch worktree on 327977d6, Windows 11, Python 3.13, PowerShell 7.6.
- RED, new tests with the checker of the base: exit 1. Both subtests of `test_agent_skill_targets` fail with `0 != 1`. `test_conditional_external_skill` passes on base, as a control.
- GREEN: exit 0, `Ran 17 tests` and `OK` for the whole context suite. The checker reports `Checked 1179 tracked paths, 0 context violations.`
- Real tree without card 1 (master a76575f6): exit 1, with one line for `implementer.md` (`web-guidance`) and one for `verifier.md` (`web-devtools`).
- DoD: exit 0 in 33 s under load from other lanes, `Ran 2 tests`, `OK`, `0 context violations` and `[DOD-PASS]`.
- DoD on base: exit 5 at once, `NO TESTS RAN`.
- Mutants M1 to M10: each kills its named test or check. The unchanged tree M0 passes.

Card run of 2026-12-22 on base e81f3981. RED commit 23c2df5a, GREEN commit 46c53d0e. The repair of R3 decision 1 ends at a15fd1f1, and that of decision 2 at d089da70.

| Item | Proof | Result |
|---|---|---|
| A1 | `test_agent_skill_targets` | pass in the DoD |
| A2 | `test_conditional_external_skill` | pass in the DoD |
| A3 | the `dod_command` | exit 0, `Ran 2 tests`, `OK`, `Ran 38 tests`, `OK`, `0 context violations`, `[DOD-PASS]` |
| A4 | the `-k skill` run on 23c2df5a | exit 1, `FAILED (failures=3)`: each subtest of `test_agent_skill_targets` fails with `AssertionError: 0 != 1`; `test_conditional_external_skill` passes, as a control |
| A5 | the checker of d089da70 on 5e24a7ae, the parent of T0-BROWSER-SKILL-ROUTES | exit 1, the two lines below |
| A6 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on d089da70, 2026-12-23 00:36Z to 2026-12-23 01:07Z | exit 0, `selftest: PASS`; all 5 shards exit 0 and `failed=none` in each |

A5 lines:
- `.claude/agents/implementer.md: names a skill the checkout does not track: .claude/skills/web-guidance/SKILL.md`
- `.claude/agents/verifier.md: names a skill the checkout does not track: .claude/skills/web-devtools/SKILL.md`

A6 detail: no gate failed, so the run needed no base comparison. The commit after d089da70 changes only this card file.
Earlier full runs on 46c53d0e and 53ac4c79, before the last repair, also passed.

R3 decision 1 blocked: the checker read `SKILL.md.template` and `template.md/<file>.md` as skill references. The repair ends the pattern at the end of the path.
- RED, commit 3a0c9237: exit 1, `FAILED (failures=7)`. Each longer path fails with `AssertionError: 1 != 0`.
- GREEN, commit 0bf3920f. Commit a15fd1f1 also tests a path before a backtick, a full stop and a Chinese word.

R3 decision 2 blocked on the same class: `SKILL.md~`, `SKILL.md..template` and `SKILL.md${suffix}` still counted as `SKILL.md`.
A stand-in agent chose the new design (ruling D11) under the owner's delegation of 2026-12-22. The owner did not choose it.
`SKILL_REF` now names what may follow a whole path. The first repair listed what may not.
- RED, commit 19ed85cd: exit 1, `FAILED (failures=15)`: nine longer paths, three external or placeholder paths, and one Chinese form with three sets of paths.
- GREEN, commit d089da70. It also adds two control forms, a bold path and a path in brackets before a colon.

Mutants on d089da70: M1 to M10 each fail their named test or check. The unchanged tree M0 passes.
34 more guard mutants each fail at least one of the two tests. They cover the file type of an agent definition, the sort, the repeats and each alternative of `SKILL_REF`.

Choices of ruling D11, with no code for them:
- Counted: `SKILL.md?`, anything directly after `:` or `#`, a non-ASCII character directly after the path, and `foo.claude/...`.
- Not counted, emphasis and HTML: a path closed by `*`, `***`, `_`, `__` or `~~`, and a path before any `<`, such as `path<br>`.
- Not counted, joined text: `path[^1]`, `[path][ref]`, `[x](path)[y](z)`, `(path)/(z)`, `(path)-based`, `path--word`, `(path).Method()`, `path=x`, and a path before a `\` at the end of a line.
- Not counted, shell text without spaces: `path&&cmd`, `path|cmd` and `path>out`.
- Not counted, other: `./.claude/...` and non-ASCII file names.

The reason: the character after `.md` can also continue a longer or placeholder path. The agent files write every skill path in backticks.

## PR summary

### What
The CI context checker rejects an agent definition that names a skill path the checkout does not track.

### Why / Intent
Issue #600: two agents required skills that a clean checkout lacks, and no check saw it.

### How / Behaviour
`check-context.py` reads each tracked agent definition for `.claude/skills/<name>/<file>.md` paths and requires each one tracked. It leaves out paths under another directory, placeholders and longer paths such as `SKILL.md.template`. A stand-in agent chose the path pattern under the owner's delegation; the owner did not.

### System impact
One new rule in the checker that CI already runs. The other rules and the workflow do not change.

### Security
No new input beyond tracked agent files. The tests write only to temporary repositories.

### Tests and review
Two tests in `tests/test_context_gates.py` cover tracked, absent, untracked, external, placeholder and longer paths. The full local selftest runs before merge, and R3 reviews the diff.

### Risk
Low. The rule reads only `.claude/agents/*.md`, and the repository passes it after T0-BROWSER-SKILL-ROUTES. It misses a path in some unusual forms, such as `*path*`; the card lists them.

### Ownership
Card T0-AGENT-SKILL-REFERENCES, issue #600.

### Docs
The checker's docstring and comment state the rule. No other document lists the checker's rules.
