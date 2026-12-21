---
id: T1-DB-RECEIPT-ID-WRITERS
title: The notice, supplement, archive, photo policy and import receipt writers are tested to write the key form that the identity inventory names
status: todo
depends_on: [T1-DB-ENTITY-ID-WRITERS]
parallelizable_with: []
allow_paths:
  - android/core/src/test/kotlin/nz/myinspection/core/db/GeneratedIdAssertions.kt
  - android/core/src/test/kotlin/nz/myinspection/core/notice/NoticeServiceTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/finalize/SupplementChainServiceTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/archive/MediaArchiveLedgerTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/media/archive/MediaArchiveContractTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/capture/InspectionRepositoryTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportCommitterTest.kt
  - specs/tasks/T1-DB-RECEIPT-ID-WRITERS.md
plan_ref: plans/db-identity.md
sweep: "git grep on 57fd45c6 under android/*/src/main for the insert queries of the 8 tables. Eight production calls in six writers: NoticeService.kt:112, SupplementChainService.kt:78, MediaArchiveLedger.kt:60 and :92, VerifiedArchiveReceiptService.kt:137 and :150, InspectionRepository.kt:186, ImportDraftWriter.kt:50. The test class of each writer is in allow_paths. insertFormatExportReceipt has test callers only."
requirements:
  - R1. WHEN NoticeService, SupplementChainService, MediaArchiveLedger.recordReportExport or VerifiedArchiveReceiptService writes a notice, supplement, report_export_receipt or verified_backup_receipt row, that row shall have a UUIDv7 id.
  - R2. WHEN createInspection or ImportCommitter.commit creates an inspection, its inspection_photo_policy row, and for a commit its report_import_receipt row, shall have inspection_id equal to the id of that inspection.
  - R3. WHEN MediaArchiveLedger.recordAssetState records a new asset, the rel_path key of its local_asset_state row shall be the relative media path that the caller gave.
  - R4. WHEN VerifiedArchiveReceiptService records a receipt, each verified_backup_receipt_entry key shall be the id of that receipt plus the relative path of one manifest file.
  - R5. IF a named table has no row, or a row whose key differs from its form in R1 to R4, THEN the new test shall fail with an AssertionError that names the table.
forbid:
  - A change to a frozen path, a .sq file, a migration, a schema snapshot, production Kotlin, a stored identifier, CLAUDE.md or docs/
non_goals:
  - "Writer tests of the 13 tables of T1-DB-ENTITY-ID-WRITERS (card 2 of issue 601)."
  - "A test of insertFormatExportReceipt, the HTML export receipt query. No production code calls it at 57fd45c6. A card that adds a caller asserts its id."
  - "A check that a caller gives a relative path. MediaArchiveLedger stores the path it gets, and no production code calls it at 57fd45c6."
  - "New assertions on exported_at, verified_at, imported_at, created_at or revoked_at. The receipts keep their own time and revocation columns, and no test asks for updated_at or deleted_at on them."
  - "The UUIDv7 wording of CLAUDE.md:186 and docs/DATABASE-DESIGN.md (T0-DB-INVARIANT-SCOPE, card 4 of issue 601)."
  - "Rows that test fixtures insert, such as MediaArchiveDbFixture.insertReceipt."
acceptance:
  - "A1 [R1] [R5] NoticeServiceTest - `generate writes a UUIDv7 notice id` passes (dod)."
  - "A2 [R1] [R5] SupplementChainServiceTest - `addSupplement writes a UUIDv7 supplement id` passes (dod)."
  - "A3 [R1] [R3] [R5] MediaArchiveLedgerTest - `a report receipt has a UUIDv7 id and an asset state is keyed by its relative media path` passes (dod)."
  - "A4 [R1] [R4] [R5] MediaArchiveContractTest - `a verified receipt has a UUIDv7 id and keys each entry by that id and the relative path of its file` passes (dod)."
  - "A5 [R2] [R5] InspectionRepositoryTest - `createInspection keys the photo policy row by the id of its inspection` passes (dod)."
  - "A6 [R2] [R5] ImportCommitterTest - `a commit keys its import receipt and photo policy by the id of its inspection` passes (dod)."
  - "A7 Every other test of the six classes passes in the same Gradle run, the existing exported_at and revoked_at assertions included (dod)."
  - "A8 [R5] Mutants M1 to M9 of section Mutants each fail their named test with an AssertionError, and M0 passes. Attempt evidence holds one line per mutant."
  - "A9 RED first - with stand-in S of section Mutants on this card's base, the DoD exits 1. Each of the six new tests fails at its key assertion. Attempt evidence holds the exit code and the six failures."
  - "A10 The card adds assertInheritedIds and one test to each of the six classes, and changes no existing test (reviewer-verified against the diff)."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.notice.NoticeServiceTest" --tests "nz.myinspection.core.finalize.SupplementChainServiceTest" --tests "nz.myinspection.core.media.archive.MediaArchiveLedgerTest" --tests "nz.myinspection.core.media.archive.MediaArchiveContractTest" --tests "nz.myinspection.core.capture.InspectionRepositoryTest" --tests "nz.myinspection.core.report.importing.commit.ImportCommitterTest"
dod_exit: 0
dod_assert: The six classes run on real SQLite and every test passes, the six new key tests included. With stand-in S on the card's base the DoD exits 1.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants M0 to M9 of section Mutants, one at a time, each restored by bytes and checked by SHA-256. Each mutant except M0 must fail its named test with an AssertionError; M0 must pass.
doc_sync: None after merge. T0-DB-INVARIANT-SCOPE states the narrower rule and links these tests.
---

# T1-DB-RECEIPT-ID-WRITERS

## Deliverable
Six writer tests show that each of the 8 remaining tables gets the key form of its inventory class (issue #601).
- New test helper `assertInheritedIds(driver, inspectionId, tables)` in `GeneratedIdAssertions.kt`, beside `assertUuidV7Ids` of card 2.
- One new test each in `NoticeServiceTest`, `SupplementChainServiceTest`, `MediaArchiveLedgerTest`, `MediaArchiveContractTest`, `InspectionRepositoryTest` and `ImportCommitterTest`.

## Why
Issue #601 asks for writer tests of key generation. The schema test of T1-DB-IDENTITY-SCHEMA checks key shape only.
A writer that stores a version 4 id, or a policy row keyed by another id, passes that schema test.
The plan's order of work, item 3, gives this card the receipt writers and the remaining writers.

## Decision
The owner asked Codex for solutions on 2026-12-20, and that solution decides (answer M2, issue #601, class READY).
It extends existing writer tests: UUID version and variant on new generated ids, and identity reuse where a key is inherited.
It keeps the receipt time and revocation columns. This card changes no `.sq` file, migration, stored identifier or writer.

## Tables and writers
Classes are those of the inventory of T1-DB-IDENTITY-SCHEMA. Writers and lines are as at 57fd45c6.

| Table | Class | Writer | Test assertion |
|---|---|---|---|
| `notice` | generated | `NoticeService.generate` (`NoticeService.kt:111`) | `assertUuidV7Ids` |
| `supplement` | generated | `SupplementChainService.addSupplement` (`SupplementChainService.kt:77`) | `assertUuidV7Ids` |
| `report_export_receipt` | generated, no lifecycle | `MediaArchiveLedger.recordReportExport` (`MediaArchiveLedger.kt:91`) | `assertUuidV7Ids` |
| `verified_backup_receipt` | generated, no lifecycle | `VerifiedArchiveReceiptService.createVerifiedReceipt` (`VerifiedArchiveReceiptService.kt:134`) | `assertUuidV7Ids` |
| `inspection_photo_policy` | inherited | `InspectionRepository.createInspection` (`InspectionRepository.kt:186`) | `assertInheritedIds`, direct and through a commit |
| `report_import_receipt` | inherited | `ImportDraftWriter.write` (`ImportDraftWriter.kt:50`), through `ImportCommitter` | `assertInheritedIds` |
| `local_asset_state` | path | `MediaArchiveLedger.recordAssetState` (`MediaArchiveLedger.kt:61`) | the `rel_path` list equals the given path |
| `verified_backup_receipt_entry` | composite | `VerifiedArchiveReceiptService.createVerifiedReceipt` (`VerifiedArchiveReceiptService.kt:151`, `:152`) | the (`receipt_id`, `rel_path`) pairs equal (receipt id, manifest path) |

Each of the 8 tables has a production insert, so each gets a test.
- `insertFormatExportReceipt` writes HTML export receipts. Only `ReportInterchangeSchemaTest` calls it, so it gets no writer test.
- `NoticeService`, `SupplementChainService`, `MediaArchiveLedger` and `VerifiedArchiveReceiptService` have no `:app` caller yet. Their inserts are production code in `:core`, as the writers of card 2 are.

## How
- `assertUuidV7Ids` of card 2 checks a generated id. The table must have a row, and each id is the canonical text of a UUID with version 7 and variant 2.
- `assertInheritedIds` reads `SELECT id FROM inspection` and `SELECT inspection_id FROM <table>`. Each list must equal the one inspection id that the writer returned.
- The `local_asset_state` test records one asset at `photos/a.jpg` and asserts that the only key is that path.
- The entry test records a full archive of `db.sqlite` and `photos/a.jpg`. Each entry key must be the receipt row id plus one manifest path.
- Each new assertion names its table in the failure message.
- The guard of `InspectionPhotoPolicy.sq` accepts only the id of an existing DRAFT inspection, and `createInspection` checks one affected row.
- Each test fixture has one DRAFT inspection, so a wrong policy key throws in the writer there. Mutant M8 removes the row instead.

## Coordination
- T1-DB-ENTITY-ID-WRITERS must merge first. This card adds a helper to its `GeneratedIdAssertions.kt` and a test after its tests in `InspectionRepositoryTest` and `ImportCommitterTest`.
- T1-DB-IDENTITY-SCHEMA (running) defines the classes. This card changes none of its files.
- T0-DB-INVARIANT-SCOPE (card 4) runs after this card.
- T5-LOCAL-MEDIA-RETENTION (todo) lists the `media/archive/` folders of main and test code. The two cards do not run at the same time.
- T3-REPORT-IMPORT-COMMIT (todo, superseded by T3-IMPORT-COMMIT-ANDROID-WIRING) lists the import commit test folder. All its successor cards are merged.

## Size estimate
The prototype adds 65 lines and deletes none.
By file: 14 in `MediaArchiveContractTest`, 11 in `MediaArchiveLedgerTest`, 10 in `GeneratedIdAssertions.kt` and 9 in `InspectionRepositoryTest`.
The rest: 8 in `SupplementChainServiceTest`, 7 in `NoticeServiceTest` and 6 in `ImportCommitterTest`.
That leaves 85 lines for this card file's own edits and run records. Keep each record to one line a fact.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Mutants (hygiene)
M1 to M9 each change one production line in the card worktree. M0 rewrites the six writer sources unchanged. No mutant is committed.
Form v4 is `uuid.next().replaceRange(14, 15, "4")`: version 4, same variant and order.

| Mutant | Line at 57fd45c6 | Change | Test that must fail |
|---|---|---|---|
| M0 | the six writer sources | rewritten unchanged | none; all pass |
| M1 | `NoticeService.kt:111` | form v4 | `generate writes a UUIDv7 notice id` |
| M2 | `SupplementChainService.kt:77` | form v4 | `addSupplement writes a UUIDv7 supplement id` |
| M3 | `MediaArchiveLedger.kt:91` | form v4 | `a report receipt has a UUIDv7 id and an asset state is keyed by its relative media path` |
| M4 | `VerifiedArchiveReceiptService.kt:134` | form v4; the entries reuse the id | `a verified receipt has a UUIDv7 id and keys each entry by that id and the relative path of its file` |
| M5 | `MediaArchiveLedger.kt:61` | `rel_path = "/" + asset.relPath` | the M3 test |
| M6 | `VerifiedArchiveReceiptService.kt:151` | `receipt_id = uuid.next()`: a new UUIDv7 | the M4 test |
| M7 | `VerifiedArchiveReceiptService.kt:152` | `rel_path = "/" + file.relPath` | the M4 test |
| M8 | `InspectionRepository.kt:186` | the policy insert replaced by `1L`: no row | `createInspection keys the photo policy row by the id of its inspection` |
| M9 | `ImportDraftWriter.kt:50` | receipt key `Uuid7Generator().next()`: a UUIDv7 that is not the inspection id | `a commit keys its import receipt and photo policy by the id of its inspection` |

Stand-in S for the RED of A9 applies M1, M2, M3, M4, M8 and M9 at once: one key break for each new test.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: the result XML of each of the six classes holds 0 failures and 0 errors.

## Prototype evidence
Scratch worktree on 57fd45c6 with the card 1 and card 2 prototypes, Windows 11, `--offline --no-daemon`. Files: `_local/orch-2026-12-19/issue-601/card3/` of the main checkout.
- RED with stand-in S: exit 1 in 54 s. The six new tests fail, each with an AssertionError at its key assertion that names the table.
- Under S three existing tests fail too: `entry conflict rolls the receipt back instead of leaving half evidence` (M4) and two `ImportCommitterTest` tests (M9).
- GREEN: exit 0 in 30 s. NoticeServiceTest 19, SupplementChainServiceTest 13, MediaArchiveLedgerTest 5, MediaArchiveContractTest 16, InspectionRepositoryTest 67 and ImportCommitterTest 10 tests, 0 failures.
- Mutants: M0 passes. M1 to M9 each fail their named test with an AssertionError that names the table. Each restore matched the SHA-256.
- Other tests that fail: M4 to M7 fail existing archive tests too, M8 the import key test, and M9 two other `ImportCommitterTest` tests.

## Attempt evidence
Runs on test commit 173bc040, `--no-build-cache` added by hand, old result XML deleted first, six XML files read after. Files: `_local/lanes/T1-DB-RECEIPT-ID-WRITERS/`.

| Item | Proof | Result |
|---|---|---|
| A1 to A6 | GREEN DoD run, the six new tests | exit 0; 0 failures, 0 errors in all six XML files |
| A7 | same run: 19, 13, 5, 16, 67 and 10 tests | all pass |
| A8 | `mutants.txt`: M0 exit 0; M1 to M9 exit 1, each an AssertionError in its named test | M0 passes, M1 to M9 killed; each restore matched SHA-256 |
| A9 | `red.txt`: stand-in S (M1 M2 M3 M4 M8 M9) | exit 1; six new tests fail at the key assertion |
| A10 | diff: `assertInheritedIds` plus one test in each class; no existing test changed | reviewer |

A9 first errors: `notice: <id> is not a UUIDv7`; `supplement: ... is not a UUIDv7`; `report_export_receipt: ... is not a UUIDv7`; `verified_backup_receipt: ... is not a UUIDv7`; `inspection_photo_policy.inspection_id is not the id of the one inspection` (found []); `report_import_receipt.inspection_id is not the id of the one inspection`.
Under S three existing tests fail too, as the prototype recorded: one by M4, two `ImportCommitterTest` tests by M9.
Guard sweep: the card adds no production guard. Each test assertion is checked by its mutant above.

## PR summary

### What
Writer tests show that the notice, supplement, archive, photo policy and import receipt writers write the key form of their inventory class.

### Why / Intent
Issue #601: the schema cannot show a UUID version or an inherited key, and generator tests do not show which key a writer stores.

### How / Behaviour
A new helper checks that an inherited key equals its inspection id. Six existing test classes gain one test each, for generated, inherited, path and composite keys.

### System impact
Test code only. No schema, migration or production code changes.

### Security
The tests use in-memory databases and temporary folders only.

### Tests and review
A stand-in that breaks one key rule per new test turns the six tests red. Nine mutants each fail their named test. R3 reviews the diff.

### Risk
Low. A receipt writer that stops using its UUIDv7 generator, or an inherited key that stops reusing its inspection id, now fails `:core:test`.

### Ownership
Card T1-DB-RECEIPT-ID-WRITERS, issue #601, card 3 of 4.

### Docs
None. T0-DB-INVARIANT-SCOPE narrows `CLAUDE.md:186` and links these tests.
