---
id: T3-REPORT-EXPORT-AFTER-SUPPLEMENT
title: A report with another content, for example after a supplement, can be exported again, and the earlier receipt stays as proof
status: merged
depends_on: [T3-REPORT-EXPORT-FAILURES]
parallelizable_with: [T3-REPORT-EXPORT-WIRING]
allow_paths:
  - android/core/src/main/sqldelight/nz/myinspection/core/db/ReportInterchange.sq
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/ReportPublisher.kt
  - android/core/src/main/kotlin/nz/myinspection/core/application/ReportExports.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/exporting/ReportPublisherTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/application/ReportExportsTest.kt
  - docs/DATABASE-DESIGN.md
  - scripts/_config.ps1
  - specs/tasks/T3-REPORT-EXPORT-AFTER-SUPPLEMENT.md
plan_ref: plans/report-export-core.md
sweep: "On 63b0cf8a1, git grep for report_export_receipt and its queries under android/core/src/main and android/app/src/main: only ReportPublisher.kt and MediaArchiveLedger.kt read or write the table. cleanupEligible of the ledger reads it by inspection_id. recordReportExport of the ledger has no caller. No query changes or deletes a row."
requirements:
  - R1. WHEN a report is exported whose path no receipt names, and a current receipt exists for the same inspection, audience and quality, ReportPublisher shall write and verify the new file, then supersede that receipt, and then store the new one.
  - R2. A superseded receipt shall keep its id, audience, quality, format, path, hash, size and time. Its inspection_id shall become the inspection id, the character `#` and the receipt id.
  - R3. IF the write or the write gate fails, THEN the earlier receipt shall stay as it was. IF the storage of the new receipt fails, THEN publish shall throw the first failure, the earlier receipt shall keep each value that R2 names, and the next export of that content shall store its receipt.
  - R4. ReportPublisher shall not change or delete the earlier file, and shall write no file whose path a superseded receipt names.
  - R5. WHEN a report is exported whose path a current or a superseded receipt of this report names, publish shall return the stored report without a write. IF that file changed or is gone, THEN it shall return ReceiptTaken and write nothing.
  - R6. The candidate shall pass :core:verifyMainMyInspectionDatabaseMigration and check-secrets, and hold scripts/_config.ps1 as blob 46501396168eab5b79eb464a99e9ab88b7aab4fc.
forbid:
  - A change to an existing statement of ReportInterchange.sq, to another .sq or .sqm file, or to databases/
  - Disabling or bypassing guard-frozen, or a write to a frozen path outside the procedure of section Frozen-path version review
  - A deletion or an overwrite of a receipt or of a report file
non_goals:
  - "A new export of the same content whose file changed or is gone. It stays ReceiptTaken"
  - "A list of earlier reports, and a way to delete their files. A screen needs a card of its own"
  - "The HTML receipt with the quality NONE (later card 6 of the plan)"
acceptance:
  - "A1 [R1][R2][R3][R4] ReportPublisherTest, another content of a report gets its own file and the receipt, and the earlier file and receipt stay as proof - on real SQLite and files, with a receipt of the other audience beside it. A failed writer and a closed gate leave the earlier receipt. Each content again gives its own stored report without a write, and ReceiptTaken when its file is gone (dod)."
  - "A2 [R3] ReportPublisherTest, a full disk at the receipt of another content is named and loses no proof, and the next export adds the receipt - with a trigger that ends an open transaction, as SQLite can do on a full disk (dod)."
  - "A3 [R1][R5] ReportExportsTest - after a supplement the same export gives Made with another fingerprint and path, and the earlier file is still there. When the new file is gone, the export gives TakenByEarlier (dod)."
  - "A4 [R4][R5] ReportPublisherTest - a changed file, a lost file, and a receipt of another inspection that names the path each still give ReceiptTaken, and a second publisher still waits until the first one has stored its receipt. Section Changed assertions names the three assertions that go (dod, and reviewer-verified against the diff)."
  - "A5 [R6] The migration verification, check-secrets and the node baseline step pass in the same DoD (dod)."
  - "A6 Section Frozen-path version review holds the owner's approval of section Frozen text, recorded before the lane started. Attempt evidence holds the five step-3 files that T2-CAP2-REPORT-LIST names (reviewer-verified)."
  - "A7 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds only the two test files. The two new tests and the first test of ReportExportsTest fail, because the second export gives ReceiptTaken and TakenByEarlier."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --rerun --tests "nz.myinspection.core.application.*" --tests "nz.myinspection.core.media.archive.*" --tests "nz.myinspection.core.report.exporting.*" --tests "nz.myinspection.core.report.interchange.*" :core:verifyMainMyInspectionDatabaseMigration && pwsh -NoProfile -File scripts/check-secrets.ps1 && node -e "const cp=require('child_process'),fs=require('fs'),cr=require('crypto');const F='scripts/_config.ps1',B='46501396168eab5b79eb464a99e9ab88b7aab4fc',S='1159885c67112ee84cc6c1193df430cace804ebee9351b15ca58f06271d2d9da';const sha=b=>cr.createHash('sha256').update(b).digest('hex');const git=a=>cp.execFileSync('git',a,{encoding:'utf8'}).trim();const fail=m=>{console.log('[DOD-FAIL] '+F+' '+m);process.exit(1)};if(sha(cp.execFileSync('git',['cat-file','blob',B]))!==S)fail('baseline blob has another SHA-256');if(sha(fs.readFileSync(F))!==S)fail('working tree bytes differ from the baseline');if(git(['ls-files','-s','--',F]).split(/\s+/)[1]!==B)fail('index differs from blob '+B);if(git(['rev-parse','HEAD:'+F])!==B)fail('HEAD differs from blob '+B);console.log('[DOD-PASS] '+F+' is blob '+B+' with SHA-256 '+S+' in the working tree, the index and HEAD')"
dod_exit: 0
dod_assert: ReportPublisherTest, ReportExportsTest and every other test of the packages application, report.exporting, report.interchange and media.archive pass in a run that Gradle did not skip. The migration verification, check-secrets and the baseline step pass. With the test commit of A7 the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
freeze: true
hygiene: R4 mutants, each must fail the named test - the statement changes the hash or the time of the earlier receipt, two mutants (A1); the mark lacks the receipt id (A1); the receipt of the other audience is superseded too (A1); the two statements run in one transaction (A2); the earlier receipt is not superseded (A1, A3); the oldest receipt is superseded in place of the current one (A2); it is superseded before the file is written (A1); it is superseded outside the gate (A1); a superseded receipt does not give its report (A1); no receipt of another report stops a path (A4); another content is still refused (A1, A3); a stored file that changed or is gone counts as the report (A1, A3, A4); the earlier file is deleted (A1, A3); the publisher takes no lock (A4)
doc_sync: None after merge. The candidate holds the two lines of docs/DATABASE-DESIGN.md.
---

# T3-REPORT-EXPORT-AFTER-SUPPLEMENT

**This card changes a frozen path. On 2026-12-25 the owner approved one new query in `ReportInterchange.sq` for this purpose. The owner saw the exact text and approved it on 2026-12-25T19:41Z. Section Frozen-path version review holds both rulings.**

## Deliverable
One new query, `supersedeFormatExportReceipt`, and its use in `ReportPublisher`. A user who adds a supplement can make the report again.

## Why
The table allows one receipt for each inspection, audience, format and quality. After a supplement the content differs, so the export gives `TakenByEarlier`, and the user cannot make the new report at that quality.

## Decisions
- **The earlier receipt stays.** It is the only record of the hash, the size and the time of a PDF that the user may have given to a tenant. `docs/DATABASE-DESIGN.md` calls it immutable proof. A query that overwrites it with the new values loses all three.
- **Only `inspection_id` can carry the mark.** The table has no column for a state, audience, quality and format are closed lists, and a new column needs a migration, which the owner did not approve. The table has no foreign key, and a UUID holds no `#`.
- **A superseded row does not count for the inspection.** `cleanupEligible` and the two queries for one inspection compare the whole `inspection_id`, so they see only the current receipt. The publisher reads every receipt, and compares the text before `#`.
- **A superseded row still protects its file.** `selectAllReportExportReceipts` lists it with its path, so no later export writes over that file.
- **First the file, then the mark, then the new receipt.** A stop after the file leaves the earlier receipt current, and the next export of the new content replaces the file. A stop after the mark leaves no current receipt. Both PDFs are still there, the earlier receipt keeps its values, `cleanupEligible` says no unless another quality of that audience has a current receipt, and the next export of the new content adds the receipt.
- **No transaction around the two statements.** SQLite can end a transaction itself when the disk is full. The rollback that SQLDelight then sends throws "no transaction is active", and that error replaces the one of the full disk. T3-REPORT-EXPORT-FAILURES reads the first error to give `NoSpace`.
- **An earlier content gives its earlier report.** `exportPdf` reads the content before it waits for the lock. An export that waits can hold the content from before a supplement, and store its receipt after that of the newer content. The newer report must not become unreachable by that, so a superseded receipt gives its report too.
- **Two exports at the same time** wait for the one lock of the process, as before. It covers the read of the receipts, the file and both statements.
- **Query and use in one card.** The query alone gives a user nothing, and a test of the publisher proves both.
- **`TakenByEarlier` keeps its name.** It now means that the stored file changed or is gone, or that another receipt names the path.

## Changed assertions
The owner's decision ends a behaviour that three assertions state:
- ReportPublisherTest, first half of `a receipt of the inspection and a receipt that names the path ...`: another content gave ReceiptTaken. A1 replaces it.
- ReportPublisherTest, last step of `a changed file, a lost file and a receipt that names another path ...`: a receipt with another path gave ReceiptTaken. A1 replaces it.
- ReportExportsTest, after the supplement: TakenByEarlier. A3 replaces it, and shows TakenByEarlier for a lost file.

## Limits
- No code deletes the earlier PDF. A report with many photos can take hundreds of megabytes, and each new content adds one.
- A restore deletes every report receipt in the restored database, superseded ones too (T5-RESTORE-REPORT-RECEIPTS, ruling of 2026-12-24). The backup file keeps them.
- Each other content supersedes, not only a supplement. An app version with another disclaimer text does so too.
- The current receipt is the one stored last. In the case of the waiting export above it can be that of the older content.
- A property package must take a superseded row by the text before `#`. T5-PROPERTY-SNAPSHOT-CLOSURE does not say so yet.

## Frozen-path version review
This card is a query-only version review of `ReportInterchange.sq`.

Ruling:
- Who and where: the owner, in the orchestrating session. When: 2026-12-25.
- The question as asked: "Allow one new query in the locked report database file, so a report can be exported again after a supplement." The owner's words: "yes to all".
- What it grants: one new query in this file for this purpose. No table, column, index, trigger, existing statement, `.sqm` file or snapshot changes. The schema version stays 8.
- The exact text: on 2026-12-25T10:16Z the orchestrator showed the owner the text of section Frozen text in the session and asked: "Do you approve this exact text for the locked file `ReportInterchange.sq`?" The same message said that the record of the earlier PDF stays as proof, that the earlier PDF stays on the phone, and that nothing deletes old PDFs yet. The answer to this and one other question was to be "all files, approved". The owner's words on 2026-12-25T19:41Z: "all files approved". If one byte must change later, the owner rules again.

The run:
- It follows steps 1 to 5 of section "Frozen-path version review" of T2-CAP2-REPORT-LIST. Step 2 saves the script of section Step-3 script of T2-CAP2-SCHEMA-V7.
- The expected numstat is `6 0`. If the file is not blob 23408f8067b17cc9966f9a1433ecb2c54af5c523 when the run starts, the implementer stops and the owner amends the card.
- The test changes are in place from step 1. Step 5 writes the Kotlin files and the two lines of `docs/DATABASE-DESIGN.md`, and runs the DoD. These lines are the row "IDs / `created_at`" of section 4 and the row `report_export_receipt` of section 7.
- If the work shows that another statement is necessary, the run stops and the implementer asks the owner.

## Frozen text
The version review grants this text and nothing else, byte for byte, with LF line ends.

`android/core/src/main/sqldelight/nz/myinspection/core/db/ReportInterchange.sq`. Appended after the last statement, `selectFormatExportReceiptsByInspection:`:

```sql

-- Takes a receipt out of the identity of its report, so that another content of the same report can get a receipt.
-- The row stays as the proof of the file that was exported before: only inspection_id changes, to '<inspection id>#<receipt id>'.
-- A UUID holds no '#', so no query for an inspection finds the row.
supersedeFormatExportReceipt:
UPDATE report_export_receipt SET inspection_id = inspection_id || '#' || id WHERE id = :id;
```

## Step-3 prompt
The prompt file is the text between the line ` ```text ` and the closing fence: UTF-8 without BOM, LF line ends, one final LF.

```text
Change one file, android/core/src/main/sqldelight/nz/myinspection/core/db/ReportInterchange.sq, and nothing else. The text below is every line between its "=== begin" and "=== end" marker lines; the marker lines are not part of it. Copy the text byte for byte, with LF line ends.
Use the Read tool, then the Edit tool once, on android/core/src/main/sqldelight/nz/myinspection/core/db/ReportInterchange.sq. After its last line, which starts with "    CASE quality WHEN 'LOW'" and ends with "WHEN 'NONE' THEN 4 END;", append these 6 lines. The first of them is an empty line, and the file then ends with one LF:
=== begin ReportInterchange.sq

-- Takes a receipt out of the identity of its report, so that another content of the same report can get a receipt.
-- The row stays as the proof of the file that was exported before: only inspection_id changes, to '<inspection id>#<receipt id>'.
-- A UUID holds no '#', so no query for an inspection finds the row.
supersedeFormatExportReceipt:
UPDATE report_export_receipt SET inspection_id = inspection_id || '#' || id WHERE id = :id;
=== end ReportInterchange.sq
Write no other file and run no command. If a hook refuses a Write or an Edit, stop and print the refusal text.
```

## Step-3 invocation
Run from any folder outside the worktree, as one line:

```powershell
pwsh -NoProfile -File <script> -Worktree <card worktree> -LogDir <log directory outside the worktree> -PromptFile <prompt file> -Tools Read,Edit -Targets "android/core/src/main/sqldelight/nz/myinspection/core/db/ReportInterchange.sq=23408f8067b17cc9966f9a1433ecb2c54af5c523:431e1d9bbb07a060d6c0c4988bbdd57c93e0c745:6"
```

The drafter did not run this step, and wrote to no frozen path. The script ran with these parameters in earlier cards.

## Order
After T3-REPORT-EXPORT-FAILURES, which changes `ReportExports.kt` and its test. The prototype applies on it, except for the comment of `TakenByEarlier`, which the lane replaces by hand. T3-REPORT-EXPORT-WIRING changes no file of this card.

## Drafting evidence
Runs of 2026-12-25 with Gradle on 63b0cf8a1. The new statement stood in a scratch copy of the SQL folder, and an init script (`-I`) pointed SQLDelight at that copy. No frozen path was written.
- RED, the `dod_command` on the two test files alone: exit code 1, 197 tests, 3 failed: the two new tests and the first test of ReportExportsTest.
- GREEN, the `dod_command` with that init script: exit code 0, 197 tests passed. The migration verification, check-secrets and the baseline step passed.
- Mutants: 15 of 15 failed the named test, and the unchanged control passed. The four mutants of the statement stood in the generated class. With one transaction around both statements the error was "cannot rollback - no transaction is active" in place of the full disk.
- On top of the prototype of T3-REPORT-EXPORT-FAILURES: ReportExportsTest, ReportPublisherTest and StreamDigestsTest passed, 18 tests, compiled without Gradle.

## Not proven
- A disk that is really full, on a device. The test uses a trigger on the JVM driver. That the Android driver also sends the rollback was read in its byte code and not run.
- A process that is killed between two steps. The tests let the step fail and then export again.

## Size estimate
A prototype changes 84 lines by `git diff --numstat`, added/deleted: `ReportInterchange.sq` 6/0, `ReportPublisher.kt` 16/8, `ReportExports.kt` 1/1, `ReportPublisherTest.kt` 36/6, `ReportExportsTest.kt` 5/1, `docs/DATABASE-DESIGN.md` 2/2.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, check-secrets prints `check-secrets: PASS`, and the node step prints `[DOD-PASS]`.
