---
id: T1-CONTRAST-PAIR-COVERAGE
title: scripts/check-contrast.py requires one binding for each color pair that the DESIGN.md components block or a Compose status color declares
status: todo
depends_on: [T1-CONTRAST-TOKEN-PARITY]
parallelizable_with: []
allow_paths:
  - scripts/check-contrast.py
  - tests/test_context_contrast.py
  - specs/tasks/T1-CONTRAST-PAIR-COVERAGE.md
plan_ref: plans/contrast-gate.md
requirements:
  - R1. WHEN a foreground color field of a `components` entry has no binding on its ground in a theme, the checker shall report `MISSING_METADATA <component>.<field> <foreground>|<background>`.
  - R2. The checker shall read the components block, its components, the readable color fields, both themes and the grounds as the section Pairs defines.
  - R3. WHEN no binding whose two names belong to a theme has the content of a non-privacy status color of that theme as value and its container as backgroundValue, the checker shall report `MISSING_METADATA <theme>.<status> <content>|<container>`.
  - R4. WHEN a theme has a privacy status color and no binding `<theme>.on-privacy-container|<theme>.privacy-container`, the checker shall report `MISSING_METADATA <theme>.privacy` with that pair.
  - R5. WHEN two or more bindings have the same foreground and background, the checker shall report `DUPLICATE_BINDING <foreground>|<background>` once.
  - R6. IF a components line names a color outside a readable color field, or a foreground field has no ground field, THEN the checker shall report `PAIR_UNEXPANDED <component> <line or field>`.
  - R7. IF the document has no `components:` line, THEN the checker shall exit 1 with the message `no components block`.
  - R8. The checker shall write finding lines in UTF-8 and keep the finding lines, summary line, exit codes and standard-library-only rule of the earlier contrast cards.
forbid:
  - A change to context/DESIGN.md, the Compose theme, .github/workflows/ci.yml or a frozen path
  - A network call, a third-party package, or a write outside a temporary directory in the checker or the tests
  - A change to an existing test method of tests/test_context_contrast.py
non_goals:
  - "The DESIGN.md text of the gate. T0-CONTRAST-CI-CONTRACT rewrites line 1388 and the pseudocode to this coverage."
  - "Pairs that no repository file declares: Material 3 component defaults, colors set in screen code, inherited colors and rendered pixels."
  - "The prose maps of section Colors (dark token contrast map, state glyph contrast map). Their pairs are bindings, which the earlier cards check."
  - "A component with a ground field only, such as `divider` and `focus-indicator`. It declares no pair and gives no line."
  - "The `usage` or `minRatio` that a component pair's binding carries. T4-DESIGN-PAIR-USAGE-DUTIES owns duty labels."
  - "A Compose slot for `on-privacy` (issue 695). Component `privacy-action` declares on-privacy on privacy, and its two bindings meet R1."
  - "A reference to a token absent from the frontmatter, such as `{colors.on-primery}`. It still expands by its namespace pattern and gives MISSING_METADATA (fail closed)."
acceptance:
  - "A1 [R1] [R2] test_declared_pair_needs_one_binding - removing the light on-tertiary, dark card-boundary or light on-error-container binding gives exactly its MISSING_METADATA lines. A camera-shutter `textColor` of `{interaction.onCameraScrim}` gives one line per theme (dod)."
  - "A2 [R3] test_declared_pair_needs_one_binding - a light `ok` status with the dark container and content and a dark `notApplicable` content of `#BEC9C3` give exactly two lines. The removed on-error-container binding also gives `light.critical` (dod)."
  - "A3 [R3] test_declared_pair_needs_one_binding - a light binding whose background becomes the same-valued `dark.on-primary-container` gives exactly `MISSING_METADATA light.ok #073B35|#C9ECE5` (dod)."
  - "A4 [R4] test_declared_pair_needs_one_binding - `privacy-chip` on the secondary-container pair, with the light privacy binding removed, gives exactly the `light.privacy` line (dod)."
  - "A5 [R5] test_declared_pair_needs_one_binding - a repeated light on-primary binding gives exactly `DUPLICATE_BINDING light.on-primary|light.primary` (dod)."
  - "A6 [R2] [R6] [R7] test_component_color_it_cannot_expand - nine edits and two header edits each give exactly one PAIR_UNEXPANDED line, as the section Pairs lists. A copy without `components:` exits 1 with `no components block` (dod)."
  - "A7 [R8] test_component_color_it_cannot_expand - the `tint` edit holds U+2265 and its line arrives intact. A color line after the frontmatter gives exit 0 and empty standard error. In test_declared_pair_needs_one_binding a binding value of `123456` or `null` gives exactly its VALUE_MISMATCH line (dod)."
  - "A8 The 12 earlier tests pass unchanged. check-contrast.py prints `Checked 75 bindings, 0 contrast findings.`, the CI context command passes and check-context.py reports 0 context violations (dod)."
  - "A9 RED first - with only the test change on this card's base, the DoD exits 1 and both new tests fail on an assertion. Attempt evidence holds the exit code and the failing test names."
  - "A10 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions of the section Selftest before merge. Attempt evidence records the commits, commands and result lines."
dod_command: python -B -m unittest discover -s tests -p test_context_contrast.py -v && python -B -m unittest discover -s tests -p test_context*.py && python -B scripts/check-context.py && python -B scripts/check-contrast.py && echo [DOD-PASS]
dod_exit: 0
dod_assert: The first run prints Ran 14 tests and OK, and the second prints OK. check-context.py prints 0 context violations, check-contrast.py prints Checked 75 bindings, 0 contrast findings., and the command prints [DOD-PASS]. On base with only the test change, the first run fails test_declared_pair_needs_one_binding and test_component_color_it_cannot_expand, and the other 12 tests pass.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants MC1 to MC25 of the section Mutants, one at a time in the card worktree. Check the checker's SHA-256 before each mutant, and restore it by bytes after. Each mutant must make its named test fail with an assertion, and the unchanged tree must pass.
doc_sync: None after merge. T0-CONTRAST-CI-CONTRACT describes this coverage in context/DESIGN.md. The registration commit updates plans/contrast-gate.md.
---

# T1-CONTRAST-PAIR-COVERAGE

## Deliverable
`scripts/check-contrast.py` requires one binding for each color pair that the DESIGN.md components block or a Compose status color declares (issue #602, Codex card 3).
- Each foreground color field of a component needs a binding on its ground, in the light and the dark theme.
- Each non-privacy status color of `FieldLedgerTheme.kt` needs a binding of its theme for its content on its container.
- The privacy status of a theme needs the binding of `on-privacy-container` on `privacy-container`.
- Two bindings of one pair give DUPLICATE_BINDING.
- A components line that names a color in another form gives PAIR_UNEXPANDED. A missing components block stops the checker.
- `tests/test_context_contrast.py` gains two tests.

## Why
Issue #602: DESIGN.md line 1388 promises that a rendered pair without a binding fails the build. No check finds such a pair.
- The checker docstring says so: "It does not find a rendered pair that lacks a binding" (`check-contrast.py:2`).
- The components block declares 39 foreground and ground pairs across both themes. Nothing ties them to the 75 bindings.
- A new component row, or an edited `textColor`, can name a pair without a binding. CI stays green.
- `FieldLedgerThemeContractTest` pins each status color to scheme roles and a 4.5:1 ratio. It does not read the bindings.

## Decision
The owner's standing delegation lets Codex's solution decide (`plans/contrast-gate.md`, line 15).
Codex's solution of #602 (answer M2) names this card "bounded use-site extraction and missing-pair controls".
It asks for "a bounded, explicit set of theme/component pair declarations" and an exact binding for each.
An unsupported expression is reported, "never silently counted as verified".
The plan section "Not registered: Codex cards 3 and 4" adds duplicate bindings and pairs from the Compose theme, after T1-CONTRAST-TOKEN-PARITY.

The bounded set has two sources. Both are files that CI reads on every pull request.
- The components block of DESIGN.md: 16 entries pair a foreground field with a ground field.
- The status colors of `FieldLedgerTheme.kt`: `FieldLedgerStatusColor` names its content and its container.
- A Material 3 color scheme role pairs nothing by itself. Material components choose their pairs in library code, so this card leaves them out.

A non-privacy status pair is matched by value, because no token names `ok`, `attention`, `critical` or `notApplicable`.
- The binding's foreground and background must both belong to the status theme. A binding that mixes themes does not count.
- The privacy status is matched by name. T1-CONTRAST-TOKEN-PARITY ties its container and content to `privacy-container` and `on-privacy-container`.
- So the binding of those two names checks the privacy status pair, whatever component `privacy-chip` declares.
- A value match would give a third line in the privacy swap of `test_compose_theme_holds_each_color_token`. The name match keeps that existing exact list.

`on-privacy` (issue 695): R1 treats it as every other token.
- Component `privacy-action` declares `textColor` `on-privacy` on `backgroundColor` `privacy`. R1 requires `light.on-privacy|light.privacy` and `dark.on-privacy|dark.privacy`, and both are bound.
- No Compose slot holds `on-privacy`, so no status pair names it. This card adds no slot and no `NO_SLOT` entry.

The components reader fails closed, as lesson T1-CONTRAST-METADATA asks of a YAML subset reader.
A line it does not read as a component or a readable color field never counts as one.
A binding value that is no string, such as a JSON number, keeps its VALUE_MISMATCH line: the status match reads it as text.
A finding line can repeat a DESIGN.md line, which may hold any character. The checker writes standard error in UTF-8, as the tests decode it.
This card edits the files of T1-CONTRAST-TOKEN-PARITY (PR 696), so it starts from origin/master after it.

## Pairs
The components block runs from the first `components:` line at column 0 to the next top-level key, a `---` line or the end.
- A component starts at a line of two spaces, a name and a colon, with nothing after it. Its name must be new in the block.
- Any other line that starts with one to three spaces ends the component. Until the next component starts, no color field counts.
- A readable color field is a line of four spaces, `<name>Color: "{<block>.<key>}"` and nothing else, the first of its name in its component.
- `{<block>.<key>}` must name a namespace token: a `namespaceResolution` rule reads `frontmatter.<block>.<key>`, exactly or through `<role>`.
- A `colors` reference names `light.<key>` and `dark.<key>`. A reference to another block names one name for both themes, such as `camera.on-scrim`.
- The ground fields are `backgroundColor` and `boundaryAdjacentColor`. `boundaryColor` sits on `boundaryAdjacentColor`, and every other color field sits on `backgroundColor`.
- A ground that an `alphaCompositeSrgb(<ground>, ...)` rule names is replaced by that composite. So `camera.scrim` needs its pair on `camera.scrim-over-white`.
- A ground field without a foreground field declares no pair.

Each other components line gives `PAIR_UNEXPANDED <component> <stripped line>` when it holds one of these:
- `Color:` with any spacing, such as a nested, unquoted, literal, other-block or repeated color field;
- a six-digit hex value, such as `tint: "#352000"`;
- a `{<block>.<key>}` reference that names a namespace token, such as `iconTint: "{colors.on-tertiary}"`.
Outside a component, `<component>` is `components`.
A foreground field without its ground field gives `PAIR_UNEXPANDED <component> <field>`.
A6 checks nine edits of `missing-evidence-strip` and `inspection-item-card`:
- a literal, an unquoted reference, a typography reference and a six-space field;
- an `iconTint` reference, a `tint` hex value and a repeated `textColor`;
- a missing `backgroundColor` and a missing `boundaryAdjacentColor`.
A6 also inserts `  extra: # note` or a repeated `  button-primary:`, then a `textColor` line, before `button-secondary`.

## Facts read on 2a08b36c (2026-12-22)
- The components block holds 84 entries. 18 have a color field, 16 declare pairs, and `divider` and `focus-indicator` have a ground only.
- The 16 entries give 39 pair checks over 33 bindings: 16 light, 16 dark and `camera.on-scrim|camera.scrim-over-white`.
- The status colors give 10 checks: 8 non-privacy pairs match a binding of their theme by value, and 2 privacy bindings match by name.
- The 75 bindings name 75 distinct pairs. The components block holds no hex value and no color line in another form.
- Two comment lines of two spaces precede a component header. They end the component before it and change no finding.
- The prototype checker prints `Checked 75 bindings, 0 contrast findings.` on the tracked DESIGN.md and theme.
- Only `tests/test_context_contrast.py` runs the checker. CI runs it through the context step (`ci.yml:96-98`).
- No registered todo card changes the checker or its tests. T0-CONTRAST-CI-CONTRACT will change the test file after this card.

## Size estimate
The prototype on 2a08b36c adds 99 lines and deletes 1: 48 and 1 in `check-contrast.py`, and 51 in the test file.
That leaves 50 lines for run records, the selftest record included. T1-CONTRAST-TOKEN-PARITY used 41 (PR 696). Keep each record to one line a fact.
This card counts the added and deleted lines of every file in the card PR, run records included.
A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 27 s to 48 s on 2a08b36c. Most of it is `test_context_gates.py`.

## Mutants (hygiene)

| Mutant | Test that must fail |
|---|---|
| MC1 no DUPLICATE_BINDING line (`> 2` for `> 1`) | `test_declared_pair_needs_one_binding` |
| MC2 no MISSING_METADATA line for a component pair | `test_declared_pair_needs_one_binding` |
| MC3 a `colors` field names the light role only | `test_declared_pair_needs_one_binding` |
| MC4 a ground with a composite needs the binding on itself | `test_design_metadata_passes` |
| MC5 `boundaryColor` sits on `backgroundColor` | `test_declared_pair_needs_one_binding` |
| MC6 a foreground without its ground gives no line | `test_component_color_it_cannot_expand` |
| MC7 a color line in another form gives no line | `test_component_color_it_cannot_expand` |
| MC8 only a key that ends in `Color` makes a color line | `test_component_color_it_cannot_expand` |
| MC9 a color field may have any indentation | `test_component_color_it_cannot_expand` |
| MC10 a reference that names no namespace token expands | `test_component_color_it_cannot_expand` |
| MC11 no status pair check | `test_declared_pair_needs_one_binding` |
| MC12 the privacy status needs no binding | `test_declared_pair_needs_one_binding` |
| MC13 a status pair may match a binding of any theme | `test_declared_pair_needs_one_binding` |
| MC14 a status puts its container on its content | `test_design_metadata_passes` |
| MC15 a missing components block passes | `test_component_color_it_cannot_expand` |
| MC16 a `<role>` rule matches a reference of any block | `test_design_metadata_passes` |
| MC17 the components block does not end at a `---` line | `test_component_color_it_cannot_expand` |
| MC18 a hex value in another field gives no line | `test_component_color_it_cannot_expand` |
| MC19 standard error keeps the locale encoding | `test_component_color_it_cannot_expand` |
| MC20 a status binding needs its foreground theme only | `test_declared_pair_needs_one_binding` |
| MC21 a line that is no component header keeps the component | `test_component_color_it_cannot_expand` |
| MC22 a repeated component header starts a component | `test_component_color_it_cannot_expand` |
| MC23 a repeated color field replaces the first | `test_component_color_it_cannot_expand` |
| MC24 a color field outside a component counts | `test_component_color_it_cannot_expand` |
| MC25 a status match reads a value that is no string | `test_declared_pair_needs_one_binding` |

Guard sweep: each finding kind, the both-theme expansion, each ground rule and each unexpanded form have a mutant.
So do the component bounds, the repeated field, the privacy binding, both status theme filters, the value type, the block bounds and the output encoding.
MC19 fails on Windows. Piped standard error there uses the ANSI code page with `backslashreplace`, so U+2265 arrives as the text `\u2265`.

## Selftest before merge
`CLAUDE.md:117` asks for a full local selftest before merge of a meta-layer change. `scripts/` is meta-layer (`CLAUDE.md:29`).
The lane runs `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
Launch it through the PowerShell tool, not Bash (lesson L17). The run is not part of `dod_command`: recorded runs took 24 to 37 minutes.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. Any other failure stops the card for an owner ruling.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `Ran 14 tests`, `OK`, `0 context violations`, `Checked 75 bindings, 0 contrast findings.` and `[DOD-PASS]`.

## PR summary
### What
`scripts/check-contrast.py` now requires one binding for each declared color pair. Two new tests cover it.

### Why / Intent
GitHub issue 602. A component row or a Compose status color could name a pair without a binding, and CI stayed green.

### How / Behaviour
Each foreground color field of a DESIGN.md component needs a binding on its ground, in both themes. Each Compose status color needs a binding of its content on its container. A missing pair gives MISSING_METADATA. Two bindings of one pair give DUPLICATE_BINDING. A components line in another form gives PAIR_UNEXPANDED.

### System impact
The tracked DESIGN.md and theme give 0 findings. Earlier finding lines, the summary line and exit codes keep their form.

### Security
Not applicable. The checker reads two local files and uses the Python standard library only.

### Tests and review
Two new tests; the 12 earlier tests pass unchanged. Twenty-five mutants each fail a named test. R3 reviews the candidate.

### Risk
Low. A components line that the checker cannot read gives a finding, and a missing components block stops the checker.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 602.

### Docs
None. T0-CONTRAST-CI-CONTRACT describes this coverage in context/DESIGN.md.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 to A5 | `test_declared_pair_needs_one_binding` | pass; MC1 to MC3, MC5, MC11 to MC13, MC20 and MC25 fail it |
| A6, A7 | `test_component_color_it_cannot_expand` | pass; MC6 to MC10, MC15, MC17 to MC19, MC17a, MC17b and MC21 to MC24 fail it |
| A8 | DoD: `Ran 14 tests` OK, `test_context*.py` `Ran 31 tests` OK, `0 context violations`, `Checked 75 bindings, 0 contrast findings.`, `[DOD-PASS]`; MC4, MC14 and MC16 fail `test_design_metadata_passes` | pass |
| A9 | RED on b97fbed9 + tests (bfbda33a): DoD exit 1, `Ran 14 tests`, only the two new tests failed, each on `(0, []) != (1, [...])` | met |
| A10 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 8f9f4c98 (merge of origin/master 5ec6c51d), 2026-12-22 11:10 to 11:33 UTC; first `-Only 17post` 10:45 to 11:10 UTC | exit 0, `selftest: PASS`, 5 shards `failed=none`; `-Only 17post` PASS |
- A10 history: run 1 on a03810b1 PASS. Run 2 on 0f2d87ec FAIL 17post `T37-CIGATE/DEADLINE` (root wait grace). `-Only 17post` FAIL on 0f2d87ec (git-fetch-hang) and base b97fbed9 (git-revparse-hang). PR 702 repaired both git cases.
- Mutants MC1 to MC25, MC17a and MC17b, one at a time on c9da07bc, checker SHA-256 f00317e8 checked before each and restored by bytes: each killed with an assertion; unchanged tree OK.
- Guard sweep: each guard the change adds has a mutant above; none survived.
- R3 decision 1 (P2): the components block ended only at a lowercase key. Now any column-0 line that is no comment and holds a colon ends it (c9da07bc; RED dac40e60). MC17a and MC17b cover it.
