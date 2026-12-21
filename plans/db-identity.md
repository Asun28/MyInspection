---
slug: db-identity
title: The tables of MyInspectionDatabase get a tested key and lifecycle inventory, then writer tests, then a narrower root rule, in the order the #601 solution sets
spec: docs/DATABASE-DESIGN.md
size: T1
status: draft
created: 2026-12-21T00:00:00Z
---

# Table identity

This plan holds the cards of issue #601.
The design source is `docs/DATABASE-DESIGN.md`, section 3 and section 7, and the `.sq` files under `android/core/src/main/sqldelight/nz/myinspection/core/db/`.
`CLAUDE.md:186` asks for a UUIDv7 key with `updated_at` and `deleted_at` on every table. On a9d5168f, 6 of the 21 tables follow other designs.
On 2026-12-20 the owner asked for Codex's solutions on all open issues. That solution is the decision of each card.

## Files that change
- docs/DATABASE-DESIGN.md (T1-DB-IDENTITY-SCHEMA; later links from T0-DB-INVARIANT-SCOPE)
- android/core/build.gradle.kts (T1-DB-IDENTITY-SCHEMA)
- android/core/src/test/kotlin/nz/myinspection/core/db/TableIdentityContractTest.kt (new) (T1-DB-IDENTITY-SCHEMA)
- android/core/src/test/ (existing writer tests; T1-DB-ENTITY-ID-WRITERS, T1-DB-RECEIPT-ID-WRITERS)
- CLAUDE.md (T0-DB-INVARIANT-SCOPE)
- docs/inspection-app-requirements.md (T0-DB-INVARIANT-SCOPE)

## Order of work
1. T1-DB-IDENTITY-SCHEMA: an inventory of the 21 tables in `docs/DATABASE-DESIGN.md` and a test that checks it against the generated schema.
2. T1-DB-ENTITY-ID-WRITERS: the existing entity, template and capture writer tests assert UUID version 7 and the RFC 9562 variant on each new generated id.
   Tables: `template_version`, `template_room_def`, `check_item_def`, `property_room_config`, `property_item_override`, `inspection`, `room_instance`, `inspection_item` and `photo`. `property`, `tenancy`, `phrase_entry` and `audio` have no production insert, so no test.
3. T1-DB-RECEIPT-ID-WRITERS: the same for the receipt writers and the remaining writers, and that an inherited key reuses its inspection id. Receipt time and revocation columns keep their meaning.
   Tables: `notice`, `supplement`, `report_export_receipt`, `verified_backup_receipt`, `inspection_photo_policy`, `report_import_receipt`, `local_asset_state` and `verified_backup_receipt_entry`.
4. T0-DB-INVARIANT-SCOPE: `CLAUDE.md:186`, `docs/inspection-app-requirements.md:75-76` and `DATABASE-DESIGN.md:342` point to the inventory. Section 3 states that `property`, `tenancy`, `audio` and `phrase_entry` have no production insert. It runs after cards 1 to 3 pass.

## 7. Task split (dependencies and parallel windows)

| Card | Priority | Output | depends_on | Parallel window | Budget |
|---|---|---|---|---|---|
| T1-DB-IDENTITY-SCHEMA | MUST | Inventory and schema test | - | W1 | 150 |
| T1-DB-ENTITY-ID-WRITERS | MUST | Writer assertions for entities, templates and capture | T1-DB-IDENTITY-SCHEMA | W2 | 150 |
| T1-DB-RECEIPT-ID-WRITERS | MUST | Writer assertions for receipts and the rest | T1-DB-ENTITY-ID-WRITERS | W3 | 150 |
| T0-DB-INVARIANT-SCOPE | MUST | Narrower root rule and document links | T1-DB-RECEIPT-ID-WRITERS | W4 | 150 |

Cards 1 to 4 are drafted. Cards 2 to 4 use the classes of the card 1 inventory.

## Boundaries
- No card changes a `.sq` file, a migration, a schema snapshot, a stored identifier or a production writer.
- The schema test checks key shape and lifecycle columns. Only writer tests can show a UUID version.
- The diagnostics database of section 8 is out of scope. T5-OPERATION-EVENT-STORE would create it.
- T1-CONTEXT-PRUNE is retired (owner ruling 2026-12-20). No card depends on it.

## Risks
- CI skips Gradle on a pull request that changes only Markdown or `docs/`. A docs-only edit of the inventory, card 4 included, runs the schema test by hand.
- T5-OPERATION-EVENT-STORE (registered, not run) also lists `android/core/build.gradle.kts`, so it does not run beside card 1.
- T5-LOCAL-MEDIA-RETENTION (registered, not run) lists the `media/archive/` main and test folders, so it does not run beside T1-DB-RECEIPT-ID-WRITERS.
- A later card that adds a table to `MyInspectionDatabase` adds its inventory row in the same pull request.

## Proof
- Each card: a RED run first, its DoD and its R4 mutants.
- After card 1 merges, every Gradle run of `:core:test` checks the inventory against the schema.
