---
id: T2-PHOTO-COMPENSATION-REFERENCES
title: PhotoAssociationRecorder.compensate keeps a newly written photo file while any active photo row names its exact path
status: todo
depends_on: [T2-PHOTO-COMPENSATION-REFERENCES-SQL]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/media/PhotoAssociation.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/PhotoAssociationRecorderTest.kt
  - specs/tasks/T2-PHOTO-COMPENSATION-REFERENCES.md
plan_ref: plans/capture-2.md
diagnosis:
  root_cause: "compensate took the row of the retried photo id as the only reference to the plan path. A reuse row of another photo can name the same path, so the compensation deleted a file that row still names."
  same_class: "T2-PENDING-SHARED-FILE fixed the same own-row check in pending recovery (issue 605). OrphanedAssetCleanup rechecks orphanedAssets before each delete. ImportCommitRecovery.discard deletes only the files of an import without a receipt, which no row names."
requirements:
  - R1. WHEN the recorder compensates a new-asset plan whose path belongs to the target property, and an active photo row names that path, the recorder shall keep the file and report no failed compensation.
  - R2. The recorder shall judge that reference by hasActiveReferenceToRelPath alone, so a retry with another hash, a missing or mismatched own row and a discarded draft cannot hide it.
  - R3. IF the plan path belongs to the target property, the reference query succeeds and no active photo row names the path, THEN the recorder shall discard the file, as on the base.
  - R4. IF the ownership check fails or the reference query throws, THEN the recorder shall not call the discard and shall report a failed compensation, as on the base.
  - R5. IF the discard returns false or throws, THEN the recorder shall report a failed compensation, as on the base.
  - R6. WHEN VerifiedAssetWorkflow runs its record step, the reference check and the discard of the compensation shall run inside its PhotoAssetLock hold, as on the base.
forbid:
  - A change to a frozen path, a new query or a new dependency
  - A change to PhotoAssetLock, VerifiedAssetWorkflow or the photo pipelines of :app
  - A content hash, a photo id or a parent row as proof that a path is or is not referenced
non_goals:
  - "The query and its version review (T2-PHOTO-COMPENSATION-REFERENCES-SQL)"
  - "The retake of T2-CAP2-PHOTO-REPLACE (held). It depends on this card, and this card does not change it."
  - "OrphanedAssetCleanup, pending marker recovery and ImportCommitRecovery.discard, which keep their rules"
acceptance:
  - "A1 [R1][R2] PhotoAssociationRecorderTest - photo b of another room reuses the real file of photo a, and a is soft-deleted. A retry of a's id with another hash keeps the real JPEG byte for byte, before and after b's draft is discarded (dod)."
  - "A2 [R1][R2] PhotoAssociationRecorderTest - a guard rejection keeps a real JPEG that another active photo names, byte for byte. It holds for a photo id with no row and for one whose row names another path (dod)."
  - "A3 [R3] PhotoAssociationRecorderTest - once photo b is soft-deleted too, the retry of A1 removes the file and reports no failed compensation (dod)."
  - "A4 [R4] PhotoAssociationRecorderTest - with the photo table renamed, the reference query fails. Discard is never called, and the suppressed cause names the untracked path (dod)."
  - "A5 [R3][R4][R5][R6] The other tests of PhotoAssociationRecorderTest, PhotoDiscardOwnerTest and VerifiedAssetWorkflowTest pass unchanged in the same Gradle run (dod)."
  - "A6 RED first - with the new tests on the base of this card, the DoD exits 1 on the tests of A1 and A2. Attempt evidence records the exit code and the failing tests."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.media.PhotoAssociationRecorderTest" --tests "nz.myinspection.core.media.PhotoDiscardOwnerTest" --tests "nz.myinspection.core.media.VerifiedAssetWorkflowTest"
dod_exit: 0
dod_assert: PhotoAssociationRecorderTest passes on real SQLite with real files. A compensation keeps a file that any active photo row names, for another hash, a missing or mismatched own row and a discarded draft. It still removes a file that no active row names. PhotoDiscardOwnerTest and VerifiedAssetWorkflowTest pass.
review_gate: codex {verdict:pass}
budget: 175
size_exception: "The owner pre-approved card growth below 200 lines for issue 621 (orchestrator brief, 2026-12-20). The real-JPEG regression cases take about 100 test lines."
hygiene: R4 mutants, each must fail a named test. M1 the reference check is removed (A1, A2). M2 selectActiveAssetIdentitiesByPath replaces the query (A1). M3 the content hash of the plan decides (A1). M4 the compensation always keeps the file (A3, A5). M5 a failed query counts as no reference (A4). M6 the ownership check is removed (A5). Each mutant table has one control, M0, besides the six mutants.
doc_sync: None after merge.
---

# T2-PHOTO-COMPENSATION-REFERENCES

## Deliverable
`PhotoAssociationRecorder.compensate` keeps a newly written photo file while any active photo row names its exact path (issue #621).
Changed: the body and KDoc of `compensate` in `PhotoAssociation.kt`.
Tests: four tests and four helpers in `PhotoAssociationRecorderTest`. Two comments of an existing test now name the queries of `compensate`.

## Why
Issue #621 is a follow-up of #605 (T2-PENDING-SHARED-FILE, a non-goal there).
On c0712da2, `compensate` reads only the row of the retried photo id (`PhotoAssociation.kt:159` and `162`).
Photo b of another room can reuse the file of photo a. After a is soft-deleted, a retry of a's id fails on the primary key.
The compensation then sees a deleted own row and deletes the file that b still names.
The same deletion happens when the own row is missing or names another path.
`orphanedAssets` (`Photo.sq:154`) protects any active row that names the path. The compensation now applies that rule.
With the new tests on c0712da2, the tests of A1 and A2 fail: the files are gone.

## Design notes
- The reference check is `hasActiveReferenceToRelPath`, added by T2-PHOTO-COMPENSATION-REFERENCES-SQL. It reads the exact path, and only the row's own `deleted_at` decides.
- The check covers the base's own-row case: an active own row that names the path is one active row.
- The order stays: the ownership check, then the reference check, then the discard. One try/catch still covers all three.
- `compensate` no longer reads the photo id, so its `photoId` parameter goes. `record` keeps its signature.
- A kept file returns true, since an active row names it. After the last such row is soft-deleted, the path becomes a candidate of `OrphanedAssetCleanup`.
- An ownership failure or a failed reference query calls no discard. A discard that returns false or throws is reported, and its file may already be gone.
- The camera and import ingests call the recorder inside a `PhotoAssetLock` hold (T2-PHOTO-REUSE-CLEANUP-LOCK). So the check and the discard run in that hold.
- No holder changes. Recorder calls outside a hold, as in the tests, take no lock, as on the base.
- A4 renames the photo table. The room and the property still resolve, so only the reference query fails in the compensation.

## Overlap with T2-CAP2-PHOTO-REPLACE (held)
- No shared file. That card allows `PhotoReplace.kt`, `PhotoReplaceTest.kt` and its card file. Its forbid on `PhotoAssociationRecorder` still holds.
- A retake can enter this compensation, and a transaction rollback cannot restore deleted bytes. Codex advised that #621 merge first (advise-owner-4-1).
- The orchestrator adds this card to its `depends_on`. This draft does not edit that card.
- Its open decision on the same-content retake stays open.

## Size estimate
A prototype on c0712da2 plus T2-PHOTO-COMPENSATION-REFERENCES-SQL changes 129 lines: 28 in `PhotoAssociation.kt` (14 added, 14 deleted) and 101 in the test.
The budget counts the added and deleted lines of every file in the card PR, run records included. Its cap is 175.
Section PR summary is written at registration, so the lane adds no PR summary.
The card files of T2-PENDING-SHARED-FILE and T2-PHOTO-REUSE-CLEANUP-LOCK grew 15 and 26 lines in their PRs. The planning estimate is 155 lines.
IF the card PR exceeds 175 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the three classes passes.

## PR summary
### What
`PhotoAssociationRecorder.compensate` keeps a newly written photo file while any active photo row names its exact path. Issue #621.
### Why / Intent
A retry of a photo id could delete a file that a reuse row of another photo still names. The bytes could not come back.
### How / Behaviour
The compensation reads `hasActiveReferenceToRelPath` in place of the retried photo's own row. The ownership check, the error reporting and the lock holders do not change.
### System impact
One private function and its KDoc change. No query, schema, lock or dependency changes.
### Security
Not applicable: no new input, storage or permission.
### Tests and review
Four recorder tests use real files and real JPEG bytes: two reuse retries, a missing or mismatched own row, and a failed reference query. R3 reviews the candidate.
### Risk
Low. A compensation now keeps a file in more cases. Once no active row names it, the path is a candidate of `OrphanedAssetCleanup`.
### Ownership
Media module of core.
### Docs
None.

## Attempt evidence
Run of 2026-12-20 by the orch lane (goal g-20261220074015-4893e4) on base 03f5ff76. Full logs are in the lane folder.

| Item | Proof | Result |
| --- | --- | --- |
| A6 | DoD on RED commit f79f5785, tests only: exit 1, 22 recorder tests, 2 failed (the tests of A1 and A2), file assertions | RED |
| A1 | `a retried photo id keeps the real file that an active reusing photo names, also under a discarded draft` | pass |
| A2 | `a missing or mismatched own row never removes a real file that another active photo names` | pass |
| A3 | `a retried photo id removes the real file once no active photo names it` | pass |
| A4 | `a reference query that fails keeps the file and reports a failed compensation` | pass |
| A5 | GREEN DoD: exit 0; PhotoAssociationRecorderTest 22/22, PhotoDiscardOwnerTest 2/2, VerifiedAssetWorkflowTest 14/14 | pass |

Mutants (hygiene), on PhotoAssociation.kt SHA-256 86f19b9a: M0 control passes. M1 to M6 are killed by the named tests (M1 A1 A2, M2 A1, M3 A1, M4 A3 A5, M5 A4, M6 A5).
