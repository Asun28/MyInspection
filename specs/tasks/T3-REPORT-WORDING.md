---
id: T3-REPORT-WORDING
title: ReportWording gives the English room names and the status glossary that a report prints
status: todo
depends_on: [T3-REPORT-TEXT-TYPE]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/ReportWording.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/exporting/ReportWordingTest.kt
  - specs/tasks/T3-REPORT-WORDING.md
plan_ref: plans/report-export-core.md
requirements:
  - R1. ReportWording shall give each room key of the packaged Routine templates its own English name, as a ReportText.
  - R2. WHEN the caller gives a room number, ReportWording shall add it to the name.
  - R3. IF a room key has no name, THEN ReportWording shall give the key itself.
  - R4. ReportWording shall define exactly the statuses that TemplateDomains allows for an inspection type, in that order, each with an English label and meaning.
forbid:
  - A change to a template file, a stored status value or a frozen path
  - A text in another language: the owner ruled on 2026-12-24 that a report prints English only
non_goals:
  - "The names of rooms that only an Ingoing, Exit or Annual template has: no such template exists yet, and R3 covers a key without a name"
  - "The labels of the capture screens"
  - "A setting that changes the wording"
acceptance:
  - "A1 [R1] ReportWordingTest - each room key of routine-v1 and routine-v2 has an English name that is not the key and that no other key has (dod)."
  - "A2 [R2][R3] ReportWordingTest - the second bedroom reads Bedroom 2, and the key GARAGE prints as GARAGE (dod)."
  - "A3 [R4] ReportWordingTest - for ROUTINE, INGOING, EXIT and ANNUAL the glossary equals the allowed statuses in order, no label repeats or equals the stored value, and another type is refused (dod)."
  - "A4 RED first - the test commit holds a stub that gives the key as the name and an empty glossary. The DoD exits 1, and all three tests fail on their assertions; Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.exporting.ReportWordingTest"
dod_exit: 0
dod_assert: ReportWordingTest passes over the packaged templates and the status sets of TemplateDomains. With the stub the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - one room name is removed (A1); two rooms share a name (A1); the number is missing (A2); an unknown key throws (A2); one status is missing (A3); the glossary order is reversed (A3); the label and the meaning of POOR are swapped (A3)
doc_sync: None after merge.
---

# T3-REPORT-WORDING

## Deliverable
The words of a report that no table holds: eight room names and eight statuses.

## Why
`room_instance.room_key` holds a key such as `KITCHEN-DINING`, and `ReportRoom.label` needs a printed name. No product code has these names. The status glossary exists only in a debug fixture and in tests.

## Design notes
- The two functions are `room(key: String, number: Long?): ReportText` and `glossary(type: String): List<StatusDefinition>`. T3-REPORT-ROOMS-READ counts the rooms and gives a number only where the inspection has more than one room of the key.
- Each text is a `ReportText` with English only. A later language adds its text to the row that it belongs to, and its own form of the numbered name to `room`.
- The texts are the proposal of the table below. The owner can change a text later: the test fixes only one room name, one meaning and the numbered bedroom.

| Key | English |
|---|---|
| LOUNGE | Lounge |
| KITCHEN-DINING | Kitchen and dining |
| BATHROOM | Bathroom |
| LAUNDRY | Laundry |
| BEDROOM | Bedroom |
| GENERAL | Whole property |
| EXTERIOR | Exterior |
| HALLWAY | Hallway |

| Status | Label | Meaning |
|---|---|---|
| GOOD | Good | No issue observed |
| FAIR | Fair | Wear is visible |
| POOR | Poor | Attention is needed |
| NO_ISSUE | No issue | No issue observed |
| MONITOR | Monitor | Check again at the next inspection |
| MAINTENANCE_ITEM | Maintenance item | Maintenance is needed |
| SIGNIFICANT_DEFECT | Significant defect | Attention is needed soon |
| NOT_APPLICABLE | Not applicable | This item does not apply |

## Order
- First card of the reader chain in `plans/report-export-core.md`, after T3-REPORT-TEXT-TYPE. T3-REPORT-ROOMS-READ needs it.

## Size estimate
A prototype changes 81 lines: `ReportWording.kt` 40 and `ReportWordingTest.kt` 41.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of ReportWordingTest passes.

## Attempt evidence
"DoD" is the `dod_command` of this card. All tests are in `ReportWordingTest`.

| Item | Proof | Result |
|---|---|---|
| A1 | `every room of the packaged Routine templates has an English name of its own` | Pass. Mutants M1 and M2 fail it. |
| A2 | `a numbered room carries its number, and an unknown key prints as itself` | Pass. Mutants M3 and M4 fail it. |
| A3 | `the glossary defines exactly the statuses of each inspection type, in their order` | Pass. Mutants M5 to M8 fail it. |
| A4 | DoD on the test commit 06bd2d39, which holds the stub | Exit 1: 3 tests, 3 failed, each on an assertion. The messages are below. |

GREEN: the DoD on 91d6e469 exits 0: 3 tests, 0 failed, 0 skipped.

Messages of the RED run:
```text
every room of the packaged Routine templates has an English name of its own
  java.lang.AssertionError: LOUNGE prints as itself
a numbered room carries its number, and an unknown key prints as itself
  java.lang.AssertionError: expected [ReportText(en=Bedroom 2, translations={})] but found [ReportText(en=BEDROOM, translations={})]
the glossary defines exactly the statuses of each inspection type, in their order
  java.lang.AssertionError: expected [[GOOD, FAIR, POOR, NOT_APPLICABLE]] but found [[]]
```

Mutants of 91d6e469, one Gradle run, beside an unchanged copy that passed 3 of 3 tests. M1 to M7 are the `hygiene` list. M4, M8 and M9 loosen the three guards of the change.

| Mutant | Failing test | Message |
|---|---|---|
| M1 the name of HALLWAY is removed | A1 | `HALLWAY prints as itself` |
| M2 HALLWAY and EXTERIOR share a name | A1 | `expected [8] but found [7]` |
| M3 the number is missing | A2 | `expected [... Bedroom 2 ...] but found [... Bedroom ...]` |
| M4 an unknown key throws | A2 | `Key GARAGE is missing in the map.` |
| M5 FAIR is missing | A3 | `found [[GOOD, POOR, NOT_APPLICABLE]]` |
| M6 the order is reversed | A3 | `found [[NOT_APPLICABLE, POOR, FAIR, GOOD]]` |
| M7 the label and the meaning of POOR are swapped | A3 | `expected [Attention is needed] but found [Poor]` |
| M8 an unknown type gives an empty glossary | A3 | `Expected an exception of class java.lang.IllegalArgumentException` |
| M9 a room without a number prints null | A1 and A2 | `found [... Kitchen and dining null ...]`, `found [... GARAGE null ...]` |

Changed lines without the card file: 81. The budget is 120.
