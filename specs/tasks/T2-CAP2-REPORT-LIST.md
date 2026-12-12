---
id: T2-CAP2-REPORT-LIST
title: PastInspections lists the finalized inspections of a property, newest first
status: todo
depends_on: []
parallelizable_with: [T2-CAP2-RULINGS, T2-CAP2-PHOTO-POLICY, T2-CAP2-STAGE-FORCE]
allow_paths:
  - android/core/src/main/sqldelight/nz/myinspection/core/db/Inspection.sq
  - android/core/src/main/kotlin/nz/myinspection/core/history/PastInspections.kt
  - android/core/src/test/kotlin/nz/myinspection/core/history/PastInspectionsTest.kt
  - specs/tasks/T2-CAP2-REPORT-LIST.md
plan_ref: plans/capture-2.md
requirements:
  - R1. PastInspections.finalizedFor shall return one entry for each inspection of the property that is FINALIZED and not deleted, ordered by scheduled_at descending and then by id descending.
  - R2. PastInspections.finalizedFor shall return no entry for a DRAFT inspection, for a deleted inspection or for an inspection of another property.
  - R3. Each entry shall hold the id, the type, the scheduled_at and the finalized_at of its inspection row.
  - R4. PastInspections.finalizedFor shall return a list that a caller cannot change.
forbid:
  - A change to an existing statement of Inspection.sq, or to a .sqm file or a database snapshot
non_goals:
  - "A screen, a view model or a caller in :app (wave 2 of plans/capture-2.md)"
  - "Item results or photos of a past inspection; the compare cards of wave 3 read them"
  - "Draft inspections; selectDraftByProperty already lists them"
acceptance:
  - "A1 [R1][R3] PastInspectionsTest on real SQLite - a property with a finalized ROUTINE at two times and a finalized EXIT between them gives three entries, newest scheduled_at first, each with the four values of its row (dod)."
  - "A2 [R1] Two finalized inspections with the same scheduled_at come in descending id order (dod)."
  - "A3 [R2] A DRAFT inspection, a finalized inspection whose deleted_at is set and a finalized inspection of another property are absent, and an unknown property id gives an empty list (dod)."
  - "A4 [R4] A cast of the result to MutableList and a call of add fail with UnsupportedOperationException (dod)."
  - "A5 RED first - on base the DoD exits 1 because no test matches PastInspectionsTest; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.history.PastInspectionsTest"
dod_exit: 0
dod_assert: PastInspectionsTest passes on real SQLite - finalizedFor returns the finalized, not deleted inspections of one property, newest first with ties by id, each with its id, type, scheduled_at and finalized_at, in a list that cannot be changed. On base it exits 1 with no matching tests.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail a named test - drop the status filter (A3); drop the deleted_at filter (A3); drop the property filter (A3); order ascending (A1); order ties by id ascending (A2); return the mutable list (A4)
doc_sync: TASK-BOARD row
---

# T2-CAP2-REPORT-LIST

## Deliverable
`PastInspections(db).finalizedFor(propertyId)` in `core/history/PastInspections.kt` returns the finalized inspections of a property, newest first.
New: the query `selectFinalizedByProperty` in `Inspection.sq`, the data class `PastInspection`, and `PastInspectionsTest`.

## Why
Point U2 of `plans/capture-2.md` section 1, from the owner's words of 2026-12-12: the app lists the finalized inspections of a property by date.
`Inspection.sq` has `selectById`, `selectActive` and `selectDraftByProperty`, but no property-scoped finalized-inspection query. No card owns the dated list.

## Design notes
- Query: the rows with `property_id = :property_id`, `status = 'FINALIZED'` and `deleted_at IS NULL`, ordered by `scheduled_at DESC, id DESC`. The index `idx_inspection_property` serves it.
- `PastInspection(inspectionId: String, type: String, scheduledAt: Long, finalizedAt: Long)`. The table CHECK gives every FINALIZED row a `finalized_at`.
- The result is wrapped in `Collections.unmodifiableList`: `toList()` of two or more items returns a `java.util.ArrayList`.
- The new query adds no table, column or index, so no migration and no snapshot changes.
- The test opens an in-memory database (`JdbcSqliteDriver.IN_MEMORY`, `MyInspectionDatabase.Schema.create`) and inserts inspection rows through `inspectionQueries.insert`, which takes the status, `finalized_at` and `data_hash`. No query sets `deleted_at`; the test sets it with one SQL statement through the driver.

## Size estimate
A sketch on 45134bdf changes 118 lines: 7 in `Inspection.sq`, 28 in `PastInspections.kt` and 83 in the new test, all added.
The budget of 150 is at least 1.25 times that count. The card file does not count.
On the sketch the DoD exits 0 with 4 tests. On base it exits 1 with `No tests found for given includes`.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0 and every test of `PastInspectionsTest` passes.

## Attempt evidence
