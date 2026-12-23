---
id: T1-CONTRAST-ON-PRIVACY-SLOT
title: The Compose status colors hold onPrivacy, the DESIGN.md on-privacy value of each theme, and scripts/check-contrast.py compares it as every other color token
status: todo
depends_on: [T0-CONTRAST-CI-CONTRACT]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerTheme.kt
  - android/app/src/test/kotlin/nz/myinspection/app/ui/theme/FieldLedgerThemeContractTest.kt
  - scripts/check-contrast.py
  - tests/test_context_contrast.py
  - context/DESIGN.md
  - specs/tasks/T1-CONTRAST-ON-PRIVACY-SLOT.md
plan_ref: plans/contrast-gate.md
sweep: "git grep on 824839ce for NO_SLOT, onPrivacy, FieldLedgerStatusColors(, LocalFieldLedgerStatusColors, 'issue 695', 'other than on-privacy', 'No Compose slot' and 'known gap'. Code and doc hits: FieldLedgerTheme.kt:127, :135, :143, :289 and :299, check-contrast.py:17, :19 and :156, test_context_contrast.py:138, DESIGN.md:1396 and :1527; all four files are in allow_paths. plans/contrast-gate.md:66 and :74 change in the registration commit. plans/field-ledger-look-2.md:85 lists theme names that stay. The cards T1-CONTRAST-TOKEN-PARITY, T1-CONTRAST-PAIR-COVERAGE, T0-CONTRAST-CI-CONTRACT and T2-LOOK2-THEME-WRAPPER keep their text."
requirements:
  - R1. Each theme's status colors shall hold `onPrivacy`, the DESIGN.md `on-privacy` value of that theme, `Color.White` light and `Color(0xFF35205A)` dark.
  - R2. FieldLedgerThemeContractTest shall require both onPrivacy values, and onPrivacy on the privacy rail of its theme at a contrast of 4.5 or more.
  - R3. The checker shall take the Compose value of `on-privacy` from the status colors line `onPrivacy = <literal>,`, indented four spaces.
  - R4. WHEN `on-privacy` of `colors` or `dark-colors` differs from its Compose value, the checker shall report `THEME_MISMATCH <theme>.on-privacy <compose value> != <token value>`.
  - R5. IF the status colors of a theme hold no readable onPrivacy line, THEN the checker shall report `THEME_UNMAPPED <theme>.on-privacy`.
  - R6. IF a status colors line holds one literal under another role, or `onPrivacy` appears in another form or in a color scheme, THEN the checker shall report `THEME_UNRESOLVED <theme> <line>`.
  - R7. The section CI contrast gate metadata of DESIGN.md and its build gate pseudocode shall state (a) that token parity covers each six-digit hex token of `colors` and `dark-colors`, `on-privacy` included.
  - R8. The checker shall keep the finding lines, summary line, exit codes and standard-library-only rule of the earlier contrast cards.
forbid:
  - A change to a color token, a binding, `namespaceResolution`, `pureColorAllowlist`, a contrast table or a component of context/DESIGN.md
  - A change to a color scheme value or a FieldLedgerStatusColor value, to MainActivity.kt, to any screen, to .github/workflows/ci.yml or to a frozen path
  - A network call, a third-party package, or a write outside a temporary directory in the checker or the tests
  - A change to an assertion of an existing test method of tests/test_context_contrast.py or FieldLedgerThemeContractTest.kt
non_goals:
  - "A screen that builds PrivacyAction. No screen calls FieldLedgerTheme yet, so no rendered color changes."
  - "A status pair check for onPrivacy on the privacy rail. Component `privacy-action` declares that pair, and T1-CONTRAST-PAIR-COVERAGE requires both bindings."
  - "A text color on the rail of ok, attention, critical or notApplicable. FieldLedgerStatusColor keeps container, content and rail."
  - "An onPrivacy line in another form, such as a named constant, `copy` or a wrapped line. It gives THEME_UNRESOLVED and THEME_UNMAPPED (fail closed)."
  - "A device or emulator check. The JVM tests pin each value."
acceptance:
  - "A1 [R1] [R2] `privacy action text holds the on-privacy token on the privacy rail` passes. Light `Color.White` is 7.67:1 and dark `#35205A` is 8.20:1 on their privacy rail (dod)."
  - "A2 [R3] [R4] test_on_privacy_has_a_compose_slot - a light on-privacy token `#FFFFFE` gives exactly its VALUE_MISMATCH and THEME_MISMATCH lines. A dark onPrivacy `#35205B` gives exactly its THEME_OFF_PALETTE and THEME_MISMATCH lines (dod)."
  - "A3 [R5] [R6] test_on_privacy_has_a_compose_slot - three light edits each give exactly their THEME_UNRESOLVED line and `THEME_UNMAPPED light.on-privacy`. They rename the line `onPrivate`, give it a FieldLedgerStatusColor value, and move it into the light color scheme (dod)."
  - "A4 [R8] The 15 earlier Python tests and the 14 earlier theme tests pass unchanged. check-contrast.py prints `Checked 75 bindings, 0 contrast findings.`, the CI context command passes and check-context.py reports 0 context violations (dod)."
  - "A5 [R7] The DESIGN.md parity paragraph and the THEME_UNMAPPED pseudocode line name no exception for on-privacy (reviewer-verified against the diff)."
  - "A6 RED first - with only the test changes on this card's base, the DoD exits 1 on test_on_privacy_has_a_compose_slot. Run by hand, the theme tests fail to compile on `onPrivacy`. Attempt evidence holds both exit codes and messages."
  - "A7 The full local selftest completed on the candidate commit. Every reported failure meets the base-comparison conditions of the section Selftest before merge. Attempt evidence records the commits, commands and result lines."
  - "A8 The PR summary holds `Closes #695`, so issue 695 closes when the card PR merges (reviewer-verified against the diff)."
dod_command: python -B -m unittest discover -s tests -p test_context_contrast.py -v && python -B -m unittest discover -s tests -p test_context*.py && python -B scripts/check-context.py && python -B scripts/check-contrast.py && cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:cleanTestDebugUnitTest :app:testDebugUnitTest --tests "nz.myinspection.app.ui.theme.*" && node -e "const fs=require('fs');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const need=['FieldLedgerThemeContractTest','FieldLedgerElevationContractTest','FieldLedgerTypeFamilyTest','FieldLedgerThemeSelectionTest'];let n=0;for(const c of need){const p='android/app/build/test-results/testDebugUnitTest/TEST-nz.myinspection.app.ui.theme.'+c+'.xml';if(!fs.existsSync(p))f('no test result for '+c);const x=fs.readFileSync(p,'utf8');const g=k=>Number((x.match(new RegExp(k+'=.([0-9]+)'))||[])[1]);if(!(g('tests')>0)||g('failures')!==0||g('errors')!==0||g('skipped')!==0)f(c+' did not pass in full');n+=g('tests')}console.log(n+' theme tests passed in '+need.length+' classes')" && echo [DOD-PASS]
dod_exit: 0
dod_assert: The first run prints Ran 16 tests and OK, and the second prints OK. check-context.py prints 0 context violations and check-contrast.py prints Checked 75 bindings, 0 contrast findings. Gradle deletes old results and runs the theme tests. The node check prints 15 theme tests passed in 4 classes, and the command prints [DOD-PASS]. On base with only the test changes, the first run fails test_on_privacy_has_a_compose_slot, the other 15 tests pass, and the DoD exits 1.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants MO1 to MO6 and MK1 to MK3 of the section Mutants, one at a time in the card worktree. Check the changed file's SHA-256 before each mutant, and restore it by bytes after. Each mutant must make its named test fail with an assertion, and the unchanged tree must pass.
doc_sync: None after merge. This card updates the parity text of context/DESIGN.md. The registration commit updates plans/contrast-gate.md.
---

# T1-CONTRAST-ON-PRIVACY-SLOT

## Deliverable
The Compose theme holds `on-privacy` in both themes, and token parity checks it (issue #695).
- `FieldLedgerStatusColors` gains `onPrivacy: Color`: `Color.White` light and `Color(0xFF35205A)` dark.
- `scripts/check-contrast.py` reads the status colors line `onPrivacy = <literal>,` and drops `NO_SLOT`.
- `FieldLedgerThemeContractTest` and `tests/test_context_contrast.py` each gain one test.
- DESIGN.md drops the on-privacy exception from its parity paragraph and its pseudocode.

## Why
Issue #695: DESIGN.md uses `on-privacy` as the text of component `privacy-action` (DESIGN.md:438-446). No Compose slot holds it.
- `FieldLedgerStatusColor` holds container, content and rail only (`FieldLedgerTheme.kt:121-125`).
- The checker skips `on-privacy` through `NO_SLOT` (`check-contrast.py:19` and `:156`).
- A token-only edit fails the binding check. An edit of the token and its binding values together can pass CI, and the Compose theme keeps the old value.
- A screen that builds PrivacyAction today must take a literal or another role, and parity would not see it.

## Decision
Under the owner's standing delegation, Codex's solution decides (`plans/contrast-gate.md`, line 15).

The slot is a field of `FieldLedgerStatusColors`, not of `FieldLedgerStatusColor`.
- A screen reads `onPrivacy` and `privacy.rail` through `LocalFieldLedgerStatusColors`. Parity ties each to its token.
- A fourth color in `FieldLedgerStatusColor` needs a value for the other four statuses. No token names text on their rails.
- The two declarations at `FieldLedgerTheme.kt:135` and `:143` are the only constructor calls.

The checker puts `onPrivacy` with the scheme roles, which a token reads by its camelCase name.
- The status roles stay the five FieldLedgerStatusColor entries. The status pair loop of T1-CONTRAST-PAIR-COVERAGE needs no change.
- That loop unpacks three colors (`check-contrast.py:167`). A one-color status entry crashes it, as MO4 shows.
- Only the role `onPrivacy` takes the one-color form, and only in the status colors. Another one-color status line gives THEME_UNRESOLVED, as before.
- `onPrivacy` in a color scheme or with a FieldLedgerStatusColor value gives THEME_UNRESOLVED too. Kotlin would also reject both, but the checker reads text and fails closed.
- A token named `ok` still gives THEME_UNMAPPED, so a status color is still no scheme slot.

This card runs after T0-CONTRAST-CI-CONTRACT.
- It shares the checker and its tests with T1-CONTRAST-PAIR-COVERAGE, and the tests and DESIGN.md with T0-CONTRAST-CI-CONTRACT.
- Both cards state that no Compose slot holds on-privacy. Run after them, this card leaves their text true for their runs.
- T0-CONTRAST-CI-CONTRACT writes "`on-privacy` has no Compose slot yet (issue 695)" into DESIGN.md. This card removes that sentence and the pseudocode exception.
- No screen builds PrivacyAction yet, so the wait has no user effect.

## Slots
This table replaces the `on-privacy` row of the section Slots of T1-CONTRAST-TOKEN-PARITY.

| DESIGN.md token | Compose value in FieldLedgerTheme.kt |
|---|---|
| `on-privacy` | the `onPrivacy` color of the status colors |

A status colors line is `<role> = FieldLedgerStatusColor(<literal>, <literal>, <literal>),` or `onPrivacy = <literal>,`, indented four spaces.
No other role takes one literal there. `onPrivacy` takes no other form and appears in no color scheme.
Every other form of that section stays.

## Facts read on 824839ce (2026-12-22)
824839ce is origin/master a6900a51 plus the prototypes of T1-CONTRAST-PAIR-COVERAGE and T0-CONTRAST-CI-CONTRACT.
- DESIGN.md:1396 holds the parity paragraph, and :1527 holds the THEME_UNMAPPED pseudocode line. The lane re-reads both on its base.
- DESIGN.md binds `on-privacy` on `privacy` at 4.5 in both themes (lines 1431 and 1455).
- The ratios are 7.67:1 light and 8.20:1 dark, by the formula of DESIGN.md line 1313. Line 1350 prints the dark ratio.
- DESIGN.md:1412 allows the light pure white. The light onPrivacy is `Color.White`, as the light `onPrimary` is.
- No file outside `ui/theme/` names a theme object. No screen calls FieldLedgerTheme.
- The theme tests count 14 in 4 classes. The Python contrast tests count 15.

## Size estimate
The prototype on 824839ce adds 36 lines and deletes 8. The count leaves out this card file, which registration adds.
- `FieldLedgerTheme.kt` 3 and 0, the theme test 9 and 0, the checker 7 and 5, the Python test 15 and 1, DESIGN.md 2 and 2.
That leaves 106 lines for run records, the selftest record included. Keep each record to one line a fact.
This card counts the added and deleted lines of every file in the card PR, run records included.
A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD took 124 s and 50 s with a warm Gradle cache. The Python part took 55 s at most.
The first Gradle compile in the new scratch worktree took 59 s. A cold theme DoD on a loaded machine took 540 s and 623 s (T1-CONTRAST-NA-STATUS).
The loop stops a DoD at 540 s. Run the RED by hand first, which compiles the worktree.

## Mutants (hygiene)

| Mutant | File | Test that must fail |
|---|---|---|
| MO1 the `onPrivacy` line form is gone | check-contrast.py | `test_design_metadata_passes` |
| MO2 any role takes the one-color form | check-contrast.py | `test_on_privacy_has_a_compose_slot` |
| MO3 parity skips `on-privacy` again | check-contrast.py | `test_on_privacy_has_a_compose_slot` |
| MO4 `onPrivacy` goes to the status roles | check-contrast.py | `test_design_metadata_passes` |
| MO5 a color scheme takes the one-color `onPrivacy` line too | check-contrast.py | `test_on_privacy_has_a_compose_slot` |
| MO6 `onPrivacy` may take another form | check-contrast.py | `test_on_privacy_has_a_compose_slot` |
| MK1 light `onPrivacy` takes the dark value | FieldLedgerTheme.kt | `privacy action text holds the on-privacy token on the privacy rail` |
| MK2 dark `onPrivacy` is one hex digit off | FieldLedgerTheme.kt | `privacy action text holds the on-privacy token on the privacy rail` |
| MK3 the light privacy rail is white | FieldLedgerTheme.kt | `privacy action text holds the on-privacy token on the privacy rail` |

Guard sweep: the line form, its role, its declaration, its other forms, the parity skip and the slot dictionary each have a mutant.
So do both onPrivacy values. MK3 keeps both equalities and fails the contrast line, at 1:1.

## Selftest before merge
`CLAUDE.md:118` asks for a full local selftest before merge of a meta-layer change. `scripts/` is meta-layer (`CLAUDE.md:29`).
The lane runs `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit.
Launch it through the PowerShell tool, not Bash (lesson L17). The run is not part of `dod_command`: recorded runs took 24 to 37 minutes.
If a gate fails, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. Any other failure stops the card for an owner ruling.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `Ran 16 tests`, `OK`, `0 context violations`, `Checked 75 bindings, 0 contrast findings.`, `15 theme tests passed in 4 classes` and `[DOD-PASS]`.

## PR summary
### What
The Compose status colors now hold `onPrivacy`, the DESIGN.md `on-privacy` value of each theme. `scripts/check-contrast.py` compares it as every other color token. Closes #695

### Why / Intent
Component `privacy-action` uses `on-privacy` as its text color, but the Compose theme had no slot for it. The checker skipped the token, so the theme could keep an old value while CI passed.

### How / Behaviour
`onPrivacy` is `Color.White` in the light theme and `Color(0xFF35205A)` in the dark theme. The checker reads one line form, `onPrivacy = <literal>,`, in the status colors only. Any other name, form or place gives THEME_UNRESOLVED and THEME_UNMAPPED.

### System impact
No rendered color changes, because no screen reads the slot yet. The finding lines, summary line and exit codes of the checker stay.

### Security
Not applicable. The change adds no input, permission or dependency.

### Tests and review
One new Python test and one new theme test failed first. The 15 earlier Python tests and the 14 earlier theme tests pass; no assertion of them changed. Ten mutants each fail their named test. R3 reviews the candidate.

### Risk
Low. An `onPrivacy` line in another form now fails the CI context step.

### Ownership
The aidlc loop owns this card.

### Docs
The parity paragraph and the build gate pseudocode of `context/DESIGN.md` name `on-privacy` as covered.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `privacy action text holds the on-privacy token on the privacy rail` | pass; MK1 to MK3 fail it |
| A2, A3 | `test_on_privacy_has_a_compose_slot` | pass; MO2, MO3 and MO5 to MO7 fail it |
| A4 | the `dod_command` on 254516ff | exit 0: `Ran 16 tests` OK, `Ran 38 tests` OK, `0 context violations`, `Checked 75 bindings, 0 contrast findings.`, `15 theme tests passed in 4 classes`, `[DOD-PASS]` |
| A5 | the parity paragraph and the THEME_UNMAPPED pseudocode line of DESIGN.md | for R3 |
| A6 | RED commit 76897923 (base 9531625d plus the tests) | DoD exit 1: `Ran 16 tests`, `failures=1`, no THEME_MISMATCH line for light.on-privacy. Theme tests exit 1: `Unresolved reference 'onPrivacy'` |
| A7 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` on 4c0b72e1 (254516ff, the run records and the merge of origin/master 1852f511), 2026-12-22 23:26 to 23:56 UTC | exit 0, `selftest: PASS`, 5 shards `failed=none`; no gate failed, so no base comparison. Only this card file changed after it |
| A8 | `## PR summary`, What | holds `Closes #695` |
- Mutants MO1 to MO7 and MK1 to MK3 ran one at a time on 254516ff. SHA-256 was checked before each and the bytes restored after. Each failed its named test with an assertion.
- MO7 is added to the table of the card: the slot line is read without the status colors condition. MK3 fails the new theme test on its contrast line.
- Guard sweep: line form MO1, role MO2, parity skip MO3, dictionary MO4, declaration MO5 and MO7, other forms MO6. None survived.
