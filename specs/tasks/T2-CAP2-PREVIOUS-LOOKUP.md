---
id: T2-CAP2-PREVIOUS-LOOKUP
title: createInspection finds the previous inspection in the finalized history of its own property, so other properties add no rows to the lookup
status: todo
depends_on: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/capture/InspectionRepository.kt
  - android/core/src/test/kotlin/nz/myinspection/core/capture/PreviousLookupCostTest.kt
  - specs/tasks/T2-CAP2-PREVIOUS-LOOKUP.md
plan_ref: plans/capture-2.md
diagnosis:
  root_cause: "resolvePrevious lists every active inspection of every property and filters the list in Kotlin. So its read grows with the whole table, not with the history of one property."
  same_class: "git grep of inspectionQueries.selectActive() in android main on b28aee59 finds four reads. resolvePrevious is this card. NoticeService.kt:174 and :186 belong to issue #618 (T2-NOTICE-HISTORY-READ). ensureRoomInstancesForRestoredItem (InspectionRepository.kt:426) lists every active inspection to find the drafts of one property, and no issue covers it."
requirements:
  - R1. WHEN createInspection resolves the previous inspection, InspectionRepository shall read only the finalized active inspections of the property of the new inspection.
  - R2. createInspection shall store as previous the finalized active inspection of the same property and type with the latest scheduled_at strictly before the new one; on a tie, the greatest id in Kotlin String order.
  - R3. createInspection shall resolve the baseline from the fresh tenancy row in the same transaction and independently of the previous lookup, as on the base of this card.
forbid:
  - A change to a frozen path, including every query file under android/core/src/main/sqldelight/
  - A schema change, a new index, a cache or a new dependency
  - A change to the parameters, writes or failures of InspectionRepository.createInspection, which ImportDraftWriter calls
non_goals:
  - "A read that stops at the first match. The frozen query returns every finalized row of the property in one list."
  - "The restore path of setItemSuppression, which lists every active inspection to find the drafts of one property. No issue covers it."
  - "The notice reads of NoticeService (#618), the snapshot override reads (#607) and the missing-evidence list (#611)"
  - "A claim of creation speed. The test counts the rows returned to Kotlin, not SQLite scan work or device time."
acceptance:
  - "A1 [R1] PreviousLookupCostTest - the target property has one finalized Routine 40 days back. While another property holds 0 and then 999 finalized Routines, createInspection makes one inspection read of one row and stores that Routine as previous (dod)."
  - "A2 [R2][R3] PreviousLookupCostTest - a Routine now takes tie-b of two Routines at day -30. It passes a newer Exit, draft and deleted Routine, and Routines at day 0 and day 1. An Exit now takes the Exit at day -20. A Routine at day -50 takes U+E000, not U+10000, of a tie at day -60. A Routine at day -70 stores none. All four store the Ingoing baseline of the tenancy (dod)."
  - "A3 [R2][R3] InspectionRepositoryTest, EarlierInspectionsTest and ImportDraftHistoryTest pass unchanged in the same Gradle run (dod)."
  - "A4 [R3] The transaction of createInspection, the order of its two lookups and resolveBaseline do not change (reviewer-verified against the diff)."
  - "A5 RED first - with the new test on the base of this card, the DoD exits 1 on the read-count assertion of PreviousLookupCostTest; the exit code and the assertion message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.capture.PreviousLookupCostTest" --tests "nz.myinspection.core.capture.InspectionRepositoryTest" --tests "nz.myinspection.core.history.EarlierInspectionsTest" --tests "nz.myinspection.core.report.importing.commit.ImportDraftHistoryTest"
dod_exit: 0
dod_assert: PreviousLookupCostTest passes on real SQLite. createInspection makes one inspection read of one row with 0 and with 999 rows of another property. It keeps the time, type, tie, draft, deletion and baseline rules. The three other classes pass unchanged.
review_gate: codex {verdict:pass}
budget: 90
hygiene: R4 mutants, each must fail a named test - the broad read of the base is restored (A1); the time check admits the same time (A2); the type check is dropped (A2, A3); the earliest match is taken (A2, A3); a tie goes to the smaller id (A2); the SQL order breaks a tie (A2); the test counter matches no inspection query (A1)
doc_sync: None after merge.
---

# T2-CAP2-PREVIOUS-LOOKUP

## Deliverable
A new inspection finds its previous inspection in the finalized history of its own property only.
`resolvePrevious` reads `selectFinalizedByProperty` and keeps the type check, the strict earlier-time check and the comparator of the base.
New: `PreviousLookupCostTest`. This card fixes issue #617.

## Why
Issue #617: with 999 finalized Routines of another property, one draft creation read 1,000 inspection rows.
`resolvePrevious` (`InspectionRepository.kt:572-577` on b28aee59) lists every active inspection and filters the list in Kotlin.
`createInspection` calls it in its transaction, at line 168.
`Inspection.sq` already has `selectFinalizedByProperty` (lines 57-61). `PastInspections` and `EarlierInspections` use it.

## Design notes
- The query filters the property, `status = 'FINALIZED'` and `deleted_at IS NULL` in SQL, as the Kotlin filter did.
- The type check and the strict earlier-time check stay in Kotlin, because the query has no parameter for them.
- The comparator `compareBy({ it.scheduled_at }, { it.id })` does not change. The lookup does not depend on the SQL order of the query.
- `createInspection` accepts an id from its caller, so an id need not be ASCII.
- For non-ASCII ids, SQLite BINARY order and Kotlin String order can differ. U+E000 sorts after U+10000 in Kotlin and before it in SQLite.
- A2 holds that tie, and mutant M6 shows that the first row of the SQL order fails it.
- `resolveBaseline`, the fresh tenancy read and the one transaction of `createInspection` do not change.
- The status and `deleted_at` filters are in the frozen query, so no Kotlin mutant can drop one alone. A2 checks both.
- The test counts the rows of each query whose SQL reads `FROM inspection` as a whole word, through a delegating `SqlDriver`.
- `inspection_item` and `inspection_photo_policy` do not match. The count does not measure SQLite scan work or device time.

## Kept behaviour and its proof
Issue #617 asks for these controls. Each has a test in the DoD:
- A tie, the same time, a newer other type, a draft, a deleted row, no previous and an Exit with a different baseline: A2.
- InspectionRepositoryTest `a still-draft inspection is never used as previous` and `a property with no history gets no previous and no baseline`.
- InspectionRepositoryTest `previous resolution never crosses type or property boundaries` and `previous resolution never reaches into a finalized inspection scheduled later than this one`.
- The PREVIOUS, BASELINE and NONE relations: EarlierInspectionsTest.
- Import: ImportDraftHistoryTest `import and finalize leave every finalized link and the tenancy baseline unchanged`.

## Sequencing
`InspectionRepository.kt` gets one hunk on b28aee59, in `resolvePrevious`: the query at line 573 and the filter at line 575.
- T2-CAP2-ROOM-LOOKUP (#606) merged as 76d75f0e. Its hunk at lines 266-268 is in the base.
- T2-CAP2-SNAPSHOT-OVERRIDES (#607) changes lines 498-501 and 526-531.
- T2-CAP2-EVIDENCE-TARGETS (#611) inserts `missingEvidence` after line 490.
- `git merge-file` of this prototype with each of those two prototypes, and with both stacked, reports no conflict.
- Neither prototype changes `createInspection`, `resolvePrevious` or `resolveBaseline`. So `depends_on` stays empty, and any order merges.
- T2-NOTICE-HISTORY-READ (#618) changes `NoticeService.kt` only.
- T3-REPORT-IMPORT-COMMIT lists this file, and T3-IMPORT-COMMIT-ANDROID-WIRING supersedes it.

## Size estimate
A prototype on origin/master b28aee59 changes 78 lines: 5 in `InspectionRepository.kt` and 73 in the new test.
The budget of 90 is the fix budget of issue #617. It counts the added and deleted lines of every file in the fix diff.
Register this card before implementation. A later edit of this card in the fix diff counts toward the budget.
The prototype leaves 12 lines for the run records in this file.
IF the card PR exceeds 90 changed lines, THEN the lane stops before ship and reports.
The lane makes room for concise run records by tightening the new tests while preserving every acceptance assertion and every required mutant kill.
The acceptance table keeps one row per acceptance item and records evidence from this run.
About 15 added lines is a planning estimate; the actual whole-PR diff determines whether the cap is met.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the four classes passes.

## Attempt evidence
Prototype of 2026-12-19 in a scratch worktree on origin/master b28aee59:
- RED, test only: exit 1 in 24 s. 72 tests ran, and only the A1 test failed: `expected [[([1], <id>), ([1], <id>)]] but found [[([1], <id>), ([1000], <id>)]]`.
- GREEN, the DoD on the prototype: exit 0 in 19 s. PreviousLookupCostTest 2/2, InspectionRepositoryTest 65/65, EarlierInspectionsTest 3/3, ImportDraftHistoryTest 2/2.
- DoD: the `dod_command` as written, run through cmd.exe, exits 0 in 10 s. Gradle took the 72 test results of the GREEN run from the build cache.

| Mutant | Change | Failing test |
| --- | --- | --- |
| M1 | the broad read of the base is restored | PreviousLookupCostTest A1, `found [[([1], <id>), ([1000], <id>)]]` |
| M2 | the time check admits the same time | PreviousLookupCostTest A2: the Routine now takes the Routine at day 0 |
| M3 | the type check is dropped | PreviousLookupCostTest A2, and InspectionRepositoryTest `previous resolution never crosses type or property boundaries` |
| M4 | the earliest match is taken | PreviousLookupCostTest A2, and EarlierInspectionsTest `an earlier inspection that is neither previous nor baseline is listed in its place and reads NONE` |
| M5 | a tie goes to the smaller id | PreviousLookupCostTest A2: tie-a, and U+10000 at day -60 |
| M6 | the SQL order breaks a tie: the first match is taken | PreviousLookupCostTest A2: tie-b passes, and U+10000 at day -60 fails |
| M7 | the test counter matches no inspection query | PreviousLookupCostTest A1, `found [[([], <id>), ([], <id>)]]` |

Each mutant ran alone through the DoD. Its file was restored and compared by SHA-256.
A control rewrite kept both SHA-256 values, and no mutant failed to compile.

Run of 2026-12-19 on 413f0547:
- RED at 22edcc69, test only: DoD exit 1. 72 tests ran; only A1 failed, `found [[([1], <id>), ([1000], <id>)]]`.
- GREEN: DoD exit 0. M1-M7 reran as above; each failed the named test, and each file was restored by SHA-256.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | PreviousLookupCostTest `the lookup reads one inspection row whether another property has 0 or 999 finalized Routines` | pass |
| A2 | PreviousLookupCostTest `the lookup keeps the strict earlier time, the type, the finalized active rows, the id tie-break and the baseline` | pass |
| A3 | InspectionRepositoryTest 65/65, EarlierInspectionsTest 3/3, ImportDraftHistoryTest 2/2 in the GREEN run | pass |
| A4 | The diff changes only `resolvePrevious` | R3 verifies |
| A5 | The RED line above | exit 1 on the read-count assertion |

## PR summary

### What
A new inspection finds its previous inspection in the finalized history of its own property.

### Why / Intent
Issue #617: one draft creation read every active inspection of every property to find one row.

### How / Behaviour
`resolvePrevious` reads `selectFinalizedByProperty` and keeps the type check, the strict earlier-time check and the comparator of the base. The stored previous and baseline ids do not change.

### System impact
`createInspection` reads only the finalized rows of its property for the previous lookup. Its callers, the report import among them, do not change. No timing on a device is claimed.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`PreviousLookupCostTest` counts the inspection rows on real SQLite and checks the controls of the issue. Three existing classes pass unchanged. Seven mutants each fail a named test.

### Risk
Low.

### Ownership
Card T2-CAP2-PREVIOUS-LOOKUP, plan `plans/capture-2.md`, issue #617.

### Docs
None.
