---
id: T2-LOOK2-THEME-TYPE
title: The Compose typography uses the one system font family, with larger display type, SemiBold labels and tabular figures for data
status: merged
depends_on: [T2-LOOK2-TYPE-DOC, T2-LOOK2-THEME-SHAPES]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerTheme.kt
  - android/app/src/test/kotlin/nz/myinspection/app/ui/theme/FieldLedgerThemeContractTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/ui/theme/FieldLedgerTypeFamilyTest.kt
  - specs/tasks/T2-LOOK2-THEME-TYPE.md
plan_ref: plans/field-ledger-look-2.md
requirements:
  - R1. Each of the 15 styles of fieldLedgerTypography, and fieldLedgerDataLargeTextStyle, shall use FontFamily.SansSerif.
  - R2. displayLarge and displayMedium shall be 34sp on 40sp, Bold, with letter spacing -0.02em; displaySmall and headlineLarge shall have letter spacing -0.02em.
  - R3. labelLarge shall be SemiBold with line height 22sp and letter spacing 0em; labelMedium shall be SemiBold with letter spacing 0.01em.
  - R4. fieldLedgerDataLargeTextStyle shall have letter spacing -0.02em and the font feature setting tnum.
  - R5. FieldLedgerTheme.kt shall declare no condensed font family.
  - R6. The color schemes, the status colors, the shapes and the elevation values of FieldLedgerTheme.kt shall not change.
forbid:
  - A change to a font size, weight or line height that the requirements do not name; the title styles keep their values
  - A deleted or weaker assertion in FieldLedgerThemeContractTest; only the expected values of the changed styles change
  - A bundled font, a new dependency, or a change outside allow_paths
non_goals:
  - "The composable FieldLedgerTheme (T2-LOOK2-THEME-WRAPPER)"
  - "A change to a screen that sets its own text style"
acceptance:
  - "A1 [R1][R4] FieldLedgerTypeFamilyTest asserts that the set of font families of the 15 styles and the data style is exactly FontFamily.SansSerif, and that the data style has the font feature setting tnum (dod)."
  - "A2 [R2][R3][R4] FieldLedgerThemeContractTest asserts the new size, line height, weight and letter spacing of each changed style (dod)."
  - "A3 [R6] Every other test of the theme package passes with its assertions unchanged (dod; reviewer-verified against the diff)."
  - "A4 [R5] FieldLedgerTheme.kt holds no CondensedSans value and no import that only it used (reviewer-verified against the diff)."
  - "A5 The DoD reads the Gradle result file of each of the three classes and requires at least one test and no failure, error or skip (dod)."
  - "A6 RED first - on base the DoD exits 1 with [DOD-FAIL] no test result for FieldLedgerTypeFamilyTest; the exit code and the line are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:cleanTestDebugUnitTest :app:testDebugUnitTest --tests "nz.myinspection.app.ui.theme.*" && node -e "const fs=require('fs');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const need=['FieldLedgerThemeContractTest','FieldLedgerElevationContractTest','FieldLedgerTypeFamilyTest'];let n=0;for(const c of need){const p='android/app/build/test-results/testDebugUnitTest/TEST-nz.myinspection.app.ui.theme.'+c+'.xml';if(!fs.existsSync(p))f('no test result for '+c);const x=fs.readFileSync(p,'utf8');const g=k=>Number((x.match(new RegExp(k+'=.([0-9]+)'))||[])[1]);if(!(g('tests')>0)||g('failures')!==0||g('errors')!==0||g('skipped')!==0)f(c+' did not pass in full');n+=g('tests')}console.log('[DOD-PASS] '+n+' theme tests passed in '+need.length+' classes')"
dod_exit: 0
dod_assert: Gradle runs the tests of nz.myinspection.app.ui.theme after it deletes old results. The node check then prints [DOD-PASS] when FieldLedgerThemeContractTest, FieldLedgerElevationContractTest and FieldLedgerTypeFamilyTest each have a result file with at least one test and no failure, error or skip. On base it exits 1 because FieldLedgerTypeFamilyTest has no result.
review_gate: codex {verdict:pass}
budget: 105
tdd: true
hygiene: R4 mutants, each must fail a named test - labelMedium back to a condensed family (type family test, one family); data style without tnum (type family test, tabular figures); displayMedium back to 32sp (contract test, typography); labelLarge back to Bold (contract test, typography)
doc_sync: None after merge.
---

# T2-LOOK2-THEME-TYPE

## Deliverable
`fieldLedgerTypography` and `fieldLedgerDataLargeTextStyle` take the look 2 values. The private `CondensedSans` family is removed.
`FieldLedgerThemeContractTest` expects the new values. New test class `FieldLedgerTypeFamilyTest`.

## Why
T2-LOOK2-TYPE-DOC puts the typography of look 2 in `context/DESIGN.md`. This card puts the same values in the Compose theme.
Plan: `plans/field-ledger-look-2.md`, section 6.

## Design notes
Changed styles; a value that the table does not name stays:

| Style | Before | After |
|---|---|---|
| `displayLarge`, `displayMedium` | CondensedSans, 32sp on 38sp, -0.01em | SansSerif, 34sp on 40sp, -0.02em |
| `displaySmall`, `headlineLarge` | -0.01em | -0.02em |
| `labelLarge` | Bold, line height 20sp, 0.01em | SemiBold, line height 22sp, 0em |
| `labelMedium` | CondensedSans, Bold, 0.04em | SansSerif, SemiBold, 0.01em |
| `fieldLedgerDataLargeTextStyle` | CondensedSans, -0.01em | SansSerif, -0.02em, `fontFeatureSettings = "tnum"` |

- Remove `private val CondensedSans` and the imports `DeviceFontFamilyName` and `Font`, which only it uses.
- `FieldLedgerTypeFamilyTest` collects the family of all 15 styles and the data style in one set and compares it with `setOf(FontFamily.SansSerif)`.
- The new test class is separate so that the DoD fails on base, as in T2-LOOK2-THEME-SHAPES.

## Facts read on 0655c60d (2026-12-11)
- `FieldLedgerTheme.kt` declares `private val CondensedSans` at line 146 and uses it in four styles.
- `FieldLedgerThemeContractTest` pins every typography field of every style.
- The loop stops a DoD at 540 s. A cold run of a theme DoD in a new checkout took 540 s on a loaded machine; the supplied logs contain five warm runs taking 124 s to 254 s. Run the RED by hand first, which compiles the worktree.

## Size estimate
The sketch changes 83 lines: 41 in `FieldLedgerTheme.kt`, 18 in the contract test and 24 in the new test class.
The budget of 105 leaves 22 lines. The PR summary and Attempt evidence do not count against the budget.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] <n> theme tests passed in 3 classes`

## PR summary
### What
The Compose typography uses `FontFamily.SansSerif` only. Display type is 34sp on 40sp, the two larger label styles are SemiBold, and the data style uses tabular figures.

### Why / Intent
`context/DESIGN.md` holds these values since T2-LOOK2-TYPE-DOC. The theme must hold the same values.

### How / Behaviour
Seven styles change values and the condensed family is removed. No screen applies the theme yet, so no pixel changes.

### System impact
`:app` theme file and its tests only. No dependency changes.

### Security
No secrets, no input handling and no storage.

### Tests and review
`FieldLedgerThemeContractTest` with the new values and the new `FieldLedgerTypeFamilyTest`. Four mutants. R3 reviews the candidate.

### Risk
Text in the regular family is wider than condensed text. The screen cards check their labels at 200% text.

### Ownership
The aidlc loop owns this card.

### Docs
None. `context/DESIGN.md` already holds the values.

## Attempt evidence

Attempt 1, base 1539199f. RED commit 2d9a7074, GREEN commit f78a1a52.

| Item | Proof | Result |
|---|---|---|
| A1 | `FieldLedgerTypeFamilyTest`: one family set over 16 styles; data style `tnum` | pass (2 tests) |
| A2 | `FieldLedgerThemeContractTest`: `typography and shapes preserve field readability tokens`, `remaining material typography roles reuse the approved hierarchy` | pass |
| A3 | DoD: the other 10 theme tests pass; the diff changes only expected values of changed styles and removes the unused condensed test value and imports | pass |
| A4 | `FieldLedgerTheme.kt` diff: `CondensedSans`, `DeviceFontFamilyName` and `Font` imports removed | reviewer check |
| A5 | DoD node check over the 3 result files | `[DOD-PASS] 12 theme tests passed in 3 classes`, exit 0 |
| A6 | DoD on base 1539199f before any change | exit 1, `[DOD-FAIL] no test result for FieldLedgerTypeFamilyTest` |

Behavioural RED on 2d9a7074 (tests only): Gradle `12 tests completed, 4 failed`, each an assertion failure: both typography tests of the contract test, and both tests of the type family test (family set held the condensed family; `tnum` was null).

Mutants (hygiene), each run through the DoD on f78a1a52 and reverted:

| Mutant | DoD exit | Failed tests |
|---|---|---|
| labelMedium back to the condensed family | 1 | type family test, one family; contract test, typography |
| data style without `tnum` | 1 | type family test, tabular figures; contract test, typography |
| displayMedium back to 32sp | 1 | contract test, typography |
| labelLarge back to Bold | 1 | contract test, typography |

Guard sweep: the change adds no condition or guard. It changes constant values only.
