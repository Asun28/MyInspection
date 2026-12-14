---
id: T2-CAP2-POLICY-STORE
title: createInspection stores the photo policy of each new inspection, and capture and finalize read it
status: todo
depends_on: [T2-CAP2-SCHEMA-V7]
parallelizable_with: [T2-CAP2-COMPARE-EARLIER, T2-CAP2-DEFAULTS-STORE, T2-CAP2-ITEM-PHOTO-SQL, T2-CAP2-COMPARE-PANES, T2-CAP2-DRAFT-DISCARD-SQL, T2-CAP2-DRAFT-DISCARD, T2-CAP2-DRAFT-CREATE, T2-CAP2-DRAFT-CLEANUP]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/capture/InspectionRepository.kt
  - android/core/src/main/kotlin/nz/myinspection/core/capture/PhotoPolicyStore.kt
  - android/core/src/main/kotlin/nz/myinspection/core/finalize/CompletenessPort.kt
  - android/core/src/test/kotlin/nz/myinspection/core/capture/PhotoPolicyStoreTest.kt
  - docs/DATABASE-DESIGN.md
  - specs/tasks/T2-CAP2-POLICY-STORE.md
plan_ref: plans/capture-2.md
sweep: "git grep on 47731434, tests left out. createInspection( has three callers: ImportDraftWriter.kt:31, GoldenEvidenceCoreHarness.kt:103 (e2eTest) and TemplateAssetProbeActivity.kt:53 (app debug). Each keeps the default ADVERSE_ONLY, and none is in allow_paths. computeMissingPhotos( has two callers, InspectionRepository.kt:458 and CompletenessPort.kt:206, and both files are in allow_paths."
requirements:
  - R1. WHEN createInspection runs, the repository shall write one inspection_photo_policy row with the given policy in the transaction that inserts the inspection, and ADVERSE_ONLY when the caller passes none.
  - R2. InspectionRepository.missingPhotos and DbCompletenessChecker.check shall pass the stored policy of the inspection to computeMissingPhotos.
  - R3. IF an inspection has no inspection_photo_policy row, THEN both readers shall use ADVERSE_ONLY.
  - R4. docs/DATABASE-DESIGN.md shall state (a) the table holds one immutable row per inspection created on schema v7; (b) createInspection writes it and the report import keeps ADVERSE_ONLY; (c) an inspection with no row keeps ADVERSE_ONLY.
forbid:
  - A change to a frozen path, to computeMissingPhotos or to ImportDraftWriter
non_goals:
  - "The caller in :app that passes the default of the Defaults page (wave 2b)"
  - "A change of the policy after creation: no query updates the row"
acceptance:
  - "A1 [R1][R2] PhotoPolicyStoreTest - an EVERY_RATED_ITEM draft stores EVERY_RATED_ITEM, and a GOOD item without a photo is a gap in missingPhotos and in DbCompletenessChecker (dod)."
  - "A2 [R1][R2] PhotoPolicyStoreTest - a draft created without a policy stores ADVERSE_ONLY, and the same GOOD item is no gap in either reader (dod)."
  - "A3 [R3] PhotoPolicyStoreTest - with the row deleted, the EVERY_RATED_ITEM draft reads ADVERSE_ONLY in both readers (dod)."
  - "A4 [R1] InspectionRepositoryTest and DbCompletenessCheckerTest pass unchanged in the same Gradle run (dod)."
  - "A5 [R4] docs/DATABASE-DESIGN.md makes statements (a) to (c) (reviewer-verified against the diff)."
  - "A6 RED first - with the new test on the base of this card, the DoD exits 1; the exit code and the failing tests are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.capture.PhotoPolicyStoreTest" --tests "nz.myinspection.core.capture.InspectionRepositoryTest" --tests "nz.myinspection.core.finalize.DbCompletenessCheckerTest"
dod_exit: 0
dod_assert: PhotoPolicyStoreTest passes on real SQLite - the policy given at creation decides the item photo gaps of capture and of finalize, no policy stores ADVERSE_ONLY, and a missing row reads ADVERSE_ONLY. InspectionRepositoryTest and DbCompletenessCheckerTest pass.
review_gate: codex {verdict:pass}
budget: 115
hygiene: R4 mutants, each must fail a named test - creation stores ADVERSE_ONLY whatever the argument (A1); missingPhotos passes no policy (A1); DbCompletenessChecker passes no policy (A1); a missing row reads EVERY_RATED_ITEM (A3)
doc_sync: None after merge; the card changes docs/DATABASE-DESIGN.md itself.
---

# T2-CAP2-POLICY-STORE

## Deliverable
`createInspection` stores the photo policy of each new inspection, and capture and finalize read it.
New: the parameter `photoPolicy: ItemPhotoPolicy = ItemPhotoPolicy.ADVERSE_ONLY`, the function `storedPhotoPolicy(db, inspectionId)` and `PhotoPolicyStoreTest`.

## Why
`EVERY_RATED_ITEM` has no caller since wave 1 (`plans/capture-2.md`, Risks).
The Defaults registry of `context/DESIGN.md` reads `Photo for` when an inspection is created.
Finalize must judge an inspection by the rule it was created under, also after the default changes.

## Design notes
- `createInspection` inserts the row right after the inspection row and checks that 1 row was written.
- The default `ADVERSE_ONLY` keeps today's result for every existing caller: the report import, the e2e harness and the debug probe.
- `storedPhotoPolicy` reads `selectByInspection`. No row gives `ADVERSE_ONLY`. The table CHECK of T2-CAP2-SCHEMA-V7 admits no other value.
- `missingPhotos` and `CompletenessPort.kt:206` pass the stored policy. `computeMissingPhotos` does not change.

## Size estimate
A prototype on the stack of T2-CAP2-SCHEMA-V7 changes 92 lines: 5 in `InspectionRepository.kt`, 11 in the new `PhotoPolicyStore.kt`, 3 in `CompletenessPort.kt`, 67 in the new test and 6 in `docs/DATABASE-DESIGN.md`.
The budget of 115 is 1.25 times that count. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the three classes passes.

## Attempt evidence
Prototype of 2026-12-14 in a scratch worktree on origin/master 47731434 with the T2-CAP2-SCHEMA-V7 prototype applied:
- RED, test only: exit 1, `No parameter with name 'photoPolicy' found`.
- RED, parameter added and ignored: exit 1, 2 of 3 tests fail with `ResultSet returned null for InspectionPhotoPolicy.sq:selectByInspection`.
- GREEN: exit 0 in 45 s. PhotoPolicyStoreTest 3/3, InspectionRepositoryTest 65/65, DbCompletenessCheckerTest 17/17.

| Mutant | Failing test |
| --- | --- |
| creation stores ADVERSE_ONLY whatever the argument | `EVERY_RATED_ITEM is stored at creation and capture and finalize report the GOOD item without a photo` (expected EVERY_RATED_ITEM, found ADVERSE_ONLY) |
| missingPhotos passes no policy | the same test (missingPhotos empty) |
| DbCompletenessChecker passes no policy | the same test (finalize gaps empty) |
| a missing row reads EVERY_RATED_ITEM | `an inspection without a policy row reads ADVERSE_ONLY` |

Each failing test is in PhotoPolicyStoreTest. Each mutant ran alone, and its file was restored and compared by SHA-256.

## PR summary

### What
Each new inspection stores its photo policy. Capture completeness and finalize read it.

### Why / Intent
U1 of `plans/capture-2.md`: the photo rule is chosen per inspection at creation and holds until finalize.

### How / Behaviour
`createInspection(..., photoPolicy)` writes the policy row in its transaction. Both completeness readers pass `storedPhotoPolicy`. An inspection created before v7 reads `ADVERSE_ONLY`.

### System impact
Every existing caller passes no policy and keeps `ADVERSE_ONLY`. Wave 2b passes the default of the Defaults page.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`PhotoPolicyStoreTest` has 3 tests on real SQLite. Four hygiene mutants each fail a named test.

### Risk
Low. A failed policy insert fails the whole creation, as a failed room insert does today.

### Ownership
Card T2-CAP2-POLICY-STORE, plan `plans/capture-2.md`.

### Docs
`docs/DATABASE-DESIGN.md` gains the section "Schema v7".
