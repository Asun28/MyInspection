---
id: T0-CONTRAST-CI-CONTRACT
title: context/DESIGN.md states the contrast coverage that scripts/check-contrast.py measures and names each finding code it reports
status: todo
depends_on: [T1-CONTRAST-PAIR-COVERAGE]
parallelizable_with: []
allow_paths:
  - context/DESIGN.md
  - tests/test_context_contrast.py
  - specs/tasks/T0-CONTRAST-CI-CONTRACT.md
plan_ref: plans/contrast-gate.md
requirements:
  - R1. The section CI contrast gate metadata of DESIGN.md shall state (a) the checker and the CI step that runs it, (b) that each finding fails the build, and (c) the component pairs, with both themes, grounds and scrim composite.
  - R2. The section shall state (d) the status pairs and the privacy binding, (e) the readable color field and what fails as unexpanded, and (f) parity of `colors` and `dark-colors` hex tokens without `on-privacy`.
  - R3. The build gate pseudocode shall name exactly the finding codes that scripts/check-contrast.py writes, each as `BUILD_FAIL(<code>)`.
  - R4. The section shall state the pairs the gate cannot see, with no promise that every rendered pair has a binding or that a new rendered pair fails the build.
forbid:
  - A change to a color token, a binding, `namespaceResolution`, `pureColorAllowlist` or a contrast table of context/DESIGN.md
  - A change to scripts/check-contrast.py, .github/workflows/ci.yml, the Compose theme or a frozen path
  - A change to an existing test method of tests/test_context_contrast.py
non_goals:
  - "A CI change. The context step at `ci.yml:96-98` runs `test_context*.py` on every pull request, docs-only ones included. `test_design_metadata_passes` runs the checker on the tracked files there."
  - "A new check. The earlier cards of plans/contrast-gate.md own the checker."
  - "The dark token contrast map, the state glyph contrast map and line 1514. They describe bindings, and the checker still validates each binding."
  - "The duty labels of T4-DESIGN-PAIR-USAGE-DUTIES. Its forbid line quotes the old line 1388; the section Conflicts holds the point."
acceptance:
  - "A1 [R3] test_design_names_each_finding_code - the pseudocode fence names exactly the codes the checker writes: 13 on the prototype, MISSING_METADATA among them (dod)."
  - "A2 [R1] [R2] The paragraphs that replace line 1388 make statements (a) to (f), and each matches the checker of T1-CONTRAST-PAIR-COVERAGE (reviewer-verified against the diff)."
  - "A3 [R4] The section names screen code, Material 3 defaults, inherited colors, rendered pixels and ground-only components as outside the gate. No sentence and no pseudocode line requires a binding for a pair that no component field or status color declares (reviewer-verified against the diff)."
  - "A4 The 14 earlier tests pass unchanged. check-contrast.py prints `Checked 75 bindings, 0 contrast findings.`, the CI context command passes and check-context.py reports 0 context violations (dod)."
  - "A5 RED first - with only the test change on this card's base, the DoD exits 1. Then test_design_names_each_finding_code fails on an assertion that lists the nine codes DESIGN.md lacks. Attempt evidence holds the exit code and the test name."
  - "A6 The PR summary holds `Closes #602`, so issue 602 closes when the card PR merges (reviewer-verified against the diff)."
dod_command: python -B -m unittest discover -s tests -p test_context_contrast.py -v && python -B -m unittest discover -s tests -p test_context*.py && python -B scripts/check-context.py && python -B scripts/check-contrast.py && echo [DOD-PASS]
dod_exit: 0
dod_assert: The first run prints Ran 15 tests and OK, and the second prints OK. check-context.py prints 0 context violations, check-contrast.py prints Checked 75 bindings, 0 contrast findings., and the command prints [DOD-PASS]. On base with only the test change, the first run fails test_design_names_each_finding_code, and the other 14 tests pass.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants MD1 to MD4 of the section Mutants, one at a time in the card worktree. Check the changed file's SHA-256 before each mutant, and restore it by bytes after. Each mutant must make test_design_names_each_finding_code fail with an assertion, and the unchanged tree must pass.
doc_sync: None after merge. This card is the DESIGN.md sync of plans/contrast-gate.md. The registration commit updates the plan.
---

# T0-CONTRAST-CI-CONTRACT

## Deliverable
context/DESIGN.md describes the contrast gate that CI runs, not a gate for every rendered pair (issue #602, Codex card 4).
- Four paragraphs replace line 1388. They name the checker, the CI step, the required pairs, the readable color field, parity and the pairs outside the gate.
- The build gate pseudocode names each of the 13 finding codes. Its loop over rendered pairs becomes the component, status and privacy checks.
- `tests/test_context_contrast.py` gains one test: the pseudocode names exactly the codes that the checker writes.
- Issue #602 closes when this card merges.

## Why
Issue #602, acceptance item 3: "Align the remaining specification with the coverage demonstrated by those tests."
- Line 1388 says every rendered pair has a binding and a new rendered pair without one fails the build. No check sees rendered pairs.
- Lines 1501-1502 loop over `renderedForegroundBackgroundPairs`. The checker reads the components block and the Compose status colors.
- The pseudocode names 4 codes. After T1-CONTRAST-PAIR-COVERAGE the checker writes 13, so a reader of DESIGN.md misses 9.

## Decision
The owner ruled in session on 2026-12-21 (Codex answer A22).
The ruling: "Card 4 may update context/DESIGN.md to describe the measured coverage, and reuses the existing CI context step where it is enough."
- The rewrite covers line 1388, the four `require` lines at 1489-1492 and lines 1501-1502. The `require` lines name no code, so R3 needs them.
- The paragraphs describe the coverage by rule, not by count. A count goes stale with the next component row; the card evidence records it.
- They name no general duty for a new rendered pair. The gate sees only a pair that a component field or status color declares.
- The CI context step is enough. It runs `python -B -m unittest discover -s tests -p 'test_context*.py'` without a condition (`ci.yml:96-98`).
- `test_design_metadata_passes` runs the checker on the tracked DESIGN.md and theme and requires exit 0 and empty standard error.
- So a finding fails the step and the required check on every pull request, docs-only ones included. No CI change is needed.

The new test reads text, because the deliverable is text. The changed artifact, DESIGN.md, is what the RED reads.
- The test reads the codes from the checker's f-strings, where each code is a literal: `f"<CODE> ...`. A code written in another form escapes it.
- It reads only the pseudocode fence, so a code in prose does not count.
- It requires MISSING_METADATA among them, so an empty match cannot pass.
- A later checker code without a DESIGN.md line fails this test, and so does a DESIGN.md code without a checker line.

## Conflicts
T4-DESIGN-PAIR-USAGE-DUTIES (todo) also changes context/DESIGN.md, so the two cards do not run in parallel.
Its forbid line 4 forbids weakening the floor "every rendered pair has an exact entry, else the build fails". This card replaces that sentence by the owner's ruling.
That card's A2 keeps one entry a pair; T1-CONTRAST-PAIR-COVERAGE adds DUPLICATE_BINDING, which enforces it.
The owner decides whether that forbid line is amended to name the measured gate before that card runs.

## Facts read on 2a08b36c plus the T1-CONTRAST-PAIR-COVERAGE prototype (2026-12-22)
- Line 1388 and lines 1501-1502 hold the text that issue #602 cites, at the same line numbers on 2a08b36c.
- The checker writes 13 codes. DESIGN.md names CONTRAST_RATIO, INVALID_CLASSIFICATION, PURE_COLOR_USE and MISSING_METADATA.
- On the prototype the components block gives 39 pair checks over 33 bindings. 8 status pairs match by value and 2 privacy bindings by name.
- `divider` and `focus-indicator` declare no pair.
- `git grep` finds `renderedForegroundBackgroundPairs` only in DESIGN.md.
- T4-DESIGN-PAIR-USAGE-DUTIES (lines 16 and 43) and T1-CONTRAST-METADATA (line 58) restate the line 1388 promise. This card leaves both cards unchanged.
- No JVM test or selftest gate reads the changed DESIGN.md lines.
- This card changes no meta-layer path (`scripts/`, `.claude/`, `.github/`, `CLAUDE.md:29`), so it needs no full local selftest.

## Size estimate
The prototype adds 42 lines and deletes 6: 33 and 6 in DESIGN.md, and 9 in the test file.
That leaves 102 lines for run records. Keep each record to one line a fact.
This card counts the added and deleted lines of every file in the card PR, run records included.
A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 28 s to 51 s. Most of it is `test_context_gates.py`.

## Mutants (hygiene)

| Mutant | File | Test that must fail |
|---|---|---|
| MD1 the THEME_OFF_PALETTE line is gone | context/DESIGN.md | `test_design_names_each_finding_code` |
| MD2 the status loop names MISSING_STATUS_METADATA | context/DESIGN.md | `test_design_names_each_finding_code` |
| MD3 the PAIR_UNEXPANDED line of the components loop is gone | context/DESIGN.md | `test_design_names_each_finding_code` |
| MD4 the checker writes BINDING_TWICE for DUPLICATE_BINDING | scripts/check-contrast.py | `test_design_names_each_finding_code` |

MD4 is a probe of the test only; the card does not change the checker. Each mutant runs in the card worktree and is restored by bytes.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `Ran 15 tests`, `OK`, `0 context violations`, `Checked 75 bindings, 0 contrast findings.` and `[DOD-PASS]`.

## PR summary
### What
`context/DESIGN.md` now describes the contrast gate that CI runs. One new test keeps its finding codes equal to those of `scripts/check-contrast.py`. Closes #602

### Why / Intent
DESIGN.md said that every rendered pair has a binding and that a new pair without one fails the build. No check sees rendered pairs. The pseudocode also missed 9 of the 13 finding codes.

### How / Behaviour
Four paragraphs state the checker, the CI step, the required pairs, token parity and the pairs outside the gate. The pseudocode names each finding code.

### System impact
Documentation and one test only. The checker, the CI workflow, the color tokens, the bindings and the Compose theme do not change.

### Security
Not applicable. The change adds no input, permission or dependency.

### Tests and review
The new test failed first and listed the nine missing codes. The 14 earlier tests pass unchanged. Four mutants each fail the new test. R3 reviews the candidate.

### Risk
Low. A new checker code without a DESIGN.md line now fails the CI context step.

### Ownership
The aidlc loop owns this card. The repository owner ruled on the rewrite on 2026-12-21.

### Docs
This card is the documentation change. No other document describes the gate.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `test_design_names_each_finding_code` | pass, 13 codes on both sides; MD1 to MD4 each fail it |
| A2 | paragraphs 1 to 3 of CI contrast gate metadata, read against the checker | for R3 |
| A3 | paragraph 4 and the pseudocode; `renderedForegroundBackgroundPairs` is gone | for R3 |
| A4 | the `dod_command` | exit 0: `Ran 15 tests` OK, `test_context*.py` OK, `0 context violations`, `Checked 75 bindings, 0 contrast findings.`, `[DOD-PASS]` |
| A5 | the `dod_command` on 91d5158f (base e81f3981 plus the test) | exit 1, `Ran 15 tests`, `failures=1`: `test_design_names_each_finding_code` lists the nine missing codes |
| A6 | `## PR summary`, What | holds `Closes #602` |
- Mutants ran one at a time on 3f8972e3. SHA-256 was checked before each (DESIGN.md 942f7afc, checker f00317e8) and the bytes restored after.
- Guard sweep: without the fence, a code in prose fails the test; without the MISSING_METADATA floor, two empty code sets pass it. The unchanged test handles both.
- GitHub closed issue 602 on 2026-12-22, when the registration commit aecba72a reached master.
