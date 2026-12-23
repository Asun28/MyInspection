---
id: T5-BACKUP-ASSET-PATHS-SQL
title: Photo.sq gains selectActiveAssetPaths, which lists each file that an active photo or audio row names
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq
  - android/core/src/test/kotlin/nz/myinspection/core/db/PhotoReferenceQueryTest.kt
  - scripts/_config.ps1
  - specs/tasks/T5-BACKUP-ASSET-PATHS-SQL.md
plan_ref: plans/backup-restore.md
requirements:
  - R1. selectActiveAssetPaths shall return the rel_path of each photo row and each audio row whose deleted_at is NULL, each path once, in path order.
  - R2. selectActiveAssetPaths shall read no room and no inspection, so a photo of a deleted room or a discarded draft is in the list.
  - R3. The candidate shall pass :core:verifyMainMyInspectionDatabaseMigration and check-secrets, and hold scripts/_config.ps1 as blob 46501396168eab5b79eb464a99e9ab88b7aab4fc.
forbid:
  - A change to an existing statement of Photo.sq, to another .sq or .sqm file, or to databases/
  - Disabling or bypassing guard-frozen, or a write to a frozen path outside the procedure of section Frozen-path version review
non_goals:
  - "The caller: T5-BACKUP-SNAPSHOT"
  - "The paths of report PDFs. Format v1 has no place for them."
  - "A list for one property: T5-PROPERTY-SNAPSHOT-CLOSURE"
acceptance:
  - "A1 [R1] PhotoReferenceQueryTest - two photos on one path, a photo and an audio row on other paths, and one deleted row of each kind give three paths in path order (dod)."
  - "A2 [R2] In the same test the draft of one photo is discarded and its room is deleted, and its path is in the list (dod)."
  - "A3 [R3] The migration verification, check-secrets and the node baseline step pass in the same DoD (dod)."
  - "A4 Attempt evidence holds the owner's version review, recorded before any lane started, including RED, and the five step-3 files that T2-CAP2-REPORT-LIST names (reviewer-verified)."
  - "A5 RED first - with the new test on the base of this card, the DoD exits 1 with Unresolved reference 'selectActiveAssetPaths'. A stub is not possible, because the statement stands in a frozen file. Attempt evidence holds the exit code and the line."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.db.PhotoReferenceQueryTest" :core:verifyMainMyInspectionDatabaseMigration && pwsh -NoProfile -File scripts/check-secrets.ps1 && node -e "const cp=require('child_process'),fs=require('fs'),cr=require('crypto');const F='scripts/_config.ps1',B='46501396168eab5b79eb464a99e9ab88b7aab4fc',S='1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da';const sha=b=>cr.createHash('sha256').update(b).digest('hex');const git=a=>cp.execFileSync('git',a,{encoding:'utf8'}).trim();const fail=m=>{console.log('[DOD-FAIL] '+F+' '+m);process.exit(1)};if(sha(cp.execFileSync('git',['cat-file','blob',B]))!==S)fail('baseline blob has another SHA-256');if(sha(fs.readFileSync(F))!==S)fail('working tree bytes differ from the baseline');if(git(['ls-files','-s','--',F]).split(/\s+/)[1]!==B)fail('index differs from blob '+B);if(git(['rev-parse','HEAD:'+F])!==B)fail('HEAD differs from blob '+B);console.log('[DOD-PASS] '+F+' is blob '+B+' with SHA-256 '+S+' in the working tree, the index and HEAD')"
dod_exit: 0
dod_assert: PhotoReferenceQueryTest passes on real SQLite - the query lists the path of each active photo and audio row once, in path order, whatever its room or inspection. The migration verification, check-secrets and the baseline step pass. With the test alone on base it exits 1.
review_gate: codex {verdict:pass}
budget: 120
freeze: true
hygiene: R4 mutants, each must fail the new test - deleted photos are listed (A1); deleted audio is listed (A1); audio is left out (A1); a shared path is listed twice (A1); the order is descending (A1); a deleted room hides its photo (A2)
doc_sync: None after merge.
---

# T5-BACKUP-ASSET-PATHS-SQL

**This card changes a frozen path. The owner approved the exact text of section Frozen text on 2026-12-24, before any lane started. Section Frozen-path version review holds the ruling.**

## Deliverable
`Photo.sq` gains `selectActiveAssetPaths`: each file that an active photo or audio row names, once, in path order.
The run uses a query-only exception to the freeze of `android/core/src/main/sqldelight/`. Section Frozen-path version review holds it.

## Why
A full backup must hold each file that the database names, and a restore must compare the two (ADR-0006, section 4).
No query lists them on 5ab15e5f:
- `selectByRoomInstance` needs a room, and `selectActive` of the inspections leaves out discarded drafts. A photo of such a draft keeps its file and its active row.
- `selectActiveAssetsByPropertyAndContentHash` needs a hash, and `orphanedAssets` lists only paths without an active row.
A list of the files in the media folder is no replacement. It does not show a photo whose file is missing.
The query also lists a photo that T5-LOCAL-MEDIA-RETENTION archived. The owner ruled on 2026-12-24 that a new backup leaves such a photo out. A later card of `plans/backup-restore.md` does that, and this query does not change for it.

## Design notes
- The row's own `deleted_at` is the only liveness condition, as in `orphanedAssets` and `hasActiveReferenceToRelPath`.
- No code writes audio rows yet. The query names them, so that a later version cannot leave recordings out of a backup without a failed test.
- `UNION` removes double paths. `EXPLAIN QUERY PLAN` on SQLite 3.51.3 scans `idx_photo_active_rel_path` and the audio table once each.
- The statement goes at the end of the file, after `hasActiveReferenceToRelPath`. No existing statement changes.

## Frozen-path version review
This card is a query-only version review of `Photo.sq`.

Ruling:
- Who and where: the owner, in the orchestrating session.
- When: 2026-12-24 (New Zealand time), before any lane started.
- The question as asked: "Approve the one new read-only query `selectActiveAssetPaths` in the frozen file `Photo.sq`?" It was one of several numbered questions, and its recommendation was yes.
- The owner's words: "yes to all".
- What it grants: a freeze exception for the query and its comment in section Frozen text, for one run, and nothing else. If one byte of that text must change, the owner rules again.
- No table, column, index or existing statement changes. No `.sqm` file or snapshot changes. The schema version stays 8.
- The run follows steps 1 to 5 of section "Frozen-path version review" of T2-CAP2-REPORT-LIST. Step 2 saves the script of section Step-3 script of T2-CAP2-SCHEMA-V7.
- Step 3 runs the command of section Step-3 invocation. Its prompt file is the text of section Step-3 prompt: UTF-8 without BOM, LF line ends, one final LF.
- The expected numstat is `9 0` for `Photo.sq`. If the file is not blob 98b5edf283d9aef74d5c6cc84a6ecdc62f296cbb when the run starts, the implementer stops and the owner amends the card.
- The test change is in place from step 1. Step 5 writes no file and runs the DoD.
- If the work shows that another statement is necessary, the run stops and the implementer asks the owner.

## Frozen text
The version review grants this text and nothing else, byte for byte, with LF line ends.

`android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq`. Appended after the last statement, `hasActiveReferenceToRelPath:`:

```sql

-- Each path that an active photo or audio row names, once, in path order. A full backup reads it to find the files of the app.
-- Only the row's own deleted_at decides liveness, as in orphanedAssets. A photo of a deleted room or a discarded draft is in the
-- list, and so is an archived photo, whose file is gone.
selectActiveAssetPaths:
SELECT rel_path FROM photo WHERE deleted_at IS NULL
UNION
SELECT rel_path FROM audio WHERE deleted_at IS NULL
ORDER BY rel_path;
```

## Step-3 prompt
The prompt file is the text between the line ` ```text ` and the closing fence.

```text
Change one file, android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq, and nothing else. The text below is every line between its "=== begin" and "=== end" marker lines; the marker lines are not part of it. Copy the text byte for byte, with LF line ends.
Use the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq. After its last line, ");" of hasActiveReferenceToRelPath, append these 9 lines. The first of them is an empty line, and the file then ends with one LF:
=== begin Photo.sq

-- Each path that an active photo or audio row names, once, in path order. A full backup reads it to find the files of the app.
-- Only the row's own deleted_at decides liveness, as in orphanedAssets. A photo of a deleted room or a discarded draft is in the
-- list, and so is an archived photo, whose file is gone.
selectActiveAssetPaths:
SELECT rel_path FROM photo WHERE deleted_at IS NULL
UNION
SELECT rel_path FROM audio WHERE deleted_at IS NULL
ORDER BY rel_path;
=== end Photo.sq
Write no other file and run no command. If a hook refuses a Write or an Edit, stop and print the refusal text.
```

## Step-3 invocation
Run from any folder outside the worktree, as one line:

```powershell
pwsh -NoProfile -File <script> -Worktree <card worktree> -LogDir <log directory outside the worktree> -PromptFile <prompt file> -Tools Read,Edit -Targets "android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq=98b5edf283d9aef74d5c6cc84a6ecdc62f296cbb:82ddfa177bfb916478d520b0f85321879fa89c03:9"
```

The drafter did not run this step. The script ran with these parameters in earlier cards. The prompt text differs from the trial of T2-PHOTO-COMPENSATION-REFERENCES-SQL only in the appended text and the line it follows.

## Drafting evidence
Runs of 2026-12-24 on the prototype of 5ab15e5f: the Kotlin 2.4.10 compiler and TestNG on the compiled classes of :core, without Gradle. The mutants stood in the generated class by hand. The `dod_command` was not run.
- `:core:generateMainMyInspectionDatabaseInterface` with this statement ended with exit code 0. The class that it wrote passed the new test and the two tests before it.
- Mutants: 6 of 6 failed the new test.
- After that run only the comment above the statement changed. The migration verification and the RED run were not run.

## Size estimate
A prototype on 5ab15e5f changes 25 lines by `git diff --numstat`, added/deleted: `Photo.sq` 9/0, `PhotoReferenceQueryTest.kt` 15/1.
The budget of 120 is the stop limit of the owner. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: every test of `PhotoReferenceQueryTest` passes, the migration verification passes, check-secrets prints `check-secrets: PASS`, and the node step prints `[DOD-PASS]`.

## Attempt evidence
Run of 2026-12-24 (New Zealand time) by the orch lane (session 03bae268, goal g-20261223221400-cefe67), on base bbfcd006:
- Target check on bbfcd006: `Photo.sq` is blob 98b5edf283d9aef74d5c6cc84a6ecdc62f296cbb. `scripts/_config.ps1` is blob 46501396 with the recorded SHA-256.
- The owner's ruling of section Frozen-path version review was in the card on base bbfcd006, before the lane started and before RED.

| Step | Result |
| --- | --- |
| RED (A5), the new test alone on base, commit 0c80fafc | DoD exit 1 in 135 s: `PhotoReferenceQueryTest.kt:71:99 Unresolved reference 'selectActiveAssetPaths'` |
| Behavioural RED, the same test against a test-only Kotlin stub that returns the rows of `orphanedAssets`, not committed | `:core:test --rerun` exit 1: 3 tests, 1 failed, `expected [[audio/p/a.m4a, photos/p/b.jpg, photos/p/c.jpg]] but found [[photos/p/removed.jpg]]` |
| Step 2, script of section Step-3 script of T2-CAP2-SCHEMA-V7 | 167 lines, SHA-256 c0cc41433fd6b01644d2d302f3f38a26eb525eedbb5f781a6edc8f12b845c881 |
| Step 2, prompt of section Step-3 prompt | 14 lines, SHA-256 6dd73da5b32c87e961904b5dffb83daa5edbf324f146d9773597994a88833162; its text equals section Frozen text |
| Step 3, command of section Step-3 invocation | exit 0 in 100 s; claude 2.1.357, claude-sonnet-5-6, session 1543b4f6-8372-499c-a0cc-dd9b307fec93 |
| Check after step 3 | `Photo.sq` is blob 82ddfa177bfb916478d520b0f85321879fa89c03, numstat `9 0`; `scripts/_config.ps1` SHA-256 1159885c...d9da, no `git diff` |
| GREEN DoD on f7d1ea5b | exit 0 in 119 s: PhotoReferenceQueryTest 3 tests, 0 failed; migration verification passed; `check-secrets: PASS`; `[DOD-PASS]` |

| Item | Proof | Result |
| --- | --- | --- |
| A1 | PhotoReferenceQueryTest `each path of an active photo or audio row is listed once, in path order, whatever its room or inspection` | pass |
| A2 | the same test: the draft of `photos/p/c.jpg` is discarded and its room is deleted | pass |
| A3 | the GREEN DoD row | pass |
| A4 | the ruling in section Frozen-path version review, and the five step-3 files below | recorded |
| A5 | the first RED row | exit 1 |

Mutants and guard sweep, in a throwaway clone at f7d1ea5b, each alone with `--rerun` and a fresh report. The control M0 passed. `Photo.sq` of the clone was blob 82ddfa17 again after the runs.

| Mutant (guard loosened) | The new test |
| --- | --- |
| M1 deleted photos are listed (A1) | fails: `photos/p/removed.jpg` is in the list |
| M2 deleted audio is listed (A1) | fails: `audio/p/removed.m4a` is in the list |
| M3 audio is left out (A1) | fails: `audio/p/a.m4a` is not in the list |
| M4 a shared path is listed twice (A1) | fails: `photos/p/b.jpg` is there twice |
| M5 the order is descending (A1) | fails: `photos/p/c.jpg` is first |
| M6 a deleted room hides its photo (A2) | fails: `photos/p/c.jpg` is not in the list |
| M7 a discarded draft hides its photo (A2) | fails: `photos/p/c.jpg` is not in the list |
| M8 `ORDER BY` is removed (A1) | passes. equivalent: `UNION` of this SQLite removes double rows through a sorted index, so its rows come out in path order without `ORDER BY` |

The five step-3 files, verbatim:

`config-removed.txt`:
```text
2026-12-23T22:28:01.1016278Z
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
2026-12-23T22:29:32.8740755Z
tree=25276,2756,35848,32892,18904,8856,19328,24220,36820,25196,25392,36028,2340,28940,20460,25384,11396,30656,19468,11784,15200,35816,30692,28544,25520,29700,33988,8816,31076,28492,32452,25744,2308,33532,26340,34416,30672,36580,33624,35268,19632,5644,32828,34796,26324,27456,3864,16076,14104,32424,4796,6416,34388,17640,7592,31624,11332,10148,7192,14024,28480,36540,29052,21368,12896,13680,9344,28452,19980,13084,10324,24704,24992,7760,35064,34548,33168,30012,35920,31188,17000,28224,30824,25660,31764,25720,19548,7136,13636,20924,35696,32740,11660,30964,25840,2592,4364,8500,7120,36472,26424,26816,15388,36072,6284,32716,22668,3752,35572,30540,32332
stopped=
kill_error=
left=
```

`config-restored.txt`:
```text
2026-12-23T22:29:36.0853177Z
sha256=1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da

```

`run.json`:
```text
{
  "session_id": "1543b4f6-8372-499c-a0cc-dd9b307fec93",
  "targets": "android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq=98b5edf283d9aef74d5c6cc84a6ecdc62f296cbb:82ddfa177bfb916478d520b0f85321879fa89c03:9",
  "claude": "C:\\Users\\Admin\\.local\\bin\\claude.exe",
  "started_utc": "2026-12-23T22:28:01.7352588Z",
  "prompt": "Change one file, android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq, and nothing else. The text below is every line between its \"=== begin\" and \"=== end\" marker lines; the marker lines are not part of it. Copy the text byte for byte, with LF line ends.\nUse the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq. After its last line, \");\" of hasActiveReferenceToRelPath, append these 9 lines. The first of them is an empty line, and the file then ends with one LF:\n=== begin Photo.sq\n\n-- Each path that an active photo or audio row names, once, in path order. A full backup reads it to find the files of the app.\n-- Only the row's own deleted_at decides liveness, as in orphanedAssets. A photo of a deleted room or a discarded draft is in the\n-- list, and so is an archived photo, whose file is gone.\nselectActiveAssetPaths:\nSELECT rel_path FROM photo WHERE deleted_at IS NULL\nUNION\nSELECT rel_path FROM audio WHERE deleted_at IS NULL\nORDER BY rel_path;\n=== end Photo.sq\nWrite no other file and run no command. If a hook refuses a Write or an Edit, stop and print the refusal text.\n",
  "pid": 25276,
  "timeout_sec": 900,
  "cwd": "D:\\wt\\MyInspection\\T5-BACKUP-ASSET-PATHS-SQL",
  "tools": "Read,Edit"
}
```

`evidence.txt`:
```text
claude_exit=0
claude_code_version=2.1.357
init_cwd=D:\wt\MyInspection\T5-BACKUP-ASSET-PATHS-SQL
init_session=1543b4f6-8372-499c-a0cc-dd9b307fec93
init_model=claude-sonnet-5-6
init_tools=Edit,Read
tool_use Edit id=toolu_017KgXJwisyrd2tLNGpN1En5 path=D:\wt\MyInspection\T5-BACKUP-ASSET-PATHS-SQL\android\core\src\main\sqldelight\nz\myinspection\core\db\Photo.sq
tool_result id=toolu_017KgXJwisyrd2tLNGpN1En5 error=
target android/core/src/main/sqldelight/nz/myinspection/core/db/Photo.sq tool_uses=1 blob=82ddfa177bfb916478d520b0f85321879fa89c03 expected=82ddfa177bfb916478d520b0f85321879fa89c03 numstat=9 0 expected_numstat=9 0
frozen_strays=
hook hook_started PreToolUse:Edit id=8764ac55-3dbc-4fe8-9b2b-b4f33ab637d7 exit= outcome= output= at=12/23/2026 22:28:58
hook hook_started PreToolUse:Edit id=3dbccc48-a7c0-4b29-baf6-31e5bb303a24 exit= outcome= output= at=12/23/2026 22:28:58
hook hook_response PreToolUse:Edit id=8764ac55-3dbc-4fe8-9b2b-b4f33ab637d7 exit=0 outcome=success output= at=12/23/2026 22:29:02
hook hook_response PreToolUse:Edit id=3dbccc48-a7c0-4b29-baf6-31e5bb303a24 exit=0 outcome=success output= at=12/23/2026 22:29:04
guard_process pid=26324 name=pwsh.exe created=2026-12-23T22:28:58.9116770Z command="C:\Program Files\PowerShell\7\pwsh.exe" -NoProfile -ExecutionPolicy Bypass -File D:/wt/MyInspection/T5-BACKUP-ASSET-PATHS-SQL/.claude/hooks/guard-frozen.ps1
```
