---
id: T4-SCHEDULE-READ
title: readSchedule gives each active property its next recurring inspection, the earliest due date first, or a failure when a read fails
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleRead.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/schedule/ScheduleReadTest.kt
  - specs/tasks/T4-SCHEDULE-READ.md
plan_ref: plans/schedule-notice-ui-verification.md
requirements:
  - R1. readSchedule shall return one occurrence for each property that Properties.all lists, with its id and its address. The type is Routine for a rental and Annual for an owner-occupied property.
  - R2. The advice of an occurrence shall be the one that SchedulePlanner gives for the finalized inspections of that property and that type, by the time of their finalization.
  - R3. The occurrences with a due date shall come first, the earliest on top. The others shall follow in the order of Properties.all.
  - R4. IF the read of the properties or of a history throws, THEN readSchedule shall return Failed.
  - R5. WHILE no property exists, readSchedule shall return Loaded with no occurrence.
forbid:
  - A change to core, to SchedulePlanner, to ScheduleModels.kt or to context/DESIGN.md, or a new dependency
  - A database, driver, file, Context or Compose type in ScheduleRead.kt
non_goals:
  - "The page that shows the result: T4-SCHEDULE-PAGE"
  - "A line for an Ingoing or an Exit inspection. They follow a tenancy and do not recur, and SchedulePlanner gives them no date"
  - "A line for an open draft"
  - "Reminders, the filter and the badge"
acceptance:
  - "A1 [R1][R2] ScheduleReadTest - a rental and an owner-occupied property have finalized Routine, Annual and Exit inspections, all scheduled on another day than they were finalized. The latest of three Routine inspections is neither the first nor the last of the list. The rental is due 13 weeks after it in Auckland time, across the change to daylight saving. The other property is due 12 months after its last Annual (dod)."
  - "A2 [R3] ScheduleReadTest - of four properties two have a due date. The earlier date comes first, then the later one, then the two without a date in the order of core, with the advice FirstInspection (dod)."
  - "A3 [R4][R5] ScheduleReadTest - no property gives Loaded with an empty list. A property read that throws and a history read that throws both give Failed (dod)."
  - "A4 RED first - one DoD run on the test commit exits 1, and Attempt evidence holds it. That commit holds the new test and a readSchedule with its final signature that returns Loaded with an empty list. The three tests fail on their assertions."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.schedule.ScheduleReadTest"
dod_exit: 0
dod_assert: ScheduleReadTest passes - each property has its recurring type and the due date of its last finalized inspection of that type, the earliest date comes first, and a failed read is a failure and not an empty schedule.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - every property is Routine (A1); an inspection of another type counts (A1); the scheduled day counts (A1); the first or the last inspection of the list counts and not the latest (A1); the due date counts in UTC and not in Auckland (A1); no order (A2); the properties without a date come first (A2); a failed read gives an empty schedule (A3); a failed history read counts as no history (A3)
doc_sync: None after merge.
---

# T4-SCHEDULE-READ

## Deliverable
The read behind the Schedule page (issue #656, first wish), without a composable.
New: `ScheduleRead.kt` with `ScheduleRead` and `readSchedule`, and `ScheduleReadTest`.

## Why
The Schedule tab shows `Not available in this version`. `ScheduleScreen`, `ScheduleReducer` and `SchedulePlanner` are merged, and nothing gives them the properties of the app.
T4-SCHEDULE-PAGE shows this result.

## Design notes
- `docs/inspection-app-requirements.md`, section 3, gives the types: Routine is the periodic inspection of a rental, and Annual Home Check is the yearly check of a home that the owner lives in.
- `AppServices` holds `properties` and `history`, so core needs no change. `SchedulePlanner` has its zone, Pacific/Auckland, as its default.
- `sortedWith` keeps equal entries in their order, so the properties without a date stay in the order of core, which is by address.
- `Failed` is a value of its own, as `PropertiesState.Failed` is for the property list.
- The read asks the history once for each property. The owner of the app has few properties, and the read runs off the main thread.

## What stays open
The merged card T4-SCHEDULE-CADENCE counts from the finalization. An old report that a user imports and finalizes today therefore gets a due date 13 weeks from today. This card keeps that rule.

## Order
This card can start at once. It adds two new files, so it shares no file with any open card.
T4-SCHEDULE-PAGE follows.

## Size estimate
A prototype on 1b6bc52e adds 96 lines: `ScheduleRead.kt` 34 and `ScheduleReadTest.kt` 62.
The budget is the owner limit of 2026-12-22: 120 lines by `git diff --numstat`, the card file not counted.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
2026-12-24, on 1b6bc52e with this prototype: the three tests pass. Each of the ten mutants of `hygiene` fails the check that it names. No RED run.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and the three tests of ScheduleReadTest pass.

## Attempt evidence
RED: commit d328ae78 holds the test and a `readSchedule` with its final signature that returns Loaded with an empty list. The DoD command on it, 2026-12-23T14:40Z, exits 1 with `3 tests completed, 3 failed`.

| Item | Proof | Result |
|---|---|---|
| A1 | `a rental recurs 13 weeks after its last Routine, an owner-occupied property 12 months after its last Annual` | RED: `expected [Loaded(occurrences=[ScheduleOccurrence(propertyId=a, ...` but found an empty list. GREEN: passes |
| A2 | `the earliest due date comes first, then the properties without a date in the order of core` | RED: `expected [[d, b, a, c]] but found [[]]`. GREEN: passes |
| A3 | `no property gives an empty schedule, and a failed read of either store gives a failure` | RED: `expected [Failed] but found [Loaded(occurrences=[])]`. GREEN: passes |
| A4 | The DoD run on d328ae78 | Exit 1, each of the three tests fails on its assertion |

Mutants, one Gradle run on the candidate code. The unchanged copy passes its 3 tests, and each mutant fails.

| Mutant | Failing test |
|---|---|
| Every property is Routine | A1 |
| An inspection of another type counts | A1 |
| The scheduled day counts | A1, A2 |
| The first inspection of the list counts | A1 |
| The last inspection of the list counts | A1 |
| The due date counts in UTC | A1 |
| No order | A2 |
| The properties without a date come first | A2 |
| The latest due date comes first | A1, A2 |
| A failed read gives an empty schedule | A3 |
| A failed history read counts as no history | A3 |
