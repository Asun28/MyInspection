---
id: T2-CAP2-ITEM-PHOTO-SQL
title: Photo.sq gains insertItemPhoto, which stores an item photo by stable id before a rating, and linkPendingItemPhotos
status: todo
depends_on: [T2-CAP2-SCHEMA-V7]
parallelizable_with: [T2-CAP2-COMPARE-EARLIER, T2-CAP2-DEFAULTS-STORE, T2-CAP2-POLICY-STORE, T2-CAP2-COMPARE-PANES]
allow_paths:
  - android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq
  - android/core/src/test/kotlin/nz/myinspection/core/db/ItemPhotoQueriesTest.kt
  - scripts/_config.ps1
  - specs/tasks/T2-CAP2-ITEM-PHOTO-SQL.md
plan_ref: plans/capture-2.md
requirements:
  - R1. insertItemPhoto shall write a photo row with item_stable_id set only when the room instance is active in a DRAFT that is neither finalized nor deleted.
  - R2. insertItemPhoto shall also require that the stable id is an active item of the room's template room, is not ROOM_PANORAMA and is not suppressed for the property.
  - R3. insertItemPhoto shall set inspection_item_id to the active item row of that room and stable id when one exists, and to NULL otherwise.
  - R4. linkPendingItemPhotos shall set the given item row on each active photo of the same room instance and stable id whose inspection_item_id is NULL, and only while the inspection is not finalized.
  - R5. The candidate shall pass :core:verifyMainMyInspectionDatabaseMigration and check-secrets, and hold scripts/_config.ps1 as blob 46501396168eab5b79eb464a99e9ab88b7aab4fc.
forbid:
  - A change to an existing statement of Photo.sq, to another .sq or .sqm file, or to databases/
  - Disabling or bypassing guard-frozen, or a write to a frozen path outside the procedure of section Frozen-path version review
non_goals:
  - "The Kotlin caller: the recorder target by stable id and the link at the first rating (T2-CAP2-ITEM-PHOTO)"
  - "A pending photo of an item that is suppressed after the photo was taken; it stays pending (plan, open item 6)"
acceptance:
  - "A1 [R1][R3] ItemPhotoQueriesTest - a bedroom photo of BED-WALL-01 before any rating is stored with item_stable_id BED-WALL-01 and no item row (dod)."
  - "A2 [R1][R2] ItemPhotoQueriesTest - the insert writes 0 rows for an item of another room, an unknown item, a ROOM_PANORAMA item, a suppressed item, a deleted room, a deleted inspection and a finalized inspection (dod)."
  - "A3 [R3] ItemPhotoQueriesTest - a photo of an item that already has a row takes that row at once (dod)."
  - "A4 [R4] ItemPhotoQueriesTest - linking a new KIT-BENCH-01 row links the pending KIT-BENCH-01 photo and leaves the pending KIT-SINK-01 photo of the same room. A BED-WALL-01 row of one bedroom links the photo of that bedroom and leaves the photo of the second bedroom (dod)."
  - "A5 [R4] ItemPhotoQueriesTest - after finalize the link writes 0 rows (dod)."
  - "A6 [R5] The migration verification, check-secrets and the node baseline step pass in the same DoD (dod)."
  - "A7 Attempt evidence holds the owner's version review, recorded before step 3, and the five step-3 files that T2-CAP2-REPORT-LIST names (reviewer-verified)."
  - "A8 RED first - with the new test on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.db.ItemPhotoQueriesTest" :core:verifyMainMyInspectionDatabaseMigration && pwsh -NoProfile -File scripts/check-secrets.ps1 && node -e "const cp=require('child_process'),fs=require('fs'),cr=require('crypto');const F='scripts/_config.ps1',B='46501396168eab5b79eb464a99e9ab88b7aab4fc',S='1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da';const sha=b=>cr.createHash('sha256').update(b).digest('hex');const git=a=>cp.execFileSync('git',a,{encoding:'utf8'}).trim();const fail=m=>{console.log('[DOD-FAIL] '+F+' '+m);process.exit(1)};if(sha(cp.execFileSync('git',['cat-file','blob',B]))!==S)fail('baseline blob has another SHA-256');if(sha(fs.readFileSync(F))!==S)fail('working tree bytes differ from the baseline');if(git(['ls-files','-s','--',F]).split(/\s+/)[1]!==B)fail('index differs from blob '+B);if(git(['rev-parse','HEAD:'+F])!==B)fail('HEAD differs from blob '+B);console.log('[DOD-PASS] '+F+' is blob '+B+' with SHA-256 '+S+' in the working tree, the index and HEAD')"
dod_exit: 0
dod_assert: ItemPhotoQueriesTest passes on real SQLite - an item photo is stored by stable id before a rating under its seven guards, takes an existing item row, and the link sets a new item row on the pending photos of its room instance and stable id until finalize. The migration verification, check-secrets and the baseline step pass. With the test alone on base it exits 1.
review_gate: codex {verdict:pass}
budget: 150
freeze: true
hygiene: R4 mutants, each must fail a named test - another room (A2); a ROOM_PANORAMA item (A2); a suppressed item (A2); a finalized inspection (A2); a deleted room (A2); a deleted inspection (A2); the existing item row is not taken (A3); the link ignores the stable id (A4); the link ignores the room instance (A4); the link ignores finalize (A5)
doc_sync: None after merge.
---

# T2-CAP2-ITEM-PHOTO-SQL

## Deliverable
`Photo.sq` gains `insertItemPhoto`, which stores an item photo by stable id before a rating, and `linkPendingItemPhotos`.
New: `ItemPhotoQueriesTest`.

## Why
The photo run of `context/DESIGN.md` attaches a photo to an unrated item, and the item card offers its photo tile before a rating.
`inspection_item.status` is NOT NULL, so an item has no row before its first rating.
The page contract requires durable attachment by inspection, room instance and stable item ID, with no invented rating and no change into room evidence.

## Design notes
- `insertItemPhoto` is `INSERT ... SELECT ... FROM room_instance JOIN inspection`. Its guards: the room is active, the inspection is neither finalized nor deleted, the stable id is an active `check_item_def` of the inspection's template version for the room's key, it is not `ROOM_PANORAMA`, and no active override suppresses it.
- A `ROOM_PANORAMA` item takes the room photo, so the existing `insert` covers it.
- `linkPendingItemPhotos(inspection_item_id, updated_at)` matches pending photos by the item row's room instance and stable id, so a repeatable room links only its own photos. T2-CAP2-ITEM-PHOTO calls it right after `setItemStatus` creates the row.
- Both queries return the row count, as the existing photo queries do; a refused guard is 0 rows.

## Frozen-path version review
This card is a query-only version review of `Photo.sq`. It needs an owner ruling before the run, recorded here with who, where, when and the owner's words.

Ruling:
- Who and where: the owner, in orchestrator session 462b5ede.
- When: 2026-12-14 (UTC).
- The owner's words: the AskUserQuestion answer "Grant all three (Recommended)", for T2-CAP2-SCHEMA-V7, T2-CAP2-ITEM-PHOTO-SQL and T2-CAP2-DRAFT-DISCARD-SQL.
- What it grants: the version review this section states, for this run only. The frozen path is unfrozen for the run through steps 1 to 5 of T2-CAP2-REPORT-LIST and restored after it.
- The ruling grants these two queries and their comments, and nothing else. No table, column, index or existing statement changes. No `.sqm` file or snapshot changes.
- The run follows steps 1 to 5 of section "Frozen-path version review" of T2-CAP2-REPORT-LIST. Step 2 saves the script of section Step-3 script of T2-CAP2-SCHEMA-V7.
- Step 3 runs the command of section Step-3 invocation. Its prompt file is the text of section Step-3 prompt: UTF-8 without BOM, LF line ends, one final LF.
- The expected numstat is `28 0` for `Photo.sq`. The base blob of `Photo.sq` is the blob that step 3 of T2-CAP2-SCHEMA-V7 writes. If a target holds another blob when the run starts, the implementer stops and the owner amends the card.

## Frozen text
The version review grants this text and nothing else. Each block is the exact text the step-3 session writes, byte for byte, with LF line ends.

`android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq`. Inserted after the statement `insert:` and its blank line, before `selectById:`:

```sql
-- An item photo by room instance and stable item id (plans/capture-2.md, wave 3). It needs no rating:
-- inspection_item_id is the active item of that room and stable id, or NULL until setItemStatus creates it.
-- The row is never a room photo, because item_stable_id is set. The stable id must be an item of the room's
-- template room, not a ROOM_PANORAMA item (its photo is the room photo), not suppressed for the property,
-- in an active DRAFT inspection.
insertItemPhoto:
INSERT INTO photo (id, inspection_item_id, room_instance_id, item_stable_id, rel_path, content_hash, exif_time_ms, source, privacy_flag, created_at, updated_at)
SELECT :id,
  (SELECT ii.id FROM inspection_item ii WHERE ii.room_instance_id = ri.id AND ii.stable_id = :item_stable_id AND ii.deleted_at IS NULL),
  ri.id, :item_stable_id, :rel_path, :content_hash, :exif_time_ms, :source, :privacy_flag, :created_at, :updated_at
FROM room_instance ri
JOIN inspection i ON i.id = ri.inspection_id
WHERE ri.id = :room_instance_id AND ri.deleted_at IS NULL AND i.finalized_at IS NULL AND i.deleted_at IS NULL
  AND EXISTS (SELECT 1 FROM check_item_def d WHERE d.template_version_id = i.template_version_id
    AND d.stable_id = :item_stable_id AND d.room = ri.room_key AND d.deleted_at IS NULL
    AND (d.photo_rule IS NULL OR d.photo_rule <> 'ROOM_PANORAMA'))
  AND NOT EXISTS (SELECT 1 FROM property_item_override o WHERE o.property_id = i.property_id
    AND o.stable_id = :item_stable_id AND o.suppressed = 1 AND o.deleted_at IS NULL);

-- Links the item photos of a stable id that were saved before the item had a row to that new row.
linkPendingItemPhotos:
UPDATE photo
SET inspection_item_id = :inspection_item_id, updated_at = :updated_at
WHERE inspection_item_id IS NULL AND deleted_at IS NULL
  AND EXISTS (SELECT 1 FROM inspection_item ii JOIN inspection i ON i.id = ii.inspection_id
    WHERE ii.id = :inspection_item_id AND ii.room_instance_id = photo.room_instance_id
      AND ii.stable_id = photo.item_stable_id AND ii.deleted_at IS NULL AND i.finalized_at IS NULL);

```

## Step-3 prompt
The prompt file is the text between the line ` ```text ` and the closing fence.

```text
Change one file, android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq, and nothing else. Each text below is every line between its "=== begin" and "=== end" marker lines; the marker lines are not part of it. Copy each text byte for byte, with LF line ends.
Use the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq. Directly before the line "selectById:", insert these 28 lines. The last of them is an empty line, so one empty line still comes before "selectById:":
=== begin Photo.sq
-- An item photo by room instance and stable item id (plans/capture-2.md, wave 3). It needs no rating:
-- inspection_item_id is the active item of that room and stable id, or NULL until setItemStatus creates it.
-- The row is never a room photo, because item_stable_id is set. The stable id must be an item of the room's
-- template room, not a ROOM_PANORAMA item (its photo is the room photo), not suppressed for the property,
-- in an active DRAFT inspection.
insertItemPhoto:
INSERT INTO photo (id, inspection_item_id, room_instance_id, item_stable_id, rel_path, content_hash, exif_time_ms, source, privacy_flag, created_at, updated_at)
SELECT :id,
  (SELECT ii.id FROM inspection_item ii WHERE ii.room_instance_id = ri.id AND ii.stable_id = :item_stable_id AND ii.deleted_at IS NULL),
  ri.id, :item_stable_id, :rel_path, :content_hash, :exif_time_ms, :source, :privacy_flag, :created_at, :updated_at
FROM room_instance ri
JOIN inspection i ON i.id = ri.inspection_id
WHERE ri.id = :room_instance_id AND ri.deleted_at IS NULL AND i.finalized_at IS NULL AND i.deleted_at IS NULL
  AND EXISTS (SELECT 1 FROM check_item_def d WHERE d.template_version_id = i.template_version_id
    AND d.stable_id = :item_stable_id AND d.room = ri.room_key AND d.deleted_at IS NULL
    AND (d.photo_rule IS NULL OR d.photo_rule <> 'ROOM_PANORAMA'))
  AND NOT EXISTS (SELECT 1 FROM property_item_override o WHERE o.property_id = i.property_id
    AND o.stable_id = :item_stable_id AND o.suppressed = 1 AND o.deleted_at IS NULL);

-- Links the item photos of a stable id that were saved before the item had a row to that new row.
linkPendingItemPhotos:
UPDATE photo
SET inspection_item_id = :inspection_item_id, updated_at = :updated_at
WHERE inspection_item_id IS NULL AND deleted_at IS NULL
  AND EXISTS (SELECT 1 FROM inspection_item ii JOIN inspection i ON i.id = ii.inspection_id
    WHERE ii.id = :inspection_item_id AND ii.room_instance_id = photo.room_instance_id
      AND ii.stable_id = photo.item_stable_id AND ii.deleted_at IS NULL AND i.finalized_at IS NULL);

=== end Photo.sq
Write no other file and run no command. If a hook refuses a Write or an Edit, stop and print the refusal text.
```

## Step-3 invocation
Run from any folder outside the worktree, as one line:

```powershell
pwsh -NoProfile -File <script> -Worktree <card worktree> -LogDir <log directory outside the worktree> -PromptFile <prompt file> -Tools Read,Edit -Targets "android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq=a9ffc6cb6b06f72e2768a057970de60f4c81e5a7:8dc3dddcf3ea6ecd3884868b8d6e329adab92c92:28"
```

## Size estimate
A prototype on the stack of T2-CAP2-SCHEMA-V7 and T2-CAP2-POLICY-STORE changes 124 lines: 28 in `Photo.sq` and 96 in the new test.
The budget of 150 is the cap; 1.25 times the count is 155. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: every test of `ItemPhotoQueriesTest` passes, the migration verification passes, check-secrets prints `check-secrets: PASS`, and the node step prints `[DOD-PASS]`.

## Attempt evidence
Prototype of 2026-12-14 in a scratch worktree on origin/master 47731434 with the two earlier cards applied:
- RED, test only: exit 1 in 76 s with `Photo.sq` at the state of T2-CAP2-SCHEMA-V7, and the files of the later cards reset or set aside, `Unresolved reference 'insertItemPhoto'` and `Unresolved reference 'linkPendingItemPhotos'`.
- GREEN: exit 0 in 173 s on the stack of all fourteen prototypes.
- Control: the same DoD on the stack of all fourteen prototypes, exit 0 in 28 s. ItemPhotoQueriesTest 5/5, `check-secrets: PASS`, `[DOD-PASS]`.

| Mutant | Change | Failing test |
| --- | --- | --- |
| Q1 | insert accepts an item of another room | ItemPhotoQueriesTest, `the insert refuses an item of another room, an unknown, panorama or suppressed item, a deleted room or inspection, and a finalized inspection` |
| Q2 | insert accepts a ROOM_PANORAMA item | ItemPhotoQueriesTest, `the insert refuses an item of another room, an unknown, panorama or suppressed item, a deleted room or inspection, and a finalized inspection` |
| Q3 | insert accepts a suppressed item | ItemPhotoQueriesTest, `the insert refuses an item of another room, an unknown, panorama or suppressed item, a deleted room or inspection, and a finalized inspection` |
| Q4 | insert accepts a finalized inspection | ItemPhotoQueriesTest, `the insert refuses an item of another room, an unknown, panorama or suppressed item, a deleted room or inspection, and a finalized inspection` |
| Q5 | insert never takes the existing item row | ItemPhotoQueriesTest, `an item photo of a rated item takes the item row at once` |
| Q6 | link ignores the stable id | ItemPhotoQueriesTest, `linking sets the new item row on the pending photos of that room instance and stable id only` |
| Q7 | link ignores finalize | ItemPhotoQueriesTest, `linking changes nothing after finalize` |
| Q8 | link ignores the room instance | ItemPhotoQueriesTest, `linking sets the new item row on the pending photos of that room instance and stable id only` |
| Q9 | insert accepts a deleted room | ItemPhotoQueriesTest, `the insert refuses an item of another room, an unknown, panorama or suppressed item, a deleted room or inspection, and a finalized inspection` |
| Q10 | insert accepts a deleted inspection | ItemPhotoQueriesTest, `the insert refuses an item of another room, an unknown, panorama or suppressed item, a deleted room or inspection, and a finalized inspection` |

Each failing test is in ItemPhotoQueriesTest. Each mutant ran alone, and its file was restored and compared by SHA-256.

Step 3 trial of 2026-12-14 in the clone of T2-CAP2-SCHEMA-V7, after that card's trial, with `claude` 2.1.346 and the model claude-sonnet-5-5:
- The script of section Step-3 script of T2-CAP2-SCHEMA-V7, with the command of section Step-3 invocation: exit 0 in 24 s, session 32f32fbe-a9c9-40db-bf1f-5e7aa01bef76.
- One Edit tool use on `Photo.sq`, without error. Two PreToolUse:Edit hooks ran with exit 0 and no output, and one guard-frozen process of the clone's hook path ran inside the hook window.
- `Photo.sq` is blob 8dc3dddcf3ea6ecd3884868b8d6e329adab92c92 with numstat `28 0`. No other file under the frozen entry changed.
- The baseline was written back. The script held 102 processes and stopped none.

Run of 2026-12-14 by the orch lane (session 462b5ede, goal g-20261214133643-222f94), on base 5d2ae5bf:
- Target check on 5d2ae5bf: `Photo.sq` is blob a9ffc6cb, the blob that step 3 of T2-CAP2-SCHEMA-V7 wrote. `scripts/_config.ps1` is blob 46501396 with the recorded SHA-256, and line 63 holds the FrozenPaths entry. No target drifted.
- The version review of section Frozen-path version review was in the card on base 5d2ae5bf before step 3 started.
- The step-3 child `claude -p` ran the aidlc hooks of the worktree against the real `.aidlc`, with AIDLC_SESSION 462b5ede of this lane. After step 3, `aidlc doctor` reported `interruptedWrites: none` and `strayProcesses: none`.

| Step | Result |
| --- | --- |
| RED (A8), the DoD with ItemPhotoQueriesTest on base 5d2ae5bf, entry in place, in a throwaway clone (`D:/k/mi-ips-red`, `Photo.sq` blob a9ffc6cb) | exit 1 in 16 s: `ItemPhotoQueriesTest.kt:39:86 Unresolved reference 'insertItemPhoto'`, and `Unresolved reference 'linkPendingItemPhotos'` at lines 96, 104 and 115 |
| The same RED in the card worktree before step 3, with an earlier draft of one test line | exit 1 in 37 s with the same four messages |
| Behavioural RED, the same clone plus one test-only stub file (below) | `:core:test --rerun --tests ItemPhotoQueriesTest` exit 1: 7 tests, 6 failed, report timestamp 2026-12-14T14:07:09.904Z |
| Step 2, script saved from section Step-3 script of T2-CAP2-SCHEMA-V7 | 167 lines, SHA-256 c0cc41433fd6b01644d2d302f3f38a26eb525eedbb5f781a6edc8f12b845c881 |
| Step 2, prompt saved from section Step-3 prompt | 33 lines, SHA-256 8d4810f546940ffec7e2bb3180bf86a1fb8c1e6409e090ab66975f8e75baa37a |
| Step 3, command of section Step-3 invocation | exit 0 in 26 s; claude 2.1.346, claude-sonnet-5-5, session b4ddcc75-0702-4508-9891-0e4de7ebac43 |
| Restore check after step 3 | `scripts/_config.ps1` SHA-256 1159885c...d9da, no `git diff`; process 27268 has ended; `stop.txt` held 81 processes and left none |
| GREEN DoD on the candidate, `:core:test --rerun` | exit 0 in 20 s: ItemPhotoQueriesTest 7/7 (report 2026-12-14T14:07:58.509Z), migration verification passed, `check-secrets: PASS`, `[DOD-PASS]` |

Behavioural RED stub, in the clone only, never in the candidate:
- `PhotoQueries.insertItemPhoto` calls the existing `insert` with no item row, so it keeps no stable id and checks no item guard.
- `PhotoQueries.linkPendingItemPhotos` returns 0 and changes nothing.
- Six tests fail on an assertion, for example `expected [[BED-WALL-01, null]] but found [[null, null]]` (A1) and `expected [0] but found [1]` (A2).
- `linking changes nothing after finalize` passes on base, because the old logic links nothing at all. Mutant Q7 shows that the test fails when the link ignores finalize.

Acceptance proof on the candidate:

| Item | Proof | Result |
| --- | --- | --- |
| A1 | ItemPhotoQueriesTest `an item photo before its rating is stored with its stable id and no item row` | pass |
| A2 | ItemPhotoQueriesTest `the insert refuses an item of another room, an unknown, panorama or suppressed item, a deleted room or inspection, and a finalized inspection`, and `the insert needs an active item of the inspection's template version and ignores other overrides and item rows` | pass |
| A3 | ItemPhotoQueriesTest `an item photo of a rated item takes the item row at once` | pass |
| A4 | ItemPhotoQueriesTest `linking sets the new item row on the pending photos of that room instance and stable id only`, and `linking skips a linked photo, a deleted photo and a deleted item row` | pass |
| A5 | ItemPhotoQueriesTest `linking changes nothing after finalize` | pass |
| A6 | the DoD Gradle call runs `:core:verifyMainMyInspectionDatabaseMigration`, then `check-secrets: PASS` and `[DOD-PASS]` | exit 0 |
| A7 | the ruling in section Frozen-path version review, and the five step-3 files below | recorded |
| A8 | the RED rows above | exit 1 |

Mutants and guard sweep, in a throwaway clone at the candidate (`D:/k/mi-ips-mut`). Each mutant changed one guard of `Photo.sq` alone and ran `:core:test --rerun --tests ItemPhotoQueriesTest`. The file was restored and compared by SHA-256 after each. The control M0 passed 7/7 with a fresh report.
The names are short: "refuses" is the test `the insert refuses an item of another room, ...`; "needs" is `the insert needs an active item ...`; "rated" is `an item photo of a rated item ...`; "before" is `an item photo before its rating ...`; "sets" is `linking sets the new item row ...`; "skips" is `linking skips a linked photo ...`; "finalize" is `linking changes nothing after finalize`.

| Mutant | Guard loosened | Failing test |
| --- | --- | --- |
| Q1 | the insert accepts an item of another room | refuses |
| Q2 | the insert accepts a ROOM_PANORAMA item | refuses |
| Q3 | the insert accepts a suppressed item | refuses |
| Q4 | the insert accepts a finalized inspection | refuses |
| Q5 | the insert never takes the existing item row | rated, skips |
| Q6 | the link ignores the stable id | sets: `expected [[1, 1]] but found [[2, 1]]` |
| Q7 | the link ignores finalize | finalize |
| Q8 | the link ignores the room instance | sets: `expected [[1, 1]] but found [[1, 2]]` |
| Q9 | the insert accepts a deleted room | refuses |
| Q10 | the insert accepts a deleted inspection | refuses |
| S1 | the insert accepts an item of another template version | needs: `expected [[0, 0, 1]] but found [[1, 0, 1]]` |
| S2 | the insert accepts a deleted item definition | needs: `found [[0, 1, 1]]` |
| S3 | the insert refuses an item with no photo rule | six tests, before among them |
| S4 | the insert ignores the stable id of the item definition | refuses, needs |
| S5 | a suppression of another property applies | needs: `found [[0, 0, 0]]` |
| S6 | a suppression of another stable id applies | needs |
| S7 | an override with suppressed 0 suppresses | needs |
| S8 | a deleted suppression applies | needs |
| S9 | the insert takes an item row of another room | needs, skips |
| S10 | the insert takes an item row of another stable id | needs |
| S11 | the insert takes a deleted item row | needs |
| S12 | the insert ignores the room instance id (`ri.id = :room_instance_id OR 1 = 1`) | all seven tests: PRIMARY KEY constraint failed |
| S13 | the link also changes a photo that has an item row | skips: `found [[1, 0, 0]]` |
| S14 | the link changes a deleted photo | skips: `found [[0, 1, 0]]` |
| S15 | the link uses a deleted item row | skips: `found [[0, 0, 1]]` |
| S16 | the link matches any item row, not the given one | sets: `found [[2, 0]]` |

The first sweep found that S1 survived: the item definition of the test used an unknown template version, so `checkItemDefQueries.insert` wrote no row. The test now creates template version 2, and S1 fails. All mutants then ran again on the final test file; the table above is that run.

The five step-3 files, verbatim:

`config-removed.txt`:
```text
2026-12-14T13:43:39.1051750Z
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
2026-12-14T13:44:03.5027673Z
tree=27268,31124,2648,17072,14128,30328,29932,32688,2152,14168,14756,31696,33268,13780,30308,25776,25576,29908,28128,18080,18668,23984,11768,27724,32056,26136,22792,13532,5060,30864,3480,6828,12340,25536,11940,14696,26908,12132,29860,3656,24140,28856,6796,28284,17980,30628,22640,14468,22936,29036,25172,5388,32376,33356,31976,11692,20744,34532,17872,23496,28024,32356,24788,33928,4968,12452,29144,27924,8304,28196,20116,29540,26448,10060,8980,21240,29752,11036,26396,30536,34672
stopped=
kill_error=
left=
```

`config-restored.txt`:
```text
2026-12-14T13:44:03.8812675Z
sha256=1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da

```

`run.json`:
```text
{
  "prompt": "Change one file, android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq, and nothing else. Each text below is every line between its \"=== begin\" and \"=== end\" marker lines; the marker lines are not part of it. Copy each text byte for byte, with LF line ends.\nUse the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq. Directly before the line \"selectById:\", insert these 28 lines. The last of them is an empty line, so one empty line still comes before \"selectById:\":\n=== begin Photo.sq\n-- An item photo by room instance and stable item id (plans/capture-2.md, wave 3). It needs no rating:\n-- inspection_item_id is the active item of that room and stable id, or NULL until setItemStatus creates it.\n-- The row is never a room photo, because item_stable_id is set. The stable id must be an item of the room's\n-- template room, not a ROOM_PANORAMA item (its photo is the room photo), not suppressed for the property,\n-- in an active DRAFT inspection.\ninsertItemPhoto:\nINSERT INTO photo (id, inspection_item_id, room_instance_id, item_stable_id, rel_path, content_hash, exif_time_ms, source, privacy_flag, created_at, updated_at)\nSELECT :id,\n  (SELECT ii.id FROM inspection_item ii WHERE ii.room_instance_id = ri.id AND ii.stable_id = :item_stable_id AND ii.deleted_at IS NULL),\n  ri.id, :item_stable_id, :rel_path, :content_hash, :exif_time_ms, :source, :privacy_flag, :created_at, :updated_at\nFROM room_instance ri\nJOIN inspection i ON i.id = ri.inspection_id\nWHERE ri.id = :room_instance_id AND ri.deleted_at IS NULL AND i.finalized_at IS NULL AND i.deleted_at IS NULL\n  AND EXISTS (SELECT 1 FROM check_item_def d WHERE d.template_version_id = i.template_version_id\n    AND d.stable_id = :item_stable_id AND d.room = ri.room_key AND d.deleted_at IS NULL\n    AND (d.photo_rule IS NULL OR d.photo_rule <> 'ROOM_PANORAMA'))\n  AND NOT EXISTS (SELECT 1 FROM property_item_override o WHERE o.property_id = i.property_id\n    AND o.stable_id = :item_stable_id AND o.suppressed = 1 AND o.deleted_at IS NULL);\n\n-- Links the item photos of a stable id that were saved before the item had a row to that new row.\nlinkPendingItemPhotos:\nUPDATE photo\nSET inspection_item_id = :inspection_item_id, updated_at = :updated_at\nWHERE inspection_item_id IS NULL AND deleted_at IS NULL\n  AND EXISTS (SELECT 1 FROM inspection_item ii JOIN inspection i ON i.id = ii.inspection_id\n    WHERE ii.id = :inspection_item_id AND ii.room_instance_id = photo.room_instance_id\n      AND ii.stable_id = photo.item_stable_id AND ii.deleted_at IS NULL AND i.finalized_at IS NULL);\n\n=== end Photo.sq\nWrite no other file and run no command. If a hook refuses a Write or an Edit, stop and print the refusal text.\n",
  "claude": "C:\\Users\\Admin\\.local\\bin\\claude.exe",
  "cwd": "D:\\wt\\MyInspection\\T2-CAP2-ITEM-PHOTO-SQL",
  "timeout_sec": 900,
  "targets": "android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq=a9ffc6cb6b06f72e2768a057970de60f4c81e5a7:8dc3dddcf3ea6ecd3884868b8d6e329adab92c92:28",
  "pid": 27268,
  "tools": "Read,Edit",
  "session_id": "b4ddcc75-0702-4508-9891-0e4de7ebac43",
  "started_utc": "2026-12-14T13:43:39.1919039Z"
}
```

`evidence.txt`:
```text
claude_exit=0
claude_code_version=2.1.346
init_cwd=D:\wt\MyInspection\T2-CAP2-ITEM-PHOTO-SQL
init_session=b4ddcc75-0702-4508-9891-0e4de7ebac43
init_model=claude-sonnet-5-5
init_tools=Edit,Read
tool_use Edit id=toolu_01XBVrkJVbNAa5xQgZwmdkhw path=D:\wt\MyInspection\T2-CAP2-ITEM-PHOTO-SQL\android\core\src\main\sqldelight\nz\myinspection\core\db\Photo.sq
tool_result id=toolu_01XBVrkJVbNAa5xQgZwmdkhw error=
target android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq tool_uses=1 blob=8dc3dddcf3ea6ecd3884868b8d6e329adab92c92 expected=8dc3dddcf3ea6ecd3884868b8d6e329adab92c92 numstat=28 0 expected_numstat=28 0
frozen_strays=
hook hook_started PreToolUse:Edit id=2b9a78f3-af8d-4e23-b215-b46fa655f9bd exit= outcome= output= at=12/14/2026 13:43:56
hook hook_started PreToolUse:Edit id=0a2286e9-f4b6-4148-be4f-21c45fd74d72 exit= outcome= output= at=12/14/2026 13:43:56
hook hook_response PreToolUse:Edit id=0a2286e9-f4b6-4148-be4f-21c45fd74d72 exit=0 outcome=success output= at=12/14/2026 13:43:57
hook hook_response PreToolUse:Edit id=2b9a78f3-af8d-4e23-b215-b46fa655f9bd exit=0 outcome=success output= at=12/14/2026 13:43:57
guard_process pid=5060 name=pwsh.exe created=2026-12-14T13:43:56.7767630Z command="C:\Program Files\PowerShell\7\pwsh.exe" -NoProfile -ExecutionPolicy Bypass -File D:/wt/MyInspection/T2-CAP2-ITEM-PHOTO-SQL/.claude/hooks/guard-frozen.ps1
```

## PR summary

### What
Two new `Photo.sq` queries: `insertItemPhoto` and `linkPendingItemPhotos`.

### Why / Intent
An item photo can be saved before the item has a rating, and it joins the item row when the item is first rated.

### How / Behaviour
The insert stores the stable id and, when the item row exists, its id. The link fills `inspection_item_id` of pending photos of one room and stable id.

### System impact
No caller yet; T2-CAP2-ITEM-PHOTO adds it. Existing statements do not change.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`ItemPhotoQueriesTest` has 7 tests on real SQLite. Each guard of the two queries has a mutant, and each mutant fails a named test.
A separate `claude -p` session wrote `Photo.sq` under the owner's version review. `scripts/_config.ps1` is unchanged.

### Risk
Low. Two new queries on a frozen file, under a version review. No table, column or migration changes.

### Ownership
Card T2-CAP2-ITEM-PHOTO-SQL, plan `plans/capture-2.md`.

### Docs
None.
