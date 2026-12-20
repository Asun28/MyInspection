---
id: T2-NOTICE-BLOCK-ENTERED-TIME
title: Every blocked notice panel states the entered inspection time once, with or without a suggested date
status: todo
depends_on: [T2-NOTICE-DELETED-DELIVERY]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/notice/NoticeReasonText.kt
  - android/core/src/test/kotlin/nz/myinspection/core/notice/NoticeServiceTest.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/notice/NoticeScreens.kt
  - specs/tasks/T2-NOTICE-BLOCK-ENTERED-TIME.md
plan_ref: plans/notice-follow-ups.md
requirements:
  - R1. noticeEnteredTimeText shall return, for every Blocked result, English and Chinese copy that states its requestedAt in the given zone.
  - R2. noticeSuggestionText shall return null without a suggestion, and otherwise English and Chinese copy of the 7-day same-time limit and the suggested date, without the entered time.
  - R3. The notice copy shall not call a suggested date the earliest valid correction.
  - R4. NoticeService shall search for a suggestion only when NOTICE_TOO_SHORT is the only reason, over the next 7 local days at the same local time, as before this card.
  - R5. NoticeComposeUi shall carry the entered-time copy in its own field enteredTime, apart from suggestion.
  - R6. WHILE the status is BLOCKED, NoticeComposeScreen shall show enteredTime once, after the reasons and before the suggestion; IF the status is not BLOCKED, THEN it shall show neither.
forbid:
  - A change to NoticeService.kt, to ComplianceEngine, to the compliance config, to a frozen path or to the database schema
  - A suggestion for a block with a second reason, a search past 7 days or a search at another local time
  - Notice copy that contains "earliest" or "最早"
  - A change to context/DESIGN.md
non_goals:
  - "The navigation and the presenter that map a Blocked result to NoticeComposeUi. Navigation stays a separate integration task, so this card claims no end-to-end route."
  - "Suggestions for blocks with a second reason (issue 627, point 2). They wait for a review of the experiment after use."
  - "A search for the earliest valid correction, or a change of that wording in context/DESIGN.md (issue 627, point 3)."
  - "A message that no date of the 7 days passes. That panel shows the entered time and the reasons."
  - "The entered time on a delivery record. The decision covers blocked generation only."
acceptance:
  - "A1 [R1][R4] NoticeServiceTest `every block states the entered time in both languages, with or without a suggestion` - four blocks state the refused time word for word in English and Chinese: outside the visit window at 20:00, short notice with a suggestion, short notice with no passing day, and short notice with a second reason. Only the second has a suggestion (dod)."
  - "A2 [R2][R3] NoticeServiceTest `a block for short notice alone suggests the next day at the same local time` - the suggestion copy reads `First available date at the same time in the next 7 days: 22 Aug 2026, 10:00.` and `未来 7 天同一时刻的首个可选日期：2026年8月22日 10:00。`. Only these two expected strings of the test change (dod)."
  - "A3 [R2][R4] The other NoticeServiceTest tests pass unchanged in the same Gradle run, the tests of T2-NOTICE-DELETED-DELIVERY included, and :app:compileDebugKotlin compiles NoticeScreens.kt (dod)."
  - "A4 [R3] No string that the diff adds contains `earliest` or `最早` (reviewer-verified against the diff)."
  - "A5 [R5][R6] UI - ComplianceResult shows enteredTime once, after the reasons and before the suggestion, only while the status is BLOCKED. No verify skill covers NoticeScreens.kt and no code calls NoticeComposeScreen, so no ui-verify run applies (reviewer-verified against the diff)."
  - "A6 RED first - with the new tests on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.notice.NoticeServiceTest" :app:compileDebugKotlin
dod_exit: 0
dod_assert: NoticeServiceTest passes on real SQLite - every blocked generate gives English and Chinese copy of its entered time, and the suggestion copy states only the bounded date. The other tests pass and :app compiles.
review_gate: codex {verdict:pass}
budget: 150
hygiene: R4 mutants, each must fail a named test - M1 the entered copy names the suggested time (A1); M2 the suggestion copy repeats the entered time (A2); M3 the entered copy only beside a suggestion (A1); M4 the entered copy in UTC (A1); M5 suggestion copy without a suggestion (A3); M6 a second reason opens the search (A1, A3)
doc_sync: None after merge.
---

# T2-NOTICE-BLOCK-ENTERED-TIME

## Deliverable
Every blocked notice panel states the entered inspection time once, with or without a suggested date (issue #627).
Changed: `noticeSuggestionText` drops the entered time, and `ComplianceResult` lists the entered time. New: `noticeEnteredTimeText` and `NoticeComposeUi.enteredTime`.

## Why
Issue #627 is a follow-up of #613 (T2-NOTICE-DATE-SUGGESTION). This card answers its point 1.
`context/DESIGN.md` line 1920: a compliance panel states the violated rule, the entered value, and the earliest valid correction where calculable.
Line 1717 lists the parts of `compliance-block`: rule, entered value, valid range or time, correction.
`NoticeGeneration.Blocked` names `requestedAt` for every block (`NoticeService.kt:56` and `:101` on 34fc5013).
`noticeSuggestionText` returns null without a suggestion (`NoticeReasonText.kt:62`). So only a block with a suggestion states the entered time.

## Decision
The owner asked for Codex advice on 2026-12-20, and that advice decides: every blocked panel shows the entered time once, and suggestions keep their short-notice-only, 7-day, same-time bounds.

## Design notes
- `noticeEnteredTimeText` returns a non-null copy, so every `Blocked` result has one. It uses the date formats of the suggestion copy.
- The suggestion copy keeps its sentence of T2-NOTICE-DATE-SUGGESTION and drops the entered-time prefix. So the panel states the entered time once.
- The suggestion copy states its bound: "at the same time in the next 7 days". No copy says "earliest", because a 7-day same-time search cannot establish it.
- "Earliest valid correction" in `context/DESIGN.md` stays the design goal. This card does not change that line.
- `NoticeService.kt` does not change. A block with a second reason still gets no suggestion, even where a later day clears both reasons.
- `ComplianceResult` lists the entered time after the reasons and before the suggestion. That is the order of the `compliance-block` parts at `context/DESIGN.md` line 1717.
- `NoticeComposeUi.enteredTime` is its own field, so a block without a suggestion still shows it. Nothing fills either field until navigation is wired.
- A block with short notice alone and no passing day shows the entered time and the reasons, and no suggestion line.
- UI verification: `verify-main-screen` covers the main screen only (its section Coverage). No code outside `NoticeScreens.kt` calls `NoticeComposeScreen`.
- The new test reuses the helpers `blocked`, `shortNotice`, `reschedule` and `addRoutine`. `blocked` checks that each blocked generate writes no notice and leaves the inspection row unchanged.

## Shared hunks (issue #631)
- This card follows T2-NOTICE-DELETED-DELIVERY (#631). That card changes `NoticeService.kt` and `NoticeServiceTest.kt`.
- The lane rebases this card onto master after #631 merges. The prototype on 34fc5013 is a guide for that rebase.
- In `NoticeServiceTest.kt` this card changes two regions on 34fc5013.
- Region 1: the two expected copy strings at lines 276-277 of `a block for short notice alone suggests the next day at the same local time`.
- Region 2: one new test after `a local time that the daylight saving change skips is not suggested on that day` (line 324), before the private helpers.
- This card changes no line at 1-268 of `NoticeServiceTest.kt`: no import and no helper. #631 adds its tests and its helper `deliver` after line 236.
- This card changes no line of `NoticeService.kt`.
- The registration of this card adds its own rows and section to `plans/notice-follow-ups.md`. It changes no row of T2-NOTICE-DELETED-DELIVERY.

## Size estimate
The prototype on 34fc5013 changes 46 lines (37 added, 9 deleted): 18 in `NoticeReasonText.kt`, 6 in `NoticeScreens.kt` and 22 in `NoticeServiceTest.kt`.
The rebase onto T2-NOTICE-DELETED-DELIVERY moves these lines and adds none.
Codex forecast 100 to 145 lines. The budget is 150, the whole-PR cap.
The budget counts the added and deleted lines of every file in the card PR, run records in this card file included.
Register this card and the plan edit before the run. A later edit of this card in the card PR counts toward the budget.
The prototype leaves 104 lines for run records. About 15 lines is the planning estimate.
IF the card PR exceeds 150 added plus deleted lines across all files, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, every test of NoticeServiceTest passes, and `:app:compileDebugKotlin` succeeds.

## Attempt evidence
Prototype of 2026-12-20 in a scratch worktree on origin/master 34fc5013.
- RED, tests only: the DoD exits 1 in 59 s. `:core:compileTestKotlin` fails with `Unresolved reference 'noticeEnteredTimeText'`.
- GREEN: the DoD exits 0 in 67 s, 16 of 16 tests pass, and `:app:compileDebugKotlin` succeeds.
- DoD, after the mutants: the `dod_command` exits 0 in 17 s, 16 of 16 tests pass. Gradle's build cache may have served the GREEN results, whose inputs are the same.

| Mutant | Change | Failing test |
| --- | --- | --- |
| M1 | the entered copy names the suggested time when there is one | `every block states the entered time in both languages, with or without a suggestion` |
| M2 | the suggestion copy repeats the entered time | `a block for short notice alone suggests the next day at the same local time` |
| M3 | the entered copy only beside a suggestion, as before this card | `every block states the entered time in both languages, with or without a suggestion` |
| M4 | the entered copy in UTC, not in the zone of the notice | `every block states the entered time in both languages, with or without a suggestion` |
| M5 | suggestion copy without a suggestion | `no passing day within seven days gives no suggestion` |
| M6 | a block with a second reason opens the search (`NoticeService.kt`) | `a block with a second reason gives no suggestion` and the new test, which then gets 25 Aug 09:30 |

Each mutant ran alone, and its file was restored and compared by SHA-256.

Lane run of 2026-12-20 in the card worktree on master 0d46f80f, after T2-NOTICE-DELETED-DELIVERY merged.
- RED, tests only: the DoD exits 1 in 37 s. `:core:compileTestKotlin` fails with `Unresolved reference 'noticeEnteredTimeText'` at line 372.
- RED, behavioural, commit 1f0ea978: a stub `noticeEnteredTimeText` keeps the base behaviour. The DoD exits 1 in 49 s, 18 tests, 2 failures.
- The two failures are A2, which finds the entered-time prefix, and A1, which finds empty copy for the 20:00 block.
- GREEN: the DoD exits 0 in 17 s, 18 of 18 tests pass, and `:app:compileDebugKotlin` succeeds.
- Mutants M1 to M6 on this base: each one fails the test that the table names. Each file was restored, and its SHA-256 is equal.

| Guard the change adds | Loosened form | Test that failed |
| --- | --- | --- |
| entered copy for every block | only beside a suggestion (M3) | `every block states the entered time in both languages, with or without a suggestion` |
| entered copy in the notice zone | in UTC (M4) | `every block states the entered time in both languages, with or without a suggestion` |
| `enteredTime` shown only while BLOCKED | none: no test calls NoticeComposeScreen | reviewer-verified against the diff (A5) |

## PR summary

### What
Every blocked notice panel states the entered inspection time once, with or without a suggested date.

### Why / Intent
Issue #627: the panel stated the entered time only beside a suggestion, and `context/DESIGN.md` asks for it on every compliance block.

### How / Behaviour
`noticeEnteredTimeText` gives the copy of every block. The suggestion copy keeps its 7-day same-time bound and drops the entered time.

### System impact
`NoticeReasonText.kt` in core and `NoticeScreens.kt` in app. No rule, engine, service, query or schema changes.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`NoticeServiceTest` gains 1 test on real SQLite, and one test changes its two expected copy strings. Six mutants each fail a named test.

### Risk
Low. Only fixed copy and one screen field change. Nothing fills the field until navigation is wired.

### Ownership
Card T2-NOTICE-BLOCK-ENTERED-TIME, issue #627.

### Docs
None.
