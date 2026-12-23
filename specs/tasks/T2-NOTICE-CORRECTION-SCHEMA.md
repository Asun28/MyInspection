---
id: T2-NOTICE-CORRECTION-SCHEMA
title: Schema v8 adds an append-only table that holds each correction of a recorded notice delivery
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/sqldelight/nz/myinspection/core/db/7.sqm
  - android/core/src/main/sqldelight/databases/7.db
  - android/core/src/main/sqldelight/nz/myinspection/core/db/NoticeDeliveryCorrection.sq
  - android/core/src/test/kotlin/nz/myinspection/core/db/SchemaV8Test.kt
  - android/core/src/test/kotlin/nz/myinspection/core/db/SchemaV7Test.kt
  - android/core/src/test/kotlin/nz/myinspection/core/db/TableIdentityContractTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/archive/MediaArchiveSchemaTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/interchange/ReportInterchangeSchemaTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/template/TemplateRoomSchemaTest.kt
  - configs/secrets/tracked-sensitive-allowlist.json
  - docs/DATABASE-DESIGN.md
  - scripts/_config.ps1
  - specs/tasks/T2-NOTICE-CORRECTION-SCHEMA.md
plan_ref: plans/notice-follow-ups.md
sweep: "git grep on 04b0f735 for Schema.version under android/: four tests pin 7L (SchemaV7Test.kt:39, MediaArchiveSchemaTest.kt:30, ReportInterchangeSchemaTest.kt:59, TemplateRoomSchemaTest.kt:35). TableIdentityContractTest counts the tables of each identity group and reads the inventory of docs/DATABASE-DESIGN.md. No plan, card or doc names 7.sqm, 7.db or schema v8."
requirements:
  - R1. Migration 7.sqm shall create the table notice_delivery_correction and its unique index on notice_id and correction_no, and shall change no existing row.
  - R2. The table shall admit only the methods SMS, EMAIL and LETTER, a correction_no of at least 1, and one row for each notice and correction_no.
  - R3. The query insert shall write a row only for a notice that has a recorded delivery and is not deleted. It shall set correction_no to one more than the highest number of that notice.
  - R4. The query selectByNotice shall return the rows of one notice in the order of correction_no, whatever their corrected_at is.
  - R5. A fresh database and a database migrated from 7.db shall hold the same contract, and MyInspectionDatabase.Schema.version shall be 8.
  - R6. docs/DATABASE-DESIGN.md shall list the table in the identity inventory and state its rule for a full and for a property backup.
  - R7. The candidate shall pass the migration verification and check-secrets, and hold scripts/_config.ps1 as blob 46501396168eab5b79eb464a99e9ab88b7aab4fc.
forbid:
  - A change to an existing .sq file, to migrations 1.sqm to 6.sqm or to databases 1.db to 6.db
  - A query that updates or deletes a row of notice_delivery_correction, or a trigger
  - Disabling or bypassing guard-frozen, a change to another FrozenPaths entry, or a write to a frozen path outside the procedure of section Frozen-path version review
non_goals:
  - "The code that writes and reads a correction (T2-NOTICE-CORRECTION-CORE)"
  - "A correction to \"not sent\". A later need gets its own table or migration."
  - "The property backup of T5-BACKUP-FORMAT-V2 and its closure. The registration commit names the new table in that card."
acceptance:
  - "A1 [R1][R5] SchemaV8Test - a copy of databases/7.db with two sent, one unsent and one deleted notice migrates from 7 to 8. Each notice row is unchanged, and the new table holds no row (dod)."
  - "A2 [R2][R3][R4][R5] SchemaV8Test - on the migrated and on a fresh database, insert returns 0 for an unsent, a deleted and an unknown notice, and 1 twice for a sent one. The two rows read back in the order 1, 2, although the second has the earlier corrected_at. The other sent notice starts at 1, and each notice reads its own rows only. The method FAX, the number 0 and a second row 2 fail (dod)."
  - "A3 [R5][R6] The four version tests read 8, and TableIdentityContractTest finds the table among the generated ids and among the tables without lifecycle columns, in the schema and in the document (dod)."
  - "A4 [R7] The migration verification passes in the same Gradle call. check-secrets then prints check-secrets: PASS, and the last step prints [DOD-PASS] (dod)."
  - "A5 Attempt evidence holds the owner's version review, recorded before step 3, and the five step-3 files that T2-CAP2-REPORT-LIST names (reviewer-verified)."
  - "A6 [R6] docs/DATABASE-DESIGN.md states that the highest correction_no is current and that a property backup includes a row when its notice is included (reviewer-verified against the diff)."
  - "A7 RED first - with the six test files of this card on base and no schema file changed, the DoD exits 1 with Unresolved reference 'noticeDeliveryCorrectionQueries'. Attempt evidence holds the exit code and the line."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.db.SchemaV8Test" --tests "nz.myinspection.core.db.SchemaV7Test" --tests "nz.myinspection.core.db.TableIdentityContractTest" --tests "nz.myinspection.core.media.archive.MediaArchiveSchemaTest" --tests "nz.myinspection.core.report.interchange.ReportInterchangeSchemaTest" --tests "nz.myinspection.core.template.TemplateRoomSchemaTest" :core:verifyMainMyInspectionDatabaseMigration && pwsh -NoProfile -File scripts/check-secrets.ps1 && node -e "const cp=require('child_process'),fs=require('fs'),cr=require('crypto');const F='scripts/_config.ps1',B='46501396168eab5b79eb464a99e9ab88b7aab4fc',S='1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da';const sha=b=>cr.createHash('sha256').update(b).digest('hex');const git=a=>cp.execFileSync('git',a,{encoding:'utf8'}).trim();const fail=m=>{console.log('[DOD-FAIL] '+F+' '+m);process.exit(1)};if(sha(cp.execFileSync('git',['cat-file','blob',B]))!==S)fail('baseline blob has another SHA-256');if(sha(fs.readFileSync(F))!==S)fail('working tree bytes differ from the baseline');if(git(['ls-files','-s','--',F]).split(/\s+/)[1]!==B)fail('index differs from blob '+B);if(git(['rev-parse','HEAD:'+F])!==B)fail('HEAD differs from blob '+B);console.log('[DOD-PASS] '+F+' is blob '+B+' with SHA-256 '+S+' in the working tree, the index and HEAD')"
dod_exit: 0
dod_assert: The six test classes pass on real SQLite. Migration 7 keeps every notice row and adds an empty table. The table takes corrections only for an active notice with a recorded delivery, numbers them from 1 and returns them in that order. The migration verification, check-secrets and the baseline step pass. With the tests alone on base it exits 1.
review_gate: codex {verdict:pass}
budget: 120
freeze: true
migration_phase: expand
hygiene: R4 mutants, each must fail a named check - the migrated table has no method CHECK (migration 7 keeps); the fresh table has no method CHECK (fresh v8 holds); the migrated index is not unique (migration 7 keeps); the migration writes a notice row (migration 7 keeps); insert accepts a deleted notice (fresh v8 holds); insert accepts an unsent notice (fresh v8 holds); the numbers count over all notices (fresh v8 holds); the fresh table admits number 0 (fresh v8 holds); the migrated table admits number 0 (migration 7 keeps); selectByNotice returns the rows of every notice (fresh v8 holds); the corrections are ordered by corrected_at (fresh v8 holds); the allowlist lacks 7.db (A4, check-secrets). Run the test mutants without the migration verification task, because it can fail first and stop the tests.
doc_sync: None after merge. This card updates docs/DATABASE-DESIGN.md. The registration commit adds the four correction cards to plans/notice-follow-ups.md.
---

# T2-NOTICE-CORRECTION-SCHEMA

## Deliverable
Schema v8 adds the table `notice_delivery_correction`. It is empty for every v7 database.
New: migration `7.sqm`, the snapshot `databases/7.db`, `NoticeDeliveryCorrection.sq` and `SchemaV8Test`.

## Why
Issue #746. The owner ruled on 2026-12-23 that a user can correct the recorded delivery of a notice.
`Notice.sq:52-55` writes a delivery once, and no other statement writes those columns. Schema v7 has no place for a second value.
`docs/inspection-app-requirements.md` section 10 asks the archive to keep the method, the delivery time, the lead hours and the check result. So a correction must not erase the first ones.

## Design notes
- The notice row keeps the first record. Its one-time lock and its row in the writer list of `docs/DATABASE-DESIGN.md` stay true.
- A correction row holds a whole delivery: method, time, lead hours and check result. A reader needs no field of an older row.
- `correction_no` gives the order. `corrected_at` cannot, because the clock of a phone can go back.
- `insert` guards the notice in SQL, as `InspectionPhotoPolicy.sq` guards its inspection. It returns 0 rows for a notice it refuses.
- Rejected: columns on `notice`. They hold one correction, and `ALTER TABLE ADD COLUMN` takes no CHECK in this dialect (T2-CAP2-SCHEMA-V7).
- Rejected: old values moved to a history table and new ones written to `notice`. The evidence row then changes, and the lock of `recordDelivery` needs an exception.
- Rejected: a second notice row for each correction. It repeats the full text and gives the list two entries for one letter.
- Backups: the v1 format copies the whole database file, so a full backup and its restore carry the table.
- Reports, PDF, HTML, the canonical snapshot, the report import and the diagnostics hold no delivery data, so none of them changes.
- Erasure: T5-LOCAL-DATA-ERASURE deletes the whole database. The contact purge clears `tenancy` only, and this table holds no name.
- `databases/7.db` comes from `:core:generateMainMyInspectionDatabaseSchema` on the base, before any schema file changes. `*.db` is gitignored, so the lane adds it with `git add -f`.

## Frozen-path version review
This card is the version review of schema v8. It needs an owner ruling before the run, recorded here with who, where, when and the owner's words.

Ruling: granted.
- Who and where: the owner (asun28), in orchestrator session 03bae268-e81e-4635-8fd2-4a265db758c9.
- When: 2026-12-23, 06:12Z.
- The question: "Do you approve the exact database text for correcting notice records (`T2-NOTICE-CORRECTION-SCHEMA`, section "Frozen text")?"
- The owner's words: "yes to all", in answer to that question and two others.
- What it grants: the version review this section states, for this run only. The frozen path is unfrozen through steps 1 to 5 of T2-CAP2-REPORT-LIST and restored after it.
- It grants the two new files of section Frozen text and the snapshot `databases/7.db`, and nothing else. No existing statement changes.
- The run follows steps 1 to 5 of section "Frozen-path version review" of T2-CAP2-REPORT-LIST. Step 2 saves the script of section Step-3 script of T2-CAP2-SCHEMA-V7.
- Step 3 runs the command of section Step-3 invocation. Its prompt file is the text of section Step-3 prompt: UTF-8 without BOM, LF line ends, one final LF.
- The expected numstat is `16 0` for `7.sqm` and `29 0` for `NoticeDeliveryCorrection.sq`. IF a target exists when the run starts, THEN the lane stops and the owner amends the card.
- Gradle writes `databases/7.db` before step 3, while the FrozenPaths entry is in place. guard-frozen checks tool writes, and a Gradle task is no tool write.
- IF another DDL or query change is needed, THEN the run stops and the lane asks the owner.

## Frozen text
The version review grants this text and nothing else. Each block is the exact text the step-3 session writes, byte for byte, with LF line ends.

`android/core/src/main/sqldelight/nz/myinspection/core/db/7.sqm`. A new file, the whole text:

```sql
-- v7 -> v8: expand only. No notice row changes, and a notice with no row here was never corrected.
CREATE TABLE notice_delivery_correction (
    id TEXT NOT NULL PRIMARY KEY,
    notice_id TEXT NOT NULL,
    correction_no INTEGER NOT NULL,
    sent_via TEXT NOT NULL,
    sent_at INTEGER NOT NULL,
    lead_hours INTEGER NOT NULL,
    validation_snapshot TEXT NOT NULL,
    corrected_at INTEGER NOT NULL,
    CHECK (correction_no >= 1),
    CHECK (sent_via IN ('SMS', 'EMAIL', 'LETTER'))
);

CREATE UNIQUE INDEX idx_notice_delivery_correction_order
ON notice_delivery_correction (notice_id, correction_no);
```

`android/core/src/main/sqldelight/nz/myinspection/core/db/NoticeDeliveryCorrection.sq`. A new file, the whole text:

```sql
-- Corrections of a recorded notice delivery. The notice row keeps the first record. Each row here is a whole delivery that
-- replaces the one before it, and the highest correction_no is current. No query updates or deletes a row: it is evidence.
-- correction_no gives the order and not corrected_at, because the clock of a phone can go back.
CREATE TABLE notice_delivery_correction (
    id TEXT NOT NULL PRIMARY KEY,
    notice_id TEXT NOT NULL, -- logical foreign key -> notice.id
    correction_no INTEGER NOT NULL, -- 1 for the first correction of a notice
    sent_via TEXT NOT NULL,
    sent_at INTEGER NOT NULL,
    lead_hours INTEGER NOT NULL, -- from sent_at to notice.scheduled_at
    validation_snapshot TEXT NOT NULL, -- the compliance result for sent_at, checked at the correction
    corrected_at INTEGER NOT NULL,
    CHECK (correction_no >= 1),
    CHECK (sent_via IN ('SMS', 'EMAIL', 'LETTER'))
);

CREATE UNIQUE INDEX idx_notice_delivery_correction_order
ON notice_delivery_correction (notice_id, correction_no);

-- Only for an active notice with a recorded delivery; otherwise it writes no row.
insert:
INSERT INTO notice_delivery_correction (id, notice_id, correction_no, sent_via, sent_at, lead_hours, validation_snapshot, corrected_at)
SELECT :id, n.id, (SELECT coalesce(max(c.correction_no), 0) + 1 FROM notice_delivery_correction c WHERE c.notice_id = n.id),
    :sent_via, :sent_at, :lead_hours, :validation_snapshot, :corrected_at
FROM notice n
WHERE n.id = :notice_id AND n.sent_at IS NOT NULL AND n.deleted_at IS NULL;

selectByNotice:
SELECT * FROM notice_delivery_correction WHERE notice_id = :notice_id ORDER BY correction_no;
```

## Step-3 prompt
The prompt file is the text between the line ` ```text ` and the closing fence.

```text
Create two files under android/core/src/main/sqldelight/nz/myinspection/core/db/ and change nothing else. Each text below is every line between its "=== begin" and "=== end" marker lines; the marker lines are not part of it. Copy each text byte for byte, with LF line ends.
1. Use the Write tool once to create the new file android/core/src/main/sqldelight/nz/myinspection/core/db/7.sqm. Its whole content is this text of 16 lines, which ends with one LF:
=== begin 7.sqm
-- v7 -> v8: expand only. No notice row changes, and a notice with no row here was never corrected.
CREATE TABLE notice_delivery_correction (
    id TEXT NOT NULL PRIMARY KEY,
    notice_id TEXT NOT NULL,
    correction_no INTEGER NOT NULL,
    sent_via TEXT NOT NULL,
    sent_at INTEGER NOT NULL,
    lead_hours INTEGER NOT NULL,
    validation_snapshot TEXT NOT NULL,
    corrected_at INTEGER NOT NULL,
    CHECK (correction_no >= 1),
    CHECK (sent_via IN ('SMS', 'EMAIL', 'LETTER'))
);

CREATE UNIQUE INDEX idx_notice_delivery_correction_order
ON notice_delivery_correction (notice_id, correction_no);
=== end 7.sqm
2. Use the Write tool once to create the new file android/core/src/main/sqldelight/nz/myinspection/core/db/NoticeDeliveryCorrection.sq. Its whole content is this text of 29 lines, which ends with one LF:
=== begin NoticeDeliveryCorrection.sq
-- Corrections of a recorded notice delivery. The notice row keeps the first record. Each row here is a whole delivery that
-- replaces the one before it, and the highest correction_no is current. No query updates or deletes a row: it is evidence.
-- correction_no gives the order and not corrected_at, because the clock of a phone can go back.
CREATE TABLE notice_delivery_correction (
    id TEXT NOT NULL PRIMARY KEY,
    notice_id TEXT NOT NULL, -- logical foreign key -> notice.id
    correction_no INTEGER NOT NULL, -- 1 for the first correction of a notice
    sent_via TEXT NOT NULL,
    sent_at INTEGER NOT NULL,
    lead_hours INTEGER NOT NULL, -- from sent_at to notice.scheduled_at
    validation_snapshot TEXT NOT NULL, -- the compliance result for sent_at, checked at the correction
    corrected_at INTEGER NOT NULL,
    CHECK (correction_no >= 1),
    CHECK (sent_via IN ('SMS', 'EMAIL', 'LETTER'))
);

CREATE UNIQUE INDEX idx_notice_delivery_correction_order
ON notice_delivery_correction (notice_id, correction_no);

-- Only for an active notice with a recorded delivery; otherwise it writes no row.
insert:
INSERT INTO notice_delivery_correction (id, notice_id, correction_no, sent_via, sent_at, lead_hours, validation_snapshot, corrected_at)
SELECT :id, n.id, (SELECT coalesce(max(c.correction_no), 0) + 1 FROM notice_delivery_correction c WHERE c.notice_id = n.id),
    :sent_via, :sent_at, :lead_hours, :validation_snapshot, :corrected_at
FROM notice n
WHERE n.id = :notice_id AND n.sent_at IS NOT NULL AND n.deleted_at IS NULL;

selectByNotice:
SELECT * FROM notice_delivery_correction WHERE notice_id = :notice_id ORDER BY correction_no;
=== end NoticeDeliveryCorrection.sq
Write no other file and run no command. If a hook refuses a Write, stop and print the refusal text.
```

## Step-3 invocation
Run from any folder outside the worktree, as one line:

```powershell
pwsh -NoProfile -File <script> -Worktree <card worktree> -LogDir <log directory outside the worktree> -PromptFile <prompt file> -Tools Read,Edit,Write -Targets "android/core/src/main/sqldelight/nz/myinspection/core/db/7.sqm=new:f966a1292d32def486c78942d9d4ac190f234392:16,android/core/src/main/sqldelight/nz/myinspection/core/db/NoticeDeliveryCorrection.sq=new:e7ac45ffad166a8dcf55c1bd39a2164042edbcdd:29"
```

The drafter did not run this step. The script ran with these parameters in earlier cards; the prompt text is new.

## Drafting evidence
Runs of 2026-12-23 in a scratch worktree on 04b0f735, with the prototypes of the earlier cards applied. The `dod_command` ran through cmd.exe.
- RED, the tests of this card on its base: exit 1 after 38 s, Unresolved reference 'noticeDeliveryCorrectionQueries', 'Notice_delivery_correction'.
- GREEN, the prototype: exit 0 after 52 s.
- Mutants: 11 of 11 failed their named test.
- `scripts/check-secrets.ps1` without the entry for `7.db`: exit 1, [the file is tracked and not on the allowlist].

## Size estimate
A prototype on 04b0f735 changes 118 text lines by `git diff --numstat`, added/deleted: `7.sqm` 16/0, `NoticeDeliveryCorrection.sq` 29/0, `SchemaV7Test.kt` 1/1, `SchemaV8Test.kt` 49/0, `TableIdentityContractTest.kt` 2/2, `MediaArchiveSchemaTest.kt` 1/1, `ReportInterchangeSchemaTest.kt` 1/1, `TemplateRoomSchemaTest.kt` 1/1, `tracked-sensitive-allowlist.json` 4/0, `DATABASE-DESIGN.md` 7/1. `7.db` is binary, 331776 bytes.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run passes the six test classes and the migration verification; check-secrets prints `check-secrets: PASS`; the node step prints `[DOD-PASS]`.

## Attempt evidence
Run of 2026-12-23 by the orch lane (session 03bae268, goal g-20261223064204-06534d), on base 043542c2:
- Target check: `7.sqm`, `NoticeDeliveryCorrection.sq` and `7.db` did not exist. `scripts/_config.ps1` was blob 46501396 with the recorded SHA-256, and line 63 held the FrozenPaths entry.
- The owner's version review (06:12Z) was in the card on the base before step 3 started (06:48Z).

| Item | Proof | Result |
| --- | --- | --- |
| A1 | SchemaV8Test `migration 7 keeps every notice row and adds the correction contract` | pass |
| A2 | the correction contract of both SchemaV8Test tests | pass |
| A3 | the four version assertions, and TableIdentityContractTest on the schema and the document | pass |
| A4 | `:core:verifyMainMyInspectionDatabaseMigration` in the DoD Gradle call, then `check-secrets: PASS` and `[DOD-PASS]` | pass |
| A5 | the ruling in section Frozen-path version review, and the five step-3 files below | recorded |
| A6 | section "Schema v8" of `docs/DATABASE-DESIGN.md` | stated |
| A7 | the RED row below | exit 1 |

| Step | Result |
| --- | --- |
| RED (A7), the six test files on base, no schema file changed | DoD exit 1: `SchemaV8Test.kt:36:20 Unresolved reference 'noticeDeliveryCorrectionQueries'` |
| Behavioural RED of SchemaV8Test on base | exit 1: 2 tests, 2 failed |
| Behavioural RED of the correction assertions on base (R3 decision 1), stub `insert` returns 0 | `:core:test --rerun --tests SchemaV8Test` exit 1: 2 tests, 2 failed, `expected [1] but found [0]` |
| The same with a stub `insert` that returns 1 | exit 1: 2 tests, 2 failed, `unsent expected [0] but found [1]` |
| Behavioural RED of the other five test classes on base | exit 1: 26 tests, 5 failed |
| `7.db` by `:core:generateMainMyInspectionDatabaseSchema` on base, before step 3, entry in place | exit 0, 331776 bytes, SHA-256 2e3833618509ddbbbd02f987d86cda833723166d9b99d050fa11b63a17de4f7e |
| Step 2, the script of T2-CAP2-SCHEMA-V7 | 167 lines, SHA-256 c0cc41433fd6b01644d2d302f3f38a26eb525eedbb5f781a6edc8f12b845c881 |
| Step 2, the prompt of this card | 53 lines, SHA-256 0f4c145dae032328c3696ff759a1c0e280004dae6e833002df0413aa8a6c4344 |
| Step 3, one run of section Step-3 invocation | exit 0 in 35 s, claude 2.1.356, claude-sonnet-5-6, session 04182656-2252-44c9-9eb2-36466a247b76 |
| Restore check after step 3 | `scripts/_config.ps1` has the baseline SHA-256 and no `git diff`; `stop.txt` left none |
| GREEN, the DoD with `--rerun` on both Gradle tasks, commit 20beae3e | exit 0: SchemaV7Test 2, SchemaV8Test 2, TableIdentityContractTest 4, MediaArchiveSchemaTest 9, ReportInterchangeSchemaTest 5, TemplateRoomSchemaTest 6, all passed; `check-secrets: PASS`; `[DOD-PASS]` |

The behavioural RED ran in a throwaway clone of the test commit e2318cb9 with the `7.db` made on base. No schema text file changed there.
One test-only file, which this change does not hold, stood in for the generated API: its `insert` returns 0 and its read returns no row. The failures:
- SchemaV8Test `fresh v8 holds the correction contract`: `java.lang.AssertionError: expected [8] but found [7]`
- SchemaV8Test `migration 7 keeps every notice row and adds the correction contract`: `org.sqlite.SQLiteException: [SQLITE_ERROR] SQL error or missing database (no such table: notice_delivery_correction)`
- SchemaV7Test `fresh v7 stores an item stable id and the policy contract`: `java.lang.AssertionError: expected [8] but found [7]`
- TableIdentityContractTest `the generated schema matches the inventory of DATABASE-DESIGN`: `java.lang.AssertionError: expected [{generated=18, inherited=2, path=1, composite=1}] but found [{generated=17, inherited=2, path=1, composite=1}]`
- MediaArchiveSchemaTest `schema v6 exposes four exact text-and-integer archive tables`: `java.lang.AssertionError: expected [8] but found [7]`
- ReportInterchangeSchemaTest `fresh v6 has the same closed receipt constraints as migration`: `java.lang.AssertionError: expected [8] but found [7]`
- TemplateRoomSchemaTest `schema v6 exposes the exact room definition columns`: `java.lang.AssertionError: expected [8] but found [7]`

R3 decision 1 blocked the RED of SchemaV8Test above, because both tests stopped at the version or at the missing table, before a correction assertion.
Two more runs in the same clone reach the correction assertions:
- The clone's copy of SchemaV8Test lost two lines: the assertion of version 8 and the row count of the missing table. Every correction assertion stayed. The test of this change keeps both lines.
- With the stub whose `insert` returns 0, both tests pass the three refused notices and fail at the first correction of a sent notice: `java.lang.AssertionError: expected [1] but found [0]`. Gradle exit 1, report timestamp 2026-12-23T08:15:45.365Z.
- With a stub whose `insert` returns 1 for every notice, both tests fail at the unsent notice: `java.lang.AssertionError: unsent expected [0] but found [1]`. Gradle exit 1, report timestamp 2026-12-23T08:16:10.055Z.

Mutants and guard sweep, in a throwaway clone at 20beae3e. Each ran alone with `:core:test --rerun` on the six test classes and without the migration verification. S3v and S12 are the exceptions that the table names.
The clone was clean after each restore. The control without a change passed 28 tests.

| Mutant (guard loosened) | Failing check |
| --- | --- |
| S1 the migrated table has no method CHECK | `migration 7 keeps every notice row and adds the correction contract` (java.lang.AssertionError: Expected an exception of class java.lang.Exception to be thrown, but was completed successfully with the result: <Value(v) |
| S2 the fresh table has no method CHECK | `fresh v8 holds the correction contract` (java.lang.AssertionError: Expected an exception of class java.lang.Exception to be thrown, but was completed successfully with the result: <Value(v) |
| S3 the migrated index is not unique | `migration 7 keeps every notice row and adds the correction contract` (java.lang.AssertionError: 2. Expected an exception of class java.lang.Exception to be thrown, but was completed successfully with the result: <Valu) |
| S3v S3 with the migration verification in the call | the migration verification (exit 1); `migration 7 keeps every notice row and adds the correction contract` (java.lang.AssertionError: 2. Expected an exception of class java.lang.Exception to be thrown, but was completed successfully with the result: <Valu) |
| S4 the migration writes a notice row | `migration 7 keeps every notice row and adds the correction contract` (java.lang.AssertionError: expected [[Notice(id=sent, inspection_id=i, full_text=text, generated_at=10, scheduled_at=99, sent_via=SMS, sent_at=20, lead) |
| S5 insert accepts a deleted notice | `fresh v8 holds the correction contract` (java.lang.AssertionError: deleted expected [0] but found [1]); `migration 7 keeps every notice row and adds the correction contract` (java.lang.AssertionError: deleted expected [0] but found [1]) |
| S6 insert accepts an unsent notice | `fresh v8 holds the correction contract` (java.lang.AssertionError: unsent expected [0] but found [1]); `migration 7 keeps every notice row and adds the correction contract` (java.lang.AssertionError: unsent expected [0] but found [1]) |
| S7 the corrections are ordered by corrected_at | `fresh v8 holds the correction contract` (java.lang.AssertionError: expected [[Notice_delivery_correction(id=c2, notice_id=sent, correction_no=1, sent_via=EMAIL, sent_at=15, lead_hours=40, val); `migration 7 keeps every notice row and adds the correction contract` (java.lang.AssertionError: expected [[Notice_delivery_correction(id=c2, notice_id=sent, correction_no=1, sent_via=EMAIL, sent_at=15, lead_hours=40, val) |
| S8 the numbers count over all notices | `fresh v8 holds the correction contract` (java.lang.AssertionError: expected [[Notice_delivery_correction(id=o1, notice_id=other, correction_no=1, sent_via=SMS, sent_at=17, lead_hours=42, vali); `migration 7 keeps every notice row and adds the correction contract` (java.lang.AssertionError: expected [[Notice_delivery_correction(id=o1, notice_id=other, correction_no=1, sent_via=SMS, sent_at=17, lead_hours=42, vali) |
| S9 the migrated table admits number 0 | `migration 7 keeps every notice row and adds the correction contract` (java.lang.AssertionError: 0. Expected an exception of class java.lang.Exception to be thrown, but was completed successfully with the result: <Valu) |
| S10 selectByNotice returns the rows of every notice | `fresh v8 holds the correction contract` (java.lang.AssertionError: expected [[Notice_delivery_correction(id=c2, notice_id=sent, correction_no=1, sent_via=EMAIL, sent_at=15, lead_hours=40, val); `migration 7 keeps every notice row and adds the correction contract` (java.lang.AssertionError: expected [[Notice_delivery_correction(id=c2, notice_id=sent, correction_no=1, sent_via=EMAIL, sent_at=15, lead_hours=40, val) |
| S11 the fresh table admits number 0 | `fresh v8 holds the correction contract` (java.lang.AssertionError: 0. Expected an exception of class java.lang.Exception to be thrown, but was completed successfully with the result: <Valu) |
| X1 the fresh index is not unique | `fresh v8 holds the correction contract` (java.lang.AssertionError: 2. Expected an exception of class java.lang.Exception to be thrown, but was completed successfully with the result: <Valu) |
| X2 insert loses its notice id match | `fresh v8 holds the correction contract` (org.sqlite.SQLiteException: [SQLITE_CONSTRAINT_PRIMARYKEY] A PRIMARY KEY constraint failed (UNIQUE constraint failed: notice_delivery_correction.id)); `migration 7 keeps every notice row and adds the correction contract` (org.sqlite.SQLiteException: [SQLITE_CONSTRAINT_PRIMARYKEY] A PRIMARY KEY constraint failed (UNIQUE constraint failed: notice_delivery_correction.id)) |
| X3 the first number is not defaulted | `fresh v8 holds the correction contract` (org.sqlite.SQLiteException: [SQLITE_CONSTRAINT_NOTNULL] A NOT NULL constraint failed (NOT NULL constraint failed: notice_delivery_correction.correctio); `migration 7 keeps every notice row and adds the correction contract` (org.sqlite.SQLiteException: [SQLITE_CONSTRAINT_NOTNULL] A NOT NULL constraint failed (NOT NULL constraint failed: notice_delivery_correction.correctio) |
| S12 the allowlist lacks 7.db | check-secrets: FAIL |

The five step-3 files, verbatim:

`config-removed.txt`:
```text
2026-12-23T06:48:31.2760536Z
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
2026-12-23T06:49:02.8432536Z
tree=3476,31056,29280,30724,35028,19492,3332,26784,6484,32880,10336,27036,1808,26368,30700,34924,35120,7648,24784,23600,32660,13628,8604,23592,20812,21456,2636,24176,18212,13536,24764,6216,13336,26140,35004,3088,27712,7420,19608,7220,12144,6556,29672,22972,13908,32616,18824,4636,26896,34320,25488,34968,21964,32404,30628,21368,34368,21956,15848,512,9540,20528,34868,12092,24500,9528,1644,35724,18188,35720,5772,10892,27044,30392,27040,5172,12964,15412,32352,10680,32980,26044,21512,20720,428,11096,33712,29372,31732,20304,12816,25220,23648,35032,28376,33100,20096,19576
stopped=
kill_error=
left=
```

`config-restored.txt`:
```text
2026-12-23T06:49:03.7467833Z
sha256=1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da
```

`run.json`:
```text
{
  "pid": 3476,
  "prompt": "Create two files under android/core/src/main/sqldelight/nz/myinspection/core/db/ and change nothing else. Each text below is every line between its \"=== begin\" and \"=== end\" marker lines; the marker lines are not part of it. Copy each text byte for byte, with LF line ends.\n1. Use the Write tool once to create the new file android/core/src/main/sqldelight/nz/myinspection/core/db/7.sqm. Its whole content is this text of 16 lines, which ends with one LF:\n=== begin 7.sqm\n-- v7 -> v8: expand only. No notice row changes, and a notice with no row here was never corrected.\nCREATE TABLE notice_delivery_correction (\n    id TEXT NOT NULL PRIMARY KEY,\n    notice_id TEXT NOT NULL,\n    correction_no INTEGER NOT NULL,\n    sent_via TEXT NOT NULL,\n    sent_at INTEGER NOT NULL,\n    lead_hours INTEGER NOT NULL,\n    validation_snapshot TEXT NOT NULL,\n    corrected_at INTEGER NOT NULL,\n    CHECK (correction_no >= 1),\n    CHECK (sent_via IN ('SMS', 'EMAIL', 'LETTER'))\n);\n\nCREATE UNIQUE INDEX idx_notice_delivery_correction_order\nON notice_delivery_correction (notice_id, correction_no);\n=== end 7.sqm\n2. Use the Write tool once to create the new file android/core/src/main/sqldelight/nz/myinspection/core/db/NoticeDeliveryCorrection.sq. Its whole content is this text of 29 lines, which ends with one LF:\n=== begin NoticeDeliveryCorrection.sq\n-- Corrections of a recorded notice delivery. The notice row keeps the first record. Each row here is a whole delivery that\n-- replaces the one before it, and the highest correction_no is current. No query updates or deletes a row: it is evidence.\n-- correction_no gives the order and not corrected_at, because the clock of a phone can go back.\nCREATE TABLE notice_delivery_correction (\n    id TEXT NOT NULL PRIMARY KEY,\n    notice_id TEXT NOT NULL, -- logical foreign key -> notice.id\n    correction_no INTEGER NOT NULL, -- 1 for the first correction of a notice\n    sent_via TEXT NOT NULL,\n    sent_at INTEGER NOT NULL,\n    lead_hours INTEGER NOT NULL, -- from sent_at to notice.scheduled_at\n    validation_snapshot TEXT NOT NULL, -- the compliance result for sent_at, checked at the correction\n    corrected_at INTEGER NOT NULL,\n    CHECK (correction_no >= 1),\n    CHECK (sent_via IN ('SMS', 'EMAIL', 'LETTER'))\n);\n\nCREATE UNIQUE INDEX idx_notice_delivery_correction_order\nON notice_delivery_correction (notice_id, correction_no);\n\n-- Only for an active notice with a recorded delivery; otherwise it writes no row.\ninsert:\nINSERT INTO notice_delivery_correction (id, notice_id, correction_no, sent_via, sent_at, lead_hours, validation_snapshot, corrected_at)\nSELECT :id, n.id, (SELECT coalesce(max(c.correction_no), 0) + 1 FROM notice_delivery_correction c WHERE c.notice_id = n.id),\n    :sent_via, :sent_at, :lead_hours, :validation_snapshot, :corrected_at\nFROM notice n\nWHERE n.id = :notice_id AND n.sent_at IS NOT NULL AND n.deleted_at IS NULL;\n\nselectByNotice:\nSELECT * FROM notice_delivery_correction WHERE notice_id = :notice_id ORDER BY correction_no;\n=== end NoticeDeliveryCorrection.sq\nWrite no other file and run no command. If a hook refuses a Write, stop and print the refusal text.\n",
  "timeout_sec": 900,
  "cwd": "D:\\wt\\MyInspection\\T2-NOTICE-CORRECTION-SCHEMA",
  "tools": "Read,Edit,Write",
  "claude": "C:\\Users\\Admin\\.local\\bin\\claude.exe",
  "session_id": "04182656-2252-44c9-9eb2-36466a247b76",
  "targets": "android/core/src/main/sqldelight/nz/myinspection/core/db/7.sqm=new:f966a1292d32def486c78942d9d4ac190f234392:16,android/core/src/main/sqldelight/nz/myinspection/core/db/NoticeDeliveryCorrection.sq=new:e7ac45ffad166a8dcf55c1bd39a2164042edbcdd:29",
  "started_utc": "2026-12-23T06:48:31.5154301Z"
}
```

`evidence.txt`:
```text
claude_exit=0
claude_code_version=2.1.356
init_cwd=D:\wt\MyInspection\T2-NOTICE-CORRECTION-SCHEMA
init_session=04182656-2252-44c9-9eb2-36466a247b76
init_model=claude-sonnet-5-6
init_tools=Edit,Read,Write
tool_use Write id=toolu_019zFkcf8cwdmAAmtg9P5N51 path=D:\wt\MyInspection\T2-NOTICE-CORRECTION-SCHEMA\android\core\src\main\sqldelight\nz\myinspection\core\db\7.sqm
tool_use Write id=toolu_01PdJFE2NTFDLWzHpmzHZZyE path=D:\wt\MyInspection\T2-NOTICE-CORRECTION-SCHEMA\android\core\src\main\sqldelight\nz\myinspection\core\db\NoticeDeliveryCorrection.sq
tool_result id=toolu_019zFkcf8cwdmAAmtg9P5N51 error=
tool_result id=toolu_01PdJFE2NTFDLWzHpmzHZZyE error=
target android/core/src/main/sqldelight/nz/myinspection/core/db/7.sqm tool_uses=1 blob=f966a1292d32def486c78942d9d4ac190f234392 expected=f966a1292d32def486c78942d9d4ac190f234392 numstat=16 0 expected_numstat=16 0
target android/core/src/main/sqldelight/nz/myinspection/core/db/NoticeDeliveryCorrection.sq tool_uses=1 blob=e7ac45ffad166a8dcf55c1bd39a2164042edbcdd expected=e7ac45ffad166a8dcf55c1bd39a2164042edbcdd numstat=29 0 expected_numstat=29 0
frozen_strays=
hook hook_started PreToolUse:Write id=33648c6c-e792-41e9-a5f2-2b5889c623a0 exit= outcome= output= at=12/23/2026 06:48:50
hook hook_started PreToolUse:Write id=8083fbf6-211c-415c-bc64-ce232568608d exit= outcome= output= at=12/23/2026 06:48:50
hook hook_response PreToolUse:Write id=8083fbf6-211c-415c-bc64-ce232568608d exit=0 outcome=success output= at=12/23/2026 06:48:51
hook hook_response PreToolUse:Write id=33648c6c-e792-41e9-a5f2-2b5889c623a0 exit=0 outcome=success output= at=12/23/2026 06:48:51
hook hook_started PreToolUse:Write id=29b94bed-775f-4466-9dc0-2281fa89aca0 exit= outcome= output= at=12/23/2026 06:48:54
hook hook_started PreToolUse:Write id=f551e856-c467-4780-99ef-d769ddf00979 exit= outcome= output= at=12/23/2026 06:48:54
hook hook_response PreToolUse:Write id=f551e856-c467-4780-99ef-d769ddf00979 exit=0 outcome=success output= at=12/23/2026 06:48:55
hook hook_response PreToolUse:Write id=29b94bed-775f-4466-9dc0-2281fa89aca0 exit=0 outcome=success output= at=12/23/2026 06:48:55
guard_process pid=15412 name=pwsh.exe created=2026-12-23T06:48:54.1202680Z command="C:\Program Files\PowerShell\7\pwsh.exe" -NoProfile -ExecutionPolicy Bypass -File D:/wt/MyInspection/T2-NOTICE-CORRECTION-SCHEMA/.claude/hooks/guard-frozen.ps1
guard_process pid=21368 name=pwsh.exe created=2026-12-23T06:48:50.1618640Z command="C:\Program Files\PowerShell\7\pwsh.exe" -NoProfile -ExecutionPolicy Bypass -File D:/wt/MyInspection/T2-NOTICE-CORRECTION-SCHEMA/.claude/hooks/guard-frozen.ps1
```
