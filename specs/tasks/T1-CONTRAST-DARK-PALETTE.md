---
id: T1-CONTRAST-DARK-PALETTE
title: The dark Compose color scheme and dark status colors hold the DESIGN.md dark-colors value of each of the 21 roles that differ today
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerTheme.kt
  - android/app/src/test/kotlin/nz/myinspection/app/ui/theme/FieldLedgerThemeContractTest.kt
  - specs/tasks/T1-CONTRAST-DARK-PALETTE.md
plan_ref: plans/contrast-gate.md
requirements:
  - R1. The dark color scheme in FieldLedgerTheme.kt shall hold, for each of the 19 color scheme roles of the section Roles, the DESIGN.md dark-colors value that the section names.
  - R2. The dark color scheme shall set onBackground to the dark on-surface value `#E0E8E4`.
  - R3. The dark status colors ok, attention, critical and notApplicable shall hold the dark scheme values of their container, content and rail roles.
  - R4. The dark privacy status color shall hold container `#48306D`, content `#EADDFF` and rail `#D1BCFF`.
  - R5. The light color scheme, the light status colors and the 11 derived roles of the section Left for T1-CONTRAST-DARK-DERIVED shall keep their base values.
  - R6. FieldLedgerThemeContractTest shall assert each value of R1, R2 and R4 with its own literal, and R3 through assertSchemeRoles.
forbid:
  - A change to context/DESIGN.md, MainActivity.kt, any screen or a frozen path
  - A change to a typography, shape or elevation value, or a new dependency
non_goals:
  - "The 11 derived Material roles that still hold an old dark value. T1-CONTRAST-DARK-DERIVED changes them."
  - "The on-privacy role (#35205A). Neither Compose theme has a slot for it, because FieldLedgerStatusColor holds container, content and rail only. T1-CONTRAST-TOKEN-PARITY decides how its check treats a role without a slot."
  - "A check that compares the Compose theme with DESIGN.md. T1-CONTRAST-TOKEN-PARITY builds it."
  - "A device or emulator check. No screen calls FieldLedgerTheme, so no pixel changes. The JVM tests pin each value."
  - "The binding of the notApplicable status pair, on-surface-variant on surface-container-high (7.91:1 dark, 6.77:1 light). DESIGN.md binds that pair in neither theme. This card keeps the base mapping and its 4.5 assertion. A follow-up issue settles the binding before a screen applies the theme."
acceptance:
  - "A1 [R1] [R2] [R6] `dark scheme fixes stable semantic pairs with AA contrast` asserts the 20 new scheme values of the section Roles; its 13 contrast pairs stay at 4.5 or more (dod)."
  - "A2 [R3] [R4] [R6] `five semantic roles remain distinct in light and dark palettes` passes. assertSchemeRoles checks the four dark status lines, and a literal pins the new privacy triple (dod)."
  - "A3 [R5] The other five tests of FieldLedgerThemeContractTest and the three other theme classes pass unchanged. The DoD prints `[DOD-PASS] 14 theme tests passed in 4 classes` (dod)."
  - "A4 [R1] [R4] Each changed value equals the context/DESIGN.md line that the section Roles names (reviewer-verified against the diff and DESIGN.md lines 34-62)."
  - "A5 RED first - on this card's base plus only the test change, the DoD exits 1, and the tests of A1 and A2 fail. Attempt evidence holds the exit code and both test names."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:cleanTestDebugUnitTest :app:testDebugUnitTest --tests "nz.myinspection.app.ui.theme.*" && node -e "const fs=require('fs');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const need=['FieldLedgerThemeContractTest','FieldLedgerElevationContractTest','FieldLedgerTypeFamilyTest','FieldLedgerThemeSelectionTest'];let n=0;for(const c of need){const p='android/app/build/test-results/testDebugUnitTest/TEST-nz.myinspection.app.ui.theme.'+c+'.xml';if(!fs.existsSync(p))f('no test result for '+c);const x=fs.readFileSync(p,'utf8');const g=k=>Number((x.match(new RegExp(k+'=.([0-9]+)'))||[])[1]);if(!(g('tests')>0)||g('failures')!==0||g('errors')!==0||g('skipped')!==0)f(c+' did not pass in full');n+=g('tests')}console.log('[DOD-PASS] '+n+' theme tests passed in '+need.length+' classes')"
dod_exit: 0
dod_assert: Gradle runs the tests of nz.myinspection.app.ui.theme after it deletes old results. The node check then prints [DOD-PASS] 14 theme tests passed in 4 classes. On base with only the test change, Gradle exits 1 and reports 14 tests completed, 2 failed.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants MA1 to MA6 of the section Mutants, one at a time in the card worktree. Check the theme file's SHA-256 before each mutant and restore it by bytes after. Each mutant must make its named test fail with an assertion.
doc_sync: None after merge. The registration commit updates plans/contrast-gate.md and plans/field-ledger-look-2.md.
---

# T1-CONTRAST-DARK-PALETTE

## Deliverable
The dark Compose theme holds the DESIGN.md `dark-colors` value of each of the 21 roles that differ today (issue #602).
- `fieldLedgerDarkColorScheme` changes 19 role values and `onBackground`.
- `fieldLedgerDarkStatusColors` changes all five lines. Each line takes the new scheme values.
- `FieldLedgerThemeContractTest` changes 21 assertion lines in two tests.

## Why
Issue #602 card 2, token parity, compares the Compose theme with the DESIGN.md tokens.
The light scheme equals DESIGN.md `colors` in all 27 shared roles.
The dark scheme differs from `dark-colors` in 21 of 27 shared roles.
DESIGN.md calls its dark contrast bindings immutable (`context/DESIGN.md:1326`).
No screen calls `FieldLedgerTheme` yet, so users see neither dark palette today.

## Decision
The owner ruled in session on 2026-12-21: "go with Codex on all" (Codex answer A22, section #602).
That answer approves option A. The DESIGN.md dark palette stays authoritative, and the Compose theme changes.
The ruling reopens the dark palette work that `plans/field-ledger-look-2.md` deferred.
It lifts that plan's rule to keep every color value.
This card and T1-CONTRAST-DARK-DERIVED run before T1-CONTRAST-TOKEN-PARITY (`plans/contrast-gate.md`).

## Roles
Each row is one changed value. The line is the `dark-colors` line of `context/DESIGN.md`.

| DESIGN.md role (line) | Kotlin role | Base | New |
|---|---|---|---|
| primary (35) | `primary` | `#88D0C5` | `#94D7CA` |
| on-primary (36) | `onPrimary` | `#003731` | `#003730` |
| primary-container (37) | `primaryContainer` | `#064F46` | `#0B5D52` |
| on-primary-container (38) | `onPrimaryContainer` | `#A5F2E8` | `#C9ECE5` |
| secondary (39) | `secondary` | `#B8CAD2` | `#B8CBD4` |
| on-secondary (40) | `onSecondary` | `#23343B` | `#233E49` |
| secondary-container (41) | `secondaryContainer` | `#354B54` | `#314E59` |
| on-secondary-container (42) | `onSecondaryContainer` | `#D4E6EE` | `#D9EAF1` |
| tertiary (43) | `tertiary` | `#F0BD69` | `#F1BD68` |
| on-tertiary (44) | `onTertiary` | `#422C00` | `#4A3300` |
| tertiary-container (45) | `tertiaryContainer` | `#604200` | `#5E4100` |
| surface-container-low (48) | `surfaceContainerLow` | `#171D1B` | `#151D1A` |
| surface-container (49) | `surfaceContainer` | `#1B211F` | `#1C2622` |
| surface-container-high (50) | `surfaceContainerHigh` | `#252B29` | `#26312D` |
| on-surface (51) | `onSurface` | `#E0E4E1` | `#E0E8E4` |
| on-surface-variant (52) | `onSurfaceVariant` | `#C3CAC6` | `#BEC9C3` |
| outline (53) | `outline` | `#8D9691` | `#89968F` |
| outline-variant (54) | `outlineVariant` | `#414946` | `#3F4B46` |
| on-error-container (58) | `onErrorContainer` | `#FFDAD6` | `#FFDAD5` |
| privacy (59) | status `privacy.rail` | `#D3BCFD` | `#D1BCFF` |
| privacy-container (61) | status `privacy.container` | `#51347F` | `#48306D` |
| on-surface (51) | `onBackground` | `#E0E4E1` | `#E0E8E4` |

The other four dark status lines repeat scheme values: `ok`, `attention`, `critical` and `notApplicable`.
`assertSchemeRoles` in the test requires each to equal its scheme roles, so all four change with the scheme.

## Left for T1-CONTRAST-DARK-DERIVED
Eleven derived Material roles repeat an old dark value. They keep it until that card merges.
- Dark scheme: `surfaceVariant`, `surfaceBright` and `surfaceContainerHighest` (`#252B29`, old surface-container-high).
- Both schemes: `primaryFixedDim`, `secondaryFixedDim` and `tertiaryFixedDim` (old dark primary, secondary and tertiary).
- Light scheme: `inversePrimary` (old dark primary) and `inverseOnSurface` (old dark on-surface).

## Why two cards
The whole dark change is 136 changed lines before run records: 72 in the theme file and 64 in the test.
The theme and contrast card PRs of December 2026 added 18 to 32 lines of run records, so one card would pass 150.
This card holds the 21 roles that DESIGN.md names, `onBackground` and the status colors. It changes two whole tests.
T1-CONTRAST-DARK-DERIVED holds the 11 derived roles. It changes the two extended-role tests.
Between the two merges, the 11 derived roles hold old values. No screen applies the theme, so no user sees them.

## Facts read on 1087ee01 (2026-12-22)
- `FieldLedgerTheme.kt:72-119` holds the dark scheme, and `:143-149` holds the dark status colors.
- `FieldLedgerThemeContractTest.kt:51-99` pins the dark scheme, and `:153-174` pins the status colors.
- No file outside `ui/theme/` names a theme object.
- On the new values, the 13 tested pairs range from 6.15 to 14.80.
- Twelve of them equal ratios of the DESIGN.md dark table at lines 1328-1351.
- The thirteenth, `onSurfaceVariant` on `surfaceContainerHigh` at 7.91, is in no DESIGN.md binding. The `notApplicable` status line uses the same pair.
- DESIGN.md binds `on-surface-variant` on `surface` only, in both themes (lines 1340, 1416 and 1440). A foreground token is not used on an unbound background (line 1326).
- On the prototype, a scan finds 11 theme values outside the DESIGN.md tokens, down from 42 on base. They are the 11 derived roles.

## Size estimate
The prototype changes 92 lines: 25 added and 25 deleted in `FieldLedgerTheme.kt`, and 21 and 21 in the test.
That leaves 58 lines for run records.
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
| MA1 dark `primary` keeps `#88D0C5` | `dark scheme fixes stable semantic pairs with AA contrast` |
| MA2 dark `onBackground` keeps `#E0E4E1` | `dark scheme fixes stable semantic pairs with AA contrast` |
| MA3 dark `outline` keeps `#8D9691` | `dark scheme fixes stable semantic pairs with AA contrast` |
| MA4 dark `onErrorContainer` keeps `#FFDAD6`, one hex digit off | `dark scheme fixes stable semantic pairs with AA contrast` |
| MA5 dark `notApplicable` status keeps its base line | `five semantic roles remain distinct in light and dark palettes` |
| MA6 dark `privacy` status keeps its base line | `five semantic roles remain distinct in light and dark palettes` |

Guard sweep: each of the 20 scheme values and the privacy triple has its own literal assertion.
`assertSchemeRoles` checks the four other dark status lines against the scheme, so the scheme literals pin them too.
MA1 to MA4 cover the first, an alias, a late and a one-digit change. MA5 covers `assertSchemeRoles` and MA6 the privacy literal.
MA1, MA3 and MA4 also fail the status test, because `assertSchemeRoles` compares the new status lines with the reverted scheme role.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `[DOD-PASS] 14 theme tests passed in 4 classes`.

## PR summary
### What
The dark Compose color scheme and dark status colors take the DESIGN.md `dark-colors` value of the 21 roles that differed.

### Why / Intent
GitHub issue 602. The owner ruled that the DESIGN.md dark palette stays authoritative, so the Compose theme changes.

### How / Behaviour
`fieldLedgerDarkColorScheme` changes 19 roles and `onBackground`. `fieldLedgerDarkStatusColors` changes all five lines to the new values.

### System impact
No screen calls `FieldLedgerTheme` yet, so no pixel changes. The 11 derived roles keep old values until T1-CONTRAST-DARK-DERIVED.

### Security
Not applicable. The change holds color values only.

### Tests and review
`FieldLedgerThemeContractTest` pins each new value with its own literal. The 14 theme tests pass, and six mutants each fail a named test. R3 reviews the candidate.

### Risk
Low. The `notApplicable` pair has no DESIGN.md binding; a follow-up issue settles it before a screen applies the theme.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 602.

### Docs
None. DESIGN.md already holds the new values.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `dark scheme fixes stable semantic pairs with AA contrast` | pass; MA1 to MA4 fail it |
| A2 | `five semantic roles remain distinct in light and dark palettes` | pass; MA5, MA6 fail it |
| A3 | DoD: exit 0, `[DOD-PASS] 14 theme tests passed in 4 classes` | pass |
| A4 | Diff values against `context/DESIGN.md` lines 35-61 | reviewer-verified |
| A5 | RED on 23430162 + test (fc19c78f): DoD exit 1, 14 tests completed, 2 failed: the tests of A1 and A2, on assertions | met |
- Mutants MA1 to MA6, one at a time, theme SHA-256 checked before each and restored by bytes (265f724e): each DoD exit 1, its named test failing on an assertion. MA1, MA3 and MA4 also fail the status test.
- Guard sweep: the change adds no guard. It changes literal values only; the mutants show each value class is pinned.
