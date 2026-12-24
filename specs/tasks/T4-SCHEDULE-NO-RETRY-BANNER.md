---
id: T4-SCHEDULE-NO-RETRY-BANNER
title: When a reminder can never be set, the schedule says that it cannot be set and shows no Retry
status: todo
depends_on: [T4-SCHEDULE-RETRYABLE-RETRY, T5-CLEAR-CONTACT-FIXTURE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleModels.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleScreen.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/ScheduleVerification.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/schedule/ScheduleUiTest.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/schedule/ReminderSchedulerTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/ScheduleVerificationTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeScrollVerificationTest.kt
  - context/DESIGN.md
  - specs/tasks/T4-SCHEDULE-NO-RETRY-BANNER.md
plan_ref: plans/schedule-retry-visibility.md
diagnosis:
  root_cause: "The state keeps only that a registration failed. The outcome of the failure is lost, so the banner offers the same Retry after a permanent failure, where the scheduler submits nothing any more."
  same_class: "failureBannerOf and onResume are the only readers of the failure. Both treat each failure alike. The permission banner has its own state and recovery."
requirements:
  - R1. WHEN a PERMANENT_FAILURE settlement names the current submission, the reducer shall keep that outcome, settle the submission, clear the pending reminder of that occurrence and keep the screen.
  - R2. WHILE the kept outcome is PERMANENT_FAILURE, the failure banner shall read `That reminder cannot be set. The schedule below still works` and hold no recovery, and ScheduleScreen shall draw no button in it.
  - R3. WHILE the kept outcome is RETRYABLE_FAILURE, the banner shall keep its text and its one Retry, and a resume shall register nothing.
  - R4. WHILE the kept outcome is PERMANENT_FAILURE, a resume with a granted permission on API 33 or later shall submit the pending reminder, as it does without a banner. A Retry call shall submit nothing.
  - R5. WHEN an ADMITTED settlement names the current submission, the reducer shall clear the kept outcome. WHEN a SKIPPED settlement does, the banner shall stay as it is.
  - R6. The feedback-banner row of context/DESIGN.md shall list the recovery as optional. It shall say that a failure that no action can end is a Warning that persists and has no recovery.
  - R7. The debug host shall list Schedule no retry directly after Schedule retry. That scenario shall fail its one registration with a PERMANENT_FAILURE cause. Schedule retry shall stay as it is.
forbid:
  - A change to ReminderScheduler.kt, to ReminderReceiptStore.kt, to a receipt state or to persisted reminder data
  - The name of a registration cause in ScheduleModels.kt or ScheduleScreen.kt. The presenter reads the outcome only
  - A change to the banner text or the Retry of a retryable failure, to the permission banner, or to another line of context/DESIGN.md
non_goals:
  - "The first answer after a failed receipt write. The scheduler calls it retryable, so the banner offers one Retry (section What stays)"
  - "A SKIPPED answer to a Retry, which keeps the banner and its Retry (section What stays)"
  - "A control that dismisses the message"
  - "The icon and the colours of a Warning: T4-SCHEDULE-UI-SYMBOL-CHROME"
  - "A device run: T4-SCHEDULE-UI-VERIFY"
acceptance:
  - "A1 [R1][R2] ScheduleUiTest REQ-019 - each cause with the outcome PERMANENT_FAILURE clears the pending reminder, keeps the screen and gives the banner of R2 with no recovery (dod)."
  - "A2 [R2] ScheduleScreen.kt draws the button of a banner only where the banner has a recovery (reviewer-verified against the diff)."
  - "A3 [R3][R5] The two REQ-018 tests, `A1 retry at API 33 reads again and a grant revoked since then stops it`, `after a retryable failure only a Retry registers again, until an admission` and `a granted resume under the failure banner registers no pending reminder` pass unchanged (dod)."
  - "A4 [R1][R4][R5] ScheduleUiTest `under the message without a Retry a granted resume registers the reminder that waits for the permission` - a permanent failure of one reminder keeps the pending reminder of another. After a new grant, a resume submits that one once under the banner of R2. Its admission removes the banner (dod)."
  - "A5 [R4][R5] ScheduleUiTest `REQ-021 retry after a permanent failure submits nothing` - a Retry ends in a permanent failure, and the next Retry call submits nothing. A new reminder action for the same occurrence is submitted and skipped. The banner of R2 stays, and a Retry call still submits nothing (dod)."
  - "A6 [R2] ReminderSchedulerTest - after each PERMANENT_FAILURE answer of the retained-work test, a second registration answers OCCURRENCE_CLOSED. After a failed first receipt write, a second registration answers RECEIPT_QUARANTINED and submits nothing, although writes work again (dod)."
  - "A7 [R7] ScheduleVerificationTest and NoticeScrollVerificationTest - the index lists Schedule no retry directly after Schedule retry. The scenario shows three rows and a banner without a recovery after one registration. The tests of the other scenarios pass unchanged (dod)."
  - "A8 [R6] The candidate changes one line of context/DESIGN.md, the feedback-banner row. It reads `optional recovery`, keeps `every Error has exactly one primary recovery action`, and says that a failure that no action can end is a Warning that persists and has no recovery (reviewer-verified against the diff)."
  - "A9 RED first - with the changed tests on the base, the DoD exits 1. The test sources do not compile there, because the state has no field `failure` and no banner lacks a recovery. The lane then adds the types with the old behaviour, and the tests of A1, A4 and A5 fail on assertions. Attempt evidence holds both exit codes and the test names."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.schedule.ScheduleUiTest" --tests "nz.myinspection.app.feature.schedule.ReminderSchedulerTest" --tests "nz.myinspection.app.verification.ScheduleVerificationTest" --tests "nz.myinspection.app.verification.NoticeScrollVerificationTest"
dod_exit: 0
dod_assert: Every test of the four classes passes. After a permanent failure the banner says that the reminder cannot be set and holds no recovery, and nothing stays for a Retry to replay. After a retryable failure the banner keeps its text and its one Retry. The host index lists Schedule no retry after Schedule retry.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - a permanent failure offers Retry (A1); a Retry call submits after it (A5); it keeps the old text (A1); it drops the pending reminder of another occurrence (A3, A4); it shows no banner (A1); no resume registers under the message without Retry (A4); a resume registers under the Retry (A3); a retryable failure offers no Retry (A3); an admission leaves the banner (A3, A4); a skipped settlement clears the banner (A5); the scenario fails with a retryable cause (A7); the scheduler reopens a quarantined occurrence (A6); the scheduler answers RECEIPT_WRITE_UNCERTAIN for an occurrence without a receipt after a failed write (A6)
sweep: "git grep on 13cfa45d with the prototype of T4-SCHEDULE-RETRYABLE-RETRY for reminderFailed, failureBannerOf, `.recovery` and the scenario names under android/app/src. Open cards on the same files: T4-SCHEDULE-UI-SYMBOL-CHROME (ScheduleModels.kt, ScheduleScreen.kt, ScheduleUiTest.kt), T2-NOTICE-CORRECTED-RESULT, T2-NOTICE-CORRECTION-FORM and T5-CLEAR-CONTACT-FIXTURE (NoticeScrollVerificationTest.kt), T4-DESIGN-PAIR-USAGE-DUTIES (context/DESIGN.md)."
doc_sync: None after merge. IF T4-SCHEDULE-PAGE has merged, THEN the lane runs both parts of verify-main-screen on the candidate, and the closing commit sets the Sync commit of that skill. The registration commit updates both plans and the depends_on of T4-SCHEDULE-UI-VERIFY.
---

# T4-SCHEDULE-NO-RETRY-BANNER

## Deliverable
After a failure that no Retry can end, the schedule says `That reminder cannot be set. The schedule below still works` above the readable list, without a button.
- Changed: `ScheduleUiState` holds `failure`, the outcome of the last failed settlement, in place of `reminderFailed`.
- Changed: the settlement branch stores that outcome. `onResume`, `onRetry` and `failureBannerOf` read it. The recovery of `ScheduleFeedbackBanner` may be absent, and `ScheduleScreen` then draws no button.
- Changed: one line of `context/DESIGN.md`.
- New: the debug scenario Schedule no retry.
- Removed: the field `reminderFailed`. No other file reads it.

## Why
Issue #753 left one question to the owner: the banner offers a Retry after a failure where a Retry registers nothing.
The owner ruled on 2026-12-23: when a reminder can never be set, the message says that it cannot be set, and it shows no Retry.

## The fact that the presenter uses
Each `ReminderRegistrationCause` carries its outcome, and the scheduler alone decides it. The reducer already reads only the outcome.
- **Seven permanent causes** (a fatal submit, and six contradictions in WorkManager): the scheduler closes the receipt. While the store is readable, each later registration answers `OCCURRENCE_CLOSED`. It submits nothing.
- **`RECEIPT_QUARANTINED` after a failed first receipt write:** the store then refuses every occurrence of its file until the app process ends.
- **`RECEIPT_QUARANTINED` or `RECEIPT_REJECTED` because the store cannot read the receipt.** The bad content stays in the file. A read that throws also throws again: `SharedPreferences` keeps its load error for the whole process, and a value that is no string stays in the file. Only a port that fails once could recover, and production has none.
- **`INVALID_ROUTE`:** the presenter never submits such a route.
- **`RETRYABLE_FAILURE`:** a later registration can admit the reminder. The exception is a failed receipt write; see the next section.

A probe joined the real presenter, scheduler and receipt store. After each of the seven permanent causes, three Retry calls submitted nothing. After a failed first write, three Retry calls submitted nothing, and each answered `RECEIPT_QUARANTINED`.
So the banner needs no list of causes. A cause added later gets the right banner through its outcome.
The message closes no path: a new reminder action for the same reminder still reaches the scheduler.

## What stays
- **The first answer after a failed receipt write.** It is `RECEIPT_WRITE_UNCERTAIN`, and the scheduler calls it retryable, so the banner offers Retry. If no receipt was stored before, that Retry answers `RECEIPT_QUARANTINED`, and the message of R2 follows.
- **A failed write after a stored receipt.** Each later registration answers `RECEIPT_WRITE_UNCERTAIN` until the app process ends, so the Retry stays and submits nothing. WorkManager may already hold the reminder, so "cannot be set" could be false there.
- **A SKIPPED answer to a Retry.** `OCCURRENCE_CLOSED` also covers a reminder that was delivered, and `GENERATION_SUPERSEDED` a newer registration. Neither says that the reminder cannot be set. The banner keeps its Retry, as before.
- **A SKIPPED answer leaves the pending reminder as it was**, as REQ-020 asks. If one is pending, a later granted resume submits it again unless the banner offers Retry, as it does today without a banner. The scheduler skips it again while the occurrence stays closed.

The first three cases need another answer of the scheduler, and the ruling leaves the scheduler as it is.

## The message and context/DESIGN.md
- An Error banner has exactly one recovery, and `context/DESIGN.md` says so twice. A message without a recovery is therefore no Error.
- The `feedback-banner` already has the kind Warning. No rule says yet that a Warning may lack a recovery or that it stays on the screen. R6 adds that rule to the row and lists the recovery as optional.
- The text follows the two texts beside it: `That reminder did not go through` and `Reminders are turned off. The schedule below still works`.
- The user can still read the due date in the list and open a row. A reminder for another due date can still be set. The screen has no control for a reminder action or for the filter yet.
- The message stays through a refresh and a filter change. It leaves when another reminder is admitted, or when the app process ends. A retryable failure of another reminder replaces it with the banner that offers Retry.
- After a failed receipt write no other reminder can be admitted before the app starts again. A submission of another reminder then ends in the same message.

## What this card replaces
- R1, R2 and R4 of T4-SCHEDULE-LIST-WITH-RETRY, for a permanent failure: the Retry, the text and the ban on a registration by a resume. The ban protects the submission that Retry replays, and the message offers no Retry. Without the change, a reminder that waits for the permission would stay unregistered after the grant, with no message.
- R2 and R6 of T4-SCHEDULE-RETRYABLE-RETRY, for a permanent failure. They stay for a retryable failure.

## Changed tests
Each test changes only for the reason in the table. No test is deleted.

| Test | Before | Now |
|---|---|---|
| REQ-019, permanent causes | the banner offers Retry | the banner of R2, no recovery |
| `REQ-021 retry after a permanent failure ...` | the Retry submits the occurrence again | a Retry call submits nothing, also after a skipped second action |
| `A3 a skipped settlement leaves the retry it did not resolve available` | first failure permanent | first failure retryable |
| `A3 viewing filtering and failing again keep the current screen under the one retry` | second failure permanent | second failure retryable |
| the banner text test and the permission banner test | `reminderFailed = true`, `recovery.slot` | `failure = RETRYABLE_FAILURE`, `recovery?.slot` |
| the host index in two tests | four Schedule scenarios | five |

## Order
- This card merges after T4-SCHEDULE-RETRYABLE-RETRY, whose settlement branch it changes.
- It merges after T5-CLEAR-CONTACT-FIXTURE, whose contract counts four Schedule scenarios. That card waits for T0-UI-VERIFY-HOST-THEME, whose device check has no row for a fifth.
- It merges before T4-SCHEDULE-UI-VERIFY, whose Sync commit covers `ScheduleModels.kt`, `ScheduleScreen.kt` and `ScheduleVerification.kt`. That card now waits for this one too. It already waits for T5-CLEAR-CONTACT-FIXTURE, so the dependency of this card on that one costs it no time. Its flows tap a scenario by name and need no change.
- T2-NOTICE-CORRECTED-RESULT and T2-NOTICE-CORRECTION-FORM add names to the same expected index. The later card adds its name to the list that is then on master.
- After this card and those two Notice cards, the index has 16 rows. In a screen dump of 2026-12-22 the rows stand 135 px apart from about y 237 on a screen of 2400 px. So the last row may lie under the bottom bar. T2-NOTICE-UI-VERIFY taps that row, and its flow may then need one swipe on the index first.
- T4-SCHEDULE-UI-SYMBOL-CHROME comes after T4-SCHEDULE-UI-VERIFY. A failure banner without a recovery is the Warning that it draws.

## Size estimate
The prototype changes 108 lines by `git diff --numstat` on the prototype of T4-SCHEDULE-RETRYABLE-RETRY:
- `ScheduleVerification.kt`: 5 added, 1 deleted
- `ScheduleModels.kt`: 20 added, 18 deleted
- `ScheduleScreen.kt`: 2 added, 2 deleted
- `ReminderSchedulerTest.kt`: 3 added, 0 deleted
- `ScheduleUiTest.kt`: 31 added, 8 deleted
- `NoticeScrollVerificationTest.kt`: 1 added, 1 deleted
- `ScheduleVerificationTest.kt`: 11 added, 3 deleted
- `DESIGN.md`: 1 added, 1 deleted

The budget of 120 is the owner's limit. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
- Green: the exact `dod_command` exited 0 on the prototype, with 128 tests.
- RED on the base: with the three changed production and debug files of the base, the test build failed. The compiler named the null recovery and the missing parameter `failure`.
- RED on assertions: with the new types and the old behaviour, 4 tests failed: those of A1, A4 and A5, and the new scenario test of A7.
- All 13 mutants of `hygiene` failed at least one named test. One build held them behind a system property, and each ran in its own JVM without Gradle. Without a mutant, all 134 tests passed there, those of NoticeVerificationTest included.
- No test covers A2, because no JVM test reaches a composable. The type forces `ScheduleScreen` to handle the absent recovery: the old code does not compile.
- No device and no emulator ran.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
Commit 0ed35f68 holds the changed tests on the base code. Commit 09cbe79f adds the types with the old behaviour. The behaviour is in the commit after it. The changed files outside this card file count 112 lines.

| Item | Proof | Result |
|---|---|---|
| A1 | `REQ-019 every permanent cause discards the pending and says the reminder cannot be set, without a recovery` | RED on 09cbe79f, green now |
| A2 | The diff of `ScheduleScreen.kt`: `if (banner.recovery != null)` before the button of the banner | For the reviewer |
| A3 | The two REQ-018 tests, `A1 retry at API 33 reads again...`, `after a retryable failure only a Retry registers again, until an admission`, `a granted resume under the failure banner registers no pending reminder` | Not changed, green |
| A4 | `under the message without a Retry a granted resume registers the reminder that waits for the permission` | RED on 09cbe79f, green now |
| A5 | `REQ-021 retry after a permanent failure submits nothing` | RED on 09cbe79f, green now |
| A6 | ReminderSchedulerTest, `every retained answer reconciles, and a race to enqueued never becomes a false admission` and `a reservation that cannot be committed never reaches WorkManager` | Green, also on 09cbe79f: the scheduler does not change. The mutants N11 and N12 fail them |
| A7 | ScheduleVerificationTest (6 tests) and NoticeScrollVerificationTest (2 tests) | The two index tests and the new scenario test RED on 09cbe79f, green now |
| A8 | The diff of `context/DESIGN.md`: one line, the feedback-banner row | For the reviewer |
| A9 | The `dod_command` on 0ed35f68, then on 09cbe79f | Exit code 1 both times. First the build of the tests failed on the null recovery and the missing parameter `failure`. Then 6 of 128 tests failed: those of A1, A4 and A5 on assertions, the two index tests on assertions, and the new scenario test on the missing map key |

With the change, the `dod_command` with `--rerun` exits 0: 128 tests, 0 failed, 0 skipped.

Mutants, all in one Gradle run. The unchanged copies passed. Each mutant failed the named test on an assertion.

| Mutant | A test that failed |
|---|---|
| N1 a permanent failure offers Retry | A1, A4, A5 |
| N2 a Retry call submits after it | A5 |
| N3 no resume registers under the message without Retry | A4 |
| N4 a resume registers under the Retry | A3 `a granted resume under the failure banner...` |
| N5 a permanent failure keeps the old text | A1, A4, A5 |
| N6 a retryable failure offers no Retry | A3, and others: 6 tests |
| N7 an admission leaves the banner | A3 `after a retryable failure only a Retry...`, A4, and 1 other |
| N8 a skipped settlement clears the banner | A5, and 2 others |
| N9 a permanent failure shows no banner | A1, A4, A5, and 1 other |
| N10 the scenario fails with a retryable cause | A7, the new scenario test |
| N11 the scheduler reopens a quarantined occurrence | A6, the retained-work test, and 1 other |
| N12 the scheduler answers RECEIPT_WRITE_UNCERTAIN without a receipt | A6, the failed first write, and 1 other |
| N13 a failure drops the pending reminder of another occurrence | A3, A4: 4 tests |

Guards: the resume guard (N3, N4), the Retry guard (N2) and the choice of the recovery and the text (N1, N5, N6) each have a mutant above. The null check in `ScheduleScreen.kt` has none, because no JVM test draws the screen. Without it the file does not compile.
No device and no emulator ran.
