---
id: T3-IMPORT-CONFIRM-BATCH
title: confirmExact checks every exact choice with the decide guards and builds one review revision, not one per choice
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/importing/plan/ImportReview.kt
  - android/core/src/main/kotlin/nz/myinspection/core/report/importing/plan/ImportReviewPreview.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/plan/ImportReviewPreviewTest.kt
  - specs/tasks/T3-IMPORT-CONFIRM-BATCH.md
requirements:
  - R1. WHEN confirmExact accepts a complete selection, ImportReviewPreview shall check every exact choice with the guards of decide and then build one ImportReview revision.
  - R2. The revision of R1 shall hold the sources, items, notes, photos, unrated targets, summary status and mapping receipt bytes that deciding each choice in turn gives.
  - R3. WHEN confirmExact confirms 92 exact items, the calling thread shall allocate at most half the bytes that the per-item decide fold allocates in the same JVM.
  - R4. IF a selection is partial, unknown, duplicated or stale, or a choice fails a decide guard, THEN confirmExact shall throw IllegalArgumentException and leave the given review unchanged.
  - R5. WHEN the preview holds no exact choice and the selection is empty, confirmExact shall return the given review object.
  - R6. decide and replace shall keep their guards, failure messages and results.
forbid:
  - A change to ImportMappingReceipt, its canonical JSON or its SHA-256 domain
  - A confirmation without the complete explicit selection that confirmExact requires
  - A change to a frozen path, or a new dependency
non_goals:
  - "Which message a selection with two different faults reports first. The fold reported the fault of the earlier choice. The batch checks the per-source guards before DUPLICATE_TARGET and SUMMARY_TARGET_CONFLICT. Both throw IllegalArgumentException and publish nothing."
  - "A bound in bytes or milliseconds. The test compares the two paths in one JVM only, as issue #615 asks."
  - "The cost of DOCX unpacking, preview capture, commit, the Android screens or the derived lists of the one revision."
  - "A batch API for other modules. decideAll is internal, and the import screens of T3-REPORT-IMPORT-UI keep calling confirmExact."
acceptance:
  - "A1 [R1][R2] ImportReviewPreviewTest `exact batch equals per-item decisions and receipt with at most half the allocation` - Routine v2 has one instance per room. The first 1, 16, 64 and 92 template items, in English with GOOD, each form one exact bulk. confirmExact gives zero blockers and the same sources, items, notes, photos, unrated targets, summary status, receipt canonical JSON and SHA-256 as the per-item decide fold (dod)."
  - "A2 [R3] The same test - for 92 items, the median allocation of confirmExact on the test thread is above 0 bytes and at most half the median of the per-item fold. The test fails when the JVM does not track thread allocation (dod)."
  - "A3 [R4][R5] The same test - an empty bulk returns the same review object. `partial unknown duplicate and stale bulk reject atomically` passes unchanged: a duplicate target in the last choice rejects and leaves the review without items (dod)."
  - "A4 [R6] ImportReviewTest, ImportMappingReceiptTest and the seven existing ImportReviewPreviewTest tests pass unchanged in the same Gradle run (dod)."
  - "A5 [R1] confirmExact calls decideAll once. decideAll builds one ImportReview after its guards, and confirmExact no longer calls decide (reviewer-verified against the diff)."
  - "A6 RED first - with the new test on the base of this card, the DoD exits 1 on the allocation assertion of A2; the exit code and the failing line are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.plan.ImportReviewPreviewTest" --tests "nz.myinspection.core.report.importing.plan.ImportReviewTest" --tests "nz.myinspection.core.report.importing.plan.ImportMappingReceiptTest"
dod_exit: 0
dod_assert: ImportReviewPreviewTest passes - a 1, 16, 64 and 92 item exact bulk gives the review and receipt of the per-item fold, the 92 item bulk allocates at most half, and an empty bulk returns the same review. ImportReviewTest and ImportMappingReceiptTest pass unchanged.
review_gate: codex {verdict:pass}
budget: 96
hygiene: R4 mutants, each must fail a named test - confirmExact folds decide again (A2); an empty batch builds a new review (A3); SOURCE_ALREADY_DECIDED is off (A4); validate is skipped (A4); SOURCE_NOT_EDITABLE is off (A4); DUPLICATE_TARGET is off (A3, A4); SUMMARY_TARGET_CONFLICT is off (A4); a summary source keeps summaryStatus (A4); the revision keeps only the first choice (A1, A3)
doc_sync: None after merge.
---

# T3-IMPORT-CONFIRM-BATCH

## Deliverable
`confirmExact` builds one review revision for a confirmation of N exact items, not N revisions (issue #615).
Changed: `ImportReview` gains the internal `decideAll`, and `decide` and `replace` share its guard path. `ImportReviewPreviewTest` gains one test.

## Why
Issue #615: a confirmation of 92 exact matches builds 92 revisions, and the user sees only the last.
`confirmExact` (`ImportReviewPreview.kt:15-21` on aae7fc46) calls `decide` once per choice.
Each call copies and checks the decision map in `change` (`ImportReview.kt:75-83`).
Each new revision then derives every source, item, unrated target and blocker again (`ImportReview.kt:29-57`).
Both files are unchanged on origin/master 997a8280.

## Design notes
- `change` takes a map. It runs the editability check and `validate` for each entry, merges the map and checks DUPLICATE_TARGET and SUMMARY_TARGET_CONFLICT once.
- `decide` passes a one-entry map to `decideAll`, and `replace` passes one to `change`. Their guards, messages and results do not change.
- `decideAll` returns this review for an empty map. So an empty bulk keeps the object that a preview binds, as the fold did.
- A summary source in the map clears `summaryStatus`, as `decide` of one summary source does.
- The selection checks of `confirmExact`, STALE_PREVIEW and COMPLETE_BULK_REQUIRED, do not change.
- The DUPLICATE_TARGET and SUMMARY_TARGET_CONFLICT checks only grow with each choice. So the merged check rejects exactly the selections that the fold rejected.
- The allocation test compares the two paths on one thread in one JVM. It takes the median of 7 runs after 5 warm-up runs.
- With thread allocation tracking off, `getThreadAllocatedBytes` returns -1. So the test asserts that tracking is on and that the batch reads above 0 bytes.

## Size estimate
A prototype on 997a8280 changes 77 lines: 24 in `ImportReview.kt`, 4 in `ImportReviewPreview.kt` and 49 in `ImportReviewPreviewTest.kt`.
The budget of 96 is 1.25 times that count, rounded down. The card file does not count.
The card is registered in its own commit before the run.
The card PR then carries the code and every later change to this file.
The issue caps the fix at 130 added plus deleted lines, all files included, and this cap applies to the card PR.
IF the card PR would exceed 130 changed lines, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the three classes passes.

## Attempt evidence
Prototype of 2026-12-19 in a scratch worktree on origin/master 997a8280, Temurin 17.0.20.
- RED, new test on base production files: the DoD exits 1, 28 tests with 1 failed. The new test fails on the allocation assertion, `ImportReviewPreviewTest.kt:190`. Every equality assertion before it passed.
- GREEN: the DoD exits 0. ImportReviewPreviewTest passes 8 of 8, ImportReviewTest 17 of 17 and ImportMappingReceiptTest 3 of 3.
- Allocation, method of issue #615 (12 warm-ups, median of 21 runs, calling thread only):

| Items | Per-item fold (bytes) | confirmExact (bytes) | Drop |
| --- | --- | --- | --- |
| 1 | 15,592 | 15,416 | 1.1% |
| 16 | 326,528 | 23,648 | 92.8% |
| 64 | 2,274,488 | 48,232 | 97.9% |
| 92 | 3,831,320 | 59,736 | 98.4% |

| Mutant | Change | Failing test |
| --- | --- | --- |
| M1 | `confirmExact` folds `decide` per choice again | `exact batch equals per-item decisions and receipt with at most half the allocation` |
| M2 | `decideAll` drops its empty-map return | the same test |
| M3 | SOURCE_ALREADY_DECIDED is `require(true)` | ImportReviewTest `exact suggestions and aliases require explicit selection and preserve original state` |
| M4 | `change` skips `validate` | 9 tests, among them ImportReviewTest `unknown source invented target wrong status and duplicate targets reject atomically` |
| M5 | SOURCE_NOT_EDITABLE is `require(true)` | 3 ImportReviewTest tests, among them `source identity cannot be mapped and global warning cannot be acknowledged` |
| M6 | DUPLICATE_TARGET is `require(true)` | `partial unknown duplicate and stale bulk reject atomically` and 2 ImportReviewTest tests |
| M7 | SUMMARY_TARGET_CONFLICT is `require(true)` | ImportReviewTest `summary and ordinary item writers conflict in either order without partial results` |
| M8 | a summary source keeps `summaryStatus` | ImportReviewTest `summary paragraphs aggregate in manifest order and edit clears complete note status` |
| M9 | the revision keeps only the first choice of the map | the new test and 2 other ImportReviewPreviewTest tests |

Each mutant ran alone with the DoD command and compiled. Its file was restored and compared by SHA-256.
M1, M2 and M9 ran again after the tracking check joined the test, with the same result.

Card run of 2026-12-19 in the card worktree on origin/master e3c239d1, the DoD command each time.
- RED: commit 931305cf holds only the new test. The DoD exits 1: 28 tests, 1 failed, `exact batch equals per-item decisions and receipt with at most half the allocation`, `AssertionError` at `ImportReviewPreviewTest.kt:190`, the allocation assertion.
- GREEN: the DoD exits 0. ImportReviewPreviewTest 8 of 8, ImportReviewTest 17 of 17, ImportMappingReceiptTest 3 of 3.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | new test, equality and receipt assertions for 1, 16, 64 and 92 items | pass |
| A2 | new test, allocation assertion at line 190 | pass; fails on base (RED) |
| A3 | new test `assertSame` on the empty bulk; `partial unknown duplicate and stale bulk reject atomically` unchanged | pass |
| A4 | ImportReviewTest 17, ImportMappingReceiptTest 3, seven existing ImportReviewPreviewTest tests, one Gradle run | pass |
| A5 | diff: `confirmExact` returns `current.decideAll(choices)`; `decideAll` calls `change` once | for the reviewer |
| A6 | RED line above | exit 1 at line 190 |

Guard sweep of the guards this change adds, each loosened alone in `ImportReview.kt`, restored by SHA-256:

| Guard | Loosened form | Failing test |
| --- | --- | --- |
| `if (batch.isEmpty()) return this` | `if (false)` | the new test (`assertSame`) |
| `batch.keys.none { it in decisions }` | `require(true)` | ImportReviewTest `exact suggestions and aliases require explicit selection and preserve original state` |
| `batch.keys.any { it.category == Category.SUMMARY }` | `false` | ImportReviewTest `summary paragraphs aggregate in manifest order and edit clears complete note status` |

The other guards of `change` move into the per-entry loop unchanged; prototype mutants M4 to M7 cover them.

## PR summary

### What
`confirmExact` checks every exact choice and builds one review revision, not one per choice.

### Why / Intent
Issue #615: a confirmation of 92 exact items built 92 revisions and returned only the last.

### How / Behaviour
`ImportReview.decideAll` runs the guards of `decide` for each choice, then builds one revision.
The result, the receipt bytes and every rejection stay as before.

### System impact
The import review package of `:core` only. No change to the receipt, the preview selection or stored data.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`ImportReviewPreviewTest` gains one test that compares the batch with the per-item path. Nine mutants each fail a named test.

### Risk
Low. The per-item path stays the control in the test.

### Ownership
Card T3-IMPORT-CONFIRM-BATCH, issue #615.

### Docs
None.
