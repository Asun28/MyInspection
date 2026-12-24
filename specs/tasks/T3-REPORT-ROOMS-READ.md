---
id: T3-REPORT-ROOMS-READ
title: ReportRooms reads the rooms and items of an inspection from the database as the report model
status: todo
depends_on: [T3-REPORT-WORDING, T3-REPORT-PHOTOS-READ]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/ReportRooms.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/exporting/ReportRoomsTest.kt
  - specs/tasks/T3-REPORT-ROOMS-READ.md
plan_ref: plans/report-export-core.md
requirements:
  - R1. ReportRooms shall return the rooms of an inspection in template order, then by room number, each with the photos of ReportPhotos.
  - R2. ReportRooms shall order and label the items by the definitions of the template version of the inspection, deleted definitions included and an active one preferred.
  - R3. IF the template does not declare a room, THEN ReportRooms shall put it after the declared rooms, in the order of its first item.
  - R4. ReportRooms shall leave out a room that has no item and no photo.
forbid:
  - A write to the database
  - A filter by audience or privacy: ReportContentProjector owns it
  - A change to a frozen path or to the order of selectByInspectionInTemplateOrder, which the data hash uses
non_goals:
  - "The check of the stored data hash, the supplements and the import source (T3-REPORT-FINALIZED-READ)"
  - "The remediation list of a landlord report: no table holds it"
  - "room_instance.display_label: it holds the key and the number, without a translation"
acceptance:
  - "A1 [R1][R2][R4] ReportRoomsTest - with rooms and items inserted against the template order, the kitchen comes before Bedroom 2 and Bedroom 3, the items follow the template, the item photo reads 1.2.01, the photo of the room without an item reads 4.R.01, and the empty first bedroom is left out (dod)."
  - "A2 [R2][R3] ReportRoomsTest - after the definition of one item is deleted and another item has a deleted definition beside its active one, and then without the room declarations, the rooms equal the first result (dod)."
  - "A3 RED first - the test commit holds a stub that returns no room. The DoD exits 1, and both tests fail on their assertions; Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.exporting.ReportRoomsTest"
dod_exit: 0
dod_assert: ReportRoomsTest passes on real SQLite in memory. With the stub the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the rooms keep the insertion order (A1); the room number is never printed (A1); the empty room stays (A1); a room with only a photo is left out (A1); the items keep the order of the query (A2); a deleted definition wins over an active one (A2); an undeclared room sorts by its key (A2)
doc_sync: None after merge.
---

# T3-REPORT-ROOMS-READ

## Deliverable
The report model of the rooms: `ReportRoom` and `ReportItem` from the rows of one inspection.

## Why
No product code builds a `ReportSnapshot` from the database. Only tests and a debug fixture build one by hand. Without this reader the app has nothing to export.

## Design notes
- `ReportRooms` is internal, and its caller holds the transaction.
- The label of an item is a `ReportText` with the stored English text, and with the stored Chinese text as a translation. The projection puts only the English text into a report (`plans/report-language.md`).
- `ReportWording.room` gets the room number only where the inspection has more than one room of the key.
- `selectByInspectionInTemplateOrder` joins only active definitions, so an item with a deleted definition comes first in its result. The reader sorts again by the definitions with the deleted ones. The projector compares the items as a multiset, so the other order does not change the data hash.
- The table allows a deleted and an active definition of one stable id. An item without any definition has no name, so the read throws.
- `planRoomInstances` creates the rooms in the same order: declared rooms first, then the others by their first item. Template routine-v1 declares no room.
- The room number in a reference is the place in the full room list, so a left-out room leaves a gap and never makes two equal references.

## Order
- Needs T3-REPORT-WORDING (`ReportWording.room`) and T3-REPORT-PHOTOS-READ. T3-REPORT-FINALIZED-READ needs this card.

## Size estimate
A prototype changes 97 lines: `ReportRooms.kt` 38 and `ReportRoomsTest.kt` 59. It was not compiled or run in this form.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of ReportRoomsTest passes.

## Attempt evidence
"DoD" is the `dod_command` of this card. All tests are in `ReportRoomsTest`.

| Item | Proof | Result |
|---|---|---|
| A1 | T1 `rooms, items and photos come in template order with their names, and a room without an item and a photo is left out` | Pass. Mutants M1 to M4, M8, M13 and M16 fail it. |
| A2 | T2 `an item with a deleted definition and a room without a declaration keep their place and their name` | Pass. Mutants M5 to M7 and M15 fail it. |
| R1, R3 | T3 `the declarations order the rooms before the items do, deleted ones too, and a room unknown to the template is last` | Pass. Mutants M9 to M12 and M14 fail it. |
| A3 | DoD on the test commit 387c2912, which holds the stub | Exit 1: 3 tests, 3 failed, each on an assertion. The messages are below. |

T3 is an addition to the two tests that the acceptance names. Without it, a reader that ignores the room declarations passes, because the items of the fixture have the same room order.
Commit 81648c8f came after the RED run and changes one line of the test setup. It drops the unique index of `room_instance`. The room query has no ORDER BY, and SQLite read that index in key order, so M12 and M13 passed before.

Messages of the RED run:
```text
T1 java.lang.AssertionError: expected [[KITCHEN, Bedroom 2, Bedroom 3]] but found [[]]
T2 java.lang.AssertionError: expected [3] but found [0]
T3 java.lang.AssertionError: expected [[KITCHEN, Bedroom 2, Bedroom 3, ATTIC, SHED]] but found [[]]
```

Mutants of 81648c8f, one Gradle run, beside an unchanged copy that passed 3 of 3 tests. M1 to M7 are the `hygiene` list. M8 to M16 loosen the other sorts and conditions.

| Mutant | Failing test | Message |
|---|---|---|
| M1 the rooms keep the insertion order | T1, T3 | `found [[Bedroom 3, Bedroom 2, KITCHEN]]` |
| M2 the room number is never printed | T1, T3 | `found [[KITCHEN, Bedroom, Bedroom]]` |
| M3 the empty room stays | T1, T2, T3 | `found [[KITCHEN, Bedroom 1, Bedroom 2, Bedroom 3]]` |
| M4 a room with only a photo is left out | T1, T2, T3 | `found [[KITCHEN, Bedroom 2]]` |
| M5 the items keep the order of the query | T2 | the rooms differ from the first result |
| M6 a deleted item definition wins over an active one | T2 | the rooms differ from the first result |
| M7 an undeclared room sorts by its key | T2 | the rooms differ from the first result |
| M8 the room number is always printed | T1, T3 | `found [[KITCHEN 1, Bedroom 2, Bedroom 3]]` |
| M9 a deleted room declaration does not count | T3 | `found [[Bedroom 2, Bedroom 3, KITCHEN, ATTIC, SHED]]` |
| M10 a deleted room declaration wins over an active one | T3 | `expected [Bedroom 2] but found [KITCHEN]` |
| M11 a room unknown to the template has no place | T3 | `found [[SHED, ATTIC, KITCHEN, Bedroom 2, Bedroom 3]]` |
| M12 the unknown rooms keep the insertion order | T3 | `found [[KITCHEN, Bedroom 2, Bedroom 3, SHED, ATTIC]]` |
| M13 the room number does not sort | T1, T3 | `found [[KITCHEN, Bedroom 3, Bedroom 2]]` |
| M14 the declarations are not sorted | T3 | `expected [Bedroom 2] but found [KITCHEN]` |
| M15 the item definitions are not sorted | T2 | the rooms differ from the first result |
| M16 a room with only an item is left out | T1, T2, T3 | `found [[Bedroom 3]]` |

No test covers an item without any definition.
