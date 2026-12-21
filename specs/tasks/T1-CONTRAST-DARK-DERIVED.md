---
id: T1-CONTRAST-DARK-DERIVED
title: The 11 derived Material color roles that repeat a dark token hold its DESIGN.md dark-colors value in both Compose color schemes
status: todo
depends_on: [T1-CONTRAST-DARK-PALETTE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerTheme.kt
  - android/app/src/test/kotlin/nz/myinspection/app/ui/theme/FieldLedgerThemeContractTest.kt
  - specs/tasks/T1-CONTRAST-DARK-DERIVED.md
plan_ref: plans/contrast-gate.md
requirements:
  - R1. The dark color scheme shall set surfaceVariant, surfaceBright and surfaceContainerHighest to the dark surface-container-high value `#26312D`.
  - R2. Both color schemes shall set primaryFixedDim, secondaryFixedDim and tertiaryFixedDim to the dark primary, secondary and tertiary values `#94D7CA`, `#B8CBD4` and `#F1BD68`.
  - R3. The light color scheme shall set inversePrimary to the dark primary value `#94D7CA` and inverseOnSurface to the dark on-surface value `#E0E8E4`.
  - R4. Every other role of both color schemes and both status color sets shall keep its value from T1-CONTRAST-DARK-PALETTE.
  - R5. FieldLedgerThemeContractTest shall assert each value of R1, R2 and R3 with its own literal.
forbid:
  - A change to context/DESIGN.md, MainActivity.kt, any screen or a frozen path
  - A change to a typography, shape or elevation value, or a new dependency
non_goals:
  - "A new mapping of a Material role to a token. Each derived role keeps the token it repeats on base; only the value follows that token."
  - "The on-privacy role, which neither Compose theme has. T1-CONTRAST-TOKEN-PARITY decides how its check treats it."
  - "A check that compares the Compose theme with DESIGN.md. T1-CONTRAST-TOKEN-PARITY builds it."
  - "A device or emulator check. No screen calls FieldLedgerTheme, so no pixel changes. The JVM tests pin each value."
acceptance:
  - "A1 [R1] [R2] [R5] `dark scheme maps every extended material color role to field ledger tokens` asserts the six new dark values of the section Roles (dod)."
  - "A2 [R2] [R3] [R5] `light scheme maps every extended material color role to field ledger tokens` asserts the five new light values of the section Roles (dod)."
  - "A3 [R4] The other five tests of FieldLedgerThemeContractTest and the three other theme classes pass unchanged. The DoD prints `[DOD-PASS] 14 theme tests passed in 4 classes` (dod)."
  - "A4 [R1] [R2] [R3] Each changed value equals the context/DESIGN.md dark-colors line that the section Roles names (reviewer-verified against the diff and DESIGN.md lines 34-62)."
  - "A5 RED first - on this card's base plus only the test change, the DoD exits 1, and the tests of A1 and A2 fail. Attempt evidence holds the exit code and both test names."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:cleanTestDebugUnitTest :app:testDebugUnitTest --tests "nz.myinspection.app.ui.theme.*" && node -e "const fs=require('fs');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const need=['FieldLedgerThemeContractTest','FieldLedgerElevationContractTest','FieldLedgerTypeFamilyTest','FieldLedgerThemeSelectionTest'];let n=0;for(const c of need){const p='android/app/build/test-results/testDebugUnitTest/TEST-nz.myinspection.app.ui.theme.'+c+'.xml';if(!fs.existsSync(p))f('no test result for '+c);const x=fs.readFileSync(p,'utf8');const g=k=>Number((x.match(new RegExp(k+'=.([0-9]+)'))||[])[1]);if(!(g('tests')>0)||g('failures')!==0||g('errors')!==0||g('skipped')!==0)f(c+' did not pass in full');n+=g('tests')}console.log('[DOD-PASS] '+n+' theme tests passed in '+need.length+' classes')"
dod_exit: 0
dod_assert: Gradle runs the tests of nz.myinspection.app.ui.theme after it deletes old results. The node check then prints [DOD-PASS] 14 theme tests passed in 4 classes. On base with only the test change, Gradle exits 1 and reports 14 tests completed, 2 failed.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants MB1 to MB4 of the section Mutants, one at a time in the card worktree. Check the theme file's SHA-256 before each mutant and restore it by bytes after. Each mutant must make its named test fail with an assertion.
doc_sync: None after merge.
---

# T1-CONTRAST-DARK-DERIVED

## Deliverable
The 11 derived Material roles that repeat a dark token hold its DESIGN.md `dark-colors` value (issue #602).
- `fieldLedgerDarkColorScheme` changes six values, and `fieldLedgerLightColorScheme` changes five.
- `FieldLedgerThemeContractTest` changes 11 assertion lines in the two extended-role tests.
- After this card, every color value in `FieldLedgerTheme.kt` equals a DESIGN.md `colors` or `dark-colors` value.

## Why
Material 3 components read roles that DESIGN.md does not name, such as `surfaceVariant` and `surfaceContainerHighest`.
T2-FIELD-LEDGER-THEME-R3-CLOSURE mapped each of them to an existing Field Ledger token.
T1-CONTRAST-DARK-PALETTE changes the dark tokens. The 11 roles of this card still repeat the old dark values.
Left so, a Material component in the dark theme would draw an old value next to a new one.

## Decision
The owner ruled in session on 2026-12-21: "go with Codex on all" (Codex answer A22, section #602).
That answer approves option A: the DESIGN.md dark palette stays authoritative, and the Compose theme changes.
T1-CONTRAST-DARK-PALETTE explains why this work is two cards.
Each role keeps the token it repeats on base. This card changes no mapping.

## Roles
Each row is one changed value. The line is the `dark-colors` line of `context/DESIGN.md`.

| Scheme | Kotlin role | Repeats (line) | Base | New |
|---|---|---|---|---|
| dark | `surfaceVariant` | surface-container-high (50) | `#252B29` | `#26312D` |
| dark | `surfaceBright` | surface-container-high (50) | `#252B29` | `#26312D` |
| dark | `surfaceContainerHighest` | surface-container-high (50) | `#252B29` | `#26312D` |
| dark | `primaryFixedDim` | primary (35) | `#88D0C5` | `#94D7CA` |
| dark | `secondaryFixedDim` | secondary (39) | `#B8CAD2` | `#B8CBD4` |
| dark | `tertiaryFixedDim` | tertiary (43) | `#F0BD69` | `#F1BD68` |
| light | `inversePrimary` | primary (35) | `#88D0C5` | `#94D7CA` |
| light | `inverseOnSurface` | on-surface (51) | `#E0E4E1` | `#E0E8E4` |
| light | `primaryFixedDim` | primary (35) | `#88D0C5` | `#94D7CA` |
| light | `secondaryFixedDim` | secondary (39) | `#B8CAD2` | `#B8CBD4` |
| light | `tertiaryFixedDim` | tertiary (43) | `#F0BD69` | `#F1BD68` |

## Facts read on 1087ee01 (2026-12-22)
- `FieldLedgerTheme.kt:36-54` holds the five light rows, and `:87-110` holds the six dark rows.
- `FieldLedgerThemeContractTest.kt:101-151` holds the two extended-role tests.
- On the T1-CONTRAST-DARK-PALETTE prototype, a scan finds 11 theme values outside the DESIGN.md tokens: the 11 rows above. On this prototype it finds 0.
- T2-GHOST-EDGE-OVERLAY (todo) records a device trial that drew `primaryFixedDim`. Its card leaves the final color to T3-HISTORY-COMPARE, and no merged code reads the role.

## Size estimate
The prototype changes 44 lines: 11 added and 11 deleted in `FieldLedgerTheme.kt`, and 11 and 11 in the test.
That leaves 106 lines for run records.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's DoD runs took 31 s to 93 s with a warm build.
A cold theme DoD in a new checkout took 540 s and 623 s on a loaded machine (`plans/field-ledger-look-2.md`, Risks).
The loop stops a DoD at 540 s.
Run the RED by hand first, which compiles the worktree.

## Mutants (hygiene)
Each mutant puts back one base value in `FieldLedgerTheme.kt`.

| Mutant | Test that must fail |
|---|---|
| MB1 dark `surfaceContainerHighest` keeps `#252B29` | `dark scheme maps every extended material color role to field ledger tokens` |
| MB2 dark `secondaryFixedDim` keeps `#B8CAD2` | `dark scheme maps every extended material color role to field ledger tokens` |
| MB3 light `inversePrimary` keeps `#88D0C5` | `light scheme maps every extended material color role to field ledger tokens` |
| MB4 light `tertiaryFixedDim` keeps `#F0BD69` | `light scheme maps every extended material color role to field ledger tokens` |

Guard sweep: every changed value has its own literal assertion.
MB1 covers a dark surface role and MB3 a light inverse role. MB2 and MB4 cover a fixed role in each scheme.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `[DOD-PASS] 14 theme tests passed in 4 classes`.

## PR summary
### What
The 11 derived Material roles that repeat a dark token take its DESIGN.md `dark-colors` value, in both Compose color schemes.

### Why / Intent
GitHub issue 602. T1-CONTRAST-DARK-PALETTE changed the dark tokens, and these 11 roles still held the old dark values.

### How / Behaviour
`fieldLedgerDarkColorScheme` changes six values, and `fieldLedgerLightColorScheme` changes five. Each role keeps the token it repeats. No mapping changes.

### System impact
No screen calls `FieldLedgerTheme` yet, so no pixel changes. Every color value in `FieldLedgerTheme.kt` now equals a DESIGN.md token value.

### Security
Not applicable. The change holds color values only.

### Tests and review
`FieldLedgerThemeContractTest` pins each new value with its own literal. The 14 theme tests pass, and four mutants each fail a named test. R3 reviews the candidate.

### Risk
Low. T2-GHOST-EDGE-OVERLAY records a device trial of `primaryFixedDim`, but no merged code reads the role.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 602.

### Docs
None. DESIGN.md already holds the new values.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `dark scheme maps every extended material color role to field ledger tokens` | pass; MB1, MB2 fail it |
| A2 | `light scheme maps every extended material color role to field ledger tokens` | pass; MB3, MB4 fail it |
| A3 | DoD: exit 0, `[DOD-PASS] 14 theme tests passed in 4 classes` | pass |
| A4 | Diff values against `context/DESIGN.md` lines 35, 39, 43, 50 and 51 | reviewer-verified |
| A5 | RED on e6a9143a + test (8f713c78): DoD exit 1, 14 tests completed, 2 failed: the tests of A1 and A2, on assertions | met |
- Mutants MB1 to MB4, one at a time, theme SHA-256 checked before each and restored by bytes (cfe0c920): each DoD exit 1, its named test failing on an assertion.
- Guard sweep: the change adds no guard. It changes literal values only; the mutants show each value class is pinned.
