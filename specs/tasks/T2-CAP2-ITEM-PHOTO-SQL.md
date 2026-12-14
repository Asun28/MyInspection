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
`ItemPhotoQueriesTest` has 5 tests on real SQLite. Ten mutants each fail a named test.

### Risk
Low. Two new queries on a frozen file, under a version review.

### Ownership
Card T2-CAP2-ITEM-PHOTO-SQL, plan `plans/capture-2.md`.

### Docs
None.
