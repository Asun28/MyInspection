---
id: T2-CAP2-COMPARE-EARLIER
title: EarlierInspections lists the earlier inspections that compare mode offers, each with its relation to the current inspection
status: todo
depends_on: []
parallelizable_with: [T2-CAP2-SCHEMA-V7, T2-CAP2-DEFAULTS-STORE, T2-CAP2-POLICY-STORE, T2-CAP2-ITEM-PHOTO-SQL, T2-CAP2-COMPARE-PANES, T2-CAP2-ITEM-PHOTO, T2-CAP2-DRAFT-DISCARD-SQL, T2-CAP2-RUN-ITEMS, T2-CAP2-RUN-SAVE, T2-CAP2-PHOTO-REPLACE, T2-CAP2-DRAFT-DISCARD, T2-CAP2-DRAFT-CREATE, T2-CAP2-DRAFT-CLEANUP]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/history/EarlierInspections.kt
  - android/core/src/test/kotlin/nz/myinspection/core/history/EarlierInspectionsTest.kt
  - specs/tasks/T2-CAP2-COMPARE-EARLIER.md
plan_ref: plans/capture-2.md
requirements:
  - R1. EarlierInspections.of shall return the FINALIZED, not deleted inspections of the current inspection's property scheduled strictly before it, newest first, of any type and tenancy.
  - R2. Each entry shall carry BASELINE when it is the current inspection's baseline, else PREVIOUS when it is its previous inspection, else NONE.
forbid:
  - A change to a frozen path or to PastInspections
non_goals:
  - "The compare bar, the first selection rule and the labels (wave 2b)"
  - "A limit on the number of entries; the page contract sets none"
acceptance:
  - "A1 [R1][R2] EarlierInspectionsTest - of the seven inspections, the list is the ROUTINE previous at 2000 then the ANNUAL baseline at 1000; a draft, another property, a time equal to the current one and a later time are left out (dod)."
  - "A2 [R2] EarlierInspectionsTest - an inspection that is both previous and baseline reads BASELINE (dod)."
  - "A3 RED first - with the new test on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.history.EarlierInspectionsTest"
dod_exit: 0
dod_assert: EarlierInspectionsTest passes on real SQLite - the earlier inspections are finalized, of the same property, strictly earlier, newest first and of any type, and each relation is BASELINE, PREVIOUS or NONE with BASELINE first.
review_gate: codex {verdict:pass}
budget: 123
hygiene: R4 mutants, each must fail a named test - an equal time counts as earlier (A1); PREVIOUS wins over BASELINE (A2); no BASELINE relation (A1)
doc_sync: None after merge.
---

# T2-CAP2-COMPARE-EARLIER

## Deliverable
`EarlierInspections.of(inspectionId)` lists the earlier inspections that compare mode offers, each with its relation to the current inspection.
New: `EarlierRelation`, `EarlierInspection` and `EarlierInspections` in `core/history/EarlierInspections.kt`, and `EarlierInspectionsTest`.

## Why
`context/DESIGN.md` (Compare, Earlier inspections): core lists the finalized inspections of the same property scheduled before the current one, of any type or tenancy. The UI never builds this list from `Past inspections`.
The page contract names the relation of each: `Previous`, `Baseline` or neither. This is the first core part of the rewrite of `T3-HISTORY-COMPARE`.

## Design notes
- The source is `selectFinalizedByProperty` of wave 1, filtered to `scheduled_at` strictly before the current one. The current inspection never lists itself.
- The relation reads `previous_inspection_id` and `baseline_inspection_id` of the current row, as `createInspection` resolved them.
- `BASELINE` wins when one inspection is both (plan, owner question 4).

## Size estimate
A prototype on the stack of the 7 earlier wave 3 cards changes 99 lines: 31 in `EarlierInspections.kt`, 68 in `EarlierInspectionsTest.kt`.
The budget of 123 is 1.25 times that count, rounded down. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of `EarlierInspectionsTest` passes.

## Attempt evidence
Prototype of 2026-12-14 in a scratch worktree on origin/master 47731434 with the earlier wave 3 cards applied; the card uses none of them:
- RED, test only: exit 1 in 25 s, `Unresolved reference 'EarlierInspections'`.
- GREEN: exit 0 in 28 s on the stack of the earlier cards.
- Control: the same DoD on the stack of all thirteen prototypes, exit 0 in 18 s. EarlierInspectionsTest 2/2.

| Mutant | Change | Failing test |
| --- | --- | --- |
| E1 | an inspection at the same time counts as earlier | EarlierInspectionsTest, `earlier inspections are finalized, of the property, strictly before, newest first, with their relation` |
| E2 | PREVIOUS wins over BASELINE | EarlierInspectionsTest, `an inspection that is both previous and baseline reads BASELINE` |
| E3 | no baseline relation | EarlierInspectionsTest, `an inspection that is both previous and baseline reads BASELINE` |

Each mutant ran alone, and its file was restored and compared by SHA-256.

Run of 2026-12-15 on base 2dff249c. Every Gradle run used `--rerun`, and each test report carried the time of its run.
- The tests build the baseline through a tenancy and `createInspection`. The earlier inspections have no tenancy, and the current one has one.
- RED A3, test only on the base: the DoD exits 1 in 61 s, `Unresolved reference 'EarlierInspection'` in `:core:compileTestKotlin`.
- Behavioural RED: a throwaway clone of the base with a test-only stub. The stub returns `PastInspections.finalizedFor` of the property, each with relation NONE. The DoD exits 1, and every test fails on an assertion. `expected [[BASELINE]] but found [[NONE]]` is one of them.
- GREEN: the DoD exits 0; EarlierInspectionsTest 3/3.
- R3 decision 1 blocked: no test exercised NONE (F1). The repair adds the test `an earlier inspection that is neither previous nor baseline is listed in its place and reads NONE`, and mutants E7 and E8. On the stub it fails on its assertion.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | `earlier inspections are finalized, of the property, strictly before, newest first, with their relation` | pass |
| A2 | `an inspection that is both previous and baseline reads BASELINE` | pass |
| A3 | the DoD on the base with the new test only | exit 1, compile error above |
| R2, NONE | `an earlier inspection that is neither previous nor baseline is listed in its place and reads NONE` | pass |

| Mutant | Change | Failing test |
| --- | --- | --- |
| E0 | control, no change | none, exit 0 |
| E1 | `<=` in place of `<` on scheduled_at | A1 test |
| E2 | PREVIOUS before BASELINE | A2 test |
| E3 | no BASELINE branch | all three tests |
| E4 | no PREVIOUS branch | A1 test and NONE test |
| E5 | no time filter | A1 test |
| E6 | query rows reversed, oldest first | A1 test and NONE test |
| E7 | NONE reads PREVIOUS | NONE test |
| E8 | an entry with neither relation is left out | NONE test |

Each mutant ran alone through the DoD on the final test file, and each compiled. Each production file was restored, and its SHA-256 matched the original.

## PR summary

### What
The list of earlier inspections for compare mode, with the relation of each.

### Why / Intent
U3 of `plans/capture-2.md`: compare earlier photos of the same room or item.

### How / Behaviour
Finalized inspections of the property, strictly earlier, newest first, each `BASELINE`, `PREVIOUS` or `NONE`.

### System impact
No caller yet; wave 2b connects the compare bar.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`EarlierInspectionsTest` has 3 tests on real SQLite. Eight mutants each fail a named test. R3 decision 1 asked for a NONE test, which the repair adds.

### Risk
Low.

### Ownership
Card T2-CAP2-COMPARE-EARLIER, plan `plans/capture-2.md`.

### Docs
None.
