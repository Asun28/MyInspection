---
id: T2-NOTICE-MISSING-INPUT
title: The Notice form names the one input that a disabled action needs next, and core turns a picked delivery date and time into an instant
status: todo
depends_on: [T2-NOTICE-SCROLL-FIXTURE]
parallelizable_with: []
allow_paths:
  - android/core/src/main/kotlin/nz/myinspection/core/notice/NoticeReasonText.kt
  - android/core/src/test/kotlin/nz/myinspection/core/notice/NoticeDeliveryTimeTest.kt
  - android/app/src/main/kotlin/nz/myinspection/app/feature/notice/NoticeScreens.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/notice/NoticeBlockerTest.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/NoticeVerification.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeVerificationTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeScrollVerificationTest.kt
  - specs/tasks/T2-NOTICE-MISSING-INPUT.md
plan_ref: plans/notice-follow-ups.md
sweep: "git grep on f2d04314 for deliveryTime, NoticeComposeUi, NoticeCenterScreen, noticeStates and noticeScenarios under android/. The two conditions that disable an action are in NoticeScreens.kt only. NoticeVerification.kt is the only caller of a Notice screen. The host index is read in full by NoticeScrollVerificationTest of T2-NOTICE-SCROLL-FIXTURE, and by its last four and first five names in NoticeVerificationTest and ScheduleVerificationTest."
requirements:
  - R1. WHILE the recipient name or the sender name is blank, the draft form shall show one line above Check and generate that names the first of the two that is blank.
  - R2. WHILE the delivery method is missing, or the delivery time is blank or refused, the delivery form shall show one line above Record delivery that names the first of these in that order.
  - R3. WHILE a line of R1 or R2 shows, its action shall be disabled. WHILE none shows, the action shall be enabled, except Record delivery while a delivery is being recorded.
  - R4. deliveryInstant shall return the instant of a local date, hour and minute in the given zone.
  - R5. deliveryTimeText shall return a delivery instant in the given zone in the form 22 Dec 2026, 14:05.
  - R6. The debug host shall list Notice center and Notice copied after Notice scroll and before Notice blocked. No action of either shall send, record, write or copy anything.
forbid:
  - A change to NoticeService.kt, to a frozen path, to the database schema or to context/DESIGN.md
  - A new dependency
non_goals:
  - "The picker that calls deliveryInstant and deliveryTimeText, and the change of the stored delivery time from text to an Instant: T2-NOTICE-DELIVERY-PICKER"
  - "The height and width of the actions and of the delivery method rows: T2-NOTICE-TOUCH-SIZE"
  - "An active action that names the next correction when it is tapped. Issue 707 asks for a line above the disabled action."
  - "A line above Copy notice. The Copy boundary panel directly above it states what to do."
  - "What the screen shows after Record delivery (issue 707, fact 5). T2-NOTICE-RECORDED-RESULT delivers it."
acceptance:
  - "A1 [R1][R3] NoticeBlockerTest - a blank recipient name gives Enter the recipient name. With a recipient name, a blank sender name gives Enter the sender name. Both names give no line (dod)."
  - "A2 [R2][R3] NoticeBlockerTest - no method gives Choose the delivery method. With a method, a blank time gives Add the delivery time. A refused time gives Correct the delivery time. A method and an accepted time give no line (dod)."
  - "A3 [R4][R5] NoticeDeliveryTimeTest - 22 Dec 2026 14:05 in Pacific/Auckland is 2026-12-22T01:05:00Z and reads 22 Dec 2026, 14:05 (dod)."
  - "A4 [R4] NoticeDeliveryTimeTest - 27 Sep 2026 02:30, which daylight saving skips, reads 27 Sep 2026, 03:30. 5 Apr 2026 02:30, which occurs twice, is its first instant, 2026-04-04T13:30:00Z (dod)."
  - "A5 [R6] NoticeScrollVerificationTest and NoticeVerificationTest - the host index lists the two new scenarios in the order of R6. Notice copied is COPIED with an acknowledged boundary, no method and no time (dod)."
  - "A6 [R6] NoticeVerificationTest - in the actions that Notice copied shares with the other Notice scenarios, onCorrectSchedule, onCopy and onRecordDelivery only report their names, and onCopy returns no notice (dod). The seven other actions and the two callbacks of Notice center only report. Neither scenario sends, records, or writes a file or the clipboard (reviewer-verified against the diff)."
  - "A7 [R1][R2][R3] Each line stands directly above its button, and the button takes its enabled value from the same blocker. Record delivery also needs isRecordingDelivery to be false (reviewer-verified against the diff)."
  - "A8 The other tests of NoticeServiceTest, NoticeVerificationTest and ScheduleVerificationTest pass unchanged in the same Gradle run (dod)."
  - "A9 RED first - with the tests on the base of this card, the DoD exits 1 with Unresolved reference deliveryInstant and generateBlocker. Attempt evidence holds the exit code and both lines."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :core:test --tests "nz.myinspection.core.notice.NoticeDeliveryTimeTest" --tests "nz.myinspection.core.notice.NoticeServiceTest" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.notice.NoticeBlockerTest" --tests "nz.myinspection.app.verification.NoticeVerificationTest" --tests "nz.myinspection.app.verification.NoticeScrollVerificationTest" --tests "nz.myinspection.app.verification.ScheduleVerificationTest"
dod_exit: 0
dod_assert: Every test of the six named classes passes. The two blockers name the first missing input and nothing when none is missing. A picked local date and time is one instant in Auckland, also on the two daylight saving days. The debug host lists the two new scenarios.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - an empty check instead of a blank check of the recipient, no check of the sender (A1, two mutants); no check of the method, of the time or of the refusal, and the time asked for before the method (A2, four mutants); the picked time read in UTC, the minute dropped, the text in UTC (A3, three mutants); the second instant of a repeated time (A4); Notice copied without its acknowledgement, and Notice center missing from the index (A5, two mutants)
doc_sync: None after merge. The registration commit adds the three cards of issue 707 to plans/notice-follow-ups.md.
---

# T2-NOTICE-MISSING-INPUT

## Deliverable
Each disabled action of the Notice form has one line above it that names the input it needs next (issue #707, option A, item 4).
- New in `NoticeScreens.kt`: the pure functions `generateBlocker` and `recordDeliveryBlocker`.
- New in `NoticeReasonText.kt`: `deliveryInstant` and `deliveryTimeText` (issue #707, option A, item 1).
- New in the debug host: the scenarios `Notice center` and `Notice copied`.

This is card 1 of 3 for issue #707. T2-NOTICE-TOUCH-SIZE and T2-NOTICE-DELIVERY-PICKER follow, in that order.

## Why
Issue #707, facts 1 and 3. The code lines it cites are unchanged on 54d538ce.
- `NoticeScreens.kt:184-189` and `:381-389` disable `Check and generate` and `Record delivery` until every input is valid. No text names the missing input.
- `context/DESIGN.md:1133` asks for "adjacent text states the unmet requirement" beside a disabled control.
- No code turns the typed delivery time into the `Instant` that `NoticeService.recordDelivery` takes.

No page opens these screens yet (#656), so no user is affected today.

## Design notes
- One line names one input, the next to correct.
- `context/DESIGN.md:1139` goes further: for a recoverable input the action stays active and names the next correction. Issue #707 chose the line above the disabled action (`context/DESIGN.md:1133`), so this card does that.
- `Add the delivery time.` fits the text field of today and the picker of T2-NOTICE-DELIVERY-PICKER, so that card does not change it.
- While a delivery is being recorded no input is missing. The button then shows `Recording…` and no line stands above it.
- `deliveryInstant` takes a `LocalDate`. Issue #707 sketched UTC milliseconds. The pinned Material 3 1.4.0 has `DatePickerState.getSelectedDate()`, so no code of ours converts milliseconds.
- Both functions are in `:core`, beside the date format that they share with the entered-time copy. They have no caller until T2-NOTICE-DELIVERY-PICKER.
- `Notice center` draws `NoticeCenterScreen` with no notices. T2-NOTICE-TOUCH-SIZE measures `New notice` on it.
- `Notice copied` is the only scenario with the delivery form. The two later cards measure and drive it.
- Both scenarios stand before `Notice blocked`, so the last four names of the index stay as NoticeVerificationTest reads them.

## Order
- T2-NOTICE-SCROLL-FIXTURE (todo) pins the whole host index in `NoticeScrollVerificationTest`. This card adds two names to that list, so it runs after that card.
- T2-NOTICE-UI-VERIFY (todo) covers `NoticeScreens.kt` and `NoticeVerification.kt` with a Sync commit. The three cards of issue #707 merge before it. IF it merged first, THEN the lane stops before ship and asks the owner.
- T5-CLEAR-CONTACT-FIXTURE (todo, issue #708) adds `Retention clear` to the same list, before `Notice scroll`. Either order merges, and the later card keeps the entries of the earlier one.
- The A1 of that card pins only the place of `Retention clear`, so it holds in either order.
- T2-CAPTURE-UI (todo) lists the whole `feature/` directory. The two cards do not run in parallel.

## Size estimate
A prototype on f2d04314 with the prototype of T2-NOTICE-SCROLL-FIXTURE changes 117 lines by `git diff --numstat`.
Added/deleted: `NoticeVerification.kt` 8/1, `NoticeScreens.kt` 21/8, `NoticeBlockerTest.kt` 28/0, `NoticeScrollVerificationTest.kt` 3/2, `NoticeVerificationTest.kt` 8/0, `NoticeReasonText.kt` 12/0, `NoticeDeliveryTimeTest.kt` 26/0.
The budget of 120 is the stop limit of issue #707. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the six classes passes.

## PR summary
### What
Each disabled action of the Notice form has one line above it that names the input it needs next. Core turns a picked delivery date and time into an instant.

### Why / Intent
GitHub issue 707, facts 1 and 3. Before this change, no text named the missing input. No code turned a local delivery time into an instant.

### How / Behaviour
`generateBlocker` and `recordDeliveryBlocker` return the first missing input or null. The same value shows the line and disables the button. `deliveryInstant` and `deliveryTimeText` use the given zone.

### System impact
The debug host lists two new scenarios, Notice center and Notice copied. No service, schema, frozen path or dependency changes.

### Security
No new permission, network call or stored data. The new scenarios use made-up names, and their actions only report.

### Tests and review
Unit tests prove the lines, the instants on both daylight saving days and the host index. R3 checks the line position and the button wiring in the diff. No test draws the screen.

### Risk
Low. No page opens these screens yet (issue 656). The two time functions have no caller until T2-NOTICE-DELIVERY-PICKER.

### Ownership
The aidlc loop owns this card. The repository owner decides on issue 707.

### Docs
No document changes. The card and its plan already name the change.

## Attempt evidence
| Item | Proof | Result |
|---|---|---|
| A1 | NoticeBlockerTest `Check and generate asks for the recipient name, then the sender name` | pass; mutants A1, A2, A7, A8 fail it |
| A2 | NoticeBlockerTest `Record delivery asks for the method, then the time, then a corrected time` | pass; mutants A3 to A6, A9, A10 fail it |
| A3 | NoticeDeliveryTimeTest `a picked date and time is one instant in the zone and reads back unchanged` | pass; mutants C1, C2, C4 fail it |
| A4 | NoticeDeliveryTimeTest `a skipped local time moves one hour later and a repeated one is the first of the two` | pass; mutant C3 fails it |
| A5 | NoticeScrollVerificationTest `the host index puts Notice scroll between the Schedule scenarios and the four Notice scenarios`; NoticeVerificationTest `Notice copied shows the delivery form with no method and no time` | pass; mutant F2 fails the first, F1 the second |
| A6 | NoticeVerificationTest `each action only reports its name and Copy returns no notice`; the other callbacks by the diff | pass; the rest is reviewer-verified |
| A7 | `NoticeScreens.kt`: `blocker?.let { Text(it) }` directly above each button, and `enabled` reads the same `blocker` | reviewer-verified |
| A8 | NoticeServiceTest 19, NoticeVerificationTest 6 (5 unchanged), ScheduleVerificationTest 5, in the DoD command with `--rerun` | pass |
| A9 | RED on dada8658 (the tests on base 82097f39): DoD exit 1, `NoticeBlockerTest.kt:13:51 Unresolved reference 'generateBlocker'.` and `NoticeDeliveryTimeTest.kt:13:64 Unresolved reference 'deliveryInstant'.` | met |
- Behavioural RED on dada8658 with the four functions stubbed (null, the epoch, an empty text) and no new scenario: exit 1, 36 tests, the 6 new or changed ones failed. Examples: `expected [2026-12-22T01:05:00Z] but found [1970-01-01T00:00:00Z]`, `did not expect to find [Enter the recipient name.] but found [null]`.
- GREEN with `--rerun` on both test tasks: exit 0, 36 tests, 0 failed, 0 skipped.
- Mutants on 6fed44b3, `--rerun`, each restored by SHA-256: all 12 of `hygiene` and four more (A7 to A10) exit 1 with the named test failed. The unchanged file, rewritten, passed. After 6fed44b3 only one comment of `NoticeReasonText.kt` changed.
- Guard sweep, `generateBlocker`: recipient blank to empty (A1), no sender check (A2), sender blank to empty (A7), order swapped (A8). `recordDeliveryBlocker`: no method (A3), no time (A4), no refusal (A5), time before method (A6), time blank to empty (A9), refusal before time (A10). Each fails NoticeBlockerTest.
- Guard sweep, not covered by a test: the two `enabled` expressions in Compose code. A7 gives them to the reviewer.
