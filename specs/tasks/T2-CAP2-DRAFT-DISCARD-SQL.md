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

Run of 2026-12-14 by the orch lane (session 462b5ede, goal g-20261214150302-43d09a), on base 5917bfae:
- Target check on 5917bfae: `Inspection.sq` is blob d9c24bfa and `Tenancy.sq` is blob 922e872f, the blobs of 47731434. `scripts/_config.ps1` is blob 46501396 with the recorded SHA-256. No target drifted.
- The version review of section Frozen-path version review was in the card on base 5917bfae before step 3 started.
- The step-3 child `claude -p` ran the aidlc hooks of the worktree against the real `.aidlc`, with AIDLC_SESSION 462b5ede of this lane. After step 3, `aidlc doctor` reported `interruptedWrites: none` and `strayProcesses: none`.

| Step | Result |
| --- | --- |
| RED (A6), the DoD in the card worktree on base 5917bfae before step 3, entry in place, first draft of the test | exit 1 in 58 s: `DraftDiscardQueriesTest.kt:33:81 Unresolved reference 'discardDraft'`, and `Unresolved reference` for `restoreDiscardedDraft`, `selectDiscardedDrafts` and `clearDiscardedBaseline` |
| The same RED with the final test, in a throwaway clone at 5917bfae (`D:/k/mi-dds-red2`) | exit 1 in 41 s: `DraftDiscardQueriesTest.kt:34:81 Unresolved reference 'discardDraft'`, 9 compile errors |
| Behavioural RED, the same clone plus one test-only stub file (below) | `:core:test --rerun --tests DraftDiscardQueriesTest` exit 1: 3 tests, 3 failed, each `expected [1] but found [0]`, report timestamp 2026-12-14T15:29:00.655Z |
| Step 2, script saved from section Step-3 script of T2-CAP2-SCHEMA-V7 | 167 lines, SHA-256 c0cc41433fd6b01644d2d302f3f38a26eb525eedbb5f781a6edc8f12b845c881 |
| Step 2, prompt saved from section Step-3 prompt | 40 lines, SHA-256 83e609c562157852d8b26e1c1ebac1567aab435f5896ea20215ab17bb45183b2 |
| Step 3, command of section Step-3 invocation | exit 0 in 29 s; claude 2.1.346, claude-sonnet-5-5, session 8b42f84f-e724-4fbd-b4d6-b02dfe2b0d12; `Inspection.sq` blob b6315a01 numstat `24 0`, `Tenancy.sq` blob bb76bd7c numstat `8 0`, no frozen strays |
| Restore check after step 3 | `scripts/_config.ps1` SHA-256 1159885c...d9da, no `git diff`; child process 30956 has ended; `stop.txt` held 104 processes and left none |
| GREEN DoD on the candidate with the final test, `:core:test --rerun` | exit 0 in 20 s: DraftDiscardQueriesTest 3/3 (report 2026-12-14T15:30:07.651Z), migration verification passed, `check-secrets: PASS`, `[DOD-PASS]` |

Behavioural RED stub, in the clone only, never in the candidate:
- `discardDraft`, `restoreDiscardedDraft` and `clearDiscardedBaseline` return 0 and change nothing.
- `selectDiscardedDrafts` returns an empty list.
- Each of the three tests fails on its first expected write of 1 row.

Acceptance proof on the candidate:

| Item | Proof | Result |
| --- | --- | --- |
| A1 | DraftDiscardQueriesTest `discard soft-deletes an active draft only` | pass |
| A2 | DraftDiscardQueriesTest `restore needs the discard time and a property without an active draft` | pass |
| A3 | DraftDiscardQueriesTest `a discarded Ingoing draft stops being the baseline of its tenancy` | pass |
| A4 | the DoD Gradle call runs `:core:verifyMainMyInspectionDatabaseMigration`, then `check-secrets: PASS` and `[DOD-PASS]` | exit 0 |
| A5 | the ruling in section Frozen-path version review, and the five step-3 files below | recorded |
| A6 | the RED rows above | exit 1 |

Mutants and guard sweep, in a throwaway clone at the candidate (`D:/k/mi-dds-mut`). Each mutant changed one guard alone and ran `:core:test --rerun --tests DraftDiscardQueriesTest`. The file was restored and compared by SHA-256 after each. The control M0 passed 3/3 with a fresh report.
The names are short: "discard" is `discard soft-deletes an active draft only`; "restore" is `restore needs the discard time ...`; "baseline" is `a discarded Ingoing draft stops being ...`.

| Mutant | Guard loosened | Failing test |
| --- | --- | --- |
| D1 | discard accepts a FINALIZED row (no status and no finalized_at guard) | discard: `expected [0] but found [1]` |
| D1a | discard drops only `status = 'DRAFT'` | equivalent: the CHECK of `inspection` ties `status = 'DRAFT'` to `finalized_at IS NULL` in every row |
| D1b | discard drops only `finalized_at IS NULL` | equivalent: the same CHECK |
| D5 | discard accepts a deleted row | discard: `expected [0] but found [1]` |
| D6 | discard accepts a NULL discard time | discard: NOT NULL constraint failed |
| D2 | restore ignores the discard time (`deleted_at <= :deleted_at`) | restore: `expected [0] but found [1]` |
| D3 | restore ignores an active draft | restore: `expected [0] but found [1]` |
| R1 | restore accepts a deleted FINALIZED row | restore: `expected [0] but found [1]` |
| R3a | an active draft of another property blocks restore | restore: `expected [1] but found [0]` |
| R3b | an active FINALIZED row blocks restore | restore: `expected [1] but found [0]` |
| R3c | a deleted draft blocks restore | restore: `expected [1] but found [0]` |
| S1 | the list shows a deleted FINALIZED row | discard, restore |
| S2 | the list shows an active draft | restore |
| S3 | the list orders by id only | discard |
| S4 | the list drops the id tie-break | discard |
| D4 | the baseline clear ignores the discard | baseline: `expected [0] but found [1]` |
| C1 | the baseline clear changes a tenancy with another baseline | baseline: `expected [1] but found [2]` |
| C3 | the baseline clear accepts the discard of another inspection | baseline: `expected [0] but found [1]` |
| C4 | the baseline clear accepts a deleted FINALIZED row | baseline: `expected [0] but found [1]` |

The first sweep found that S4 survived: every tie in the list had ids in insertion order. The test now discards drafts `z` and `y` at one time, and S4 fails. All mutants then ran again on the final test file; the table above is that run.

The five step-3 files, verbatim:

`config-removed.txt`:
```text
2026-12-14T15:09:49.3323255Z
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
2026-12-14T15:10:16.8650140Z
tree=30956,31792,34276,7800,15208,33484,28952,29736,31004,32096,30716,31700,9436,12784,28156,23812,31888,34448,33652,33848,33256,12960,24976,33400,31572,14232,13936,18072,11964,33396,24168,5452,14316,21404,18528,28096,25984,7212,34592,9572,5828,2084,33208,17640,3256,2664,33000,9592,29252,27872,26096,4968,25336,16824,17944,23884,10516,20164,4776,32376,1880,15624,27832,10692,11248,2808,7028,25264,29400,24868,7728,33928,16788,9300,27816,33724,25252,34156,30568,30764,27188,22488,22772,26032,33320,8300,28196,27800,14600,31344,15188,18536,30552,26808,28776,14196,12268,34484,30740,25612,11580,16356,30076,11428
stopped=
kill_error=
left=
```

`config-restored.txt`:
```text
2026-12-14T15:10:17.3534856Z
sha256=1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da

```

`run.json`:
```text
{
  "prompt": "Change two files under android/core/src/main/sqldelight/nz/myinspection/core/db/ and nothing else. Each text below is every line between its \"=== begin\" and \"=== end\" marker lines; the marker lines are not part of it. Copy each text byte for byte, with LF line ends.\n1. Use the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/Inspection.sq. After its last line, \"WHERE id = :id AND finalized_at IS NULL;\" of finalizeIfDraft, append these 24 lines. The first of them is an empty line, and the file then ends with one LF:\n=== begin Inspection.sq\n\n-- Draft discard (plans/capture-2.md, wave 3): soft-deletes an active DRAFT; a FINALIZED or deleted row does not change.\n-- `:deleted_at IS NOT NULL` keeps a NULL argument at 0 rows, as in photo.softDelete.\ndiscardDraft:\nUPDATE inspection\nSET deleted_at = :deleted_at, updated_at = :deleted_at\nWHERE id = :id AND status = 'DRAFT' AND finalized_at IS NULL AND deleted_at IS NULL AND :deleted_at IS NOT NULL;\n\n-- Undo of one discard: the row must carry that discard time, and its property must have no active DRAFT.\nrestoreDiscardedDraft:\nUPDATE inspection\nSET deleted_at = NULL, updated_at = :updated_at\nWHERE id = :id AND status = 'DRAFT' AND deleted_at = :deleted_at\n  AND NOT EXISTS (\n    SELECT 1 FROM inspection o\n    WHERE o.property_id = inspection.property_id AND o.status = 'DRAFT' AND o.deleted_at IS NULL\n  );\n\n-- The discarded drafts, oldest discard first, for the photo cleanup after their Undo window.\nselectDiscardedDrafts:\nSELECT id, deleted_at\nFROM inspection\nWHERE status = 'DRAFT' AND deleted_at IS NOT NULL\nORDER BY deleted_at ASC, id ASC;\n=== end Inspection.sq\n2. Use the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/Tenancy.sq. After its last line, \"WHERE id = :id AND :purged_at IS NOT NULL;\" of purgeContactInfo, append these 8 lines. The first of them is an empty line, and the file then ends with one LF:\n=== begin Tenancy.sq\n\n-- Draft discard (plans/capture-2.md, wave 3): a discarded Ingoing DRAFT stops being the baseline of its tenancy.\n-- Restore sets it again through assignInitialIngoingBaseline, which writes only a NULL pointer.\nclearDiscardedBaseline:\nUPDATE tenancy\nSET baseline_inspection_id = NULL, updated_at = :updated_at\nWHERE baseline_inspection_id = :inspection_id\n  AND EXISTS (SELECT 1 FROM inspection WHERE id = :inspection_id AND status = 'DRAFT' AND deleted_at IS NOT NULL);\n=== end Tenancy.sq\nWrite no other file and run no command. If a hook refuses a Write or an Edit, stop and print the refusal text.\n",
  "claude": "C:\\Users\\Admin\\.local\\bin\\claude.exe",
  "targets": "android/core/src/main/sqldelight/nz/myinspection/core/db/Inspection.sq=d9c24bfa06be14c66b2816bff13d443a17714585:b6315a01c83185ba6d277d48d98cddc2e1dce327:24,android/core/src/main/sqldelight/nz/myinspection/core/db/Tenancy.sq=922e872fc3042613a7b520873215c5a28545ae85:bb76bd7c25cb7f41d5e090a28b5309c77f3546ce:8",
  "started_utc": "2026-12-14T15:09:49.4202843Z",
  "timeout_sec": 900,
  "pid": 30956,
  "tools": "Read,Edit",
  "session_id": "8b42f84f-e724-4fbd-b4d6-b02dfe2b0d12",
  "cwd": "D:\\wt\\MyInspection\\T2-CAP2-DRAFT-DISCARD-SQL"
}
```

`evidence.txt`:
```text
claude_exit=0
claude_code_version=2.1.346
init_cwd=D:\wt\MyInspection\T2-CAP2-DRAFT-DISCARD-SQL
init_session=8b42f84f-e724-4fbd-b4d6-b02dfe2b0d12
init_model=claude-sonnet-5-5
init_tools=Edit,Read
tool_use Edit id=toolu_01HCTosx6hEHMz9pvzJ7g3TU path=D:\wt\MyInspection\T2-CAP2-DRAFT-DISCARD-SQL\android\core\src\main\sqldelight\nz\myinspection\core\db\Inspection.sq
tool_use Edit id=toolu_01Xs9TKkZQAdS37GGooZgf7W path=D:\wt\MyInspection\T2-CAP2-DRAFT-DISCARD-SQL\android\core\src\main\sqldelight\nz\myinspection\core\db\Tenancy.sq
tool_result id=toolu_01HCTosx6hEHMz9pvzJ7g3TU error=
tool_result id=toolu_01Xs9TKkZQAdS37GGooZgf7W error=
target android/core/src/main/sqldelight/nz/myinspection/core/db/Inspection.sq tool_uses=1 blob=b6315a01c83185ba6d277d48d98cddc2e1dce327 expected=b6315a01c83185ba6d277d48d98cddc2e1dce327 numstat=24 0 expected_numstat=24 0
target android/core/src/main/sqldelight/nz/myinspection/core/db/Tenancy.sq tool_uses=1 blob=bb76bd7c25cb7f41d5e090a28b5309c77f3546ce expected=bb76bd7c25cb7f41d5e090a28b5309c77f3546ce numstat=8 0 expected_numstat=8 0
frozen_strays=
hook hook_started PreToolUse:Edit id=4b54e7ac-21c1-4345-8ff8-e6bd29eb3a63 exit= outcome= output= at=12/14/2026 15:10:06
hook hook_started PreToolUse:Edit id=e6153378-d4b9-4695-9dfe-50c04d61ec78 exit= outcome= output= at=12/14/2026 15:10:06
hook hook_response PreToolUse:Edit id=e6153378-d4b9-4695-9dfe-50c04d61ec78 exit=0 outcome=success output= at=12/14/2026 15:10:07
hook hook_response PreToolUse:Edit id=4b54e7ac-21c1-4345-8ff8-e6bd29eb3a63 exit=0 outcome=success output= at=12/14/2026 15:10:07
hook hook_started PreToolUse:Edit id=ad57a88c-7cf7-4114-874d-99488d8096a1 exit= outcome= output= at=12/14/2026 15:10:08
hook hook_started PreToolUse:Edit id=487448de-a6f2-4161-abff-12918a57eadf exit= outcome= output= at=12/14/2026 15:10:08
hook hook_response PreToolUse:Edit id=487448de-a6f2-4161-abff-12918a57eadf exit=0 outcome=success output= at=12/14/2026 15:10:09
hook hook_response PreToolUse:Edit id=ad57a88c-7cf7-4114-874d-99488d8096a1 exit=0 outcome=success output= at=12/14/2026 15:10:09
guard_process pid=30552 name=pwsh.exe created=2026-12-14T15:10:06.9949290Z command="C:\Program Files\PowerShell\7\pwsh.exe" -NoProfile -ExecutionPolicy Bypass -File D:/wt/MyInspection/T2-CAP2-DRAFT-DISCARD-SQL/.claude/hooks/guard-frozen.ps1
guard_process pid=21404 name=pwsh.exe created=2026-12-14T15:10:09.0245060Z command="C:\Program Files\PowerShell\7\pwsh.exe" -NoProfile -ExecutionPolicy Bypass -File D:/wt/MyInspection/T2-CAP2-DRAFT-DISCARD-SQL/.claude/hooks/guard-frozen.ps1
```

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
`DraftDiscardQueriesTest` has 3 tests on real SQLite. Of 19 guard mutants, 17 fail a named test. The other two are equivalent under the CHECK of `inspection`.

### Risk
Low. Four new queries on frozen files, under a version review.

### Ownership
Card T2-CAP2-DRAFT-DISCARD-SQL, plan `plans/capture-2.md`.

### Docs
None.
