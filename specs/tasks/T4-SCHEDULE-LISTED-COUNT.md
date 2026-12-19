---
id: T4-SCHEDULE-LISTED-COUNT
title: The schedule count phrase reads "N inspections listed", because it counts every visible row and some rows have no due date
status: todo
depends_on: [T4-SCHEDULE-RETRY-PERSIST]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleModels.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/schedule/ScheduleUiTest.kt
  - specs/tasks/T4-SCHEDULE-LISTED-COUNT.md
diagnosis:
  root_cause: "countPhrase words the count of every visible row as due. A Content screen also lists first-inspection and one-off rows, which have no due date, so the phrase overstates what is due."
  same_class: "contentOf and ScheduleScreen both take the phrase from countPhrase with the visible row count, so one wording change covers both. No other schedule text says due: the DUE badge and the due line appear only on rows with a due date."
requirements:
  - R1. WHILE the screen is Content, the schedule presentation shall open it with `1 inspection listed` for one visible row and `N inspections listed` for any other count N.
  - R2. The count phrase shall count every row that the filter leaves visible, with or without a due date.
  - R3. The count phrase shall write each count as its full numeral, 0 and 120 included.
  - R4. The content projection shall keep every visible row and the due line of each dated row.
forbid:
  - A change to the reminder scheduler, to stored reminder data, to the planner advice in android/core, or to a dependency
  - The deletion of an existing ScheduleUiTest assertion
non_goals:
  - "A count of dated rows only, an overdue rule or an as-of-today boundary. The issue keeps the filtered row count, so no time zone edge enters."
  - "The due-property badge of the navigation bar, which issue 614 leaves out."
  - "A change to ScheduleScreen.kt. Its Content branch already calls countPhrase with the visible row count, as contentOf does."
  - "The Error retry of T4-SCHEDULE-RETRY-PERSIST (issue 610) and the chrome glyphs of T4-SCHEDULE-UI-SYMBOL-CHROME."
acceptance:
  - "A1 [R1][R2][R4] ScheduleUiTest `A1 a dated row beside two undated rows keeps all three rows in the count` - an Annual first inspection, an Ingoing one-off and a Routine row due 20 September 2026 project, in that order, to `3 inspections listed`, the three names and type labels, and one due line (dod)."
  - "A2 [R1][R2] ScheduleUiTest `A2 a filter that leaves one row counts that row in the singular` - an Ingoing filter over those three rows projects to `1 inspection listed`, `3 Totara Way` and `Ingoing` (dod)."
  - "A3 [R3] ScheduleUiTest `A3 at 0 and 120 rows the screen count and the content projection agree` - for Content with 0 and with 120 rows, `countPhrase(rows.size)` and the first value of `contentOf` both equal the phrase `0 inspections listed` or `120 inspections listed` with its count (dod)."
  - "A4 [R1][R2][R3] In seven existing ScheduleUiTest tests, eight assertions change only `due` to `listed`. Among them, a first-inspection row and a one-off row read `2 inspections listed`. The 72 existing tests pass in the same Gradle run (dod)."
  - "A5 UI verification - the diff changes no file that a verify skill covers, ScheduleScreen.kt does not change, and no code outside the schedule package calls ScheduleScreen, so no ui-verify run applies (reviewer-verified against the diff)."
  - "A6 RED first - with the new and updated tests on the base of this card, the DoD exits 1, and the ten tests of A1 to A4 fail with `due` where `listed` is expected; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.schedule.ScheduleUiTest"
dod_exit: 0
dod_assert: ScheduleUiTest passes - the Content count phrase reads `1 inspection listed` or `N inspections listed`, counts every visible row with or without a due date and after a filter, and keeps 0 and 120 as numerals. The content keeps every row and its due line. Every existing ScheduleUiTest test passes.
review_gate: codex {verdict:pass}
budget: 56
hygiene: R4 mutants, each must fail a named test - the singular says due (A2, A4); the plural says due (A1, A3, A4); one row reads plural (A2, A4); contentOf counts only dated rows (A1, A2, A3, A4); contentOf clamps the count at 99 (A3); contentOf hides undated rows (A1, A2, A4); zero is spelled No (A3, A4)
doc_sync: None after merge.
---

# T4-SCHEDULE-LISTED-COUNT

## Deliverable
The schedule count phrase reads `1 inspection listed` or `N inspections listed` (issue #614).
Changed: the wording of `SchedulePresentation.countPhrase`. `ScheduleUiTest` gains three tests and updates eight count assertions.

## Why
Issue #614: an Annual first inspection and an Ingoing one-off have no due date, but the screen reads `2 inspections due`.
`rowsOf` (`ScheduleModels.kt:271-293` on aae7fc46) keeps the three row kinds apart.
`contentOf` (`:726-737`) and `ScheduleScreen.kt:54-57` pass every visible row to `countPhrase` (`:808-811`), which says due.
The test `A3 a row kind that declares no due date carries no due line` (`ScheduleUiTest.kt:1115-1121`) pins that output.

## Design notes
- The count stays the number of visible rows after the filter. The issue chose the word over a new count, so no time zone edge enters.
- A date stays on the dated row only. `countPhrase` keeps REQ-037 and REQ-053 of T4-SCHEDULE-UI-PRESENTATION: a plural-aware phrase with its full numeral.
- `ScheduleScreen.kt` does not change. Its Content branch calls `countPhrase(screen.rows.size)`, as `contentOf` does.
- A3 pins those two model-level calls to each other at 0 and 120 rows. No test runs Compose, so the drawn text stays manual review.
- UI verification: no code outside the schedule package calls `ScheduleScreen`. No verify skill covers a schedule file.
- The R4 receipt comment at the end of `ScheduleUiTest.kt` records T4-SCHEDULE-UI-PRESENTATION. This card leaves it unchanged, as T4-SCHEDULE-RETRY-PERSIST does.

## Order with other cards
- `depends_on: [T4-SCHEDULE-RETRY-PERSIST]` runs the two lanes one after the other. They change the same two files.
- Their hunks do not overlap. A three-way merge of the two prototypes on origin/master 6dac0130 has no conflict.
- T4-SCHEDULE-UI-SYMBOL-CHROME (held) lists the same schedule files and `ScheduleScreen.kt`. Its glyph table keeps the count as content text (row 7, OD-5).
- That card forbids a change to the count form. This card keeps the form and changes one word, so the held card rebases on it unchanged.

## Size estimate
A prototype on origin/master 6dac0130 changes 54 lines: 4 in `ScheduleModels.kt` and 50 in `ScheduleUiTest.kt`.
The issue caps the fix at 64 added plus deleted lines, all files included. It gives 8 of them to supporting files.
The budget of 56 is that cap minus 8. The 8 lines hold the run records of this card file.
IF the card PR would exceed 64 changed lines, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of ScheduleUiTest passes.

## Attempt evidence
Card run of 2026-12-19 on origin/master 1c95f735, after PR 629. ScheduleUiTest had 74 tests there, so A4's 72 reads 74.
- RED, tests only (commit 671339b0): the DoD exits 1 in 46 s, 77 tests with 10 failed. Each fails on `inspections due` where `inspections listed` is expected.
- GREEN: the DoD exits 0 in 20 s, 77 of 77 tests pass. Each mutant is killed; M1 also fails the reducer-produced A3 test, M4 and M6 the row-by-row A2 test.

| Mutant | Change | Failing tests |
| --- | --- | --- |
| M1 | the singular phrase says due | A2, `A3 a count of one is singular and any other count is plural` |
| M2 | the plural phrase says due | A1, A3 and six updated tests of A4 |
| M3 | `count == 1` never matches, so one row reads plural | A2, `A3 a count of one is singular and any other count is plural` |
| M4 | `contentOf` counts only the rows with a due date | A1, A2, A3, `A3 a row kind that declares no due date carries no due line` |
| M5 | `contentOf` clamps the count at 99 | A3 |
| M6 | `contentOf` drops the rows with no due date | A1, A2, `A3 a row kind that declares no due date carries no due line` |
| M7 | zero reads `No inspections listed` | A3, `A3 a zero count keeps its numeral inside a complete phrase` |

Each mutant ran alone, and its file was restored and compared by SHA-256.

## PR summary

### What
The schedule count phrase reads `N inspections listed` in place of `N inspections due`.

### Why / Intent
Issue #614: first-inspection and one-off rows have no due date, but the phrase called them due.

### How / Behaviour
`countPhrase` changes one word. The count, the filter and the rows stay as they were.

### System impact
The schedule presentation only. No change to the reducer, the screen, the scheduler or stored data.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`ScheduleUiTest` gains 3 tests and updates 8 count assertions. Seven mutants each fail a named test.

### Risk
Low. One authored string changes.

### Ownership
Card T4-SCHEDULE-LISTED-COUNT, issue #614.

### Docs
None. Only history records name the old wording.
