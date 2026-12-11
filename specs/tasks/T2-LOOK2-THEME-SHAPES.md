---
id: T2-LOOK2-THEME-SHAPES
title: The Compose theme holds the look 2 shapes, the light and dark elevation levels and the press scale
status: todo
depends_on: [T2-LOOK2-DIRECTION]
parallelizable_with: [T2-LOOK2-TYPE-DOC]
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerTheme.kt
  - android/app/src/test/kotlin/nz/myinspection/app/ui/theme/FieldLedgerThemeContractTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/ui/theme/FieldLedgerElevationContractTest.kt
  - specs/tasks/T2-LOOK2-THEME-SHAPES.md
plan_ref: plans/field-ledger-look-2.md
requirements:
  - R1. fieldLedgerShapes shall hold extraSmall 8dp, small 16dp, medium 24dp, large 28dp and extraLarge 28dp.
  - R2. FieldLedgerTheme.kt shall declare the data class FieldLedgerElevation with the Dp values flat, raised and floating.
  - R3. fieldLedgerLightElevation shall hold 0dp, 4dp and 12dp, and fieldLedgerDarkElevation shall hold 0dp for each level.
  - R4. FieldLedgerTheme.kt shall declare the constant FIELD_LEDGER_PRESS_SCALE with the value 0.97f.
  - R5. The color schemes, the status colors and the typography of FieldLedgerTheme.kt shall not change.
forbid:
  - A change to a color value, a status color binding or a typography value
  - A deleted or weaker assertion in FieldLedgerThemeContractTest; only the five expected shape values change
  - A new dependency, or a change outside allow_paths
non_goals:
  - "Drawing a shadow or scaling a pressed control; the screen cards apply the tokens"
  - "The typography (T2-LOOK2-THEME-TYPE) and the composable FieldLedgerTheme (T2-LOOK2-THEME-WRAPPER)"
acceptance:
  - "A1 [R1] FieldLedgerThemeContractTest asserts the five shapes at 8dp, 16dp, 24dp, 28dp and 28dp (dod)."
  - "A2 [R2][R3][R4] FieldLedgerElevationContractTest asserts the light levels 0dp, 4dp and 12dp, the dark levels 0dp, 0dp and 0dp, and the press scale 0.97f, in three tests (dod)."
  - "A3 [R5] Every other test of FieldLedgerThemeContractTest passes with its assertions unchanged (dod; reviewer-verified against the diff)."
  - "A4 The DoD reads the Gradle result file of each of the two classes and requires at least one test and no failure, error or skip (dod)."
  - "A5 RED first - on base the DoD exits 1 with [DOD-FAIL] no test result for FieldLedgerElevationContractTest; the exit code and the line are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:cleanTestDebugUnitTest :app:testDebugUnitTest --tests "nz.myinspection.app.ui.theme.*" && node -e "const fs=require('fs');const f=m=>{console.log('[DOD-FAIL] '+m);process.exit(1)};const need=['FieldLedgerThemeContractTest','FieldLedgerElevationContractTest'];let n=0;for(const c of need){const p='android/app/build/test-results/testDebugUnitTest/TEST-nz.myinspection.app.ui.theme.'+c+'.xml';if(!fs.existsSync(p))f('no test result for '+c);const x=fs.readFileSync(p,'utf8');const g=k=>Number((x.match(new RegExp(k+'=.([0-9]+)'))||[])[1]);if(!(g('tests')>0)||g('failures')!==0||g('errors')!==0||g('skipped')!==0)f(c+' did not pass in full');n+=g('tests')}console.log('[DOD-PASS] '+n+' theme tests passed in '+need.length+' classes')"
dod_exit: 0
dod_assert: Gradle runs the tests of nz.myinspection.app.ui.theme after it deletes old results. The node check then prints [DOD-PASS] when FieldLedgerThemeContractTest and FieldLedgerElevationContractTest each have a result file with at least one test and no failure, error or skip. On base it exits 1 because FieldLedgerElevationContractTest has no result.
review_gate: codex {verdict:pass}
budget: 70
tdd: true
hygiene: R4 mutants, each must fail a named test - medium shape back to 12dp (contract test, shapes); light raised level 0dp (elevation test, light levels); dark floating level 12dp (elevation test, dark levels); press scale 1f (elevation test, press scale)
doc_sync: None after merge.
---

# T2-LOOK2-THEME-SHAPES

## Deliverable
`FieldLedgerTheme.kt` holds the look 2 shapes, `FieldLedgerElevation` with a light and a dark value, and `FIELD_LEDGER_PRESS_SCALE`.
`FieldLedgerThemeContractTest` expects the new shapes. New test class `FieldLedgerElevationContractTest`.

## Why
T2-LOOK2-DIRECTION puts the radii, the shadow levels and the press scale in `context/DESIGN.md`. This card puts the same values in the Compose theme.
Plan: `plans/field-ledger-look-2.md`, section 6.

## Design notes
- Shapes map as before: `rounded.sm` to `extraSmall`, `md` to `small`, `lg` to `medium`, `xl` to `large` and `extraLarge`.
- `data class FieldLedgerElevation(val flat: Dp, val raised: Dp, val floating: Dp)`.
- `val fieldLedgerLightElevation = FieldLedgerElevation(flat = 0.dp, raised = 4.dp, floating = 12.dp)`.
- `val fieldLedgerDarkElevation = FieldLedgerElevation(flat = 0.dp, raised = 0.dp, floating = 0.dp)`. The dark theme draws no shadow.
- `const val FIELD_LEDGER_PRESS_SCALE = 0.97f`.
- The token `elevation.shadowColor` is `on-surface`. The theme adds no value for it: a caller uses `MaterialTheme.colorScheme.onSurface`.
- The new test class is separate so that the DoD fails on base: a Gradle `--tests` filter that matches one existing class exits 0 even when another named class is absent.

## Facts read on 0655c60d (2026-12-11)
- `FieldLedgerTheme.kt` has 262 lines. `fieldLedgerShapes` holds 4dp, 8dp, 12dp, 16dp and 16dp. The file has no elevation value.
- `FieldLedgerThemeContractTest.kt` has 261 lines and uses `kotlin.test`. It pins colors, contrast pairs, status bindings, typography and shapes.
- An app test that reads an undeclared repository file fails with `[APP-TEST-INPUT-UNDECLARED]`. These tests read no file.
- The loop stops a DoD at 540 s. A cold run of a theme DoD in a new checkout took 540 s on a loaded machine; the supplied logs contain five warm runs taking 124 s to 254 s. Run the RED by hand first, which compiles the worktree.

## Size estimate
The sketch changes 55 lines: 23 in `FieldLedgerTheme.kt`, 10 in the contract test and 22 in the new test class.
The budget of 70 leaves 15 lines. The PR summary and Attempt evidence do not count against the budget.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: `[DOD-PASS] <n> theme tests passed in 2 classes`

## PR summary
### What
The Compose theme takes the look 2 shapes (8, 16, 24, 28, 28 dp), three elevation levels for the light theme, none for the dark theme, and a press scale of 0.97.

### Why / Intent
`context/DESIGN.md` holds these values since T2-LOOK2-DIRECTION. The theme must hold the same values.

### How / Behaviour
`fieldLedgerShapes` changes five values. `FieldLedgerElevation`, its two values and `FIELD_LEDGER_PRESS_SCALE` are new. No screen applies the theme yet, so no pixel changes.

### System impact
`:app` theme file and its tests only. No dependency changes.

### Security
No secrets, no input handling and no storage.

### Tests and review
`FieldLedgerThemeContractTest` with the new shape values and the new `FieldLedgerElevationContractTest`. Four mutants. R3 reviews the candidate.

### Risk
A Material 3 component reads its default shape slot, so its radius grows when a screen applies the theme. The screen cards check each component.

### Ownership
The aidlc loop owns this card.

### Docs
None. `context/DESIGN.md` already holds the values.

## Attempt evidence
