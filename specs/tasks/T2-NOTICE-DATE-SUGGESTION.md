---
id: T2-NOTICE-DATE-SUGGESTION
title: A notice blocked only for short notice names the first date of the next 7 days that passes the same check at the same local time
status: todo
depends_on: []
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/notice/NoticeService.kt
  - android/core/src/main/kotlin/nz/myinspection/core/notice/NoticeReasonText.kt
  - android/core/src/test/kotlin/nz/myinspection/core/notice/NoticeServiceTest.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/notice/NoticeScreens.kt
  - specs/tasks/T2-NOTICE-DATE-SUGGESTION.md
requirements:
  - R1. WHEN generate is blocked and NOTICE_TOO_SHORT is the only reason, NoticeService shall return as suggestedAt the first of the next 7 local days, at the scheduled local time, that the check passes.
  - R2. NoticeService shall check each candidate with the same ComplianceEngine, notice time, history and current inspection id as the blocked request, inside the same transaction.
  - R3. IF the block has a second reason, or no candidate of the 7 days passes, THEN NoticeService shall return suggestedAt null.
  - R4. IF a daylight saving gap removes the scheduled local time from a candidate day, THEN NoticeService shall skip that day.
  - R5. Every Blocked result shall name the refused scheduled time as requestedAt, and a blocked generate shall write no notice and change no inspection.
  - R6. noticeSuggestionText shall return null without a suggestion, and otherwise English and Chinese copy that states the entered time, the 7-day same-time limit and the suggestion.
  - R7. NoticeComposeScreen shall show the suggestion copy of NoticeComposeUi only while the status is BLOCKED.
forbid:
  - A change to ComplianceEngine, to the compliance config, to a frozen path or to the database schema
  - An automatic reschedule, write, copy or send of a suggested date
non_goals:
  - "The navigation and the presenter that map a Blocked result to NoticeComposeUi (issue 613: navigation is wired separately)."
  - "A suggestion in recordDelivery or in any flow other than generate."
  - "A search past 7 days, at another time of day, or for the earliest valid correction. Each needs the owner."
  - "One history read per generate (issue 618). This card adds no database read."
acceptance:
  - "A1 [R1][R5][R6] NoticeServiceTest `a block for short notice alone suggests the next day at the same local time` - with 40 h of notice, the copy names 21 Aug 2026, 10:00 and 22 Aug 2026, 10:00 word for word. A generate at 22 Aug 10:00 creates the notice. Each blocked generate of the new tests writes no notice and leaves the inspection row unchanged (dod)."
  - "A2 [R1] NoticeServiceTest `the suggestion keeps the local time across the daylight saving change` - 26 Sep 10:00 NZST suggests 27 Sep 10:00 NZDT, 23 h later, and a generate there creates the notice (dod)."
  - "A3 [R2][R3] NoticeServiceTest `a suggestion follows the current history and generation checks it again` - a Routine added on 18 Sep 12:00 removes the suggestion of 22 Aug, and a generate at 22 Aug reads FREQUENCY_LIMIT (dod)."
  - "A4 [R3] NoticeServiceTest `no passing day within seven days gives no suggestion` and `a block with a second reason gives no suggestion` - the eighth day, 29 Aug, would pass the first; 22 Aug would pass the second (dod)."
  - "A5 [R1][R4] NoticeServiceTest `a local time that the daylight saving change skips is not suggested on that day` - with a 00:00 window start, 26 Sep 02:30 suggests 28 Sep 02:30, not 27 Sep 03:30. A generate at the suggestion with the same config creates the notice (dod)."
  - "A6 The 7 existing NoticeServiceTest tests pass unchanged, and :app:compileDebugKotlin compiles NoticeScreens.kt, in the same Gradle run (dod)."
  - "A7 [R7] UI - ComplianceResult shows the suggestion after the reasons, only while the status is BLOCKED. No verify skill covers NoticeScreens.kt and no code calls NoticeComposeScreen, so no ui-verify run applies (reviewer-verified against the diff)."
  - "A8 RED first - with the new tests on the base of this card, the DoD exits 1; the exit code and the Gradle message are in Attempt evidence."
dod_command: cmd /c android\gradlew.bat -p android --offline --no-daemon -q "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.notice.NoticeServiceTest" :app:compileDebugKotlin
dod_exit: 0
dod_assert: NoticeServiceTest passes on real SQLite - a block for short notice alone suggests the first passing date of the next 7 days at the same local time, across daylight saving, and no other block does. The 7 existing tests pass and :app compiles.
review_gate: codex {verdict:pass}
budget: 139
hygiene: R4 mutants, each must fail a named test - a second reason still opens the search (A4); a candidate judged by notice length alone (A3); 24 hours in place of one local day (A2, A5); a search to the eighth day (A4); the next day only (A5); a gap day not skipped (A5); the generation time as requestedAt (A1); copy without a suggestion (A4)
doc_sync: None after merge.
---

# T2-NOTICE-DATE-SUGGESTION

## Deliverable
A notice blocked only for short notice names the first date of the next 7 days that passes the same check at the same local time (issue #613).
Changed: `NoticeGeneration.Blocked` gains `requestedAt` and `suggestedAt`. New: `noticeSuggestionText` and `NoticeComposeUi.suggestion`.

## Why
Issue #613: the user tries one date after another until the check passes.
`context/DESIGN.md` line 1920: a compliance panel states the entered value and the earliest valid correction where calculable.
`NoticeGeneration.Blocked` (`NoticeService.kt:52-56` on aae7fc46) carries only the reasons.
`ComplianceResult` (`NoticeScreens.kt:301-333`) can only send the user back to the inspection time.

## Design notes
- The issue bounds the search: 7 local days, the same local time, the first pass. The copy states that bound and never says "earliest".
- `suggestSameTime` adds whole local days in the zone of `NoticeService`, the zone that renders the notice.
- Each candidate goes through `validateSchedule` with the `NoticeContext` of the blocked check. The search adds no database read.
- A day whose local time falls in a daylight saving gap is skipped. The shipped visit window never reaches that case.
- Only `NOTICE_TOO_SHORT` alone opens the search. A second reason gives no suggestion, even where a later day clears it.
- `recordDelivery` and its results do not change.
- The screen shows `NoticeComposeUi.suggestion` after the reason list, and only in `BLOCKED`. Nothing fills it until navigation is wired.
- UI verification: `verify-main-screen` covers the main screen only. No code outside `NoticeScreens.kt` calls `NoticeComposeScreen`.
- The tests move the inspection with a raw SQL update, because `Inspection.sq` is frozen and has no reschedule query.
- Issue #618 changes `loadContext` in `NoticeService.kt`. This card does not touch `loadContext`.

## Size estimate
The implementation prototype on 6dac0130 changes 134 lines: 18 in `NoticeService.kt`, 18 in `NoticeReasonText.kt`, 8 in `NoticeScreens.kt` and 90 in `NoticeServiceTest.kt`.
The issue caps the implementation PR at 139 added plus deleted lines across all files.
The card is registered in its own commit before the run.
The card PR total counts every later change to this file, the run records included.
IF that total exceeds 139, THEN the lane stops before ship and reports.
The lane makes room for concise run records by tightening the new tests while preserving every acceptance assertion and every required mutant kill.
The acceptance table keeps one row per acceptance item and records evidence from this run.
About 15 added lines is a planning estimate; the actual whole-PR diff determines whether the cap is met.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, every test of NoticeServiceTest passes, and `:app:compileDebugKotlin` succeeds.

## Attempt evidence
Prototype of 2026-12-19 in a scratch worktree on origin/master 6dac0130. The notice files are unchanged since aae7fc46.
- RED, tests only: the DoD exits 1 in 69 s. `compileTestKotlin` fails on the unresolved `requestedAt`, `suggestedAt` and `noticeSuggestionText`.
- GREEN, core only: the DoD without `:app:compileDebugKotlin` exits 0 in 39 s, 13 of 13 NoticeServiceTest tests pass.
- DoD: the `dod_command` exits 0 in 17 s, 13 of 13 tests pass, and `:app:compileDebugKotlin` succeeds. It rebuilt `NoticeScreensKt` after the UI change.

| Mutant | Change | Failing test |
| --- | --- | --- |
| M1 | `NOTICE_TOO_SHORT in reasonKeys` opens the search | `a block with a second reason gives no suggestion` |
| M2 | a candidate passes on 48 h of notice alone | `a suggestion follows the current history and generation checks it again` |
| M3 | `plusHours(24 * it)` in place of `plusDays(it)` | `the suggestion keeps the local time across the daylight saving change` and the gap test |
| M4 | the search runs to day 8 | `no passing day within seven days gives no suggestion` |
| M5 | the search tries day 1 only | `a local time that the daylight saving change skips is not suggested on that day` |
| M6 | the local-time filter keeps every day | the gap test |
| M7 | `requestedAt` is the generation time | `a block for short notice alone suggests the next day at the same local time` |
| M8 | the copy falls back to `requestedAt` without a suggestion | `no passing day within seven days gives no suggestion` |

Each mutant ran alone, and its file was restored and compared by SHA-256.

Lane run of 2026-12-19 on 83fc58ce, RED tests in commit 8d8351f7. The 8 mutants above ran again on the candidate, and each failed the same tests.

| Item | Proof | Result |
| --- | --- | --- |
| A1 | `a block for short notice alone suggests the next day at the same local time` | Pass. RED on stubs: the copy is null. |
| A2 | `the suggestion keeps the local time across the daylight saving change` | Pass. RED on stubs: suggestedAt is null. |
| A3 | `a suggestion follows the current history and generation checks it again` | Pass. RED on stubs: suggestedAt is null. |
| A4 | `no passing day within seven days gives no suggestion`, `a block with a second reason gives no suggestion` | Pass. M1, M4 and M8 fail them. |
| A5 | `a local time that the daylight saving change skips is not suggested on that day` | Pass. RED on stubs: suggestedAt is null. |
| A6 | `dod_command` | Exit 0 in 24 s: 13 of 13 NoticeServiceTest tests pass, and `:app:compileDebugKotlin` succeeds. |
| A7 | `ComplianceResult` in the `NoticeScreens.kt` diff | Reviewer-verified. |
| A8 | `dod_command` on 8d8351f7 | Exit 1: `compileTestKotlin` fails on the unresolved `suggestedAt` and `noticeSuggestionText`. With uncommitted stubs: exit 1, 4 of 13 tests fail on assertions. |

## PR summary

### What
A notice blocked only for short notice names the first date of the next 7 days that passes the same check at the same local time.

### Why / Intent
Issue #613: the user had to try one date after another.

### How / Behaviour
`generate` tries the next 7 local days at the same local time, with the same check and history, and stops at the first pass.
The block carries the entered time and the suggestion. The notice screen can show the copy while blocked.

### System impact
`NoticeService.generate` and the notice copy in core, and `NoticeComposeUi` in the app. No stored data, rule or engine changes.

### Security
Not applicable: no new input from outside the app.

### Tests and review
`NoticeServiceTest` gains 6 tests on real SQLite, and every blocked generate in them leaves the inspection row unchanged. Eight mutants each fail a named test.

### Risk
Low. A blocked generate still writes nothing, and the user must generate again to use a suggestion.

### Ownership
Card T2-NOTICE-DATE-SUGGESTION, issue #613.

### Docs
None.
