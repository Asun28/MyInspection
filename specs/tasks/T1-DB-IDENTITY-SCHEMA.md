---
id: T1-DB-IDENTITY-SCHEMA
title: TableIdentityContractTest checks each table of MyInspectionDatabase against a key and lifecycle inventory in DATABASE-DESIGN.md
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - docs/DATABASE-DESIGN.md
  - android/core/build.gradle.kts
  - android/core/src/test/kotlin/nz/myinspection/core/db/TableIdentityContractTest.kt
  - specs/tasks/T1-DB-IDENTITY-SCHEMA.md
plan_ref: plans/db-identity.md
requirements:
  - R1. The section "Table identity contract" of docs/DATABASE-DESIGN.md shall list each table of MyInspectionDatabase once, with its key class, its primary key columns and whether it has lifecycle columns.
  - R2. IF the schema of MyInspectionDatabase.Schema.create has a table that the inventory does not list, or the inventory lists a table twice or one that the schema lacks, THEN TableIdentityContractTest shall fail and name that table.
  - R3. IF a table's primary key differs from its row, a key column is not TEXT NOT NULL, or the class does not fit the key (generated is exactly id, composite has several columns), THEN the test shall fail and name the table.
  - R4. The test shall check updated_at and deleted_at one at a time. A table with lifecycle yes needs updated_at INTEGER NOT NULL and a nullable deleted_at INTEGER, and a table with lifecycle no has neither.
  - R5. WHEN docs/DATABASE-DESIGN.md changes, Gradle shall run TableIdentityContractTest again and not report :core:test as up to date.
  - R6. The section shall state (a) the meaning of each key class, (b) the meaning of each lifecycle value, (c) that the test checks no UUID version, and (d) that CI skips Gradle on a docs-only pull request.
forbid:
  - A change to a frozen path, a migration, a schema snapshot, production Kotlin, a stored identifier or CLAUDE.md
non_goals:
  - "Writer tests that a new generated id is a UUIDv7, for the entity, template and capture writers (T1-DB-ENTITY-ID-WRITERS, card 2 of issue 601)."
  - "Writer tests for the receipts and the remaining writers, identity reuse for inherited keys, and receipt time and revocation columns (T1-DB-RECEIPT-ID-WRITERS, card 3 of issue 601)."
  - "The narrower root rule at CLAUDE.md:186 and the other universal wording, such as DATABASE-DESIGN.md:324 on a9d5168f (T0-DB-INVARIANT-SCOPE, card 4 of issue 601, after cards 1 to 3)."
  - "The diagnostics database of DATABASE-DESIGN.md section 8 (T5-OPERATION-EVENT-STORE). The test reads MyInspectionDatabase only."
  - "A CI change that runs Gradle on a docs-only pull request."
  - "An inventory row in another form. The pattern reads no table from it, so the test reports those tables as unlisted (fail closed)."
acceptance:
  - "A1 [R1] [R2] [R3] [R4] TableIdentityContractTest - the generated schema has no violation, the classes count 17 generated, 2 inherited, 1 path and 1 composite, and six named tables have no lifecycle columns (dod)."
  - "A2 [R3] [R4] TableIdentityContractTest - fixture tables pass: a generated key with and without lifecycle columns, and inherited, path and composite keys without them (dod)."
  - "A3 [R4] TableIdentityContractTest - each of five lifecycle fixtures gives exactly its one violation: missing, nullable or mistyped column, or a column on a table without lifecycle columns (dod)."
  - "A4 [R2] [R3] TableIdentityContractTest - an unlisted table, a row with no table, a table listed twice with the same or another row, a wrong key, a key that is not TEXT NOT NULL and three wrong classes each give exactly their violations (dod)."
  - "A5 [R5] After a green DoD, a one-word edit of the inventory makes the next DoD run the test and exit 1. Attempt evidence holds both runs."
  - "A6 [R6] The section makes statements (a) to (d) (reviewer-verified against the diff)."
  - "A7 RED first - with the test file alone on this card's base, the DoD exits 1 in A1 with 21 'no inventory row' lines. Attempt evidence holds the exit code and the failure."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.db.TableIdentityContractTest"
dod_exit: 0
dod_assert: TableIdentityContractTest runs 4 tests on real SQLite and all pass. The schema of MyInspectionDatabase matches the inventory of DATABASE-DESIGN.md. With the test alone on base it exits 1.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants M1 to M13 of section Mutants, one at a time, each restored by bytes and checked by SHA-256. Each mutant except M12 must fail its named test with an assertion, and the unmutated file M0 must pass. M12 follows its own steps.
doc_sync: None after merge. T0-DB-INVARIANT-SCOPE links the root rule to the new section.
---

# T1-DB-IDENTITY-SCHEMA

## Deliverable
`TableIdentityContractTest` checks each table of `MyInspectionDatabase` against a key and lifecycle inventory in `docs/DATABASE-DESIGN.md` (issue #601).
- New section "Table identity contract" in `docs/DATABASE-DESIGN.md`, at the end of section 3.
- New test `TableIdentityContractTest`. It reads that section and the schema that `MyInspectionDatabase.Schema.create` builds.
- `android/core/build.gradle.kts` declares the document as an input of `:core:test`.

## Why
Issue #601: `CLAUDE.md:186` asks for a UUIDv7 key with `updated_at` and `deleted_at` on every table.
On a9d5168f, 15 of the 21 tables have an `id` key and both lifecycle columns. Six tables have neither lifecycle column, and four of them have no `id` key.
A SQLite `TEXT` declaration cannot show a UUID version, so the schema test checks key shape only.

| Class | Key | Lifecycle | Tables |
|---|---|---|---|
| generated | `id` | yes | 15 tables, from `audio` to `tenancy` |
| generated | `id` | no | `report_export_receipt`, `verified_backup_receipt` |
| inherited | `inspection_id` | no | `inspection_photo_policy`, `report_import_receipt` |
| path | `rel_path` | no | `local_asset_state` |
| composite | `receipt_id`, `rel_path` | no | `verified_backup_receipt_entry` |

## Decision
The owner asked Codex for solutions on 2026-12-20, and that solution decides (answer M2, issue #601, class READY).
It splits issue #601 into four cards, in this order:
1. T1-DB-IDENTITY-SCHEMA, this card: the inventory and the schema fixtures.
2. T1-DB-ENTITY-ID-WRITERS: writer tests that each new entity, template and capture id has UUID version 7 and the RFC 9562 variant.
3. T1-DB-RECEIPT-ID-WRITERS: the same for the receipts and the remaining writers, and identity reuse for the two inherited keys.
4. T0-DB-INVARIANT-SCOPE: the narrower root rule at `CLAUDE.md:186` and the document links, after cards 1 to 3 pass.

`plans/db-identity.md` records this order, the boundaries and the risks. Register it with this card.

No card changes a `.sq` file, a migration, a stored identifier or a production writer.
Until card 4 merges, `CLAUDE.md:186` and `DATABASE-DESIGN.md:324` still state the universal rule.

## How
- The section has one table: key class, primary key, lifecycle and the tables of that class.
- The test reads the rows of the first table under the heading `### Table identity contract`, up to the next heading.
- A row that the pattern cannot read adds no table. The schema check then reports its tables as unlisted.
- The inventory stays a list of rows until the check, so a table listed twice is reported, also when both rows agree.
- The schema comes from one query of `sqlite_master` joined with `pragma_table_info`. It filters no table name, so a `sqlite_sequence` table from an `AUTOINCREMENT` key also fails as unlisted.
- The checker returns one line per difference. Each test asserts the exact list of lines.
- The fixtures create tables in a fresh in-memory database and use their own inventory, not the document.
- The Gradle test task reads the document through `user.dir`. The new input line stops a stale UP-TO-DATE result after a document edit.

## Coordination
- T1-CONTEXT-PRUNE is retired by the owner's ruling of 2026-12-20. Its A5 named media schema checks. No registered card holds that duty now, so this card depends on no card.
- T5-OPERATION-EVENT-STORE (todo) also lists `android/core/build.gradle.kts`. The two cards do not run at the same time.
- A later card that adds a table to `MyInspectionDatabase` adds its inventory row in the same pull request.
- CI skips Gradle on a pull request that changes only Markdown or `docs/` (`scripts/ci-docs-scope.ps1`). Card 4 and any other docs-only edit of the section run this DoD by hand.

## Size estimate
The prototype on a9d5168f adds 131 lines: 112 in the test, 18 in `DATABASE-DESIGN.md` and 1 in `build.gradle.kts`.
That leaves 19 lines for run records. Keep each record to one line a fact.
The plan is registered with this card, so it is not part of the card PR.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Mutants (hygiene)
Each mutant changes one line of `TableIdentityContractTest.kt`. The test name is the one that must fail.

| Mutant | Change | Test that must fail |
|---|---|---|
| M1 | an unlisted table is not reported | a table with no row, a row with no table, a table listed twice and each wrong key fail |
| M2 | a row with no table is not reported | the same |
| M3 | the primary key is not compared | the same |
| M4 | a key column that is not TEXT NOT NULL passes | the same |
| M5 | `generated` is not tied to an `id` key | the same |
| M6 | `composite` is not tied to several key columns | the same |
| M7 | a missing lifecycle column passes | each lifecycle column fails on its own when it is missing or misdeclared |
| M8 | a lifecycle column on a table without lifecycle columns passes | the same |
| M9 | lifecycle nullability is not compared | the same |
| M10 | the lifecycle column type is not compared | the same |
| M11 | every inventory row reads as lifecycle yes | the generated schema matches the inventory of DATABASE-DESIGN |
| M13 | a table listed twice is not reported | the same as M1 |

M12 is the Gradle input check of A5. Delete the input line, run the DoD, edit the inventory, and run the DoD again without deleting the old results. The second run must leave `:core:test` up to date and exit 0. With the line, the same steps exit 1 in A1. Restore the line.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: the result XML of `TableIdentityContractTest` holds 4 tests and 0 failures.

## Prototype evidence
Scratch worktree on a9d5168f, Windows 11, `--offline --no-daemon`. Files: `_local/orch-2026-12-19/issue-601/` of the main checkout.
- RED, test file alone: exit 1 in 32 s. A1 fails with 21 lines `<table>: no inventory row`. The three fixture tests pass.
- RED stand-in, the section with one row `generated | id | yes` for all 21 tables (the root rule): exit 1. A1 lists 20 lines, all for the six tables.
- GREEN: exit 0 in 18 s, 4 tests, 0 failures.
- Mutants M1 to M11 and M13: each fails only its named test with an assertion. M0 passes, and the SHA-256 matched after each restore.
- M12: with the input line, the edit `tenancy` to `tenancyx` exits 1 in A1. Without it, the test task does not run and the DoD exits 0.

## Attempt evidence

| Item | Proof | Result |
|---|---|---|
| A1-A4 | DoD on a43b7abc, also with `--no-build-cache` | exit 0, 4 tests, 0 failures |
| A5 | DoD twice, outputs kept, `tenancy` to `tenancyx` | run 1 exit 0 up to date; run 2 exit 1 in A1: `tenancy: no inventory row, tenancyx: no table` |
| A6 | New section, lines 3 to 7 | states (a) to (d); R3 verifies |
| A7 | RED e07ac0d2, DoD plus `--no-build-cache` | exit 1 in A1, 21 `no inventory row` lines; plain DoD exit 0 from a build-cache hit (doc not yet an input) |
| Guards | Mutants M1 to M11 and M13 one at a time; M0 | each fails only its named test (1 of 4); M0 passes; SHA-256 matched after each restore |
| M12 | Input line deleted, edit, DoD with outputs kept | exit 0, test task up to date; line restored, SHA-256 matched |

## PR summary

### What
`TableIdentityContractTest` checks each table of `MyInspectionDatabase` against a key and lifecycle inventory in `docs/DATABASE-DESIGN.md`.

### Why / Intent
Issue #601: the root rule asks for a UUIDv7 key and two lifecycle columns on every table, and six tables follow other designs.

### How / Behaviour
The test reads the inventory section and the generated SQLite schema. It fails on an unlisted table, a missing table, and a key or lifecycle column that differs.

### System impact
One new test, one document section and one Gradle input line. No schema, migration or production code changes.

### Security
The test reads one tracked document and writes nothing outside in-memory databases.

### Tests and review
Fixtures cover a generated key with and without lifecycle columns, the three other key classes, and each failure line. R3 reviews the diff.

### Risk
Low. A new table without an inventory row now fails `:core:test`.

### Ownership
Card T1-DB-IDENTITY-SCHEMA, issue #601, card 1 of 4.

### Docs
`docs/DATABASE-DESIGN.md` gains the inventory. T0-DB-INVARIANT-SCOPE narrows `CLAUDE.md:186`.
