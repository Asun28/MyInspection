---
id: T1-CONTRAST-TOKEN-PARITY
title: scripts/check-contrast.py reports each DESIGN.md color token that differs from its Compose theme value and each theme color that is no token value
status: todo
depends_on: [T1-CONTRAST-NA-STATUS, T1-CONTRAST-SCALAR-DIAGNOSTICS]
parallelizable_with: []
allow_paths:
  - scripts/check-contrast.py
  - tests/test_context_contrast.py
  - specs/tasks/T1-CONTRAST-TOKEN-PARITY.md
plan_ref: plans/contrast-gate.md
requirements:
  - R1. WHEN a hex color token of `colors` or `dark-colors` differs from its Compose value, the checker shall report `THEME_MISMATCH <theme>.<token> <compose value> != <token value>`.
  - R2. The checker shall take the Compose value of a token from FieldLedgerTheme.kt, as the section Slots defines.
  - R3. IF a hex color token other than on-privacy has no readable Compose value, THEN the checker shall report `THEME_UNMAPPED <theme>.<token>`.
  - R4. IF a theme's color scheme or status colors declaration, or one of its argument lines, has a form other than the section Slots defines, THEN the checker shall report `THEME_UNRESOLVED <theme> <declaration or line>`.
  - R5. WHEN a literal color of a theme's color scheme or status colors equals no token value of `colors` or `dark-colors`, the checker shall report `THEME_OFF_PALETTE <theme>.<role> <value>`.
  - R6. The checker shall give no THEME_MISMATCH or THEME_UNMAPPED line for on-privacy, which no Compose slot holds, or for a token whose value is not a six-digit hex color.
  - R7. The checker shall count the theme findings in its summary line and keep the finding lines, exit codes and standard-library-only rule of the earlier contrast cards.
forbid:
  - A change to context/DESIGN.md, the Compose theme, .github/workflows/ci.yml or a frozen path
  - A network call, a third-party package, or a write outside a temporary directory in the checker or the tests
  - A change to an existing test method of tests/test_context_contrast.py
non_goals:
  - "A Compose slot for on-privacy. FieldLedgerStatusColor holds container, content and rail only. The checker names on-privacy in NO_SLOT, the one known gap."
  - "The Material roles that DESIGN.md does not name, such as background, the inverse, fixed and surface variant roles. R5 requires only that each value is a token value. FieldLedgerThemeContractTest pins each one."
  - "The status colors ok, attention, critical and notApplicable against their scheme roles. assertSchemeRoles in FieldLedgerThemeContractTest checks them."
  - "Other Kotlin forms in the four declarations, such as a named constant, `copy`, another alpha, lowercase hex, named arguments, a comment or a wrapped line. Each gives THEME_UNRESOLVED (fail closed)."
  - "A token value that is not a six-digit hex color. A binding names each of the 56 color tokens, so the binding check reports it as UNRESOLVED_TOKEN or INVALID_HEX. R5 still applies to the Compose literals."
  - "Pair coverage and the CI contract. T1-CONTRAST-PAIR-COVERAGE and T0-CONTRAST-CI-CONTRACT of plans/contrast-gate.md own them."
acceptance:
  - "A1 [R1] [R2] test_compose_theme_holds_each_color_token - a dark onPrimary edit and a light privacy content and rail swap each exit 1 with exactly their listed lines. A DESIGN.md dark on-error edit gives its THEME_MISMATCH line (dod)."
  - "A2 [R5] test_compose_theme_uses_only_token_values - dark surfaceVariant `#252B29`, its value before T1-CONTRAST-DARK-DERIVED, and a light ok rail `#123456` exit 1. The lines are exactly `THEME_OFF_PALETTE light.ok #123456` and `THEME_OFF_PALETTE dark.surfaceVariant #252B29` (dod)."
  - "A3 [R3] [R4] test_token_without_a_readable_compose_value - new light tokens `warning` and `ok` give exactly two THEME_UNMAPPED lines, because a status color is no scheme slot. Three theme lines exit 1 with exactly their THEME_UNRESOLVED and THEME_UNMAPPED lines: `Color.White.copy(alpha = 0.5f)`, alpha `0x80` and named privacy status arguments. Eight light scheme edits give `THEME_UNRESOLVED light fieldLedgerLightColorScheme` first, as the section Slots lists (dod)."
  - "A4 [R6] [R7] The nine tests of T1-CONTRAST-METADATA, T1-CONTRAST-RATIOS and T1-CONTRAST-SCALAR-DIAGNOSTICS pass unchanged. check-contrast.py prints `Checked 75 bindings, 0 contrast findings.` on the tracked DESIGN.md and theme (dod)."
  - "A5 The CI context command `python -B -m unittest discover -s tests -p test_context*.py` passes, and check-context.py reports 0 context violations (dod)."
  - "A6 RED first - with only the test change on this card's base, the DoD exits 1 and the three new tests fail. Attempt evidence holds the exit code and the failing test names."
  - "A7 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions of the section Selftest before merge. Attempt evidence records the commits, commands and result lines."
dod_command: python -B -m unittest discover -s tests -p test_context_contrast.py -v && python -B -m unittest discover -s tests -p test_context*.py && python -B scripts/check-context.py && python -B scripts/check-contrast.py && echo [DOD-PASS]
dod_exit: 0
dod_assert: The first run prints Ran 12 tests and OK, and the second prints OK. check-context.py prints 0 context violations, check-contrast.py prints Checked 75 bindings, 0 contrast findings., and the command prints [DOD-PASS]. On base with only the test change, the first run fails test_compose_theme_holds_each_color_token, test_compose_theme_uses_only_token_values and test_token_without_a_readable_compose_value, and the other 9 tests pass.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants MP1 to MP18 of the section Mutants, one at a time in the card worktree. Check the checker's SHA-256 before each mutant, and restore it by bytes after. Each mutant must make its named test fail with an assertion, and the unchanged tree must pass.
doc_sync: None after merge. T0-CONTRAST-CI-CONTRACT describes the parity check in context/DESIGN.md. The registration commit updates plans/contrast-gate.md.
---

# T1-CONTRAST-TOKEN-PARITY

## Deliverable
`scripts/check-contrast.py` fails when the Compose theme and the DESIGN.md color tokens differ (issue #602, Codex card 2).
- Each hex token of `colors` and `dark-colors` must equal its Compose value, except `on-privacy`.
- Each literal color of the two color schemes and the two status color sets must be a token value.
- A theme declaration or line in a form the checker cannot read is a finding.
- `tests/test_context_contrast.py` gains three tests and one helper. The `check` helper takes theme edits.

## Why
Issue #602: DESIGN.md promises a build failure for a bad contrast pair, but nothing ties the Compose theme to the tokens.
- `FieldLedgerThemeContractTest` pins each Compose color with its own literal. It does not read DESIGN.md.
- A DESIGN.md token edit with the matching binding value edit passes the checker. The Compose theme keeps the old value.
- That drift happened: the dark scheme differed from `dark-colors` in 21 of 27 roles until T1-CONTRAST-DARK-PALETTE.
- Eleven derived Material roles kept old dark values until T1-CONTRAST-DARK-DERIVED.

## Decision
The owner's standing delegation lets Codex's solution decide (`plans/contrast-gate.md`, line 15).
Codex's solution of #602 (answer M2) names this card "runtime/design role mapping and mismatch controls".
It runs "the checker and its negative controls through the unconditional context-check CI step".
The owner's ruling of 2026-12-21 keeps the DESIGN.md palette authoritative (Codex answer A22, option A).

The check lives in `scripts/check-contrast.py`, not in a JVM test that reads DESIGN.md.
- The CI context step runs `test_context*.py` on every pull request, docs-only ones included (`ci.yml:96-98`).
- The Gradle steps skip a docs-only pull request (`ci.yml:149-187`). A DESIGN.md-only edit would not run a JVM test.
- An app test that reads an undeclared repository file fails the test task (`android/app/build.gradle.kts:82-105`). A JVM test would also edit that file.
- The cost is a text reader of four Kotlin declarations. Every form it cannot read fails closed with THEME_UNRESOLVED.
- `FieldLedgerThemeSelectionTest` requires the theme functions to return the four declared objects, so the declarations hold the runtime values.

`on-privacy` is the one known gap. The checker skips it through `NO_SLOT` and reports no finding.
- `FieldLedgerStatusColor` holds container, content and rail only (`FieldLedgerTheme.kt:121-125`).
- DESIGN.md uses `on-privacy` as the text of component `privacy-action` (lines 438-446) and binds it on `privacy` (lines 1421 and 1445).
- No screen calls `FieldLedgerTheme` yet. A follow-up issue adds the slot before a screen builds PrivacyAction.
- A new token without a Compose slot is not skipped. It gives THEME_UNMAPPED until a slot or a `NO_SLOT` entry exists.

This card edits the files of T1-CONTRAST-SCALAR-DIAGNOSTICS, so it runs after that card.
R6 keeps an unresolved or non-hex token out of THEME_MISMATCH and THEME_UNMAPPED. THEME_OFF_PALETTE stays independent of R6.
A Compose literal whose only matching token changed becomes off-palette. Changing dark `on-error` to `#FFF` gives INVALID_HEX and THEME_OFF_PALETTE.
In the tests of T1-CONTRAST-SCALAR-DIAGNOSTICS, `#FFFFFF` stays a value of other tokens, so their exact finding lists still hold.

## Slots
| DESIGN.md token | Compose value in FieldLedgerTheme.kt |
|---|---|
| 24 scheme tokens, such as `on-primary-container` | the color scheme role of the camelCase name, such as `onPrimaryContainer` |
| `privacy-container`, `on-privacy-container`, `privacy` | container, content and rail of the `privacy` status color |
| `on-privacy` | none (`NO_SLOT`) |

`colors` maps to `fieldLedgerLightColorScheme` and `fieldLedgerLightStatusColors`. `dark-colors` maps to the two dark declarations.
A status color is no scheme slot. A token named `ok` has no Compose value.

The checker reads a declaration only in this form:
- A declaration is `val <name> = <function>(` at column 0, its argument lines and a line `)` alone.
- The file names the declaration once: `val <name>` or `var <name>` occurs once, in code, comments and strings alike.
- The function is `lightColorScheme`, `darkColorScheme` or `FieldLedgerStatusColors`, as the declaration requires.
- No block comment is open where the declaration starts: the text before it holds as many `/*` as `*/`.
- After the `)` line come only blank lines, then the end of the file or a line that starts with `val ` or `data class `.
- So no `.copy`, operator, getter or comment continues the declaration. Another next declaration, such as `fun`, gives THEME_UNRESOLVED.
- A color scheme line is `<role> = <literal>,`, indented four spaces.
- A status colors line is `<role> = FieldLedgerStatusColor(<literal>, <literal>, <literal>),`, indented four spaces.
- A literal color is `Color(0xFFRRGGBB)` with uppercase hex, or `Color.White`.

A declaration in another form gives `THEME_UNRESOLVED <theme> <name>`, and its tokens give THEME_UNMAPPED. A3 checks eight edits of the light scheme:
- `.copy` directly after it, after a blank line, and after a `//` line, and `get() = field.copy(...)` after it;
- `tintedColorScheme` in place of `lightColorScheme`;
- a commented original before a one-line replacement, and a copy in a multiline string before a one-line replacement;
- a commented original closed by `val keptForReference = true */`, with no replacement in the file.
A `*/` inside a string before a declaration fails the comment count, so the checker refuses that declaration (fail closed).

## Facts read on 50981ade (2026-12-22)
- After T1-CONTRAST-NA-STATUS (PR 691), all 27 shared roles equal DESIGN.md in both themes. `on-privacy` is the only token without a value.
- The four declarations hold 102 argument lines and 122 literal colors. Each literal is a token value, and the checker reports 0 findings.
- A binding names each of the 56 color tokens of `colors` and `dark-colors`.
- Only `tests/test_context_contrast.py` runs the checker. CI runs it through the context step.
- T1-CONTRAST-SCALAR-DIAGNOSTICS merged in PR 692. No registered todo card changes the checker, its tests or the Compose theme.
- Each of the four declarations is followed by a blank line and a `val` or `data class` line. The theme file holds no comment.
- A getter, a false `*/` in a string before a declaration, and a copy in a multiline string each make the checker exit 1.

## Size estimate
The prototype on 50981ade adds 99 lines and deletes 6: 46 and 2 in `check-contrast.py`, and 53 and 4 in the test file.
That leaves 45 lines for run records, the selftest record included. T1-CONTRAST-SCALAR-DIAGNOSTICS used 41 (PR 692). Keep each record to one line a fact.
This card counts the added and deleted lines of every file in the card PR, run records included.
A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 24 s to 28 s on 50981ade. Most of it is `test_context_gates.py`.

## Mutants (hygiene)

| Mutant | Test that must fail |
|---|---|
| MP1 `NO_SLOT` is empty | `test_design_metadata_passes` |
| MP2 the privacy content and rail indexes swap | `test_design_metadata_passes` |
| MP3 the THEME_MISMATCH branch never runs | `test_compose_theme_holds_each_color_token` |
| MP4 no THEME_OFF_PALETTE line | `test_compose_theme_uses_only_token_values` |
| MP5 a literal color takes any alpha | `test_token_without_a_readable_compose_value` |
| MP6 no THEME_UNRESOLVED line | `test_token_without_a_readable_compose_value` |
| MP7 a status line takes any arguments | `test_token_without_a_readable_compose_value` |
| MP8 only the light theme is compared | `test_compose_theme_holds_each_color_token` |
| MP9 no THEME_UNMAPPED line | `test_token_without_a_readable_compose_value` |
| MP10 a non-hex token is compared too | `test_empty_quoted_scalar_is_invalid_hex` |
| MP11 a scheme token falls back to a status color of the same name | `test_token_without_a_readable_compose_value` |
| MP12 a blank line or the end of the file may follow the `)` line, and then anything | `test_token_without_a_readable_compose_value` |
| MP13 THEME_OFF_PALETTE reads the color scheme only | `test_compose_theme_uses_only_token_values` |
| MP14 no block comment check | `test_token_without_a_readable_compose_value` |
| MP15 any function makes the declaration | `test_token_without_a_readable_compose_value` |
| MP16 a comment line may follow the `)` line | `test_token_without_a_readable_compose_value` |
| MP17 no check that the file names the declaration once | `test_token_without_a_readable_compose_value` |
| MP18 any line that starts with a letter or `@` may follow the declaration | `test_token_without_a_readable_compose_value` |

Guard sweep: each finding kind, the known gap and the privacy indexes have a mutant.
So do the literal, status and declaration forms, the scheme-only slots and the dark loop.
MP10 is the R6 skip. It fails a test that T1-CONTRAST-SCALAR-DIAGNOSTICS added.

## Selftest before merge
`CLAUDE.md:117` asks for a full local selftest before merge of a meta-layer change. `scripts/` is meta-layer (`CLAUDE.md:29`).
The lane runs `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
Launch it through the PowerShell tool, not Bash (lesson L17). The run is not part of `dod_command`: recorded runs took 24 to 37 minutes.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. Any other failure stops the card for an owner ruling.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `Ran 12 tests`, `OK`, `0 context violations`, `Checked 75 bindings, 0 contrast findings.` and `[DOD-PASS]`.

## PR summary
### What
`scripts/check-contrast.py` now compares the DESIGN.md color tokens with the Compose theme. Three new tests cover it.

### Why / Intent
GitHub issue 602. Nothing tied `FieldLedgerTheme.kt` to the tokens, and the dark scheme drifted in 21 of 27 roles.

### How / Behaviour
The checker reads the two color schemes and two status color sets of `FieldLedgerTheme.kt`. A token that differs gives THEME_MISMATCH. A literal that is no token value gives THEME_OFF_PALETTE. A form it cannot read gives THEME_UNRESOLVED or THEME_UNMAPPED.

### System impact
The tracked DESIGN.md and theme give 0 findings. Earlier finding lines, the summary line and exit codes keep their form.

### Security
Not applicable. The checker reads two local files and uses the Python standard library only.

### Tests and review
Three new tests; the nine earlier tests pass unchanged. Eighteen mutants each fail a named test. R3 reviews the candidate.

### Risk
Low. Any other Kotlin form in the four declarations fails closed. `on-privacy` has no Compose slot and stays unchecked (follow-up 695).

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 602.

### Docs
None. T0-CONTRAST-CI-CONTRACT describes the parity check in context/DESIGN.md.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `test_compose_theme_holds_each_color_token` | pass; MP3 and MP8 fail it |
| A2 | `test_compose_theme_uses_only_token_values` | pass; MP4 and MP13 fail it |
| A3 | `test_token_without_a_readable_compose_value` | pass; MP5 to MP7, MP9, MP11, MP12 and MP14 to MP18 fail it |
| A4 | DoD: `Ran 12 tests` OK, `Checked 75 bindings, 0 contrast findings.`; MP1, MP2 and MP10 fail earlier tests | pass |
| A5 | DoD: `test_context*.py` `Ran 29 tests` OK, `0 context violations`, `[DOD-PASS]` | pass |
| A6 | RED on ca44faa6 + tests (b1cf6b57): DoD exit 1, 12 tests, the three new tests failed; with `main(path, theme=None)` stubbed, each fails `(0, []) != (1, [...])` | met |
| A7 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on a9f674ec, 2026-12-22 14:32 to 14:59 +13:00 (a 14:04 run died in a machine restart) | exit 0, `selftest: PASS`, 5 shards `failed=none`; no failure to compare with base |
- Mutants MP1 to MP18, one at a time on a9f674ec, checker SHA-256 53878fab checked before each and restored by bytes: each killed with an assertion; unchanged tree OK.
- Guard sweep: each finding kind, the literal, status and declaration forms, NO_SLOT, the privacy indexes and the dark loop have a mutant above; none survived.
