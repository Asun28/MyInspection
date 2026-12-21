---
id: T0-DB-INVARIANT-SCOPE
title: CLAUDE.md, the requirements and DATABASE-DESIGN.md scope the UUIDv7 and lifecycle rule to the table identity inventory, and section 3 names only real write owners
status: todo
depends_on: [T1-DB-RECEIPT-ID-WRITERS]
parallelizable_with: []
allow_paths:
  - CLAUDE.md
  - docs/DATABASE-DESIGN.md
  - docs/inspection-app-requirements.md
  - specs/tasks/T0-DB-INVARIANT-SCOPE.md
plan_ref: plans/db-identity.md
sweep: "git grep on 371ddbcd for UUIDv7, updated_at, deleted_at, every table, 每表 and 每张表 over CLAUDE.md, AGENTS.md, README.md, REVIEW.md, context/, docs/, .claude/skills/ and .claude/workflows/. Three statements give the rule for every table: CLAUDE.md:186, docs/inspection-app-requirements.md:75-76 and docs/DATABASE-DESIGN.md:342. This card scopes all three. The other hits are generic guidance, the generator, the diagnostics design or archived cards; non_goals names each. No test under tests/ or scripts/ reads the changed wording."
requirements:
  - R1. The CLAUDE.md key invariant shall state that (a) the `Table identity contract` governs MyInspectionDatabase tables, (b) a generated key is a UUIDv7 id, never an autoincrement integer, (c) lifecycle yes tables have updated_at and deleted_at, and (d) diagnostics tables follow section 8.
  - R2. Section 4 of docs/inspection-app-requirements.md shall ask for (a) no autoincrement key, (b) a UUIDv7 generated key, and (c) updated_at and deleted_at on lifecycle yes tables, and name the `Table identity contract` for each table.
  - R3. The schema-test gate of DATABASE-DESIGN.md section 9 shall state that (a) schema tests check main-database tables against the `Table identity contract`, (b) diagnostics schema tests check key shape and both lifecycle columns, and (c) diagnostics writer tests verify UUIDv7 ids.
  - R4. The section 3 table of DATABASE-DESIGN.md shall state (a) that property, tenancy, audio and phrase_entry have no production insert, and (b) which production classes update tenancy rows.
  - R5. The `Table identity contract` section shall state (a) that a generated id is a UUIDv7, (b) the writer test helpers and test classes of cards 2 and 3, and (c) that it is the authority for CLAUDE.md.
  - R6. WHEN docs/DATABASE-DESIGN.md changes in this card, the DoD shall run TableIdentityContractTest, and the test shall pass.
forbid:
  - A change to a .sq file, a migration, a schema snapshot, Kotlin code, a test, a script, a stored identifier or another card
non_goals:
  - "docs/DATABASE-DESIGN.md:273, which says backup and restore receipts keep updated_at and deleted_at. It belongs to the section 8 design of T5-OPERATION-EVENT-STORE, which plans/db-identity.md places out of scope. verified_backup_receipt has neither column today."
  - "The write-authority matrix of DATABASE-DESIGN.md section 4. Its row Tenancy contact names who may create the contact, not code that exists."
  - "Generic guidance that names UUIDv7 or soft delete for any project: .claude/skills/database-design/SKILL.md, docs/lessons/database.md, rubric 13 of docs/QUALITY-RUBRIC.md and the audit lens of .claude/workflows/plan-forge.mjs."
  - "Statements that are not the rule for every table: DATABASE-DESIGN.md section 1 and section 8, ADR 0003 (the generator), docs/inspection-app-requirements.md:330 and :354, and archived cards."
  - "The dod_assert of T5-OPERATION-EVENT-STORE, which asks the same of its own diagnostics tables. It is another card's contract."
  - "Write owners of section 3 that exist under a looser name, such as Photo recorder and Notice use case."
  - "A permanent test of this wording. The DoD checks it for this card only."
acceptance:
  - "A1 [R1] The DoD finds that each CLAUDE.md line naming UUIDv7 also names the Table identity contract (dod)."
  - "A2 [R2] The DoD finds that each requirements line naming **UUIDv7** or deleted_at also names the Table identity contract (dod)."
  - "A3 [R3] The DoD finds that the schema-test gate of section 9 names the Table identity contract (dod)."
  - "A4 [R4] The DoD finds that the section 3 write owner of property, tenancy, audio and phrase_entry starts with None (dod)."
  - "A5 [R5] The DoD finds assertUuidV7Ids and assertInheritedIds in the Table identity contract section (dod)."
  - "A6 [R6] In the same DoD run, TableIdentityContractTest runs 4 tests and all pass (dod)."
  - "A7 [R1] [R2] [R3] [R4] [R5] The changed text makes each listed statement and keeps every storage format (reviewer-verified against the diff)."
  - "A8 RED first - on this card's base the DoD exits 1 before Gradle runs, with the ten [DOD-FAIL] lines of section Prototype evidence. Attempt evidence holds the exit code and the lines."
  - "A9 Mutants M1 to M10 of section Mutants each fail with their named message, and M0 passes. Attempt evidence holds one line per mutant."
  - "A10 The full local selftest completed on the candidate commit. Every failure meets the base-comparison conditions in Selftest before merge. Attempt evidence records the commits, commands, result lines and diagnostic comparison."
dod_command: python -B -c "import sys,pathlib;R=lambda p:pathlib.Path(p).read_text(encoding='utf-8');T='Table identity contract';c=R('CLAUDE.md').splitlines();q=R('docs/inspection-app-requirements.md').splitlines();d=R('docs/DATABASE-DESIGN.md');s3=d.partition('## 3. Table lifecycle and ownership')[2].partition('### '+T);inv=s3[2].partition('## 4.')[0];s9=d.partition('## 9. Acceptance gates')[2].partition('## 10.')[0].splitlines();ok=lambda L,k:any(k in l for l in L) and all(T in l for l in L if k in l);own={x[1].strip().strip(chr(96)):x[3].strip() for x in [l.split('|') for l in s3[0].splitlines()] if len(x)>4};F=[m for m,v in [('CLAUDE.md states UUIDv7 without the '+T,ok(c,'UUIDv7')),('the requirements state UUIDv7 keys without the '+T,ok(q,'**UUIDv7**')),('the requirements state deleted_at without the '+T,ok(q,'deleted_at')),('DATABASE-DESIGN.md section 9 states schema tests without the '+T,ok(s9,'Schema tests'))]+[('DATABASE-DESIGN.md section 3 names a write owner of '+t+' that production code does not have',own.get(t,'').startswith('None')) for t in ('property','tenancy','audio','phrase_entry')]+[('the '+T+' section does not name '+h,h in inv) for h in ('assertUuidV7Ids','assertInheritedIds')] if not v];[print('[DOD-FAIL] '+m) for m in F];print('[DOD-DOCS-PASS]') if not F else None;sys.exit(len(F)>0)" && cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.db.TableIdentityContractTest"
dod_exit: 0
dod_assert: The Python check prints [DOD-DOCS-PASS], and TableIdentityContractTest then runs 4 tests on real SQLite with 0 failures. On the card's base the Python check exits 1 with ten [DOD-FAIL] lines, and Gradle does not run.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants M0 to M10 of section Mutants, one at a time, each restored by bytes and checked by SHA-256. Each mutant except M0 must fail the DoD with its named message; M0 must pass.
doc_sync: None after merge. This card is the doc sync of cards 1 to 3 of issue 601.
---

# T0-DB-INVARIANT-SCOPE

## Deliverable
The UUIDv7 and lifecycle-column rule names the table identity inventory as its authority, in every place that stated it for every table (issue #601).
- `CLAUDE.md:186`: the key invariant points to the `Table identity contract` of `docs/DATABASE-DESIGN.md`.
- `docs/inspection-app-requirements.md:75-76`: the same scope for the two hard requirements.
- `docs/DATABASE-DESIGN.md:342`: the schema-test gate of section 9 checks the main database against the inventory. Writer tests, not schema tests, verify UUIDv7 diagnostics ids.
- `docs/DATABASE-DESIGN.md:31`, `:32`, `:39`, `:43`: section 3 states that four tables have no production insert caller.
- `docs/DATABASE-DESIGN.md:52`: the inventory section links the writer tests of cards 2 and 3.

## Why
Issue #601: the root rule asks for a UUIDv7 key with `updated_at` and `deleted_at` on every table.
Six of the 21 tables have neither lifecycle column, and four have no `id` key.
Read literally, the rule flags approved designs and invites needless migrations.
Cards 1 to 3 added the inventory, the schema test and the writer tests. This card narrows the wording that remains.
Section 3 also names a property use case, a tenancy use case, an audio recorder and a phrase library loader as write owners.
No production code inserts rows of `property`, `tenancy`, `audio` or `phrase_entry` (found by the T1-DB-ENTITY-ID-WRITERS drafter, checked again here).
`PhraseLoader` exists, but it reads its JSON file into memory only.

## Decision
The owner asked Codex for solutions on 2026-12-20, and that solution decides (answer M2, issue #601, class READY).
Card 4 of its four cards: root wording and authoritative-document links, after cards 1 to 3 pass.
Codex: "Narrow the root instruction only after these checks pass. Change no `.sq`, migration, stored identifier or production writer behavior."
This card changes Markdown only. The storage format stays as it is.

## What changes
Lines are as on 371ddbcd. Cards 2 and 3 change no Markdown.

| Place | Before | After |
|---|---|---|
| `CLAUDE.md:186` | UUIDv7 key on every table; `updated_at` and `deleted_at` on every table | For `MyInspectionDatabase` the inventory defines each table's key and lifecycle columns. A `generated` key is a UUIDv7 `id`, never an autoincrement integer. A lifecycle `yes` table has both columns. The diagnostics database follows section 8 |
| `inspection-app-requirements.md:75` | primary keys use UUIDv7 | no autoincrement key; a generated key is a UUIDv7; the inventory names each table's key |
| `inspection-app-requirements.md:76` | every table has both columns | the tables marked lifecycle `yes` in the inventory have both columns; `no` tables have neither |
| `DATABASE-DESIGN.md:31` | `property`: Property use case | None yet (planned: a property use case) |
| `DATABASE-DESIGN.md:32` | `tenancy`: Tenancy use case + retention service | None for inserts yet. `ContactRetentionService` purges contact. `InspectionRepository` and `DraftDiscard` set or clear the baseline |
| `DATABASE-DESIGN.md:39` | `audio`: Audio recorder | None yet; recording starts in V2 (planned: an audio recorder) |
| `DATABASE-DESIGN.md:43` | `phrase_entry`: Phrase library loader | None; `PhraseLoader` reads `phrases-v1.json` into memory and writes no row |
| after `DATABASE-DESIGN.md:43` | - | A `None` owner means no production insert. Only tests and the `e2eTest` and `app/src/debug` fixtures insert rows |
| after `DATABASE-DESIGN.md:52` | - | A `generated` id is a UUIDv7. The writer test helpers and test classes of cards 2 and 3. The section is the authority for `CLAUDE.md`, and a new table adds its row |
| `DATABASE-DESIGN.md:342` | schema tests require UUIDv7 and both columns on every table | Schema tests check main-database tables against the inventory. Diagnostics schema tests check key shape and both columns. Diagnostics writer tests verify UUIDv7 ids. The counter clause is split into two sentences |

## How
- `CLAUDE.md:186` is English, so the DoD can anchor on ASCII text (L165, L17). The requirements lines stay Chinese and carry the ASCII name `Table identity contract`.
- The Python check of the DoD reads the three files as UTF-8. It prints one `[DOD-FAIL]` line for each failed assertion, then exits 1.
- It checks the rule lines by a key word: `UUIDv7` in `CLAUDE.md`, `**UUIDv7**` and `deleted_at` in the requirements, and `Schema tests` in section 9.
- Each such line must also name `Table identity contract`, and at least one such line must exist. A deleted rule therefore fails too.
- It reads the write owner as the third cell of each section 3 row, up to the heading `### Table identity contract`.
- CI skips Gradle on a pull request that changes only Markdown or `docs/` (`scripts/ci-docs-scope.ps1`). The DoD therefore runs `TableIdentityContractTest` by hand, as card 1 asks.
- The production facts, checked on 371ddbcd under `android/*/src/main`: no call of `propertyQueries.insert`, `tenancyQueries.insert`, `audioQueries.insert` or `phraseEntryQueries.insert`.
- `tenancy` rows change through `ContactRetentionService.purge`, `InspectionRepository.createInspection` and `DraftDiscard`. `audio` rows are read by `InspectionSnapshotAssembler` only.

## Coordination
- T1-DB-RECEIPT-ID-WRITERS must merge first, and T1-DB-ENTITY-ID-WRITERS before it. The inventory text names their helpers and test classes.
- T1-DB-IDENTITY-SCHEMA (merged, PR 665) owns the inventory. This card adds two lines above its table and changes no row.
- T0-NEW-WORK-ROUTE and T0-NEW-WORK-ENTRYPOINTS (todo) also list `CLAUDE.md`. They change other lines, and the orchestrator runs them one at a time with this card.
- T5-OPERATION-EVENT-STORE (todo) reads section 8 and section 9 of `DATABASE-DESIGN.md`. The section 9 line keeps its diagnostics clause for that card.

## Selftest before merge
`CLAUDE.md:116` asks for a full local selftest before merge of a meta-layer change. `CLAUDE.md:29` names `CLAUDE.md` as meta-layer.
`check-cards.ps1` computes tier 0 for this card, and aidlc computes tier S. The full selftest runs either way.
The gate map of `scripts/selftest.ps1` routes `CLAUDE.md` and `docs/*.md` to gates 3, 4, 5, 8, 11, 14 and 16. It routes the card file to gate 10.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` from the card worktree on the candidate commit, with the PowerShell tool (L17).
The run is not part of `dod_command`: it can take longer than 30 minutes under load.
Under load the git cases of T37-CIGATE/DEADLINE fail today. The cards of issue #663 repair them and are held for the owner.
A failure there still needs the base comparison below. It has no advance exemption.
This card changes no check. For any failure, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Record both commit IDs, commands, result lines and failure diagnostics in Attempt evidence.
Accept only a failure that base reproduces at the same check with matching diagnostics. List any ignored timing or temporary-path differences.
Do not exempt a whole gate because one check already fails on base. Record the checks skipped after a failure as unverified.
Any other failure stops the card for an owner ruling.
After an R3 repair that changes `CLAUDE.md` or a `docs/` file, run the full selftest again before the next R3.

## Size estimate
The prototype changes 20 lines: 14 in `DATABASE-DESIGN.md`, 4 in the requirements and 2 in `CLAUDE.md`.
That leaves 130 lines for this card file's own edits and run records. Keep each record to one line a fact.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Mutants (hygiene)
Each mutant changes one line of the candidate. M1 to M8 put back the base line. No mutant is committed.

| Mutant | Line | Change | Message that must appear |
|---|---|---|---|
| M0 | the three files | rewritten unchanged | none; DoD exit 0 |
| M1 | `CLAUDE.md:186` | base line | `CLAUDE.md states UUIDv7 without the Table identity contract` |
| M2 | requirements `:75` | base line | `the requirements state UUIDv7 keys without the Table identity contract` |
| M3 | requirements `:76` | base line | `the requirements state deleted_at without the Table identity contract` |
| M4 | section 9 gate | base line | `DATABASE-DESIGN.md section 9 states schema tests without the Table identity contract` |
| M5 | section 3 `property` row | base line | `... names a write owner of property that production code does not have` |
| M6 | section 3 `tenancy` row | base line | the same for `tenancy` |
| M7 | section 3 `audio` row | base line | the same for `audio` |
| M8 | section 3 `phrase_entry` row | base line | the same for `phrase_entry` |
| M9 | the writer-test line of the inventory section | deleted | `the Table identity contract section does not name assertUuidV7Ids`, and the same for `assertInheritedIds` |
| M10 | inventory row `generated` `yes` | `` `tenancy` `` becomes `` `tenancyx` `` | `[DOD-DOCS-PASS]`, then `TableIdentityContractTest` fails in A1 and the DoD exits 1 |

M10 shows that the Gradle step of the DoD runs again after a docs-only edit of the inventory.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `[DOD-DOCS-PASS]`, then the result XML of `TableIdentityContractTest` holds 4 tests and 0 failures.

## Prototype evidence
Scratch worktree D:/k/m601d on master 130e68b2 with the prototypes of cards 1 to 3 (base 15fafdb7), Windows 11. Files: `_local/orch-2026-12-19/issue-601/card4/` of the main checkout.
- RED (`red.txt`): on base the DoD exits 1 in 0.2 s with ten `[DOD-FAIL]` lines that cover A1 to A5. Gradle does not run.
- GREEN (`dod.txt`): exit 0 in 17 s, `[DOD-DOCS-PASS]`, `TableIdentityContractTest` 4 tests and 0 failures. The result XML is from that run.
- Routed gates (`selftest-routed.txt`, on the round 1 text): `-Only 3,4,5,8,10,11,14,16` exit 0 in 444 s, `failed=none`.
- Mutants (`mutants.txt`): M0 passes. M1 to M8 each exit 1 with only their named line, and M9 with its two lines.
- M10 prints `[DOD-DOCS-PASS]`. Then A1 of `TableIdentityContractTest` fails with `tenancy: no inventory row, tenancyx: no table`, and the DoD exits 1.
- Each restore matched the SHA-256.

## Attempt evidence
Base 84492a68. Docs candidate 21cf8776 (R3 decision 1 repair of 0e7a485a). Lane files: `_local/lanes/T0-DB-INVARIANT-SCOPE/`.

| Item | Proof | Result |
|---|---|---|
| A1-A5 | Python step of the DoD on 21cf8776 | `[DOD-DOCS-PASS]` |
| A6 | Gradle step of the same DoD run | `TableIdentityContractTest` tests=4 failures=0, exit 0 |
| A7 | R3 against the diff | R3 decision 1 blocked on the writer test classes; line 56 now names them |
| A8 | DoD on 84492a68 | exit 1; Gradle did not run; the ten lines below |
| A9 | `mutants.ps1 -Base 84492a68` on 21cf8776 | one line per mutant below; every restore matched its SHA-256 |
| A10 | `pwsh -NoProfile -File scripts/selftest.ps1 -Parallel` | 0e7a485a: `selftest: PASS`, 5 shards exit 0, 1228 s. 21cf8776: `selftest: PASS`, 5 shards exit 0, 1250 s. No failure, so no base comparison |

A8 RED, exit 1, Gradle not run:
- `[DOD-FAIL] CLAUDE.md states UUIDv7 without the Table identity contract`
- `[DOD-FAIL] the requirements state UUIDv7 keys without the Table identity contract`
- `[DOD-FAIL] the requirements state deleted_at without the Table identity contract`
- `[DOD-FAIL] DATABASE-DESIGN.md section 9 states schema tests without the Table identity contract`
- `[DOD-FAIL] DATABASE-DESIGN.md section 3 names a write owner of property that production code does not have`
- `[DOD-FAIL] DATABASE-DESIGN.md section 3 names a write owner of tenancy that production code does not have`
- `[DOD-FAIL] DATABASE-DESIGN.md section 3 names a write owner of audio that production code does not have`
- `[DOD-FAIL] DATABASE-DESIGN.md section 3 names a write owner of phrase_entry that production code does not have`
- `[DOD-FAIL] the Table identity contract section does not name assertUuidV7Ids`
- `[DOD-FAIL] the Table identity contract section does not name assertInheritedIds`

A9 mutants on 21cf8776:
- M0 exit 0: `[DOD-DOCS-PASS]`
- M1 exit 1: `[DOD-FAIL] CLAUDE.md states UUIDv7 without the Table identity contract`
- M2 exit 1: `[DOD-FAIL] the requirements state UUIDv7 keys without the Table identity contract`
- M3 exit 1: `[DOD-FAIL] the requirements state deleted_at without the Table identity contract`
- M4 exit 1: `[DOD-FAIL] DATABASE-DESIGN.md section 9 states schema tests without the Table identity contract`
- M5 exit 1: `[DOD-FAIL] ... names a write owner of property that production code does not have`
- M6 exit 1: `[DOD-FAIL] ... names a write owner of tenancy that production code does not have`
- M7 exit 1: `[DOD-FAIL] ... names a write owner of audio that production code does not have`
- M8 exit 1: `[DOD-FAIL] ... names a write owner of phrase_entry that production code does not have`
- M9 exit 1: `[DOD-FAIL] the Table identity contract section does not name assertUuidV7Ids` and `... assertInheritedIds`
- M10 exit 1: `[DOD-DOCS-PASS]`, then A1 fails: `expected [[]] but found [[tenancy: no inventory row, tenancyx: no table]]`

## PR summary

### What
The UUIDv7 and lifecycle-column rule of `CLAUDE.md`, the requirements and `DATABASE-DESIGN.md` names the table identity inventory as its authority.

### Why / Intent
Issue #601: the rule asked for a UUIDv7 key and both lifecycle columns on every table, and six tables follow other approved designs.

### How / Behaviour
Three rule statements now apply to generated keys and lifecycle `yes` tables and point to the inventory. Section 3 states that four tables have no production insert caller.

### System impact
Markdown only. No schema, migration, Kotlin or test changes.

### Security
None. The change adds no data, path or command.

### Tests and review
The DoD checks each rule line and the section 3 owners, then runs `TableIdentityContractTest`. Ten mutants each fail with their named message. R3 reviews the diff.

### Risk
Low. An agent that reads only `CLAUDE.md` now follows the inventory link for a non-`generated` key.

### Ownership
Card T0-DB-INVARIANT-SCOPE, issue #601, card 4 of 4.

### Docs
`CLAUDE.md`, `docs/inspection-app-requirements.md` and `docs/DATABASE-DESIGN.md`.
