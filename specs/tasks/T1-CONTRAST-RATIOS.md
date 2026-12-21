---
id: T1-CONTRAST-RATIOS
title: scripts/check-contrast.py reports a contrast metadata binding under its minimum ratio, an essential decorative binding and a pure color outside the allowlist
status: todo
depends_on: [T1-CONTRAST-METADATA]
parallelizable_with: []
allow_paths:
  - scripts/check-contrast.py
  - tests/test_context_contrast.py
  - specs/tasks/T1-CONTRAST-RATIOS.md
plan_ref: plans/contrast-gate.md
requirements:
  - R1. WHEN both tokens of a binding resolve to its recorded values, the checker shall compute their unrounded WCAG contrast ratio as context/DESIGN.md line 1313 defines it.
  - R2. IF that ratio plus 0.0001 is below the binding's minRatio, THEN the checker shall report CONTRAST_RATIO with the pair, the ratio to four decimals and the minimum.
  - R3. IF a binding is essential and its usage is decorative, THEN the checker shall report INVALID_CLASSIFICATION with the pair.
  - R4. IF a token that namespaceResolution names resolves to pure black or pure white in either letter case, and pureColorAllowlist lacks it, THEN the checker shall report PURE_COLOR_USE with the name and value.
  - R5. The checker shall keep the finding lines, the summary line and the exit codes of T1-CONTRAST-METADATA.
forbid:
  - A change to context/DESIGN.md, the Compose theme, .github/workflows/ci.yml or a frozen path
  - A network call, a third-party package, or a write outside a temporary directory in the checker or the tests
non_goals:
  - "Parity between the Compose theme and the DESIGN.md tokens. Codex card 2, T1-CONTRAST-TOKEN-PARITY, waits for an owner decision on the dark palette."
  - "Rendered pairs without a binding, and duplicate bindings. T1-CONTRAST-PAIR-COVERAGE owns MISSING_METADATA."
  - "An explicit CI step for the checker and the DESIGN.md text that describes the gate. T0-CONTRAST-CI-CONTRACT owns both."
  - "A usage field that holds a list. The checker compares usage with the string decorative only, and a list never matches. T4-DESIGN-PAIR-USAGE-DUTIES, which may add such lists, extends the check."
  - "A non-numeric minRatio ends the checker with a Python error and exit 1 (fail closed). A non-boolean essential counts as true when it is truthy."
acceptance:
  - "A1 [R1] [R2] test_ratio_under_the_minimum - the camera pair passes at minRatio 6.68 and gives `CONTRAST_RATIO camera.on-scrim|camera.scrim-over-white 6.6869 < 6.69` at 6.69. Outline on outline-variant gives 2.6516 < 3.0 (dod)."
  - "A2 [R3] test_essential_pair_is_not_decorative - the light outline-variant binding marked essential gives its INVALID_CLASSIFICATION line (dod)."
  - "A3 [R4] test_pure_color_needs_the_allowlist - light.on-error or camera.scrim removed from the allowlist, and an added dark token of lowercase white, each give their PURE_COLOR_USE line (dod)."
  - "A4 [R5] The four tests of T1-CONTRAST-METADATA pass unchanged, and check-contrast.py prints `Checked 75 bindings, 0 contrast findings.` on DESIGN.md (dod)."
  - "A5 The CI context command `python -B -m unittest discover -s tests -p test_context*.py` passes, and check-context.py reports 0 context violations (dod)."
  - "A6 RED first - with only the three new tests on this card's base, the DoD exits 1 and the three new tests fail. Attempt evidence holds the exit code and the failing test names."
  - "A7 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions of the section Selftest before merge. Attempt evidence records the commits, commands and result lines."
dod_command: python -B -m unittest discover -s tests -p test_context_contrast.py -v && python -B -m unittest discover -s tests -p test_context*.py && python -B scripts/check-context.py && python -B scripts/check-contrast.py && echo [DOD-PASS]
dod_exit: 0
dod_assert: The first run prints Ran 7 tests and OK, and the second prints OK. check-context.py prints 0 context violations, check-contrast.py prints Checked 75 bindings, 0 contrast findings., and the command prints [DOD-PASS]. On base the first run prints Ran 4 tests and OK.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants M9 to M17 of the section Mutants, one at a time in the card worktree. Check the checker's SHA-256 before each mutant, and restore it by bytes after. Each mutant must make its named test fail with an assertion, and the unchanged tree must pass.
doc_sync: None after merge. T0-CONTRAST-CI-CONTRACT aligns context/DESIGN.md with the checks.
---

# T1-CONTRAST-RATIOS

## Deliverable
`scripts/check-contrast.py` also reports a binding under its minimum ratio, an essential decorative binding and a pure color outside the allowlist (issue #602).
- CONTRAST_RATIO compares the unrounded WCAG ratio of a binding with its `minRatio`.
- INVALID_CLASSIFICATION rejects a binding that is essential and decorative.
- PURE_COLOR_USE scans each light, dark and camera token for `#000000` and `#FFFFFF`, in either letter case.
- `tests/test_context_contrast.py` gains three tests.

## Why
Issue #602: the build gate pseudocode at `context/DESIGN.md:1485-1503` has a ratio, a classification and a pure-color line. No build step runs them.
`DESIGN.md:1313` defines the luminance and ratio, and states that CI compares the unrounded value.
T1-CONTRAST-METADATA resolves the tokens and checks the recorded values. This card adds the remaining lines of the first two pseudocode loops.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides.
Codex card 1, "resolver, ratios and metadata fixtures", forecast 140 to 150 lines. Its prototype measured 156 lines before run records.
So card 1 is split in two: T1-CONTRAST-METADATA, then this card. Both change the same two files, so this card depends on the first.
`plans/contrast-gate.md` records the split, the hold of Codex card 2 and the boundaries of cards 3 and 4.
In the card agreement, Codex required the case-insensitive pure-color check, the plan and the full selftest before merge.

## How
- Luminance follows `DESIGN.md:1313` channel by channel. The ratio is `(lighter + 0.05) / (darker + 0.05)`.
- A binding gets a ratio only when both of its tokens resolved and matched. Otherwise the metadata findings already report it.
- The checker fails when the unrounded ratio plus 0.0001 is below minRatio. The pseudocode names that tolerance.
- So a minRatio of 6.69 on the camera pair fails, although its ratio rounds to 6.69.
- The scanned names are the exact `namespaceResolution` keys plus each role of each `<namespace>.<role>` block.
- The pure-color check compares the upper-case value, because the hex grammar accepts lower case.
- The expected ratios 6.6869 and 2.6516 come from an independent calculation in Node, not from the checker.

## Size estimate
On the prototype of T1-CONTRAST-METADATA, this prototype adds 43 lines and deletes 1: 24 and 1 in `check-contrast.py`, and 19 in the test file.
That leaves 106 lines for run records.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 19 s to 26 s here. Most of it is `test_context_gates.py`, which builds Git fixtures.

## Mutants (hygiene)

| Mutant | Test that must fail |
|---|---|
| M9 a ratio under the minimum is not reported | `test_ratio_under_the_minimum` |
| M10 the ratio is rounded to two decimals before the comparison | `test_ratio_under_the_minimum` |
| M11 the darker side gets 0.5 in place of 0.05 | `test_ratio_under_the_minimum` |
| M12 an essential decorative binding is accepted | `test_essential_pair_is_not_decorative` |
| M13 a pure color outside the allowlist is accepted | `test_pure_color_needs_the_allowlist` |
| M14 the scan skips the `<namespace>.<role>` blocks | `test_pure_color_needs_the_allowlist` |
| M15 the scan skips the exact names | `test_pure_color_needs_the_allowlist` |
| M16 the tolerance grows from 0.0001 to 0.01 | `test_ratio_under_the_minimum` |
| M17 the pure-color check is case-sensitive | `test_pure_color_needs_the_allowlist` |

Guard sweep: each new `findings.append` branch, the tolerance, the letter case and both halves of the scan have a mutant.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. `scripts/` is meta-layer (`CLAUDE.md:29`).
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
Launch it through the PowerShell tool, not Bash (`CLAUDE.md` L17). The run is not part of `dod_command`: recorded runs took 24 to 37 minutes.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. Any other failure stops the card for an owner ruling.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `Ran 7 tests`, `OK`, `0 context violations`, `Checked 75 bindings, 0 contrast findings.` and `[DOD-PASS]`.

## Attempt evidence
Prototype of 2026-12-21 in a scratch worktree, on a commit of the T1-CONTRAST-METADATA prototype over origin/master 9178c5e0. Windows 11, Python 3.13.13, through cmd.exe.
- RED, the new tests with the checker of T1-CONTRAST-METADATA: exit 1, `FAILED (failures=3)`. Each new test fails on exit 0 where it expects 1. The four earlier tests pass.
- DoD: exit 0 in 19 s, `Ran 7 tests`, `OK`, `0 context violations`, `Checked 75 bindings, 0 contrast findings.` and `[DOD-PASS]`.
- Mutants M9 to M17: each kills its named test with an assertion failure. The unchanged tree M0 passes, and the checker's SHA-256 matched after the batch.
- The prototype did not run the full selftest of A7.

Card run of 2026-12-21 in the card worktree on base b1a31d13. Windows 11, Python 3.13.13, DoD through cmd.exe.

| Item | Proof | Result |
|---|---|---|
| A1 | `test_ratio_under_the_minimum` | Pass. 6.68 passes, 6.69 gives `6.6869 < 6.69`, light outline on outline-variant gives `2.6516 < 3.0`. Node computed 6.686914 and 2.651614. |
| A2 | `test_essential_pair_is_not_decorative` | Pass. |
| A3 | `test_pure_color_needs_the_allowlist` | Pass, for light.on-error, camera.scrim and an added `dark.scrim-white` of `#ffffff`. |
| A4 | DoD: the four earlier tests and `check-contrast.py` | Pass, `Checked 75 bindings, 0 contrast findings.` |
| A5 | DoD: `test_context*.py` and `check-context.py` | Pass, `Ran 24 tests`, `OK`, `0 context violations`. |
| A6 | DoD on RED commit 6432fef2 (base plus the three tests) | Exit 1, `FAILED (failures=3)`: the three new tests, each on exit 0 where 1 is expected. |
| A7 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 0261344c, 20:35 to 21:01 UTC | Exit 0, `selftest: PASS`, every `[GATE-RESULT]` PASS (1 to 16, 17pre, 17post, 17t+17ac). |
| Hygiene | Mutants M9 to M17, one at a time | Each kills its named test with an assertion. M0 passes. Checker SHA-256 7d2fa3bc restored. |

Guard sweep, each loosened form against `tests/test_context_contrast.py`:
- The ratio check only for a binding without a metadata finding, loosened to every binding: `test_ratio_under_the_minimum` fails. A test assertion added for this guard: a mismatched camera value gives only its VALUE_MISMATCH line.
- The lighter and darker order reversed, the allowlist exemption removed, the usage or the essential condition removed: `test_design_metadata_passes` fails.
- The tolerance, the rounding, the letter case and both halves of the scan: M10, M16, M17, M14 and M15.

## PR summary

### What
`scripts/check-contrast.py` reports a contrast metadata binding under its minimum ratio, an essential decorative binding and a pure color outside the allowlist.

### Why / Intent
Issue #602: the ratio, classification and pure-color lines of the DESIGN.md build gate existed only as pseudocode.

### How / Behaviour
The checker fails when the unrounded ratio plus 0.0001 is below minRatio. It scans every token for pure black and white, in either letter case, outside `pureColorAllowlist`.

### System impact
One script and its test file. CI runs the tests in its existing context step. No workflow, app or document changes.

### Security
The checker reads one local file and writes nothing. The tests write only to a temporary directory.

### Tests and review
Three new tests in `tests/test_context_contrast.py`, with expected ratios from an independent calculation. The full local selftest runs before merge, and R3 reviews the diff.

### Risk
Low. A DESIGN.md edit that lowers a pair under its minimum now fails the CI context step.

### Ownership
Card T1-CONTRAST-RATIOS, issue #602.

### Docs
None. T0-CONTRAST-CI-CONTRACT updates DESIGN.md.
