---
id: T3-REPORT-WORDING
title: ReportWording gives the English and Chinese room names and the status glossary that a report prints
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/report/exporting/ReportWording.kt
  - android/core/src/test/kotlin/nz/myinspection/core/report/exporting/ReportWordingTest.kt
  - specs/tasks/T3-REPORT-WORDING.md
plan_ref: plans/report-export-core.md
requirements:
  - R1. ReportWording shall give each room key of the packaged Routine templates its own English and Chinese name.
  - R2. WHERE an inspection has more than one room of a key, ReportWording shall add the room number to both names.
  - R3. IF a room key has no name, THEN ReportWording shall give the key itself in both languages.
  - R4. ReportWording shall define exactly the statuses that TemplateDomains allows for an inspection type, in that order, with a label and a meaning in both languages.
forbid:
  - A change to a template file, a stored status value or a frozen path
non_goals:
  - "The names of rooms that only an Ingoing, Exit or Annual template has: no such template exists yet, and R3 covers a key without a name"
  - "The labels of the capture screens"
  - "A setting that changes the wording"
acceptance:
  - "A1 [R1] ReportWordingTest - each room key of routine-v1 and routine-v2 has an English and a Chinese name that no other key has; the English name is not the key, and the Chinese name has Chinese characters (dod)."
  - "A2 [R2][R3] ReportWordingTest - the second bedroom reads Bedroom 2 and 卧室 2, and the key GARAGE prints as GARAGE (dod)."
  - "A3 [R4] ReportWordingTest - for ROUTINE, INGOING, EXIT and ANNUAL the glossary equals the allowed statuses in order, each with Chinese label and meaning, and another type is refused (dod)."
  - "A4 RED first - the test commit holds a stub that gives the key as the name and an empty glossary. The DoD exits 1, and all three tests fail on their assertions; Attempt evidence holds the output."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.report.exporting.ReportWordingTest"
dod_exit: 0
dod_assert: ReportWordingTest passes over the packaged templates and the status sets of TemplateDomains. With the stub the command exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - one room name is removed (A1); two rooms share a name (A1); the number is missing in the Chinese name (A2); an unknown key throws (A2); one status is missing (A3); the glossary order is reversed (A3)
doc_sync: None after merge.
---

# T3-REPORT-WORDING

## Deliverable
The words of a report that no table holds: eight room names and eight statuses.

## Why
`room_instance.room_key` holds a key such as `KITCHEN-DINING`, and `ReportRoom.label` needs a printed name in both languages. No product code has these names. The status glossary exists only in a debug fixture and in tests.

## Design notes
- The texts are the proposal of the table below. The owner can change a text later: the test fixes only one room name, one status label and the numbered bedroom.
- | Key | English | Chinese |
|---|---|---|
| LOUNGE | Lounge | 客厅 |
| KITCHEN-DINING | Kitchen and dining | 厨房与餐厅 |
| BATHROOM | Bathroom | 浴室 |
| LAUNDRY | Laundry | 洗衣房 |
| BEDROOM | Bedroom | 卧室 |
| GENERAL | Whole property | 物业整体 |
| EXTERIOR | Exterior | 建筑外观 |
| HALLWAY | Hallway | 走廊 |
- | Status | English label, meaning | Chinese label, meaning |
|---|---|---|
| GOOD | Good, No issue observed | 良好, 未见问题 |
| FAIR | Fair, Wear is visible | 一般, 可见磨损 |
| POOR | Poor, Attention is needed | 较差, 需要处理 |
| NO_ISSUE | No issue, No issue observed | 无问题, 未见问题 |
| MONITOR | Monitor, Check again at the next inspection | 留意观察, 下次检查时复查 |
| MAINTENANCE_ITEM | Maintenance item, Maintenance is needed | 维护事项, 需要维护 |
| SIGNIFICANT_DEFECT | Significant defect, Attention is needed soon | 重大缺陷, 需要尽快处理 |
| NOT_APPLICABLE | Not applicable, This item does not apply | 不适用, 本项不适用 |

## Order
- First card of the chain in `plans/report-export-core.md`. T3-REPORT-ROOMS-READ needs it.

## Size estimate
A prototype changes 86 lines: `ReportWording.kt` 43 and `ReportWordingTest.kt` 43.
The owner limit of 2026-12-22 is 120 lines by `git diff --numstat`, the card file not counted; the budget is that limit.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of ReportWordingTest passes.
