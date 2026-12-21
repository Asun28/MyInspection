---
id: T1-DB-ENTITY-ID-WRITERS
title: The template, inspection and import writers are tested to write a UUIDv7 id on each new entity, template and capture row
status: todo
depends_on: [T1-DB-IDENTITY-SCHEMA]
parallelizable_with: []
allow_paths:
  - android/core/src/test/kotlin/nz/myinspection/core/db/GeneratedIdAssertions.kt
  - android/core/src/test/kotlin/nz/myinspection/core/template/TemplateStoreTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/capture/InspectionRepositoryTest.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/importing/commit/ImportCommitterTest.kt
  - specs/tasks/T1-DB-ENTITY-ID-WRITERS.md
plan_ref: plans/db-identity.md
requirements:
  - R1. WHEN TemplateStore.persist stores a template, each new template_version, template_room_def and check_item_def row shall have a UUIDv7 id.
  - R2. WHEN InspectionRepository inserts a property_room_config, property_item_override, inspection, room_instance or inspection_item row on any of its six insert paths, that row shall have a UUIDv7 id.
  - R3. WHEN ImportCommitter commits a plan, the inspection row and each photo row that it writes shall have a UUIDv7 id.
  - R4. IF a named table has no row, or one of its ids is not the canonical lowercase text of a UUID with version 7 and the RFC 9562 variant, THEN assertUuidV7Ids shall fail and name the table.
forbid:
  - A change to a frozen path, a .sq file, a migration, a schema snapshot, production Kotlin, a stored identifier, CLAUDE.md or docs/
non_goals:
  - "Writer tests for notice, supplement, the receipts, local_asset_state and verified_backup_receipt_entry, and identity reuse for inspection_photo_policy and report_import_receipt (T1-DB-RECEIPT-ID-WRITERS, card 3 of issue 601)."
  - "Writer tests for property, tenancy, phrase_entry and audio. No production code inserts their rows or makes their ids at aba5bdc7. A card that adds such a writer asserts its ids."
  - "The photo id that a caller gives PhotoAssociationRecorder.record or PhotoReplacer.replace. Both store the id they get, and no production code calls them with a new one at aba5bdc7."
  - "The UUIDv7 wording of CLAUDE.md:186 and docs/DATABASE-DESIGN.md (T0-DB-INVARIANT-SCOPE, card 4 of issue 601)."
  - "Test and debug fixtures, such as TemplateAssetProbeActivity, which writes property id probe-property-00000001 into its own probe database."
acceptance:
  - "A1 [R1] [R4] TemplateStoreTest - `persist writes a UUIDv7 id on each template_version, template_room_def and check_item_def row` passes (dod)."
  - "A2 [R2] [R4] InspectionRepositoryTest - `each row that the repository creates has a UUIDv7 id` passes, and its inspection has three room instances: one from createInspection and two from the restore path (dod)."
  - "A3 [R3] [R4] ImportCommitterTest - `a commit writes a UUIDv7 id on its inspection and photo rows` passes (dod)."
  - "A4 Every other test of the three classes passes in the same Gradle run (dod)."
  - "A5 [R4] Mutants M1 to M14 of section Mutants each fail their named test with an AssertionError that names the table, and M0 passes. Attempt evidence holds one line per mutant."
  - "A6 RED first - with stand-in S of section Mutants on this card's base, the DoD exits 1. Only the three new tests fail, each at its UUIDv7 assertion. Attempt evidence holds the exit code and the three failures."
  - "A7 The card replaces no code. It adds GeneratedIdAssertions.kt and one test to each of the three classes, and changes no existing test (reviewer-verified against the diff)."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.template.TemplateStoreTest" --tests "nz.myinspection.core.capture.InspectionRepositoryTest" --tests "nz.myinspection.core.report.importing.commit.ImportCommitterTest"
dod_exit: 0
dod_assert: The three classes run on real SQLite and every test passes, the three new UUIDv7 tests included. With stand-in S on the card's base the DoD exits 1.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants M0 to M14 of section Mutants, one at a time, each restored by bytes and checked by SHA-256. Each mutant except M0 must fail its named test with an AssertionError; M0 must pass.
doc_sync: None after merge. T0-DB-INVARIANT-SCOPE states the UUIDv7 rule and links these tests.
---

# T1-DB-ENTITY-ID-WRITERS

## Deliverable
Three writer tests show that each new entity, template and capture row with a generated key gets a UUIDv7 id (issue #601).
- New test helper `assertUuidV7Ids(driver, tables)` in `GeneratedIdAssertions.kt`.
- One new test each in `TemplateStoreTest`, `InspectionRepositoryTest` and `ImportCommitterTest`.
A UUIDv7 id here is the canonical lowercase text of a UUID with version 7 and the RFC 9562 variant.

## Why
Issue #601 asks for writer tests of key generation. `Uuid7GeneratorTest` tests the generator only.
A writer that stores another id, such as `UUID.randomUUID()`, passes the schema test of T1-DB-IDENTITY-SCHEMA.
The plan's order of work gives this card the entity, template and capture writers.

## Decision
The owner asked Codex for solutions on 2026-12-20, and that solution decides (answer M2, issue #601, class READY).
It extends existing writer tests to assert UUID version and variant on new generated ids. Generator tests alone do not show writer behaviour.
This card changes no `.sq` file, migration, stored identifier or writer.

## Tables of cards 2 and 3
The inventory of T1-DB-IDENTITY-SCHEMA lists 21 tables. Each table belongs to exactly one of the two cards.
Writers are named as at aba5bdc7.

| Card | Table | Class | Writer at aba5bdc7 | Test |
|---|---|---|---|---|
| 2 | `template_version`, `template_room_def`, `check_item_def` | generated | `TemplateStore.persist` (`TemplateStore.kt:40`, `:53`, `:67`) | `TemplateStoreTest` |
| 2 | `property_room_config`, `property_item_override`, `inspection`, `room_instance`, `inspection_item` | generated | `InspectionRepository` (`InspectionRepository.kt:88`, `:133`, `:202`, `:288`, `:414`, `:436`) | `InspectionRepositoryTest` |
| 2 | `inspection`, `photo` (report import) | generated | `ImportCommitter` (`ImportCommitter.kt:74`), written by `ImportDraftWriter` | `ImportCommitterTest` |
| 2 | `property`, `tenancy`, `phrase_entry`, `audio` | generated | no production insert | none |
| 3 | `notice`, `supplement` | generated | `NoticeService`, `SupplementChainService` | card 3 |
| 3 | `report_export_receipt`, `verified_backup_receipt` | generated | `MediaArchiveLedger`, `VerifiedArchiveReceiptService` | card 3 |
| 3 | `inspection_photo_policy`, `report_import_receipt` | inherited | `InspectionRepository.createInspection`, `ImportDraftWriter` | card 3 |
| 3 | `local_asset_state` | path | `MediaArchiveLedger` | card 3 |
| 3 | `verified_backup_receipt_entry` | composite | `VerifiedArchiveReceiptService` | card 3 |

Card 2 holds 13 tables and card 3 holds 8.
- `photo` has two more writers. `PhotoAssociationRecorder.record` and `PhotoReplacer.replace` store the photo id that their caller gives.
- No production code calls them with a new id. The camera and import pipelines of `:app` take `photoId` as a parameter and have no caller.
- Section 3 of `DATABASE-DESIGN.md` names a property use case, a tenancy use case, an audio recorder and a phrase library loader. None exists in production code.
- Only tests, `e2eTest` and `app/src/debug` fixtures insert rows of `property`, `tenancy`, `phrase_entry` and `audio`.
- Production code updates `tenancy` rows (contact purge, baseline pointer) but creates none.

## How
- `assertUuidV7Ids` reads `SELECT id FROM <table>` for each named table. It fails on a table with no row, so a writer the test missed cannot pass.
- For each id it compares (text, version, variant) with (canonical text, 7, 2). The failure message names the table and the id.
- Each test starts on a fresh in-memory database. The writer under test is the only writer of each table that the test names.
- The `InspectionRepositoryTest` test suppresses `BED-WALL-01` before `createInspection` and restores it after. Both `room_instance` insert paths then run.
- The test asserts three room instances, so a restore path that did not run fails the test.

## Coordination
- T1-DB-IDENTITY-SCHEMA must merge first. This card cites its inventory classes and changes none of its files.
- T1-DB-RECEIPT-ID-WRITERS (card 3) reuses `assertUuidV7Ids` and edits `InspectionRepositoryTest` and `ImportCommitterTest` after this card.
- T3-REPORT-IMPORT-COMMIT (todo, superseded by T3-IMPORT-COMMIT-ANDROID-WIRING) lists the import commit test folder. All its successor cards are merged.

## Size estimate
The prototype adds 53 lines: 24 in `GeneratedIdAssertions.kt`, 15 in `InspectionRepositoryTest`, 8 in `TemplateStoreTest` and 6 in `ImportCommitterTest`.
That leaves 97 lines for this card file's own edits and run records. Keep each record to one line a fact.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Mutants (hygiene)
M1 to M13 each change one production line in the card worktree. M0 rewrites the three sources unchanged. M14 deletes one line of the new test.
No mutant is committed.
Form v4 is `uuid.next().replaceRange(14, 15, "4")`: version 4, same variant and order.

| Mutant | Line at aba5bdc7 | Change | Test that must fail |
|---|---|---|---|
| M0 | the three sources | rewritten unchanged | none; all pass |
| M1 | `TemplateStore.kt:40` | form v4 | `persist writes a UUIDv7 id on each template_version, template_room_def and check_item_def row` |
| M2 | `TemplateStore.kt:53` | form v4 | the same |
| M3 | `TemplateStore.kt:67` | form v4 | the same |
| M4 | `InspectionRepository.kt:88` | form v4 | `each row that the repository creates has a UUIDv7 id` |
| M5 | `InspectionRepository.kt:133` | form v4 | the same |
| M6 | `InspectionRepository.kt:202` | form v4 | the same |
| M7 | `InspectionRepository.kt:288` | form v4 | the same |
| M8 | `InspectionRepository.kt:414` | form v4 | the same |
| M9 | `InspectionRepository.kt:436` | form v4 | the same |
| M10 | `ImportCommitter.kt:74`, first `uuid.next()` | form v4 | `a commit writes a UUIDv7 id on its inspection and photo rows` |
| M11 | `ImportCommitter.kt:74`, second `uuid.next()` | form v4 | the same |
| M12 | `TemplateStore.kt:40` | `uuid.next().replaceRange(19, 20, "0")`: version 7, variant 0 | the M1 test |
| M13 | `TemplateStore.kt:40` | `uuid.next().uppercase()`: not canonical text | the M1 test |
| M14 | the new `InspectionRepositoryTest` test | its `setItemStatus` call deleted | the M4 test, with `inspection_item: no row` |

Stand-in S for the RED of A6 applies M1 to M11 at once.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: the result XML of each of the three classes holds 0 failures and 0 errors.

## Prototype evidence
Scratch worktree on aba5bdc7 with the T1-DB-IDENTITY-SCHEMA prototype, Windows 11, `--offline --no-daemon`. Files: `_local/orch-2026-12-19/issue-601/card2/` of the main checkout.
- RED with stand-in S: exit 1 in 124 s. Only the three new tests fail, each with `<table>: <id> is not a UUIDv7`.
- GREEN: exit 0 in 23 s. TemplateStoreTest 18, InspectionRepositoryTest 66 and ImportCommitterTest 9 tests, 0 failures.
- Mutants: M0 passes. M1 to M14 each fail only their named test, with an AssertionError that names the mutated table. Each restore matched the SHA-256.

## Attempt evidence
Runs on test commit b919d24c (base 371ddbcd), Windows 11, the DoD with `--no-build-cache` added. Files: `_local/lanes/T1-DB-ENTITY-ID-WRITERS/` of the main checkout.
- A6 RED, stand-in S: exit 1, 21 s. Only the three new tests fail: template_version, property_room_config and inspection, each `is not a UUIDv7` (version 4 found).
- A1 to A4 GREEN: exit 0, 44 s. TemplateStoreTest 18, InspectionRepositoryTest 66, ImportCommitterTest 9 tests, 0 failures, 0 errors.

| Mutant | Exit | Failed test | Table in the AssertionError |
|---|---|---|---|
| M0 | 0 | none | none |
| M1 | 1 | the M1 test only | template_version |
| M2 | 1 | the M1 test only | template_room_def |
| M3 | 1 | the M1 test only | check_item_def |
| M4 | 1 | the M4 test only | property_room_config |
| M5 | 1 | the M4 test only | inspection |
| M6 | 1 | the M4 test only | room_instance |
| M7 | 1 | the M4 test only | inspection_item |
| M8 | 1 | the M4 test only | property_item_override |
| M9 | 1 | the M4 test only | room_instance |
| M10 | 1 | the M10 test only | inspection |
| M11 | 1 | the M10 test only | photo |
| M12 | 1 | the M1 test only | template_version (variant 0) |
| M13 | 1 | the M1 test only | template_version (upper case) |
| M14 | 1 | the M4 test only | `inspection_item: no row` |

Each mutant ran alone. Each restore matched the SHA-256 of the sources.
Guard sweep of `assertUuidV7Ids`: no-row check (M14), version (M1 to M11), variant (M12), canonical text (M13). Each loosened form fails its test.

## PR summary

### What
Writer tests show that the template, inspection and import writers write a UUIDv7 id on each new row with a generated key.

### Why / Intent
Issue #601: the schema cannot show a UUID version, and generator tests do not show which id a writer stores.

### How / Behaviour
A test helper reads the ids of named tables and checks text, version and variant. Three existing test classes gain one test each.

### System impact
Test code only. No schema, migration or production code changes.

### Security
The tests use in-memory databases and temporary folders only.

### Tests and review
A stand-in that writes version 4 ids turns the three tests red. Fourteen mutants each fail their named test. R3 reviews the diff.

### Risk
Low. A writer that stops using its UUIDv7 generator now fails `:core:test`.

### Ownership
Card T1-DB-ENTITY-ID-WRITERS, issue #601, card 2 of 4.

### Docs
None. T0-DB-INVARIANT-SCOPE narrows `CLAUDE.md:186` and links these tests.
