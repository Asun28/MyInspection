---
id: T2-CAP2-DRAFT-DISCARD-SQL
title: Inspection.sq and Tenancy.sq gain the queries that discard a draft, restore it and clear its Ingoing baseline
status: todo
depends_on: [T2-CAP2-ITEM-PHOTO-SQL]
parallelizable_with: [T2-CAP2-COMPARE-EARLIER, T2-CAP2-DEFAULTS-STORE, T2-CAP2-POLICY-STORE, T2-CAP2-COMPARE-PANES, T2-CAP2-ITEM-PHOTO, T2-CAP2-RUN-ITEMS, T2-CAP2-RUN-SAVE, T2-CAP2-PHOTO-REPLACE]
allow_paths:
  - android/core/src/main/sqldelight/nz/myinspection/core/db/Inspection.sq
  - android/core/src/main/sqldelight/nz/myinspection/core/db/Tenancy.sq
  - android/core/src/test/kotlin/nz/myinspection/core/db/DraftDiscardQueriesTest.kt
  - scripts/_config.ps1
  - specs/tasks/T2-CAP2-DRAFT-DISCARD-SQL.md
plan_ref: plans/capture-2.md
requirements:
  - R1. discardDraft shall set deleted_at on an active DRAFT that is not finalized, and change no FINALIZED or deleted row.
  - R2. restoreDiscardedDraft shall clear deleted_at only when the row carries the given discard time and its property has no active DRAFT.
  - R3. selectDiscardedDrafts shall return the id and deleted_at of each discarded DRAFT, oldest discard first.
  - R4. clearDiscardedBaseline shall set the baseline pointer of a tenancy to NULL only when it names a discarded DRAFT.
  - R5. The candidate shall pass :core:verifyMainMyInspectionDatabaseMigration and check-secrets, and hold scripts/_config.ps1 as blob 46501396168eab5b79eb464a99e9ab88b7aab4fc.
forbid:
  - A change to an existing statement of a .sq file, to a .sqm file or to databases/
  - Disabling or bypassing guard-frozen, or a write to a frozen path outside the procedure of section Frozen-path version review
non_goals:
  - "The Undo window and the serialization with creation (T2-CAP2-DRAFT-DISCARD)"
  - "A purge of discarded draft rows (plan, open item 9)"
acceptance:
  - "A1 [R1][R3] DraftDiscardQueriesTest - discard writes 1 row for a draft, then 0 for the same draft and 0 for a FINALIZED one; the draft leaves selectDraftByProperty and is listed with its time (dod)."
  - "A2 [R2][R3] DraftDiscardQueriesTest - restore writes 0 with another discard time, 0 while another draft is active, and 1 once that draft is discarded (dod)."
  - "A3 [R4] DraftDiscardQueriesTest - an Ingoing draft that is its tenancy baseline is not cleared while active, and is cleared once discarded (dod)."
  - "A4 [R5] The migration verification, check-secrets and the node baseline step pass in the same DoD (dod)."
  - "A5 Attempt evidence holds the owner's version review, recorded before step 3, and the five step-3 files that T2-CAP2-REPORT-LIST names (reviewer-verified)."
  - "A6 RED first - with the new test on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.db.DraftDiscardQueriesTest" :core:verifyMainMyInspectionDatabaseMigration && pwsh -NoProfile -File scripts/check-secrets.ps1 && node -e "const cp=require('child_process'),fs=require('fs'),cr=require('crypto');const F='scripts/_config.ps1',B='46501396168eab5b79eb464a99e9ab88b7aab4fc',S='1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da';const sha=b=>cr.createHash('sha256').update(b).digest('hex');const git=a=>cp.execFileSync('git',a,{encoding:'utf8'}).trim();const fail=m=>{console.log('[DOD-FAIL] '+F+' '+m);process.exit(1)};if(sha(cp.execFileSync('git',['cat-file','blob',B]))!==S)fail('baseline blob has another SHA-256');if(sha(fs.readFileSync(F))!==S)fail('working tree bytes differ from the baseline');if(git(['ls-files','-s','--',F]).split(/\s+/)[1]!==B)fail('index differs from blob '+B);if(git(['rev-parse','HEAD:'+F])!==B)fail('HEAD differs from blob '+B);console.log('[DOD-PASS] '+F+' is blob '+B+' with SHA-256 '+S+' in the working tree, the index and HEAD')"
dod_exit: 0
dod_assert: DraftDiscardQueriesTest passes on real SQLite - discard soft-deletes only an active draft, restore needs the discard time and a property without an active draft, the discarded drafts are listed, and a discarded Ingoing draft loses its baseline pointer. The migration verification, check-secrets and the baseline step pass.
review_gate: codex {verdict:pass}
budget: 127
freeze: true
hygiene: R4 mutants, each must fail a named test - discard accepts a FINALIZED row (A1); restore ignores the discard time (A2); restore ignores an active draft (A2); the baseline clear ignores the discard (A3)
doc_sync: None after merge.
---

# T2-CAP2-DRAFT-DISCARD-SQL

## Deliverable
`Inspection.sq` gains `discardDraft`, `restoreDiscardedDraft` and `selectDiscardedDrafts`, and `Tenancy.sq` gains `clearDiscardedBaseline`.
New: `DraftDiscardQueriesTest`.

## Why
`context/DESIGN.md` (Past inspections and draft discard contract) asks for discard with a 5 s Undo, serialized with draft creation, with photo files kept through the window.
No query sets `inspection.deleted_at` on 47731434. `selectDraftByProperty` already leaves out a deleted row.
`createInspection` makes a new Ingoing draft the tenancy baseline, so a discarded one must give the pointer up.

## Design notes
- `discardDraft` carries `:deleted_at IS NOT NULL`, the guard of `photo.softDelete`: a NULL argument writes 0 rows.
- `restoreDiscardedDraft` matches `deleted_at = :deleted_at`, so a restore names one discard. It refuses while the property has an active draft, which covers a draft created after the discard.
- Restore gives the baseline back through the existing `assignInitialIngoingBaseline`, which writes only a NULL pointer.
- All new statements go at the end of their files. No existing statement changes.

## Frozen-path version review
This card is a query-only version review of `Inspection.sq` and `Tenancy.sq`. It needs an owner ruling before the run, recorded here with who, where, when and the owner's words.

Ruling:
- Who and where: the owner, in orchestrator session 462b5ede.
- When: 2026-12-14 (UTC).
- The owner's words: the AskUserQuestion answer "Grant all three (Recommended)", for T2-CAP2-SCHEMA-V7, T2-CAP2-ITEM-PHOTO-SQL and T2-CAP2-DRAFT-DISCARD-SQL.
- What it grants: the version review this section states, for this run only. The frozen path is unfrozen for the run through steps 1 to 5 of T2-CAP2-REPORT-LIST and restored after it.
- The ruling grants these four queries and their comments, and nothing else. No table, column, index or existing statement changes. No `.sqm` file or snapshot changes.
- The run follows steps 1 to 5 of section "Frozen-path version review" of T2-CAP2-REPORT-LIST. Step 2 saves the script of section Step-3 script of T2-CAP2-SCHEMA-V7.
- Step 3 runs the command of section Step-3 invocation. Its prompt file is the text of section Step-3 prompt: UTF-8 without BOM, LF line ends, one final LF.
- The expected numstat is `24 0` for `Inspection.sq` and `8 0` for `Tenancy.sq`. The base blobs are those of `Inspection.sq` and `Tenancy.sq` on 47731434. If a target holds another blob when the run starts, the implementer stops and the owner amends the card.

## Frozen text
The version review grants this text and nothing else. Each block is the exact text the step-3 session writes, byte for byte, with LF line ends.

`android/core/src/main/sqldelight/nz/myinspection/core/db/Inspection.sq`. Appended after the last statement, `finalizeIfDraft:`:

```sql

-- Draft discard (plans/capture-2.md, wave 3): soft-deletes an active DRAFT; a FINALIZED or deleted row does not change.
-- `:deleted_at IS NOT NULL` keeps a NULL argument at 0 rows, as in photo.softDelete.
discardDraft:
UPDATE inspection
SET deleted_at = :deleted_at, updated_at = :deleted_at
WHERE id = :id AND status = 'DRAFT' AND finalized_at IS NULL AND deleted_at IS NULL AND :deleted_at IS NOT NULL;

-- Undo of one discard: the row must carry that discard time, and its property must have no active DRAFT.
restoreDiscardedDraft:
UPDATE inspection
SET deleted_at = NULL, updated_at = :updated_at
WHERE id = :id AND status = 'DRAFT' AND deleted_at = :deleted_at
  AND NOT EXISTS (
    SELECT 1 FROM inspection o
    WHERE o.property_id = inspection.property_id AND o.status = 'DRAFT' AND o.deleted_at IS NULL
  );

-- The discarded drafts, oldest discard first, for the photo cleanup after their Undo window.
selectDiscardedDrafts:
SELECT id, deleted_at
FROM inspection
WHERE status = 'DRAFT' AND deleted_at IS NOT NULL
ORDER BY deleted_at ASC, id ASC;
```

`android/core/src/main/sqldelight/nz/myinspection/core/db/Tenancy.sq`. Appended after the last statement of the file:

```sql

-- Draft discard (plans/capture-2.md, wave 3): a discarded Ingoing DRAFT stops being the baseline of its tenancy.
-- Restore sets it again through assignInitialIngoingBaseline, which writes only a NULL pointer.
clearDiscardedBaseline:
UPDATE tenancy
SET baseline_inspection_id = NULL, updated_at = :updated_at
WHERE baseline_inspection_id = :inspection_id
  AND EXISTS (SELECT 1 FROM inspection WHERE id = :inspection_id AND status = 'DRAFT' AND deleted_at IS NOT NULL);
```

## Step-3 prompt
The prompt file is the text between the line ` ```text ` and the closing fence.

```text
Change two files under android/core/src/main/sqldelight/nz/myinspection/core/db/ and nothing else. Each text below is every line between its "=== begin" and "=== end" marker lines; the marker lines are not part of it. Copy each text byte for byte, with LF line ends.
1. Use the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/Inspection.sq. After its last line, "WHERE id = :id AND finalized_at IS NULL;" of finalizeIfDraft, append these 24 lines. The first of them is an empty line, and the file then ends with one LF:
=== begin Inspection.sq

-- Draft discard (plans/capture-2.md, wave 3): soft-deletes an active DRAFT; a FINALIZED or deleted row does not change.
-- `:deleted_at IS NOT NULL` keeps a NULL argument at 0 rows, as in photo.softDelete.
discardDraft:
UPDATE inspection
SET deleted_at = :deleted_at, updated_at = :deleted_at
WHERE id = :id AND status = 'DRAFT' AND finalized_at IS NULL AND deleted_at IS NULL AND :deleted_at IS NOT NULL;

-- Undo of one discard: the row must carry that discard time, and its property must have no active DRAFT.
restoreDiscardedDraft:
UPDATE inspection
SET deleted_at = NULL, updated_at = :updated_at
WHERE id = :id AND status = 'DRAFT' AND deleted_at = :deleted_at
  AND NOT EXISTS (
    SELECT 1 FROM inspection o
    WHERE o.property_id = inspection.property_id AND o.status = 'DRAFT' AND o.deleted_at IS NULL
  );

-- The discarded drafts, oldest discard first, for the photo cleanup after their Undo window.
selectDiscardedDrafts:
SELECT id, deleted_at
FROM inspection
WHERE status = 'DRAFT' AND deleted_at IS NOT NULL
ORDER BY deleted_at ASC, id ASC;
=== end Inspection.sq
2. Use the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/Tenancy.sq. After its last line, "WHERE id = :id AND :purged_at IS NOT NULL;" of purgeContactInfo, append these 8 lines. The first of them is an empty line, and the file then ends with one LF:
=== begin Tenancy.sq

-- Draft discard (plans/capture-2.md, wave 3): a discarded Ingoing DRAFT stops being the baseline of its tenancy.
-- Restore sets it again through assignInitialIngoingBaseline, which writes only a NULL pointer.
clearDiscardedBaseline:
UPDATE tenancy
SET baseline_inspection_id = NULL, updated_at = :updated_at
WHERE baseline_inspection_id = :inspection_id
  AND EXISTS (SELECT 1 FROM inspection WHERE id = :inspection_id AND status = 'DRAFT' AND deleted_at IS NOT NULL);
=== end Tenancy.sq
Write no other file and run no command. If a hook refuses a Write or an Edit, stop and print the refusal text.
```

## Step-3 invocation
Run from any folder outside the worktree, as one line:

```powershell
pwsh -NoProfile -File <script> -Worktree <card worktree> -LogDir <log directory outside the worktree> -PromptFile <prompt file> -Tools Read,Edit -Targets "android/core/src/main/sqldelight/nz/myinspection/core/db/Inspection.sq=d9c24bfa06be14c66b2816bff13d443a17714585:b6315a01c83185ba6d277d48d98cddc2e1dce327:24,android/core/src/main/sqldelight/nz/myinspection/core/db/Tenancy.sq=922e872fc3042613a7b520873215c5a28545ae85:bb76bd7c25cb7f41d5e090a28b5309c77f3546ce:8"
```

## Size estimate
A prototype on the stack of the 9 earlier wave 3 cards changes 102 lines: 24 in `Inspection.sq`, 8 in `Tenancy.sq`, 70 in `DraftDiscardQueriesTest.kt`.
The budget of 127 is 1.25 times that count, rounded down. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: every test of `DraftDiscardQueriesTest` passes, the migration verification passes, check-secrets prints `check-secrets: PASS`, and the node step prints `[DOD-PASS]`.

## Attempt evidence
Prototype of 2026-12-14 in a scratch worktree on origin/master 47731434 with the earlier wave 3 cards applied:
- RED, test only: exit 1 in 20 s, `Unresolved reference 'discardDraft'`.
- GREEN: exit 0 in 66 s on the stack of the earlier cards.
- Control: the same DoD on the stack of all thirteen prototypes, exit 0 in 34 s. DraftDiscardQueriesTest 3/3, `check-secrets: PASS`, `[DOD-PASS]`.

| Mutant | Change | Failing test |
| --- | --- | --- |
| D1 | discard accepts a finalized row | DraftDiscardQueriesTest, `discard soft-deletes an active draft only` |
| D2 | restore ignores the discard time | DraftDiscardQueriesTest, `restore needs the discard time and a property without an active draft` |
| D3 | restore ignores an active draft | DraftDiscardQueriesTest, `restore needs the discard time and a property without an active draft` |
| D4 | the baseline clear ignores the discard | DraftDiscardQueriesTest, `a discarded Ingoing draft stops being the baseline of its tenancy` |

The first form of D2, `:deleted_at IS NOT NULL` without a typed use, failed SQLDelight generation; D2 now reads `deleted_at <= :deleted_at`.
Each mutant ran alone, and its file was restored and compared by SHA-256.

Step 3 trial of 2026-12-14 in the clone of T2-CAP2-SCHEMA-V7, after the trials of that card and T2-CAP2-ITEM-PHOTO-SQL, with `claude` 2.1.346 and the model claude-sonnet-5-5:
- The script of section Step-3 script of T2-CAP2-SCHEMA-V7, with the command of section Step-3 invocation: exit 0 in 25 s, session 58a150a0-5365-45dd-bac8-b6e8e19fd85a.
- One Edit tool use on each of `Inspection.sq` and `Tenancy.sq`, without error. Four PreToolUse:Edit hooks ran with exit 0 and no output, and two guard-frozen processes of the clone's hook path ran inside the hook window.
- `Inspection.sq` is blob b6315a01c83185ba6d277d48d98cddc2e1dce327 with numstat `24 0`, and `Tenancy.sq` is blob bb76bd7c25cb7f41d5e090a28b5309c77f3546ce with numstat `8 0`. No other file under the frozen entry changed.
- The baseline was written back. The script held 85 processes and stopped none.
## PR summary

### What
Four new queries for draft discard and restore.

### Why / Intent
The draft discard contract of wave 2a: discard, Undo for 5 s, and the Ingoing baseline pointer.

### How / Behaviour
Discard sets `deleted_at`; restore clears it for the same discard when the property has no active draft; the baseline clear and the list of discarded drafts support them.

### System impact
No caller yet; T2-CAP2-DRAFT-DISCARD adds it. Existing statements do not change.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`DraftDiscardQueriesTest` has 3 tests on real SQLite. Four mutants each fail a named test.

### Risk
Low. Four new queries on frozen files, under a version review.

### Ownership
Card T2-CAP2-DRAFT-DISCARD-SQL, plan `plans/capture-2.md`.

### Docs
None.
