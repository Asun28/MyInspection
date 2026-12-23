---
id: T5-BACKUP-ASSET-PATHS-SQL
title: Photo.sq gains selectActiveAssetPaths, which lists each file that an active photo or audio row names
status: merged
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
