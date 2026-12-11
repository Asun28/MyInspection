---
id: T3-IMPORT-COMMIT-PLAN
title: A pure commit plan accepts only a current READY review, builds its receipt and holds detached copies of the rated items and reviewed photos
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/importing/commit/ImportCommitPlan.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportCommitPlanTest.kt
  - specs/tasks/T3-IMPORT-COMMIT-PLAN.md
plan_ref: plans/report-import-commit.md
requirements:
  - R1. WHEN ImportCommitPlan.create receives a review, its preview, the manifest and the source byte size, the plan shall hold every rated item and every photo that has an ImportDecision.Photo, with its privacy flag, source digest and image part, and no other photo.
  - R2. IF the preview is not READY for that exact review, THEN ImportCommitPlan.create shall throw ImportCommitRejected with NOT_READY.
  - R3. IF the manifest digest differs from the plan context or the source byte size is not positive, THEN ImportCommitPlan.create shall throw ImportCommitRejected with MANIFEST_MISMATCH or INVALID_SOURCE_SIZE.
  - R4. IF a reviewed target has a note and no status, or a photo targets a target with no status, THEN ImportCommitPlan.create shall throw ImportCommitRejected with NOTE_WITHOUT_STATUS or PHOTO_TARGET_UNRATED.
  - R5. The plan shall expose unmodifiable collections that are detached from every caller collection.
forbid:
  - Any database, file or network access; any change outside the allow_paths
  - Any change to the plan package (ImportReview, ImportReviewPreview, ImportMappingReceipt)
non_goals:
  - Photo byte verification (T3-IMPORT-COMMIT-STAGING), the live recheck (T3-IMPORT-COMMIT-LIVE-CHECK) and any write
acceptance:
  - "A1 [R1] ImportCommitPlanTest - a READY review with Bench rated FAIR, one photo decided TENANT_BELONGINGS and one photo excluded for privacy yields exactly one item (KIT-BENCH-01, FAIR) and exactly one photo with privacyFlag 1, the manifest image digest and the image part; the excluded photo is absent (dod). Old A4, clause - only photos with an explicit reviewed privacy classification can reach commit."
  - "A2 [R2] A review with blockers, and a review edited after its preview was captured, each throw NOT_READY; the plan receipt equals ImportMappingReceipt.create(review, preview) byte for byte and hash for hash, and the plan carries the source digest, report date, manifest.extractorVersion and manifest digest (dod). Old A1, clause - a zero-blocker review."
  - "A3 [R3] Another manifest throws MANIFEST_MISMATCH and a source byte size of 0 throws INVALID_SOURCE_SIZE (dod)."
  - "A4 [R4] A note on an unrated target throws NOTE_WITHOUT_STATUS and a photo on an unrated target throws PHOTO_TARGET_UNRATED (dod). Supports old A4, clause - missing native items remain unrated (a note or photo on them is refused, never dropped)."
  - "A5 [R5] Casting items, photos, rooms or suppressedStableIds to a mutable collection and changing it throws UnsupportedOperationException, and the plan still holds its original values (dod). Supports old A1, clause - immutable provenance (the written selections equal the receipt)."
  - "A6 RED first - on base the DoD exits 1 because no test matches ImportCommitPlanTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportCommitPlanTest"
dod_exit: 0
dod_assert: ImportCommitPlanTest passes - a current READY review yields its rated items, its reviewed photos and the planner receipt in unmodifiable collections; a not-ready or stale review, another manifest, an empty source and a note or photo on an unrated target are each refused with a named code. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail a named test - drop the isReady check (A2); map both privacy values to flag 0 (A1); drop the note-without-status check (A4); expose the items list without the unmodifiable copy (A5)
doc_sync: TASK-BOARD row
---

# T3-IMPORT-COMMIT-PLAN

## Deliverable
New `ImportCommitPlan`, `ImportCommitItem`, `ImportCommitPhoto`, `ImportCommitRejection` and `ImportCommitRejected` in
`core/report/importing/commit/ImportCommitPlan.kt`, with `ImportCommitPlanTest`. The plan is pure: no database, file or
network access. `ImportCommitRejection` also declares `IMAGE_MISSING` and `IMAGE_DIGEST_MISMATCH`, which
T3-IMPORT-COMMIT-STAGING raises.

## Why
One of ten cards split from `T3-REPORT-IMPORT-COMMIT` on 2026-12-09 (plan `plans/report-import-commit.md`).
`ImportReviewPreview.isReady` and `ImportMappingReceipt.create` exist, but nothing turns a READY review into the input of
a write.

## Design notes
- The plan builds the receipt itself with `ImportMappingReceipt.create(review, preview)`. That is the receipt check the
  schema card asks COMMIT to make: a caller cannot hand in another receipt. Detached unmodifiable collections keep the
  written selections equal to the receipt.
- The extractor version comes from `manifest.extractorVersion`; the manifest must match `context.manifestDigest`.
- A photo keeps its image part (`manifest.images[source.index].part`); the staging card reads and verifies its bytes.
- Privacy flag: `TENANT_BELONGINGS` is 1, `NO_TENANT_BELONGINGS` is 0. An excluded photo never enters the plan.
- `inspection_item.status` is NOT NULL, so a note on an unrated target has no row to live in; a photo on an unrated
  target would lose its item. Both are refused with a named code (plan, section Risks).
- Reuse the plan test fixtures (`pInput`, `pManifest`, `pItem`, `pBench`, `pWall`, `pId`) from the plan test package.
- New comments and messages are in English.

## Size estimate
Measured revised sketch (scratch folder `sketch/r3`, `wc -l`): `ImportCommitPlan.kt` 51 lines;
`ImportCommitPlanTest.kt` 67 lines with the A5 test. Total 118; budget 150. The card text is registered on base before
the run; its PR summary and evidence sections do not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
```powershell
cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.importing.commit.ImportCommitPlanTest"
```
- Expected exit code: 0
- Assertion: see dod_assert.
