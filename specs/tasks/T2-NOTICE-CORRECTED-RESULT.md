---
id: T2-NOTICE-CORRECTED-RESULT
title: A recorded notice shows each earlier delivery record with its own compliance result and the time of its correction
status: todo
depends_on: [T2-NOTICE-RECORDED-RESULT, T2-NOTICE-CORRECTION-CORE]
parallelizable_with: []
allow_paths:
  - android/app/src/main/kotlin/nz/myinspection/app/feature/notice/NoticeScreens.kt
  - android/app/src/test/kotlin/nz/myinspection/app/feature/notice/NoticeRecordedTest.kt
  - android/app/src/debug/kotlin/nz/myinspection/app/verification/NoticeVerification.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeVerificationTest.kt
  - android/app/src/testDebug/kotlin/nz/myinspection/app/verification/NoticeScrollVerificationTest.kt
  - specs/tasks/T2-NOTICE-CORRECTED-RESULT.md
plan_ref: plans/notice-follow-ups.md
sweep: "git grep under android/ on 04b0f735 with the prototypes of the cards before this one, for The record remains unchanged, NoticeComposeUi( and the host index. NoticeScreens.kt holds the sentence once and no test reads it. NoticeScrollVerificationTest reads the whole index; NoticeVerificationTest reads its last four names, which stay."
requirements:
  - R1. WHILE the status is RECORDED, the screen shall show one line for each entry of earlierDeliveries, in the given order, below its actions and above Notice preview.
  - R2. Each line shall read Earlier record, the method name, the delivery time, Compliance with Pass or Fail of that record, and Corrected with the time of its correction, both times with deliveryTimeText in the zone of the clock.
  - R3. WHILE the status is not RECORDED, the screen shall show no such line.
  - R4. The correction text above Review inspection time shall read "Review the inspection time before relying on this notice." and not claim that the record is unchanged.
  - R5. The debug host shall list Notice corrected directly after Notice copied. It holds a current Letter record that passed and one earlier SMS record that failed.
forbid:
  - A change under android/core/, to a frozen path or to context/DESIGN.md
  - A line, a colour or an action that hides or dismisses an earlier record
  - A new dependency
  - Any use of the physical phone, adb kill-server, an adb device call without -s, or a capture or an APK committed or written inside a worktree (the ignored Gradle output is allowed)
non_goals:
  - "The action that corrects a delivery: T2-NOTICE-CORRECTION-FORM"
  - "The notice list. Its row shows the current delivery that the state holder gives it."
  - "The state holder. No page opens this screen yet (issue 656)."
acceptance:
  - "A1 [R1][R2] NoticeRecordedTest - a failed Email record and an earlier passed SMS record give their two lines in the given order, for example Earlier record: Email, 22 Dec 2026, 14:05. Compliance: Fail. Corrected: 27 Dec 2026, 09:15. (dod)."
  - "A2 [R3] NoticeRecordedTest - each of the four other statuses gives no line for the same state (dod)."
  - "A3 [R5] NoticeVerificationTest and NoticeScrollVerificationTest - Notice corrected holds the two records of R5, and the index lists it directly after Notice copied (dod)."
  - "A4 [R1][R4] The lines stand below Done and outside the status panel group. The sentence The record remains unchanged. is gone (reviewer-verified against the diff)."
  - "A5 [R1][R2] Attempt evidence holds the driver run of section Device check on the candidate APK: exit 0, every row Met (reviewer-verified against the diff)."
  - "A6 RED first - with the test changes on the base of this card, the DoD exits 1 with Unresolved reference 'earlierDeliveryTexts'. Attempt evidence holds the exit code and the line."
dod_command: cmd /d /c android\gradlew.bat -p android --offline --no-daemon --no-watch-fs -q --continue "-Pkotlin.compiler.execution.strategy=in-process" :app:testDebugUnitTest --tests "nz.myinspection.app.feature.notice.*" --tests "nz.myinspection.app.verification.NoticeVerificationTest" --tests "nz.myinspection.app.verification.NoticeScrollVerificationTest"
dod_exit: 0
dod_assert: The main and debug sources of :app compile, and every test of the named package and classes passes. Each replaced delivery reads its method, its time, its own result and the time of its correction, on a recorded notice only. It runs no device.
review_gate: codex {verdict:pass}
budget: 120
hygiene: R4 mutants, each must fail a named test - the earlier lines show in every status (each earlier delivery reads); the fixture holds a passed first record (Notice corrected passes); the result of an earlier record is reversed (each earlier delivery reads); the correction time is the delivery time (each earlier delivery reads).
doc_sync: None after merge.
---

# T2-NOTICE-CORRECTED-RESULT

## Deliverable
A recorded notice that was corrected shows its current delivery as today. Each earlier record stands in one line below the actions.
Example: `Earlier record: Text message (SMS), 22 Dec 2026, 09:00. Compliance: Fail. Corrected: 22 Dec 2026, 10:00.`

## Why
Issue #746. A correction must not hide what was recorded first, above all when it turns a failed check into a passed one.
`context/DESIGN.md:1828` states: "Fail remains visible and cannot be dismissed".

## Design notes
- This card runs before T2-NOTICE-CORRECTION-FORM. So no build lets a user correct a record without a view of the earlier one.
- The status panel does not change. Its two lines are one screen reader stop, and a long history would make that stop long.
- The lines stand below the actions, so a second correction does not move `Done`.
- `The record remains unchanged.` goes away. After a saved correction with a failed check it reads as if the save had failed.
- `NoticeVerificationTest` reads the last four names of the index. The new scenario stands before them.

## Device check (A5)
1. Check with `Get-NetTCPConnection` that nothing listens on 5037, 5580 or 5581. Do not run `adb devices`: it starts a server. If an adb server runs, stop and ask its owner.
2. Build the candidate debug APK: `cmd /c android\gradlew.bat -p android --offline --no-daemon -q :app:assembleDebug`.
3. Write the flow below to `flow.ps1` in a new directory outside every worktree. It is not committed.
4. Run `pwsh -NoProfile -File scripts\ui-verify-android.ps1 -Out <new directory> -Apk android\app\build\outputs\apk\debug\app-debug.apk -Activity .verification.UiVerificationActivity -Ready 'UI verification' -Flow <flow.ps1>`.
5. Look at the screenshots. Record the serial, API level, APK sha256, each output row and the exit code.

```powershell
Tap 'Notice corrected'; Row 'corrected' 'has:Last event: Opened Notice corrected', 'above:Delivery: Letter, 21 Dec 2026, 14:00|Compliance check: Pass', 'above:Compliance check: Pass|Done', 'above:Done|Earlier record: Text message (SMS), 22 Dec 2026, 09:00. Compliance: Fail.', 'above:Earlier record|Notice preview', 'once:Earlier record'
Tap 'Back'; Tap 'Notice recorded'; Row 'recorded' 'has:Last event: Opened Notice recorded', 'no:Earlier record', 'no:The record remains unchanged', 'has:Review the inspection time before relying'
```

The drafter ran no emulator, so this flow is untested on a device. The lane may correct a step or a coordinate. It does not drop a row.

## Order
- T2-NOTICE-UI-VERIFY covers `NoticeScreens.kt` and `NoticeVerification.kt` with a Sync commit. It depends on this card. IF it merged first, THEN the lane stops before ship and asks the owner.
- T5-CLEAR-CONTACT-FIXTURE (todo) changes the same expected index in `NoticeScrollVerificationTest.kt`. The later of the two cards adds its name to the list that is then on master.

## Drafting evidence
Runs of 2026-12-23 in a scratch worktree on 04b0f735, with the prototypes of the earlier cards applied. The `dod_command` ran through cmd.exe.
- RED, the tests of this card on its base: exit 1 after 66 s, Unresolved reference 'earlierDeliveryTexts'.
- GREEN, the prototype: exit 0 after 58 s.
- Mutants: 4 of 4 failed their named test.

## Size estimate
A prototype on the prototypes of the cards before this one changes 43 lines by `git diff --numstat`, added/deleted: `NoticeVerification.kt` 7/0, `NoticeScreens.kt` 12/1, `NoticeRecordedTest.kt` 11/0, `NoticeScrollVerificationTest.kt` 1/1, `NoticeVerificationTest.kt` 10/0.
The budget of 120 is the stop limit of the owner. The card file does not count.

## Acceptance (DoD = command + exit code + assertion; paired with the closed `acceptance:` list)
- Command: the `dod_command` of the front matter, run from the card worktree root.
- Expected exit code: 0
- Assertion: the Gradle run ends with exit code 0, and every named test passes.

## Attempt evidence
Base: 0374e4b8. Tests: 4d428226 and 33397026. Code: cd6738b4. Size: 54 changed lines by `git diff --numstat` (52 added, 2 deleted), the card file not counted. A later commit changes only this card file.
33397026 gives the status test the name that the hygiene line uses. It changes no assertion.

| Item | Proof | Result |
|---|---|---|
| A1 | NoticeRecordedTest, `each earlier delivery reads its method, its time, its own result and the time of its correction, in the given order` | pass |
| A2 | NoticeRecordedTest, `each earlier delivery reads on a recorded notice only` | pass |
| A3 | NoticeVerificationTest, `Notice corrected passes and keeps the failed first record`; NoticeScrollVerificationTest, the test of the host index | pass |
| A4 | `NoticeComposeScreen`: the lines come after the `Done` button and before `Notice preview`, outside `NoticeStatusBanner`. `git grep "The record remains unchanged" -- android` finds nothing | reviewer-verified |
| A5 | Driver run on the candidate APK, table below | exit 0, every row Met |
| A6 | `dod_command` on 4d428226, the test changes on the base | exit 1 at `:app:compileDebugUnitTestKotlin`; `NoticeRecordedTest.kt:40:42 Unresolved reference 'earlierDeliveryTexts'.` |

GREEN: `dod_command` with `--rerun` on cd6738b4 exits 0 with 16 tests, 0 failed, 0 skipped.

Behavioural RED: the tests of 33397026 ran against stubs. The stub line holds only the zone name and shows in every status. The stub fixture stands before `Notice copied`, failed its check and has no records. The `dod_command` exits 1 with 16 tests and 4 failures, each on an assertion:
- `each earlier delivery reads its method, ...`: the two expected lines against the zone name.
- `each earlier delivery reads on a recorded notice only`: expected four empty lists, found lines.
- `the host index puts Notice scroll between the Schedule scenarios and the four Notice scenarios`: the wrong place of `Notice corrected`.
- `Notice corrected passes and keeps the failed first record`: expected `(RECORDED, true)`, found `(RECORDED, false)`.

Device: headless emulator, serial emulator-5580, API 35. APK of cd6738b4, sha256 `b42baf1386be3b9c754d36008d2674046ab8a9e2943c06eca44105282ba70aea`.

| Row | Checks | Result |
|---|---|---|
| corrected | the 6 checks of section Device check, all True | Met, corrected.png `d02c1da3641a0b5429a7551e4c5e7214473b5d35938481f0724f233d9b44df49` |
| recorded | the 4 checks of section Device check, all True | Met, recorded.png `0f619f861a7e89c7cc5228de7499a4a7a2e5a0ae46aef0fc2c780b3d335fddaf` |
| video | 25.3 s, lasts to the `recorded` tap at 17.7 s | Met, video.mp4 `3e6486e9b0eb529693c400d4a59bdcc4a0324ac8b5da23ddb4cc5965e01e3a8f` |
| exit code | | 0 |

The whole line on the device: `Earlier record: Text message (SMS), 22 Dec 2026, 09:00. Compliance: Fail. Corrected: 22 Dec 2026, 10:00.`
This was run 2. Run 1 used the flow of the card as written, on the same APK: both rows were Met, but the video row was Unverified and the exit code was 2, because the driver needs a `Mark` before the last tap.
Two steps were added to the flow, and no row or check was dropped: `Mark 'recorded'` before `Tap 'Notice recorded'`, and a line that prints the whole text. The lane looked at the pictures of both runs.
`Notice corrected` is a new entry, so it has no picture from the base. Not run on a device: TalkBack, a large font, and more than one earlier record.

Mutants on cd6738b4, all in one Gradle run. The unchanged copies passed.
- `each earlier delivery reads on a recorded notice only` fails on: the lines show in every status.
- `each earlier delivery reads its method, ...` fails on: the result reversed; the correction time is the delivery time; the correction time in UTC; the order reversed.
- `Notice corrected passes and keeps the failed first record` fails on: a passed first record; a current record that failed.

Guard sweep: the change adds one guard, `status != RECORDED` in `earlierDeliveryTexts`. Without it, `each earlier delivery reads on a recorded notice only` fails. With DRAFT in place of RECORDED, both `each earlier delivery reads` tests fail.
