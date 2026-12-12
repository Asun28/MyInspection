---
id: T2-LOOK2-THEME-WRAPPER
title: The composable FieldLedgerTheme applies the color scheme, typography and shapes and provides the status colors and elevation for the light or dark theme
status: merged
depends_on: [T2-LOOK2-THEME-TYPE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerTheme.kt
  - android/app/src/test/kotlin/nz/myinspection/app/ui/theme/FieldLedgerThemeSelectionTest.kt
  - specs/tasks/T2-LOOK2-THEME-WRAPPER.md
plan_ref: plans/field-ledger-look-2.md
requirements:
  - R1. fieldLedgerColorScheme, fieldLedgerStatusColors and fieldLedgerElevation shall each return the dark object of the theme file if isDark is true, and the light object if it is false.
  - R2. The composable FieldLedgerTheme shall provide LocalFieldLedgerStatusColors and LocalFieldLedgerElevation with the selected objects, and shall apply MaterialTheme with the selected color scheme, fieldLedgerTypography and fieldLedgerShapes.
  - R3. The isDark parameter of FieldLedgerTheme shall default to isSystemInDarkTheme().
  - R4. FieldLedgerTheme.kt shall read no dynamic color of the device.
forbid:
  - A change to MainActivity.kt or to any screen; T2-CAPTURE-UI applies the theme
  - A dynamic color API, a new dependency, or a change outside allow_paths
  - A change to a color, typography, shape or elevation value
non_goals:
  - "Applying the theme at the root of the app (T2-CAPTURE-UI)"
  - "A composition test of FieldLedgerTheme; the three selection functions hold the logic and the composable passes their results on"
acceptance:
  - "A1 [R1] FieldLedgerThemeSelectionTest asserts, with assertSame, the light color scheme, status colors and elevation for isDark false, and the dark three for isDark true (dod)."
  - "A2 [R2][R3] FieldLedgerTheme compiles in :app; its body provides the two locals and applies MaterialTheme with the three theme objects, and isDark defaults to isSystemInDarkTheme() (dod compiles it; reviewer-verified against the diff)."
  - "A3 [R4] The diff names no dynamic color API (reviewer-verified against the diff)."
  - "A4 The earlier theme tests pass unchanged; the DoD reads the Gradle result file of each of the four classes and requires at least one test and no failure, error or skip (dod)."
  - "A5 RED first - on base the DoD exits 1 with [DOD-FAIL] no test result for FieldLedgerThemeSelectionTest; the exit code and the line are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:cleanTestDebugUnitTest :app:testDebugUnitTest --tests "nz.myinspection.app.ui.theme.*" && node -e "const fs=require('fs');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const need=['FieldLedgerThemeContractTest','FieldLedgerElevationContractTest','FieldLedgerTypeFamilyTest','FieldLedgerThemeSelectionTest'];let n=0;for(const c of need){const p='android/app/build/test-results/testDebugUnitTest/TEST-nz.myinspection.app.ui.theme.'+c+'.xml';if(!fs.existsSync(p))f('no test result for '+c);const x=fs.readFileSync(p,'utf8');const g=k=>Number((x.match(new RegExp(k+'=.([0-9]+)'))||[])[1]);if(!(g('tests')>0)||g('failures')!==0||g('errors')!==0||g('skipped')!==0)f(c+' did not pass in full');n+=g('tests')}console.log('[DOD-PASS] '+n+' theme tests passed in '+need.length+' classes')"
dod_exit: 0
dod_assert: Gradle runs the tests of nz.myinspection.app.ui.theme after it deletes old results. The node check then prints [DOD-PASS] when FieldLedgerThemeContractTest, FieldLedgerElevationContractTest, FieldLedgerTypeFamilyTest and FieldLedgerThemeSelectionTest each have a result file with at least one test and no failure, error or skip. On base it exits 1 because FieldLedgerThemeSelectionTest has no result.
review_gate: codex {verdict:pass}
budget: 75
tdd: true
hygiene: R4 mutants, each must fail a named test - fieldLedgerColorScheme returns the light scheme for isDark true (selection test, dark flag); fieldLedgerStatusColors returns the dark colors for isDark false (selection test, light flag); fieldLedgerElevation returns the light elevation for isDark true (selection test, dark flag)
doc_sync: None after merge.
---

# T2-LOOK2-THEME-WRAPPER

## Deliverable
`FieldLedgerTheme.kt` gains three selection functions, two composition locals and the composable `FieldLedgerTheme`.
New test class `FieldLedgerThemeSelectionTest`.

## Why
No composable applies the Field Ledger theme today: `MainActivity.kt` uses a bare `MaterialTheme`.
A screen needs the status colors and the elevation levels, which `MaterialTheme` does not carry.
One composable gives every screen card the same theme, in light and in dark.
Plan: `plans/field-ledger-look-2.md`, section 6.

## Design notes
- `fun fieldLedgerColorScheme(isDark: Boolean): ColorScheme`, `fun fieldLedgerStatusColors(isDark: Boolean): FieldLedgerStatusColors` and `fun fieldLedgerElevation(isDark: Boolean): FieldLedgerElevation` return the existing objects.
- `val LocalFieldLedgerStatusColors = staticCompositionLocalOf { fieldLedgerLightStatusColors }` and `val LocalFieldLedgerElevation = staticCompositionLocalOf { fieldLedgerLightElevation }`.
- `@Composable fun FieldLedgerTheme(isDark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)` wraps `MaterialTheme` in a `CompositionLocalProvider`.
- The test compares instances with `assertSame`, so a function that builds a new scheme fails it.
- The file keeps its name; the composable has the name of the file.

## Facts read on 0655c60d (2026-12-11)
- `MainActivity.kt` lines 36-47 wrap `SkeletonScreen()` in `MaterialTheme {}`. T2-CAPTURE-UI (todo) deletes the skeleton and applies the Field Ledger theme at the root; its allow_paths do not hold `ui/theme/`.
- `FieldLedgerTheme.kt` holds `fieldLedgerLightColorScheme`, `fieldLedgerDarkColorScheme`, `fieldLedgerLightStatusColors` and `fieldLedgerDarkStatusColors`. T2-LOOK2-THEME-SHAPES adds the two elevation values.
- `:app` already depends on Compose foundation, material3 and runtime; the sketch compiled with no build file change.
- The loop stops a DoD at 540 s. A cold run of a theme DoD in a new checkout took 540 s on a loaded machine; the supplied logs contain five warm runs taking 124 s to 254 s. Run the RED by hand first, which compiles the worktree.

## Size estimate
The sketch changes 57 lines: 37 in `FieldLedgerTheme.kt` and 20 in the new test class.
The budget of 75 leaves 18 lines. The PR summary and Attempt evidence do not count against the budget.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] <n> theme tests passed in 4 classes`

## PR summary
### What
New composable `FieldLedgerTheme`, with three functions that select the light or dark color scheme, status colors and elevation.

### Why / Intent
Screens need one way to apply the Field Ledger theme and to read its status colors and elevation levels.

### How / Behaviour
`FieldLedgerTheme` provides two composition locals and applies `MaterialTheme`. It follows the system dark setting by default and reads no wallpaper color. No screen calls it yet.

### System impact
`:app` theme file and one new test class. No dependency changes.

### Security
No secrets, no input handling and no storage.

### Tests and review
New `FieldLedgerThemeSelectionTest`; the three earlier theme test classes run unchanged. Three mutants. R3 reviews the candidate.

### Risk
The composable has no composition test. Its body only passes the selected objects on; T2-CAPTURE-UI shows it on a device.

### Ownership
The aidlc loop owns this card.

### Docs
None.

## Attempt evidence

Attempt 1, base e455bd81. RED commit f3be9943 (test only); GREEN commit 2b1ab7a3.
Attempt 2 repairs R3 decision 1 F1 (missing-behavioral-red) with the behavioural RED below; the code is unchanged.

Behavioural RED (attempt 2): `FieldLedgerTheme.kt` of e455bd81 plus three stubs that ignore `isDark` and return the light object, with the test of f3be9943.
The DoD exits 1: Gradle `BUILD FAILED`, selection test 2 tests, 1 failure.
`dark flag selects ...` fails on the first `assertSame`: expected the dark color scheme (primary 0xFF88D0C5), found the light one.
`light flag selects ...` passes, as the stubs return the light objects.
The stubs were then replaced by the 2b1ab7a3 file; the stub file is not in the history.

| Item | Proof | Result |
|---|---|---|
| A1 | `FieldLedgerThemeSelectionTest`: `light flag selects ...` and `dark flag selects ...`, three `assertSame` each | pass (2 tests) |
| A2 | DoD compiles `:app` with `FieldLedgerTheme`; diff: `CompositionLocalProvider` of the two locals around `MaterialTheme(colorScheme, fieldLedgerTypography, fieldLedgerShapes)`; `isDark: Boolean = isSystemInDarkTheme()` | compiles; reviewer check |
| A3 | Diff imports only `isSystemInDarkTheme`, `ColorScheme`, `MaterialTheme`, `Composable`, `CompositionLocalProvider` and `staticCompositionLocalOf`; no dynamic color API | reviewer check |
| A4 | DoD node check over the 4 result files | `[DOD-PASS] 14 theme tests passed in 4 classes`, exit 0 |
| A5 | DoD on base e455bd81 before any change | exit 1, `[DOD-FAIL] no test result for FieldLedgerThemeSelectionTest` |
| A1 RED | DoD on base file plus light-only stubs, test of f3be9943 | exit 1, dark flag test fails on `assertSame` |

Mutants (hygiene), each run through the DoD on the GREEN change and reverted:

| Mutant | DoD exit | Failed test |
|---|---|---|
| `fieldLedgerColorScheme` returns the light scheme for both flags | 1 | selection test, 1 of 2 failed (dark flag; the light flag cannot fail on this mutant) |
| `fieldLedgerStatusColors` returns the dark colors for both flags | 1 | selection test, 1 of 2 failed (light flag; the dark flag cannot fail on this mutant) |
| `fieldLedgerElevation` returns the light elevation for both flags | 1 | selection test, dark flag: expected 0/0/0dp, found 0/4/12dp |

Guard sweep: the change adds three conditions, `if (isDark)` in each selection function.
Each loosened form, a constant return, is one mutant above and fails the selection test.
The opposite constant of each function fails the other flag test of the same class, because each test asserts all three functions.
The default `isSystemInDarkTheme()` has no test seam; the card leaves a composition test out of scope, so R3 checks it against the diff.
Repair hunks (attempt 2): card text only; they handle no input form and no failure path.
