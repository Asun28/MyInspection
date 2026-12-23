---
id: T4-SCHEDULE-RETRYABLE-RETRY
title: After a retryable reminder failure, the schedule shows the failure banner with its one Retry, and under the banner only a Retry or a reminder action registers. A row of the list is a button that opens the property
status: todo
depends_on: [T4-SCHEDULE-LIST-WITH-RETRY, T4-SCHEDULE-VERIFY-FIXTURES, T4-SCHEDULE-LAYOUT-HOST-EDGE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleModels.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleScreen.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/ScheduleVerification.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/schedule/ScheduleUiTest.kt
  - specs/tasks/T4-SCHEDULE-RETRYABLE-RETRY.md
plan_ref: plans/schedule-retry-visibility.md
diagnosis:
  root_cause: "The reducer handles RETRYABLE_FAILURE as a silent state. It keeps the reminder pending for the next resume and leaves reminderFailed unset, so the banner with Retry never shows for the failures that a retry can end."
  same_class: "settle is the only place that reads the outcome of a registration. ADMITTED, SKIPPED and PERMANENT_FAILURE keep their branches. onResume submits a pending reminder without a look at the banner, so a reminder of another occurrence can register under it."
requirements:
  - R1. WHEN a RETRYABLE_FAILURE settlement names the current submission, the reducer shall set reminderFailed, settle the submission, clear the pending reminder of that occurrence and keep the screen.
  - R2. WHILE reminderFailed is set, a resume, a refresh, a filter change and a row activation shall register nothing, whatever reminder is pending. On API 33 and later the resume still reads the permission.
  - R3. WHEN the user taps Retry on API 33 or later while the notification permission is refused, the presenter shall register nothing.
  - R4. WHILE that registration is unsettled, a second Retry shall register nothing.
  - R5. WHEN an ADMITTED settlement names the current submission, the reducer shall clear reminderFailed.
  - R6. WHEN a SKIPPED or failure settlement names the current submission after a failure, the banner shall stay with its one Retry.
  - R7. The debug scenario Schedule retry shall fail its first two registrations with a RETRYABLE_FAILURE cause and admit the third, with the reports unchanged.
  - R8. Each row of the schedule list shall have the semantics role Button and the click label Open property.
  - R9. The texts of a row, their order, its layout and the one event of its tap shall stay as they are.
forbid:
  - A change to the reminder scheduler, to persisted reminder data, to a banner text, to the permission contract, or to ScheduleScreen.kt apart from the click of a row
  - A content description on a row, which would replace its texts for a screen reader
  - A registration under the banner that neither a Retry nor a reminder action asked for
non_goals:
  - "The Retry after a permanent failure and after a failed receipt write, which registers nothing: a decision of the owner under #623"
  - "A reminder action for another occurrence while the banner shows. As on base, it replaces the submission that Retry replays, and its admission clears the flag"
  - "A reminder that the user asked for while the permission was refused and no banner shows. As on base, the resume after a grant registers it (REQ-014)"
  - "The threads of a real registration: the card that connects the reminders (section Requirements for the card that connects the reminders of plans/schedule-notice-ui-verification.md)"
  - "The badge of a due or a first inspection, which no row draws today: T4-SCHEDULE-UI-SYMBOL-CHROME. Issue #775 stays open until then"
acceptance:
  - "A1 [R1] ScheduleUiTest, the two REQ-018 tests - each cause with the outcome RETRYABLE_FAILURE clears the pending reminder it names, keeps the pending reminder of another occurrence, keeps the screen and shows the banner with RETRY (dod)."
  - "A2 [R1][R2][R4][R5][R6] ScheduleUiTest `after a retryable failure only a Retry registers again, until an admission` - on API 32 and 33, two failures each keep the banner, a resume registers nothing, two Retry taps register once, and the admission clears the banner and the submission (dod)."
  - "A3 [R2][R4][R5][R6] The tests A1 a refresh, A2 a filter change and A3 viewing filtering and failing again pass with a retryable first failure through the helper failedOnce (dod)."
  - "A4 [R3] ScheduleUiTest `A1 retry at API 33 reads again and a grant revoked since then stops it` - after a retryable failure and a revoked grant, Retry registers nothing and both banners show. A new grant and a resume register nothing. The next Retry registers once (dod)."
  - "A5 [R2][R6] ScheduleUiTest `a granted resume under the failure banner registers no pending reminder` - on API 33, one case holds a pending reminder of another occurrence, and one case holds the pending reminder of a skipped settlement. The resume reads GRANTED, keeps the pending reminder and the banner, and registers nothing. Retry then registers the failed occurrence (dod)."
  - "A6 [R2][R6] REQ-014, REQ-019, REQ-021 and `A3 a skipped settlement leaves the retry it did not resolve available` pass unchanged: a new grant without the banner registers the pending reminder, and a permanent failure keeps its banner and its Retry (dod)."
  - "A7 [R7] ScheduleVerificationTest passes unchanged (dod). The fixture passes ENQUEUE_SUBMIT_TRANSIENT, whose outcome is RETRYABLE_FAILURE (reviewer-verified against the diff)."
  - "A8 RED first - with the changed tests on the base, one DoD run exits 1 on assertions of the tests of A1, A2, A3, A4 and A5, and it prints [DOD-FAIL] a row has no button role. Attempt evidence holds the exit code, the test names and that line."
  - "A9 [R8][R9] The DoD reads ScheduleRows without its comments: its one clickable has the role Role.Button and the click label Open property (dod). The diff of ScheduleScreen.kt holds only the import of Role and the arguments of that clickable (reviewer-verified against the diff)."
dod_command: node -e "const s=require('fs').readFileSync('android/app/src/main/kotlin/nz/myinspection/app/feature/schedule/ScheduleScreen.kt','utf8').replace(/\x22(?:\\.|[^\x22\\])*\x22|(?:\s|[/][*][^]*?[*][/]|[/][/].*)+/g,m=>m[0]==='\x22'?m:' '),r=s.slice(s.indexOf('fun ScheduleRows(')),c=(r.match(/[.]clickable ?[(]([^{]*)[)] ?[{]/)||['',''])[1],bad=[[/(^|[ ,])role ?= ?Role[.]Button(?=[ ,]|$)/.test(c),'a row has no button role'],[/(^|[ ,])onClickLabel ?= ?\x22Open property\x22(?=[ ,]|$)/.test(c),'a row does not say that it opens the property'],[r.split('.clickable').length===2,'a row has not one click']].find(x=>!x[0]);console.log(bad?'[DOD-FAIL] '+bad[1]:'[DOD-PASS] a row is a button that opens the property');const g=require('child_process').spawnSync('android\\gradlew.bat',['-p','android','--offline','--no-daemon','--no-watch-fs','-q','--continue','-Pkotlin.compiler.execution.strategy=in-process',':app:testDebugUnitTest','--tests','nz.myinspection.app.feature.schedule.ScheduleUiTest','--tests','nz.myinspection.app.verification.ScheduleVerificationTest'],{shell:true,stdio:'inherit'});console.log('[DOD-GRADLE] exit '+g.status);process.exit(bad||g.status!==0?1:0)"
dod_exit: 0
dod_assert: The row check prints one [DOD-PASS] or [DOD-FAIL] line, Gradle runs in both cases, and the exit code is 0 only when both pass. Every test of ScheduleUiTest and ScheduleVerificationTest passes. A retryable failure shows the banner with the one Retry and clears its pending reminder. While the banner shows, no resume registers a pending reminder. A Retry with a granted permission registers the failed occurrence once, until an admission clears the banner.
review_gate: codex {verdict:pass}
budget: 120
hygiene: Mutants, each must fail a named test - a retryable failure leaves the flag unset (A1, A2); it keeps the pending reminder (A1); it stays in flight (A1, A2); a skipped settlement clears the flag (A5, A6); a resume registers under the banner (A5); submit reads no permission (A4); submit has no in-flight guard (A2, A3); a permanent failure leaves the flag unset (A6). For A9, each must make the DoD print [DOD-FAIL] - no role; the role Checkbox; no click label; another click label; the click label with two spaces between its words; the right arguments only in a comment; a second clickable in the row
sweep: "git grep on 043542c2 for RETRYABLE_FAILURE and reminderFailed under android/app/src. Only settle reads the outcome for the state. Open cards that list ScheduleModels.kt or ScheduleVerification.kt: T4-SCHEDULE-UI-SYMBOL-CHROME. ScheduleScreen.kt is also in T4-SCHEDULE-NO-RETRY-BANNER and T4-SCHEDULE-UI-SYMBOL-CHROME. T4-SCHEDULE-UI-VERIFY covers the three files with its Sync commit."
doc_sync: None after merge, unless T4-SCHEDULE-PAGE has merged. Then the lane runs both parts of verify-main-screen on the candidate, and the closing commit sets the Sync commit of that skill. The registration commit updates both plans and the depends_on of T4-SCHEDULE-UI-VERIFY.
---

# T4-SCHEDULE-RETRYABLE-RETRY

## Deliverable
A temporary registration failure shows the banner `That reminder did not go through` with its one Retry above the readable list.
A row of the list is a button for a screen reader and says that it opens the property. This card takes that part of issue #775 by the group rule of the owner of 2026-12-23. The issue stays open: section The row says what is left.
- Changed: the settlement branch and the condition of `onResume` in `ScheduleModels.kt`, three KDoc sentences, one cause in `ScheduleVerification.kt`, the arguments of the one `clickable` in `ScheduleRows`, and `ScheduleUiTest.kt`.
- Removed: the separate `RETRYABLE_FAILURE` branch. It shares the branch of `PERMANENT_FAILURE`, because both keep the failed submission for Retry and clear the pending reminder.

## Why
A retryable failure is silent today, and it is the only failure that a later registration can end. The issue holds the probe table.
On API 33 and later the next resume with a granted permission registers the reminder without a user action. That contradicts the persistent banner with one explicit Retry of #623, so R2 ends it.
Two sequences also leave a pending reminder under the banner: a reminder action for another occurrence while the permission is refused, and a skipped settlement. R4 of T4-SCHEDULE-LIST-WITH-RETRY already forbids their registration on a resume, and the presenter does not check it.

## The row (issue #775)
- `context/DESIGN.md`, component `result-list-row`: `Role button; label includes destination and critical state`. Today a screen reader names neither a button nor what the tap opens.
- `onClickLabel` adds the destination to the action. The words are those of the button on the property list, which opens the same page.
- `clickable` merges the texts of a row into one node. So the reader says the due date and the relative phrase, for example `3 days ago`.
- What is left of the issue: `rowContentOf` gives a row without an earlier inspection its address and its type only. Neither the row nor its semantics says `First inspection`. T4-SCHEDULE-UI-SYMBOL-CHROME draws that badge with this accessible name. Inside the clickable row it merges into the same node.
- The pull request of this card says `Part of #775` and closes nothing. T4-SCHEDULE-UI-SYMBOL-CHROME closes the issue.
- No JVM test reaches a composable, so the DoD reads the source. No run shows what TalkBack says.

## What this card replaces
- R8 of T4-SCHEDULE-LIST-WITH-RETRY, for `RETRYABLE_FAILURE` only. SKIPPED and a settlement of another occurrence keep the flag unchanged. Its R4 (no registration on a resume, a refresh, a filter change or a row activation) stays. The presenter now enforces it for each pending reminder.
- REQ-018 of T4-SCHEDULE-UI-REMINDER-ACTIONS (archived), both halves: a retryable failure now clears the pending reminder that it names, and keeps the pending reminder of another occurrence.
- REQ-014 of the same card gets one exception: a granted read registers the pending reminder only while no failure banner shows.
- R8 of T4-SCHEDULE-VERIFY-FIXTURES: its first two attempts failed permanently. The real scheduler admits no occurrence after that cause, so the scenario showed a sequence that cannot happen.

## Changed tests
Each test changes only for the reason in the table. No test is deleted.

| Test | Before | Now |
|---|---|---|
| REQ-018, two tests | a retryable failure retains the pending reminder that it names, discards any other and shows nothing | it clears the one that it names, keeps any other and shows the banner with Retry |
| `A1 retry at API 33 reads again and a grant revoked since then stops it` | first failure permanent | first failure retryable; adds a new grant, a resume and a second Retry |
| `A3 a retry that is admitted takes the error state down` and helper `failedOnce` | first failure permanent | first failure retryable, which a retry can end |
| `after a retryable failure only a Retry registers again, until an admission` | none | new |
| `a granted resume under the failure banner registers no pending reminder` | none | new |

IF a reminder of another occurrence is still pending after the admission, THEN a later resume with a granted permission registers it on API 33 and later. A new reminder action replaces the pending reminder and stays subject to the permission read and the in-flight guard.

## Order
- T4-SCHEDULE-UI-VERIFY covers the three source files with its Sync commit. The registration adds this card to its `depends_on`, so this card merges first. Its flows need no change: the reports and the banner text stay the same.
- T0-UI-VERIFY-HOST-THEME checks the scenario Schedule retry and shares no file with this card. Either order works, with the same checks.
- T4-SCHEDULE-NO-RETRY-BANNER also edits `ScheduleModels.kt` and `ScheduleScreen.kt`. It waits for this card.
- T4-SCHEDULE-UI-SYMBOL-CHROME also edits `ScheduleModels.kt` and `ScheduleScreen.kt`. It keeps R8. T4-SCHEDULE-UI-VERIFY asks in its section Later cards that this card comes after it. The `depends_on` of T4-SCHEDULE-UI-SYMBOL-CHROME does not enforce that order.

## Size estimate
The two prototypes change 100 lines by `git diff --numstat`: 20 in `ScheduleModels.kt`, 3 in `ScheduleScreen.kt`, 2 in `ScheduleVerification.kt` and 75 in `ScheduleUiTest.kt`.
The budget of 120 is the owner's limit. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Drafting evidence
- Green: the tests of the DoD passed on the prototype (85 tests), in one Gradle run with those of T2-IMPORT-SAMPLED-DECODE.
- RED: with `ScheduleModels.kt` of 043542c2 and the changed tests, 10 tests failed on assertions, among them each test of A1 to A5. The tenth is the retry scenario of ScheduleVerificationTest.
- All 8 mutants of `hygiene` failed at least one named test. One build held them behind a system property, and each ran in its own JVM without Gradle. Without a mutant, all 85 tests of the two classes passed there.
- The row and the reminder change together, 2026-12-24, on 1b6bc52e: the `dod_command` exits 0, with [DOD-PASS] and both test classes green.
- The DoD line ran with a stub in place of `gradlew.bat`. Exit code 0 came only for the changed row with a Gradle exit code of 0. The same arguments in the other order or on three lines also gave it. The base and ten wrong rows gave exit code 1, the seven of A9 among them, and the stub ran each time.
- No device and no emulator ran.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: see `dod_assert`.

## Attempt evidence
RED commit a0b23351 holds the changed tests on the base code. The code is in 0c1be748. The changed files outside this card file count 105 lines.

| Item | Proof | Result |
|---|---|---|
| A1 | `REQ-018 a retryable settlement discards the pending it names and retains any other`, `REQ-018 every retryable cause discards the pending and offers the retry of what failed` | RED on the base, green now |
| A2 | `after a retryable failure only a Retry registers again, until an admission` | RED on the base, green now |
| A3 | `A1 a refresh keeps the one retry...`, `A2 a filter change keeps the one retry...`, `A3 viewing filtering and failing again...` | RED on the base, green now |
| A4 | `A1 retry at API 33 reads again and a grant revoked since then stops it` | RED on the base, green now |
| A5 | `a granted resume under the failure banner registers no pending reminder` | RED on the base, green now |
| A6 | The tests of REQ-014, REQ-019 and REQ-021, and `A3 a skipped settlement leaves the retry it did not resolve available` | Not changed, green |
| A7 | `ScheduleVerificationTest`, 5 tests. The fixture passes `ENQUEUE_SUBMIT_TRANSIENT` | Not changed, green |
| A8 | One run of the `dod_command` on a0b23351 | Exit code 1, `[DOD-FAIL] a row has no button role`, 9 of 85 tests failed on assertions |
| A9 | The row check of the `dod_command`. The diff of `ScheduleScreen.kt` is the import and the arguments of the one `clickable` | `[DOD-PASS] a row is a button that opens the property` |

The nine RED tests are the eight of A1 to A5 and `A3 a retry that is admitted takes the error state down`.
Messages: A1 `retryable cause ENQUEUE_CALLBACK_NULL kept the pending`, A2 `API 32 expected object to not be null`, A3 and A4 `did not expect to find [RETRY] but found [null]`, A5 `did not expect to find [PendingReminder(... property-z ...)] but found [null]`.
With the change, the `dod_command` exits 0: 85 tests, 0 failed, 0 skipped.

Mutants on 0c1be748, all in one Gradle run. The unchanged copy passed its 80 tests. Each mutant failed the named test, and others where a count is given.

| Mutant | A test that failed |
|---|---|
| A retryable failure leaves the flag unset | A2, and 7 others |
| A retryable failure keeps the pending reminder | A1, both tests |
| A retryable failure stays in flight | A1 `every retryable cause`, A2, and 6 others |
| A failure clears each pending reminder (added) | A1, both tests, and A5 |
| A skipped settlement clears the flag | A5, and the skipped test of A6 |
| A resume registers under the banner | A5 |
| A resume under the banner does not read the permission (added) | A5 `expected [GRANTED] but found [BLOCKED]`, and 1 other |
| `submit` reads no permission | A4, and 6 others |
| `submit` has no in-flight guard | A2, two tests of A3, and 2 others |
| A permanent failure leaves the flag unset | REQ-019, and 3 others |

Row mutants, the `dod_command` with a stub in place of Gradle. The unchanged row gave exit code 0, and each mutant gave exit code 1 and `[DOD-FAIL]`: no role, the role Checkbox, no click label, another click label, two spaces in the click label, the arguments only in a comment, a second clickable.
No device and no emulator ran.
