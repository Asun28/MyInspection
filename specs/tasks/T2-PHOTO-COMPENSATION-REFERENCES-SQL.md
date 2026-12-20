---
id: T2-PHOTO-COMPENSATION-REFERENCES-SQL
title: Photo.sq gains hasActiveReferenceToRelPath, which reads true while an active photo row names an exact path
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq
  - android/core/src/test/kotlin/nz/myinspection/core/db/PhotoReferenceQueryTest.kt
  - scripts/_config.ps1
  - specs/tasks/T2-PHOTO-COMPENSATION-REFERENCES-SQL.md
plan_ref: plans/capture-2.md
requirements:
  - R1. hasActiveReferenceToRelPath shall return true when a photo row whose deleted_at is NULL has a rel_path equal to the argument, and false otherwise.
  - R2. hasActiveReferenceToRelPath shall read no room, inspection, content hash or photo id, so a photo of a deleted room, a discarded draft or a finalized inspection counts.
  - R3. The candidate shall pass :core:verifyMainMyInspectionDatabaseMigration and check-secrets, and hold scripts/_config.ps1 as blob 46501396168eab5b79eb464a99e9ab88b7aab4fc.
forbid:
  - A change to an existing statement of Photo.sq, to another .sq or .sqm file, or to databases/
  - Disabling or bypassing guard-frozen, or a write to a frozen path outside the procedure of section Frozen-path version review
non_goals:
  - "The caller: PhotoAssociationRecorder.compensate reads the query in T2-PHOTO-COMPENSATION-REFERENCES"
  - "orphanedAssets, selectActiveAssetIdentitiesByPath and pending marker recovery, which keep their rules"
acceptance:
  - "A1 [R1] PhotoReferenceQueryTest - two active photos with different hashes name one path. The path reads true, and a prefix of it and an unknown path read false. It reads true after one photo is soft-deleted and false after both (dod)."
  - "A2 [R2] PhotoReferenceQueryTest - the path of a photo stays true under a discarded draft, a deleted room and a finalized inspection (dod)."
  - "A3 [R3] The migration verification, check-secrets and the node baseline step pass in the same DoD (dod)."
  - "A4 Attempt evidence holds the owner's version review, recorded before step 3, and the five step-3 files that T2-CAP2-REPORT-LIST names (reviewer-verified)."
  - "A5 RED first - with the new test on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.db.PhotoReferenceQueryTest" :core:verifyMainMyInspectionDatabaseMigration && pwsh -NoProfile -File scripts/check-secrets.ps1 && node -e "const cp=require('child_process'),fs=require('fs'),cr=require('crypto');const F='scripts/_config.ps1',B='46501396168eab5b79eb464a99e9ab88b7aab4fc',S='1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da';const sha=b=>cr.createHash('sha256').update(b).digest('hex');const git=a=>cp.execFileSync('git',a,{encoding:'utf8'}).trim();const fail=m=>{console.log('[DOD-FAIL] '+F+' '+m);process.exit(1)};if(sha(cp.execFileSync('git',['cat-file','blob',B]))!==S)fail('baseline blob has another SHA-256');if(sha(fs.readFileSync(F))!==S)fail('working tree bytes differ from the baseline');if(git(['ls-files','-s','--',F]).split(/\s+/)[1]!==B)fail('index differs from blob '+B);if(git(['rev-parse','HEAD:'+F])!==B)fail('HEAD differs from blob '+B);console.log('[DOD-PASS] '+F+' is blob '+B+' with SHA-256 '+S+' in the working tree, the index and HEAD')"
dod_exit: 0
dod_assert: PhotoReferenceQueryTest passes on real SQLite - the query reads true exactly while an active photo row names the exact path, whatever its room, inspection or hash. The migration verification, check-secrets and the baseline step pass. With the test alone on base it exits 1.
review_gate: codex {verdict:pass}
budget: 199
size_exception: "The owner pre-approved card growth below 200 lines for issue 621 (orchestrator brief, 2026-12-20). The five step-3 files of the frozen-path procedure take about 67 lines."
freeze: true
hygiene: R4 mutants, each must fail a named test - the query ignores deleted_at (A1); the query matches a path prefix (A1); the query needs an active room and inspection (A2); the query needs an inspection that is not finalized (A2)
doc_sync: None after merge.
---

# T2-PHOTO-COMPENSATION-REFERENCES-SQL

## Deliverable
`Photo.sq` gains `hasActiveReferenceToRelPath`, which reads true while an active photo row names an exact path (issue #621).
New: `PhotoReferenceQueryTest`.
The run uses a query-only exception to the freeze of `android/core/src/main/sqldelight/`. Section Frozen-path version review records it.

## Why
Issue #621: `PhotoAssociationRecorder.compensate` judges a path by the row of the retried photo id alone (`PhotoAssociation.kt:159-162` on c0712da2).
A reuse row of another photo can name the same path. A retry can then delete a file that this row still names.
`orphanedAssets` (`Photo.sq:154`) keeps such a path, but it lists only the paths of soft-deleted rows.
No query answers whether any active row names an exact path:
- `selectById` reads one photo id, and `selectActiveAssetsByPropertyAndContentHash` keys on a hash.
- `selectActiveAssetIdentitiesByPath` (`MediaArchive.sq:191`) skips a photo of a deleted room or inspection.
T2-PHOTO-COMPENSATION-REFERENCES then reads the new query in the compensation.

## Design notes
- The statement is `SELECT EXISTS (...)`. SQLDelight 2.3.2 generates `hasActiveReferenceToRelPath(rel_path: String): Query<Boolean>`.
- The row's own `deleted_at` is the only liveness condition. It is the rule of `orphanedAssets` and of T2-PENDING-SHARED-FILE.
- A photo of a discarded draft stays active through the Undo window, so its file stays.
- `idx_photo_active_rel_path` serves the lookup. `EXPLAIN QUERY PLAN` on SQLite 3.50.4 reads `SEARCH photo USING INDEX idx_photo_active_rel_path (rel_path=?)`.
- The statement goes at the end of the file, after `orphanedAssets`. No existing statement changes.

## Frozen-path version review
This card is a query-only version review of `Photo.sq`. It needs an owner ruling before the run, recorded here with who, where, when and the owner's words.

Ruling:
- Who and where: the owner, in the orchestrator session of 2026-12-20 for the issues of `_local/orch-2026-12-19/issues-owner-4.md`.
- When: 2026-12-20, about 02:55 (UTC).
- The owner's words: "ask codex for advise".
- The owner delegated the exception choice to Codex's advice in the session of 2026-12-20, and Codex advised granting it query-only (advise-owner-4-1).
- The advice is section "#621" of `_local/orch-2026-12-19/advise-owner-4-1.answer.txt`, written on c0712da2.
- What it grants: the version review this section states, for this run only. The frozen path is unfrozen for the run through steps 1 to 5 of T2-CAP2-REPORT-LIST and restored after it.
- The ruling grants this query and its comment, and nothing else. No table, column, index or existing statement changes. No `.sqm` file or snapshot changes.
- The run follows steps 1 to 5 of section "Frozen-path version review" of T2-CAP2-REPORT-LIST. Step 2 saves the script of section Step-3 script of T2-CAP2-SCHEMA-V7.
- Step 3 runs the command of section Step-3 invocation. Its prompt file is the text of section Step-3 prompt: UTF-8 without BOM, LF line ends, one final LF.
- The expected numstat is `8 0` for `Photo.sq`. The base blob of `Photo.sq` is its blob on c0712da2. If a target holds another blob when the run starts, the implementer stops and the owner amends the card.
- The test file is in place from step 1. Step 5 writes no file and runs the DoD.
- If the work shows that a DDL change or another query is necessary, the run stops and the implementer asks the owner.

## Frozen text
The version review grants this text and nothing else. The block is the exact text the step-3 session writes, byte for byte, with LF line ends.

`android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq`. Appended after the last statement, `orphanedAssets:`:

```sql

-- Exact-path reference check of PhotoAssociationRecorder.compensate (issue #621): true if an active row names the path.
-- Only the row's own deleted_at decides liveness, as in orphanedAssets: a photo of a deleted room or a discarded draft
-- still keeps its file. No hash, photo id or parent row is read. idx_photo_active_rel_path serves the lookup.
hasActiveReferenceToRelPath:
SELECT EXISTS (
  SELECT 1 FROM photo WHERE rel_path = :rel_path AND deleted_at IS NULL
);
```

## Step-3 prompt
The prompt file is the text between the line ` ```text ` and the closing fence.

```text
Change one file, android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq, and nothing else. The text below is every line between its "=== begin" and "=== end" marker lines; the marker lines are not part of it. Copy the text byte for byte, with LF line ends.
Use the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq. After its last line, "  );" of orphanedAssets, append these 8 lines. The first of them is an empty line, and the file then ends with one LF:
=== begin Photo.sq

-- Exact-path reference check of PhotoAssociationRecorder.compensate (issue #621): true if an active row names the path.
-- Only the row's own deleted_at decides liveness, as in orphanedAssets: a photo of a deleted room or a discarded draft
-- still keeps its file. No hash, photo id or parent row is read. idx_photo_active_rel_path serves the lookup.
hasActiveReferenceToRelPath:
SELECT EXISTS (
  SELECT 1 FROM photo WHERE rel_path = :rel_path AND deleted_at IS NULL
);
=== end Photo.sq
Write no other file and run no command. If a hook refuses a Write or an Edit, stop and print the refusal text.
```

## Step-3 invocation
Run from any folder outside the worktree, as one line:

```powershell
pwsh -NoProfile -File <script> -Worktree <card worktree> -LogDir <log directory outside the worktree> -PromptFile <prompt file> -Tools Read,Edit -Targets "android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq=8dc3dddcf3ea6ecd3884868b8d6e329adab92c92:98b5edf283d9aef74d5c6cc84a6ecdc62f296cbb:8"
```

## Step-3 trial
Trial of 2026-12-20 in a scratch worktree on c0712da2, with the saved script (SHA-256 c0cc4143...c881) and the prompt above (13 lines, SHA-256 7ca4f6af...c55a):
- `claude` 2.1.353 with claude-sonnet-5-5, session 2ab41d0f-cb2a-4e1b-8e90-ffccfabd2e15, exited 0 in 26 s.
- One Edit tool use on `Photo.sq` returned without error. Two PreToolUse:Edit hooks ran with exit 0 and no output.
- One guard-frozen process of the worktree hook path ran inside the hook window.
- `Photo.sq` is blob 98b5edf283d9aef74d5c6cc84a6ecdc62f296cbb with numstat `8 0`. No other file under the frozen entry changed.
- The script wrote the baseline back. `stop.txt` lists no stopped and no remaining process.
- `AIDLC_STATE_DIR` named an empty directory, and the hooks wrote nothing there.

## Size estimate
A prototype on c0712da2 changes 71 lines: 8 in `Photo.sq` and 63 in the new test.
The five step-3 files of the trial have 47 lines. Verbatim with headings and fences, they take about 67 lines of Attempt evidence.
The RED, step and GREEN rows and the mutant table take about 25 more. The planning estimate of the card PR is 165 lines.
The budget counts the added and deleted lines of every file in the card PR, run records included. Its cap is 199.
The owner pre-approved growth below 200 lines. Section PR summary is written at registration, so the lane adds no PR summary.
IF the card PR exceeds 199 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: every test of `PhotoReferenceQueryTest` passes, the migration verification passes, check-secrets prints `check-secrets: PASS`, and the node step prints `[DOD-PASS]`.

## PR summary
### What
`Photo.sq` gains `hasActiveReferenceToRelPath`, which reads true while an active photo row names an exact path. Issue #621.
### Why / Intent
`PhotoAssociationRecorder.compensate` needs a reference check that does not depend on the retried photo's own row. No existing query gives it.
### How / Behaviour
One `SELECT EXISTS` statement at the end of `Photo.sq`. Only the row's own `deleted_at` decides, as in `orphanedAssets`.
### System impact
One new read-only query with no caller yet; T2-PHOTO-COMPENSATION-REFERENCES adds the caller. No table, column, index, migration or existing statement changes.
### Security
Not applicable: no new input from outside the app.
### Tests and review
`PhotoReferenceQueryTest` has 2 tests on real SQLite. A separate `claude -p` session wrote `Photo.sq` under the version review. `scripts/_config.ps1` is unchanged.
### Risk
Low. One read-only query on a frozen file, under a version review.
### Ownership
Card T2-PHOTO-COMPENSATION-REFERENCES-SQL, plan `plans/capture-2.md`.
### Docs
None.
