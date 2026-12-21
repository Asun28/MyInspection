---
id: T1-CONTRAST-NA-STATUS
title: The Compose notApplicable status color puts onSurface text on surfaceContainerHigh, a pair DESIGN.md binds in both themes
status: todo
depends_on: [T1-CONTRAST-DARK-DERIVED]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerTheme.kt
  - android/app/src/test/kotlin/nz/myinspection/app/ui/theme/FieldLedgerThemeContractTest.kt
  - specs/tasks/T1-CONTRAST-NA-STATUS.md
plan_ref: plans/contrast-gate.md
requirements:
  - R1. Both status color sets shall set the notApplicable content to the onSurface value of their color scheme, `#17201D` light and `#E0E8E4` dark.
  - R2. The notApplicable container and rail shall keep the surfaceContainerHigh and outline values of their color scheme.
  - R3. Every role of both color schemes and every other status color shall keep its value from T1-CONTRAST-DARK-DERIVED.
  - R4. assertSchemeRoles shall require the notApplicable status color of each theme to equal surfaceContainerHigh, onSurface and outline of its color scheme.
  - R5. The dark contrast list of FieldLedgerThemeContractTest shall require onSurface on surfaceContainerHigh at 4.5 or more and keep its 13 pairs.
forbid:
  - A change to context/DESIGN.md, MainActivity.kt, any screen or a frozen path
  - A change to a color scheme value, a typography, shape or elevation value, or a new dependency
  - A lower contrast threshold, or the removal of a contrast pair or a status color assertion
non_goals:
  - "A DESIGN.md binding of on-surface-variant on surface-container-high. Issue #688 names it as the other way. This card takes the remap, which changes no DESIGN.md line."
  - "The removal of `surfaceContainerHigh to onSurfaceVariant` from the dark contrast list. The line checks a ratio of two scheme roles. After this card, no status color puts the two together."
  - "A check that compares the Compose theme with DESIGN.md. T1-CONTRAST-TOKEN-PARITY builds it."
  - "A device or emulator check. No screen calls FieldLedgerTheme, so no pixel changes. The JVM tests pin each value."
acceptance:
  - "A1 [R1] [R2] [R4] `five semantic roles remain distinct in light and dark palettes` passes. `assertSchemeRoles` requires `notApplicable` to equal `surfaceContainerHigh`, `onSurface` and `outline` in both themes. The status contrast loop keeps 4.5 (dod)."
  - "A2 [R5] `dark scheme fixes stable semantic pairs with AA contrast` passes with `surfaceContainerHigh to onSurface` added to its 13 pairs (dod)."
  - "A3 [R3] The other five tests of FieldLedgerThemeContractTest and the three other theme classes pass unchanged. The DoD prints `[DOD-PASS] 14 theme tests passed in 4 classes` (dod)."
  - "A4 [R1] [R2] [R3] The diff of FieldLedgerTheme.kt changes only the content value of the two notApplicable lines. DESIGN.md binds on-surface on surface-container-high at lines 1339, 1415 and 1439 (reviewer-verified against the diff and DESIGN.md)."
  - "A5 RED first - on this card's base plus only the test change, the DoD exits 1, and `five semantic roles remain distinct in light and dark palettes` fails. Attempt evidence holds the exit code and the test name."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:cleanTestDebugUnitTest :app:testDebugUnitTest --tests "nz.myinspection.app.ui.theme.*" && node -e "const fs=require('fs');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const need=['FieldLedgerThemeContractTest','FieldLedgerElevationContractTest','FieldLedgerTypeFamilyTest','FieldLedgerThemeSelectionTest'];let n=0;for(const c of need){const p='android/app/build/test-results/testDebugUnitTest/TEST-nz.myinspection.app.ui.theme.'+c+'.xml';if(!fs.existsSync(p))f('no test result for '+c);const x=fs.readFileSync(p,'utf8');const g=k=>Number((x.match(new RegExp(k+'=.([0-9]+)'))||[])[1]);if(!(g('tests')>0)||g('failures')!==0||g('errors')!==0||g('skipped')!==0)f(c+' did not pass in full');n+=g('tests')}console.log('[DOD-PASS] '+n+' theme tests passed in '+need.length+' classes')"
dod_exit: 0
dod_assert: Gradle runs the tests of nz.myinspection.app.ui.theme after it deletes old results. The node check then prints [DOD-PASS] 14 theme tests passed in 4 classes. On base with only the test change, Gradle exits 1 and reports 14 tests completed, 1 failed.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants MN1 to MN3 of the section Mutants, one at a time in the card worktree. Check the theme file's SHA-256 before each mutant and restore it by bytes after. Each mutant must make its named test fail with an assertion.
doc_sync: None after merge. The registration commit updates plans/contrast-gate.md.
---

# T1-CONTRAST-NA-STATUS

## Deliverable
The Compose `notApplicable` status color uses a pair that DESIGN.md binds in both themes (issue #688).
- `fieldLedgerLightStatusColors` and `fieldLedgerDarkStatusColors` change the content value of `notApplicable` to the `onSurface` value of their scheme.
- The container stays `surfaceContainerHigh`, and the rail stays `outline`.
- `FieldLedgerThemeContractTest` changes the `notApplicable` line of `assertSchemeRoles` and adds one pair to the dark contrast list.

## Why
The `notApplicable` status color puts `onSurfaceVariant` text on `surfaceContainerHigh` in both themes.
DESIGN.md binds `on-surface-variant` on `surface` only (lines 1340, 1416 and 1440).
DESIGN.md line 1326: a foreground token is not used on a background token absent from its tables.
The old pair passes AA text, so this card fixes a binding gap, not a contrast failure.
No screen calls `FieldLedgerTheme` yet, so no user sees either pair today.

## Decision
Under the owner's standing delegation, Codex's solution of an open issue is the decision of its card (`plans/contrast-gate.md`, line 15).
Codex's solution of issue #688 (2026-12-22) chose the remap: `notApplicable` content takes `onSurface`, and DESIGN.md does not change.
DESIGN.md binds one text foreground on `surface-container-high`: `on-surface` (lines 1339, 1415 and 1439).
The other bindings on that ground are state glyphs at 3.0, such as `outline` for the rail (lines 1462 and 1475).
This card runs after T1-CONTRAST-DARK-DERIVED and before T1-CONTRAST-TOKEN-PARITY.
T1-CONTRAST-DARK-DERIVED and this card change the same two Kotlin files.

## Change
| Theme | `notApplicable` content, base | New | Ratio on `surfaceContainerHigh`, base to new | DESIGN.md binding of the new pair |
|---|---|---|---|---|
| light | `#44504B` (`onSurfaceVariant`) | `#17201D` (`onSurface`) | 6.77 to 13.40 | line 1415 |
| dark | `#BEC9C3` (`onSurfaceVariant`) | `#E0E8E4` (`onSurface`) | 7.91 to 10.79 | lines 1339 and 1439 |

The ratios follow the WCAG formula of DESIGN.md line 1313. The dark ratio equals the printed value at line 1339.

## Facts read on a133d57d plus the T1-CONTRAST-DARK-DERIVED prototype (2026-12-22)
- `FieldLedgerTheme.kt:139` holds the light `notApplicable` line, and `:147` holds the dark line.
- `FieldLedgerThemeContractTest.kt:81-97` holds the dark contrast list. Line 92 is `surfaceContainerHigh to onSurfaceVariant`.
- `FieldLedgerThemeContractTest.kt:167-173` checks content on container at 4.5 for all ten status colors.
- `FieldLedgerThemeContractTest.kt:221-224` maps `notApplicable` to its scheme roles in `assertSchemeRoles`.
- T1-CONTRAST-DARK-DERIVED changes 11 other values in the same two files and moves no line.
- No file outside `ui/theme/` names a theme object. No DESIGN.md component names `on-surface-variant` or `surface-container-high`.
- In both themes `onBackground` equals `onSurface`, so the mapping has one possible value per theme.

## Size estimate
The prototype changes 7 lines: 2 added and 2 deleted in `FieldLedgerTheme.kt`, and 2 added and 1 deleted in the test.
That leaves 143 lines for run records.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## DoD time
The prototype's first DoD run took 158 s in a new worktree. Later runs took 28 s to 59 s.
A cold theme DoD in a new checkout took 540 s and 623 s on a loaded machine (`plans/field-ledger-look-2.md`, Risks).
The loop stops a DoD at 540 s.
Run the RED by hand first, which compiles the worktree.

## Mutants (hygiene)
Each mutant changes one `notApplicable` content value in `FieldLedgerTheme.kt`.

| Mutant | Test that must fail |
|---|---|
| MN1 light `notApplicable` content keeps `#44504B` | `five semantic roles remain distinct in light and dark palettes` |
| MN2 dark `notApplicable` content keeps `#BEC9C3` | `five semantic roles remain distinct in light and dark palettes` |
| MN3 dark `notApplicable` content `#E0E8E5`, one hex digit off | `five semantic roles remain distinct in light and dark palettes` |

Guard sweep: `assertSchemeRoles` checks the light theme first and the dark theme second.
MN1 shows the light call checks the content. MN2 and MN3 show the dark call is reached and compares exact values.
The added dark pair repeats two literal values of the same test, as the other 13 pairs do. No single-value mutant reaches it before a literal fails.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `[DOD-PASS] 14 theme tests passed in 4 classes`.

## PR summary
### What
The Compose `notApplicable` status color shows `onSurface` text on `surfaceContainerHigh`, in both themes. The container and rail do not change.

### Why / Intent
GitHub issue 688. DESIGN.md binds `on-surface-variant` on `surface` only. It binds `on-surface` on `surface-container-high` in both themes.

### How / Behaviour
The light content changes from `#44504B` to `#17201D`. The dark content changes from `#BEC9C3` to `#E0E8E4`. No other value changes.

### System impact
No screen calls `FieldLedgerTheme` yet, so no pixel changes. The text ratio on the container rises to 13.40 light and 10.79 dark.

### Security
Not applicable. The change holds color values only.

### Tests and review
`assertSchemeRoles` requires the new content in both themes. The dark contrast list adds the new pair. The 14 theme tests pass, three mutants fail a named test, and R3 reviews the candidate.

### Risk
Low. The old pair passed AA text, so this change closes a binding gap only.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 688.

### Docs
None. DESIGN.md already binds the new pair at lines 1339, 1415 and 1439.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | `five semantic roles remain distinct in light and dark palettes` | pass; MN1, MN2, MN3 fail it |
| A2 | `dark scheme fixes stable semantic pairs with AA contrast`: 13 pairs kept plus `surfaceContainerHigh to onSurface`, 14 in all | pass |
| A3 | DoD: exit 0, `[DOD-PASS] 14 theme tests passed in 4 classes` | pass |
| A4 | Diff of the two `notApplicable` content values against `context/DESIGN.md` lines 1339, 1415 and 1439 | reviewer-verified |
| A5 | RED on 04a0fa5d + test (4df2b17b): DoD exit 1, 14 tests completed, 1 failed: `five semantic roles remain distinct in light and dark palettes`, on an assertion | met |
- Mutants MN1 to MN3, one at a time, theme SHA-256 checked before each and restored by bytes (f845b350): each DoD exit 1, its named test failing on an AssertionError.
- Guard sweep: the change adds no guard. It changes two literal values only; the mutants show each value is pinned.
