---
id: T2-NOTICE-RECORDED-RESULT
title: After Record delivery the Notice screen shows the recorded method and time, and Done is the way out
status: todo
depends_on: [T2-NOTICE-DELIVERY-PICKER]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/notice/NoticeScreens.kt
  - android/app/src/main/kotlin/nz/myinspection/app/ui/theme/FieldLedgerControls.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/notice/NoticeRecordedTest.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/NoticeVerification.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeVerificationTest.kt
  - specs/tasks/T2-NOTICE-RECORDED-RESULT.md
plan_ref: plans/notice-follow-ups.md
sweep: "git grep under android/ on ff7449b0 with the prototypes of T2-NOTICE-SCROLL-FIXTURE and the three earlier cards of issue 707, for NoticeComposeActions, NoticeComposeScreen, NoticeStatusBanner, onCopied and NoticeUiStatus.RECORDED. NoticeVerification.kt is the only file that builds NoticeComposeActions. It and NoticeScrollVerification.kt are the only callers of the screen. Notice scroll copies the state of Notice recorded, so it gets the delivery line and Done with no change of its file."
requirements:
  - R1. WHILE the status is RECORDED, the status panel shall show under its status line the word Delivery, a colon, the method name and deliveryTimeText in the zone of the clock.
  - R2. WHILE the status is not RECORDED, the status panel shall show no delivery line, also when the form holds a method and a time.
  - R3. The status panel shall be one screen reader group that holds the status line and the delivery line, and that group shall take the focus of the RECORDED status.
  - R4. WHILE the status is RECORDED, the screen shall show Done directly below the compliance result. WHEN the user activates it, the screen shall call onDone once and open no dialog.
  - R5. WHILE the status is RECORDED, the screen shall have one filled action, which is Review inspection time on a failed check and Done otherwise. Every other full-width action shall be tonal.
  - R6. WHEN the user activates Copy notice and onCopy returns the text, the screen shall write it to the clipboard and then call onCopied. On a RECORDED notice it shall not call onCopied. IF onCopy returns nothing, THEN the screen shall do neither.
  - R7. FieldLedgerSecondaryButton shall be a tonal button as wide as its parent and at least 56dp high.
  - R8. In the debug host, Notice recorded shall hold the method EMAIL and the delivery time FixtureClock.now, and Done shall only report its name.
forbid:
  - A change under android/core/, to a frozen path, to the database schema or to context/DESIGN.md
  - A snackbar, an Edit action, an Undo action or the delivery form while the status is RECORDED
  - A new dependency
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK committed or written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The state holder that calls NoticeService.recordDelivery, fills the state from its result and handles onDone. No page opens this screen yet (issue 656)."
  - "The return to the notice list. The app shell does that when it gets onDone."
  - "The compliance result of AlreadyRecorded. Core returns it only inside validationSnapshot of the NoticeRecord, and the state holder reads it there."
  - "A debug scenario of a recorded notice that passed the check. Notice recorded is a fail, so A5 reads the filled Done from the diff."
  - "The steps of the verify-notice skill: T2-NOTICE-UI-VERIFY. The registration commit of this card updates that card."
acceptance:
  - "A1 [R1] NoticeRecordedTest - the three methods give Delivery: Text message (SMS), 22 Dec 2026, 14:05, then Email and Letter with the same time, for 2026-12-22T01:05:00Z in Pacific/Auckland (dod)."
  - "A2 [R2] NoticeRecordedTest - each of the four other statuses gives no line for a state that holds a method and a time (dod)."
  - "A3 [R6] NoticeRecordedTest - on VALID and COPIED the text is written and then onCopied is called. On RECORDED the text is written and onCopied is not called. A copy that returns nothing causes neither call (dod)."
  - "A4 [R8] NoticeVerificationTest - Notice recorded holds exactly EMAIL and FixtureClock.now, and its delivery line is Delivery: Email, 22 Dec 2026, 10:00. onDone reports Done (dod)."
  - "A5 [R4][R5][R6][R7] Done calls onDone and nothing else. It is filled unless validationPassed is false, the only recorded result that shows Review inspection time. Copy notice is tonal only on RECORDED, keeps its enabled rule, and gives copyNotice the clipboard write of today. The tonal button is FilledTonalButton with the size of the primary one (reviewer-verified against the diff)."
  - "A6 [R1][R3] One Column holds both lines, merges its descendants and takes statusFocus. The line reads clock.zone. The KDoc of deliveryMethod states that, while the status is RECORDED, deliveryMethod and deliveryTime hold the values of the NoticeRecord that core returned (reviewer-verified against the diff)."
  - "A7 [R1][R4][R5][R7] Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0. The delivery line stands between the title and the compliance result, and Done between Review inspection time and Notice preview. Done reports Done, and Done and Copy notice are at least 56dp high. In recorded.png only Review inspection time is filled (reviewer-verified against the diff)."
  - "A8 NoticeBlockerTest and NoticeScrollVerificationTest pass unchanged in the same Gradle run (dod)."
  - "A9 RED first - with the test changes on the base of this card, the DoD exits 1 at :app:compileDebugUnitTestKotlin with Unresolved reference 'recordedDeliveryText' and 'onDone'. Attempt evidence holds the exit code and both lines."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.notice.NoticeRecordedTest" --tests "nz.myinspection.app.feature.notice.NoticeBlockerTest" --tests "nz.myinspection.app.verification.NoticeVerificationTest" --tests "nz.myinspection.app.verification.NoticeScrollVerificationTest"
dod_exit: 0
dod_assert: The main and debug sources of :app compile, and every test of the four named classes passes. A recorded delivery reads its method and its local time, no other status shows that line, and a copy of a recorded notice is not reported. It runs no device.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the time in UTC, the enum name in place of the method name (A1, two mutants); the line in every status (A2); a recorded copy is reported, no copy is reported, the text is not written, an empty copy is reported (A3, four mutants); Notice recorded without its method and time, its time one second late, onDone with another name (A4, three mutants). No JVM test reaches a composable of this module; A5, A6 and A7 are the proof of the layout.
doc_sync: None after merge. The registration commit adds this card to plans/notice-follow-ups.md and to T2-NOTICE-UI-VERIFY.
---

# T2-NOTICE-RECORDED-RESULT

## Deliverable
After `Record delivery` the Notice screen shows what was recorded, and `Done` leaves the screen (issue #707, fact 5).
- New in `NoticeScreens.kt`: the delivery line in the status panel, the action `Done` with the callback `onDone`, and the functions `recordedDeliveryText` and `copyNotice`, which a JVM test reaches.
- Changed there: on a recorded notice, `Copy notice` is tonal and does not report a copy.
- New in `FieldLedgerControls.kt`: `FieldLedgerSecondaryButton`.

This card follows the three cards of issue #707.

## Why
Issue #707, fact 5. In RECORDED the form is gone, the method and the time just entered are not shown, and `Copy notice` stays a filled button.
The panel states that a delivery was recorded, but not which one. The screen has no action that ends the task.

## Decision
Decision by a stand-in agent under the owner's delegation of 2026-12-22. It is not an owner ruling.
In RECORDED the same screen shows, from top to bottom:
1. The title `Prepare inspection notice`, unchanged.
2. The status panel. Its first line is unchanged: `✓ Delivery recorded` or `⚠ Delivery recorded — notice period failed`.
3. In the panel, a second line: `Delivery: {method}, {time}`. Both values come from the NoticeRecord that core returns, never from the form entry.
4. The compliance result, unchanged. On a fail the reasons and the filled `Review inspection time` stay.
5. `Done`: filled on a pass, tonal on a fail. It calls `onDone` once, with no dialog.
6. The notice preview and the copy boundary, unchanged.
7. `Copy notice`, tonal. It copies the text and does not call `onCopied`.

There is no snackbar, no Edit and no Undo, and the delivery form does not return.
On 2026-12-23 the owner ruled that a recorded delivery can be corrected. T2-NOTICE-CORRECTED-RESULT and T2-NOTICE-CORRECTION-FORM add that after this card. This card still adds no such action.

## Design notes
- The state has no second pair of fields. `deliveryMethod` and `deliveryTime` hold the form entry until core answers, then the values of the NoticeRecord. Their KDoc states this for the state holder of issue #656.
- `AlreadyRecorded` can return another method and time than the form holds. The line must then show the stored ones. The card of issue #656 needs a test of that case.
- The schema stores the method and the time together or not at all. IF the state still lacks one, THEN the panel shows its first line only.
- A state holder that answers `onCopied` with COPIED would open the delivery form on a delivered notice. So `copyNotice` does not call it there.
- `Review inspection time` shows on a recorded notice only when `validationPassed` is false. `Done` is tonal under the same condition, so one action is filled.
- `context/DESIGN.md:1721` allows one primary action per decision region. Line 1722 gives `button-secondary` as `FilledTonalButton` with the name `FieldLedgerSecondaryButton`. This card sets its size only, as T2-NOTICE-TOUCH-SIZE does for the primary button.
- The words `Delivery:` are those of the row in the notice list (`NoticeDeliveryRow`).
- The group merges its descendants, so a screen reader reads both lines at one stop.
- The dumps of issue #656 list the text of a button as a node of its own. The drafter assumes the same for the two lines of this group, and A7 shows it.
- IF the dump joins the two lines, THEN the lane changes the selector and keeps each order check. T2-NOTICE-UI-VERIFY then needs the same selector.

## Device check (A7)
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
2. Build the candidate debug APK: `cmd /c android\gradlew.bat -p android --offline --no-daemon -q :app:assembleDebug`.
3. Write the flow below to `flow.ps1` in a new directory outside every worktree. It is not committed.
4. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow <flow.ps1>`.
5. Look at `recorded.png` and `copy.png`. Record in Attempt evidence the serial, API level, APK sha256, each output row and the exit code.

```powershell
# Device check of T2-NOTICE-RECORDED-RESULT on Pixel_6. The delivery of the fixture is Email, 22 Dec 2026, 10:00 in Auckland.
$px = [int][regex]::Match("$(Dev shell wm density)", '\d+(?=\D*$)').Value / 160; "| density | px per dp | $px |"
function Size([string]$t) { Dump; $r = Rect (Control $t); $h = [Math]::Round(($r[3] - $r[1]) / $px, 1); $ok = $h -ge 56; if (-not $ok) { $script:bad++ }; "| size | $t at least 56dp high | $([Math]::Round(($r[2] - $r[0]) / $px, 1)) x $h dp | $(if ($ok) { 'Met' } else { 'Not Met' }) |" }
Tap 'Notice recorded'; Row 'recorded' 'has:Last event: Opened Notice recorded', 'above:Prepare inspection notice|Delivery: Email, 22 Dec 2026, 10:00', 'above:Delivery: Email, 22 Dec 2026, 10:00|Compliance check: Fail', 'above:Review inspection time|Done', 'above:Done|Notice preview', 'seen:Done', 'no:Record delivery'
Size 'Done'
Mark 'done'; Tap 'Done'; Row 'done' 'has:Last event: Done', 'has:Delivery: Email, 22 Dec 2026, 10:00', 'no:Record delivery'
Dev shell input motionevent DOWN 540 2200; Dev shell input motionevent MOVE 540 600; Dev shell input motionevent UP 540 600; Start-Sleep 2; Row 'copy' 'has:Last event: Done', 'seen:Copy notice', 'off:Copy notice'
Size 'Copy notice'
```

The drafter ran no emulator, so this flow is untested on a device. The lane may correct a step, a text or a coordinate of the flow. It does not lower a limit or drop a row.
The fixture has not acknowledged the copy boundary, so `Copy notice` is disabled there. No device step can show R6; A3 is its proof.

## Order
- This card needs `FieldLedgerControls.kt` of T2-NOTICE-TOUCH-SIZE, and the `Instant` and the `clock` of T2-NOTICE-DELIVERY-PICKER.
- T2-NOTICE-UI-VERIFY (todo) covers `NoticeScreens.kt` and `NoticeVerification.kt` with a Sync commit. It depends on this card. IF it merged first, THEN the lane stops before ship and asks the owner.
- T2-CAPTURE-UI, T2-GHOST-EDGE-OVERLAY and T7-SMOKE-POLISH (todo) list directories that hold files of this card. None of them runs in parallel with it.

## Size estimate
A prototype on the prototype of T2-NOTICE-DELIVERY-PICKER changes 116 lines by `git diff --numstat`.
Added/deleted: `NoticeVerification.kt` 4/1, `NoticeScreens.kt` 40/16, `FieldLedgerControls.kt` 10/0, `NoticeRecordedTest.kt` 39/0, `NoticeVerificationTest.kt` 5/1.
The budget of 120 is the stop limit of issue #707. The card file does not count.
IF a review repair takes the count above 120, THEN the lane stops before ship and reports.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every test of the four classes passes.

## Attempt evidence
Base: 043542c2. Tests: ed200cc2. Code: d56c264a. Size: 120 changed lines by `git diff --numstat` (102 added, 18 deleted). A later commit changes only this card file. Lines 1721 and 1722 of `context/DESIGN.md`, which the card names, are now 1725 and 1726.

| Item | Proof | Result |
|---|---|---|
| A1, A2, A3 | `dod_command` with `--rerun` on the code of d56c264a, NoticeRecordedTest | exit 0; 3 tests, 0 failed, 0 skipped |
| A4 | Same run, NoticeVerificationTest: `Notice valid passes, Notice recorded fails, and both carry the copy of Notice blocked` and `each action only reports its name, the delivery time adds its value, and Copy returns no notice` | 6 tests, 0 failed, 0 skipped |
| A5 | `NoticeComposeScreen`: Done gets `actions.onDone` and `filled = state.validationPassed != false`; Copy notice gets `filled = state.status != NoticeUiStatus.RECORDED`, its old `enabled` rule and `clipboard::copyNotice`. `FieldLedgerSecondaryButton`: `FilledTonalButton` with the size of the primary button | reviewer-verified |
| A6 | `NoticeStatusBanner`: one `Column` with `focusRequester`, `focusable` and `semantics(mergeDescendants = true)` holds both lines; the call passes `clock.zone`. KDoc of `deliveryMethod` | reviewer-verified |
| A7 | Driver run on the candidate APK, table below | exit 0, every row Met; in recorded.png only Review inspection time is filled among the actions of the notice screen |
| A8 | Same run as A1; both files have no diff | NoticeBlockerTest 2, NoticeScrollVerificationTest 2, 0 failed, 0 skipped |
| A9 | `dod_command` on ed200cc2, the test changes on the base | exit 1 at `:app:compileDebugUnitTestKotlin`; `NoticeRecordedTest.kt:18:56 Unresolved reference 'recordedDeliveryText'.` and `NoticeVerificationTest.kt:71:17 Unresolved reference 'onDone'.` |

Behavioural RED: the tests of ed200cc2 ran against stubs. The stub line is always null, the stub copy reports in every status as the old code did, and the fixture is unchanged except for an empty `onDone`. The `dod_command` exits 1 with 13 tests and 4 failures:
- `a recorded delivery reads its method and its local time`: found `[null, null, null]`.
- `a copy writes the text and then reports it, a recorded notice only writes it, and no text does neither`: found `[write Sample notice, copied]` on the recorded notice.
- `Notice valid passes, Notice recorded fails, and both carry the copy of Notice blocked`: found `(null, null)`.
- `each action only reports its name, the delivery time adds its value, and Copy returns no notice`: no `Done`.

Device: headless AVD Pixel_6, serial emulator-5580, API 35. The flow is the one in section Device check, unchanged (sha256 `65eedff4c0940c03d627dfc852ef9c0b2153ba5112204acc6aba7de5523c8c55`).
The base APK comes from 61f41983 (T2-NOTICE-DELIVERY-PICKER). Its three app source files of this card are equal to those of the base 043542c2. After each run no process of the driver was left.

| Row | Base APK | Candidate APK |
|---|---|---|
| apk sha256 | `ef8cf2afccda75059e7a6eef91712de38e8a7888f44d6e7ae22697888cce59d4` | `8021d25406e6a39dcbdc4d60eb479b36376d5f492866a7dd9d19d152d0b4fb48` |
| recorded | Not Met: no delivery line, no Done | Met, recorded.png `01180f1daf526f9ee2685f552b1517890f3e62dd8a1279b0fd33e5c2a4797422` |
| size Done | not reached: no text Done | Met, 379.4 x 56 dp |
| done | not reached | Met, `Last event: Done`, done.png `6bcd27e87113e67d85cff84dcd58670c4c28befefeb7dc25f7aa940a6c8ba234` |
| copy | not reached | Met, copy.png `10d122358e77211b5a1ed3244d6c10f91f6e8dfaed24f557bdf48c3d5ad0b879` |
| size Copy notice | not reached | Met, 379.4 x 56 dp |
| video | not reached | Met, 46.1 s, `e4631949e4ea750425fa9ebb961aa06212264f58b50fbb1ca1c24a0af69ab712` |
| exit code | 1 | 0 |

The dump lists the status line and the delivery line as two text nodes, so the selectors of the flow stay as they are.
Not run on a device: TalkBack itself, a recorded notice that passed the check, and an enabled Copy notice on a recorded notice.

Mutants on the code of d56c264a, each with the whole `dod_command` and `--rerun`, each restored by SHA-256, each exit 1. The unchanged file written through the same path gives exit 0.
- `a recorded delivery reads` fails on: the time in UTC; the enum name in place of the method name.
- `no other status and no incomplete record` fails on: the line in every status; a missing method read as SMS; a missing time read as the epoch.
- `a copy writes the text` fails on: a recorded copy is reported; no copy is reported; the text is not written; an empty copy is reported.
- `Notice valid passes, Notice recorded fails` fails on: Notice recorded without its method and time; its time one second late.
- `each action only reports its name` fails on: `onDone` with another name.

Guard sweep:
- `status != RECORDED`, `deliveryMethod ?: return null` and `deliveryTime?.let` in `recordedDeliveryText`: the three mutants of `no other status and no incomplete record`.
- `onCopy() ?: return` and `status != RECORDED` in `copyNotice`: the mutants of `a copy writes the text`.
- `status == RECORDED` before Done, and the two `filled` conditions: read from the diff (A5). No JVM test reaches a composable. Rows `recorded` and `copy` show the RECORDED branch on a failed check only.
