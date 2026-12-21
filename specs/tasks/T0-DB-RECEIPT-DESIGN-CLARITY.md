---
id: T0-DB-RECEIPT-DESIGN-CLARITY
title: DATABASE-DESIGN.md section 8 states the columns verified_backup_receipt has and marks receipt revision allocation, mirroring and reconciliation as planned
status: todo
depends_on: [T0-DB-INVARIANT-SCOPE]
parallelizable_with: []
allow_paths:
  - docs/DATABASE-DESIGN.md
  - specs/tasks/T0-DB-RECEIPT-DESIGN-CLARITY.md
requirements:
  - R1. Section 8 of docs/DATABASE-DESIGN.md shall state that verified_backup_receipt (a) has a generated UUIDv7 id key, (b) records exported_at, verified_at and a nullable revoked_at, and (c) has neither updated_at nor deleted_at.
  - R2. IF a section 8 sentence names a receipt and deleted_at, THEN that sentence shall state that the receipt has neither lifecycle column.
  - R3. Section 8 shall mark as planned (a) the allocation of verification_revision from the VERIFICATION_REVISION counter, (b) the mirror integrity event and (c) the startup reconciliation of a missed mirror.
  - R4. Section 8 shall keep the rules that (a) each source accepts only a greater revision and (b) the receipt remains UI authority.
  - R5. WHEN docs/DATABASE-DESIGN.md changes in this card, the DoD shall run TableIdentityContractTest to a pass.
forbid:
  - A change to a .sq file, a migration, a schema snapshot, a row of the Table identity contract, Kotlin code, a test, a script or another card
non_goals:
  - "Adding updated_at and deleted_at to verified_backup_receipt, the other option of issue #668. The decision keeps the schema."
  - "The diagnostics database design of section 8 outside the receipt paragraph and the VERIFICATION_REVISION sentence. T5-OPERATION-EVENT-STORE owns it."
  - "Section 7, which already names the receipt columns, and section 3 with the inventory, which T0-DB-INVARIANT-SCOPE changes."
  - "A restore receipt table. None exists today, and this card designs none."
  - "A permanent test of this wording. The DoD checks it for this card only."
acceptance:
  - "A1 [R1] The DoD finds verified_backup_receipt, a generated UUIDv7 id, exported_at, verified_at, a nullable revoked_at and neither updated_at nor deleted_at in the receipt paragraph of section 8 (dod)."
  - "A2 [R2] The DoD finds no section 8 sentence that names a receipt and deleted_at without the word neither (dod)."
  - "A3 [R3] The DoD finds the word Planned or planned in each section 8 sentence that names VERIFICATION_REVISION and in each receipt-paragraph sentence on the integrity event or reconciliation (dod)."
  - "A4 [R4] The DoD finds only a greater revision and UI authority in the receipt paragraph (dod)."
  - "A5 [R5] In the same DoD run, TableIdentityContractTest runs 4 tests and all pass (dod)."
  - "A6 [R1] [R2] [R3] [R4] The changed text makes every required statement. It edits only the receipt paragraph and the main-database counter sentence. Its claims on existing tables match the schema, and revision allocation, mirroring and reconciliation are explicitly planned (reviewer-verified against the diff)."
  - "A7 RED first - on this card's base the DoD exits 1 before Gradle runs, with the seven [DOD-FAIL] lines of section Prototype evidence. Attempt evidence holds the exit code and the lines."
  - "A8 Mutants M1 to M13 of section Mutants each fail with their named message, and M0 passes. Attempt evidence holds one line per mutant."
  - "A9 selftest.ps1 -TaskId T0-DB-RECEIPT-DESIGN-CLARITY runs on the candidate commit. It prints [SELFTEST-TIER-PASS], or each failure meets the base-comparison rule of section Selftest before merge. Attempt evidence holds the gate and result lines."
dod_command: python -B -c "import sys,re,pathlib;q=lambda w:chr(96)+w+chr(96);d=pathlib.Path('docs/DATABASE-DESIGN.md').read_text(encoding='utf-8');s8=d.partition('## 8. Diagnostics database schema')[2].partition('\n## ')[0];sp=lambda t:re.split(r'(?<=[.;])\s+|\n',t);S=sp(s8);B=' '.join(p for p in s8.split('\n\n') if q('verification_revision') in p);BS=sp(B);P=lambda L,k:any(k in s for s in L) and all(re.search(r'\b[Pp]lanned\b',s) for s in L if k in s);F=[m for m,v in [('the receipt paragraph does not give verified_backup_receipt a generated UUIDv7 id',q('verified_backup_receipt') in B and 'generated UUIDv7 '+q('id') in B),('the receipt paragraph does not name exported_at, verified_at and a nullable revoked_at',all(q(c) in B for c in ('exported_at','verified_at')) and 'nullable '+q('revoked_at') in B),('the receipt paragraph does not say verified_backup_receipt has neither updated_at nor deleted_at','neither '+q('updated_at')+' nor '+q('deleted_at') in B),('a section 8 sentence says a receipt keeps deleted_at',all('neither' in s for s in S if 'receipt' in s.lower() and q('deleted_at') in s)),('a section 8 sentence states VERIFICATION_REVISION allocation without Planned',P(S,q('VERIFICATION_REVISION'))),('the receipt paragraph states the mirror integrity event without Planned',P(BS,'integrity event')),('the receipt paragraph states startup reconciliation without Planned',P(BS,'reconcile')),('the receipt paragraph drops the greater-revision rule','only a greater revision' in B),('the receipt paragraph drops the UI authority rule','UI authority' in B)] if not v];[print('[DOD-FAIL] '+m) for m in F];print('[DOD-DOCS-PASS]') if not F else None;sys.exit(len(F)>0)" && cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.db.TableIdentityContractTest" --rerun
dod_exit: 0
dod_assert: The Python check prints [DOD-DOCS-PASS], and TableIdentityContractTest then runs 4 tests on real SQLite with 0 failures. --rerun runs the test task even when the build cache holds its result. On the card's base the Python check exits 1 with seven [DOD-FAIL] lines, and Gradle does not run.
review_gate: codex {verdict:pass}
budget: 150
tdd: true
hygiene: R4 mutants M0 to M13 of section Mutants, one at a time, each restored by bytes and checked by SHA-256. Each mutant except M0 must fail the DoD with its named message; M0 must pass.
doc_sync: None. This card is the documentation fix of issue 668.
---

# T0-DB-RECEIPT-DESIGN-CLARITY

## Deliverable
Section 8 of `docs/DATABASE-DESIGN.md` states the columns that `verified_backup_receipt` has, and marks the receipt revision design as planned (issue #668).
- `DATABASE-DESIGN.md:277`: one paragraph of eight sentences replaces the sentence on backup and restore receipts.
- `DATABASE-DESIGN.md:197`: the `VERIFICATION_REVISION` counter of the main database is planned.

## Why
Issue #668: line 273 on b3de46cc says backup and restore receipts keep a UUIDv7 `id` plus `updated_at` and `deleted_at`.
`verified_backup_receipt` in `MediaArchive.sq` and `4.sqm` has neither column, and its inventory row says lifecycle `no`.
A reader who follows the sentence would add lifecycle columns or expect soft delete on receipts.
The sentence also states revision allocation, the mirror event and startup reconciliation as present behaviour.
No code has `verification_revision`, `VERIFICATION_REVISION` or a restore receipt table (checked on b3de46cc under `android/`).

## Decision
The owner asked Codex for solutions on 2026-12-20, and that solution decides (answer M10, issue #668, class READY).
Codex: "Correct section 8 in `docs/DATABASE-DESIGN.md` only. Make no schema, migration, inventory, writer or diagnostics changes."
This card changes Markdown only.

## What changes
Lines are as on b3de46cc with T0-DB-INVARIANT-SCOPE applied. On b3de46cc they are 193 and 273.

| Place | Before | After |
|---|---|---|
| `:197`, second sentence | The main receipt DB uses the same UUID-keyed counter shape for `VERIFICATION_REVISION` | A planned `VERIFICATION_REVISION` counter of the main database has the same UUID-keyed shape |
| `:277` | Backup/restore receipts retain UUIDv7 `id` plus `updated_at`/`deleted_at`; allocation, mirror and reconciliation as present behaviour | `verified_backup_receipt` has a generated UUIDv7 `id`; it records `exported_at`, `verified_at` and a nullable `revoked_at`; it has neither lifecycle column. Three `Planned:` sentences: allocation, mirror event, startup reconciliation. Then the greater-revision rule and the UI authority rule |

## How
- Keep the receipt text one paragraph, one sentence a line. The DoD reads the section 8 paragraph that names `` `verification_revision` `` as the receipt paragraph.
- The DoD splits section 8 into sentences at `.` or `;` followed by white space, and at each line end. Table rows are therefore separate.
- A sentence counts as planned when it contains the word `Planned` or `planned`, matched by `\b[Pp]lanned\b`. `Unplanned` does not count.
- The Python code writes each backtick as `chr(96)`, so `check-cards.ps1` can parse the command as PowerShell.
- CI skips Gradle on a pull request that changes only Markdown or `docs/` (`scripts/ci-docs-scope.ps1`). The DoD therefore runs `TableIdentityContractTest`, which reads this file.
- `docs/DATABASE-DESIGN.md` is a declared input of `:core:test`. `--rerun` still makes the DoD run the test when the build cache holds a result.

## Coordination
- T0-DB-INVARIANT-SCOPE (registered at d993054b, todo) must merge first. It edits sections 3 and 9 of the same file and names line 273 as its non-goal.
- T5-OPERATION-EVENT-STORE (todo) reads section 8 as its design. The orchestrator runs this card before it. Neither card lists the other's files.
- No other open card lists `docs/DATABASE-DESIGN.md` in `allow_paths`.

## Selftest before merge
`check-cards.ps1` computes tier 0: every allow_path matches `Tier0Paths` of `scripts/_config.ps1`. The file is not meta-layer, so `CLAUDE.md:116` asks no full selftest.
aidlc reports tier S because `tierPaths` of `aidlc.config.json` is empty. That tier affects how R3 blocks are classified and selects no selftest gate.
Run `pwsh -NoProfile -File scripts/selftest.ps1 -TaskId T0-DB-RECEIPT-DESIGN-CLARITY` from the card worktree on the candidate commit, with the PowerShell tool (L17).
Tier 0 runs the floor gates 1, 2, 11, 13, 14 and 16. The routes of `docs/*.md` and `specs/tasks/*` do not add gates at tier 0.
For a failure, run that gate with `-Only` on the candidate and on the card's base, in separate scratch checkouts.
Accept only a failure that base reproduces at the same check with matching diagnostics. Record both commits, commands and result lines.
Do not exempt a whole gate because one check already fails on base. Record the checks skipped after a failure as unverified.
A run with an accepted base failure is not `[SELFTEST-TIER-PASS]`, and Attempt evidence does not call it one.
Any other failure stops the card for an owner ruling.
After an R3 repair that changes `docs/DATABASE-DESIGN.md`, run the DoD and the `-TaskId` selftest again before the next R3.

## Size estimate
The prototype changes 11 lines of `DATABASE-DESIGN.md`: 9 added, 2 deleted. The forecast for the card PR is 45 to 65 lines.
The budget of 150 counts the added and deleted lines of every file in the card PR, run records included.
Register this card before the run. A later edit of this card in the card PR counts toward the budget.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Mutants (hygiene)
Each mutant changes one text of the candidate `DATABASE-DESIGN.md`. No mutant is committed.

| Mutant | Change | Message that must appear |
|---|---|---|
| M0 | the file rewritten unchanged | none; DoD exit 0, and the result XML has a new timestamp |
| M1 | the `generated UUIDv7` sentence deleted | `the receipt paragraph does not give verified_backup_receipt a generated UUIDv7 id` |
| M2 | `and a nullable revoked_at` deleted | `the receipt paragraph does not name exported_at, verified_at and a nullable revoked_at` |
| M3 | the `neither` sentence deleted | `the receipt paragraph does not say verified_backup_receipt has neither updated_at nor deleted_at` |
| M4 | `; backup and restore receipts retain updated_at/deleted_at` added to the first sentence | `a section 8 sentence says a receipt keeps deleted_at` |
| M5 | the base sentence of `:197` put back | `a section 8 sentence states VERIFICATION_REVISION allocation without Planned` |
| M6 | `Planned:` removed from the allocation sentence | the same message as M5 |
| M7 | `Planned:` removed from the mirror sentence | `the receipt paragraph states the mirror integrity event without Planned` |
| M8 | `Planned:` removed from the reconciliation sentence | `the receipt paragraph states startup reconciliation without Planned` |
| M9 | the greater-revision sentence deleted | `the receipt paragraph drops the greater-revision rule` |
| M10 | the UI authority sentence deleted | `the receipt paragraph drops the UI authority rule` |
| M11 | `verified_backup_receipt` moved to the inventory row lifecycle `yes` | `[DOD-DOCS-PASS]`, then `TableIdentityContractTest` fails and the DoD exits 1 |
| M12 | `Planned:` of the mirror sentence becomes `Unplanned:` | the same message as M7 |
| M13 | `nullable` deleted before `revoked_at` | the same message as M2 |

M1 to M10, M12 and M13 must each print only their own line. M11 shows that the Gradle step catches a lifecycle claim in the inventory.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command`, run from the card worktree root. Expected exit code: 0.
- Assertion: `[DOD-DOCS-PASS]`, then the result XML of `TableIdentityContractTest` holds 4 tests and 0 failures.

## Prototype evidence
Scratch worktree D:/k/m668 on b3de46cc with the T0-DB-INVARIANT-SCOPE prototype committed as base 845e6429, Windows 11. Files: `_local/orch-2026-12-19/issue-668/` of the main checkout.
- RED (`red.txt`): on base the DoD exits 1 in 0.1 s with seven `[DOD-FAIL]` lines. They are the messages of the Mutants table except those of M9 and M10. Gradle does not run.
- GREEN (`dod.txt`): exit 0 in 17 s, `[DOD-DOCS-PASS]`, `TableIdentityContractTest` 4 tests and 0 failures.
- `nocache.txt`: with `--no-build-cache` and `--rerun`, `:core:test` executed and passed 4 tests.
- Floor gates (`selftest-floor.txt`): `-Only 1,2,11,13,14,16` on the prototype commit exits 0 in 467 s with `failed=none`. The `-TaskId` form needs the registered card.
- Validation (`validate.txt`): `check-cards.ps1` passes with tier 0, and `aidlc cards validate --worktree` has no blocking finding.
- Mutants (`mutants.txt`): M0 passes with a new XML timestamp. M1 to M10, M12 and M13 each exit 1 with only their named line.
- M11 prints `[DOD-DOCS-PASS]`. Then the inventory test fails with `verified_backup_receipt: updated_at is null, expected INTEGER NOT NULL`, and the DoD exits 1.
- Each restore matched the SHA-256.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1-A5 | `dod_command` on the candidate | exit 0, `[DOD-DOCS-PASS]`, `TableIdentityContractTest` 4 tests, 0 failures |
| A6 | R3 against the diff | pending R3 |
| A7 | `dod_command` on base 32a13926 | exit 1 before Gradle, the seven `[DOD-FAIL]` lines below |
| A8 | `mutants.ps1` of the lane folder, one mutant at a time, SHA-256 restore checked | M0 to M13 as below |
| A9 | `selftest.ps1 -TaskId T0-DB-RECEIPT-DESIGN-CLARITY` on 3fe3ef42 | gates 1, 2, 11, 13, 14, 16 PASS, `failed=none`, `[SELFTEST-TIER-PASS] task=T0-DB-RECEIPT-DESIGN-CLARITY tier=0` |

- RED A7: `[DOD-FAIL] the receipt paragraph does not give verified_backup_receipt a generated UUIDv7 id`; `... does not name exported_at, verified_at and a nullable revoked_at`; `... does not say verified_backup_receipt has neither updated_at nor deleted_at`; `[DOD-FAIL] a section 8 sentence says a receipt keeps deleted_at`; `... states VERIFICATION_REVISION allocation without Planned`; `... states the mirror integrity event without Planned`; `... states startup reconciliation without Planned`.
- M0: exit 0, `[DOD-DOCS-PASS]`, XML 4 tests, 0 failures, new timestamp 2026-12-21T11:09:40.870Z.
- M1 to M10, M12, M13: each exit 1 with only its named `[DOD-FAIL]` line of section Mutants; each restore matched the SHA-256.
- M11: `[DOD-DOCS-PASS]`, then `verified_backup_receipt: updated_at is null, expected INTEGER NOT NULL`; DoD exit 1.

## PR summary

### What
Section 8 of `DATABASE-DESIGN.md` states the columns of `verified_backup_receipt` and marks the receipt revision design as planned.

### Why / Intent
Issue #668: section 8 said backup receipts keep `updated_at` and `deleted_at`, but `verified_backup_receipt` has neither.

### How / Behaviour
One paragraph names the receipt key and its three time columns and says it has no lifecycle column. Revision allocation, the mirror event and startup reconciliation are marked planned.

### System impact
Markdown only. No schema, migration, inventory, Kotlin or test change.

### Security
None. The change adds no data, path or command.

### Tests and review
The DoD checks the receipt paragraph and every `VERIFICATION_REVISION` sentence, then runs `TableIdentityContractTest`. Thirteen mutants each fail with their named message. R3 reviews the diff.

### Risk
Low. T5-OPERATION-EVENT-STORE reads the same paragraph as planned design.

### Ownership
Card T0-DB-RECEIPT-DESIGN-CLARITY, issue #668.

### Docs
`docs/DATABASE-DESIGN.md`.
