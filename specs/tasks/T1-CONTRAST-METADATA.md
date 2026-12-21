---
id: T1-CONTRAST-METADATA
title: scripts/check-contrast.py resolves every binding of the DESIGN.md contrast metadata to its frontmatter token and reports an unresolved token, an invalid hex value or a mismatched value
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - scripts/check-contrast.py
  - tests/test_context_contrast.py
  - specs/tasks/T1-CONTRAST-METADATA.md
plan_ref: plans/contrast-gate.md
requirements:
  - R1. IF namespaceResolution maps a binding's foreground or background to no frontmatter value, THEN the checker shall report UNRESOLVED_TOKEN with the pair and the name.
  - R2. IF a resolved token value is not a six-digit hex color, THEN the checker shall report INVALID_HEX with the pair, the name and the value.
  - R3. IF a binding's value or backgroundValue differs from its resolved token, THEN the checker shall report VALUE_MISMATCH with the pair, the field and both values.
  - R4. The checker shall resolve an alphaCompositeSrgb rule as the per-channel sRGB mix, rounded half up, only when its alpha equals the Opacity token beside its source.
  - R5. IF the file has no CI contrast gate metadata block, THEN the checker shall exit 1 with a message that names the missing block.
  - R6. The checker shall print each finding on its own line to standard error and one summary line to standard output, and exit 1 when it found any.
forbid:
  - A change to context/DESIGN.md, the Compose theme, .github/workflows/ci.yml or a frozen path
  - A network call, a third-party package, or a write outside a temporary directory in the checker or the tests
non_goals:
  - "Contrast ratios, the decorative classification and the pure-color allowlist. T1-CONTRAST-RATIOS adds them on top of this card."
  - "Parity between the Compose theme and the DESIGN.md tokens. Codex card 2, T1-CONTRAST-TOKEN-PARITY, waits for an owner decision on the dark palette."
  - "Rendered pairs without a binding, and duplicate bindings. T1-CONTRAST-PAIR-COVERAGE owns MISSING_METADATA."
  - "An explicit CI step for the checker and the DESIGN.md text that describes the gate. T0-CONTRAST-CI-CONTRACT owns both."
  - "YAML forms other than a two-space `key: value` line under a top-level key, such as flow maps or multi-line scalars. A token in such a form does not resolve, and the checker reports UNRESOLVED_TOKEN."
  - "Malformed JSON, or a binding without foreground, background, value or backgroundValue. The checker ends with a Python error and exit 1 (fail closed)."
acceptance:
  - "A1 [R1] [R6] test_design_metadata_passes - the checker exits 0 on context/DESIGN.md, writes nothing to standard error and prints `Checked <n> bindings, 0 contrast findings.` (dod)."
  - "A2 [R3] [R4] test_value_matches_its_light_dark_or_camera_token - a changed light value, dark token or camera scrim each exits 1 with its exact VALUE_MISMATCH line (dod)."
  - "A3 [R1] [R2] [R4] test_token_resolves_to_a_hex_value - a misspelt role and a cameraScrimOpacity of 0.5 each give UNRESOLVED_TOKEN, and a three-digit token gives INVALID_HEX (dod)."
  - "A4 [R5] test_missing_metadata_block - a renamed metadata heading exits 1 with `no CI contrast gate metadata block` (dod)."
  - "A5 The CI context command `python -B -m unittest discover -s tests -p test_context*.py` passes with the new tests, and check-context.py reports 0 context violations (dod)."
  - "A6 The checker's docstring states that it checks declared bindings only and finds no rendered pair without a binding (reviewer-verified against the diff)."
  - "A7 RED first - with only the test file on this card's base, the DoD exits 1 and the four tests fail. Attempt evidence holds the exit code and the failing test names."
  - "A8 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions of the section Selftest before merge. Attempt evidence records the commits, commands and result lines."
dod_command: python -B -m unittest discover -s tests -p test_context_contrast.py -v && python -B -m unittest discover -s tests -p test_context*.py && python -B scripts/check-context.py && python -B scripts/check-contrast.py && echo [DOD-PASS]
dod_exit: 0
dod_assert: The first run prints Ran 4 tests and OK, and the second prints OK. check-context.py prints 0 context violations, check-contrast.py prints Checked 75 bindings, 0 contrast findings., and the command prints [DOD-PASS]. On base the first run exits 5 with NO TESTS RAN.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants M1 to M8 of the section Mutants, one at a time in the card worktree. Check the checker's SHA-256 before each mutant, and restore it by bytes after. Each mutant must make its named test fail with an assertion, and the unchanged tree must pass.
doc_sync: None after merge. T0-CONTRAST-CI-CONTRACT aligns context/DESIGN.md with the checks.
---

# T1-CONTRAST-METADATA

## Deliverable
`scripts/check-contrast.py` checks each binding of the DESIGN.md contrast metadata against the frontmatter token it names (issue #602).
- It resolves `light.<role>`, `dark.<role>` and the camera names through `namespaceResolution`.
- It computes `camera.scrim-over-white` from its `alphaCompositeSrgb` rule.
- It reports UNRESOLVED_TOKEN, INVALID_HEX and VALUE_MISMATCH, one line per finding, and exits 1 on any.
- New: `tests/test_context_contrast.py`, which the existing CI context step runs.

## Why
Issue #602: `context/DESIGN.md:1388` says that a new rendered pair without exact-pair metadata fails the build.
The checks at `DESIGN.md:1485-1503` exist only as pseudocode. On 9178c5e0, no script or test reads the metadata.
The theme tests at `FieldLedgerThemeContractTest.kt:52-97` and `:154-174` check chosen Compose values, not the metadata.
This card implements the first loop of that pseudocode, without its ratio and classification lines.

## Decision
The owner asked for Codex's solutions on 2026-12-20, and that solution decides.
It splits issue #602 into four cards: CONTRAST-METADATA, CONTRAST-TOKEN-PARITY, CONTRAST-PAIR-COVERAGE and CONTRAST-CI-CONTRACT.
It names `scripts/check-contrast.py` and `tests/test_context_contrast.py`, and keeps metadata validation apart from use-site coverage.
Codex card 1 forecast 140 to 150 lines. Its prototype measured 156 lines before run records.
So card 1 is split in two: this card, then T1-CONTRAST-RATIOS.
`plans/contrast-gate.md` records the split, the hold of Codex card 2 and the boundaries of cards 3 and 4.
In the card agreement, Codex agreed to the split and required the plan and the full selftest before merge.

## How
- The checker uses the Python standard library only, as `scripts/check-context.py` does. CI runs it on the runner's Python.
- It reads the frontmatter as top-level keys with their two-space `key: value` children. Deeper lines are not tokens.
- It reads the first `json` fence under the heading `### CI contrast gate metadata`.
- A name resolves through its exact `namespaceResolution` key, else through `<namespace>.<role>`.
- A composite mixes each sRGB channel as `alpha * source + (1 - alpha) * base`, rounded half up.
- The composite's alpha must equal the token named `<source>Opacity` beside its source, here `cameraScrimOpacity`.
- The tests copy the tracked DESIGN.md, make one edit, and run the checker on the copy. Each edit asserts that its anchor occurs once.
- The tests assert the exact finding line, an ASCII sentinel and its fields.
- The tests name `test_context_*.py`, so the CI step `Check repository and core boundaries` runs them, also on docs-only changes. No workflow changes.

## Size estimate
The prototype on 9178c5e0 adds 115 lines: 63 in `check-contrast.py` and 52 in the test file.
That leaves 35 lines for run records, the selftest record included. Keep each record to one line a fact.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 30 s to 41 s here. Most of it is `test_context_gates.py`, which builds Git fixtures.

## Mutants (hygiene)

| Mutant | Test that must fail |
|---|---|
| M1 an unresolved token is not reported | `test_token_resolves_to_a_hex_value` |
| M2 a resolved value is not checked as hex | `test_token_resolves_to_a_hex_value` |
| M3 a recorded value is not compared with its token | `test_value_matches_its_light_dark_or_camera_token` |
| M4 the composite alpha is not compared with the Opacity token | `test_token_resolves_to_a_hex_value` |
| M5 the composite drops the scrim color from the mix | `test_value_matches_its_light_dark_or_camera_token` |
| M6 every namespace resolves through the `light.<role>` rule | `test_design_metadata_passes` |
| M7 an exact `namespaceResolution` key is ignored | `test_design_metadata_passes` |
| M8 a missing metadata block is not reported | `test_missing_metadata_block` |

Guard sweep: each `findings.append` branch, the composite guard and the missing-block guard have a mutant.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. `scripts/` is meta-layer (`CLAUDE.md:29`).
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
Launch it through the PowerShell tool, not Bash (`CLAUDE.md` L17). The run is not part of `dod_command`: recorded runs took 24 to 37 minutes.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. Any other failure stops the card for an owner ruling.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `Ran 4 tests`, `OK`, `0 context violations`, `Checked 75 bindings, 0 contrast findings.` and `[DOD-PASS]`.

## Attempt evidence
Prototype of 2026-12-21 in a scratch worktree on origin/master 9178c5e0, Windows 11, Python 3.13.13, through cmd.exe.
- RED, test file on base: exit 1 in 1 s, `FAILED (failures=4)`. Each test fails because the checker file does not exist.
- DoD: exit 0 in 30 s, `Ran 4 tests`, `OK`, `Ran 14 tests`, `OK`, `0 context violations`, `Checked 75 bindings, 0 contrast findings.` and `[DOD-PASS]`.
- DoD on base: exit 5 at once, `NO TESTS RAN`.
- Mutants M1 to M8: each kills its named test with an assertion failure. The unchanged tree M0 passes, and the checker's SHA-256 matched after the batch.
- The prototype did not run the full selftest of A8.

Lane run of 2026-12-22 on base 17a5d114 (RED b73d5ba7, code a1217e90, R3 repairs 93095648, b34261f9, 6b48f7bf), Python 3.13.13, DoD through cmd.exe.

| Item | Proof | Result |
|---|---|---|
| A1 | `test_design_metadata_passes`, also with the scrim tokens as the last frontmatter line; DoD prints `Checked 75 bindings, 0 contrast findings.` | pass |
| A2 | `test_value_matches_its_light_dark_or_camera_token`, also alpha 0.9 over #0A0A0A gives #232323 (half up) | pass |
| A3 | `test_token_resolves_to_a_hex_value`, also a three-digit cameraScrim, an Opacity `invalid` and eight unsupported scalar forms (block, flow, unpaired or multi-line quote, continued, comment, single quote) give UNRESOLVED_TOKEN | pass |
| A4 | `test_missing_metadata_block` | pass |
| A5 | DoD: `Ran 21 tests` OK, `0 context violations`, `[DOD-PASS]`, exit 0 | pass |
| A6 | Checker docstring, lines 1-2 | reviewer |
| A7 | RED b73d5ba7: DoD exit 1, `FAILED (failures=4)`, all four tests fail at `assertEqual` (checker missing). Behavioural RED: a stub that counts bindings and resolves nothing exits 1, `failures=2`: A2 and A3 tests, `0 != 1` | pass |
| A8 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel`: a1217e90 exit 0 in 18.8 min; 93095648 exit 0 in 18.7 min; b34261f9 exit 0 in 18.3 min; 6b48f7bf exit 0 in 18.5 min; each 5 shards `failed=none`, `selftest: PASS`; no base comparison needed | pass |
| Mutants | M1-M8 each killed by its named test, M0 passes, SHA-256 restored; extra M9-M14, M16-M20 (source hex, Opacity number, block and flow forms, half-even, float mix, last line, leading space, comment, single quote, continuation, unpaired quote) each killed | pass |
| R3 1-2 | Blocked on float rounding, a non-number Opacity, block scalars, spaced scalars and a dropped last line; repaired in 93095648 and b34261f9. Each older checker fails the repaired tests at assertions | pass |
| R3 3 | Blocked on a multi-line quoted token; repaired in 6b48f7bf. The b34261f9 checker exits 0 on it, `0 != 1` | pass |

## PR summary

### What
`scripts/check-contrast.py` resolves every binding of the DESIGN.md contrast metadata to its frontmatter token. It reports an unresolved token, an invalid hex value or a mismatched value.

### Why / Intent
Issue #602: DESIGN.md promises a build failure for contrast metadata problems, but no script reads the metadata.

### How / Behaviour
The checker reads the frontmatter tokens and the metadata JSON of `context/DESIGN.md`, and resolves each name through `namespaceResolution`. It prints one line per finding and exits 1 on any.

### System impact
One new script and one new test file. CI runs the tests in its existing context step. No workflow, app or document changes.

### Security
The checker reads one local file and writes nothing. The tests write only to a temporary directory.

### Tests and review
`tests/test_context_contrast.py` runs the checker on the tracked DESIGN.md and on one-edit copies of it. The full local selftest runs before merge, and R3 reviews the diff.

### Risk
Low. A later DESIGN.md edit that breaks the metadata now fails the CI context step.

### Ownership
Card T1-CONTRAST-METADATA, issue #602.

### Docs
None. T0-CONTRAST-CI-CONTRACT updates DESIGN.md.
