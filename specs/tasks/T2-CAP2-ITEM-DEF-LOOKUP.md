---
id: T2-CAP2-ITEM-DEF-LOOKUP
title: One item definition lookup reads one check_item_def row through a new point query, so a Routine v2 GENERAL save reads 18 rows
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/sqldelight/nz/myinspection/core/db/CheckItemDef.sq
  - android/core/src/main/kotlin/nz/myinspection/core/capture/InspectionRepository.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/PhotoRunSave.kt
  - android/core/src/main/kotlin/nz/myinspection/core/history/ComparePanes.kt
  - android/core/src/test/kotlin/nz/myinspection/core/capture/DefinitionLookupCostTest.kt
  - scripts/_config.ps1
  - specs/tasks/T2-CAP2-ITEM-DEF-LOOKUP.md
plan_ref: plans/capture-2.md
sweep: "git grep of checkItemDefQueries.selectByTemplateVersion( over android main on 5ec6c51d finds seven reads (diagnosis). This card changes the three that #705 names. The FrozenPaths entry android/core/src/main/sqldelight/ is scripts/_config.ps1:63, and step 3 restores it."
diagnosis:
  root_cause: "Three lookups of one item definition list every active check_item_def row of the template version and search the list in Kotlin. CheckItemDef.sq has no query for one definition."
  same_class: "git grep of checkItemDefQueries.selectByTemplateVersion( in android main on 5ec6c51d finds seven reads. activeCheckItemDefs and planRoomInstances use every row they read. setItemStatus, PhotoRunSave and ComparePanes search one stable id, and #705 names them. ensureRoomInstancesForRestoredItem and stableIdIsKnownToAnyTemplate also search one stable id, on the paths of setItemSuppression, which #705 does not name."
requirements:
  - R1. selectActiveByTemplateVersionAndStableId shall return the check_item_def row of the given template version and stable id whose deleted_at is NULL, and no row when none matches.
  - R2. WHEN setItemStatus, PhotoRunSave.save with rate OK on, or ComparePanes.pane needs the definition of one stable id, it shall read that definition with selectActiveByTemplateVersionAndStableId.
  - R3. For an unknown stable id, a suppressed item, a soft-deleted definition and a definition of another template version, the three callers shall give the results and exception types of the base.
  - R4. The candidate shall pass :core:verifyMainMyInspectionDatabaseMigration and check-secrets, and hold scripts/_config.ps1 as blob 46501396168eab5b79eb464a99e9ab88b7aab4fc.
forbid:
  - A change to an existing statement or index of CheckItemDef.sq, to another .sq or .sqm file, or to databases/
  - Disabling or bypassing guard-frozen, or a write to a frozen path outside the procedure of section Frozen-path version review
  - A change to the parameters, writes or failures of setItemStatus, PhotoRunSave.save or ComparePanes.pane
  - A new dependency
non_goals:
  - "Option B of issue #705: one definition read per transaction, passed to an internal overload of setItemStatus"
  - "ensureRoomInstancesForRestoredItem and stableIdIsKnownToAnyTemplate, which search one stable id on the paths of setItemSuppression"
  - "activeCheckItemDefs and planRoomInstances, which use every definition they read; an import reads planRoomInstances in recheckImportContext and createInspection"
  - "The item id map that ImportDraftWriter reads after its setItemStatus calls"
  - "A speed claim on a phone; that needs a measurement on a physical phone with sample count, p50 and p95"
acceptance:
  - "A1 [R1][R2] DefinitionLookupCostTest - on Routine v2, one photo run photo with rate OK reads 2 check_item_def rows, and one compare pane reads 1. A RoomSaver save of all 92 answers reads 92, and a GENERAL resave of 18 reads 18 (dod)."
  - "A2 [R1][R3] DefinitionLookupCostTest - setItemStatus fails with IllegalStateException for a soft-deleted definition, a definition of another version and an unknown stable id. PhotoRunSave fails with NoSuchElementException for a soft-deleted definition, and a pane of an unknown stable id reads NO_MATCH. The active replacement of a soft-deleted definition decides the allowed statuses (dod)."
  - "A3 [R3] InspectionRepositoryTest, RoomLookupCostTest, RoomSaveUseCaseTest, PhotoRunSaveTest, ComparePanesTest and ImportDraftWriterTest pass unchanged in the same Gradle run (dod)."
  - "A4 [R4] In the same Gradle call the migration verification passes; check-secrets then prints check-secrets: PASS, and the node step prints [DOD-PASS] (dod)."
  - "A5 Attempt evidence holds the owner's version review, recorded before step 3, and the five step-3 files that T2-CAP2-REPORT-LIST names (reviewer-verified)."
  - "A6 RED first - with the new test on the base of this card, the DoD exits 1 on the A1 assertion. It reads 184, 92, 8464 and 1656 rows; the exit code and the message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.capture.DefinitionLookupCostTest" --tests "nz.myinspection.core.capture.InspectionRepositoryTest" --tests "nz.myinspection.core.capture.RoomLookupCostTest" --tests "nz.myinspection.core.application.PhotoRunSaveTest" --tests "nz.myinspection.core.application.RoomSaveUseCaseTest" --tests "nz.myinspection.core.history.ComparePanesTest" --tests "nz.myinspection.core.report.importing.commit.ImportDraftWriterTest" :core:verifyMainMyInspectionDatabaseMigration && pwsh -NoProfile -File scripts/check-secrets.ps1 && node -e "const cp=require('child_process'),fs=require('fs'),cr=require('crypto');const F='scripts/_config.ps1',B='46501396168eab5b79eb464a99e9ab88b7aab4fc',S='1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da';const sha=b=>cr.createHash('sha256').update(b).digest('hex');const git=a=>cp.execFileSync('git',a,{encoding:'utf8'}).trim();const fail=m=>{console.log('[DOD-FAIL] '+F+' '+m);process.exit(1)};if(sha(cp.execFileSync('git',['cat-file','blob',B]))!==S)fail('baseline blob has another SHA-256');if(sha(fs.readFileSync(F))!==S)fail('working tree bytes differ from the baseline');if(git(['ls-files','-s','--',F]).split(/\s+/)[1]!==B)fail('index differs from blob '+B);if(git(['rev-parse','HEAD:'+F])!==B)fail('HEAD differs from blob '+B);console.log('[DOD-PASS] '+F+' is blob '+B+' with SHA-256 '+S+' in the working tree, the index and HEAD')"
dod_exit: 0
dod_assert: DefinitionLookupCostTest passes on real SQLite. On Routine v2 a photo run photo reads 2 definition rows, a pane 1, a save of 92 answers 92 and a GENERAL resave 18. Each lookup reads only the active definition of its own version and fails as on the base. The six other classes, the migration verification, check-secrets and the baseline step pass. With the test alone on base it exits 1.
review_gate: codex {verdict:pass}
budget: 120
freeze: true
hygiene: R4 mutants, each must fail a named test - setItemStatus, PhotoRunSave or ComparePanes returns to the full read (A1, three mutants); setItemStatus, PhotoRunSave or ComparePanes takes executeAsOne (A2, three mutants); the query has no active filter (A2); the query ignores the version id (A2); the query returns one row with the soft-deleted definition first (A2). The three query mutants ran on the drafting prototype only (section Prototype mutants); the lane never rewrites CheckItemDef.sq.
doc_sync: None after merge.
---

# T2-CAP2-ITEM-DEF-LOOKUP

## Deliverable
A lookup of one item definition reads one `check_item_def` row, down from 92 on Routine v2.
`CheckItemDef.sq` gains `selectActiveByTemplateVersionAndStableId` on the existing unique partial index.
`setItemStatus`, `PhotoRunSave.rateOkIfUnrated` and `ComparePanes.isPanorama` read the definition with it.
New: `DefinitionLookupCostTest`. This card fixes issue #705 with its option A.
The run uses a query-only exception to the freeze of `android/core/src/main/sqldelight/`. Section Frozen-path version review records it.

## Why
Issue #705: to find one item definition, four call sites read every definition of the template version. Routine v2 has 92.
- `setItemStatus` (`InspectionRepository.kt:250-253` on 5ec6c51d) lists the version and searches it for one stable id.
- `RoomSaveUseCase` calls `setItemStatus` once per answer (`RoomSave.kt:61-63`).
- `ImportDraftWriter` calls it once per item (`ImportDraftWriter.kt:35-37`).
- `PhotoRunSave.rateOkIfUnrated` (`PhotoRunSave.kt:33`) reads the list once before it calls `setItemStatus`.
- `ComparePanes.isPanorama` (`ComparePanes.kt:49-53`) reads the list for each pane.
- `CheckItemDef.sq` has no query for one definition. `idx_check_item_def_active` (line 34) is unique on `(template_version_id, stable_id)` for active rows.

On Routine v2, a GENERAL save of 18 answers reads 1,656 rows, and the 92 `setItemStatus` calls of an import read 8,464. A photo run photo reads 184 rows, and a pane reads 92.
The session that filed the issue timed 18 lookups on a desktop JVM with in-memory SQLite. The full read took 12.3 ms at p50, and the point read 1.0 ms. The figure is a guide only.
Its test and replay script are `_local/deep-review/2026-12-22/DefLookupCostTest.kt` and `Replay-705.ps1`, gitignored.

## Design notes
- The new statement keeps the active filter of `selectByTemplateVersion`, `deleted_at IS NULL`.
- The index allows at most one active row for a version and a stable id. So `executeAsOneOrNull` cannot throw for a second row.
- `EXPLAIN QUERY PLAN` on SQLite 3.50.6 reads `SEARCH check_item_def USING INDEX idx_check_item_def_active (template_version_id=? AND stable_id=?)`.
- `setItemStatus` keeps `checkNotNull` and its message. An unknown stable id still throws `IllegalStateException`.
- `PhotoRunSave` takes `executeAsList().first()`. An unknown stable id still throws `NoSuchElementException`, as `first { }` does on the base.
- `ComparePanes` compares the `photo_rule` of the row, or null, with `ROOM_PANORAMA`. An unknown stable id still reads as not a panorama.
- The 92 `setItemStatus` calls of an import read 92 rows after the change. A RoomSaver save of all 92 answers runs the same calls, and the test counts it.
- An import also reads every definition through `planRoomInstances`, in `recheckImportContext` and `createInspection`. This card does not change those reads.
- The test runs the photo run first. Its refused photo rolls the OK rating back, so the room saves still rate that item.
- The test pane pairs the inspection with itself. The count needs a paired room, not an earlier inspection.
- The test counts the rows of every query whose SQL reads `FROM check_item_def`, through a delegating `SqlDriver`, as `RoomLookupCostTest` of #606 counts.
- That count is the rows returned to Kotlin. It does not measure SQLite scan work or device time.
- The statement goes at the end of the file, after `selectByTemplateVersionIncludingDeleted`. No existing statement changes.

## Frozen-path version review
This card is a query-only version review of `CheckItemDef.sq`. It needs an owner ruling before step 3, recorded here with who, where, when and the owner's words.

Ruling: the owner (Asun28), in Claude Code session 106f40db-33b0-4912-8dd2-c77a3f423e01, on 2026-12-22 at about 17:43Z, answered the question "MyInspection #705: allow a review of the frozen CheckItemDef.sq for one query, or decline" with "1. agree". This grants the query-only version review of this card for the one query `selectActiveByTemplateVersionAndStableId`.
- Request: issue #705, filed by the owner on 2026-12-22, recommends option A.
- The owner's words in the issue: "Add `selectActiveByTemplateVersionAndStableId` to `CheckItemDef.sq`, with the version review that a frozen query file needs".
- A recommendation in an issue is not the ruling. The ruling names who, where and when, as the rulings of T2-CAP2-REPORT-LIST and T2-CAP2-SCHEMA-V7 do.

What the ruling grants:
- The version review this section states, for this run only. The frozen path is unfrozen for the run through steps 1 to 5 of T2-CAP2-REPORT-LIST and restored after it.
- This query and its comment, and nothing else. No table, column, index or existing statement changes. No `.sqm` file or snapshot changes.

How the run uses it:
- The run follows steps 1 to 5 of section "Frozen-path version review" of T2-CAP2-REPORT-LIST. Step 2 saves the script of section Step-3 script of T2-CAP2-SCHEMA-V7.
- Step 3 runs the command of section Step-3 invocation. Its prompt file is the text of section Step-3 prompt: UTF-8 without BOM, LF line ends, one final LF.
- The expected numstat is `7 0` for `CheckItemDef.sq`. Its base blob is its blob on 5ec6c51d.
- If a target holds another blob when the run starts, the implementer stops and the owner amends the card.
- The base of `scripts/_config.ps1` is blob 46501396168eab5b79eb464a99e9ab88b7aab4fc, as on 5ec6c51d. If `origin/master` holds another blob, the implementer stops.
- The test file is in place from step 1. Step 5 writes the three Kotlin hunks and runs the DoD. The lane never writes `CheckItemDef.sq`.
- If the work shows that a DDL change, an index or another query is necessary, the run stops and the implementer asks the owner.

## Frozen text
The version review grants this text and nothing else. The block is the exact text the step-3 session writes, byte for byte, with LF line ends.

`android/core/src/main/sqldelight/nz/myinspection/core/db/CheckItemDef.sq`. Appended after the last statement, `selectByTemplateVersionIncludingDeleted:`:

```sql

-- One active definition of a template version (issue #705): a caller that needs one stable id reads one row.
-- Soft-deleted rows are left out, as in selectByTemplateVersion. idx_check_item_def_active serves the lookup.
selectActiveByTemplateVersionAndStableId:
SELECT *
FROM check_item_def
WHERE template_version_id = :template_version_id AND stable_id = :stable_id AND deleted_at IS NULL;
```

## Step-3 prompt
The prompt file is the text between the line ` ```text ` and the closing fence.

```text
Change one file, android/core/src/main/sqldelight/nz/myinspection/core/db/CheckItemDef.sq, and nothing else. The text below is every line between its "=== begin" and "=== end" marker lines; the marker lines are not part of it. Copy the text byte for byte, with LF line ends.
Use the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/CheckItemDef.sq. After its last line, "ORDER BY sort ASC, id ASC;" of selectByTemplateVersionIncludingDeleted, append these 7 lines. The first of them is an empty line, and the file then ends with one LF:
=== begin CheckItemDef.sq

-- One active definition of a template version (issue #705): a caller that needs one stable id reads one row.
-- Soft-deleted rows are left out, as in selectByTemplateVersion. idx_check_item_def_active serves the lookup.
selectActiveByTemplateVersionAndStableId:
SELECT *
FROM check_item_def
WHERE template_version_id = :template_version_id AND stable_id = :stable_id AND deleted_at IS NULL;
=== end CheckItemDef.sq
Write no other file and run no command. If a hook refuses a Write or an Edit, stop and print the refusal text.
```

## Step-3 invocation
Run from any folder outside the worktree, as one line:

```powershell
pwsh -NoProfile -File <script> -Worktree <card worktree> -LogDir <log directory outside the worktree> -PromptFile <prompt file> -Tools Read,Edit -Targets "android/core/src/main/sqldelight/nz/myinspection/core/db/CheckItemDef.sq=b17d011626abc137da3c145ffebcfad8e039f384:0cbb7ba952469f3d4b95127919991ad925e6cd37:7"
```

## Step-3 trial
Trial of 2026-12-22 in a scratch worktree on 5ec6c51d, with the saved script (SHA-256 c0cc4143...c881) and the prompt above (12 lines, SHA-256 231efffa...a949):
- `claude` 2.1.355 with claude-sonnet-5-6, session ee4fed15-723a-4102-b6ee-889a98971a7c, exited 0 in about 70 s.
- One Edit tool use on `CheckItemDef.sq` returned without error. Two PreToolUse:Edit hooks ran with exit 0 and no output.
- One guard-frozen process of the worktree hook path ran inside the hook window.
- `CheckItemDef.sq` is blob 0cbb7ba952469f3d4b95127919991ad925e6cd37 with numstat `7 0`. No other file under the frozen entry changed.
- The script wrote the baseline back. `stop.txt` lists no stopped and no remaining process.
- `AIDLC_STATE_DIR` named an empty directory, and the hooks wrote nothing there.

## Kept behaviour and its proof
Issue #705 lists the behaviour that must not change. Each item has a test in the DoD:
- Unknown stable id: A2 for the three callers, and RoomSaveUseCaseTest `an invalid second answer is rejected and the first answer is not written`.
- Suppressed item: InspectionRepositoryTest `setItemStatus throws for a stable id currently suppressed for the property`.
- Soft-deleted definition and a definition of another version: A2.
- Photo run rules and rollback: the three tests of PhotoRunSaveTest.
- Panorama and item panes: ComparePanesTest, with `a room photo and a ROOM_PANORAMA item show the first room photo by time then id, not an earlier item photo`.
- Import: ImportDraftWriterTest. The `inspection_item` count of #606: RoomLookupCostTest.

## Shared files
- `InspectionRepository.kt`: one hunk in `setItemStatus`, lines 250-253 on 5ec6c51d. T3-REPORT-IMPORT-COMMIT (todo) lists the file in `allow_paths`.
- `PhotoRunSave.kt` line 33 and `ComparePanes.kt` lines 51-52: fixes 2 and 3 of issue #703 call `ComparePanes.pane` and `PhotoRunSave.save` from new services.
- The hunks of this card change private code only. The signatures that #703 calls do not change, so either order merges.
- `scripts/_config.ps1`: step 3 removes one line and restores it. The candidate holds the base blob. Run one frozen card at a time.
- `CheckItemDef.sq` and `DefinitionLookupCostTest.kt`: no registered card and no open issue draft names them.

## Prototype mutants
A batch of 2026-12-22 on the drafting prototype ran nine mutants and one control, each with `DefinitionLookupCostTest` and `--rerun`.
The files were at these blobs, which the candidate must match: `CheckItemDef.sq` 0cbb7ba952469f3d4b95127919991ad925e6cd37, `InspectionRepository.kt` 0221f02ef0d70b7ab875bc2f2e127ae9aeedc86e, `PhotoRunSave.kt` 784e474478665f50eddd70ac1d0d6c19a03516b2, `ComparePanes.kt` b66ec118dcd9e4b9cc51d896451315053baed454, and the test c4aba430017335b73d3a78851af03dbcf2b8a2c1.
A kill counts only when the run compiled, the report is fresh and the named test failed. The control rewrote the unmutated bytes and passed.

| Id | Mutant | Failed test |
|---|---|---|
| M1 | `setItemStatus` returns to the full read | A1 |
| M2 | `PhotoRunSave` returns to the full read | A1 |
| M3 | `ComparePanes` returns to the full read | A1 |
| M4 | `setItemStatus` takes `executeAsOne` | A2 |
| M5 | `PhotoRunSave` takes `executeAsOne` | A2 |
| M6 | `ComparePanes` takes `executeAsOne` | A2 |
| Q1 | the query has no active filter | A2 |
| Q2 | the query ignores the version id (`OR 1 = 1`) | A2 |
| Q3 | the query returns one row with the soft-deleted definition first | A2 |

All nine were killed. The lane reruns M1 to M6 on the candidate. It does not rerun Q1 to Q3, because each rewrites the frozen `CheckItemDef.sq`.
If the candidate holds another blob of `CheckItemDef.sq`, the Q rows no longer apply, and the lane stops and reports.
If only the test changes, the lane records its new blob in Attempt evidence, and R3 judges whether the Q rows still hold.

## Size estimate
A prototype on 5ec6c51d changes 117 lines: 7 in `CheckItemDef.sq`, 4 in `InspectionRepository.kt`, 2 in `PhotoRunSave.kt`, 4 in `ComparePanes.kt` and 100 in the new test.
The owner limit of issue #705 is 120 added plus deleted lines by `git diff --numstat`, tests and accompanying files included. The card file does not count.
The budget is that limit. The version review adds no file outside the card: the five step-3 files go into Attempt evidence.
IF the card PR exceeds 120 added plus deleted lines outside the card file, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: every test of the seven classes passes, the migration verification passes, check-secrets prints `check-secrets: PASS`, and the node step prints `[DOD-PASS]`.

## Attempt evidence
Run of 2026-12-22 by the orch lane (session 03bae268, goal g-20261222201726-494541), on base 9531625d:
- Version review, recorded before step 3: the owner (Asun28), in Claude Code session 106f40db-33b0-4912-8dd2-c77a3f423e01, on 2026-12-22 at about 17:43Z, answered "MyInspection #705: allow a review of the frozen CheckItemDef.sq for one query, or decline" with "1. agree". It grants the one query `selectActiveByTemplateVersionAndStableId`. The Ruling line of section Frozen-path version review was on base 9531625d.
- Target check on 9531625d: `CheckItemDef.sq` is blob b17d0116, its blob on 5ec6c51d. `scripts/_config.ps1` is blob 46501396.

| Step | Result |
| --- | --- |
| RED (A6), the test alone on base at 7c45f1c5 | DoD exit 1 in 20 s, 87 tests, 1 failed: `GENERAL answers, then check_item_def rows read by a photo run photo, a pane, a save of all 92 answers and a GENERAL resave expected [[18, 2, 1, 92, 18]] but found [[18, 184, 92, 8464, 1656]]` |
| Step 2, script of section Step-3 script of T2-CAP2-SCHEMA-V7 | SHA-256 c0cc41433fd6b01644d2d302f3f38a26eb525eedbb5f781a6edc8f12b845c881 |
| Step 2, prompt of section Step-3 prompt | SHA-256 231efffa08872b5744c5f6e904b63fc3577ccd0857aa56e2011d39e89c5ba949 |
| Step 3, command of section Step-3 invocation | exit 0; claude 2.1.355, claude-sonnet-5-6, session 1ec4297e-74a9-402d-b56d-c9d2e02e8aa7; `CheckItemDef.sq` is blob 0cbb7ba9, numstat `7 0` |
| Restore check after step 3 | `scripts/_config.ps1` SHA-256 1159885c...d9da, no `git diff` |
| GREEN DoD on e26ba085 | exit 0 in 26 s: `check-secrets: PASS`, `[DOD-PASS]`. Gradle restored the test results from its build cache |
| Fresh run on e26ba085, the seven classes with `--rerun` | exit 0: 87 tests, 0 failed, 0 skipped (2, 67, 1, 3, 6, 4 and 4) |

| Item | Proof | Result |
| --- | --- | --- |
| A1 | DefinitionLookupCostTest `on Routine v2 a photo run photo reads 2 definition rows, a pane 1, a save of all 92 answers 92 and a GENERAL resave 18` | pass |
| A2 | DefinitionLookupCostTest `each lookup finds only the active definition of the inspection's own template version and fails as on the base` | pass |
| A3 | the fresh run row: InspectionRepositoryTest 67, RoomLookupCostTest 1, PhotoRunSaveTest 3, RoomSaveUseCaseTest 6, ComparePanesTest 4, ImportDraftWriterTest 4; no file of these tests changes | pass |
| A4 | the GREEN DoD row; its Gradle call runs `:core:verifyMainMyInspectionDatabaseMigration` | pass |
| A5 | the version review above, committed at 003a140c before step 3, and the five step-3 files below | recorded |
| A6 | the RED row | exit 1 |
| Size | 112 added and 5 deleted lines outside this card file, 117 of 120 | pass |

Mutants and guard sweep on e26ba085, each alone with `DefinitionLookupCostTest` and `--rerun`, each restored by SHA-256. The control M0 passed.

| Mutant | Failing test |
| --- | --- |
| M1 `setItemStatus` returns to the full read | A1 |
| M2 `PhotoRunSave` returns to the full read | A1 |
| M3 `ComparePanes` returns to the full read | A1 |
| M4 `setItemStatus` takes `executeAsOne` | A2 |
| M5 `PhotoRunSave` takes `executeAsOne` | A2 |
| M6 `ComparePanes` takes `executeAsOne` | A2 |

Q1 to Q3 loosen the three filters of the query. They ran on the drafting prototype only, and all five source and test blobs of this candidate equal the blobs of section Prototype mutants.

The five step-3 files, verbatim:

`config-removed.txt`:
```text
2026-12-22T20:19:05.1911642Z
diff --git a/scripts/_config.ps1 b/scripts/_config.ps1
index 46501396..2054f13e 100644
--- a/scripts/_config.ps1
+++ b/scripts/_config.ps1
@@ -60,7 +60,6 @@ $script:ScaffoldConfig = @{
   FrozenPaths = @(
     'android/core/src/main/kotlin/nz/myinspection/core/backup/format/',
     'android/core/src/test/kotlin/nz/myinspection/core/backup/format/',
-    'android/core/src/main/sqldelight/',
     'android/core/src/main/kotlin/nz/myinspection/core/canon/',
     'android/core/src/test/kotlin/nz/myinspection/core/canon/',
     'android/core/src/main/kotlin/nz/myinspection/core/template/Template\.kt'
```

`stop.txt`:
```text
2026-12-22T20:19:26.8789045Z
tree=27676,19896,33512,6892,29740,23744,34464,5700,26048,21848,22044,23028,30312,3716,17108,34068,32668,23604,4100,25572,28524,31136,12168,31276,10196,11372,24176,5480,35596,7192,29880,33688,5048,13316,6848,31828,31672,29260,34576,22164,7780,2256,19000,7376,24120,5400,4828,20920,6776,23520,30020,12092,30356,32300,19936,31316,9900,29204,35704,2016,35452,2408,26636,32348,2600,25648,22492,28596,32336,31152,22088,1992,34496,34944,9080,4548,3732,8088,8284,33300,27780,23248,28260
stopped=
kill_error=
left=
```

`config-restored.txt`:
```text
2026-12-22T20:19:27.3606407Z
sha256=1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da
```

`run.json`:
```text
{
  "tools": "Read,Edit",
  "session_id": "1ec4297e-74a9-402d-b56d-c9d2e02e8aa7",
  "timeout_sec": 900,
  "claude": "C:\\Users\\Admin\\.local\\bin\\claude.exe",
  "prompt": "Change one file, android/core/src/main/sqldelight/nz/myinspection/core/db/CheckItemDef.sq, and nothing else. The text below is every line between its \"=== begin\" and \"=== end\" marker lines; the marker lines are not part of it. Copy the text byte for byte, with LF line ends.\nUse the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/CheckItemDef.sq. After its last line, \"ORDER BY sort ASC, id ASC;\" of selectByTemplateVersionIncludingDeleted, append these 7 lines. The first of them is an empty line, and the file then ends with one LF:\n=== begin CheckItemDef.sq\n\n-- One active definition of a template version (issue #705): a caller that needs one stable id reads one row.\n-- Soft-deleted rows are left out, as in selectByTemplateVersion. idx_check_item_def_active serves the lookup.\nselectActiveByTemplateVersionAndStableId:\nSELECT *\nFROM check_item_def\nWHERE template_version_id = :template_version_id AND stable_id = :stable_id AND deleted_at IS NULL;\n=== end CheckItemDef.sq\nWrite no other file and run no command. If a hook refuses a Write or an Edit, stop and print the refusal text.\n",
  "cwd": "D:\\wt\\MyInspection\\T2-CAP2-ITEM-DEF-LOOKUP",
  "targets": "android/core/src/main/sqldelight/nz/myinspection/core/db/CheckItemDef.sq=b17d011626abc137da3c145ffebcfad8e039f384:0cbb7ba952469f3d4b95127919991ad925e6cd37:7",
  "started_utc": "2026-12-22T20:19:05.2994370Z",
  "pid": 27676
}
```

`evidence.txt`:
```text
claude_exit=0
claude_code_version=2.1.355
init_cwd=D:\wt\MyInspection\T2-CAP2-ITEM-DEF-LOOKUP
init_session=1ec4297e-74a9-402d-b56d-c9d2e02e8aa7
init_model=claude-sonnet-5-6
init_tools=Edit,Read
tool_use Edit id=toolu_01LeHAETo5GjVsom7fa1vdXU path=D:\wt\MyInspection\T2-CAP2-ITEM-DEF-LOOKUP\android\core\src\main\sqldelight\nz\myinspection\core\db\CheckItemDef.sq
tool_result id=toolu_01LeHAETo5GjVsom7fa1vdXU error=
target android/core/src/main/sqldelight/nz/myinspection/core/db/CheckItemDef.sq tool_uses=1 blob=0cbb7ba952469f3d4b95127919991ad925e6cd37 expected=0cbb7ba952469f3d4b95127919991ad925e6cd37 numstat=7 0 expected_numstat=7 0
frozen_strays=
hook hook_started PreToolUse:Edit id=6c09f771-bc64-4741-9d09-4d394f5afa39 exit= outcome= output= at=12/22/2026 20:19:19
hook hook_started PreToolUse:Edit id=4adaa054-6ebf-484f-9642-67c48383f533 exit= outcome= output= at=12/22/2026 20:19:19
hook hook_response PreToolUse:Edit id=4adaa054-6ebf-484f-9642-67c48383f533 exit=0 outcome=success output= at=12/22/2026 20:19:19
hook hook_response PreToolUse:Edit id=6c09f771-bc64-4741-9d09-4d394f5afa39 exit=0 outcome=success output= at=12/22/2026 20:19:20
guard_process pid=20920 name=pwsh.exe created=2026-12-22T20:19:19.4212380Z command="C:\Program Files\PowerShell\7\pwsh.exe" -NoProfile -ExecutionPolicy Bypass -File D:/wt/MyInspection/T2-CAP2-ITEM-DEF-LOOKUP/.claude/hooks/guard-frozen.ps1
```

## PR summary
### What
A lookup of one item definition reads one `check_item_def` row. On Routine v2 it read 92 rows before. Issue #705.
### Why / Intent
Three callers read every definition of the template version to find one. A GENERAL save of 18 answers read 1,656 rows.
### How / Behaviour
`CheckItemDef.sq` gains `selectActiveByTemplateVersionAndStableId`. `setItemStatus`, `PhotoRunSave` and `ComparePanes` use it. Their results and exception types stay the same.
### System impact
One new read-only query on an existing index. No table, column, index, migration or existing statement changes.
### Security
Not applicable: the change adds no input from outside the app. The query binds its parameters.
### Tests and review
`DefinitionLookupCostTest` counts the rows and checks the failures on real SQLite. Six existing test classes pass unchanged. No test measured time on a phone.
### Risk
Low. The owner granted a version review for this one query in a frozen file. A separate `claude -p` session wrote it with guard-frozen active.
### Ownership
Card T2-CAP2-ITEM-DEF-LOOKUP, plan `plans/capture-2.md`.
### Docs
None.
