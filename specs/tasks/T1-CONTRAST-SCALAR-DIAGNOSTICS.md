---
id: T1-CONTRAST-SCALAR-DIAGNOSTICS
title: scripts/check-contrast.py reports UNRESOLVED_TOKEN for a scalar continued after a blank line and INVALID_HEX for an empty double-quoted scalar
status: todo
depends_on: [T1-CONTRAST-RATIOS]
parallelizable_with: []
allow_paths:
  - scripts/check-contrast.py
  - tests/test_context_contrast.py
  - specs/tasks/T1-CONTRAST-SCALAR-DIAGNOSTICS.md
plan_ref: plans/contrast-gate.md
requirements:
  - R1. IF one or more blank lines and then a line indented three or more spaces follow a token line, THEN the checker shall report UNRESOLVED_TOKEN for each binding that names the token.
  - R2. WHEN blank lines of zero, one or two spaces separate two token lines under one top-level key, the checker shall resolve both tokens.
  - R3. WHEN a token's value is an empty double-quoted scalar, the checker shall resolve it to the empty string and report INVALID_HEX with the pair, the name and an empty value field.
  - R4. The checker shall keep the finding lines, the summary line, the exit codes and the standard-library-only rule of T1-CONTRAST-METADATA and T1-CONTRAST-RATIOS.
forbid:
  - A change to context/DESIGN.md, the Compose theme, .github/workflows/ci.yml or a frozen path
  - A network call, a third-party package, or a write outside a temporary directory in the checker or the tests
  - A change to an existing test of tests/test_context_contrast.py
non_goals:
  - "Other YAML forms. Block, flow, single-quoted, commented and continued scalars stay unsupported and give UNRESOLVED_TOKEN, as T1-CONTRAST-METADATA set."
  - "A line of three or more spaces only, after a token line, still makes the token unresolved, as on base (fail closed). R2 does not cover such a line."
  - "A YAML parser. Issue 680 keeps the checker on the Python standard library."
  - "Token parity, pair coverage and the CI contract. The other cards of plans/contrast-gate.md own them."
acceptance:
  - "A1 [R1] test_blank_line_inside_a_namespace - three `on-primary` forms each exit 1 with exactly the two UNRESOLVED_TOKEN lines of the on-primary bindings and `2 contrast findings`. The forms put an empty line after `FFFFFF`, a two-space line after quoted `#FFFFFF`, and a one-space line after `FFFFFF`, each before a deeper `x` line (dod)."
  - "A2 [R2] test_blank_line_inside_a_namespace - an empty line, a one-space line and a two-space line after `on-primary` leave the checker at exit 0 with empty standard error (dod)."
  - "A3 [R3] test_empty_quoted_scalar_is_invalid_hex - `on-primary: \"\"` exits 1 with exactly the two INVALID_HEX lines of the on-primary bindings, each with an empty value field, and `2 contrast findings` (dod)."
  - "A4 [R4] The seven tests of T1-CONTRAST-METADATA and T1-CONTRAST-RATIOS pass unchanged, and check-contrast.py prints `Checked 75 bindings, 0 contrast findings.` on DESIGN.md (dod)."
  - "A5 The CI context command `python -B -m unittest discover -s tests -p test_context*.py` passes, and check-context.py reports 0 context violations (dod)."
  - "A6 RED first - with only the two new tests and their helper on this card's base, the DoD exits 1 and both new tests fail. Attempt evidence holds the exit code and the failing test names."
  - "A7 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions of the section Selftest before merge. Attempt evidence records the commits, commands and result lines."
dod_command: python -B -m unittest discover -s tests -p test_context_contrast.py -v && python -B -m unittest discover -s tests -p test_context*.py && python -B scripts/check-context.py && python -B scripts/check-contrast.py && echo [DOD-PASS]
dod_exit: 0
dod_assert: The first run prints Ran 9 tests and OK, and the second prints OK. check-context.py prints 0 context violations, check-contrast.py prints Checked 75 bindings, 0 contrast findings., and the command prints [DOD-PASS]. On base the first run fails test_blank_line_inside_a_namespace and test_empty_quoted_scalar_is_invalid_hex, and the other 7 tests pass.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants M18 to M23 of the section Mutants, one at a time in the card worktree. Check the checker's SHA-256 before each mutant, and restore it by bytes after. Each mutant must make its named test fail with an assertion, and the unchanged tree must pass.
doc_sync: None after merge. T0-CONTRAST-CI-CONTRACT aligns context/DESIGN.md with the checks.
---

# T1-CONTRAST-SCALAR-DIAGNOSTICS

## Deliverable
`scripts/check-contrast.py` classifies two frontmatter scalar forms correctly (issue #680).
- A scalar continued after a blank line gives UNRESOLVED_TOKEN, not INVALID_HEX (finding F2).
- An empty double-quoted scalar `""` gives INVALID_HEX with an empty value, not UNRESOLVED_TOKEN (findings F9 and F10).
- A blank line of zero, one or two spaces inside a top-level key no longer hides the tokens after it.
- `tests/test_context_contrast.py` gains two tests and one helper.

## Why
Issue #680: R3 decision 4 of T1-CONTRAST-METADATA (PR 681) raised F2, F9 and F10. The owner deferred them on 2026-12-21.
- On base, `check-contrast.py:21` collects a namespace body as lines that start with two spaces. An empty or one-space line ends the body.
- So the continuation check at `:19` sees no deeper line, and `on-primary: FFFFFF`, an empty line and `    x` give INVALID_HEX.
- Every token after that line is lost, and its bindings give UNRESOLVED_TOKEN (66 findings in the probe).
- Two continued forms exit 0 on base, so they fail open. One is quoted `"#FFFFFF"`, a two-space line and `    x`.
- The other is `onCameraScrim: "#FFFFFF"`, the last token of `interaction`, then a one-space line and `    x`.
- The quoted alternative at `:19` needs one character, so `""` matches no token and gives UNRESOLVED_TOKEN.
- T1-CONTRAST-METADATA R2 asks for INVALID_HEX on a supported one-line scalar that is not a hex color.
- DESIGN.md uses none of these forms. On origin/master 8699fda0 the checker reads 75 bindings with 0 findings.

## Decision
The owner's standing delegation lets Codex's solution decide: section #680 of the W3 answer, card T1-CONTRAST-SCALAR-DIAGNOSTICS.
It sets the contract, the two allow_paths, `depends_on: [T1-CONTRAST-RATIOS]` and the RED cases.
It suggested a line-oriented namespace reader with pending scalar state.
The prototype edits the existing two regular expressions instead. In the card agreement, Codex found the regular expressions sufficient and the reader optional.
Codex also required one-space blank lines, exact finding lines for each continued form, and R2 limited to blank lines of at most two spaces.
T1-CONTRAST-RATIOS (PR 685) changed both files, so this card starts from origin/master after it.
No registered todo card changes either file. T1-CONTRAST-DARK-PALETTE and T1-CONTRAST-DARK-DERIVED change Kotlin files only.
IF T1-CONTRAST-TOKEN-PARITY is registered and edits either file, THEN it runs after this card.

## How
- The namespace body also takes empty and one-space lines: `((?:(?:  .*| ?)\n)*)`. A line of two or more spaces was already in it.
- The continuation check skips blank lines first: `(?!(?:\n *)*\n   )`. A blank line there is empty or holds spaces only.
- The quoted alternative accepts zero characters: `\"([^\"\n]*)\"`.
- `re.findall` returns an empty string for the alternative that did not match. A matched token therefore always has a string value.
- An absent token stays None. `main` keeps its `is None` test, so an empty value reaches the INVALID_HEX branch.
- The INVALID_HEX line keeps its form `INVALID_HEX <pair> <name> <value>`. With an empty value, the line ends in a space.
- `light.on-primary` is the foreground of one binding and the background of another. So each edited form gives two lines.
- The helper `on_primary_gives` edits the `on-primary` anchor of the existing tests through `check`.
- It asserts exit 1, the exact standard error lines and their count in the summary. It matches the binding count with `\d+`.

## Size estimate
The prototype on 8699fda0 adds 22 lines and deletes 2: 3 and 2 in `check-contrast.py`, and 19 in the test file.
That leaves 126 lines for run records, the selftest record included. Keep each record to one line a fact.
This card counts the added and deleted lines of every file in the card PR, run records included.
That limit is stricter than the `_TEMPLATE.md` budget, which leaves out the card file and is advisory on the github ship path.
A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's full DoD took 45 s to 51 s in three passing runs here; `dod.txt` holds the last. Most of it is `test_context_gates.py`, which builds Git fixtures.

## Mutants (hygiene)

| Mutant | Test that must fail |
|---|---|
| M18 the quoted alternative needs one character again | `test_empty_quoted_scalar_is_invalid_hex` |
| M19 the namespace body takes only lines that start with two spaces, as on base | `test_blank_line_inside_a_namespace` |
| M20 the continuation check skips no blank line | `test_blank_line_inside_a_namespace` |
| M21 the continuation check skips empty lines only, not lines of spaces | `test_blank_line_inside_a_namespace` |
| M22 `main` treats an empty value as unresolved (`not source` for `source is None`) | `test_empty_quoted_scalar_is_invalid_hex` |
| M23 a one-space line ends the namespace body (`(?:  .*)?\n`) | `test_blank_line_inside_a_namespace` |

Guard sweep: each changed expression, each blank line width and the empty-against-absent test in `main` have a mutant.

## Selftest before merge
`CLAUDE.md:117` asks for a full local selftest before merge of a meta-layer change. `scripts/` is meta-layer (`CLAUDE.md:29`).
The lane runs `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
Launch it through the PowerShell tool, not Bash (lesson L17). The run is not part of `dod_command`: recorded runs took 24 to 37 minutes.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. Any other failure stops the card for an owner ruling.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `Ran 9 tests`, `OK`, `0 context violations`, `Checked 75 bindings, 0 contrast findings.` and `[DOD-PASS]`.

## PR summary
### What
`scripts/check-contrast.py` now classifies two frontmatter scalar forms correctly. Two new tests cover them.

### Why / Intent
GitHub issue 680 (findings F2, F9 and F10 of PR 681). A blank line hid tokens, and `""` gave the wrong finding.

### How / Behaviour
A namespace body keeps empty and one-space lines. The continuation check skips blank lines before it looks for a deeper line. The quoted form accepts zero characters, so `""` gives INVALID_HEX.

### System impact
The checker reads the same 75 bindings of DESIGN.md with 0 findings. Finding lines, the summary line and exit codes keep their form.

### Security
Not applicable. The checker reads one local file and uses the Python standard library only.

### Tests and review
Two new tests and one helper; the seven earlier tests pass unchanged. Six mutants each fail a named test. R3 reviews the candidate.

### Risk
Low. A line of three or more spaces only, after a token line, still makes the token unresolved (fail closed).

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 680.

### Docs
None. DESIGN.md uses none of these forms.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `test_blank_line_inside_a_namespace`, three continued forms | pass; M19 to M21 and M23 fail it |
| A2 | `test_blank_line_inside_a_namespace`, blank lines of 0, 1 and 2 spaces | pass |
| A3 | `test_empty_quoted_scalar_is_invalid_hex` | pass; M18 and M22 fail it |
| A4 | DoD: `Ran 9 tests` OK, `Checked 75 bindings, 0 contrast findings.` | pass |
| A5 | DoD: `test_context*.py` OK, `0 context violations`, `[DOD-PASS]` | pass |
| A6 | RED on a133d57d + tests (070dadb6): DoD exit 1, 9 tests, 2 failed on assertions: the two new tests | met |
| A7 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 64fe6c96, 2026-12-22 12:39 to 13:08 +13:00 | exit 0, `selftest: PASS`, 5 shards `failed=none`; no failure to compare with base |
- Mutants M18 to M23, one at a time on 64fe6c96, checker SHA-256 8b82c4cf checked before each and restored by bytes: each exit 1, its named test failing on an assertion; unchanged tree OK.
- Guard sweep: each changed expression, each blank-line width and the `is None` test in `main` have a mutant above; none survived.
