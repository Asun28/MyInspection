---
id: T2-NOTICE-CORRECTION-CORE
title: NoticeService.correctDelivery replaces a recorded delivery, checks it again and keeps every earlier one
status: todo
depends_on: [T2-NOTICE-CORRECTION-SCHEMA]
parallelizable_with: [T2-NOTICE-DELIVERY-PICKER, T2-NOTICE-RECORDED-RESULT]
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/notice/NoticeService.kt
  - android/core/src/test/kotlin/nz/myinspection/core/notice/NoticeServiceTest.kt
  - docs/DATABASE-DESIGN.md
  - specs/tasks/T2-NOTICE-CORRECTION-CORE.md
plan_ref: plans/notice-follow-ups.md
sweep: "git grep on 04b0f735 for recordDelivery, NoticeRecord( and toRecord under android/: NoticeService.kt is the only production caller and the only constructor. Tests call recordDelivery in NoticeServiceTest, DbDownstreamQueriesTest and DbInvariantsTest. No file under android/app calls the service."
requirements:
  - R1. WHEN correctDelivery gets another method or time for an active notice with a recorded delivery, it shall add one correction row with a UUIDv7 id and return Recorded.
  - R2. correctDelivery shall compute the lead hours and the whole compliance check for the corrected time, in whole milliseconds, as recordDelivery does, and save both. IF the check fails, THEN it shall still save the correction and return the reasons.
  - R3. IF the corrected time is before the generation of the notice or after now, THEN correctDelivery shall return Rejected with the reason of recordDelivery and write nothing.
  - R4. IF the method and the time in whole milliseconds equal the current ones, THEN correctDelivery shall return AlreadyRecorded and write nothing.
  - R5. IF the notice is unknown, is deleted or has no recorded delivery, THEN correctDelivery shall throw before it checks the time, and write nothing.
  - R6. The NoticeRecord that correctDelivery and recordDelivery return shall hold the newest correction as the current delivery, and each replaced delivery in earlierDeliveries, newest first, with its own result and the moment of its correction.
  - R7. correctDelivery shall leave the notice row unchanged. It shall also work after the inspection time and for a soft-deleted inspection.
forbid:
  - A change under android/core/src/main/sqldelight/, android/app/ or to another frozen path
  - A result that hides a failed check, or a second copy of the time and compliance checks of recordDelivery
non_goals:
  - "The screen: T2-NOTICE-CORRECTED-RESULT and T2-NOTICE-CORRECTION-FORM"
  - "A read of a stored notice for the list or for a reopened screen. Core has none today. The state holder card of issue 656 adds a public read to NoticeService that calls the private function record, and tests it after a reopen."
  - "A way back to \"not sent\""
acceptance:
  - "A1 [R1][R2][R6][R7] NoticeServiceTest - a delivery 60 hours before the inspection is corrected 5 days after the inspection to 40 hours, with the same method. The result is Recorded, not compliant, with NOTICE_TOO_SHORT. The SMS record stays first in earlierDeliveries, as a pass, with the moment of the correction (dod)."
  - "A2 [R1][R2][R6][R7] In the same test the inspection is then soft-deleted, and a correction to LETTER at 50 hours passes with 50 lead hours. The failed record comes before the SMS record. The notice row equals its bytes before the first correction, and each new id is a UUIDv7 (dod)."
  - "A3 [R6] recordDelivery on the corrected notice returns AlreadyRecorded with the corrected values (dod)."
  - "A4 [R3][R4][R5] NoticeServiceTest - an unsent and an unknown notice throw with the text no delivery is recorded, also for a future time. The current values give AlreadyRecorded, and one second before the generation or after now is Rejected. No row exists after these calls (dod)."
  - "A5 [R1][R4][R5] In the same test a change of the method alone is Recorded. The same values one nanosecond later are AlreadyRecorded, although that time is after now. A correction of the then deleted notice throws, and the table holds one row (dod)."
  - "A6 [R2] recordDelivery and correctDelivery call one shared function for the time and compliance checks, inside one transaction with the write (reviewer-verified against the diff)."
  - "A7 docs/DATABASE-DESIGN.md names the notice use case as the only writer of notice_delivery_correction (reviewer-verified against the diff)."
  - "A8 RED first - with the test changes on the base of this card, the DoD exits 1 with Unresolved reference 'correctDelivery' and 'NoticeEarlierDelivery'. Attempt evidence holds the exit code and both lines."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.notice.*" --tests "nz.myinspection.core.db.*"
dod_exit: 0
dod_assert: Every test of the packages core.notice and core.db passes on real SQLite. A correction is checked again, keeps the notice row and every earlier delivery, and records a breach instead of refusing it. It writes nothing for the current values, a refused time, or an unsent or deleted notice. With the tests alone on base it exits 1.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the current result stays the earlier one (each correction is judged again); an earlier delivery always reads as a pass (each correction is judged again); the moment of the correction is the delivery time (each correction is judged again); the earlier deliveries are oldest first (each correction is judged again); AlreadyRecorded returns the notice row without its corrections (each correction is judged again); the id is no UUIDv7 (each correction is judged again); the current values write a second row (a correction writes nothing); a method change alone counts as unchanged (a correction writes nothing); a time change alone counts as unchanged (each correction is judged again); the finer digits of a time count as a change (a correction writes nothing); an unsent notice is checked after the time (a correction writes nothing).
doc_sync: None after merge. This card updates docs/DATABASE-DESIGN.md.
---

# T2-NOTICE-CORRECTION-CORE

## Deliverable
`NoticeService.correctDelivery(noticeId, method, deliveredAt)` replaces the current delivery of a notice and keeps the earlier one.
New: `NoticeEarlierDelivery` and `NoticeRecord.earlierDeliveries`, an empty list by default.

## Why
Issue #746. The owner ruled on 2026-12-23 that a user can correct the method or the time after `Record delivery`.
Today a second `recordDelivery` returns `AlreadyRecorded` and keeps the first values (`NoticeService.kt:140-179`).

## Rules
| Case | Result | Reason |
|---|---|---|
| The corrected time breaks the notice period | Saved, with a failed check and its reasons | It is the true time. The app shows a breach and does not hide it. |
| The correction turns a fail into a pass | Saved as a pass | The earlier fail stays in `earlierDeliveries`. |
| A future time | Rejected as FUTURE | A delivery that did not happen yet is not evidence. |
| A time before the generation | Rejected as BEFORE_GENERATION | This text did not exist then. |
| The current values again | AlreadyRecorded, no row | A double tap adds no evidence. |
| A second or later correction | Saved | A limit would leave a known wrong value. |
| After the inspection, or with a soft-deleted inspection | Saved | The delivery took place. recordDelivery accepts it too (T2-NOTICE-DELETED-DELIVERY). |
| A deleted notice, an unknown notice, or a notice with no delivery | Throws | The screen cannot reach it, as with recordDelivery. |
| Back to "not sent" | No API | The owner asked for a correction of the method or the time. A withdrawal is question 2 of the issue. |

A corrected time cannot break the 14 day limit while the rule stays the same: it is never earlier than the generation, and generate already checked that lead. The check runs in full all the same.

## Design notes
- `recordDelivery` and `correctDelivery` pass their write to one private function, which holds the checks.
- The check uses the scheduled time on the notice, and the rules and the history at the moment of the correction. recordDelivery does the same at its moment.
- An earlier result comes from its stored snapshot. It is never computed again.
- Storage keeps whole milliseconds. correctDelivery cuts the time to them first, so the checks, the comparison and the row use one value.
- The comparison with the current values and the insert run in one transaction.
- `record` applies the corrections to the notice row in the order of `correction_no`. It is the one place that decides which delivery is current.

## Drafting evidence
Runs of 2026-12-23 in a scratch worktree on 04b0f735, with the prototypes of the earlier cards applied. The `dod_command` ran through cmd.exe.
- RED, the tests of this card on its base: exit 1 after 29 s, Unresolved reference 'correctDelivery', 'NoticeEarlierDelivery', 'earlierDeliveries'.
- GREEN, the prototype: exit 0 after 36 s.
- Mutants: 11 of 11 failed their named test.

## Size estimate
A prototype on the prototype of T2-NOTICE-CORRECTION-SCHEMA changes 119 lines by `git diff --numstat`, added/deleted: `NoticeService.kt` 50/14, `NoticeServiceTest.kt` 52/0, `DATABASE-DESIGN.md` 2/1.
The budget of 120 is the stop limit of the owner. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the two packages passes.
